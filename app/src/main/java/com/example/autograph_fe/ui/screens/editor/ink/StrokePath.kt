package com.example.autograph_fe.ui.screens.editor.ink

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path

/**
 * Smooth line through the points: a curve from midpoint to midpoint, bending toward each real point.
 * Works for both saved strokes and the live one.
 */
private inline fun smoothPath(count: Int, x: (Int) -> Float, y: (Int) -> Float): Path {
    val path = Path()
    if (count == 0) return path
    path.moveTo(x(0), y(0))
    if (count == 1) {
        path.lineTo(x(0) + 0.01f, y(0))   // a single tap still shows a round dot
        return path
    }
    for (i in 1 until count - 1) {
        val midX = (x(i) + x(i + 1)) / 2f
        val midY = (y(i) + y(i + 1)) / 2f
        path.quadraticTo(x(i), y(i), midX, midY)
    }
    path.lineTo(x(count - 1), y(count - 1))
    return path
}

/** Saved stroke: [points] = [x, y, t, ...] in page widths, times [pageWidthPx] = pixels. */
fun strokePath(points: FloatArray, pageWidthPx: Float): Path =
    smoothPath(points.size / 3, { points[it * 3] * pageWidthPx }, { points[it * 3 + 1] * pageWidthPx })

/** Live stroke: points are already in page pixels. */
fun livePath(points: List<Offset>): Path =
    smoothPath(points.size, { points[it].x }, { points[it].y })
