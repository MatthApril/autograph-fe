package com.example.autograph_fe.ui.screens.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.autograph_fe.AutographApp
import com.example.autograph_fe.data.model.UserProfile
import com.example.autograph_fe.data.preferences.EditorFont
import com.example.autograph_fe.data.preferences.EditorTextSize
import com.example.autograph_fe.data.preferences.UserPreferences
import com.example.autograph_fe.data.repository.auth.AuthRepository
import com.example.autograph_fe.data.repository.profile.ProfileRepository
import com.example.autograph_fe.ui.auth.GoogleAuthManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val savedProfile: UserProfile? = null,
    val draftName: String = "",
    val draftPhotoUri: String? = null,
    val isSavingProfile: Boolean = false,
    val profileError: String? = null,
    val isGoogleLoading: Boolean = false,
    val googleError: String? = null,
    val editorTextSize: EditorTextSize = EditorTextSize.Medium,
    val editorFont: EditorFont = EditorFont.Inter,
    val ruledLines: Boolean = false,
) {
    val isGuest: Boolean
        get() = savedProfile == null || savedProfile.email.isBlank()

    val savedName: String get() = savedProfile?.name.orEmpty()
    val savedEmail: String get() = savedProfile?.email.orEmpty()
    val savedPhotoUri: String? get() = savedProfile?.photoUri

    val hasProfileChanges: Boolean
        get() = draftName.trim() != savedName.trim() || draftPhotoUri != savedPhotoUri

    val canSaveProfile: Boolean
        get() = !isGuest && !isSavingProfile && hasProfileChanges && draftName.isNotBlank()
}

class SettingsViewModel(
    private val profileRepository: ProfileRepository,
    private val authRepository: AuthRepository,
    private val userPreferences: UserPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            profileRepository.profile.collect { profile ->
                _uiState.update { current ->
                    val emailChanged = current.savedProfile?.email != profile?.email
                    val shouldSyncDraft = !current.isSavingProfile &&
                        (current.savedProfile == null || emailChanged || !current.hasProfileChanges)
                    current.copy(
                        savedProfile = profile,
                        draftName = if (shouldSyncDraft) profile?.name.orEmpty() else current.draftName,
                        draftPhotoUri = if (shouldSyncDraft) profile?.photoUri else current.draftPhotoUri,
                    )
                }
            }
        }

        viewModelScope.launch {
            userPreferences.editorTextSize.collect { size ->
                _uiState.update { it.copy(editorTextSize = size) }
            }
        }

        viewModelScope.launch {
            userPreferences.editorFont.collect { font ->
                _uiState.update { it.copy(editorFont = font) }
            }
        }

        viewModelScope.launch {
            userPreferences.ruledLines.collect { enabled ->
                _uiState.update { it.copy(ruledLines = enabled) }
            }
        }
    }

    fun onDraftNameChange(value: String) {
        _uiState.update { it.copy(draftName = value, profileError = null) }
    }

    fun onDraftPhotoChange(photoUri: String?) {
        _uiState.update { it.copy(draftPhotoUri = photoUri, profileError = null) }
    }

    fun saveProfile() {
        val state = _uiState.value
        if (!state.canSaveProfile) return

        val trimmedName = state.draftName.trim()
        val targetPhoto = state.draftPhotoUri

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingProfile = true, profileError = null) }
            try {
                profileRepository.updateProfile(trimmedName, targetPhoto)
                val latest = profileRepository.profile.first()
                _uiState.update {
                    it.copy(
                        savedProfile = latest,
                        draftName = latest?.name.orEmpty(),
                        draftPhotoUri = latest?.photoUri,
                        isSavingProfile = false,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSavingProfile = false,
                        profileError = e.message?.takeIf { msg -> msg.isNotBlank() }
                            ?: "Could not update profile",
                    )
                }
            }
        }
    }

    fun setEditorTextSize(size: EditorTextSize) {
        viewModelScope.launch { userPreferences.setEditorTextSize(size) }
    }

    fun setEditorFont(font: EditorFont) {
        viewModelScope.launch { userPreferences.setEditorFont(font) }
    }

    fun setRuledLines(enabled: Boolean) {
        viewModelScope.launch { userPreferences.setRuledLines(enabled) }
    }

    fun signInWithGoogle(
        googleAuthManager: GoogleAuthManager,
        webClientId: String,
        onSuccess: (isNewUser: Boolean) -> Unit,
    ) {
        if (_uiState.value.isGoogleLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isGoogleLoading = true, googleError = null) }
            try {
                val idToken = googleAuthManager.getGoogleCreds(webClientId)
                authRepository.signInWithGoogle(idToken)
                    .onSuccess { result ->
                        profileRepository.saveLoggedInUser(result.user)
                        _uiState.update { it.copy(isGoogleLoading = false) }
                        onSuccess(result.isNewUser)
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isGoogleLoading = false,
                                googleError = error.message?.takeIf { msg -> msg.isNotBlank() }
                                    ?: "Google Sign-In failed",
                            )
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("GoogleAuth", "Guest Google Sign-In failed", e)
                _uiState.update {
                    it.copy(
                        isGoogleLoading = false,
                        googleError = e.message?.takeIf { msg -> msg.isNotBlank() }
                            ?: "Google Sign-In failed",
                    )
                }
            }
        }
    }

    fun clearProfileError() {
        _uiState.update { it.copy(profileError = null) }
    }

    fun clearGoogleError() {
        _uiState.update { it.copy(googleError = null) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as AutographApp
                SettingsViewModel(
                    profileRepository = app.profileRepository,
                    authRepository = app.authRepository,
                    userPreferences = app.userPreferences,
                )
            }
        }
    }
}
