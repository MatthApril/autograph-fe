package com.example.autograph_fe.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.autograph_fe.AutographApp
import com.example.autograph_fe.R
import com.example.autograph_fe.data.model.Folder
import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.repository.folder.FolderRepository
import com.example.autograph_fe.data.repository.note.NoteRepository
import com.example.autograph_fe.ui.components.AutographDialog
import com.example.autograph_fe.ui.screens.home.NoteCard
import com.example.autograph_fe.ui.screens.home.NotesView
import com.example.autograph_fe.ui.screens.home.rememberNoteDeletionSnackbar
import com.example.autograph_fe.ui.screens.home.ViewToggle
import com.example.autograph_fe.ui.theme.AutographTheme
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FolderDetailUiState(
    val folder: Folder? = null,
    val notes: List<Note> = emptyList(),
    val availableFolders: List<Folder> = emptyList(),
    val view: NotesView = NotesView.Grid,
    val isLoading: Boolean = true,
)

class FolderDetailViewModel(
    private val folderId: String,
    private val folders: FolderRepository,
    private val notes: NoteRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(FolderDetailUiState())
    val state: StateFlow<FolderDetailUiState> = _state.asStateFlow()

    private var creating = false
    private val deletedNoteEvents = Channel<String>(Channel.BUFFERED)
    val deletedNotes = deletedNoteEvents.receiveAsFlow()

    init {
        viewModelScope.launch {
            folders.observeFolders().collect { list ->
                _state.update { it.copy(availableFolders = list) }
            }
        }
        viewModelScope.launch {
            folders.observeFolder(folderId).collect { folder ->
                _state.update { it.copy(folder = folder, isLoading = false) }
            }
        }
        viewModelScope.launch {
            notes.observeInFolder(folderId).collect { list ->
                _state.update { it.copy(notes = list, isLoading = false) }
            }
        }
    }

    fun setView(view: NotesView) {
        _state.update { it.copy(view = view) }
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

    fun moveNoteToFolder(noteId: String, targetFolderId: String?) {
        viewModelScope.launch { notes.moveToFolder(noteId, targetFolderId) }
    }

    fun createNote(onCreated: (String) -> Unit) {
        if (creating) return
        creating = true
        viewModelScope.launch {
            try {
                val id = notes.createNote(folderId = folderId)
                onCreated(id)
            } finally {
                creating = false
            }
        }
    }

    fun updateFolder(name: String, color: String, icon: String) {
        viewModelScope.launch { folders.updateFolder(folderId, name, color, icon) }
    }

    fun deleteFolder(onDeleted: () -> Unit) {
        viewModelScope.launch {
            folders.deleteFolder(folderId)
            onDeleted()
        }
    }

    companion object {
        fun factory(folderId: String) = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AutographApp
                FolderDetailViewModel(folderId, app.folderRepository, app.noteRepository)
            }
        }
    }
}

