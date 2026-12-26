package com.example.autograph_fe.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Upsert
import androidx.room.Query
import com.example.autograph_fe.data.local.entity.InkStrokeEntity
import kotlinx.coroutines.flow.Flow

/** Only the ink repository uses this. Deleted strokes stay as rows (deleted_at set) so undo and sync work. */
@Dao
interface InkStrokeDao {

    @Query("SELECT * FROM ink_strokes WHERE note_id = :noteId AND deleted_at IS NULL ORDER BY z_index, created_at")
    fun observeForNote(noteId: String): Flow<List<InkStrokeEntity>>

    @Insert
    suspend fun insert(stroke: InkStrokeEntity)

    /** One above the highest stroke so far, so new strokes are drawn on top. */
    @Query("SELECT COALESCE(MAX(z_index), -1) + 1 FROM ink_strokes WHERE note_id = :noteId")
    suspend fun nextZIndex(noteId: String): Int

    @Query("UPDATE ink_strokes SET deleted_at = :now, updated_at = MAX(:now, updated_at + 1), pending_sync = 1 WHERE id IN (:ids)")
    suspend fun softDelete(ids: List<String>, now: Long)

    @Query("UPDATE ink_strokes SET deleted_at = NULL, updated_at = MAX(:now, updated_at + 1), pending_sync = 1 WHERE id IN (:ids)")
    suspend fun restore(ids: List<String>, now: Long)

    @Query("SELECT COUNT(*) FROM ink_strokes WHERE note_id = :noteId AND deleted_at IS NULL")
    suspend fun countForNote(noteId: String): Int

    @Query("SELECT * FROM ink_strokes WHERE id = :id")
    suspend fun getForSync(id: String): InkStrokeEntity?

    @Query("SELECT * FROM ink_strokes WHERE pending_sync = 1")
    suspend fun getPending(): List<InkStrokeEntity>

    @Query("UPDATE ink_strokes SET pending_sync = 0 WHERE id = :id AND updated_at = :updatedAt")
    suspend fun markSynced(id: String, updatedAt: Long): Int

    @Upsert
    suspend fun upsert(stroke: InkStrokeEntity)
}
