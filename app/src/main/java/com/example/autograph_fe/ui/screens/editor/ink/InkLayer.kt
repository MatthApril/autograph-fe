package com.example.autograph_fe.ui.screens.editor.ink

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.example.autograph_fe.data.model.InkStroke
import com.example.autograph_fe.ui.screens.editor.InkTool

// ============ 1. Drawing the ink (the clear plastic sheet) ============

/** Keeps each saved stroke's Path, so 150 strokes aren't rebuilt 60 times a second. */
private class PathCache {
    private var pageWidth = 0f
    private val paths = HashMap<String, Path>()

    fun get(stroke: InkStroke, pageWidthPx: Float): Path {
        if (pageWidthPx != pageWidth) {      // screen rotated or resized: rebuild all
            paths.clear()
            pageWidth = pageWidthPx
        }
        return paths.getOrPut(stroke.id) { strokePath(stroke.points, pageWidthPx) }
    }
}

/**
 * Draws saved strokes, then strokes still being saved, then the live one.
 * Must be the size of the whole page (Modifier.matchParentSize() inside the scrolling Box).
 */
@Composable
fun InkCanvas(
    strokes: List<InkStroke>,
    live: LiveStroke,
    liveColor: Int,      // ARGB with opacity
    liveWidth: Float,    // page widths
    modifier: Modifier = Modifier,
) {
    val cache = remember { PathCache() }
    Canvas(modifier) {
        val pageWidth = size.width
        strokes.forEach { drawInk(cache.get(it, pageWidth), it.color, it.width * pageWidth) }
        live.waiting.forEach { drawInk(strokePath(it.points, pageWidth), it.color, it.width * pageWidth) }
        if (live.points.isNotEmpty()) drawInk(livePath(live.points), liveColor, liveWidth * pageWidth)
    }
}

private fun DrawScope.drawInk(path: Path, color: Int, widthPx: Float) {
    drawPath(
        path = path,
        color = Color(color),
        style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

// ============ 2. Touch: 1 finger draws, 2 fingers scroll ============

/**
 * Put this on the OUTER box that does NOT scroll (the "window"), only in Draw mode.
 * Page position = finger position + how far the page is scrolled.
 * PointerEventPass.Initial = we see touches BEFORE the text fields and the scroll do, and keep them.
 */
fun Modifier.inkInput(
    enabled: Boolean,
    tool: InkTool,
    scroll: ScrollState,
    live: LiveStroke,
    onStrokeEnd: () -> Unit,
    onErase: (Offset) -> Unit,     // page pixels
    onEraseEnd: () -> Unit,
): Modifier = if (!enabled) this else pointerInput(tool, scroll) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        down.consume()
        val erasing = tool == InkTool.Eraser
        fun page(p: Offset) = Offset(p.x, p.y + scroll.value)

        if (erasing) onErase(page(down.position)) else live.start(page(down.position), down.uptimeMillis)

        var scrolling = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val pressed = event.changes.filter { it.pressed }
            if (pressed.isEmpty()) break                       // every finger lifted

            if (pressed.size >= 2) {
                // Second finger: this is a scroll. Drop the half-drawn line.
                if (!scrolling) {
                    scrolling = true
                    live.cancel()
                }
                val dy = pressed.map { it.position.y - it.previousPosition.y }.average().toFloat()
                scroll.dispatchRawDelta(-dy)                   // fingers up = page moves down
            } else if (!scrolling) {
                val finger = pressed.first()
                if (erasing) onErase(page(finger.position)) else live.add(page(finger.position), finger.uptimeMillis)
            }
            event.changes.forEach { it.consume() }
        }

        when {
            erasing -> onEraseEnd()
            !scrolling -> onStrokeEnd()
        }
    }
}
