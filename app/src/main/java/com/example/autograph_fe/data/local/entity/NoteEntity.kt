package com.example.autograph_fe.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.autograph_fe.data.model.NoteContentCodec

/** One row of the `notes` table. Times are epoch milliseconds; deletes are soft ([deletedAt]). */
@Entity(
    tableName = "notes",
    indices = [
        Index("folder_id"),
        Index("pending_sync"),
        Index("updated_at"),
    ],
)
data class NoteEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,
    // No foreign key yet: the folders table comes later
    @ColumnInfo(name = "folder_id") val folderId: String?,
    @ColumnInfo(name = "title") val title: String = "",
    @ColumnInfo(name = "content_json") val contentJson: String = NoteContentCodec.EMPTY_JSON,
    @ColumnInfo(name = "plain_text") val plainText: String,
    @ColumnInfo(name = "has_ink") val hasInk: Boolean,
    @ColumnInfo(name = "has_image") val hasImage: Boolean,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean,
    @ColumnInfo(name = "pinned_at") val pinnedAt: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
    @ColumnInfo(name = "pending_sync") val pendingSync: Boolean,
)
