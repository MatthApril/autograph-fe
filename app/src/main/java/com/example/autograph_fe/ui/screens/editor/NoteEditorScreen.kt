package com.example.autograph_fe.ui.screens.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autograph_fe.data.model.ColorHex
import com.example.autograph_fe.data.sample.SampleNotes
import com.example.autograph_fe.ui.screens.editor.ink.DrawToolbar
import com.example.autograph_fe.ui.screens.editor.ink.InkCanvas
import com.example.autograph_fe.ui.screens.editor.ink.LiveStroke
import com.example.autograph_fe.ui.screens.editor.ink.ModeToggle
import com.example.autograph_fe.ui.screens.editor.ink.PenSettingsSheet
import com.example.autograph_fe.ui.screens.editor.ink.inkInput
import com.example.autograph_fe.ui.theme.AutographTheme

/** UI only: draws [state], reports taps/typing/drawing through [onEvent]. */
@Composable
fun NoteEditorScreen(state: EditorUiState, onEvent: (EditorEvent) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val scroll = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val drawing = state.mode == EditorMode.Draw

    // ---- NEW in C ----
    val live = remember { LiveStroke() }
    var pageWidthPx by remember { mutableFloatStateOf(0f) }
    // The touch code starts once; these let it always read the newest values
    val latestState by rememberUpdatedState(state)
    val latestOnEvent by rememberUpdatedState(onEvent)

    BackHandler { onEvent(EditorEvent.Back) }   // the phone's back gesture also saves first

    // Cap off: hide the keyboard
    LaunchedEffect(drawing) { if (drawing) focusManager.clearFocus() }
    // New strokes arrived from Room: the "waiting" copies aren't needed anymore
    LaunchedEffect(state.strokes) { live.waiting.clear() }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            EditorTopBar(saveStatus = state.saveStatus, onBack = { onEvent(EditorEvent.Back) }) {
                if (drawing) {
                    TextButton(onClick = { onEvent(EditorEvent.Undo) }, enabled = state.canUndo) { Text("↶", fontSize = 22.sp) }
                    TextButton(onClick = { onEvent(EditorEvent.Redo) }, enabled = state.canRedo) { Text("↷", fontSize = 22.sp) }
                }
                NoteMenu(
                    isPinned = state.isPinned,
                    isFavorite = state.isFavorite,
                    onTogglePin = { onEvent(EditorEvent.TogglePin) },
                    onToggleFavorite = { onEvent(EditorEvent.ToggleFavorite) },
                    onDelete = { onEvent(EditorEvent.DeleteNote) },
                )
            }
        },
        bottomBar = {
            Column(Modifier.background(colors.surface).navigationBarsPadding().imePadding()) {
                if (drawing) {
                    DrawToolbar(tool = state.tool, onSelect = { onEvent(EditorEvent.SelectTool(it)) })
                } else {
                    TypeToolbar(
                        focused = state.blocks.firstOrNull { it.id == state.focusedBlockId },
                        onEvent = onEvent,
                    )
                }
                ModeToggle(mode = state.mode, onChange = { onEvent(EditorEvent.SetMode(it)) })
            }
        },
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.notFound -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("This note doesn't exist anymore.", color = colors.onBackground)
            }
            else -> Box(
                // The WINDOW: does not scroll. Touches for drawing are caught here.
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .onSizeChanged { pageWidthPx = it.width.toFloat() }
                    .inkInput(
                        enabled = drawing && state.tool != InkTool.Hand,
                        tool = state.tool,
                        scroll = scroll,
                        live = live,
                        onStrokeEnd = {
                            val pen = latestState.currentPen
                            val points = live.finish(pageWidthPx, ColorHex.withOpacity(pen.color, pen.opacity), pen.width)
                            if (points != null) latestOnEvent(EditorEvent.StrokeFinished(points))
                        },
                        onErase = { p ->
                            if (pageWidthPx > 0f) latestOnEvent(EditorEvent.EraseAt(p.x / pageWidthPx, p.y / pageWidthPx))
                        },
                        onEraseEnd = { latestOnEvent(EditorEvent.EraseEnd) },
                    ),
            ) {
                // The PAGE: scrolls. Text below, ink on top, both move together.
                Box(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll, enabled = !drawing || state.tool == InkTool.Hand),
                ) {
                    EditorPage(state = state, readOnly = drawing, onEvent = onEvent)
                    InkCanvas(
                        strokes = state.strokes,
                        live = live,
                        liveColor = ColorHex.withOpacity(state.currentPen.color, state.currentPen.opacity),
                        liveWidth = state.currentPen.width,
                        modifier = Modifier.matchParentSize(),
                    )
                }
            }
        }
    }

    if (state.showPenSheet) {
        PenSettingsSheet(
            title = if (state.tool == InkTool.Highlighter) "Highlighter" else "Pen",
            settings = state.currentPen,
            onChange = { onEvent(EditorEvent.PenSettingsChanged(it)) },
            onDismiss = { onEvent(EditorEvent.ClosePenSheet) },
        )
    }
}

/** The title + every block + empty room at the bottom. One Column (not LazyColumn): drawing needs the whole page. */
@Composable
fun EditorPage(state: EditorUiState, readOnly: Boolean, onEvent: (EditorEvent) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        TitleField(title = state.title, readOnly = readOnly, onChange = { onEvent(EditorEvent.TitleChanged(it)) })
        Spacer(Modifier.height(12.dp))
        state.blocks.forEachIndexed { index, block ->
            key(block.id) {
                BlockItem(
                    block = block,
                    isFocusTarget = block.id == state.focusedBlockId,
                    focusRequest = state.focusRequest,
                    // Backspace at the start does something unless this is a plain paragraph at the very top
                    handlesBackspace = index > 0 || block.type != EditorBlockType.Paragraph,
                    showPlaceholder = state.blocks.size == 1,
                    readOnly = readOnly,
                    onEvent = onEvent,
                )
            }
        }
        Spacer(Modifier.height(400.dp))   // room to keep writing (and drawing) below the text
    }
}

@Preview(showBackground = true, name = "Lecture · light")
@Composable
private fun EditorPreviewLight() {
    AutographTheme(darkTheme = false) {
        NoteEditorScreen(
            state = EditorUiState(
                isLoading = false,
                title = SampleNotes.lecture.title,
                blocks = SampleNotes.lecture.content.toEditorBlocks(),
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, name = "Shopping · dark · Draw")
@Composable
private fun EditorPreviewDark() {
    AutographTheme(darkTheme = true) {
        NoteEditorScreen(
            state = EditorUiState(
                isLoading = false,
                title = SampleNotes.shopping.title,
                blocks = SampleNotes.shopping.content.toEditorBlocks(),
                mode = EditorMode.Draw,
            ),
            onEvent = {},
        )
    }
}
