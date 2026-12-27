package com.example.autograph_fe.ui.screens.home

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.autograph_fe.R
import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.model.UserProfile
import com.example.autograph_fe.data.sample.SampleFolders
import com.example.autograph_fe.data.sample.SampleNotes
import com.example.autograph_fe.ui.screens.library.FolderEditorSheet
import com.example.autograph_fe.ui.screens.library.LibraryTabContent
import com.example.autograph_fe.ui.screens.settings.SettingsContent
import com.example.autograph_fe.ui.theme.AutographTheme

@Composable
fun HomeScreen(
    state: HomeUiState,
    darkThemeMode: Boolean?,
    onSelectThemeMode: (Boolean?) -> Unit,
    onSelectNavigation: (HomeNavigation) -> Unit,
    onOpenSearchFromNotes: () -> Unit,
    onView: (NotesView) -> Unit,
    onSelectFilter: (NotesFilter) -> Unit,
    onSelectSearchFilter: (SearchFilter) -> Unit,
    onToggleShowAllRecent: () -> Unit,
    onSearchQuery: (String) -> Unit,
    onSearchSubmitted: () -> Unit,
    onSelectRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onOpenNote: (String) -> Unit,
    onNewNote: () -> Unit,
    onPinToggle: (Note) -> Unit,
    onFavoriteToggle: (Note) -> Unit,
    onDeleteNote: (String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onCreateFolder: (name: String, color: String, icon: String) -> Unit,
    onUpdateProfile: (name: String, photoUri: String?) -> Unit,
    onLogOut: () -> Unit,
    isLoggingOut: Boolean = false,
    logoutError: String? = null,
    onDismissLogoutError: () -> Unit = {},
    onLogin: () -> Unit = {},
    onRegister: () -> Unit = {},
    onGoogleSignIn: (isNewUser: Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var showNewFolderSheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        bottomBar = {
            NoteBottomNavBar(
                activeNavigation = state.activeNavigation,
                onSelectNavigation = onSelectNavigation,
                onNewNote = onNewNote,
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .padding(bottom = padding.calculateBottomPadding()),
        ) {
            when (state.activeNavigation) {
                HomeNavigation.Notes -> NotesHomeNavigationContent(
                    state = state,
                    onAvatarClick = { onSelectNavigation(HomeNavigation.Settings) },
                    onSearchClick = onOpenSearchFromNotes,
                    onView = onView,
                    onSelectFilter = onSelectFilter,
                    onToggleShowAllRecent = onToggleShowAllRecent,
                    onOpenNote = onOpenNote,
                    onNewNote = onNewNote,
                    onPinToggle = onPinToggle,
                    onFavoriteToggle = onFavoriteToggle,
                    onDeleteNote = onDeleteNote,
                )

                HomeNavigation.Search -> SearchNavigationContent(
                    state = state,
                    onSearchQuery = onSearchQuery,
                    onSearchSubmitted = onSearchSubmitted,
                    onSelectSearchFilter = onSelectSearchFilter,
                    onSelectRecentSearch = onSelectRecentSearch,
                    onClearRecentSearches = onClearRecentSearches,
                    onOpenNote = { noteId ->
                        onSearchSubmitted()
                        onOpenNote(noteId)
                    },
                )

                HomeNavigation.Library -> LibraryTabContent(
                    folders = state.folders,
                    totalNotesCount = state.totalNotesCount,
                    onOpenFolder = onOpenFolder,
                    onNewFolderClick = { showNewFolderSheet = true },
                )

                HomeNavigation.Settings -> SettingsContent(
                    profile = state.profile,
                    darkThemeMode = darkThemeMode,
                    onSelectThemeMode = onSelectThemeMode,
                    onLogOut = onLogOut,
                    isLoggingOut = isLoggingOut,
                    logoutError = logoutError,
                    onDismissLogoutError = onDismissLogoutError,
                    onUpdateProfile = onUpdateProfile,
                    onLogin = onLogin,
                    onRegister = onRegister,
                    onGoogleSignIn = { isNewUser ->
                        if (isNewUser) onGoogleSignIn(true)
                        else onSelectNavigation(HomeNavigation.Notes)
                    },
                )
            }
        }
    }

    if (showNewFolderSheet) {
        FolderEditorSheet(
            initialFolder = null,
            onDismiss = { showNewFolderSheet = false },
            onSave = { name, color, icon -> onCreateFolder(name, color, icon) },
        )
    }
}

@Composable
private fun NotesHomeNavigationContent(
    state: HomeUiState,
    onAvatarClick: () -> Unit,
    onSearchClick: () -> Unit,
    onView: (NotesView) -> Unit,
    onSelectFilter: (NotesFilter) -> Unit,
    onToggleShowAllRecent: () -> Unit,
    onOpenNote: (String) -> Unit,
    onNewNote: () -> Unit,
    onPinToggle: (Note) -> Unit,
    onFavoriteToggle: (Note) -> Unit,
    onDeleteNote: (String) -> Unit,
) {
    val isGrid = state.view == NotesView.Grid

    LazyColumn(
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "header") {
            NoteHeader(
                dateLabel = state.headerDate,
                profile = state.profile,
                onAvatarClick = onAvatarClick,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item(key = "search_bar") {
            NotesSearchBarRow(
                view = state.view,
                onView = onView,
                onSearchClick = onSearchClick,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item(key = "filter_chips") {
            FilterChips(
                selectedFilter = state.selectedFilter,
                onSelectFilter = onSelectFilter,
            )
        }

        when {
            state.isLoading -> {
                item(key = "loading") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            state.pinnedNotes.isEmpty() && state.recentNotes.isEmpty() -> {
                item(key = "notes_empty") {
                    NotesEmptyState(
                        onNewNote = onNewNote,
                    )
                }
            }

            state.selectedFilter != NotesFilter.All -> {
                if (state.filteredNotes.isEmpty()) {
                    item(key = "filtered_empty") {
                        NotesEmptyState(
                            onNewNote = null,
                        )
                    }
                } else {
                    noteItems(
                        notes = state.filteredNotes,
                        isGrid = isGrid,
                        sectionPrefix = "filtered",
                        onOpenNote = onOpenNote,
                        onPinToggle = onPinToggle,
                        onFavoriteToggle = onFavoriteToggle,
                        onDeleteNote = onDeleteNote,
                    )
                }
            }

            else -> {
                if (state.pinnedNotes.isNotEmpty()) {
                    item(key = "pinned_header") {
                        val countLabel = if (state.pinnedNotes.size == 1) {
                            stringResource(R.string.notes_count_single)
                        } else {
                            stringResource(R.string.notes_count_plural, state.pinnedNotes.size)
                        }
                        SectionHeader(
                            title = stringResource(R.string.section_pinned),
                            trailingText = countLabel,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                    noteItems(
                        notes = state.pinnedNotes,
                        isGrid = isGrid,
                        sectionPrefix = "pinned",
                        onOpenNote = onOpenNote,
                        onPinToggle = onPinToggle,
                        onFavoriteToggle = onFavoriteToggle,
                        onDeleteNote = onDeleteNote,
                    )
                }

                if (state.recentNotes.isNotEmpty()) {
                    item(key = "recent_header") {
                        SectionHeader(
                            title = stringResource(R.string.section_recent),
                            trailingText = stringResource(
                                if (state.showAllRecent) R.string.show_less else R.string.see_all
                            ),
                            onTrailingClick = onToggleShowAllRecent,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                    noteItems(
                        notes = state.recentNotes,
                        isGrid = isGrid,
                        sectionPrefix = "recent",
                        onOpenNote = onOpenNote,
                        onPinToggle = onPinToggle,
                        onFavoriteToggle = onFavoriteToggle,
                        onDeleteNote = onDeleteNote,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchNavigationContent(
    state: HomeUiState,
    onSearchQuery: (String) -> Unit,
    onSearchSubmitted: () -> Unit,
    onSelectSearchFilter: (SearchFilter) -> Unit,
    onSelectRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onOpenNote: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "search_title") {
            Text(
                text = stringResource(R.string.bottom_nav_search),
                style = MaterialTheme.typography.displaySmall,
                color = colors.onBackground,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        item(key = "search_input") {
            SearchTabInputBar(
                query = state.searchQuery,
                focusRequest = state.focusSearchRequest,
                onQueryChange = onSearchQuery,
                onSearchSubmit = onSearchSubmitted,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        item(key = "search_filters") {
            SearchFilterChips(
                selectedFilter = state.searchFilter,
                onSelectFilter = onSelectSearchFilter,
            )
        }

        val hasSearchCriteria = state.isSearching || state.searchFilter != SearchFilter.All
        if (!hasSearchCriteria) {
            if (state.recentSearches.isNotEmpty()) {
                item(key = "recent_searches") {
                    RecentSearchesSection(
                        searches = state.recentSearches,
                        onSelect = onSelectRecentSearch,
                        onClearAll = onClearRecentSearches,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
            item(key = "find_anything") {
                SearchFindAnythingEmptyState()
            }
        } else {
            item(key = "best_matches_header") {
                val count = state.searchResults.size
                val countLabel = if (count == 1) {
                    stringResource(R.string.search_results_single)
                } else {
                    stringResource(R.string.search_results_plural, count)
                }
                SectionHeader(
                    title = stringResource(R.string.search_best_matches),
                    trailingText = countLabel,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
                )
            }
            if (state.searchResults.isEmpty()) {
                item(key = "search_no_matches") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.search_no_matches),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(
                    items = state.searchResults,
                    key = { note -> "search_match_${note.id}" },
                ) { note ->
                    SearchMatchRow(
                        note = note,
                        query = state.searchQuery,
                        onClick = { onOpenNote(note.id) },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
    }
}

private fun LazyListScope.noteItems(
    notes: List<Note>,
    isGrid: Boolean,
    sectionPrefix: String,
    onOpenNote: (String) -> Unit,
    onPinToggle: (Note) -> Unit,
    onFavoriteToggle: (Note) -> Unit,
    onDeleteNote: (String) -> Unit,
) {
    if (isGrid) {
        val rows = notes.chunked(2)
        items(
            items = rows,
            key = { row -> "${sectionPrefix}_row_${row.joinToString("_") { it.id }}" },
        ) { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
                    .padding(horizontal = 16.dp),
            ) {
                pair.forEach { note ->
                    NoteCard(
                        note = note,
                        isGrid = true,
                        onClick = { onOpenNote(note.id) },
                        onPinToggle = { onPinToggle(note) },
                        onFavoriteToggle = { onFavoriteToggle(note) },
                        onDelete = { onDeleteNote(note.id) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    } else {
        items(
            items = notes,
            key = { note -> "${sectionPrefix}_${note.id}" },
        ) { note ->
            NoteCard(
                note = note,
                isGrid = false,
                onClick = { onOpenNote(note.id) },
                onPinToggle = { onPinToggle(note) },
                onFavoriteToggle = { onFavoriteToggle(note) },
                onDelete = { onDeleteNote(note.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
        }
    }
}

@Preview(name = "List · Light", showBackground = true)
@Composable
private fun HomeScreenListPreview() {
    val sampleWithPin = SampleNotes.all.mapIndexed { idx, note ->
        if (idx == 0) note.copy(pinnedAt = note.updatedAt) else note
    }
    AutographTheme {
        HomeScreen(
            state = HomeUiState(
                isLoading = false,
                view = NotesView.List,
                headerDate = "MONDAY, MAY 26",
                pinnedNotes = sampleWithPin.filter { it.pinnedAt != null },
                recentNotes = sampleWithPin,
                folders = SampleFolders.all,
                profile = UserProfile("Guest", ""),
            ),
            darkThemeMode = false,
            onSelectThemeMode = {},
            onSelectNavigation = {},
            onOpenSearchFromNotes = {},
            onView = {},
            onSelectFilter = {},
            onSelectSearchFilter = {},
            onToggleShowAllRecent = {},
            onSearchQuery = {},
            onSearchSubmitted = {},
            onSelectRecentSearch = {},
            onClearRecentSearches = {},
            onOpenNote = {},
            onNewNote = {},
            onPinToggle = {},
            onFavoriteToggle = {},
            onDeleteNote = {},
            onOpenFolder = {},
            onCreateFolder = { _, _, _ -> },
            onUpdateProfile = { _, _ -> },
            onLogOut = {},
        )
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeScreenGridPreview() {
    val sampleWithInk = SampleNotes.all.mapIndexed { idx, note ->
        if (idx == 0) note.copy(hasInk = true, pinnedAt = note.updatedAt) else note
    }
    AutographTheme {
        HomeScreen(
            state = HomeUiState(
                isLoading = false,
                headerDate = "MONDAY, MAY 26",
                pinnedNotes = sampleWithInk.filter { it.pinnedAt != null },
                recentNotes = sampleWithInk,
                folders = SampleFolders.all,
                profile = UserProfile("Guest", ""),
            ),
            darkThemeMode = false,
            onSelectThemeMode = {},
            onSelectNavigation = {},
            onOpenSearchFromNotes = {},
            onView = {},
            onSelectFilter = {},
            onSelectSearchFilter = {},
            onToggleShowAllRecent = {},
            onSearchQuery = {},
            onSearchSubmitted = {},
            onSelectRecentSearch = {},
            onClearRecentSearches = {},
            onOpenNote = {},
            onNewNote = {},
            onPinToggle = {},
            onFavoriteToggle = {},
            onDeleteNote = {},
            onOpenFolder = {},
            onCreateFolder = { _, _, _ -> },
            onUpdateProfile = { _, _ -> },
            onLogOut = {},
        )
    }
}
