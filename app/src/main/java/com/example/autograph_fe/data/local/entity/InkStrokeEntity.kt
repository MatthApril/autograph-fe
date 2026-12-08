package com.example.autograph_fe.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** One drawn stroke = one row. Times are epoch milliseconds. */
@Entity(
    tableName = "ink_strokes",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["note_id"],
            onDelete = ForeignKey.CASCADE,        // a note's strokes go with it
        ),
    ],
    indices = [Index("note_id"), Index("pending_sync")],
)
data class InkStrokeEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "note_id") val noteId: String,
    val tool: String,                             // "pen" | "highlighter"
    val color: String,                            // "#AARRGGBB": AA = opacity
    val width: Float,                             // in page widths
    val points: String,                           // "[x,y,t,x,y,t,...]"
    @ColumnInfo(name = "z_index") val zIndex: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
    @ColumnInfo(name = "pending_sync") val pendingSync: Boolean,
)
