package com.example.autograph_fe.ui.screens.devnotes

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.autograph_fe.AutographApp
import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.repository.note.NoteRepository
import com.example.autograph_fe.data.sample.SampleNotes
import com.example.autograph_fe.ui.theme.AutographTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/*
 * TEST HOME: a plain list of every note, only for testing the editor.
 * Opens when START_AT_EDITOR=true. Your friends' real Home replaces it later;
 * then delete this folder, the DevNotes destination and its NavHost entry.
 */

class DevNotesViewModel(private val repo: NoteRepository) : ViewModel() {

    /** Every note that isn't deleted, last edited first. Updates by itself. */
    val notes: StateFlow<List<Note>> = repo
        .observeFiltered(favoritesOnly = false, withInkOnly = false, withImagesOnly = false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var creating = false

    /** Makes an empty note, then opens it (only once, even if tapped twice). */
    fun createNote(open: (String) -> Unit) {
        if (creating) return
        creating = true
        viewModelScope.launch {
            val id = repo.createNote()
            creating = false
            open(id)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AutographApp
                DevNotesViewModel(app.noteRepository)
            }
        }
    }
}

@Composable
fun DevNotesRoute(
    onOpenNote: (String) -> Unit,
    viewModel: DevNotesViewModel = viewModel(factory = DevNotesViewModel.Factory),
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    DevNotesScreen(
        notes = notes,
        onOpenNote = onOpenNote,
        onNewNote = { viewModel.createNote(onOpenNote) },
    )
}

@Composable
fun DevNotesScreen(notes: List<Note>, onOpenNote: (String) -> Unit, onNewNote: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Scaffold(
        containerColor = colors.background,
        topBar = {
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("Test notes", style = MaterialTheme.typography.headlineMedium, color = colors.onBackground)
                Text(
                    "Temporary list until the real Home exists",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onBackground.copy(alpha = 0.55f),
                )
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onNewNote) { Text("+  New note") }
        },
    ) { padding ->
        if (notes.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No notes yet. Tap New note.", color = colors.onBackground.copy(alpha = 0.6f))
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize().padding(padding),
            ) {
                items(notes, key = { it.id }) { note -> NoteRow(note, onClick = { onOpenNote(note.id) }) }
            }
        }
    }
}

@Composable
private fun NoteRow(note: Note, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        val marks = buildString {
            if (note.pinnedAt != null) append("📌 ")
            if (note.isFavorite) append("★ ")
            if (note.hasInk) append("✏ ")
        }
        Text(
            text = marks + note.title.ifBlank { "Untitled note" },
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (note.plainText.isNotBlank()) {
            Text(
                text = note.plainText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = "Edited " + DateUtils.getRelativeTimeSpanString(note.updatedAt),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurface.copy(alpha = 0.45f),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DevNotesPreview() {
    AutographTheme(darkTheme = false) {
        DevNotesScreen(notes = SampleNotes.all, onOpenNote = {}, onNewNote = {})
    }
}
