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

    enum class SessionState { RESTORING, AUTHENTICATED, SIGNED_OUT }

    private val _sessionState = kotlinx.coroutines.flow.MutableStateFlow(SessionState.RESTORING)
    val sessionState: StateFlow<SessionState> = _sessionState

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
                    _sessionState.value = SessionState.SIGNED_OUT
                }
        }
    }

    fun setDarkTheme(isDark: Boolean?) {
        viewModelScope.launch {
            if (isDark == null) userPreferences.clearDarkTheme()
            else userPreferences.setDarkTheme(isDark)
        }
    }

    /** Log out (Image 13 step 5): clear tokens -> clearAllTables() -> clear DataStore account data. */
    fun logOut(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            SyncScheduler.cancel(app)
            app.sessionMutex.withLock {
                tokenManager.clear()
                withContext(Dispatchers.IO) { database.clearAllTables() }
                userPreferences.clearAccountData()
                _sessionState.value = SessionState.SIGNED_OUT
            }
            onLoggedOut()
        }
    }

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
