package com.example.autograph_fe.ui.screens.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.autograph_fe.data.model.BulletBlock
import com.example.autograph_fe.data.model.ChecklistBlock
import com.example.autograph_fe.data.model.DividerBlock
import com.example.autograph_fe.data.model.DrawingSpaceBlock
import com.example.autograph_fe.data.model.HeadingBlock
import com.example.autograph_fe.data.model.NoteBlock
import com.example.autograph_fe.data.model.NoteContent
import com.example.autograph_fe.data.model.NoteContentCodec
import com.example.autograph_fe.data.model.ParagraphBlock
import com.example.autograph_fe.data.model.QuoteBlock
import com.example.autograph_fe.data.model.Span
import com.example.autograph_fe.data.model.SpanStyles

/** Deepest bullet nesting allowed. */
const val MAX_INDENT = 3

// ============ 1. Convert: database blocks <-> editor blocks ============

fun NoteBlock.toEditorBlock(): EditorBlock = when (this) {
    is ParagraphBlock -> EditorBlock(
        id = id, type = EditorBlockType.Paragraph,
        value = TextFieldValue(text), spans = spans, original = this,
    )
    is HeadingBlock -> EditorBlock(
        id = id, type = EditorBlockType.Heading,
        value = TextFieldValue(text), level = level, spans = spans, original = this,
    )
    is ChecklistBlock -> EditorBlock(
        id = id, type = EditorBlockType.Checklist,
        value = TextFieldValue(text), checked = checked, spans = spans, original = this,
    )
    is BulletBlock -> EditorBlock(
        id = id, type = EditorBlockType.Bullet,
        value = TextFieldValue(text), indent = indent, spans = spans, original = this,
    )
    is QuoteBlock -> EditorBlock(
        id = id, type = EditorBlockType.Quote,
        value = TextFieldValue(text), spans = spans, original = this,
    )
    is DividerBlock -> EditorBlock(id = id, type = EditorBlockType.Divider, original = this)
    // Image, table, drawing space: shown read-only, saved untouched
    else -> EditorBlock(id = id, type = EditorBlockType.Unsupported, original = this)
}

fun EditorBlock.toNoteBlock(): NoteBlock = when (type) {
    EditorBlockType.Paragraph -> ParagraphBlock(id = id, text = value.text, spans = spans)
    EditorBlockType.Heading -> HeadingBlock(id = id, level = level, text = value.text, spans = spans)
    EditorBlockType.Checklist -> ChecklistBlock(id = id, text = value.text, checked = checked, spans = spans)
    EditorBlockType.Bullet -> BulletBlock(id = id, text = value.text, indent = indent, spans = spans)
    EditorBlockType.Quote -> QuoteBlock(id = id, text = value.text, spans = spans)
    EditorBlockType.Divider -> DividerBlock(id = id)
    // Never rebuilt: saved exactly as it was loaded, so nothing is lost
    EditorBlockType.Unsupported -> requireNotNull(original) { "Block $id has no original" }
}

/** An empty note still gets one empty paragraph, so there is somewhere to type. */
fun NoteContent.toEditorBlocks(): List<EditorBlock> =
    blocks.map { it.toEditorBlock() }.ifEmpty { listOf(newParagraph()) }

fun List<EditorBlock>.toNoteContent(): NoteContent =
    NoteContent(blocks = map { it.toNoteBlock() })

fun newParagraph(text: String = ""): EditorBlock = EditorBlock(
    id = NoteContentCodec.newBlockId(),
    type = EditorBlockType.Paragraph,
    value = TextFieldValue(text, TextRange(0)),
)

// ============ 2. Editing operations (pure functions, easy to unit-test) ============

/** The new block list + which block should get the keyboard. */
data class EditResult(val blocks: List<EditorBlock>, val focusId: String)

/**
 * The user typed in block [id]. Normal typing only updates the text (and slides the styled ranges).
 * If the new text contains "\n" (Enter, or pasted lines), the block is split into several blocks.
 */
