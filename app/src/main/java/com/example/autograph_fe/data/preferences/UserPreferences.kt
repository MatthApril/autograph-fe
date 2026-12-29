package com.example.autograph_fe.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.autograph_fe.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

// Must be at the top level of the file, outside the class: it creates ONE DataStore for the whole app
private val Context.dataStore by preferencesDataStore(name = "user_preferences")

interface RecentSearch {
    val recentSearches: Flow<List<String>>
    suspend fun addRecentSearch(query: String)
    suspend fun removeRecentSearch(query: String)
    suspend fun clearRecentSearches()
}

/** One drawing tool's settings: [color] = RGB Int, [width] = page widths, [opacity] = 0..1. */
data class PenSettings(val color: Int, val width: Float, val opacity: Float) {
    companion object {
        val DefaultPen = PenSettings(color = 0xFF3849B9.toInt(), width = 0.006f, opacity = 1f)
        val DefaultHighlighter = PenSettings(color = 0xFFF2B84B.toInt(), width = 0.03f, opacity = 0.35f)
    }
}

enum class EditorTextSize(val storageKey: String) {
    Small("small"),
    Medium("medium"),
    Large("large");

    companion object {
        fun fromKey(raw: String?): EditorTextSize =
            entries.firstOrNull { it.storageKey == raw } ?: Medium
    }
}

enum class EditorFont(val storageKey: String) {
    Inter("inter"),
    SourceSerif("source_serif");

    companion object {
        fun fromKey(raw: String?): EditorFont =
            entries.firstOrNull { it.storageKey == raw } ?: Inter
    }
}

class UserPreferences(private val context: Context) : RecentSearch {

    private object Keys {
        val HAS_SEEN_ONBOARDING = booleanPreferencesKey("has_seen_onboarding")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val EDITOR_TEXT_SIZE = stringPreferencesKey("editor_text_size")
        val EDITOR_FONT = stringPreferencesKey("editor_font")
        val RULED_LINES = booleanPreferencesKey("ruled_lines")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val RECENT_SEARCHES_MAX = intPreferencesKey("recent_searches_max")
        val SYNC_CURSOR = stringPreferencesKey("sync_cursor")
        val LAST_SYNC = longPreferencesKey("last_sync")
        val INITIAL_DATA_LOADED = booleanPreferencesKey("initial_data_loaded")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_EMAIL = stringPreferencesKey("profile_email")
        val PROFILE_PHOTO_URI = stringPreferencesKey("profile_photo_uri")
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

    suspend fun clearDarkTheme() {
        context.dataStore.edit { prefs -> prefs.remove(Keys.DARK_THEME) }
    }

    val editorTextSize: Flow<EditorTextSize> = context.dataStore.data
        .map { prefs -> EditorTextSize.fromKey(prefs[Keys.EDITOR_TEXT_SIZE]) }

    val editorFont: Flow<EditorFont> = context.dataStore.data
        .map { prefs -> EditorFont.fromKey(prefs[Keys.EDITOR_FONT]) }

    val ruledLines: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[Keys.RULED_LINES] ?: false }

    suspend fun setEditorTextSize(size: EditorTextSize) {
        context.dataStore.edit { prefs -> prefs[Keys.EDITOR_TEXT_SIZE] = size.storageKey }
    }

    suspend fun setEditorFont(font: EditorFont) {
        context.dataStore.edit { prefs -> prefs[Keys.EDITOR_FONT] = font.storageKey }
    }

    suspend fun setRuledLines(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.RULED_LINES] = enabled }
    }

    // ---------------- Profile (saved on login & editable offline) ----------------

    val profile: Flow<UserProfile?> = context.dataStore.data.map { prefs ->
        val name = prefs[Keys.PROFILE_NAME]
        val email = prefs[Keys.PROFILE_EMAIL]
        val photoUri = prefs[Keys.PROFILE_PHOTO_URI]
        if (name == null && email == null && photoUri == null) null
        else UserProfile(
            name = name.orEmpty(),
            email = email.orEmpty(),
            photoUri = photoUri,
        )
    }

    suspend fun saveProfile(name: String, email: String, photoUri: String?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PROFILE_NAME] = name
            prefs[Keys.PROFILE_EMAIL] = email
            if (photoUri != null) prefs[Keys.PROFILE_PHOTO_URI] = photoUri
            else prefs.remove(Keys.PROFILE_PHOTO_URI)
        }
    }

    suspend fun updateProfile(name: String, photoUri: String?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PROFILE_NAME] = name
            if (photoUri != null) prefs[Keys.PROFILE_PHOTO_URI] = photoUri
            else prefs.remove(Keys.PROFILE_PHOTO_URI)
        }
    }

    val syncCursor: Flow<String?> = context.dataStore.data.map { it[Keys.SYNC_CURSOR] }
    val lastSync: Flow<Long?> = context.dataStore.data.map { it[Keys.LAST_SYNC] }
    private val _syncInProgress = MutableStateFlow(false)
    val syncInProgress: Flow<Boolean> = _syncInProgress.asStateFlow()
    val initialDataLoaded: Flow<Boolean> = context.dataStore.data
        .map { it[Keys.INITIAL_DATA_LOADED] ?: false }
    suspend fun setSyncInProgress(value: Boolean) {
        _syncInProgress.value = value
    }
    suspend fun setInitialDataLoaded(value: Boolean) {
        context.dataStore.edit { it[Keys.INITIAL_DATA_LOADED] = value }
    }
    suspend fun saveSync(cursor: String) {
        context.dataStore.edit {
            it[Keys.SYNC_CURSOR] = cursor
            it[Keys.LAST_SYNC] = System.currentTimeMillis()
        }
    }

    suspend fun clearAccountData() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.SYNC_CURSOR)
            prefs.remove(Keys.LAST_SYNC)
            prefs.remove(Keys.INITIAL_DATA_LOADED)
            prefs.remove(Keys.PROFILE_NAME)
            prefs.remove(Keys.PROFILE_EMAIL)
            prefs.remove(Keys.PROFILE_PHOTO_URI)
            prefs.remove(Keys.RECENT_SEARCHES)
        }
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

    override val recentSearches: Flow<List<String>> = context.dataStore.data.map { prefs ->
        decodeSearches(prefs[Keys.RECENT_SEARCHES])
    }

    override suspend fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        context.dataStore.edit { prefs ->
            val max = (prefs[Keys.RECENT_SEARCHES_MAX] ?: DEFAULT_MAX_RECENT_SEARCHES).coerceAtLeast(1)
            val current = decodeSearches(prefs[Keys.RECENT_SEARCHES])
            val updated = buildList {
                add(trimmed)
                current.filterNot { it.equals(trimmed, ignoreCase = true) }.forEach { add(it) }
            }.take(max)
            prefs[Keys.RECENT_SEARCHES] = Json.encodeToString(updated)
        }
    }

    override suspend fun removeRecentSearch(query: String) {
        context.dataStore.edit { prefs ->
            val updated = decodeSearches(prefs[Keys.RECENT_SEARCHES])
                .filterNot { it.equals(query, ignoreCase = true) }
            prefs[Keys.RECENT_SEARCHES] = Json.encodeToString(updated)
        }
    }

    override suspend fun clearRecentSearches() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.RECENT_SEARCHES)
        }
    }

    private fun decodeSearches(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            Json.decodeFromString<List<String>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        const val DEFAULT_MAX_RECENT_SEARCHES = 10
    }
}
