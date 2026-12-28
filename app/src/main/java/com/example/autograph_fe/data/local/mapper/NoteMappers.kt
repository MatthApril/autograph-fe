package com.example.autograph_fe.data.local.mapper

import android.util.Log
import com.example.autograph_fe.data.local.entity.NoteEntity
import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.model.NoteContentCodec
import com.example.autograph_fe.data.model.UnsupportedContentVersionException

/**
 * A note from a newer app version gets empty content here instead of crashing the list.
 * The editor will show "Update the app" for it later.
 */
fun NoteEntity.toNote(): Note {
    val content = try {
        NoteContentCodec.parse(contentJson)
    } catch (e: UnsupportedContentVersionException) {
        NoteContentCodec.empty()
    } catch (e: Exception) {
        Log.w("NoteMappers", "Unreadable content_json for note $id", e)
        NoteContentCodec.empty()
    }
    return Note(
        id = id,
        folderId = folderId,
        title = title,
        content = content,
        plainText = plainText,
        hasInk = hasInk,
        hasImage = hasImage,
        isFavorite = isFavorite,
        pinnedAt = pinnedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
    )
}

fun Note.toEntity(pendingSync: Boolean, deletedAt: Long?): NoteEntity = NoteEntity(
    id = id,
    folderId = folderId,
    title = title,
    contentJson = NoteContentCodec.toJson(content),
    plainText = plainText,
    hasInk = hasInk,
    hasImage = hasImage,
    isFavorite = isFavorite,
    pinnedAt = pinnedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    pendingSync = pendingSync,
)