fun applyTextChange(blocks: List<EditorBlock>, id: String, newValue: TextFieldValue): EditResult {
    val index = blocks.indexOfFirst { it.id == id }
    if (index == -1) return EditResult(blocks, id)
    val block = blocks[index]

    applyShortcut(blocks, index, newValue)?.let { return it }

    // Enter on an EMPTY list item ends the list: it becomes a plain paragraph (like Google Docs)
    val isListItem = block.type == EditorBlockType.Bullet || block.type == EditorBlockType.Checklist
    if (isListItem && block.value.text.isEmpty() && newValue.text == "\n") {
        val paragraph = block.copy(
            type = EditorBlockType.Paragraph, indent = 0, checked = false,
            value = TextFieldValue("", TextRange(0)),
        )
        return EditResult(blocks.replaceAt(index, paragraph), id)
    }

    val spans = shiftSpans(block.value.text, newValue.text, block.spans)

    if ('\n' !in newValue.text) {
        val shortcut = if (newValue.text == block.value.text) block.shortcut else null   // typing forgets it
        return EditResult(blocks.replaceAt(index, block.copy(value = newValue, spans = spans, shortcut = shortcut)), id)
    }

    // Enter: cut the strip at every "\n".  "ab\ncd" -> "ab" + "cd"
    val parts = newValue.text.split('\n')
    val pieces = mutableListOf<EditorBlock>()
    var offset = 0
    parts.forEachIndexed { i, part ->
        val partSpans = clipSpans(spans, offset, offset + part.length)
        pieces += if (i == 0) {
            block.copy(value = TextFieldValue(part, TextRange(part.length)), spans = partSpans)
        } else {
            EditorBlock(
                id = NoteContentCodec.newBlockId(),
                // A new line after a list item is another item; after anything else it's a paragraph
                type = if (isListItem) block.type else EditorBlockType.Paragraph,
                indent = if (block.type == EditorBlockType.Bullet) block.indent else 0,
                value = TextFieldValue(part, TextRange(0)),
                spans = partSpans,
            )
        }
        offset += part.length + 1   // +1 for the "\n"
    }
    val result = blocks.toMutableList()
    result.removeAt(index)
    result.addAll(index, pieces)
    return EditResult(result, pieces.last().id)
}

/**
 * Backspace with the cursor at the very start of block [id]:
 * 1. a heading / list item / quote first turns into a plain paragraph (keeps its text),
 * 2. a paragraph right under a divider removes the divider,
 * 3. otherwise the paragraph is taped onto the end of the block above.
 * Returns null when there is nothing to do (first block of the note).
 */
fun backspaceAtStart(blocks: List<EditorBlock>, id: String): EditResult? {
    val index = blocks.indexOfFirst { it.id == id }
    if (index == -1) return null
    val current = blocks[index]
    if (!current.type.hasText) return null

    // Right after a typed shortcut: Backspace brings the typed characters back ("- " instead of a bullet)
    if (current.shortcut != null && current.value.text.isEmpty()) {
        val text = current.shortcut + " "
        val plain = current.copy(
            type = EditorBlockType.Paragraph, indent = 0, checked = false, level = 2, shortcut = null,
            value = TextFieldValue(text, TextRange(text.length)),
        )
        return EditResult(blocks.replaceAt(index, plain), id)
    }
    if (current.type != EditorBlockType.Paragraph) {
        val paragraph = current.copy(type = EditorBlockType.Paragraph, indent = 0, checked = false, level = 2)
        return EditResult(blocks.replaceAt(index, paragraph), id)
    }
    if (index == 0) return null
    if (!blocks[index - 1].type.hasText) {
        return EditResult(blocks.toMutableList().apply { removeAt(index - 1) }, id)
    }
    return mergeWithPrevious(blocks, id)
}

/** Tape block [id] onto the end of the block above (only if both have text). */
fun mergeWithPrevious(blocks: List<EditorBlock>, id: String): EditResult? {
    val index = blocks.indexOfFirst { it.id == id }
    if (index <= 0) return null
    val previous = blocks[index - 1]
    val current = blocks[index]
    if (!previous.type.hasText || !current.type.hasText) return null

    val joinAt = previous.value.text.length
    val merged = previous.copy(
        value = TextFieldValue(previous.value.text + current.value.text, TextRange(joinAt)),
        spans = normalizeSpans(previous.spans + current.spans.map { it.copy(start = it.start + joinAt, end = it.end + joinAt) }),
    )
    val result = blocks.toMutableList()
    result[index - 1] = merged
    result.removeAt(index)
    return EditResult(result, merged.id)
}

/** ¶ / H / ☑ / • / ❝ : changes the whole block's type. The text stays. */
fun changeType(blocks: List<EditorBlock>, id: String, type: EditorBlockType): List<EditorBlock> =
    blocks.map { b ->
        if (b.id != id || !b.type.hasText || !type.hasText || b.type == type) b
        else b.copy(type = type, checked = false, level = 2, indent = 0)
    }

