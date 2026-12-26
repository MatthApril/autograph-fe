package com.example.autograph_fe.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import androidx.room.Upsert
import com.example.autograph_fe.data.local.entity.FolderEntity
import kotlinx.coroutines.flow.Flow

data class FolderWithCount(
    @Embedded val folder: FolderEntity,
    @ColumnInfo(name = "note_count") val noteCount: Int,
)

@Dao
interface FolderDao {

    @Query(
        """
        SELECT folders.*, COUNT(notes.id) AS note_count
        FROM folders
        LEFT JOIN notes ON notes.folder_id = folders.id AND notes.deleted_at IS NULL
        WHERE folders.deleted_at IS NULL
        GROUP BY folders.id
        ORDER BY folders.sort_order ASC, folders.created_at ASC
        """
    )
    fun observeFolders(): Flow<List<FolderWithCount>>

    @Query(
        """
        SELECT folders.*, COUNT(notes.id) AS note_count
        FROM folders
        LEFT JOIN notes ON notes.folder_id = folders.id AND notes.deleted_at IS NULL
        WHERE folders.id = :id AND folders.deleted_at IS NULL
        GROUP BY folders.id
        """
    )
    fun observeFolder(id: String): Flow<FolderWithCount?>

    @Upsert
    suspend fun upsert(folder: FolderEntity)

    @Query(
        """
        UPDATE folders
        SET name = :name, color = :color, icon = :icon, updated_at = MAX(:now, updated_at + 1), pending_sync = 1
        WHERE id = :id AND deleted_at IS NULL
        """
    )
    suspend fun updateFolder(id: String, name: String, color: String, icon: String, now: Long)

    @Query("UPDATE folders SET deleted_at = :now, updated_at = MAX(:now, updated_at + 1), pending_sync = 1 WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    @Query("SELECT COALESCE(MAX(sort_order), -1) + 1 FROM folders WHERE deleted_at IS NULL")
    suspend fun nextSortOrder(): Int

    @Query("SELECT * FROM folders WHERE id = :id")
    suspend fun getForSync(id: String): FolderEntity?

    @Query("SELECT * FROM folders WHERE pending_sync = 1")
    suspend fun getPending(): List<FolderEntity>

    @Query("UPDATE folders SET pending_sync = 0 WHERE id = :id AND updated_at = :updatedAt")
    suspend fun markSynced(id: String, updatedAt: Long): Int
}
