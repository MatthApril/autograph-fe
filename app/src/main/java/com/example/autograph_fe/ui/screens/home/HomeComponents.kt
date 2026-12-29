package com.example.autograph_fe.ui.screens.home

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autograph_fe.R
import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.model.UserProfile
import com.example.autograph_fe.data.model.NoteContentCodec
import com.example.autograph_fe.ui.theme.Amber
import com.example.autograph_fe.ui.theme.AutographTheme
import com.example.autograph_fe.ui.theme.Danger
import com.example.autograph_fe.ui.theme.Green
import com.example.autograph_fe.ui.theme.Indigo
import com.example.autograph_fe.ui.theme.SourceSerif
import com.example.autograph_fe.ui.theme.softShadow
import com.example.autograph_fe.ui.util.formatNoteTimestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

// ---------------- Note Header ----------------

@Composable
fun NoteHeader(
    dateLabel: String,
    profile: UserProfile?,
    onAvatarClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.weight(1f)) {
            if (dateLabel.isNotBlank()) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                text = stringResource(R.string.notes_title),
                style = MaterialTheme.typography.displaySmall,
                color = colors.onBackground,
            )
        }

        UserAvatar(
            profile = profile,
            size = 42.dp,
            showOnlineDot = true,
            modifier = Modifier.clickable(onClick = onAvatarClick),
        )
    }
}

@Composable
fun UserAvatar(
    profile: UserProfile?,
    size: Dp,
    showOnlineDot: Boolean,
    modifier: Modifier = Modifier,
    statusDotColor: Color? = null,
    statusDotBorderColor: Color = MaterialTheme.colorScheme.background,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = profile?.photoUri) {
        val raw = profile?.photoUri
        value = if (raw.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(raw)
                val bmp: Bitmap = if (uri.scheme.equals("https", ignoreCase = true) ||
                    uri.scheme.equals("http", ignoreCase = true)) {
                    val connection = java.net.URL(raw).openConnection().apply {
                        connectTimeout = 5000
                        readTimeout = 5000
                    }
                    requireNotNull(connection.getInputStream().use { android.graphics.BitmapFactory.decodeStream(it) })
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                bmp.asImageBitmap()
            }.getOrNull()
        }
    }

    Box(
        modifier = modifier.size(size + 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFAE8F7A), Color(0xFF775A4A))
                    )
                )
                .border(1.5.dp, colors.surface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            val loaded = bitmap
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = profile?.initials ?: "G",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = (size.value * 0.31f).sp,
                    ),
                    color = Color.White,
                )
            }
        }
        val dotColor = statusDotColor ?: if (showOnlineDot) AutographTheme.extraColors.success else null
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(statusDotBorderColor)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
    }
}

// ---------------- Search and View ----------------

/** Clickable search bar on Notes Home that redirects straight to the Search tab. */
@Composable
fun NotesSearchBarRow(
    view: NotesView,
    onView: (NotesView) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val fieldShape = RoundedCornerShape(16.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(fieldShape)
                .background(colors.surface, fieldShape)
                .border(1.dp, colors.outline, fieldShape)
                .clickable(onClick = onSearchClick)
                .padding(horizontal = 14.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.search_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        ViewToggle(view = view, onView = onView)
    }
}

/** Real editable search bar used on the Search tab (with blue focus ring and distinct placeholder). */
@Composable
fun SearchTabInputBar(
    query: String,
    focusRequest: Int,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val fieldShape = RoundedCornerShape(16.dp)
    val focusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    LaunchedEffect(focusRequest) {
        if (focusRequest > 0) focusRequester.requestFocus()
    }

    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        interactionSource = interactionSource,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                defaultKeyboardAction(ImeAction.Search)
                onSearchSubmit()
            },
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .focusRequester(focusRequester)
            .then(
                if (isFocused) {
                    Modifier.dropShadow(
                        fieldShape,
                        Shadow(radius = 0.dp, spread = 3.dp, color = colors.primary.copy(alpha = 0.14f)),
                    )
                } else {
                    Modifier
                }
            )
            .clip(fieldShape)
            .background(colors.surface, fieldShape)
            .border(1.dp, if (isFocused) colors.primary else colors.outline, fieldShape),
        decorationBox = { inner ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 14.dp, end = if (query.isNotEmpty()) 8.dp else 14.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_notes_folders_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
                if (query.isNotEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.background)
                            .clickable { onQueryChange("") },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.clear),
                            tint = colors.onSurface,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        },
    )
}

