package com.example.autograph_fe.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.autograph_fe.data.local.entity.NoteEntity
import kotlinx.coroutines.flow.Flow

/** Every list query skips soft-deleted notes (`deleted_at IS NULL`). Only the repository uses this. */
@Dao
interface NoteDao {

    @Query("SELECT * FROM notes WHERE id = :id AND deleted_at IS NULL")
    fun observeById(id: String): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE id = :id AND deleted_at IS NULL")
    suspend fun getById(id: String): NoteEntity?

    @Query(
        """
        SELECT * FROM notes
        WHERE deleted_at IS NULL AND pinned_at IS NOT NULL
        ORDER BY pinned_at DESC
        """
    )
    fun observePinned(): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT * FROM notes
        WHERE deleted_at IS NULL
        ORDER BY updated_at DESC
        LIMIT :limit
        """
    )
    fun observeRecent(limit: Int): Flow<List<NoteEntity>>

    /** Each flag, when true, adds its condition. All false = every note. */
    @Query(
        """
        SELECT * FROM notes
        WHERE deleted_at IS NULL
          AND (:favoritesOnly = 0 OR is_favorite = 1)
          AND (:withInkOnly = 0 OR has_ink = 1)
          AND (:withImagesOnly = 0 OR has_image = 1)
        ORDER BY updated_at DESC
        """
    )
    fun observeFiltered(
        favoritesOnly: Boolean,
        withInkOnly: Boolean,
        withImagesOnly: Boolean,
    ): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT * FROM notes
        WHERE deleted_at IS NULL AND folder_id = :folderId
        ORDER BY updated_at DESC
        """
    )
    fun observeInFolder(folderId: String): Flow<List<NoteEntity>>

    @Query(
        """
        SELECT * FROM notes
        WHERE deleted_at IS NULL
          AND (title LIKE '%' || :query || '%' OR plain_text LIKE '%' || :query || '%')
        ORDER BY updated_at DESC
        """
    )
    fun search(query: String): Flow<List<NoteEntity>>

    @Upsert
    suspend fun upsert(note: NoteEntity)

    /**
     * Editor autosave. Changes only the content columns, in one statement, so a pin or
     * favorite toggled meanwhile isn't overwritten. Returns rows changed (0 = no such live note).
     */
    @Query(
        """
        UPDATE notes
        SET title = :title, content_json = :contentJson, plain_text = :plainText,
            has_image = :hasImage, updated_at = MAX(:now, updated_at + 1), pending_sync = 1
        WHERE id = :id AND deleted_at IS NULL
        """
    )
    suspend fun updateContent(
        id: String,
        title: String,
        contentJson: String,
        plainText: String,
        hasImage: Boolean,
        now: Long,
    ): Int

    @Query("UPDATE notes SET deleted_at = :now, updated_at = MAX(:now, updated_at + 1), pending_sync = 1 WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    /** [pinnedAt] null = unpin. */
    @Query("UPDATE notes SET pinned_at = :pinnedAt, updated_at = MAX(:now, updated_at + 1), pending_sync = 1 WHERE id = :id")
    suspend fun setPinned(id: String, pinnedAt: Long?, now: Long)

    @Query("UPDATE notes SET is_favorite = :fav, updated_at = MAX(:now, updated_at + 1), pending_sync = 1 WHERE id = :id")
    suspend fun setFavorite(id: String, fav: Boolean, now: Long)

    /** The pen icon on Home cards and the "With drawings" filter read this. */
    @Query("UPDATE notes SET has_ink = :hasInk, updated_at = MAX(:now, updated_at + 1), pending_sync = 1 WHERE id = :id")
    suspend fun setHasInk(id: String, hasInk: Boolean, now: Long)

    @Query("UPDATE notes SET folder_id = :folderId, updated_at = MAX(:now, updated_at + 1), pending_sync = 1 WHERE id = :id AND deleted_at IS NULL")
    suspend fun setFolder(id: String, folderId: String?, now: Long)

    @Query("UPDATE notes SET folder_id = NULL, updated_at = MAX(:now, updated_at + 1), pending_sync = 1 WHERE folder_id = :folderId AND deleted_at IS NULL")
    suspend fun clearFolder(folderId: String, now: Long)

    /** Rows waiting to be sent to the server, deleted ones included. */
    @Query("SELECT * FROM notes WHERE pending_sync = 1")
    suspend fun getPending(): List<NoteEntity>

    /**
     * Clears `pending_sync` only if the row wasn't edited after it was sent
     * (same [updatedAt]), so a newer local edit isn't lost. Returns rows changed (0 or 1).
     */
    @Query("UPDATE notes SET pending_sync = 0 WHERE id = :id AND updated_at = :updatedAt")
    suspend fun markSynced(id: String, updatedAt: Long): Int

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getForSync(id: String): NoteEntity?

    @Query("UPDATE notes SET folder_id = NULL WHERE folder_id = :folderId")
    suspend fun detachDeletedFolder(folderId: String)

    // ---------------- Recently deleted (Trash) ----------------

    @Query(
        """
        SELECT * FROM notes
        WHERE deleted_at IS NOT NULL AND deleted_at > :cutoff
        ORDER BY deleted_at DESC
        """
    )
    fun observeDeleted(cutoff: Long): Flow<List<NoteEntity>>

    @Query("SELECT COUNT(*) FROM notes WHERE deleted_at IS NOT NULL AND deleted_at > :cutoff")
    fun observeDeletedCount(cutoff: Long): Flow<Int>

    @Query(
        """
        UPDATE notes
        SET deleted_at = NULL,
            folder_id = CASE
                WHEN folder_id IS NOT NULL AND NOT EXISTS (
                    SELECT 1 FROM folders WHERE id = notes.folder_id AND deleted_at IS NULL
                ) THEN NULL
                ELSE folder_id
            END,
            updated_at = MAX(:now, updated_at + 1),
            pending_sync = 1
        WHERE id = :id AND deleted_at IS NOT NULL
        """
    )
    suspend fun restore(id: String, now: Long): Int

    @Query("DELETE FROM notes WHERE id = :id AND deleted_at IS NOT NULL AND pending_sync = 0")
    suspend fun deleteForeverIfSynced(id: String): Int

    @Query("DELETE FROM notes WHERE id = :id AND deleted_at IS NOT NULL")
    suspend fun deleteForever(id: String): Int

    @Query("DELETE FROM notes WHERE deleted_at IS NOT NULL AND pending_sync = 0")
    suspend fun emptyDeletedIfSynced(): Int

    @Query("DELETE FROM notes WHERE deleted_at IS NOT NULL")
    suspend fun emptyDeleted(): Int

    @Query("SELECT COUNT(*) FROM notes WHERE deleted_at IS NOT NULL AND pending_sync = 1")
    suspend fun countPendingDeleted(): Int

    @Query("DELETE FROM notes WHERE deleted_at IS NOT NULL AND deleted_at <= :cutoff AND pending_sync = 0")
    suspend fun purgeExpiredIfSynced(cutoff: Long): Int

    @Query("DELETE FROM notes WHERE deleted_at IS NOT NULL AND deleted_at <= :cutoff")
    suspend fun purgeExpired(cutoff: Long): Int

    @Query("SELECT COUNT(*) FROM notes WHERE deleted_at IS NOT NULL AND deleted_at <= :cutoff AND pending_sync = 1")
    suspend fun countPendingExpired(cutoff: Long): Int
}
