package com.example.autograph_fe.ui.screens.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** Connects the ViewModel (kitchen) to the Screen (waiter). Navigation happens here. */
@Composable
fun NoteEditorRoute(
    noteId: String,
    onBack: () -> Unit,
    viewModel: NoteEditorViewModel = viewModel(
        key = noteId,
        factory = NoteEditorViewModel.factory(noteId),
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // The app goes to the background -> save what's typed
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.saveInBackground() }
    DisposableEffect(viewModel) { onDispose { viewModel.stopDictation() } }

    NoteEditorScreen(
        state = state,
        onEvent = { event ->
            when (event) {
                EditorEvent.Back -> viewModel.onBack(onBack)
                EditorEvent.DeleteNote -> viewModel.deleteNote(onBack)
                else -> viewModel.onEvent(event)
            }
        },
    )
}
