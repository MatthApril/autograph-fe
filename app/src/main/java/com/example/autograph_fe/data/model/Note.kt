package com.example.autograph_fe.data.model

/** A note as screens see it. Built from `NoteEntity` with the mappers in `data/local/mapper`. */
data class Note(
    val id: String,
    val folderId: String?,
    val title: String,
    val content: NoteContent,
    val plainText: String,
    val hasInk: Boolean,
    val hasImage: Boolean,
    val isFavorite: Boolean,
    val pinnedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)