fun toggleChecked(blocks: List<EditorBlock>, id: String): List<EditorBlock> =
    blocks.map { b -> if (b.id == id) b.copy(checked = !b.checked) else b }

/** Bullets only: nest deeper (+1) or less deep (-1), between 0 and [MAX_INDENT]. */
fun changeIndent(blocks: List<EditorBlock>, id: String, delta: Int): List<EditorBlock> =
    blocks.map { b ->
        if (b.id == id && b.type == EditorBlockType.Bullet) b.copy(indent = (b.indent + delta).coerceIn(0, MAX_INDENT)) else b
    }

/**
 * Puts a divider line under block [afterId]. The keyboard goes to the block under the line
 * (a new empty paragraph is added if there is nothing to type in there).
 */
fun insertDivider(blocks: List<EditorBlock>, afterId: String): EditResult {
    val dividerId = NoteContentCodec.newBlockId()
    val divider = EditorBlock(id = dividerId, type = EditorBlockType.Divider, original = DividerBlock(dividerId))
    return insertNonTextBlockAfter(blocks, afterId, divider)
}

/** Inserts an inline drawing space block under block [afterId]. */
fun insertDrawingSpace(blocks: List<EditorBlock>, afterId: String, height: Float = 0.45f): EditResult {
    val spaceId = NoteContentCodec.newBlockId()
    val space = EditorBlock(
        id = spaceId,
        type = EditorBlockType.Unsupported,
        original = DrawingSpaceBlock(id = spaceId, height = height),
    )
    return insertNonTextBlockAfter(blocks, afterId, space)
}

private fun insertNonTextBlockAfter(
    blocks: List<EditorBlock>,
    afterId: String,
    inserted: EditorBlock,
): EditResult {
    val index = blocks.indexOfFirst { it.id == afterId }
    if (index == -1) return EditResult(blocks, afterId)
    val result = blocks.toMutableList()
    result.add(index + 1, inserted)

    val next = result.getOrNull(index + 2)
    val focusId = if (next != null && next.type.hasText) {
        next.id
    } else {
        val paragraph = newParagraph()
        result.add(index + 2, paragraph)
        paragraph.id
    }
    return EditResult(result, focusId)
}

// ============ Typed shortcuts ============

/** What each shortcut turns an empty paragraph into. */
private fun shortcutType(marker: String): EditorBlockType? = when (marker) {
    "#" -> EditorBlockType.Heading
    "-", "*" -> EditorBlockType.Bullet
    "[]", "[ ]", "[x]" -> EditorBlockType.Checklist
    ">" -> EditorBlockType.Quote
    "---" -> EditorBlockType.Divider
    else -> null
}

/**
 * A paragraph holding ONLY a shortcut ("#", "-", "*", "[]", "[x]", ">", "---")
 * followed by a space OR Enter changes type and the characters disappear.
 * Returns null when this change isn't a shortcut.
 */
private fun applyShortcut(blocks: List<EditorBlock>, index: Int, newValue: TextFieldValue): EditResult? {
    val block = blocks[index]
    if (block.type != EditorBlockType.Paragraph) return null
    val typed = newValue.text
    val last = typed.lastOrNull() ?: return null
    if ((last != ' ' && last != '\n') || typed.dropLast(1) != block.value.text) return null
    val marker = block.value.text
    val type = shortcutType(marker) ?: return null

    if (type == EditorBlockType.Divider) {
        // "---" becomes a line, and you keep typing on a fresh line under it
        val divider = EditorBlock(id = block.id, type = EditorBlockType.Divider, original = DividerBlock(block.id))
        val next = newParagraph()
        val result = blocks.toMutableList()
        result[index] = divider
        result.add(index + 1, next)
        return EditResult(result, next.id)
    }
    val converted = block.copy(
        type = type,
        value = TextFieldValue("", TextRange(0)),
        spans = emptyList(),
        level = 1,
        indent = 0,
        checked = marker == "[x]",
        shortcut = marker,
    )
    return EditResult(blocks.replaceAt(index, converted), block.id)
}

// ============ 3. Bold / italic / color on selected words ============

private fun Span.sameKind(style: String, value: String?): Boolean =
    this.style == style && (style != SpanStyles.COLOR || this.value == value)

/** True when EVERY letter of [start, end) already has this style (for color: this exact color). */
fun hasStyle(spans: List<Span>, start: Int, end: Int, style: String, value: String? = null): Boolean {
    if (end <= start) return false
    var covered = start
    spans.filter { it.sameKind(style, value) }.sortedBy { it.start }.forEach { s ->
        if (s.start <= covered && s.end > covered) covered = s.end
    }
    return covered >= end
}

