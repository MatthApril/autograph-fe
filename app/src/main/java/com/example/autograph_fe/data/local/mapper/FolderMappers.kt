package com.example.autograph_fe.data.local.mapper

import com.example.autograph_fe.data.local.dao.FolderWithCount
import com.example.autograph_fe.data.local.entity.FolderEntity
import com.example.autograph_fe.data.model.Folder

fun FolderWithCount.toFolder(): Folder = Folder(
    id = folder.id,
    name = folder.name,
    color = folder.color,
    icon = folder.icon,
    sortOrder = folder.sortOrder,
    noteCount = noteCount,
    createdAt = folder.createdAt,
    updatedAt = folder.updatedAt,
)

fun Folder.toEntity(pendingSync: Boolean, deletedAt: Long? = null): FolderEntity = FolderEntity(
    id = id,
    name = name,
    color = color,
    icon = icon,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    pendingSync = pendingSync,
)
