package com.example.autograph_fe.ui.screens.editor

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autograph_fe.R
import com.example.autograph_fe.data.model.DrawingSpaceBlock
import com.example.autograph_fe.data.model.ImageBlock
import com.example.autograph_fe.data.model.Palette
import com.example.autograph_fe.data.model.Span
import com.example.autograph_fe.data.model.SpanStyles
import com.example.autograph_fe.data.model.TableBlock
import com.example.autograph_fe.ui.components.EditorOverflowMenu
import com.example.autograph_fe.ui.theme.Amber
import com.example.autograph_fe.ui.theme.AutographTheme
import com.example.autograph_fe.ui.theme.Danger
import com.example.autograph_fe.ui.theme.Green
import com.example.autograph_fe.ui.theme.IndigoDeep
import com.example.autograph_fe.ui.theme.SourceSerif

// ---------------- Text styles (Figma: serif body 16/24, a bit larger on phones) ----------------

private val TitleStyle = TextStyle(fontFamily = SourceSerif, fontSize = 27.sp, lineHeight = 34.sp)
private val HeadingStyle = TextStyle(fontFamily = SourceSerif, fontSize = 22.sp, lineHeight = 30.sp)
private val BodyStyle = TextStyle(fontFamily = SourceSerif, fontSize = 17.sp, lineHeight = 26.sp)
private val Teal = Color(0xFF0F7B8A)

/** Palette name stored in a color span -> the color on screen. */
fun paletteColor(name: String?): Color = when (name) {
    Palette.INDIGO -> IndigoDeep
    Palette.AMBER -> Amber
    Palette.RED -> Danger
    Palette.TEAL -> Teal
    Palette.GREEN -> Green
    else -> Color.Unspecified
}

/** Paints bold / italic / color over the plain text, without changing the text itself. */
private class SpanTransformation(private val spans: List<Span>) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val styled = buildAnnotatedString {
            append(text.text)
            spans.forEach { s ->
                val start = s.start.coerceIn(0, text.length)
                val end = s.end.coerceIn(start, text.length)
                if (end > start) addStyle(s.toSpanStyle(), start, end)
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }
}

private fun Span.toSpanStyle(): SpanStyle = when (style) {
    SpanStyles.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
    SpanStyles.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
    SpanStyles.COLOR -> SpanStyle(color = paletteColor(value))
    else -> SpanStyle()
}

// ---------------- Top bar ----------------

@Composable
fun EditorTopBar(
    title: String,
    saveStatus: SaveStatus,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 6.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.back),
                tint = colors.onBackground,
            )
        }
        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
            Text(
                text = title.ifBlank { stringResource(R.string.untitled_note) },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SourceSerif,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                ),
                color = if (title.isBlank()) colors.onBackground.copy(alpha = 0.45f) else colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (saveStatus != SaveStatus.Idle) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (saveStatus == SaveStatus.Saved) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = AutographTheme.extraColors.success,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    Text(
                        text = when (saveStatus) {
                            SaveStatus.Saving -> "Saving…"
                            SaveStatus.Saved -> "Saved"
                            SaveStatus.Error -> "Couldn't save"
                            SaveStatus.Idle -> ""
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = when (saveStatus) {
                            SaveStatus.Error -> colors.error
                            SaveStatus.Saved -> AutographTheme.extraColors.success
                            else -> colors.onBackground.copy(alpha = 0.55f)
                        },
                    )
                }
            }
        }
        actions()
    }
}

// ---------------- ⋯ menu ----------------

@Composable
fun NoteMenu(
    wordCount: Int,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onMoveToFolder: () -> Unit,
    onDelete: () -> Unit,
) {
    EditorOverflowMenu(
        wordCount = wordCount,
        onShare = onShare,
        onExport = onExport,
        onMoveToFolder = onMoveToFolder,
        onDelete = onDelete,
    )
}

// ---------------- Title ----------------

@Composable
fun TitleField(title: String, readOnly: Boolean, onChange: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        value = title,
        onValueChange = { onChange(it.replace("\n", "")) },   // titles stay on one line
        readOnly = readOnly,
        textStyle = TitleStyle.copy(color = colors.onBackground),
        cursorBrush = SolidColor(colors.primary),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box {
                if (title.isEmpty()) {
                    Text("Untitled note", style = TitleStyle, color = colors.onBackground.copy(alpha = 0.35f))
                }
                inner()
            }
        },
    )
}

// ---------------- One block ----------------

