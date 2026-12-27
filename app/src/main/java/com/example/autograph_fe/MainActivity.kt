
package com.example.autograph_fe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import com.example.autograph_fe.ui.components.AutographLogo
import androidx.compose.ui.Modifier
import androidx.compose.runtime.produceState
import com.example.autograph_fe.data.sync.SyncScheduler
import kotlinx.coroutines.flow.first
import com.example.autograph_fe.ui.theme.AutographTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.autograph_fe.ui.navigation.AutographNavHost
import com.example.autograph_fe.ui.navigation.Destination

class MainActivity : ComponentActivity() {

    private val appViewModel: AppViewModel by viewModels { AppViewModel.Factory }

    override fun onStart() {
        super.onStart()
        SyncScheduler.periodic(this)
        SyncScheduler.request(this, 0)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            val app = application as AutographApp
            val hasSession by produceState<Boolean?>(null) {
                value = app.tokenManager.getRefreshToken() != null && app.userPreferences.profile.first() != null
            }
            if (hasSession == null) return@setContent
            val savedDarkTheme by appViewModel.darkTheme.collectAsStateWithLifecycle()
            val hasSeenOnboarding by appViewModel.hasSeenOnboarding.collectAsStateWithLifecycle()
            val sessionState by appViewModel.sessionState.collectAsStateWithLifecycle()
            val isLoggingOut by appViewModel.isLoggingOut.collectAsStateWithLifecycle()
            val logoutError by appViewModel.logoutError.collectAsStateWithLifecycle()
            val isDark = savedDarkTheme ?: isSystemInDarkTheme()   // no choice saved yet: follow the phone

            AutographTheme(darkTheme = isDark) {
                if (sessionState == AppViewModel.SessionState.RESTORING) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center,
                    ) {
                        AutographLogo()
                    }
                } else {
                    AutographNavHost(
                        hasSeenOnboarding = hasSeenOnboarding,
                        isDarkTheme = isDark,
                        darkThemeMode = savedDarkTheme,
                        onToggleTheme = { appViewModel.setDarkTheme(!isDark) },
                        onSelectThemeMode = { mode -> appViewModel.setDarkTheme(mode) },
                         onLogOut = { onDone -> appViewModel.logOut(onDone) },
                         isLoggingOut = isLoggingOut,
                         logoutError = logoutError,
                         onDismissLogoutError = appViewModel::clearLogoutError,
                        onContinueAsGuest = { onReady -> appViewModel.continueAsGuest(onReady) },
                        startDestination = if (
                            sessionState == AppViewModel.SessionState.AUTHENTICATED ||
                            sessionState == AppViewModel.SessionState.GUEST
                        )
                            Destination.Home else Destination.Welcome,
                    )
                }
            }
        }
    }
}