@Composable
fun ViewToggle(
    view: NotesView,
    onView: (NotesView) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val outerShape = RoundedCornerShape(16.dp)
    val itemShape = RoundedCornerShape(12.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(48.dp)
            .clip(outerShape)
            .background(colors.surface, outerShape)
            .border(1.dp, colors.outline, outerShape)
            .padding(4.dp),
    ) {
        ViewIconButton(
            iconRes = R.drawable.ic_grid_view,
            contentDescription = stringResource(R.string.grid_view),
            selected = view == NotesView.Grid,
            itemShape = itemShape,
            onClick = { onView(NotesView.Grid) },
        )
        ViewIconButton(
            iconRes = R.drawable.ic_list_view,
            contentDescription = stringResource(R.string.list_view),
            selected = view == NotesView.List,
            itemShape = itemShape,
            onClick = { onView(NotesView.List) },
        )
    }
}

@Composable
private fun ViewIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    selected: Boolean,
    itemShape: RoundedCornerShape,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 38.dp, height = 38.dp)
            .clip(itemShape)
            .background(if (selected) AutographTheme.extraColors.halo else Color.Transparent)
            .clickable(onClick = onClick),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = if (selected) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

// ---------------- Filter Chips ----------------

@Composable
fun FilterChips(
    selectedFilter: NotesFilter,
    onSelectFilter: (NotesFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        items(NotesFilter.entries) { filter ->
            val selected = filter == selectedFilter
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        color = if (selected) AutographTheme.extraColors.halo else colors.surface,
                        shape = CircleShape,
                    )
                    .then(
                        if (selected) Modifier else Modifier.border(1.dp, colors.outline, CircleShape)
                    )
                    .clickable { onSelectFilter(filter) }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
                Text(
                    text = stringResource(filter.labelRes()),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) colors.primary else colors.onSurfaceVariant,
                )
            }
        }
    }
}

@StringRes
private fun NotesFilter.labelRes(): Int = when (this) {
    NotesFilter.All -> R.string.filter_all
    NotesFilter.Pinned -> R.string.filter_pinned
    NotesFilter.Favorites -> R.string.filter_favorites
    NotesFilter.WithDrawings -> R.string.filter_with_drawings
    NotesFilter.WithImages -> R.string.filter_with_images
}

@Composable
fun SearchFilterChips(
    selectedFilter: SearchFilter,
    onSelectFilter: (SearchFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        items(SearchFilter.entries) { filter ->
            val selected = filter == selectedFilter
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        color = if (selected) AutographTheme.extraColors.halo else colors.surface,
                        shape = CircleShape,
                    )
                    .then(
                        if (selected) Modifier else Modifier.border(1.dp, colors.outline, CircleShape)
                    )
                    .clickable { onSelectFilter(filter) }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
                Text(
                    text = stringResource(filter.labelRes()),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) colors.primary else colors.onSurfaceVariant,
                )
            }
        }
    }
}

@StringRes
private fun SearchFilter.labelRes(): Int = when (this) {
    SearchFilter.All -> R.string.filter_all
    SearchFilter.ContainsDrawing -> R.string.filter_contains_drawing
    SearchFilter.WithImages -> R.string.filter_with_images
    SearchFilter.Favorites -> R.string.filter_favorites
    SearchFilter.Pinned -> R.string.filter_pinned
}

// ---------------- Section Header ----------------

