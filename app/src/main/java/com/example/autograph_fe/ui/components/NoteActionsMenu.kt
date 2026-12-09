package com.example.autograph_fe.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.autograph_fe.R

/** Shared destructive delete confirmation dialog used by Home swipe-delete and the Editor menu. */
@Composable
fun DeleteNoteDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AutographDialog(
        title = stringResource(R.string.delete_note_title),
        message = stringResource(R.string.delete_note_message),
        primaryText = stringResource(R.string.delete),
        onPrimaryClick = onConfirm,
        onDismissRequest = onDismiss,
        iconRes = R.drawable.ic_delete,
        secondaryText = stringResource(R.string.cancel),
        isDestructive = true,
    )
}

/**
 * Editor overflow menu (Image 4):
 * Share note, Export PDF or PNG, Move to folder, word count, Delete note (no divider).
 */
@Composable
fun EditorOverflowMenu(
    wordCount: Int,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onMoveToFolder: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Box(modifier) {
        IconButton(
            onClick = { open = true },
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_more_horiz),
                contentDescription = stringResource(R.string.more_options),
                tint = colors.onBackground,
                modifier = Modifier.size(22.dp),
            )
        }

        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = colors.surface,
        ) {
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_share),
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                },
                text = { Text(stringResource(R.string.share_note), style = MaterialTheme.typography.bodyMedium) },
                onClick = {
                    open = false
                    onShare()
                },
            )
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_description),
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                },
                text = { Text(stringResource(R.string.export_pdf_png), style = MaterialTheme.typography.bodyMedium) },
                onClick = {
                    open = false
                    onExport()
                },
            )
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_folder),
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                },
                text = { Text(stringResource(R.string.move_to_folder), style = MaterialTheme.typography.bodyMedium) },
                onClick = {
                    open = false
                    onMoveToFolder()
                },
            )
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_list_view),
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                },
                text = {
                    val label = if (wordCount == 1) {
                        stringResource(R.string.word_count_single)
                    } else {
                        stringResource(R.string.word_count_plural, wordCount)
                    }
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                },
                enabled = false,
                onClick = {},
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
                text = {
                    Text(
                        stringResource(R.string.delete_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.error,
                    )
                },
                onClick = {
                    open = false
                    confirmDelete = true
                },
            )
        }
    }

    if (confirmDelete) {
        DeleteNoteDialog(
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
