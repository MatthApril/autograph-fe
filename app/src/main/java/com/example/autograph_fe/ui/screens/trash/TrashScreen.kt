package com.example.autograph_fe.ui.screens.trash

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.autograph_fe.R
import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.model.NoteContentCodec
import com.example.autograph_fe.ui.components.AutographDialog
import com.example.autograph_fe.ui.components.DialogLayout
import com.example.autograph_fe.ui.theme.AutographTheme
import com.example.autograph_fe.ui.util.asString

@Composable
fun TrashRoute(
    onBack: () -> Unit,
    viewModel: TrashViewModel = viewModel(factory = TrashViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    TrashScreen(
        state = state,
        onBack = onBack,
        onItemClick = viewModel::openItemSheet,
        onDismissSheet = viewModel::dismissItemSheet,
        onRestore = viewModel::restore,
        onRequestDeleteForever = viewModel::requestDeleteForever,
        onDismissDeleteForever = viewModel::dismissDeleteForever,
        onConfirmDeleteForever = viewModel::confirmDeleteForever,
        onRequestEmpty = viewModel::requestEmptyConfirm,
        onDismissEmpty = viewModel::dismissEmptyConfirm,
        onConfirmEmpty = viewModel::confirmEmptyTrash,
        onConsumeSnackbar = viewModel::consumeSnackbar,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    state: TrashUiState,
    onBack: () -> Unit,
    onItemClick: (TrashItem) -> Unit,
    onDismissSheet: () -> Unit,
    onRestore: (String) -> Unit,
    onRequestDeleteForever: (TrashItem) -> Unit,
    onDismissDeleteForever: () -> Unit,
    onConfirmDeleteForever: () -> Unit,
    onRequestEmpty: () -> Unit,
    onDismissEmpty: () -> Unit,
    onConfirmEmpty: () -> Unit,
    onConsumeSnackbar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarText = state.snackbarMessage?.asString()

    LaunchedEffect(snackbarText) {
        val message = snackbarText ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onConsumeSnackbar()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(56.dp)
                    .padding(horizontal = 8.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.back),
                        tint = colors.onBackground,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.recently_deleted),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onBackground,
                    modifier = Modifier.align(Alignment.Center),
                )
                TextButton(
                    onClick = onRequestEmpty,
                    enabled = state.items.isNotEmpty(),
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    Text(
                        text = stringResource(R.string.trash_empty_action),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.items.isNotEmpty()) colors.error else colors.onSurfaceVariant.copy(alpha = 0.45f),
                    )
                }
            }
        },
    ) { padding ->
        if (state.items.isEmpty() && !state.isLoading) {
            TrashEmptyState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = padding.calculateTopPadding() + 4.dp,
                    bottom = padding.calculateBottomPadding() + 24.dp,
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background),
            ) {
                item(key = "retention_hint") {
                    Text(
                        text = stringResource(R.string.trash_retention_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 14.dp),
                    )
                }

                itemsIndexed(
                    items = state.items,
                    key = { _, item -> item.note.id },
                ) { index, item ->
                    TrashNoteRow(
                        item = item,
                        onClick = { onItemClick(item) },
                    )
                    if (index < state.items.lastIndex) {
                        HorizontalDivider(color = colors.outline.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }

    val selected = state.selectedItem
    if (selected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val displayTitle = selected.note.title.ifBlank { stringResource(R.string.untitled_note) }
        ModalBottomSheet(
            onDismissRequest = onDismissSheet,
            sheetState = sheetState,
            containerColor = colors.surface,
            contentColor = colors.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                Spacer(Modifier.height(6.dp))
                SheetActionRow(
                    iconRes = R.drawable.ic_undo,
                    label = stringResource(R.string.trash_restore),
                    tint = colors.onSurface,
                    onClick = { onRestore(selected.note.id) },
                )
                HorizontalDivider(
                    color = colors.outline.copy(alpha = 0.7f),
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                SheetActionRow(
                    iconRes = R.drawable.ic_close,
                    label = stringResource(R.string.trash_delete_forever),
                    tint = colors.error,
                    onClick = { onRequestDeleteForever(selected) },
                )
            }
        }
    }

    val pendingDelete = state.pendingDeleteItem
    if (pendingDelete != null) {
        val displayTitle = pendingDelete.note.title.ifBlank { stringResource(R.string.untitled_note) }
        AutographDialog(
            title = stringResource(R.string.trash_delete_forever_title),
            message = stringResource(R.string.trash_delete_forever_message, displayTitle),
            primaryText = stringResource(R.string.delete),
            secondaryText = stringResource(R.string.cancel),
            isDestructive = true,
            layout = DialogLayout.StartAligned,
            onPrimaryClick = onConfirmDeleteForever,
            onDismissRequest = onDismissDeleteForever,
        )
    }

    if (state.showEmptyConfirm) {
        val count = state.items.size
        val message = if (count == 1) {
            stringResource(R.string.trash_empty_message_single)
        } else {
            stringResource(R.string.trash_empty_message_plural, count)
        }
        AutographDialog(
            title = stringResource(R.string.trash_empty_title),
            message = message,
            primaryText = stringResource(R.string.trash_empty_action),
            secondaryText = stringResource(R.string.cancel),
            isDestructive = true,
            layout = DialogLayout.StartAligned,
            onPrimaryClick = onConfirmEmpty,
            onDismissRequest = onDismissEmpty,
        )
    }
}

@Composable
private fun TrashNoteRow(
    item: TrashItem,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val title = item.note.title.ifBlank { stringResource(R.string.untitled_note) }
    val deletedLabel = when (item.daysAgo) {
        0 -> stringResource(R.string.trash_deleted_today)
        1 -> stringResource(R.string.trash_deleted_one_day_ago)
        else -> stringResource(R.string.trash_deleted_days_ago, item.daysAgo)
    }
    val leftLabel = if (item.daysLeft == 1) {
        stringResource(R.string.trash_days_left_single)
    } else {
        stringResource(R.string.trash_days_left_plural, item.daysLeft)
    }
    val subtitle = buildAnnotatedString {
        withStyle(SpanStyle(color = colors.onSurfaceVariant)) {
            append(deletedLabel)
            append(" · ")
        }
        withStyle(
            SpanStyle(color = if (item.isExpiringSoon) colors.error else colors.onSurfaceVariant),
        ) {
            append(leftLabel)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
            ),
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SheetActionRow(
    iconRes: Int,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = tint,
        )
    }
}

@Composable
private fun TrashEmptyState(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(horizontal = 32.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_delete),
            contentDescription = null,
            tint = colors.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.trash_empty_state_title),
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
            color = colors.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.trash_empty_state_body),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

private fun sampleTrashNote(id: String, title: String) = Note(
    id = id,
    folderId = null,
    title = title,
    content = NoteContentCodec.empty(),
    plainText = "",
    hasInk = false,
    hasImage = false,
    isFavorite = false,
    pinnedAt = null,
    createdAt = 0L,
    updatedAt = 0L,
    deletedAt = 1L,
)

@Preview(name = "Trash List · Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "Trash List · Light", showBackground = true)
@Composable
private fun TrashScreenListPreview() {
    AutographTheme {
        TrashScreen(
            state = TrashUiState(
                isLoading = false,
                items = listOf(
                    TrashItem(sampleTrashNote("1", "Calculus — limits"), daysAgo = 2, daysLeft = 28),
                    TrashItem(sampleTrashNote("2", "Shopping list"), daysAgo = 9, daysLeft = 21),
                    TrashItem(sampleTrashNote("3", ""), daysAgo = 26, daysLeft = 4),
                ),
            ),
            onBack = {},
            onItemClick = {},
            onDismissSheet = {},
            onRestore = {},
            onRequestDeleteForever = {},
            onDismissDeleteForever = {},
            onConfirmDeleteForever = {},
            onRequestEmpty = {},
            onDismissEmpty = {},
            onConfirmEmpty = {},
            onConsumeSnackbar = {},
        )
    }
}

@Preview(name = "Trash Empty · Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "Trash Empty · Light", showBackground = true)
@Composable
private fun TrashScreenEmptyPreview() {
    AutographTheme {
        TrashScreen(
            state = TrashUiState(isLoading = false, items = emptyList()),
            onBack = {},
            onItemClick = {},
            onDismissSheet = {},
            onRestore = {},
            onRequestDeleteForever = {},
            onDismissDeleteForever = {},
            onConfirmDeleteForever = {},
            onRequestEmpty = {},
            onDismissEmpty = {},
            onConfirmEmpty = {},
            onConsumeSnackbar = {},
        )
    }
}
