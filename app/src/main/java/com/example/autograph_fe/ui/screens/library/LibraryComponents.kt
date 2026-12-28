package com.example.autograph_fe.ui.screens.library

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autograph_fe.R
import com.example.autograph_fe.data.model.Folder
import com.example.autograph_fe.data.model.FolderColors
import com.example.autograph_fe.data.model.FolderIcons
import com.example.autograph_fe.ui.theme.Amber
import com.example.autograph_fe.ui.theme.AutographTheme
import com.example.autograph_fe.ui.theme.Danger
import com.example.autograph_fe.ui.theme.Green
import com.example.autograph_fe.ui.theme.Indigo
import com.example.autograph_fe.ui.theme.SourceSerif
import com.example.autograph_fe.ui.theme.softShadow

private const val MAX_FOLDER_NAME_LENGTH = 30

fun folderColor(key: String): Color = when (key) {
    FolderColors.INDIGO -> Indigo
    FolderColors.AMBER -> Amber
    FolderColors.GREEN -> Green
    FolderColors.RED -> Danger
    FolderColors.GRAY -> Color(0xFF6B6A70)
    FolderColors.ROSE -> Color(0xFFC27279)
    else -> Indigo
}

@DrawableRes
fun folderIconRes(key: String): Int = when (key) {
    FolderIcons.STAR -> R.drawable.ic_star_outline
    FolderIcons.BOOK -> R.drawable.ic_book
    FolderIcons.HEART -> R.drawable.ic_heart
    FolderIcons.BRIEFCASE -> R.drawable.ic_briefcase
    FolderIcons.LIGHTBULB -> R.drawable.ic_lightbulb
    else -> R.drawable.ic_folder
}

@Composable
fun LibraryTabContent(
    folders: List<Folder>,
    totalNotesCount: Int,
    onOpenFolder: (String) -> Unit,
    onNewFolderClick: () -> Unit,
    modifier: Modifier = Modifier,
    trashCount: Int = 0,
    onOpenTrash: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val cardShape = RoundedCornerShape(18.dp)

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "library_header") {
            Column {
                Text(
                    text = stringResource(R.string.library_eyebrow),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.library_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.onBackground,
                )
            }
        }

        item(key = "library_summary") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clip(cardShape)
                    .background(colors.surface, cardShape)
                    .border(1.dp, colors.outline, cardShape)
                    .padding(vertical = 18.dp),
            ) {
                SummaryStat(
                    count = totalNotesCount,
                    label = stringResource(R.string.library_notes_label),
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(
                    color = colors.outline,
                    modifier = Modifier.fillMaxHeight(),
                )
                SummaryStat(
                    count = folders.size,
                    label = stringResource(R.string.library_folders_label),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (folders.isEmpty()) {
            item(key = "folders_empty") {
                val isLight = colors.background.luminance() > 0.5f
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 36.dp, bottom = 24.dp, start = 20.dp, end = 20.dp),
                ) {
                    Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(68.dp)
                                .graphicsLayer { rotationZ = -6f }
                                .clip(RoundedCornerShape(20.dp))
                                .background(AutographTheme.extraColors.halo),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_folder),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = (-2).dp, y = (-2).dp)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.background)
                                .padding(2.5.dp)
                                .clip(CircleShape)
                                .background(colors.primary),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_add),
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = stringResource(R.string.no_folders_yet_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onBackground,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.no_folders_yet_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(Modifier.height(22.dp))

                    Button(
                        onClick = onNewFolderClick,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = if (isLight) Modifier.softShadow(CircleShape) else Modifier,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.create_first_folder),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        } else {
            item(key = "folders_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.folders_section),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                        ),
                        color = colors.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onNewFolderClick)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            tint = AutographTheme.extraColors.link,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.new_folder),
                            style = MaterialTheme.typography.labelMedium,
                            color = AutographTheme.extraColors.link,
                        )
                    }
                }
            }

            item(key = "folders_list") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(colors.surface, cardShape)
                        .border(1.dp, colors.outline, cardShape),
                ) {
                    folders.forEachIndexed { index, folder ->
                        FolderRow(
                            folder = folder,
                            showDragHandle = true,
                            onClick = { onOpenFolder(folder.id) },
                        )
                        if (index < folders.lastIndex) {
                            HorizontalDivider(color = colors.outline.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }

        item(key = "recently_deleted_row") {
            RecentlyDeletedRow(
                count = trashCount,
                cardShape = cardShape,
                onClick = onOpenTrash,
            )
        }
    }
}

@Composable
private fun RecentlyDeletedRow(
    count: Int,
    cardShape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.surface, cardShape)
            .border(1.dp, colors.outline, cardShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.background),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.recently_deleted),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SummaryStat(
    count: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = SourceSerif),
            color = colors.onSurface,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
