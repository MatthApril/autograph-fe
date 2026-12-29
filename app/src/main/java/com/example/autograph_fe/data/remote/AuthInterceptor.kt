package com.example.autograph_fe.data.remote

import android.util.Log
import com.example.autograph_fe.auth.TokenManager
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.Authenticator
import okhttp3.Route
import okhttp3.Request
import retrofit2.Call
import retrofit2.http.Header
import retrofit2.http.POST
import com.example.autograph_fe.data.remote.dto.ApiResponse
import com.squareup.moshi.Json

data class RefreshDto(@Json(name = "access_token") val accessToken: String)

interface RefreshService {
    @POST("refresh-token")
    fun refresh(@Header("Authorization") bearer: String): Call<ApiResponse<RefreshDto>>
}

class AuthInterceptor(private val tokens: TokenManager) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val access = tokens.getAccessToken()
        Log.d("AutographAuth", "${request.method} ${request.url.encodedPath}: accessTokenPresent=${access != null}")
        return chain.proceed(if (access == null) request else request.newBuilder()
            .header("Authorization", "Bearer $access").build())
    }
}

class RefreshAuthenticator(
    private val tokens: TokenManager,
    private val refreshService: RefreshService,
) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        // Only one retry per request; refresh uses the plain client, not this authenticator.
        if (response.priorResponse != null) {
            Log.w("AutographAuth", "Auth retry already attempted for ${response.request.url.encodedPath}; giving up")
            return null
        }
        return synchronized(tokens) {
            val current = tokens.getAccessToken()
            val sent = response.request.header("Authorization")
            val refresh = tokens.readRefreshToken()
            Log.w("AutographAuth", "401 for ${response.request.url.encodedPath}; refreshTokenPresent=${refresh != null}")
            refresh ?: return@synchronized null
            val token = if (current != null && sent != "Bearer $current") current else {
                val result = refreshService.refresh("Bearer $refresh").execute()
                Log.d("AutographAuth", "refresh-token response=${result.code()}")
                if (!result.isSuccessful) {
                    result.errorBody()?.close()
                    return@synchronized null
                }
                val access = result.body()?.data?.accessToken ?: return@synchronized null
                tokens.replaceAccessToken(access)
                Log.d("AutographAuth", "access token replaced after refresh")
                access
            }
            response.request.newBuilder().header("Authorization", "Bearer $token").build()
        }
    }
}
