package com.example.autograph_fe.ui.screens.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.autograph_fe.data.model.Span
import com.example.autograph_fe.data.model.SpanStyles
import com.example.autograph_fe.data.sample.SampleNotes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BlockOpsTest {

    private fun para(id: String, text: String, spans: List<Span> = emptyList()) =
        EditorBlock(id = id, type = EditorBlockType.Paragraph, value = TextFieldValue(text), spans = spans)

    private fun bullet(id: String, text: String, indent: Int = 0) =
        EditorBlock(id = id, type = EditorBlockType.Bullet, value = TextFieldValue(text), indent = indent)

    private fun divider(id: String) = EditorBlock(id = id, type = EditorBlockType.Divider)

    /** A paragraph with letters [start, end) selected. */
    private fun selected(text: String, start: Int, end: Int, spans: List<Span> = emptyList()) =
        EditorBlock(id = "s", type = EditorBlockType.Paragraph, value = TextFieldValue(text, TextRange(start, end)), spans = spans)

    @Test
    fun roundTrip_keepsEveryBlockOfEverySample() {
        SampleNotes.all.forEach { note ->
            val back = note.content.blocks.map { it.toEditorBlock() }.map { it.toNoteBlock() }
            assertEquals(note.title, note.content.blocks, back)
        }
    }

    @Test
    fun enter_splitsTheBlock() {
        val r = applyTextChange(listOf(para("a", "Hello world")), "a", TextFieldValue("Hello\n world", TextRange(6)))
        assertEquals(listOf("Hello", " world"), r.blocks.map { it.value.text })
        assertEquals(r.blocks[1].id, r.focusId)
    }

    @Test
    fun split_keepsBoldOnTheRightPart() {
        val block = para("a", "ab cd", listOf(Span(3, 5, "bold")))
        val r = applyTextChange(listOf(block), "a", TextFieldValue("ab\ncd", TextRange(3)))
        assertEquals(emptyList<Span>(), r.blocks[0].spans)
        assertEquals(listOf(Span(0, 2, "bold")), r.blocks[1].spans)
    }

    @Test
    fun backspaceAtStart_mergesIntoPrevious() {
        val r = mergeWithPrevious(listOf(para("a", "Hel"), para("b", "lo")), "b")
        assertNotNull(r)
        assertEquals(listOf("Hello"), r!!.blocks.map { it.value.text })
        assertEquals(TextRange(3), r.blocks[0].value.selection)
    }

    @Test
    fun backspaceOnFirstBlock_doesNothing() {
        assertNull(mergeWithPrevious(listOf(para("a", "Hi")), "a"))
    }

    @Test
    fun typingBeforeBold_movesTheBold() {
        val out = shiftSpans("make bold", "make XX bold", listOf(Span(5, 9, "bold")))
        assertEquals(listOf(Span(8, 12, "bold")), out)
    }

    @Test
    fun deletingBoldText_removesTheSpan() {
        assertEquals(emptyList<Span>(), shiftSpans("make bold", "make ", listOf(Span(5, 9, "bold"))))
    }

    // ---------------- Round 2: bullets, dividers, word styles ----------------

    @Test
    fun enterInBullet_makesBulletWithSameIndent() {
        val r = applyTextChange(listOf(bullet("a", "one", indent = 1)), "a", TextFieldValue("one\n", TextRange(4)))
        assertEquals(EditorBlockType.Bullet, r.blocks[1].type)
        assertEquals(1, r.blocks[1].indent)
    }

    @Test
    fun enterInEmptyBullet_endsTheList() {
        val r = applyTextChange(listOf(bullet("a", "")), "a", TextFieldValue("\n", TextRange(1)))
        assertEquals(1, r.blocks.size)
        assertEquals(EditorBlockType.Paragraph, r.blocks[0].type)
    }

    @Test
    fun backspaceAtStartOfBullet_turnsItIntoParagraph() {
        val r = backspaceAtStart(listOf(para("a", "x"), bullet("b", "item")), "b")!!
        assertEquals(2, r.blocks.size)
        assertEquals(EditorBlockType.Paragraph, r.blocks[1].type)
        assertEquals("item", r.blocks[1].value.text)
    }

    @Test
    fun backspaceUnderDivider_removesTheDivider() {
        val r = backspaceAtStart(listOf(para("a", "x"), divider("d"), para("b", "y")), "b")!!
        assertEquals(listOf("a", "b"), r.blocks.map { it.id })
    }

    @Test
    fun insertDivider_atTheEnd_addsParagraphToTypeIn() {
        val r = insertDivider(listOf(para("a", "x")), "a")
        assertEquals(listOf(EditorBlockType.Paragraph, EditorBlockType.Divider, EditorBlockType.Paragraph), r.blocks.map { it.type })
        assertEquals(r.blocks[2].id, r.focusId)
    }

    @Test
    fun insertDrawingSpace_addsUnsupportedDrawingBlockAndParagraph() {
        val r = insertDrawingSpace(listOf(para("a", "x")), "a")
        assertEquals(listOf(EditorBlockType.Paragraph, EditorBlockType.Unsupported, EditorBlockType.Paragraph), r.blocks.map { it.type })
        assertEquals(r.blocks[2].id, r.focusId)
    }

    @Test
    fun indent_staysBetweenZeroAndMax() {
        var blocks = listOf(bullet("a", "x"))
        repeat(10) { blocks = changeIndent(blocks, "a", +1) }
        assertEquals(MAX_INDENT, blocks[0].indent)
        repeat(10) { blocks = changeIndent(blocks, "a", -1) }
        assertEquals(0, blocks[0].indent)
    }

    @Test
    fun bold_onSelection_thenAgain_removesIt() {
        val once = toggleStyle(selected("hello world", 0, 5), SpanStyles.BOLD)
        assertEquals(listOf(Span(0, 5, SpanStyles.BOLD)), once.spans)
        val twice = toggleStyle(once, SpanStyles.BOLD)
        assertEquals(emptyList<Span>(), twice.spans)
    }

    @Test
    fun bold_onPartlyBoldSelection_boldsAllOfIt() {
        val block = selected("hello world", 0, 11, listOf(Span(0, 5, SpanStyles.BOLD)))
        assertEquals(listOf(Span(0, 11, SpanStyles.BOLD)), toggleStyle(block, SpanStyles.BOLD).spans)
    }

    @Test
    fun unbold_middleOfBoldWord_splitsIt() {
        val block = selected("abcdef", 2, 4, listOf(Span(0, 6, SpanStyles.BOLD)))
        assertEquals(listOf(Span(0, 2, SpanStyles.BOLD), Span(4, 6, SpanStyles.BOLD)), toggleStyle(block, SpanStyles.BOLD).spans)
    }

    @Test
    fun newColor_replacesOldColor() {
        val block = selected("abcdef", 0, 6, listOf(Span(0, 6, SpanStyles.COLOR, "red")))
        assertEquals(listOf(Span(0, 6, SpanStyles.COLOR, "teal")), toggleStyle(block, SpanStyles.COLOR, "teal").spans)
    }

    @Test
    fun nothingSelected_changesNothing() {
        val block = selected("abc", 1, 1)
        assertEquals(block, toggleStyle(block, SpanStyles.ITALIC))
    }

    // ---------------- Typed shortcuts ----------------

    @Test
    fun dashSpace_makesBullet() {
        val r = applyTextChange(listOf(para("a", "-")), "a", TextFieldValue("- ", TextRange(2)))
        assertEquals(EditorBlockType.Bullet, r.blocks[0].type)
        assertEquals("", r.blocks[0].value.text)
    }

    @Test
    fun hashEnter_makesHeading() {
        val r = applyTextChange(listOf(para("a", "#")), "a", TextFieldValue("#\n", TextRange(2)))
        assertEquals(1, r.blocks.size)
        assertEquals(EditorBlockType.Heading, r.blocks[0].type)
    }

    @Test
    fun checkedBox_makesTickedChecklist() {
        val r = applyTextChange(listOf(para("a", "[x]")), "a", TextFieldValue("[x] ", TextRange(4)))
        assertEquals(EditorBlockType.Checklist, r.blocks[0].type)
        assertEquals(true, r.blocks[0].checked)
    }

    @Test
    fun threeDashes_makeDividerAndNewLine() {
        val r = applyTextChange(listOf(para("a", "---")), "a", TextFieldValue("---\n", TextRange(4)))
        assertEquals(listOf(EditorBlockType.Divider, EditorBlockType.Paragraph), r.blocks.map { it.type })
        assertEquals(r.blocks[1].id, r.focusId)
    }

    @Test
    fun dashInsideSentence_isJustText() {
        val r = applyTextChange(listOf(para("a", "a -")), "a", TextFieldValue("a - ", TextRange(4)))
        assertEquals(EditorBlockType.Paragraph, r.blocks[0].type)
        assertEquals("a - ", r.blocks[0].value.text)
    }

    @Test
    fun backspaceRightAfterShortcut_bringsCharactersBack() {
        val bullet = applyTextChange(listOf(para("a", "-")), "a", TextFieldValue("- ", TextRange(2))).blocks
        val r = backspaceAtStart(bullet, "a")!!
        assertEquals(EditorBlockType.Paragraph, r.blocks[0].type)
        assertEquals("- ", r.blocks[0].value.text)
    }

    @Test
    fun shortcutInHeading_isIgnored() {
        val heading = EditorBlock(id = "h", type = EditorBlockType.Heading, value = TextFieldValue("-"))
        val r = applyTextChange(listOf(heading), "h", TextFieldValue("- ", TextRange(2)))
        assertEquals("- ", r.blocks[0].value.text)
    }

    @Test
    fun listen_readsTitleThenTextLines_skippingDividersAndEmptyLines() {
        val blocks = listOf(para("a", "First"), divider("d"), para("b", "   "), para("c", "Last"))
        val pieces = speechPieces("My note", blocks)
        assertEquals(listOf(TITLE_PIECE_ID, "a", "c"), pieces.map { it.id })
        assertEquals("Last", pieces.last().text)
    }

    @Test
    fun listen_emptyNote_hasNothingToRead() {
        assertEquals(emptyList<SpeechPiece>(), speechPieces("", listOf(para("a", ""))))
    }

    @Test
    fun listen_veryLongLine_isSplitButStaysTheSameLine() {
        val pieces = speechPieces("", listOf(para("a", "x".repeat(5000))))
        assertEquals(2, pieces.size)
        assertEquals(listOf("a", "a"), pieces.map { blockIdOf(it.id) })
    }
}
