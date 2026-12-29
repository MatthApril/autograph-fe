package com.example.autograph_fe.ui.screens.editor

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.core.content.ContextCompat
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.autograph_fe.R
import com.example.autograph_fe.data.model.ColorHex
import com.example.autograph_fe.data.model.NoteContentCodec
import com.example.autograph_fe.data.sample.SampleNotes
import com.example.autograph_fe.ui.screens.editor.ink.DrawToolbar
import com.example.autograph_fe.ui.screens.editor.ink.InkCanvas
import com.example.autograph_fe.ui.screens.editor.ink.LiveStroke
import com.example.autograph_fe.ui.screens.editor.ink.ModeToggle
import com.example.autograph_fe.ui.screens.editor.ink.PenSettingsSheet
import com.example.autograph_fe.ui.screens.editor.ink.inkInput
import com.example.autograph_fe.ui.screens.library.MoveToFolderSheet
import com.example.autograph_fe.ui.components.AutographDialog
import com.example.autograph_fe.ui.theme.AutographTheme
import kotlinx.coroutines.launch

/** UI only: draws [state], reports taps/typing/drawing through [onEvent]. */
@Composable
fun NoteEditorScreen(state: EditorUiState, onEvent: (EditorEvent) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val scroll = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val drawing = state.mode == EditorMode.Draw
    val dictationLocked = state.isDictating

    // ---- NEW in C ----
    val live = remember { LiveStroke() }
    var pageWidthPx by remember { mutableFloatStateOf(0f) }
    // The touch code starts once; these let it always read the newest values
    val latestState by rememberUpdatedState(state)
    val latestOnEvent by rememberUpdatedState(onEvent)
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onEvent(EditorEvent.ToggleDictation)
        else scope.launch { snackbarHostState.showSnackbar("Izin mikrofon diperlukan untuk Dictation") }
    }
    val onMicClick = {
        if (state.isDictating || ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            onEvent(EditorEvent.ToggleDictation)
        } else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
    var showTypeHint by remember { mutableStateOf(true) }
    var showDrawHint by remember { mutableStateOf(true) }
    var showInsertSheet by remember { mutableStateOf(false) }
    var showMoveFolderSheet by remember { mutableStateOf(false) }
    val comingSoon: (String) -> Unit = { feature ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(resources.getString(R.string.coming_soon_format, feature))
        }
    }

    val shareNote: () -> Unit = {
        val shareTitle = state.title.ifBlank { resources.getString(R.string.untitled_note) }
        val body = NoteContentCodec.toPlainText(state.blocks.toNoteContent())
        val text = if (body.isBlank()) shareTitle else "$shareTitle\n\n$body"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, shareTitle)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, resources.getString(R.string.share_note)))
    }

    val wordCount = remember(state.title, state.blocks) {
        val text = buildString {
            append(state.title)
            append(' ')
            state.blocks.forEach {
                append(it.value.text)
                append(' ')
            }
        }
        text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    }
    val isEmptyNote = state.title.isBlank() &&
        state.blocks.all { it.value.text.isBlank() } &&
        state.strokes.isEmpty()
    val hasText = state.title.isNotBlank() ||
            state.blocks.any { it.type.hasText && it.value.text.isNotBlank() }

    BackHandler { onEvent(EditorEvent.Back) }   // the phone's back gesture also saves first

    // Cap off: hide the keyboard
    LaunchedEffect(drawing) { if (drawing) focusManager.clearFocus() }
    // New strokes arrived from Room: the "waiting" copies aren't needed anymore
    LaunchedEffect(state.strokes) { live.waiting.clear() }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            EditorTopBar(
                title = state.title,
                saveStatus = state.saveStatus,
                onBack = { onEvent(EditorEvent.Back) },
            ) {
                IconButton(onClick = { onEvent(EditorEvent.Undo) }, enabled = state.canUndo) {
                    Icon(
                        painter = painterResource(R.drawable.ic_undo),
                        contentDescription = stringResource(R.string.undo),
                        tint = if (state.canUndo) colors.onBackground else colors.onBackground.copy(alpha = 0.3f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = { onEvent(EditorEvent.Redo) }, enabled = state.canRedo) {
                    Icon(
                        painter = painterResource(R.drawable.ic_redo),
                        contentDescription = stringResource(R.string.redo),
                        tint = if (state.canRedo) colors.onBackground else colors.onBackground.copy(alpha = 0.3f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                val listenLabel = stringResource(if (state.isListening) R.string.listen_stop else R.string.listen)
                val canTap = state.isListening || (state.canListen && hasText)
                val contentColor = if (canTap) colors.onBackground else colors.onBackground.copy(alpha = 0.35f)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (state.isListening) colors.primary.copy(alpha = 0.12f) else colors.surface,
                            RoundedCornerShape(14.dp),
                        )
                        .border(1.dp, if (state.isListening) colors.primary else colors.outline, RoundedCornerShape(14.dp))
                        .clickable(enabled = canTap) { onEvent(EditorEvent.ToggleListen) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    Icon(
                        painter = painterResource(if (state.isListening) R.drawable.ic_close else R.drawable.ic_volume),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(text = listenLabel, style = MaterialTheme.typography.labelMedium, color = contentColor)
                }
                val exportLabel = stringResource(R.string.export_pdf_png)
                NoteMenu(
                    wordCount = wordCount,
                    onShare = shareNote,
                    onExport = { comingSoon(exportLabel) },
                    onMoveToFolder = { showMoveFolderSheet = true },
                    onDelete = { onEvent(EditorEvent.DeleteNote) },
                )
            }
        },
        bottomBar = {
            Column(Modifier.background(colors.surface).navigationBarsPadding().imePadding()) {
                if (drawing) {
                    DrawToolbar(tool = state.tool, onSelect = { onEvent(EditorEvent.SelectTool(it)) }, enabled = !dictationLocked)
                } else {
                    TypeToolbar(
                        focused = state.blocks.firstOrNull { it.id == state.focusedBlockId },
                        onEvent = onEvent,
                        onOpenInsert = { showInsertSheet = true },
                        onMicClick = onMicClick,
                        enabled = !dictationLocked,
                    )
                }
                ModeToggle(mode = state.mode, onChange = { onEvent(EditorEvent.SetMode(it)) }, enabled = !dictationLocked)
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
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .border(
                        width = 1.dp,
                        color = if (drawing) colors.primary.copy(alpha = 0.45f) else colors.outline,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .onSizeChanged { pageWidthPx = it.width.toFloat() }
                    .inkInput(
                        enabled = drawing && !dictationLocked && state.tool != InkTool.Hand,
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
                val ruleColor = colors.outline.copy(alpha = 0.45f)
                Box(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll, enabled = !drawing || state.tool == InkTool.Hand)
                        .drawBehind {
                            val spacing = 32.dp.toPx()
                            var y = 64.dp.toPx()
                            while (y < size.height) {
                                drawLine(
                                    color = ruleColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx(),
                                )
                                y += spacing
                            }
                        },
                ) {
                    EditorPage(state = state, readOnly = drawing || dictationLocked, onEvent = onEvent)
                    InkCanvas(
                        strokes = state.strokes,
                        live = live,
                        liveColor = ColorHex.withOpacity(state.currentPen.color, state.currentPen.opacity),
                        liveWidth = state.currentPen.width,
                        modifier = Modifier.matchParentSize(),
                    )
                }

                // Subtle dismissible helper pill matching Images 4-8
                val showHint = if (drawing) showDrawHint else (isEmptyNote && showTypeHint)
                if (showHint) {
                    EditorHelperPill(
                        text = stringResource(if (drawing) R.string.editor_hint_draw else R.string.editor_hint_type),
                        onDismiss = {
                            if (drawing) showDrawHint = false else showTypeHint = false
                        },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp, start = 16.dp, end = 16.dp),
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

    if (showInsertSheet) {
        val imageLabel = stringResource(R.string.insert_image)
        val tableLabel = stringResource(R.string.insert_table)
        val scanLabel = stringResource(R.string.insert_scan_whiteboard)
        InsertBottomSheet(
            onDismiss = { showInsertSheet = false },
            onInsertImage = { comingSoon(imageLabel) },
            onInsertChecklist = { onEvent(EditorEvent.SetBlockType(EditorBlockType.Checklist)) },
            onInsertTable = { comingSoon(tableLabel) },
            onInsertDivider = { onEvent(EditorEvent.InsertDivider) },
            onInsertDrawingSpace = { onEvent(EditorEvent.InsertDrawingSpace) },
            onScanWhiteboard = { comingSoon(scanLabel) },
        )
    }

    if (showMoveFolderSheet) {
        MoveToFolderSheet(
            folders = state.folders,
            currentFolderId = state.folderId,
            onSelectFolder = { folderId -> onEvent(EditorEvent.MoveToFolder(folderId)) },
            onDismiss = { showMoveFolderSheet = false },
        )
    }

    if (state.isDictating) {
        AutographDialog(
            title = stringResource(if (state.isTranscribing) R.string.dictation_transcribing_title else R.string.dictation_listening_title),
            message = state.dictationStatus.ifBlank {
                state.dictationText.ifBlank { stringResource(R.string.dictation_listening_message) }
            },
            primaryText = stringResource(R.string.dictation_stop),
            onPrimaryClick = { onEvent(EditorEvent.ToggleDictation) },
            onDismissRequest = { },
            iconRes = R.drawable.ic_mic,
        )
    }

    if (state.showDictationInstallPrompt) {
        AutographDialog(
            title = stringResource(R.string.dictation_install_title),
            message = stringResource(R.string.dictation_install_message, 153),
            primaryText = stringResource(R.string.dictation_install_button),
            onPrimaryClick = { onEvent(EditorEvent.ConfirmDictationInstall) },
            onDismissRequest = { onEvent(EditorEvent.DismissDictationInstall) },
            secondaryText = stringResource(R.string.dictation_install_cancel),
            onSecondaryClick = { onEvent(EditorEvent.DismissDictationInstall) },
            iconRes = R.drawable.ic_mic,
        )
    }

    state.dictationError?.let { error ->
        AutographDialog(
            title = stringResource(R.string.dictation_error_title),
            message = error,
            primaryText = "Tutup",
            onPrimaryClick = { onEvent(EditorEvent.DismissDictationError) },
            onDismissRequest = { onEvent(EditorEvent.DismissDictationError) },
            iconRes = R.drawable.ic_mic,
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
                    isSpeaking = block.id == state.speakingBlockId,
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

@Composable
private fun EditorHelperPill(
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .clip(CircleShape)
            .background(colors.surface.copy(alpha = 0.96f))
            .border(1.dp, colors.outline, CircleShape)
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_edit),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.clear),
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
        }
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
