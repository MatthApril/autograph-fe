package com.example.autograph_fe.data.repository.note

import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.model.NoteContent
import kotlinx.coroutines.flow.Flow

const val TRASH_RETENTION_DAYS = 30
const val TRASH_URGENT_DAYS = 5
const val DAY_MS = 24L * 60 * 60 * 1000L
const val TRASH_RETENTION_MS = TRASH_RETENTION_DAYS * DAY_MS

enum class DeleteForeverResult { Deleted, SyncingFirst, NotFound }

data class EmptyTrashResult(
    val deletedCount: Int,
    val pendingCount: Int,
)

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
    fun observeDeleted(): Flow<List<Note>>
    fun observeDeletedCount(): Flow<Int>

    suspend fun getNote(id: String): Note?

    /** Creates an empty note and returns its new id. */
    suspend fun createNote(folderId: String? = null): String

    /** Editor autosave. Keeps pin, favorite, ink, folder and creation time as they are. */
    suspend fun saveNote(id: String, title: String, content: NoteContent)

    suspend fun setPinned(id: String, pinned: Boolean)
    suspend fun setFavorite(id: String, favorite: Boolean)
    suspend fun moveToFolder(id: String, folderId: String?)

    /** Soft delete: the note disappears from every list and enters Recently deleted. */
    suspend fun delete(id: String)

    /** Restores a soft-deleted note; clears folder_id if its folder was deleted. */
    suspend fun restore(id: String)

    /** Permanently deletes a soft-deleted note (respects pending_sync for signed-in accounts). */
    suspend fun deleteForever(id: String, isGuest: Boolean): DeleteForeverResult

    /** Permanently deletes all notes in Recently deleted (respects pending_sync for signed-in accounts). */
    suspend fun emptyDeleted(isGuest: Boolean): EmptyTrashResult

    /** Permanently deletes notes deleted 30+ days ago (respects pending_sync for signed-in accounts). */
    suspend fun purgeExpired(isGuest: Boolean): EmptyTrashResult
}
