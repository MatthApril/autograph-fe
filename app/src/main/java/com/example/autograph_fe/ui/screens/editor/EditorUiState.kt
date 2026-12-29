package com.example.autograph_fe.ui.screens.editor

import androidx.compose.ui.text.input.TextFieldValue
import com.example.autograph_fe.data.model.Folder
import com.example.autograph_fe.data.model.InkStroke
import com.example.autograph_fe.data.model.NoteBlock
import com.example.autograph_fe.data.model.Span
import com.example.autograph_fe.data.preferences.PenSettings

/** The kinds of blocks this editor handles. Image, table and drawing space are kept as-is ("Unsupported"). */
enum class EditorBlockType { Paragraph, Heading, Checklist, Bullet, Quote, Divider, Unsupported }

/** Blocks you can type in. (A divider is a line, an unsupported block is shown read-only.) */
val EditorBlockType.hasText: Boolean
    get() = this != EditorBlockType.Divider && this != EditorBlockType.Unsupported

/** One block, the way the editor sees it. */
data class EditorBlock(
    val id: String,
    val type: EditorBlockType,
    val value: TextFieldValue = TextFieldValue(""),   // text + cursor position
    val level: Int = 2,                               // headings only
    val checked: Boolean = false,                     // checklists only
    val indent: Int = 0,                              // bullets only: 0 = not nested
    val shortcut: String? = null,                     // typed shortcut that made this block ("- "), for Backspace
    val spans: List<Span> = emptyList(),              // bold / italic / color ranges
    val original: NoteBlock? = null,                  // untouched copy (needed for Unsupported)
)

enum class SaveStatus { Idle, Saving, Saved, Error }

/** NEW in C: cap on (Type) or cap off (Draw). */
enum class EditorMode { Type, Draw }

/** NEW in C: the Draw toolbar. */
enum class InkTool { Pen, Highlighter, Eraser, Hand }

/** Everything the editor screen shows: the "scoreboard". */
data class EditorUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val title: String = "",
    val blocks: List<EditorBlock> = emptyList(),
    val focusedBlockId: String? = null,
    val focusRequest: Int = 0,          // +1 means "move the keyboard to focusedBlockId"
    val saveStatus: SaveStatus = SaveStatus.Idle,
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val folderId: String? = null,
    val folders: List<Folder> = emptyList(),
    // ---- NEW in C: drawing ----
    val mode: EditorMode = EditorMode.Type,
    val tool: InkTool = InkTool.Pen,
    val pen: PenSettings = PenSettings.DefaultPen,
    val highlighter: PenSettings = PenSettings.DefaultHighlighter,
    val showPenSheet: Boolean = false,
    val strokes: List<InkStroke> = emptyList(),   // saved strokes, minus the ones being erased
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    // ---- Listen ----
    val canListen: Boolean = false,        // the phone has a voice we can use
    val isListening: Boolean = false,
    val speakingBlockId: String? = null,   // the line being read (TITLE_PIECE_ID for the title)
    val isDictating: Boolean = false,
    val isTranscribing: Boolean = false,
    val dictationText: String = "",
    val dictationStatus: String = "",
    val dictationError: String? = null,
    val showDictationInstallPrompt: Boolean = false,
)

/** Settings of the tool that's selected now (the eraser and hand use the pen's, but never draw). */
val EditorUiState.currentPen: PenSettings
    get() = if (tool == InkTool.Highlighter) highlighter else pen

/** Everything the user can do. The screen sends these; the ViewModel handles them. */
sealed interface EditorEvent {
    data object Back : EditorEvent
    data class TitleChanged(val title: String) : EditorEvent
    data class BlockChanged(val id: String, val value: TextFieldValue) : EditorEvent
    data class BlockFocused(val id: String) : EditorEvent
    data class BackspaceAtStart(val id: String) : EditorEvent
    data class ToggleChecked(val id: String) : EditorEvent
    data class SetBlockType(val type: EditorBlockType) : EditorEvent
    /** Bold / italic / color on the selected words. [value] = palette name, for color only. */
    data class ToggleStyle(val style: String, val value: String? = null) : EditorEvent
    /** Bullets only: +1 = nest deeper, -1 = less deep. */
    data class Indent(val delta: Int) : EditorEvent
    data object InsertDivider : EditorEvent
    data object InsertDrawingSpace : EditorEvent
    data object TogglePin : EditorEvent
    data object ToggleFavorite : EditorEvent
    data class MoveToFolder(val folderId: String?) : EditorEvent
    data object DeleteNote : EditorEvent
    // ---- NEW in C: drawing ----
    data class SetMode(val mode: EditorMode) : EditorEvent
    data class SelectTool(val tool: InkTool) : EditorEvent
    data class PenSettingsChanged(val settings: PenSettings) : EditorEvent
    data object ClosePenSheet : EditorEvent
    /** [points] = [x, y, t, ...] already in page widths. (A plain class: arrays and data classes don't mix.) */
    class StrokeFinished(val points: FloatArray) : EditorEvent
    /** The eraser touched ([x], [y]), in page widths. */
    data class EraseAt(val x: Float, val y: Float) : EditorEvent
    data object EraseEnd : EditorEvent
    data object Undo : EditorEvent
    data object Redo : EditorEvent
    data object ToggleListen : EditorEvent
    data object ToggleDictation : EditorEvent
    data class DictationText(val text: String) : EditorEvent
    data object DismissDictationError : EditorEvent
    data object ConfirmDictationInstall : EditorEvent
    data object DismissDictationInstall : EditorEvent
}