@Composable
fun FolderDetailRoute(
    folderId: String,
    onBack: () -> Unit,
    onOpenNote: (String) -> Unit,
    viewModel: FolderDetailViewModel = viewModel(
        key = folderId,
        factory = FolderDetailViewModel.factory(folderId),
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val deletionSnackbar = rememberNoteDeletionSnackbar(viewModel.deletedNotes, viewModel::restoreNote)

    FolderDetailScreen(
        state = state,
        onBack = onBack,
        onViewChange = viewModel::setView,
        onOpenNote = onOpenNote,
        onNewNote = { viewModel.createNote(onOpenNote) },
        onPinToggle = viewModel::togglePin,
        onFavoriteToggle = viewModel::toggleFavorite,
        onDeleteNote = viewModel::deleteNote,
        onMoveNoteToFolder = viewModel::moveNoteToFolder,
        snackbarHostState = deletionSnackbar,
        onEditFolder = viewModel::updateFolder,
        onDeleteFolder = { viewModel.deleteFolder(onBack) },
    )
}

@Composable
fun FolderDetailScreen(
    state: FolderDetailUiState,
    onBack: () -> Unit,
    onViewChange: (NotesView) -> Unit,
    onOpenNote: (String) -> Unit,
    onNewNote: () -> Unit,
    onPinToggle: (Note) -> Unit,
    onFavoriteToggle: (Note) -> Unit,
    onDeleteNote: (String) -> Unit,
    onEditFolder: (name: String, color: String, icon: String) -> Unit,
    onDeleteFolder: () -> Unit,
    onMoveNoteToFolder: (String, String?) -> Unit = { _, _ -> },
    snackbarHostState: SnackbarHostState? = null,
) {
    val colors = MaterialTheme.colorScheme
    val folder = state.folder
    val count = state.notes.size
    val countLabel = if (count == 1) {
        stringResource(R.string.notes_count_single)
    } else {
        stringResource(R.string.notes_count_plural, count)
    }
    var menuOpen by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }
    var focusNameOnOpen by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var noteToMove by remember { mutableStateOf<Note?>(null) }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { snackbarHostState?.let { SnackbarHost(it) } },
        topBar = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.back),
                        tint = colors.onSurface,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = folder?.name.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = countLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Normal,
                            fontSize = 11.sp,
                        ),
                        color = colors.onSurfaceVariant,
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_more_horiz),
                            contentDescription = stringResource(R.string.more_options),
                            tint = colors.onSurface,
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = colors.surface,
                    ) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_edit),
                                    contentDescription = null,
                                    tint = colors.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            text = { Text(stringResource(R.string.edit_folder)) },
                            onClick = {
                                menuOpen = false
                                focusNameOnOpen = true
                                showEditSheet = true
                            },
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_delete),
                                    contentDescription = null,
                                    tint = colors.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            text = { Text(stringResource(R.string.delete_folder), color = colors.error) },
                            onClick = {
                                menuOpen = false
                                showDeleteDialog = true
                            },
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewNote,
                shape = CircleShape,
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
                modifier = Modifier.navigationBarsPadding(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.new_note),
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (folder != null) {
                val tint = folderColor(folder.color)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tint.copy(alpha = 0.14f)),
                    ) {
                        Icon(
                            painter = painterResource(folderIconRes(folder.icon)),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.folder_eyebrow),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    ViewToggle(view = state.view, onView = onViewChange)
                }
            }

            if (state.notes.isEmpty() && !state.isLoading) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 32.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(AutographTheme.extraColors.halo),
                            ) {
                                Icon(
                                    painter = painterResource(folder?.icon?.let(::folderIconRes) ?: R.drawable.ic_folder),
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-2).dp, y = 2.dp)
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(AutographTheme.extraColors.accent),
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = stringResource(R.string.folder_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onBackground,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.folder_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = onNewNote,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_add),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.new_note),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            } else {
                val isGrid = state.view == NotesView.Grid
                LazyColumn(
                    contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (isGrid) {
                        val rows = state.notes.chunked(2)
                        items(
                            items = rows,
                            key = { row -> "folder_row_${row.joinToString("_") { it.id }}" },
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
                                        onMoveToFolder = { noteToMove = note },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    } else {
                        items(
                            items = state.notes,
                            key = { it.id },
                        ) { note ->
                            NoteCard(
                                note = note,
                                isGrid = false,
                                onClick = { onOpenNote(note.id) },
                                onPinToggle = { onPinToggle(note) },
                                onFavoriteToggle = { onFavoriteToggle(note) },
                                onDelete = { onDeleteNote(note.id) },
                                onMoveToFolder = { noteToMove = note },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    noteToMove?.let { note ->
        MoveToFolderSheet(
            folders = state.availableFolders,
            currentFolderId = note.folderId,
            onSelectFolder = { targetId -> onMoveNoteToFolder(note.id, targetId) },
            onDismiss = { noteToMove = null },
        )
    }

    if (showEditSheet && folder != null) {
        FolderEditorSheet(
            initialFolder = folder,
            focusNameOnOpen = focusNameOnOpen,
            onDismiss = { showEditSheet = false },
            onSave = { name, color, icon -> onEditFolder(name, color, icon) },
        )
    }

    if (showDeleteDialog) {
        AutographDialog(
            title = stringResource(R.string.delete_folder_title),
            message = stringResource(R.string.delete_folder_message),
            primaryText = stringResource(R.string.delete),
            onPrimaryClick = {
                showDeleteDialog = false
                onDeleteFolder()
            },
            onDismissRequest = { showDeleteDialog = false },
            iconRes = R.drawable.ic_delete,
            secondaryText = stringResource(R.string.cancel),
            isDestructive = true,
        )
    }
}
