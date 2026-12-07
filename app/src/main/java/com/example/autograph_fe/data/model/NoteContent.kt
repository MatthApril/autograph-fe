package com.example.autograph_fe.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The body of a note, stored as `content_json`: `{"v":1,"blocks":[...]}`. */
@Serializable
data class NoteContent(
    val v: Int = CURRENT_VERSION,
    val blocks: List<NoteBlock> = emptyList(),
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

/**
 * Inline styling on a block's `text`. [start] is inclusive, [end] exclusive (character indexes).
 * [style] is one of [SpanStyles]; for [SpanStyles.COLOR], [value] is one of [Palette].
 */
@Serializable
data class Span(
    val start: Int,
    val end: Int,
    val style: String,
    val value: String? = null,
)

object SpanStyles {
    const val BOLD = "bold"
    const val ITALIC = "italic"
    const val COLOR = "color"
}

/** Palette names allowed in a color span's `value`. */
object Palette {
    const val INDIGO = "indigo"
    const val AMBER = "amber"
    const val RED = "red"
    const val TEAL = "teal"
    const val GREEN = "green"
}

/** One block of a note. The JSON `"type"` field picks the subclass. */
@Serializable
sealed interface NoteBlock {
    val id: String
}

@Serializable
@SerialName("paragraph")
data class ParagraphBlock(
    override val id: String,
    val text: String,
    val spans: List<Span> = emptyList(),
) : NoteBlock

@Serializable
@SerialName("heading")
data class HeadingBlock(
    override val id: String,
    val level: Int,
    val text: String,
    val spans: List<Span> = emptyList(),
) : NoteBlock

@Serializable
@SerialName("bullet")
data class BulletBlock(
    override val id: String,
    val text: String,
    val indent: Int = 0,
    val spans: List<Span> = emptyList(),
) : NoteBlock

@Serializable
@SerialName("checklist")
data class ChecklistBlock(
    override val id: String,
    val text: String,
    val checked: Boolean = false,
    val spans: List<Span> = emptyList(),
) : NoteBlock

@Serializable
@SerialName("quote")
data class QuoteBlock(
    override val id: String,
    val text: String,
    val spans: List<Span> = emptyList(),
) : NoteBlock

@Serializable
@SerialName("divider")
data class DividerBlock(
    override val id: String,
) : NoteBlock

/** [path] is relative to `filesDir` (e.g. `images/7c2.jpg`); [url] is filled after upload. */
@Serializable
@SerialName("image")
data class ImageBlock(
    override val id: String,
    val path: String,
    val url: String? = null,
    val width: Int,
    val height: Int,
    val caption: String? = null,
) : NoteBlock

@Serializable
@SerialName("table")
data class TableBlock(
    override val id: String,
    val header: Boolean = true,
    val rows: List<List<String>>,
) : NoteBlock

/** [height] is measured in page widths. Strokes live outside the JSON (future `ink_strokes` table). */
@Serializable
@SerialName("drawing_space")
data class DrawingSpaceBlock(
    override val id: String,
    val height: Float,
) : NoteBlock
