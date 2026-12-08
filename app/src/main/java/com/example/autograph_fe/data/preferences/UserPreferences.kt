package com.example.autograph_fe.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Must be at the top level of the file, outside the class: it creates ONE DataStore for the whole app
private val Context.dataStore by preferencesDataStore(name = "user_preferences")

/** One drawing tool's settings: [color] = RGB Int, [width] = page widths, [opacity] = 0..1. */
data class PenSettings(val color: Int, val width: Float, val opacity: Float) {
    companion object {
        val DefaultPen = PenSettings(color = 0xFF3849B9.toInt(), width = 0.006f, opacity = 1f)
        val DefaultHighlighter = PenSettings(color = 0xFFF2B84B.toInt(), width = 0.03f, opacity = 0.35f)
    }
}

class UserPreferences(private val context: Context) {

    private object Keys {
        val HAS_SEEN_ONBOARDING = booleanPreferencesKey("has_seen_onboarding")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val hasSeenOnboarding: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[Keys.HAS_SEEN_ONBOARDING] ?: false }

    /** null means the user never chose, so follow the phone's setting. */
    val darkTheme: Flow<Boolean?> = context.dataStore.data
        .map { prefs -> prefs[Keys.DARK_THEME] }

    suspend fun setHasSeenOnboarding() {
        context.dataStore.edit { prefs -> prefs[Keys.HAS_SEEN_ONBOARDING] = true }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.DARK_THEME] = isDark }
    }

    // ---------------- NEW: drawing tool settings ----------------

    /** Saved settings for [tool] ("pen" or "highlighter"), or null if never saved. */
    fun penSettings(tool: String): Flow<PenSettings?> = context.dataStore.data.map { prefs ->
        val color = prefs[intPreferencesKey("${tool}_color")] ?: return@map null
        val width = prefs[floatPreferencesKey("${tool}_width")] ?: return@map null
        val opacity = prefs[floatPreferencesKey("${tool}_opacity")] ?: return@map null
        PenSettings(color, width, opacity)
    }

    suspend fun setPenSettings(tool: String, settings: PenSettings) {
        context.dataStore.edit { prefs ->
            prefs[intPreferencesKey("${tool}_color")] = settings.color
            prefs[floatPreferencesKey("${tool}_width")] = settings.width
            prefs[floatPreferencesKey("${tool}_opacity")] = settings.opacity
        }
    }
}
