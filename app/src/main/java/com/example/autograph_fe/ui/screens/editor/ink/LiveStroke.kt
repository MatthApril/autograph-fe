package com.example.autograph_fe.ui.screens.editor.ink

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.geometry.Offset
import com.example.autograph_fe.data.model.InkStroke

/** Below this many pixels apart, a new point adds nothing visible. Fewer points = smaller rows. */
private const val MIN_GAP_PX = 1.5f

/**
 * The line under your finger RIGHT NOW. Lives in the screen, not the ViewModel:
 * it changes ~60 times a second and only the finished stroke matters to the database.
 */
class LiveStroke {
    /** Points in page pixels. A state list, so the canvas redraws when it changes. */
    val points = mutableStateListOf<Offset>()

    /** Finished strokes still on their way to Room (so they don't blink out for a frame). */
    val waiting = mutableStateListOf<InkStroke>()

    private val times = mutableListOf<Long>()
    private var startTime = 0L

    fun start(p: Offset, timeMs: Long) {
        points.clear()
        times.clear()
        startTime = timeMs
        points += p
        times += 0L
    }

    fun add(p: Offset, timeMs: Long) {
        val last = points.lastOrNull() ?: return
        if ((p - last).getDistance() < MIN_GAP_PX) return
        points += p
        times += timeMs - startTime
    }

    /** Two fingers landed: this was a scroll, not a stroke. */
    fun cancel() {
        points.clear()
        times.clear()
    }

    /**
     * Finger lifted: returns [x, y, t, ...] in page widths (or null if nothing was drawn),
     * keeps a "waiting" copy on screen and clears the live line.
     */
    fun finish(pageWidthPx: Float, color: Int, width: Float): FloatArray? {
        if (points.isEmpty() || pageWidthPx <= 0f) {
            cancel()
            return null
        }
        val out = FloatArray(points.size * 3)
        points.forEachIndexed { i, p ->
            out[i * 3] = p.x / pageWidthPx          // "40% across the page", not "300 px"
            out[i * 3 + 1] = p.y / pageWidthPx
            out[i * 3 + 2] = times[i].toFloat()
        }
        waiting += InkStroke(id = "", noteId = "", tool = "", color = color, width = width, points = out, zIndex = Int.MAX_VALUE)
        cancel()
        return out
    }
}
