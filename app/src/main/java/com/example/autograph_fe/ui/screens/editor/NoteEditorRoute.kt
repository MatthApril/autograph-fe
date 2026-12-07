package com.example.autograph_fe.ui.screens.editor

// PLACEHOLDER: Matthew replaces this with the real editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.autograph_fe.AutographApp
import com.example.autograph_fe.R
import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.repository.note.NoteRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** PLACEHOLDER: shows the note's title and plain text, read-only. */
@Composable
fun NoteEditorRoute(
    noteId: String,
    onBack: () -> Unit,
    viewModel: NoteEditorPlaceholderViewModel = viewModel(
        key = noteId,
        factory = NoteEditorPlaceholderViewModel.factory(noteId),
    ),
) {
    val note by viewModel.note.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.back),
                tint = colors.onBackground,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Text(
                text = note?.title?.ifBlank { "Untitled" } ?: "",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onBackground,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = note?.plainText.orEmpty(),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onBackground,
            )
        }
    }
}

/** PLACEHOLDER: watches one note through [NoteRepository]. */
class NoteEditorPlaceholderViewModel(
    noteRepository: NoteRepository,
    noteId: String,
) : ViewModel() {

    val note: StateFlow<Note?> = noteRepository.observeNote(noteId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        fun factory(noteId: String) = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AutographApp
                NoteEditorPlaceholderViewModel(app.noteRepository, noteId)
            }
        }
    }
}
