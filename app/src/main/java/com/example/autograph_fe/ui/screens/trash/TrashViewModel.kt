package com.example.autograph_fe.ui.screens.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.autograph_fe.AutographApp
import com.example.autograph_fe.R
import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.preferences.UserPreferences
import com.example.autograph_fe.data.repository.note.DAY_MS
import com.example.autograph_fe.data.repository.note.DeleteForeverResult
import com.example.autograph_fe.data.repository.note.NoteRepository
import com.example.autograph_fe.data.repository.note.TRASH_RETENTION_DAYS
import com.example.autograph_fe.data.repository.note.TRASH_URGENT_DAYS
import com.example.autograph_fe.data.sync.SyncScheduler
import com.example.autograph_fe.ui.util.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrashTiming(
    val daysAgo: Int,
    val daysLeft: Int,
) {
    val isExpiringSoon: Boolean get() = daysLeft <= TRASH_URGENT_DAYS
}

fun calculateTrashTiming(deletedAt: Long, now: Long): TrashTiming {
    val elapsedMs = (now - deletedAt).coerceAtLeast(0L)
    val daysAgo = (elapsedMs / DAY_MS).toInt().coerceAtMost(TRASH_RETENTION_DAYS)
    val daysLeft = (TRASH_RETENTION_DAYS - daysAgo).coerceAtLeast(0)
    return TrashTiming(daysAgo = daysAgo, daysLeft = daysLeft)
}

data class TrashItem(
    val note: Note,
    val daysAgo: Int,
    val daysLeft: Int,
) {
    val isExpiringSoon: Boolean get() = daysLeft <= TRASH_URGENT_DAYS
}

data class TrashUiState(
    val items: List<TrashItem> = emptyList(),
    val selectedItem: TrashItem? = null,
    val pendingDeleteItem: TrashItem? = null,
    val showEmptyConfirm: Boolean = false,
    val snackbarMessage: UiText? = null,
    val isLoading: Boolean = true,
)

class TrashViewModel(
    private val noteRepository: NoteRepository,
    private val userPreferences: UserPreferences,
    private val onRequestImmediateSync: () -> Unit = {},
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrashUiState())
    val uiState: StateFlow<TrashUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val isGuest = isGuestSession()
            val purgeResult = noteRepository.purgeExpired(isGuest)
            if (!isGuest && purgeResult.pendingCount > 0) {
                onRequestImmediateSync()
            }
            noteRepository.observeDeleted().collect { deletedNotes ->
                val currentNow = now()
                val items = deletedNotes.mapNotNull { note ->
                    val deletedAt = note.deletedAt ?: return@mapNotNull null
                    val timing = calculateTrashTiming(deletedAt, currentNow)
                    TrashItem(
                        note = note,
                        daysAgo = timing.daysAgo,
                        daysLeft = timing.daysLeft,
                    )
                }
                _uiState.update { it.copy(items = items, isLoading = false) }
            }
        }
    }

    fun openItemSheet(item: TrashItem) {
        _uiState.update { it.copy(selectedItem = item) }
    }

    fun dismissItemSheet() {
        _uiState.update { it.copy(selectedItem = null) }
    }

    fun requestDeleteForever(item: TrashItem) {
        _uiState.update { it.copy(selectedItem = null, pendingDeleteItem = item) }
    }

    fun dismissDeleteForever() {
        _uiState.update { it.copy(pendingDeleteItem = null) }
    }

    fun requestEmptyConfirm() {
        if (_uiState.value.items.isEmpty()) return
        _uiState.update { it.copy(showEmptyConfirm = true) }
    }

    fun dismissEmptyConfirm() {
        _uiState.update { it.copy(showEmptyConfirm = false) }
    }

    fun restore(noteId: String) {
        _uiState.update { it.copy(selectedItem = null) }
        viewModelScope.launch {
            noteRepository.restore(noteId)
            _uiState.update {
                it.copy(snackbarMessage = UiText.Resource(R.string.trash_note_restored))
            }
        }
    }

    fun confirmDeleteForever() {
        val target = _uiState.value.pendingDeleteItem ?: return
        _uiState.update { it.copy(pendingDeleteItem = null) }
        viewModelScope.launch {
            val isGuest = isGuestSession()
            val result = noteRepository.deleteForever(target.note.id, isGuest)
            if (result == DeleteForeverResult.SyncingFirst) {
                onRequestImmediateSync()
                _uiState.update {
                    it.copy(snackbarMessage = UiText.Resource(R.string.trash_syncing_first))
                }
            }
        }
    }

    fun confirmEmptyTrash() {
        _uiState.update { it.copy(showEmptyConfirm = false) }
        viewModelScope.launch {
            val isGuest = isGuestSession()
            val result = noteRepository.emptyDeleted(isGuest)
            if (!isGuest && result.pendingCount > 0) {
                onRequestImmediateSync()
                _uiState.update {
                    it.copy(snackbarMessage = UiText.Resource(R.string.trash_syncing_first))
                }
            }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private suspend fun isGuestSession(): Boolean {
        val profile = userPreferences.profile.first()
        return profile == null || profile.email.isBlank()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as AutographApp
                TrashViewModel(
                    noteRepository = app.noteRepository,
                    userPreferences = app.userPreferences,
                    onRequestImmediateSync = { SyncScheduler.request(app, 0) },
                )
            }
        }
    }
}
