package com.example.autograph_fe.data.remote.services

import com.example.autograph_fe.data.remote.dto.ApiResponse
import com.example.autograph_fe.data.remote.dto.UserDto
import okhttp3.MultipartBody
import retrofit2.http.*

interface ProfileService {
    @GET("profile") suspend fun get(): ApiResponse<UserDto>
    @PATCH("profile") suspend fun update(@Body body: Map<String, String>): ApiResponse<UserDto>
    @Multipart @POST("profile/picture")
    suspend fun picture(@Part picture: MultipartBody.Part): ApiResponse<UserDto>
    @DELETE("profile/picture") suspend fun deletePicture(): ApiResponse<UserDto>
    @PATCH("profile/password") suspend fun password(@Body body: Map<String, String>): ApiResponse<Unit>
}
