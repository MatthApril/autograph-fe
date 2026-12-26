
package com.example.autograph_fe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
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
            val isDark = savedDarkTheme ?: isSystemInDarkTheme()   // no choice saved yet: follow the phone

            AutographTheme(darkTheme = isDark) {
                AutographNavHost(
                    hasSeenOnboarding = hasSeenOnboarding,
                    isDarkTheme = isDark,
                    darkThemeMode = savedDarkTheme,
                    onToggleTheme = { appViewModel.setDarkTheme(!isDark) },
                    onSelectThemeMode = { mode -> appViewModel.setDarkTheme(mode) },
                    onLogOut = { onDone -> appViewModel.logOut(onDone) },
                    startDestination = if (BuildConfig.DEBUG && BuildConfig.START_AT_EDITOR)
                        Destination.Home else if (hasSession == true) Destination.Home else Destination.Welcome,
                )
            }
        }
    }
}
