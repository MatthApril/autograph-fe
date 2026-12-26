package com.example.autograph_fe.data.remote.services

import com.example.autograph_fe.data.remote.dto.ApiResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

typealias SyncRow = Map<String, Any?>
typealias SyncTables = Map<String, List<SyncRow>>

data class PushResult(val accepted: SyncTables, val skipped: SyncTables, val rejected: SyncTables)
data class PullResult(val folders: List<SyncRow>, val notes: List<SyncRow>,
                      val ink_strokes: List<SyncRow>, val cursor: String)

interface SyncService {
    @JvmSuppressWildcards
    @POST("sync/push")
    suspend fun push(@Body changes: SyncTables): ApiResponse<PushResult>
    @GET("sync/pull")
    suspend fun pull(@Query("since") since: String?): ApiResponse<PullResult>
}
