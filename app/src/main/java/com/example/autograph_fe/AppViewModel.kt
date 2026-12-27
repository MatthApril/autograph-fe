package com.example.autograph_fe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.autograph_fe.auth.TokenManager
import com.example.autograph_fe.data.local.AppDatabase
import com.example.autograph_fe.data.preferences.UserPreferences
import com.example.autograph_fe.data.repository.auth.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.example.autograph_fe.data.sync.SyncScheduler

class AppViewModel(
    private val userPreferences: UserPreferences,
    private val tokenManager: TokenManager,
    private val database: AppDatabase,
    private val authRepository: AuthRepository,
    private val app: AutographApp,
) : ViewModel() {

    enum class SessionState { RESTORING, AUTHENTICATED, GUEST, SIGNED_OUT }

    private val _sessionState = kotlinx.coroutines.flow.MutableStateFlow(SessionState.RESTORING)
    val sessionState: StateFlow<SessionState> = _sessionState
    private val _isLoggingOut = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isLoggingOut: StateFlow<Boolean> = _isLoggingOut
    private val _logoutError = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val logoutError: StateFlow<String?> = _logoutError

    val darkTheme: StateFlow<Boolean?> = userPreferences.darkTheme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val hasSeenOnboarding: StateFlow<Boolean> = userPreferences.hasSeenOnboarding
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    init {
        viewModelScope.launch {
            authRepository.restoreSession()
                .onSuccess { _sessionState.value = SessionState.AUTHENTICATED }
                .onFailure {
                    tokenManager.clear()
                    val profile = userPreferences.profile.first()
                    _sessionState.value = if (
                        profile?.name.equals("Guest", ignoreCase = true) && profile?.email.isNullOrBlank()
                    ) SessionState.GUEST else SessionState.SIGNED_OUT
                }
        }
    }

    fun setDarkTheme(isDark: Boolean?) {
        viewModelScope.launch {
            if (isDark == null) userPreferences.clearDarkTheme()
            else userPreferences.setDarkTheme(isDark)
        }
    }

    /** Guest sessions are local-only and skip onboarding. */
    fun continueAsGuest(onReady: () -> Unit) {
        viewModelScope.launch {
            userPreferences.saveProfile(name = "Guest", email = "", photoUri = null)
            _sessionState.value = SessionState.GUEST
            onReady()
        }
    }

    /** Sync first so no local edits are discarded by logout. */
    fun logOut(onLoggedOut: () -> Unit) {
        if (_isLoggingOut.value) return
        viewModelScope.launch {
            _isLoggingOut.value = true
            _logoutError.value = null
            try {
                SyncScheduler.cancel(app)
                app.sessionMutex.withLock {
                    // Guests are local-only and have nothing to upload.
                    if (tokenManager.getRefreshToken() != null) {
                        val hasPendingChanges = withContext(Dispatchers.IO) {
                            app.syncRepository.hasPendingChanges()
                        }
                        if (hasPendingChanges) {
                            val synced = withContext(Dispatchers.IO) { app.syncRepository.sync() }
                            check(synced) { "Some changes were rejected by the server." }
                        }
                    }
                    tokenManager.clear()
                    withContext(Dispatchers.IO) { database.clearAllTables() }
                    userPreferences.clearAccountData()
                    _sessionState.value = SessionState.SIGNED_OUT
                }
                onLoggedOut()
            } catch (e: Exception) {
                _logoutError.value = e.message ?: "Could not sync your changes. Please try again."
            } finally {
                _isLoggingOut.value = false
            }
        }
    }

    fun clearLogoutError() { _logoutError.value = null }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as AutographApp
                AppViewModel(
                    userPreferences = app.userPreferences,
                    tokenManager = app.tokenManager,
                    database = app.database,
                    authRepository = app.authRepository,
                    app = app,
                )
            }
        }
    }
}
