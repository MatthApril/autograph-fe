package com.example.autograph_fe.data.repository.note

import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.model.NoteContent
import kotlinx.coroutines.flow.Flow

/**
 * The only way screens and ViewModels reach notes. Lists never include deleted notes.
 * Every write marks the note for sync.
 */
interface NoteRepository {
    fun observeNote(id: String): Flow<Note?>
    fun observePinned(): Flow<List<Note>>
    fun observeRecent(limit: Int = 10): Flow<List<Note>>
    fun observeFiltered(favoritesOnly: Boolean, withInkOnly: Boolean, withImagesOnly: Boolean): Flow<List<Note>>
    fun observeInFolder(folderId: String): Flow<List<Note>>
    fun search(query: String): Flow<List<Note>>

    suspend fun getNote(id: String): Note?

    /** Creates an empty note and returns its new id. */
    suspend fun createNote(folderId: String? = null): String

    /** Editor autosave. Keeps pin, favorite, ink, folder and creation time as they are. */
    suspend fun saveNote(id: String, title: String, content: NoteContent)

    suspend fun setPinned(id: String, pinned: Boolean)
    suspend fun setFavorite(id: String, favorite: Boolean)
    suspend fun moveToFolder(id: String, folderId: String?)

    /** Soft delete: the note disappears from every list. */
    suspend fun delete(id: String)
}
