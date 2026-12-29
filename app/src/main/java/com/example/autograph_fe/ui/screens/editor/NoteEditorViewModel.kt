package com.example.autograph_fe.ui.screens.editor

import android.content.Context
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.autograph_fe.AutographApp
import com.example.autograph_fe.data.model.ColorHex
import com.example.autograph_fe.data.model.InkStroke
import com.example.autograph_fe.data.model.InkTools
import com.example.autograph_fe.data.preferences.UserPreferences
import com.example.autograph_fe.data.repository.folder.FolderRepository
import com.example.autograph_fe.data.repository.ink.InkRepository
import com.example.autograph_fe.data.repository.note.NoteRepository
import com.example.autograph_fe.speech.DictationController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** How close (in page widths) the eraser must come to a stroke to remove it. */
private const val ERASER_RADIUS = 0.02f
private const val MAX_TEXT_UNDO = 50

/** One step on the ink undo / redo stacks. */
private sealed interface InkAction {
    data class Added(val id: String) : InkAction
    data class Erased(val ids: List<String>) : InkAction
}

private data class TextSnapshot(val title: String, val blocks: List<EditorBlock>)

@OptIn(FlowPreview::class)
class NoteEditorViewModel(
    private val noteId: String,
    private val notes: NoteRepository,
    private val folders: FolderRepository,
    private val ink: InkRepository,          // NEW in C
    private val prefs: UserPreferences,      // NEW in C
    appContext: Context,
    private val ensureDictationReady: suspend ((String) -> Unit) -> String?,
    private val isDictationModelInstalled: () -> Boolean,
) : ViewModel() {

    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()
    private val reader = NoteReader(
        context = appContext,
        onReady = { ok -> _state.update { it.copy(canListen = ok) } },
        onPieceStart = { id -> _state.update { it.copy(speakingBlockId = blockIdOf(id)) } },
        onFinished = { _state.update { it.copy(isListening = false, speakingBlockId = null) } },
    )

    private val saveRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val saveLock = Mutex()
    private var dirty = false       // true = changes that are not saved yet
    private var deleted = false
    private var leaving = false
    private val dictation = DictationController(
        context = appContext,
        scope = viewModelScope,
        modelReady = ensureDictationReady,
        onText = { text ->
            _state.update { it.copy(dictationText = text, dictationStatus = "") }
            onEvent(EditorEvent.DictationText(text))
        },
        onBusyChanged = { busy -> _state.update { it.copy(isDictating = busy) } },
        onTranscribingChanged = { busy -> _state.update { it.copy(isTranscribing = busy) } },
        onStatus = { status -> _state.update { it.copy(dictationStatus = status) } },
        onError = { message -> _state.update { it.copy(dictationError = message) } },
    )

    // ---- NEW in C ----
    private var savedStrokes: List<InkStroke> = emptyList()   // what Room says
    private val hiddenIds = mutableSetOf<String>()            // erased on screen, maybe not in Room yet
    private val erasedThisSwipe = mutableListOf<String>()
    private val undoStack = ArrayDeque<InkAction>()
    private val redoStack = ArrayDeque<InkAction>()
    private val textUndoStack = ArrayDeque<TextSnapshot>()
    private val textRedoStack = ArrayDeque<TextSnapshot>()
    private val inkLock = Mutex()                              // one ink write at a time, in order

    init {
        viewModelScope.launch { load() }
        viewModelScope.launch {
            // Elevator door: wait until typing pauses for 500 ms, then save
            saveRequests.debounce(500).collect { saveNow() }
        }
        // Strokes CAN be watched: they arrive complete, there is no cursor to jump
        viewModelScope.launch {
            ink.observeStrokes(noteId).collect { list ->
                savedStrokes = list
                val stillThere = list.map { it.id }.toSet()
                hiddenIds.retainAll(stillThere)    // gone from Room = no need to hide anymore
                publishStrokes()
            }
        }
        // The pens remember their last settings
        viewModelScope.launch {
            prefs.penSettings(InkTools.PEN).filterNotNull().collect { s -> _state.update { it.copy(pen = s) } }
        }
        viewModelScope.launch {
            prefs.penSettings(InkTools.HIGHLIGHTER).filterNotNull().collect { s -> _state.update { it.copy(highlighter = s) } }
        }
        viewModelScope.launch {
            folders.observeFolders().collect { list -> _state.update { it.copy(folders = list) } }
        }
    }

    /** Load ONCE. Watching Room here would jump the cursor after every autosave. */
    private suspend fun load() {
        val note = notes.getNote(noteId)
        if (note == null) {
            _state.update { it.copy(isLoading = false, notFound = true) }
            return
        }
        _state.update {
            it.copy(
                isLoading = false,
                title = note.title,
                blocks = note.content.toEditorBlocks(),
                isPinned = note.pinnedAt != null,
                isFavorite = note.isFavorite,
                folderId = note.folderId,
            )
        }
    }

    fun onEvent(event: EditorEvent) {
        when (event) {
            is EditorEvent.TitleChanged -> {
                if (event.title != _state.value.title) pushTextUndo()
                _state.update { it.copy(title = event.title) }
                requestSave()
            }
            is EditorEvent.BlockChanged -> onBlockChanged(event.id, event.value)
            is EditorEvent.BlockFocused -> _state.update { it.copy(focusedBlockId = event.id) }
            is EditorEvent.BackspaceAtStart -> {
                val result = backspaceAtStart(_state.value.blocks, event.id) ?: return
                pushTextUndo()
                moveFocus(result)
                requestSave()
            }
            is EditorEvent.ToggleChecked -> {
                pushTextUndo()
                _state.update { it.copy(blocks = toggleChecked(it.blocks, event.id)) }
                requestSave()
            }
            is EditorEvent.SetBlockType -> {
                val id = _state.value.focusedBlockId ?: _state.value.blocks.lastOrNull { it.type.hasText }?.id ?: return
                pushTextUndo()
                _state.update { it.copy(blocks = changeType(it.blocks, id, event.type), focusedBlockId = id) }
                requestSave()
            }
            is EditorEvent.ToggleStyle -> {
                val id = _state.value.focusedBlockId ?: return
                val block = _state.value.blocks.firstOrNull { it.id == id } ?: return
                val styled = toggleStyle(block, event.style, event.value)
                if (styled == block) return                       // nothing selected
                pushTextUndo()
                _state.update { s -> s.copy(blocks = s.blocks.map { if (it.id == id) styled else it }) }
                requestSave()
            }
            is EditorEvent.Indent -> {
                val id = _state.value.focusedBlockId ?: return
                pushTextUndo()
                _state.update { it.copy(blocks = changeIndent(it.blocks, id, event.delta)) }
                requestSave()
            }
            EditorEvent.InsertDivider -> {
                val id = _state.value.focusedBlockId ?: _state.value.blocks.lastOrNull()?.id ?: return
                pushTextUndo()
                moveFocus(insertDivider(_state.value.blocks, id))
                requestSave()
            }
            EditorEvent.InsertDrawingSpace -> {
                val id = _state.value.focusedBlockId ?: _state.value.blocks.lastOrNull()?.id ?: return
                pushTextUndo()
                moveFocus(insertDrawingSpace(_state.value.blocks, id))
                requestSave()
            }
            EditorEvent.TogglePin -> togglePin()
            EditorEvent.ToggleFavorite -> toggleFavorite()
            is EditorEvent.MoveToFolder -> moveToFolder(event.folderId)
            // Back and DeleteNote need navigation, so NoteEditorRoute handles them
            EditorEvent.Back, EditorEvent.DeleteNote -> Unit

            // ---- NEW in C ----
            is EditorEvent.SetMode -> {
                _state.update { it.copy(mode = event.mode, showPenSheet = false) }
                updateUndoButtons()
            }
            is EditorEvent.SelectTool -> selectTool(event.tool)
            is EditorEvent.PenSettingsChanged -> _state.update {
                if (it.tool == InkTool.Highlighter) it.copy(highlighter = event.settings) else it.copy(pen = event.settings)
            }
            EditorEvent.ClosePenSheet -> closePenSheet()
            is EditorEvent.StrokeFinished -> onStrokeFinished(event.points)
            is EditorEvent.EraseAt -> onEraseAt(event.x, event.y)
            EditorEvent.EraseEnd -> onEraseEnd()
            EditorEvent.Undo -> undo()
            EditorEvent.Redo -> redo()
            EditorEvent.ToggleListen -> toggleListen()
            EditorEvent.ToggleDictation -> toggleDictation()
            is EditorEvent.DictationText -> insertDictationText(event.text)
            EditorEvent.DismissDictationError -> _state.update { it.copy(dictationError = null) }
            EditorEvent.ConfirmDictationInstall -> {
                _state.update { it.copy(showDictationInstallPrompt = false) }
                dictation.start()
            }
            EditorEvent.DismissDictationInstall -> _state.update { it.copy(showDictationInstallPrompt = false) }
        }
    }

    private fun onBlockChanged(id: String, value: TextFieldValue) {
        if (_state.value.isDictating) return
        val old = _state.value.blocks.firstOrNull { it.id == id } ?: return
        if (old.value.text != value.text) pushTextUndo()
        val result = applyTextChange(_state.value.blocks, id, value)
        if (result.focusId != id) moveFocus(result)                 // Enter created a new block
        else _state.update { it.copy(blocks = result.blocks) }
        if (old.value.text != value.text) requestSave()              // moving the cursor is not a change
    }

    private fun moveFocus(result: EditResult) {
        _state.update {
            it.copy(blocks = result.blocks, focusedBlockId = result.focusId, focusRequest = it.focusRequest + 1)
        }
    }

    private fun togglePin() {
        val pinned = !_state.value.isPinned
        _state.update { it.copy(isPinned = pinned) }
        viewModelScope.launch { notes.setPinned(noteId, pinned) }
    }

    private fun toggleFavorite() {
        val favorite = !_state.value.isFavorite
        _state.update { it.copy(isFavorite = favorite) }
        viewModelScope.launch { notes.setFavorite(noteId, favorite) }
    }

    private fun moveToFolder(folderId: String?) {
        _state.update { it.copy(folderId = folderId) }
        viewModelScope.launch { notes.moveToFolder(noteId, folderId) }
    }

    // ---------------- Drawing (NEW in C) ----------------

    private fun selectTool(tool: InkTool) {
        _state.update {
            val tappedAgain = it.tool == tool && (tool == InkTool.Pen || tool == InkTool.Highlighter)
            if (tappedAgain) it.copy(showPenSheet = true) else it.copy(tool = tool, showPenSheet = false)
        }
    }

    private fun closePenSheet() {
        val s = _state.value
        _state.update { it.copy(showPenSheet = false) }
        val toolName = if (s.tool == InkTool.Highlighter) InkTools.HIGHLIGHTER else InkTools.PEN
        viewModelScope.launch { prefs.setPenSettings(toolName, s.currentPen) }   // remember for next time
    }

    private fun onStrokeFinished(points: FloatArray) {
        val s = _state.value
        if (points.size < 3) return
        val toolName = when (s.tool) {
            InkTool.Pen -> InkTools.PEN
            InkTool.Highlighter -> InkTools.HIGHLIGHTER
            else -> return
        }
        val pen = s.currentPen
        val color = ColorHex.withOpacity(pen.color, pen.opacity)   // opacity lives in the color's alpha
        viewModelScope.launch {
            inkLock.withLock {
                val id = ink.addStroke(noteId, toolName, color, pen.width, points)
                pushUndo(InkAction.Added(id))
            }
        }
    }

    private fun onEraseAt(x: Float, y: Float) {
        val hit = savedStrokes.filter { it.id !in hiddenIds && it.touches(x, y, ERASER_RADIUS) }
        if (hit.isEmpty()) return
        hit.forEach { hiddenIds += it.id; erasedThisSwipe += it.id }
        publishStrokes()   // disappears right away; Room is updated when the finger lifts
    }

    private fun onEraseEnd() {
        if (erasedThisSwipe.isEmpty()) return
        val ids = erasedThisSwipe.toList()
        erasedThisSwipe.clear()
        viewModelScope.launch {
            inkLock.withLock {
                ink.softDelete(noteId, ids)
                pushUndo(InkAction.Erased(ids))    // the whole swipe = ONE undo step
            }
        }
    }

    private fun undo() {
        if (_state.value.mode == EditorMode.Type) {
            val prev = textUndoStack.removeLastOrNull() ?: return
            val s = _state.value
            textRedoStack.addLast(TextSnapshot(s.title, s.blocks))
            _state.update { it.copy(title = prev.title, blocks = prev.blocks) }
            updateUndoButtons()
            requestSave()
            return
        }
        val action = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(action)
        updateUndoButtons()
        viewModelScope.launch {
            inkLock.withLock {
                when (action) {
                    is InkAction.Added -> ink.softDelete(noteId, listOf(action.id))
                    is InkAction.Erased -> ink.restore(noteId, action.ids)
                }
            }
        }
    }

    private fun redo() {
        if (_state.value.mode == EditorMode.Type) {
            val next = textRedoStack.removeLastOrNull() ?: return
            val s = _state.value
            textUndoStack.addLast(TextSnapshot(s.title, s.blocks))
            _state.update { it.copy(title = next.title, blocks = next.blocks) }
            updateUndoButtons()
            requestSave()
            return
        }
        val action = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(action)
        updateUndoButtons()
        viewModelScope.launch {
            inkLock.withLock {
                when (action) {
                    is InkAction.Added -> ink.restore(noteId, listOf(action.id))
                    is InkAction.Erased -> ink.softDelete(noteId, action.ids)
                }
            }
        }
    }

    private fun pushTextUndo() {
        val s = _state.value
        if (textUndoStack.size >= MAX_TEXT_UNDO) textUndoStack.removeFirst()
        textUndoStack.addLast(TextSnapshot(s.title, s.blocks))
        textRedoStack.clear()
        updateUndoButtons()
    }

    private fun pushUndo(action: InkAction) {
        undoStack.addLast(action)
        redoStack.clear()          // a new action makes the old "future" impossible
        updateUndoButtons()
    }

    private fun updateUndoButtons() {
        _state.update { s ->
            if (s.mode == EditorMode.Draw) {
                s.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
            } else {
                s.copy(canUndo = textUndoStack.isNotEmpty(), canRedo = textRedoStack.isNotEmpty())
            }
        }
    }

    private fun publishStrokes() {
        _state.update { it.copy(strokes = savedStrokes.filter { s -> s.id !in hiddenIds }) }
    }

    // ---------------- Saving ----------------

    private fun requestSave() {
        dirty = true
        _state.update { it.copy(saveStatus = SaveStatus.Saving) }
        saveRequests.tryEmit(Unit)
    }

    /** Saves now if anything changed. Safe to call many times (the lock lets one save run at a time). */
    suspend fun saveNow() = saveLock.withLock {
        if (!dirty || deleted || _state.value.isLoading) return@withLock
        dirty = false
        val s = _state.value
        try {
            notes.saveNote(noteId, s.title, s.blocks.toNoteContent())
            _state.update { it.copy(saveStatus = if (dirty) SaveStatus.Saving else SaveStatus.Saved) }
        } catch (e: CancellationException) {
            dirty = true
            throw e
        } catch (e: Exception) {
            dirty = true
            _state.update { it.copy(saveStatus = SaveStatus.Error) }
        }
    }

    /** Back button: save first, then leave (only once, even if tapped twice). */
    fun onBack(leave: () -> Unit) {
        if (leaving) return
        leaving = true
        viewModelScope.launch {
            saveNow()
            leave()
        }
    }

    /** The app went to the background (ON_STOP). */
    fun saveInBackground() {
        viewModelScope.launch { saveNow() }
    }

    fun stopDictation() {
        dictation.stop()
    }

    fun deleteNote(leave: () -> Unit) {
        if (leaving) return
        leaving = true
        deleted = true
        viewModelScope.launch {
            notes.delete(noteId)
            leave()
        }
    }

    companion object {
        fun factory(noteId: String) = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AutographApp
                NoteEditorViewModel(
                    noteId,
                    app.noteRepository,
                    app.folderRepository,
                    app.inkRepository,
                    app.userPreferences,
                    app,
                    app::ensureDictationReady,
                    app::isDictationModelInstalled,
                )
            }
        }
    }

    private fun toggleListen() {
        val s = _state.value
        if (s.isListening) {
            reader.stop()
            _state.update { it.copy(isListening = false, speakingBlockId = null) }
            return
        }
        val pieces = speechPieces(s.title, s.blocks)
        if (!s.canListen || pieces.isEmpty()) return
        _state.update { it.copy(isListening = true) }
        reader.speak(pieces)
    }

    private fun toggleDictation() {
        if (_state.value.isDictating) dictation.stop()
        else if (!isDictationModelInstalled()) {
            _state.update { it.copy(showDictationInstallPrompt = true) }
        }
        else {
            _state.update { it.copy(dictationText = "", dictationStatus = "", dictationError = null) }
            dictation.start()
        }
    }

    private fun insertDictationText(text: String) {
        if (text.isBlank() || deleted) return
        val id = _state.value.focusedBlockId ?: _state.value.blocks.lastOrNull { it.type.hasText }?.id ?: return
        val block = _state.value.blocks.firstOrNull { it.id == id } ?: return
        val cursor = block.value.selection.end.coerceIn(0, block.value.text.length)
        val spoken = text.trim()
        val separator = if (cursor > 0 && !block.value.text[cursor - 1].isWhitespace()) " " else ""
        val updated = block.value.copy(
            text = block.value.text.substring(0, cursor) + separator + spoken + block.value.text.substring(cursor),
            selection = androidx.compose.ui.text.TextRange(cursor + separator.length + spoken.length),
        )
        pushTextUndo()
        _state.update { it.copy(blocks = it.blocks.map { b -> if (b.id == id) b.copy(value = updated) else b }) }
        requestSave()
    }

    override fun onCleared() {
        dictation.stop()
        reader.shutdown()   // leaving the note stops the voice
    }
}

/** Eraser hit test: is ANY point of the stroke within [radius] of (x, y)? Everything in page widths. */
private fun InkStroke.touches(x: Float, y: Float, radius: Float): Boolean {
    val r = radius + width / 2
    var i = 0
    while (i + 1 < points.size) {
        val dx = points[i] - x
        val dy = points[i + 1] - y
        if (dx * dx + dy * dy <= r * r) return true
        i += 3
    }
    return false
}
