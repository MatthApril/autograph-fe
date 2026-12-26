package com.example.autograph_fe.data.remote

import android.content.Context
import com.example.autograph_fe.AutographApp
import com.example.autograph_fe.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

object RetrofitClient {
    val moshi: Moshi by lazy { Moshi.Builder().add(KotlinJsonAdapterFactory()).build() }
    private lateinit var publicClient: Retrofit
    private lateinit var protectedClient: Retrofit
    fun initialize(context: Context) {
        if (::publicClient.isInitialized) return
        val tokens = (context.applicationContext as AutographApp).tokenManager
        fun build(client: OkHttpClient) = Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi).withNullSerialization())
            .build()
        publicClient = build(OkHttpClient())
        protectedClient = build(OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokens))
            .authenticator(RefreshAuthenticator(tokens, publicClient.create(RefreshService::class.java)))
            .build())
    }
    val retrofit: Retrofit get() = publicClient
    val authenticated: Retrofit get() = protectedClient
}
