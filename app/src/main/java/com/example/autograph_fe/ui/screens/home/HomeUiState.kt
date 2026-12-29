package com.example.autograph_fe.ui.screens.home

import com.example.autograph_fe.data.model.Folder
import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.model.UserProfile

enum class HomeNavigation { Notes, Search, Library, Settings }

enum class NotesFilter { All, Pinned, Favorites, WithDrawings, WithImages }

enum class SearchFilter { All, ContainsDrawing, WithImages, Favorites, Pinned }

enum class NotesView { Grid, List }

data class HomeUiState(
    val activeNavigation: HomeNavigation = HomeNavigation.Notes,
    val view: NotesView = NotesView.Grid,
    val selectedFilter: NotesFilter = NotesFilter.All,
    val searchFilter: SearchFilter = SearchFilter.All,
    val pinnedNotes: List<Note> = emptyList(),
    val recentNotes: List<Note> = emptyList(),
    val filteredNotes: List<Note> = emptyList(),
    val showAllRecent: Boolean = false,
    val searchQuery: String = "",
    val focusSearchRequest: Int = 0,
    val searchResults: List<Note> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val totalNotesCount: Int = 0,
    val trashCount: Int = 0,
    val profile: UserProfile? = null,
    val isLoading: Boolean = true,
    val headerDate: String = "",
) {
    val isSearching: Boolean get() = searchQuery.isNotBlank()
}