@Composable
fun BlockItem(
    block: EditorBlock,
    isFocusTarget: Boolean,
    focusRequest: Int,
    handlesBackspace: Boolean,
    showPlaceholder: Boolean,
    readOnly: Boolean,
    onEvent: (EditorEvent) -> Unit,
    isSpeaking: Boolean = false,
) {
    when (block.type) {
        EditorBlockType.Unsupported -> {
            UnsupportedBlock(block)
            return
        }
        EditorBlockType.Divider -> {
            HorizontalDivider(Modifier.padding(vertical = 14.dp))
            return
        }
        else -> Unit
    }
    val colors = MaterialTheme.colorScheme
    val focusRequester = remember { FocusRequester() }

    // When the ViewModel asks to move the keyboard here (after Enter / Backspace / delete)
    LaunchedEffect(focusRequest) {
        if (isFocusTarget && focusRequest > 0) focusRequester.requestFocus()
    }

    val base = if (block.type == EditorBlockType.Heading) HeadingStyle else BodyStyle
    val style = base.copy(
        color = when {
            block.checked -> colors.onBackground.copy(alpha = 0.45f)
            block.type == EditorBlockType.Quote -> colors.onBackground.copy(alpha = 0.75f)
            else -> colors.onBackground
        },
        fontStyle = if (block.type == EditorBlockType.Quote) FontStyle.Italic else FontStyle.Normal,
        textDecoration = if (block.checked) TextDecoration.LineThrough else TextDecoration.None,
    )
    val transformation = remember(block.spans) { SpanTransformation(block.spans) }

    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(
                if (isSpeaking) colors.primary.copy(alpha = 0.12f) else Color.Transparent,
                RoundedCornerShape(6.dp),
            )
            .padding(start = if (block.type == EditorBlockType.Bullet) (block.indent * 20).dp else 0.dp)
            .padding(vertical = 2.dp),
    ) {
        // What sits left of the text
        when (block.type) {
            EditorBlockType.Checklist -> Checkbox(
                checked = block.checked,
                onCheckedChange = if (readOnly) null else { _ -> onEvent(EditorEvent.ToggleChecked(block.id)) },
            )
            EditorBlockType.Bullet -> Text(
                text = BulletGlyphs[block.indent % BulletGlyphs.size],
                style = BodyStyle.copy(color = colors.onBackground.copy(alpha = 0.6f)),
                modifier = Modifier.width(20.dp),
            )
            EditorBlockType.Quote -> {
                Box(Modifier.width(3.dp).fillMaxHeight().background(Amber))
                Spacer(Modifier.width(12.dp))
            }
            else -> Unit
        }
        BasicTextField(
            value = block.value,
            onValueChange = { onEvent(EditorEvent.BlockChanged(block.id, it)) },
            readOnly = readOnly,
            textStyle = style,
            cursorBrush = SolidColor(colors.primary),
            visualTransformation = transformation,
            modifier = Modifier
                .weight(1f)
                .padding(top = if (block.type == EditorBlockType.Checklist) 12.dp else 0.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { if (it.isFocused) onEvent(EditorEvent.BlockFocused(block.id)) }
                .onPreviewKeyEvent { e ->
                    val atStart = block.value.selection.collapsed && block.value.selection.start == 0
                    if (e.type == KeyEventType.KeyDown && e.key == Key.Backspace && atStart && handlesBackspace) {
                        onEvent(EditorEvent.BackspaceAtStart(block.id))
                        true
                    } else {
                        false
                    }
                },
            decorationBox = { inner ->
                Box {
                    if (showPlaceholder && block.value.text.isEmpty()) {
                        Text("Start writing…", style = style.copy(color = colors.onBackground.copy(alpha = 0.35f)))
                    }
                    inner()
                }
            },
        )
    }
}

private val BulletGlyphs = listOf("•", "◦", "▪", "‣")

/** Blocks the editor can't edit yet (image, table, drawing space): shown read-only, saved untouched. */
@Composable
private fun UnsupportedBlock(block: EditorBlock) {
    val colors = MaterialTheme.colorScheme
    val muted = colors.onBackground.copy(alpha = 0.6f)
    when (val original = block.original) {
        is TableBlock -> TableGrid(original)
        is DrawingSpaceBlock -> Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f / original.height.coerceAtLeast(0.05f))   // height = width × height
                .padding(vertical = 6.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.onBackground.copy(alpha = 0.04f)),
        ) {
            Text("DRAWING SPACE", style = MaterialTheme.typography.labelSmall, color = muted, modifier = Modifier.padding(8.dp))
        }
        else -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.onBackground.copy(alpha = 0.06f))
                .padding(14.dp),
        ) {
            val label = if (original is ImageBlock) "Image" else "Block"
            Text("$label · not editable yet", style = MaterialTheme.typography.labelMedium, color = muted)
        }
    }
}

