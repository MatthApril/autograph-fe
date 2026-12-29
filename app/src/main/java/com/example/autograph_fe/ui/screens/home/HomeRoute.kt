package com.example.autograph_fe.ui.screens.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun HomeRoute(
    darkThemeMode: Boolean?,
    onSelectThemeMode: (Boolean?) -> Unit,
    onOpenNote: (String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenTrash: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onLogOut: () -> Unit,
    isLoggingOut: Boolean = false,
    logoutError: String? = null,
    onDismissLogoutError: () -> Unit = {},
    onLogin: () -> Unit = {},
    onRegister: () -> Unit = {},
    onGoogleSignIn: (isNewUser: Boolean) -> Unit = {},
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val deletionSnackbar = rememberNoteDeletionSnackbar(viewModel.deletedNotes, viewModel::restoreNote)

    HomeScreen(
        state = state,
        darkThemeMode = darkThemeMode,
        onSelectThemeMode = onSelectThemeMode,
        onSelectNavigation = viewModel::selectNavigation,
        onOpenSearchFromNotes = viewModel::openSearchFromNotes,
        onView = viewModel::setView,
        onSelectFilter = viewModel::selectFilter,
        onSelectSearchFilter = viewModel::selectSearchFilter,
        onToggleShowAllRecent = viewModel::toggleShowAllRecent,
        onSearchQuery = viewModel::onSearchQuery,
        onSearchSubmitted = { viewModel.onSearchSubmitted() },
        onSelectRecentSearch = viewModel::onSelectRecentSearch,
        onClearRecentSearches = viewModel::onClearRecentSearches,
        onOpenNote = onOpenNote,
        onNewNote = { viewModel.createNote(onCreated = onOpenNote) },
        onPinToggle = viewModel::togglePin,
        onFavoriteToggle = viewModel::toggleFavorite,
        onDeleteNote = viewModel::deleteNote,
        onMoveNoteToFolder = viewModel::moveNoteToFolder,
        snackbarHostState = deletionSnackbar,
        onOpenFolder = onOpenFolder,
        onOpenTrash = onOpenTrash,
        onCreateFolder = viewModel::createFolder,
        onOpenAbout = onOpenAbout,
        onLogOut = onLogOut,
        isLoggingOut = isLoggingOut,
        logoutError = logoutError,
        onDismissLogoutError = onDismissLogoutError,
        onLogin = onLogin,
        onRegister = onRegister,
        onGoogleSignIn = onGoogleSignIn,
    )
}
