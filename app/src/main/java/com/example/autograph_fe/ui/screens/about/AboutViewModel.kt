package com.example.autograph_fe.ui.screens.about

import androidx.lifecycle.ViewModel
import com.example.autograph_fe.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class OpenSourceLicense(
    val name: String,
    val license: String,
    val notice: String? = null,
)

data class AboutUiState(
    val versionName: String = BuildConfig.VERSION_NAME,
    val builtWith: List<String> = BUILT_WITH,
    val licenses: List<OpenSourceLicense> = OPEN_SOURCE_LICENSES,
    val showLicenses: Boolean = false,
) {
    companion object {
        val BUILT_WITH = listOf(
            "Kotlin",
            "Jetpack Compose",
            "Material 3",
            "Room",
            "DataStore",
            "WorkManager",
            "Retrofit",
            "OkHttp",
            "Node.js",
            "PostgreSQL",
        )

        val OPEN_SOURCE_LICENSES = listOf(
            OpenSourceLicense("Kotlin", "Apache License 2.0", "JetBrains"),
            OpenSourceLicense("kotlinx.serialization", "Apache License 2.0", "JetBrains"),
            OpenSourceLicense("Jetpack Compose", "Apache License 2.0", "Android Open Source Project"),
            OpenSourceLicense("Material 3 (Compose)", "Apache License 2.0", "Android Open Source Project"),
            OpenSourceLicense("AndroidX Core KTX", "Apache License 2.0", "Android Open Source Project"),
            OpenSourceLicense("AndroidX Activity Compose", "Apache License 2.0", "Android Open Source Project"),
            OpenSourceLicense("AndroidX Lifecycle", "Apache License 2.0", "Android Open Source Project"),
            OpenSourceLicense("AndroidX Navigation Compose", "Apache License 2.0", "Android Open Source Project"),
            OpenSourceLicense("AndroidX Room", "Apache License 2.0", "Android Open Source Project"),
            OpenSourceLicense("AndroidX DataStore", "Apache License 2.0", "Android Open Source Project"),
            OpenSourceLicense("AndroidX WorkManager", "Apache License 2.0", "Android Open Source Project"),
            OpenSourceLicense(
                "AndroidX Credentials",
                "Apache License 2.0",
                "Underlying Play Services binaries are governed by the Android SDK License",
            ),
            OpenSourceLicense("Google Identity (googleid)", "Apache License 2.0", "Google"),
            OpenSourceLicense("Firebase Cloud Messaging", "Apache License 2.0", "firebase/firebase-android-sdk"),
            OpenSourceLicense("Retrofit", "Apache License 2.0", "Square / Block, Inc."),
            OpenSourceLicense("OkHttp", "Apache License 2.0", "Square / Block, Inc."),
            OpenSourceLicense("Moshi", "Apache License 2.0", "Square / Block, Inc."),
            OpenSourceLicense("Inter", "SIL Open Font License 1.1", "Rasmus Andersson (rsms/inter)"),
            OpenSourceLicense("Source Serif 4", "SIL Open Font License 1.1", "Adobe Fonts (adobe-fonts/source-serif)"),
            OpenSourceLicense(
                "Node.js",
                "MIT License",
                "Core runtime (includes bundled third-party licenses in nodejs/node)",
            ),
            OpenSourceLicense("PostgreSQL", "PostgreSQL License", "PostgreSQL Global Development Group"),
        )
    }
}

class AboutViewModel(
    versionName: String,
) : ViewModel() {

    constructor() : this(BuildConfig.VERSION_NAME)

    private val _uiState = MutableStateFlow(AboutUiState(versionName = versionName))
    val uiState: StateFlow<AboutUiState> = _uiState.asStateFlow()

    fun openLicenses() {
        _uiState.update { it.copy(showLicenses = true) }
    }

    fun closeLicenses() {
        _uiState.update { it.copy(showLicenses = false) }
    }
}