/** A table, read-only: equal-width columns, the first row bold when [TableBlock.header] is true. */
@Composable
private fun TableGrid(table: TableBlock) {
    val colors = MaterialTheme.colorScheme
    val line = colors.onBackground.copy(alpha = 0.15f)
    val columns = table.rows.maxOfOrNull { it.size } ?: 0
    if (columns == 0) return
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, line, RoundedCornerShape(10.dp)),
    ) {
        table.rows.forEachIndexed { r, row ->
            val isHeader = table.header && r == 0
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .background(if (isHeader) colors.onBackground.copy(alpha = 0.05f) else Color.Transparent),
            ) {
                repeat(columns) { c ->
                    Text(
                        text = row.getOrElse(c) { "" },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isHeader) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = colors.onBackground,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .border(0.5.dp, line)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

// ---------------- Type toolbar (above the keyboard) ----------------

/**
 * ONE row that changes with what you're doing (like the newest Apple Notes):
 * - nothing selected -> LINE tools: block type (¶ H ☑ • ❝), divider, indent, delete block
 * - words selected   -> WORD tools: B, I and 5 colors (they touch only the selected letters)
 */
@Composable
fun TypeToolbar(
    focused: EditorBlock?,
    onEvent: (EditorEvent) -> Unit,
    onOpenInsert: () -> Unit,
    onMicClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val type = focused?.type
    val editable = type != null && type.hasText
    val selection = focused?.value?.selection
    val hasSelection = editable && selection != null && !selection.collapsed

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        if (hasSelection) {
            val spans = focused!!.spans
            fun active(style: String, value: String? = null) =
                hasStyle(spans, selection!!.min, selection.max, style, value)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            ) {
                ToolChip("B", selected = active(SpanStyles.BOLD), enabled = enabled) { onEvent(EditorEvent.ToggleStyle(SpanStyles.BOLD)) }
                ToolChip("I", selected = active(SpanStyles.ITALIC), enabled = enabled) { onEvent(EditorEvent.ToggleStyle(SpanStyles.ITALIC)) }
                Spacer(Modifier.width(6.dp))
                listOf(Palette.INDIGO, Palette.AMBER, Palette.RED, Palette.TEAL, Palette.GREEN).forEach { name ->
                    ColorDot(color = paletteColor(name), selected = active(SpanStyles.COLOR, name), enabled = enabled) {
                        onEvent(EditorEvent.ToggleStyle(SpanStyles.COLOR, name))
                    }
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),   // swipe if it doesn't fit
            ) {
                listOf(
                    "¶" to EditorBlockType.Paragraph,
                    "H₂" to EditorBlockType.Heading,
                    "☑" to EditorBlockType.Checklist,
                    "•" to EditorBlockType.Bullet,
                    "❝" to EditorBlockType.Quote,
                ).forEach { (label, t) ->
                    ToolChip(label, selected = type == t, enabled = editable && enabled) { onEvent(EditorEvent.SetBlockType(t)) }
                }
                ToolChip("⇤", selected = false, enabled = type == EditorBlockType.Bullet && enabled) { onEvent(EditorEvent.Indent(-1)) }
                ToolChip("⇥", selected = false, enabled = type == EditorBlockType.Bullet && enabled) { onEvent(EditorEvent.Indent(+1)) }
            }
        }

        // "+ Insert" pill (replaces "Delete" per Image 4)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(colors.onSurface.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
                .clickable(enabled = enabled, onClick = onOpenInsert)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null,
                tint = colors.onSurface,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.insert),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurface,
            )
        }
        IconButton(onClick = onMicClick, modifier = Modifier.size(36.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_mic),
                contentDescription = null,
                tint = colors.onSurface,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsertBottomSheet(
    onDismiss: () -> Unit,
    onInsertImage: () -> Unit,
    onInsertChecklist: () -> Unit,
    onInsertTable: () -> Unit,
    onInsertDivider: () -> Unit,
    onInsertDrawingSpace: () -> Unit,
    onScanWhiteboard: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.add_to_page),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.insert),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onSurface,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.clear),
                        tint = colors.onSurface,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                InsertTile(
                    iconRes = R.drawable.ic_image,
                    labelRes = R.string.insert_image,
                    onClick = { onDismiss(); onInsertImage() },
                    modifier = Modifier.weight(1f),
                )
                InsertTile(
                    iconRes = R.drawable.ic_check,
                    labelRes = R.string.insert_checklist,
                    onClick = { onDismiss(); onInsertChecklist() },
                    modifier = Modifier.weight(1f),
                )
                InsertTile(
                    iconRes = R.drawable.ic_grid_view,
                    labelRes = R.string.insert_table,
                    onClick = { onDismiss(); onInsertTable() },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                InsertTile(
                    iconRes = R.drawable.ic_more_horiz,
                    labelRes = R.string.insert_divider,
                    onClick = { onDismiss(); onInsertDivider() },
                    modifier = Modifier.weight(1f),
                )
                InsertTile(
                    iconRes = R.drawable.ic_edit,
                    labelRes = R.string.insert_drawing_space,
                    onClick = { onDismiss(); onInsertDrawingSpace() },
                    modifier = Modifier.weight(1f),
                )
                InsertTile(
                    iconRes = R.drawable.ic_scan,
                    labelRes = R.string.insert_scan_whiteboard,
                    onClick = { onDismiss(); onScanWhiteboard() },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.insert_drawing_space_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun InsertTile(
    @DrawableRes iconRes: Int,
    @StringRes labelRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(shape)
            .background(colors.surface, shape)
            .border(1.dp, colors.outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AutographTheme.extraColors.halo),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A small rounded button used by both toolbars. */
@Composable
fun ToolChip(label: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.primary.copy(alpha = 0.15f) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.35f),
        )
    }
}

/** One color button. Tap again on the same color to remove it. */
@Composable
private fun ColorDot(color: Color, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (enabled) color else color.copy(alpha = 0.3f))
                .border(if (selected) 2.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape),
        )
    }
}
