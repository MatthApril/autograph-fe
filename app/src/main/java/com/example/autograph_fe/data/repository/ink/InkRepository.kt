package com.example.autograph_fe.data.repository.ink

import com.example.autograph_fe.data.model.InkStroke
import kotlinx.coroutines.flow.Flow

/** The only way screens and ViewModels reach strokes. Every write marks it for sync. */
interface InkRepository {

    /** The note's visible strokes, bottom to top. Updates by itself when strokes change. */
    fun observeStrokes(noteId: String): Flow<List<InkStroke>>

    /** Saves one finished stroke, marks the note as having ink, returns the new id. */
    suspend fun addStroke(noteId: String, tool: String, color: Int, width: Float, points: FloatArray): String

    /** Eraser and undo: hides strokes (soft delete). */
    suspend fun softDelete(noteId: String, ids: List<String>)

    /** Redo, or undoing an erase: brings strokes back. */
    suspend fun restore(noteId: String, ids: List<String>)
}
