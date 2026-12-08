package com.example.autograph_fe.data.model

object InkTools {
    const val PEN = "pen"
    const val HIGHLIGHTER = "highlighter"
}

/**
 * One saved stroke, the way screens use it.
 * [points] = [x, y, t, x, y, t, ...]: x and y in page widths (0..1), t = ms since the stroke started.
 * [color] = ARGB Int; the alpha part is the opacity. [width] is in page widths.
 */
class InkStroke(
    val id: String,
    val noteId: String,
    val tool: String,
    val color: Int,
    val width: Float,
    val points: FloatArray,
    val zIndex: Int,
)
