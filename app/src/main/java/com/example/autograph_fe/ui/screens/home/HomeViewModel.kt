package com.example.autograph_fe.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.autograph_fe.AutographApp
import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.model.UserProfile
import com.example.autograph_fe.data.preferences.RecentSearch
import com.example.autograph_fe.data.repository.folder.FolderRepository
import com.example.autograph_fe.data.repository.note.NoteRepository
import com.example.autograph_fe.data.repository.profile.ProfileRepository
import com.example.autograph_fe.ui.util.formatHeaderDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val notes: NoteRepository,
    private val folders: FolderRepository,
    private val profileRepo: ProfileRepository,
    private val recentSearch: RecentSearch,
    private val lastSync: Flow<Long?>,
    private val syncInProgress: Flow<Boolean>,
    private val initialDataLoaded: Flow<Boolean>,
    private val onProfileError: (String) -> Unit = {},
    now: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private data class HomeRenderState(
        val pinned: List<Note>,
        val recent: List<Note>,
        val profile: UserProfile?,
        val syncedAt: Long?,
        val initialLoaded: Boolean,
    )

    private val _state = MutableStateFlow(
        HomeUiState(headerDate = formatHeaderDate(now()))
    )
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private val showAllRecent = MutableStateFlow(false)
    private val selectedFilter = MutableStateFlow(NotesFilter.All)
    private val searchQuery = MutableStateFlow("")
    private val searchFilter = MutableStateFlow(SearchFilter.All)

    private var creating = false
    private val deletedNoteEvents = Channel<String>(Channel.BUFFERED)
    val deletedNotes = deletedNoteEvents.receiveAsFlow()

    init {
        viewModelScope.launch {
            val noteLists = combine(
                notes.observeFiltered(favoritesOnly = false, withInkOnly = false, withImagesOnly = false),
                showAllRecent,
            ) { all, showAll ->
                val pinned = all.filter { it.pinnedAt != null }.sortedByDescending { it.pinnedAt }
                val recent = all.filter { it.pinnedAt == null }
                    .take(if (showAll) ALL_RECENT_LIMIT else DEFAULT_RECENT_LIMIT)
                pinned to recent
            }
            val accountState = combine(
                profileRepo.profile,
                lastSync,
            ) { profile: UserProfile?, syncedAt: Long? -> profile to syncedAt }
            combine(noteLists, accountState, initialDataLoaded) { notesState, account, initialLoaded ->
                HomeRenderState(
                    pinned = notesState.first,
                    recent = notesState.second,
                    profile = account.first,
                    syncedAt = account.second,
                    initialLoaded = initialLoaded,
                )
            }.collect { render ->
                    val isGuest = render.profile?.name.equals("Guest", ignoreCase = true) && render.profile?.email.isNullOrBlank()
                    val waitingForInitialSync = render.profile == null ||
                        (!isGuest && !render.initialLoaded && render.syncedAt == null)
                    _state.update {
                        it.copy(
                            pinnedNotes = render.pinned,
                            recentNotes = render.recent,
                            profile = render.profile,
                            isLoading = waitingForInitialSync,
                        )
                    }
                }
        }

        viewModelScope.launch {
            notes.observeFiltered(favoritesOnly = false, withInkOnly = false, withImagesOnly = false)
                .collect { all ->
                    _state.update { it.copy(totalNotesCount = all.size) }
                }
        }

        viewModelScope.launch {
            selectedFilter
                .flatMapLatest { filter ->
                    when (filter) {
                        NotesFilter.All -> flowOf(emptyList())
                        NotesFilter.Pinned -> notes.observePinned()
                        NotesFilter.Favorites -> notes.observeFiltered(
                            favoritesOnly = true,
                            withInkOnly = false,
                            withImagesOnly = false,
                        )
                        NotesFilter.WithDrawings -> notes.observeFiltered(
                            favoritesOnly = false,
                            withInkOnly = true,
                            withImagesOnly = false,
                        )
                        NotesFilter.WithImages -> notes.observeFiltered(
                            favoritesOnly = false,
                            withInkOnly = false,
                            withImagesOnly = true,
                        )
                    }
                }
                .collect { list ->
                    _state.update { it.copy(filteredNotes = list) }
                }
        }

        viewModelScope.launch {
            combine(
                searchQuery.debounce(SEARCH_DEBOUNCE_MS).map { it.trim() }.distinctUntilChanged(),
                searchFilter,
            ) { trimmed, filter -> trimmed to filter }
                .flatMapLatest { (trimmed, filter) ->
                    // Use the same live note set as Home filters. This also lets a
                    // filter work without a text query instead of returning no rows.
                    notes.observeFiltered(false, false, false).map { list ->
                        list.filter { note ->
                            (trimmed.isEmpty() ||
                                note.title.contains(trimmed, ignoreCase = true) ||
                                note.plainText.contains(trimmed, ignoreCase = true)) &&
                                note.matches(filter)
                        }
                    }
                }
                .collect { results ->
                    _state.update { it.copy(searchResults = results) }
                }
        }

        viewModelScope.launch {
            recentSearch.recentSearches.collect { history ->
                _state.update { it.copy(recentSearches = history) }
            }
        }

        viewModelScope.launch {
            folders.observeFolders().collect { list ->
                _state.update { it.copy(folders = list) }
            }
        }

        viewModelScope.launch {
            notes.observeDeletedCount().collect { count ->
                _state.update { it.copy(trashCount = count) }
            }
        }

    }

    fun selectNavigation(navigation: HomeNavigation) {
        _state.update { it.copy(activeNavigation = navigation) }
        if (navigation == HomeNavigation.Library) {
            purgeExpiredTrash()
        }
    }

    private fun purgeExpiredTrash() {
        viewModelScope.launch {
            val profile = _state.value.profile
            val isGuest = profile == null || profile.email.isBlank()
            notes.purgeExpired(isGuest)
        }
    }

    /** Tapping the Search bar on Notes jumps directly to Search and focuses the input. */
    fun openSearchFromNotes() {
        _state.update {
            it.copy(
                activeNavigation = HomeNavigation.Search,
                focusSearchRequest = it.focusSearchRequest + 1,
            )
        }
    }

    fun setView(view: NotesView) {
        _state.update { it.copy(view = view) }
    }

    fun selectFilter(filter: NotesFilter) {
        selectedFilter.value = filter
        _state.update { it.copy(selectedFilter = filter) }
    }

    fun selectSearchFilter(filter: SearchFilter) {
        searchFilter.value = filter
        _state.update { it.copy(searchFilter = filter) }
    }

    fun toggleShowAllRecent() {
        val next = !showAllRecent.value
        showAllRecent.value = next
        _state.update { it.copy(showAllRecent = next) }
    }

    fun onSearchQuery(query: String) {
        searchQuery.value = query
        _state.update { it.copy(searchQuery = query) }
    }

    fun onSearchSubmitted(query: String = _state.value.searchQuery) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { recentSearch.addRecentSearch(trimmed) }
    }

    fun onSelectRecentSearch(query: String) {
        searchQuery.value = query
        _state.update { it.copy(searchQuery = query) }
        viewModelScope.launch { recentSearch.addRecentSearch(query) }
    }

    fun onRemoveRecentSearch(query: String) {
        viewModelScope.launch { recentSearch.removeRecentSearch(query) }
    }

    fun onClearRecentSearches() {
        viewModelScope.launch { recentSearch.clearRecentSearches() }
    }

    fun togglePin(note: Note) {
        viewModelScope.launch { notes.setPinned(note.id, note.pinnedAt == null) }
    }

    fun toggleFavorite(note: Note) {
        viewModelScope.launch { notes.setFavorite(note.id, !note.isFavorite) }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            if (notes.getNote(noteId) == null) return@launch
            notes.delete(noteId)
            deletedNoteEvents.send(noteId)
        }
    }

    fun restoreNote(noteId: String) {
        viewModelScope.launch { notes.restore(noteId) }
    }

    fun moveNoteToFolder(noteId: String, folderId: String?) {
        viewModelScope.launch { notes.moveToFolder(noteId, folderId) }
    }

    fun createNote(folderId: String? = null, onCreated: (String) -> Unit) {
        if (creating) return
        creating = true
        viewModelScope.launch {
            try {
                val id = notes.createNote(folderId)
                onCreated(id)
            } finally {
                creating = false
            }
        }
    }

    fun createFolder(name: String, color: String, icon: String) {
        viewModelScope.launch { folders.createFolder(name, color, icon) }
    }

    fun updateFolder(id: String, name: String, color: String, icon: String) {
        viewModelScope.launch { folders.updateFolder(id, name, color, icon) }
    }

    fun deleteFolder(id: String) {
        viewModelScope.launch { folders.deleteFolder(id) }
    }

    fun updateProfile(name: String, photoUri: String?) {
        viewModelScope.launch {
            try { profileRepo.updateProfile(name, photoUri) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { onProfileError(e.message ?: "Could not update profile") }
        }
    }

    private fun Note.matches(filter: SearchFilter): Boolean = when (filter) {
        SearchFilter.All -> true
        SearchFilter.ContainsDrawing -> hasInk
        SearchFilter.WithImages -> hasImage
        SearchFilter.Favorites -> isFavorite
        SearchFilter.Pinned -> pinnedAt != null
    }

    companion object {
        const val DEFAULT_RECENT_LIMIT = 10
        const val ALL_RECENT_LIMIT = 200
        const val SEARCH_DEBOUNCE_MS = 300L

        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AutographApp
                HomeViewModel(
                    notes = app.noteRepository,
                    folders = app.folderRepository,
                    profileRepo = app.profileRepository,
                    onProfileError = { android.widget.Toast.makeText(app, it, android.widget.Toast.LENGTH_LONG).show() },
                    recentSearch = app.userPreferences,
                    lastSync = app.userPreferences.lastSync,
                    syncInProgress = app.userPreferences.syncInProgress,
                    initialDataLoaded = app.userPreferences.initialDataLoaded,
                )
            }
        }
    }
}
