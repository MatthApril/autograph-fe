package com.example.autograph_fe.data.remote.services

import com.example.autograph_fe.data.remote.dto.ApiResponse
import com.example.autograph_fe.data.remote.dto.AccessTokenDto
import com.example.autograph_fe.data.remote.dto.EmailRequest
import com.example.autograph_fe.data.remote.dto.GoogleSignInRequest
import com.example.autograph_fe.data.remote.dto.LoginRequest
import com.example.autograph_fe.data.remote.dto.OtpTimingDto
import com.example.autograph_fe.data.remote.dto.RegisterRequest
import com.example.autograph_fe.data.remote.dto.SessionDto
import com.example.autograph_fe.data.remote.dto.VerifyEmailRequest
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

// Paths match authRoutes.js exactly, with no leading slash, so they're added to the /api/ base URL
interface AuthService {

    @POST("register")
    suspend fun register(@Body body: RegisterRequest): ApiResponse<OtpTimingDto>

    @POST("verify-email")
    suspend fun verifyEmail(@Body body: VerifyEmailRequest): ApiResponse<SessionDto>

    @POST("refresh-otp")
    suspend fun resendOtp(@Body body: EmailRequest): ApiResponse<OtpTimingDto>

    @POST("login")
    suspend fun login(@Body body: LoginRequest): ApiResponse<SessionDto>

    @POST("refresh-token")
    suspend fun refreshToken(@Header("Authorization") authorization: String): ApiResponse<AccessTokenDto>

    @POST("auth/google")
    suspend fun signInWithGoogleService(@Body body: GoogleSignInRequest): ApiResponse<SessionDto>
}