@Composable
fun SectionHeader(
    title: String,
    trailingText: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
            ),
            color = colors.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (trailingText != null) {
            if (onTrailingClick != null) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelMedium,
                    color = AutographTheme.extraColors.link,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onTrailingClick)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            } else {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

// ---------------- Note Card ----------------

private val CardAccentColors = listOf(Indigo, Amber, Green, Danger)

@Composable
fun NoteCard(
    note: Note,
    isGrid: Boolean,
    onClick: () -> Unit,
    onPinToggle: () -> Unit,
    onFavoriteToggle: () -> Unit,
    onDelete: () -> Unit,
    onMoveToFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isLight = colors.background.luminance() > 0.5f
    val shape = RoundedCornerShape(18.dp)
    val accent = CardAccentColors[abs(note.id.hashCode()) % CardAccentColors.size]
    val showPreviewPane = note.hasInk || note.hasImage
    val isPinned = note.pinnedAt != null
    val isFavorite = note.isFavorite

    val actionWidthPx = with(LocalDensity.current) { 52.dp.toPx() }
    val offsetX = remember(note.id, isGrid) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var menuExpanded by remember(note.id) { mutableStateOf(false) }
    val context = LocalContext.current

    Box(
        modifier = modifier
            .then(if (isLight) Modifier.softShadow(shape) else Modifier)
            .clip(shape)
            .background(colors.background.copy(alpha = 0.9f), shape),
    ) {
        // Swipe-left action icons stacked top-to-bottom without circular background (Image 1)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
        ) {
            SwipeBareActionIcon(
                iconRes = if (isPinned) R.drawable.ic_pin else R.drawable.ic_pin_outline,
                contentDescription = stringResource(if (isPinned) R.string.unpin_note else R.string.pin_note),
                tint = if (isPinned) colors.primary else colors.onSurfaceVariant,
                onClick = {
                    scope.launch { offsetX.animateTo(0f) }
                    onPinToggle()
                },
            )
            SwipeBareActionIcon(
                iconRes = if (isFavorite) R.drawable.ic_star else R.drawable.ic_star_outline,
                contentDescription = stringResource(if (isFavorite) R.string.remove_favorite else R.string.add_favorite),
                tint = if (isFavorite) AutographTheme.extraColors.accent else colors.onSurfaceVariant,
                onClick = {
                    scope.launch { offsetX.animateTo(0f) }
                    onFavoriteToggle()
                },
            )
            SwipeBareActionIcon(
                iconRes = R.drawable.ic_delete,
                contentDescription = stringResource(R.string.delete_note),
                tint = colors.error,
                onClick = {
                    scope.launch { offsetX.animateTo(0f) }
                    onDelete()
                },
            )
        }

        Column(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .fillMaxWidth()
                .then(if (isGrid) Modifier.fillMaxHeight() else Modifier)
                .clip(shape)
                .background(colors.surface, shape)
                .border(1.dp, colors.outline.copy(alpha = 0.75f), shape)
                .pointerInput(actionWidthPx) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val next = (offsetX.value + dragAmount).coerceIn(-actionWidthPx, 0f)
                            scope.launch { offsetX.snapTo(next) }
                        },
                        onDragEnd = {
                            val target = if (offsetX.value < -actionWidthPx * 0.35f) -actionWidthPx else 0f
                            scope.launch { offsetX.animateTo(target, spring(stiffness = Spring.StiffnessMediumLow)) }
                        },
                        onDragCancel = {
                            val target = if (offsetX.value < -actionWidthPx * 0.35f) -actionWidthPx else 0f
                            scope.launch { offsetX.animateTo(target, spring(stiffness = Spring.StiffnessMediumLow)) }
                        },
                    )
                }
                .clickable {
                    if (offsetX.value < -10f) {
                        scope.launch { offsetX.animateTo(0f) }
                    } else {
                        onClick()
                    }
                },
        ) {

            val wideFooter = isGrid && showPreviewPane
            val footer: @Composable () -> Unit = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = formatNoteTimestamp(note.updatedAt),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Normal,
                            fontSize = 11.sp,
                        ),
                        color = colors.onSurfaceVariant,
                        maxLines = if (wideFooter) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_more_horiz),
                                contentDescription = stringResource(R.string.note_card_actions),
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp).rotate(90f),
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = colors.surface,
                        ) {
                            NoteCardAction(
                                label = if (isPinned) R.string.unpin_note else R.string.pin_note,
                                icon = if (isPinned) R.drawable.ic_pin else R.drawable.ic_pin_outline,
                                onClick = { menuExpanded = false; onPinToggle() },
                            )
                            NoteCardAction(
                                label = if (isFavorite) R.string.note_card_unfavorite else R.string.note_card_favorite,
                                icon = if (isFavorite) R.drawable.ic_star else R.drawable.ic_star_outline,
                                onClick = { menuExpanded = false; onFavoriteToggle() },
                            )
                            NoteCardAction(
                                label = R.string.move_to_folder,
                                icon = R.drawable.ic_folder,
                                onClick = { menuExpanded = false; onMoveToFolder() },
                            )
                            NoteCardAction(
                                label = R.string.note_card_share,
                                icon = R.drawable.ic_share,
                                onClick = {
                                    menuExpanded = false
                                    val title = note.title.ifBlank { context.getString(R.string.untitled_note) }
                                    val body = NoteContentCodec.toPlainText(note.content)
                                    val text = if (body.isBlank()) title else "$title\n\n$body"
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, title)
                                        putExtra(Intent.EXTRA_TEXT, text)
                                    }
                                    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_note)))
                                },
                            )
                            HorizontalDivider(color = colors.outline)
                            NoteCardAction(
                                label = R.string.delete,
                                icon = R.drawable.ic_delete,
                                destructive = true,
                                onClick = { menuExpanded = false; onDelete() },
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isGrid) Modifier.weight(1f)
                        else if (showPreviewPane) Modifier.height(IntrinsicSize.Min)
                        else Modifier
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(if (isGrid) Modifier.fillMaxHeight() else Modifier)
                        .padding(
                            start = if (isGrid) 14.dp else 16.dp,
                            end = if (isGrid) 14.dp else 16.dp,
                            top = 14.dp,
                            bottom = if (wideFooter) 0.dp else 14.dp,
                        ),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.background),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_description),
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = note.title.ifBlank { stringResource(R.string.untitled_note) },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SourceSerif,
                            fontSize = if (isGrid) 17.sp else 19.sp,
                            lineHeight = if (isGrid) 22.sp else 25.sp,
                        ),
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(Modifier.height(5.dp))

                    Text(
                        text = note.plainText.ifBlank { stringResource(R.string.start_writing_preview) }
                            .replace('\n', ' '),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (isGrid) {
                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.height(14.dp))
                    } else {
                        Spacer(Modifier.height(16.dp))
                    }

                    if (!wideFooter) footer()
                }

                if (showPreviewPane) {
                    NotePreview(
                        hasInk = note.hasInk,
                        hasImage = note.hasImage,
                        modifier = Modifier
                            .width(if (isGrid) 56.dp else 108.dp)
                            .fillMaxHeight(),
                    )
                }
            }

            // Keep the grid timestamp and actions below the preview, across the full card.
            if (wideFooter) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 14.dp)) {
                    footer()
                }
            }
        }
    }
}

