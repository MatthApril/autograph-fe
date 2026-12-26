package com.example.autograph_fe.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class TokenManager(private val secureTokenStorage: SecureTokenStorage) {
    private val _accessToken = MutableStateFlow<String?>(null)
    val accessToken = _accessToken.asStateFlow()
    fun getAccessToken() = _accessToken.value

    // The same monitor protects refresh, login and logout.
    suspend fun saveTokens(accessToken: String, refreshToken: String) = withContext(Dispatchers.IO) {
        synchronized(this@TokenManager) {
            secureTokenStorage.saveRefreshToken(refreshToken)
            _accessToken.value = accessToken
        }
    }
    suspend fun getRefreshToken() = withContext(Dispatchers.IO) { readRefreshToken() }
    @Synchronized fun readRefreshToken(): String? = secureTokenStorage.getRefreshToken()
    @Synchronized fun replaceAccessToken(token: String) { _accessToken.value = token }
    suspend fun updateAccessToken(accessToken: String) { replaceAccessToken(accessToken) }
    suspend fun clear() = withContext(Dispatchers.IO) {
        synchronized(this@TokenManager) {
            secureTokenStorage.clearRefreshToken()
            _accessToken.value = null
        }
    }
}