/**
 * The B / I / color buttons. Works on the block's selected letters:
 * all of them already styled -> remove it; otherwise -> add it.
 * A letter has at most one color, so a new color replaces the old one.
 * Nothing selected -> nothing happens.
 */
fun toggleStyle(block: EditorBlock, style: String, value: String? = null): EditorBlock {
    val start = block.value.selection.min
    val end = block.value.selection.max
    if (end <= start) return block

    val removeOn = hasStyle(block.spans, start, end, style, value)
    // Cut the selected part out of every matching range (for color: every color)
    val cut = block.spans.flatMap { s ->
        val matches = if (style == SpanStyles.COLOR) s.style == SpanStyles.COLOR else s.style == style
        if (!matches || s.end <= start || s.start >= end) {
            listOf(s)
        } else {
            listOfNotNull(
                if (s.start < start) s.copy(end = start) else null,
                if (s.end > end) s.copy(start = end) else null,
            )
        }
    }
    val result = if (removeOn) cut else cut + Span(start, end, style, if (style == SpanStyles.COLOR) value else null)
    return block.copy(spans = normalizeSpans(result))
}

/** Joins ranges of the same style that touch or overlap: [0,3)+[3,5) bold -> [0,5) bold. */
fun normalizeSpans(spans: List<Span>): List<Span> =
    spans.filter { it.end > it.start }
        .groupBy { it.style to it.value }
        .flatMap { (_, group) ->
            val merged = mutableListOf<Span>()
            group.sortedBy { it.start }.forEach { s ->
                val last = merged.lastOrNull()
                if (last != null && s.start <= last.end) merged[merged.lastIndex] = last.copy(end = maxOf(last.end, s.end))
                else merged += s
            }
            merged
        }
        .sortedWith(compareBy({ it.start }, { it.style }))

// ============ 4. Keep bold / italic / color on the right letters while typing ============

/**
 * Example: old = "make bold", new = "make XX bold".
 * Shared start "make " (5 chars) -> the change happened at index 5 -> ranges after it slide by +3.
 */
fun shiftSpans(old: String, new: String, spans: List<Span>): List<Span> {
    if (spans.isEmpty() || old == new) return spans
    val start = old.commonPrefixWith(new).length
    val suffix = old.substring(start).commonSuffixWith(new.substring(start)).length
    val removedEnd = old.length - suffix          // end of the changed part, in the OLD text
    val delta = new.length - old.length           // + typed, - deleted

    fun move(p: Int) = when {
        p < start -> p                            // before the change: stays
        p >= removedEnd -> p + delta              // after the change: slides
        else -> start                             // inside deleted text: collapses
    }
    return spans.map { it.copy(start = move(it.start), end = move(it.end)) }
        .filter { it.end > it.start }             // drop ranges that became empty
}

/** The part of [spans] that falls inside [from, to), measured again from [from]. */
private fun clipSpans(spans: List<Span>, from: Int, to: Int): List<Span> =
    spans.mapNotNull { s ->
        val start = maxOf(s.start, from)
        val end = minOf(s.end, to)
        if (end > start) s.copy(start = start - from, end = end - from) else null
    }

private fun <T> List<T>.replaceAt(index: Int, item: T): List<T> =
    toMutableList().also { it[index] = item }

// ============ Listen ============

/** One piece to read aloud. [id] = the block it came from (TITLE_PIECE_ID for the title). */
data class SpeechPiece(val id: String, val text: String)

const val TITLE_PIECE_ID = "title"
private const val MAX_PIECE_LENGTH = 3_900   // Android reads at most ~4000 characters at once

/** The title, then every line with text, top to bottom. Empty lines, dividers and drawings are skipped. */
fun speechPieces(title: String, blocks: List<EditorBlock>): List<SpeechPiece> {
    val pieces = mutableListOf<SpeechPiece>()
    if (title.isNotBlank()) pieces += SpeechPiece(TITLE_PIECE_ID, title.trim())
    for (block in blocks) {
        if (!block.type.hasText) continue
        val text = block.value.text.trim()
        if (text.isEmpty()) continue
        text.chunked(MAX_PIECE_LENGTH).forEachIndexed { i, part ->
            pieces += SpeechPiece(if (i == 0) block.id else "${block.id}|$i", part)
        }
    }
    return pieces
}

/** The block a piece belongs to ("abc|2" -> "abc"). */
fun blockIdOf(pieceId: String): String = pieceId.substringBefore('|')