@Composable
private fun NoteCardAction(
    @StringRes label: Int,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val color = if (destructive) colors.error else colors.onSurface
    DropdownMenuItem(
        text = { Text(stringResource(label), color = color) },
        leadingIcon = {
            Icon(painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        },
        onClick = onClick,
    )
}

/** The route owns this host, so deleting a card cannot cancel its Undo snackbar. */
@Composable
fun rememberNoteDeletionSnackbar(
    deletedNotes: Flow<String>,
    onUndo: (String) -> Unit,
): SnackbarHostState {
    val host = remember { SnackbarHostState() }
    val latestOnUndo by rememberUpdatedState(onUndo)
    val message = stringResource(R.string.note_moved_to_trash)
    val undo = stringResource(R.string.undo)
    LaunchedEffect(deletedNotes, host, message, undo) {
        deletedNotes.collect { noteId ->
            if (host.showSnackbar(
                    message = message,
                    actionLabel = undo,
                    duration = SnackbarDuration.Long,
                    withDismissAction = true,
                ) == SnackbarResult.ActionPerformed
            ) {
                latestOnUndo(noteId)
            }
        }
    }
    return host
}

@Composable
private fun SwipeBareActionIcon(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun NotePreview(
    hasInk: Boolean,
    hasImage: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val paperTint = colors.background
    val lineColor = colors.outline.copy(alpha = 0.7f)
    val inkColor = colors.primary
    val highlightColor = AutographTheme.extraColors.accent.copy(alpha = 0.25f)

    Canvas(modifier.background(paperTint)) {
        val w = size.width
        val h = size.height

        repeat(3) { i ->
            val y = h * (0.14f + i * 0.085f)
            drawRoundRect(
                color = lineColor,
                topLeft = Offset(w * 0.14f, y),
                size = Size(w * (0.72f - i * 0.1f), 3.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
        }

        if (hasImage) {
            drawRoundRect(
                color = highlightColor,
                topLeft = Offset(w * 0.14f, h * 0.44f),
                size = Size(w * 0.68f, h * 0.24f),
                cornerRadius = CornerRadius(6.dp.toPx()),
            )
        }

        if (hasInk) {
            val strokeWidth = 2.dp.toPx()
            val wave1 = Path().apply {
                moveTo(w * 0.12f, h * 0.50f)
                cubicTo(w * 0.36f, h * 0.44f, w * 0.62f, h * 0.57f, w * 0.86f, h * 0.52f)
            }
            val wave2 = Path().apply {
                moveTo(w * 0.22f, h * 0.65f)
                cubicTo(w * 0.48f, h * 0.67f, w * 0.68f, h * 0.59f, w * 0.88f, h * 0.66f)
            }
            drawPath(
                path = wave1,
                color = inkColor,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
                path = wave2,
                color = inkColor,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

// ---------------- Bottom Navigation Bar + Center "+" FAB ----------------

@Composable
fun NoteBottomNavBar(
    activeNavigation: HomeNavigation,
    onSelectNavigation: (HomeNavigation) -> Unit,
    onNewNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isLight = colors.background.luminance() > 0.5f

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            color = colors.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.navigationBarsPadding()) {
                HorizontalDivider(color = colors.outline.copy(alpha = 0.7f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 8.dp),
                ) {
                    BottomNavItem(
                        label = stringResource(R.string.bottom_nav_notes),
                        iconRes = R.drawable.ic_description,
                        selected = activeNavigation == HomeNavigation.Notes,
                        onClick = { onSelectNavigation(HomeNavigation.Notes) },
                        modifier = Modifier.weight(1f),
                    )
                    BottomNavItem(
                        label = stringResource(R.string.bottom_nav_search),
                        iconRes = R.drawable.ic_search,
                        selected = activeNavigation == HomeNavigation.Search,
                        onClick = { onSelectNavigation(HomeNavigation.Search) },
                        modifier = Modifier.weight(1f),
                    )

                    Spacer(Modifier.width(72.dp))

                    BottomNavItem(
                        label = stringResource(R.string.bottom_nav_library),
                        iconRes = R.drawable.ic_library,
                        selected = activeNavigation == HomeNavigation.Library,
                        onClick = { onSelectNavigation(HomeNavigation.Library) },
                        modifier = Modifier.weight(1f),
                    )
                    BottomNavItem(
                        label = stringResource(R.string.bottom_nav_settings),
                        iconRes = R.drawable.ic_settings,
                        selected = activeNavigation == HomeNavigation.Settings,
                        onClick = { onSelectNavigation(HomeNavigation.Settings) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .navigationBarsPadding()
                .offset(y = (-18).dp)
                .size(64.dp)
                .then(if (isLight) Modifier.softShadow(CircleShape) else Modifier)
                .clip(CircleShape)
                .background(colors.surface)
                .padding(5.dp)
                .clip(CircleShape)
                .background(colors.primary)
                .clickable(onClick = onNewNote),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.new_note),
                tint = colors.onPrimary,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    @DrawableRes iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val tint = if (selected) colors.primary else colors.onSurfaceVariant

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 11.sp,
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------- Recent Searches & Best Matches ----------------

@Composable
fun RecentSearchesSection(
    searches: List<String>,
    onSelect: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (searches.isEmpty()) return
    val colors = MaterialTheme.colorScheme

    Column(modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.recent_searches),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onBackground,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.clear),
                style = MaterialTheme.typography.labelMedium,
                color = AutographTheme.extraColors.link,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClearAll)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Column {
            searches.forEach { term ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(term) }
                        .padding(vertical = 13.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = term,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_forward),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
                HorizontalDivider(color = colors.outline.copy(alpha = 0.65f))
            }
        }
    }
}

@Composable
fun NotesEmptyState(
    onNewNote: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val hasNoNotes = onNewNote != null
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 56.dp),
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
                        painter = painterResource(R.drawable.ic_description),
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
                text = stringResource(
                    if (hasNoNotes) R.string.notes_empty_title else R.string.notes_filter_empty_title
                ),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(
                    if (hasNoNotes) R.string.notes_empty_body else R.string.notes_filter_empty_body
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (onNewNote != null) {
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
    }
}

@Composable
fun SearchFindAnythingEmptyState(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 44.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(AutographTheme.extraColors.halo),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.search_find_anything_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.search_find_anything_body),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun SearchMatchRow(
    note: Note,
    query: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val matchedInTitle = note.title.contains(query.trim(), ignoreCase = true)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AutographTheme.extraColors.halo),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_description),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = note.title.ifBlank { stringResource(R.string.untitled_note) },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SourceSerif,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                    ),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = note.plainText.ifBlank { stringResource(R.string.start_writing_preview) }
                        .replace('\n', ' '),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(
                        if (matchedInTitle) R.string.matched_in_title else R.string.matched_in_text
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                    ),
                    color = colors.primary,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        HorizontalDivider(color = colors.outline.copy(alpha = 0.65f))
    }
}