fun FolderRow(
    folder: Folder,
    showDragHandle: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val tint = folderColor(folder.color)
    val countText = if (folder.noteCount == 1) {
        stringResource(R.string.notes_count_single)
    } else {
        stringResource(R.string.notes_count_plural, folder.noteCount)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(if (selected) AutographTheme.extraColors.halo.copy(alpha = 0.45f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        if (showDragHandle) {
            Icon(
                painter = painterResource(R.drawable.ic_drag_indicator),
                contentDescription = null,
                tint = colors.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(10.dp))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.14f)),
        ) {
            Icon(
                painter = painterResource(folderIconRes(folder.icon)),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = folder.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = countText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                ),
                color = colors.onSurfaceVariant,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderEditorSheet(
    initialFolder: Folder? = null,
    focusNameOnOpen: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (name: String, color: String, icon: String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isEdit = initialFolder != null
    var name by remember(initialFolder) { mutableStateOf(initialFolder?.name.orEmpty()) }
    var selectedColor by remember(initialFolder) {
        mutableStateOf(initialFolder?.color ?: FolderColors.INDIGO)
    }
    var selectedIcon by remember(initialFolder) {
        mutableStateOf(initialFolder?.icon ?: FolderIcons.FOLDER)
    }
    var showNameError by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val isNameFocused by interactionSource.collectIsFocusedAsState()

    LaunchedEffect(focusNameOnOpen) {
        if (focusNameOnOpen) focusRequester.requestFocus()
    }

    val previewTint = folderColor(selectedColor)
    val previewCount = initialFolder?.noteCount ?: 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.organize_notes_eyebrow),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(if (isEdit) R.string.edit_folder else R.string.new_folder),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onSurface,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.cancel),
                        tint = colors.onSurface,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Live preview card (Images 6-8)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.background)
                    .border(1.dp, colors.outline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(previewTint.copy(alpha = 0.14f)),
                ) {
                    Icon(
                        painter = painterResource(folderIconRes(selectedIcon)),
                        contentDescription = null,
                        tint = previewTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = name.trim().ifEmpty { stringResource(R.string.folder_name_label) },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val countLabel = if (previewCount == 1) {
                        stringResource(R.string.notes_count_single)
                    } else {
                        stringResource(R.string.notes_count_plural, previewCount)
                    }
                    Text(
                        text = countLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Normal,
                            fontSize = 11.sp,
                        ),
                        color = colors.onSurfaceVariant,
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.folder_name_label),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))

            val inputShape = RoundedCornerShape(14.dp)
            BasicTextField(
                value = name,
                onValueChange = { next ->
                    name = next.replace("\n", "").take(MAX_FOLDER_NAME_LENGTH)
                    if (name.isNotBlank()) showNameError = false
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                interactionSource = interactionSource,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .focusRequester(focusRequester)
                    .then(
                        if (isNameFocused && !showNameError) {
                            Modifier.dropShadow(
                                inputShape,
                                Shadow(radius = 0.dp, spread = 3.dp, color = colors.primary.copy(alpha = 0.14f)),
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(inputShape)
                    .background(colors.surface, inputShape)
                    .border(
                        width = 1.dp,
                        color = when {
                            showNameError -> colors.error
                            isNameFocused -> colors.primary
                            else -> colors.outline
                        },
                        shape = inputShape,
                    ),
                decorationBox = { inner ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                    ) {
                        Box(Modifier.weight(1f)) {
                            if (name.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.folder_name_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                                )
                            }
                            inner()
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${name.length}/$MAX_FOLDER_NAME_LENGTH",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Normal,
                                fontSize = 11.sp,
                            ),
                            color = colors.onSurfaceVariant,
                        )
                    }
                },
            )

            if (showNameError) {
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_error),
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.folder_name_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.error,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.folder_color_label),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                FolderColors.all.forEach { colorKey ->
                    val swatch = folderColor(colorKey)
                    val isSelected = colorKey == selectedColor
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .then(
                                if (isSelected) Modifier.border(2.dp, swatch, CircleShape)
                                else Modifier.border(1.dp, colors.outline, CircleShape)
                            )
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(swatch, CircleShape)
                            .clickable { selectedColor = colorKey },
                    ) {
                        if (isSelected) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.folder_icon_label),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                FolderIcons.all.forEach { iconKey ->
                    val isSelected = iconKey == selectedIcon
                    val tileShape = RoundedCornerShape(12.dp)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(tileShape)
                            .background(
                                if (isSelected) previewTint.copy(alpha = 0.14f) else colors.surface,
                                tileShape,
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) previewTint else colors.outline,
                                shape = tileShape,
                            )
                            .clickable { selectedIcon = iconKey },
                    ) {
                        Icon(
                            painter = painterResource(folderIconRes(iconKey)),
                            contentDescription = null,
                            tint = if (isSelected) previewTint else colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, colors.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.surface,
                        contentColor = colors.onSurface,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.cancel), style = MaterialTheme.typography.labelLarge)
                }

                val valid = name.isNotBlank()
                Button(
                    onClick = {
                        if (!valid) {
                            showNameError = true
                        } else {
                            onSave(name.trim(), selectedColor, selectedIcon)
                            onDismiss()
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (valid) colors.primary else colors.primary.copy(alpha = 0.42f),
                        contentColor = colors.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(
                        text = stringResource(if (isEdit) R.string.save_changes else R.string.create_folder),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveToFolderSheet(
    folders: List<Folder>,
    currentFolderId: String?,
    onSelectFolder: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val cardShape = RoundedCornerShape(18.dp)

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
                        text = stringResource(R.string.organize_note_eyebrow),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.move_to_folder),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onSurface,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.cancel),
                        tint = colors.onSurface,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(colors.surface, cardShape)
                    .border(1.dp, colors.outline, cardShape),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (currentFolderId == null) AutographTheme.extraColors.halo.copy(alpha = 0.45f)
                            else Color.Transparent
                        )
                        .clickable {
                            onSelectFolder(null)
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.background),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_description),
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.no_folder),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.all_notes_only),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.sp,
                            ),
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }

                folders.forEach { folder ->
                    HorizontalDivider(color = colors.outline.copy(alpha = 0.7f))
                    FolderRow(
                        folder = folder,
                        showDragHandle = false,
                        selected = currentFolderId == folder.id,
                        onClick = {
                            onSelectFolder(folder.id)
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}
