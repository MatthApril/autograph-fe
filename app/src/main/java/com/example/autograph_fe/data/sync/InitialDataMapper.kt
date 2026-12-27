package com.example.autograph_fe.data.sync

import com.example.autograph_fe.data.remote.services.RemoteFolderDto
import com.example.autograph_fe.data.remote.services.RemoteNoteDto
import com.example.autograph_fe.data.remote.services.SyncRow

internal fun RemoteFolderDto.toSyncRow(): SyncRow = mapOf(
    "id" to id, "name" to name, "color" to color, "icon" to icon,
    "sort_order" to sort_order, "created_at" to created_at,
    "updated_at" to updated_at, "deleted_at" to deleted_at,
)

internal fun RemoteNoteDto.toSyncRow(): SyncRow = mapOf(
    "id" to id, "folder_id" to folder_id, "title" to title,
    "content" to content, "plain_text" to plain_text, "has_ink" to has_ink,
    "has_image" to has_image, "is_favorite" to is_favorite,
    "pinned_at" to pinned_at, "created_at" to created_at,
    "updated_at" to updated_at, "deleted_at" to deleted_at,
)
