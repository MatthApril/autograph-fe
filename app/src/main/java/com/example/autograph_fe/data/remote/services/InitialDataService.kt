package com.example.autograph_fe.data.remote.services

import com.example.autograph_fe.data.remote.dto.ApiResponse
import retrofit2.http.GET

data class RemoteFolderDto(
    val id: String,
    val name: String,
    val color: String,
    val icon: String,
    val sort_order: Int,
    val created_at: String,
    val updated_at: String,
    val deleted_at: String?,
)

data class RemoteNoteDto(
    val id: String,
    val folder_id: String?,
    val title: String,
    val content: Map<String, Any?>,
    val plain_text: String,
    val has_ink: Boolean,
    val has_image: Boolean,
    val is_favorite: Boolean,
    val pinned_at: String?,
    val created_at: String,
    val updated_at: String,
    val deleted_at: String?,
)

interface InitialDataService {
    @GET("folders")
    suspend fun getFolders(): ApiResponse<List<RemoteFolderDto>>

    @GET("notes")
    suspend fun getNotes(): ApiResponse<List<RemoteNoteDto>>
}
