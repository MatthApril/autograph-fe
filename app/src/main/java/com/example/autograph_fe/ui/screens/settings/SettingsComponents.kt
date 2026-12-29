package com.example.autograph_fe.ui.screens.settings

import android.app.Activity
import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.autograph_fe.BuildConfig
import com.example.autograph_fe.R
import com.example.autograph_fe.data.model.UserProfile
import com.example.autograph_fe.data.preferences.EditorFont
import com.example.autograph_fe.data.preferences.EditorTextSize
import com.example.autograph_fe.ui.auth.GoogleAuthManager
import com.example.autograph_fe.ui.components.AutographButton
import com.example.autograph_fe.ui.components.AutographDialog
import com.example.autograph_fe.ui.components.AutographTextField
import com.example.autograph_fe.ui.components.ButtonVariant
import com.example.autograph_fe.ui.components.DialogLayout
import com.example.autograph_fe.ui.components.FormErrorBanner
import com.example.autograph_fe.ui.screens.home.UserAvatar
import com.example.autograph_fe.ui.theme.AutographTheme
import com.example.autograph_fe.ui.theme.Inter
import com.example.autograph_fe.ui.theme.SourceSerif
import com.example.autograph_fe.ui.theme.softShadow

@Composable
fun SettingsRoute(
    darkThemeMode: Boolean?,
    onSelectThemeMode: (Boolean?) -> Unit,
    onLogOut: () -> Unit,
    onOpenAbout: () -> Unit,
    isLoggingOut: Boolean = false,
    logoutError: String? = null,
    onDismissLogoutError: () -> Unit = {},
    onLogin: () -> Unit = {},
    onRegister: () -> Unit = {},
    onGoogleSignIn: (isNewUser: Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val googleAuthManager = remember(context) {
        (context as? Activity)?.let { GoogleAuthManager(it) }
    }

    SettingsContent(
        state = state,
        darkThemeMode = darkThemeMode,
        onSelectThemeMode = onSelectThemeMode,
        onDraftNameChange = viewModel::onDraftNameChange,
        onDraftPhotoChange = viewModel::onDraftPhotoChange,
        onSaveProfile = viewModel::saveProfile,
        onSelectEditorTextSize = viewModel::setEditorTextSize,
        onSelectEditorFont = viewModel::setEditorFont,
        onToggleRuledLines = viewModel::setRuledLines,
        onOpenAbout = onOpenAbout,
        onLogOut = onLogOut,
        isLoggingOut = isLoggingOut,
        logoutError = logoutError,
        onDismissLogoutError = onDismissLogoutError,
        onLogin = onLogin,
        onRegister = onRegister,
        onGoogleSignInClick = {
            val manager = googleAuthManager ?: return@SettingsContent
            viewModel.signInWithGoogle(
                googleAuthManager = manager,
                webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID,
                onSuccess = onGoogleSignIn,
            )
        },
        modifier = modifier,
    )
}

@Composable
fun SettingsContent(
    state: SettingsUiState,
    darkThemeMode: Boolean?,
    onSelectThemeMode: (Boolean?) -> Unit,
    onDraftNameChange: (String) -> Unit,
    onDraftPhotoChange: (String?) -> Unit,
    onSaveProfile: () -> Unit,
    onSelectEditorTextSize: (EditorTextSize) -> Unit,
    onSelectEditorFont: (EditorFont) -> Unit,
    onToggleRuledLines: (Boolean) -> Unit,
    onOpenAbout: () -> Unit,
    onLogOut: () -> Unit,
    isLoggingOut: Boolean = false,
    logoutError: String? = null,
    onDismissLogoutError: () -> Unit = {},
    onLogin: () -> Unit = {},
    onRegister: () -> Unit = {},
    onGoogleSignInClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val cardShape = RoundedCornerShape(18.dp)
    var showLogOutDialog by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onDraftPhotoChange(uri.toString())
    }

    if (showLogOutDialog) {
        AutographDialog(
            title = stringResource(R.string.log_out_title),
            message = stringResource(R.string.log_out_message),
            primaryText = stringResource(R.string.log_out),
            secondaryText = stringResource(R.string.cancel),
            isDestructive = true,
            layout = DialogLayout.StartAligned,
            onPrimaryClick = {
                showLogOutDialog = false
                if (!isLoggingOut) onLogOut()
            },
            onDismissRequest = { showLogOutDialog = false },
        )
    }

    if (logoutError != null) {
        AutographDialog(
            title = stringResource(R.string.log_out_error_title),
            message = stringResource(R.string.log_out_error_message),
            primaryText = stringResource(R.string.ok),
            onPrimaryClick = onDismissLogoutError,
            onDismissRequest = onDismissLogoutError,
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "settings_title") {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.displaySmall,
                color = colors.onBackground,
            )
        }

        if (state.isGuest) {
            item(key = "guest_card") {
                GuestProfileCard(cardShape = cardShape)
            }

            item(key = "guest_benefits_and_auth") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GuestBenefitsCard(cardShape = cardShape)

                    Spacer(Modifier.height(2.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AutographButton(
                            text = stringResource(R.string.log_in),
                            onClick = onLogin,
                            variant = ButtonVariant.Secondary,
                            modifier = Modifier.weight(1f),
                        )
                        AutographButton(
                            text = stringResource(R.string.create_account),
                            onClick = onRegister,
                            variant = ButtonVariant.Primary,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    AutographButton(
                        text = stringResource(R.string.continue_with_google),
                        onClick = onGoogleSignInClick,
                        variant = ButtonVariant.Secondary,
                        isLoading = state.isGoogleLoading,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (state.googleError != null) {
                        FormErrorBanner(message = state.googleError)
                    }
                }
            }

            item(key = "guest_appearance_section") {
                Column(Modifier.fillMaxWidth()) {
                    SectionLabel(text = stringResource(R.string.settings_appearance))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(colors.surface, cardShape)
                            .border(1.dp, colors.outline, cardShape)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.settings_theme),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.settings_theme_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        ThemeSegmentedControl(
                            darkThemeMode = darkThemeMode,
                            onSelectThemeMode = onSelectThemeMode,
                        )
                    }
                }
            }
        } else {
            item(key = "profile_editor_card") {
                ProfileEditorCard(
                    state = state,
                    cardShape = cardShape,
                    onChangePhotoClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onRemovePhotoClick = { onDraftPhotoChange(null) },
                    onDraftNameChange = onDraftNameChange,
                    onSaveProfile = onSaveProfile,
                )
            }

            item(key = "account_appearance_section") {
                Column(Modifier.fillMaxWidth()) {
                    SectionLabel(text = stringResource(R.string.settings_appearance))
                    AccountAppearanceCard(
                        darkThemeMode = darkThemeMode,
                        editorTextSize = state.editorTextSize,
                        editorFont = state.editorFont,
                        ruledLines = state.ruledLines,
                        cardShape = cardShape,
                        onSelectThemeMode = onSelectThemeMode,
                        onSelectEditorTextSize = onSelectEditorTextSize,
                        onSelectEditorFont = onSelectEditorFont,
                        onToggleRuledLines = onToggleRuledLines,
                    )
                }
            }
        }

        item(key = "about_row") {
            SettingsNavigationRow(
                label = stringResource(R.string.about_autograph),
                onClick = onOpenAbout,
                cardShape = cardShape,
            )
        }

        if (!state.isGuest) {
            item(key = "log_out_button") {
                AutographButton(
                    onClick = { if (!isLoggingOut) showLogOutDialog = true },
                    text = stringResource(R.string.log_out),
                    variant = ButtonVariant.Secondary,
                    isLoading = isLoggingOut,
                    containerColor = colors.surface,
                    contentColor = colors.error,
                    borderColor = colors.error.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 2.dp, bottom = 10.dp),
    )
}

@Composable
private fun GuestProfileCard(cardShape: RoundedCornerShape) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.surface, cardShape)
            .border(1.dp, colors.outline, cardShape)
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        UserAvatar(
            profile = UserProfile(name = stringResource(R.string.guest_name), email = ""),
            size = 48.dp,
            showOnlineDot = false,
            statusDotColor = colors.onSurfaceVariant,
            statusDotBorderColor = colors.surface,
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.guest_name),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.guest_notes_local_only),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GuestBenefitsCard(cardShape: RoundedCornerShape) {
    val colors = MaterialTheme.colorScheme
    val benefits = listOf(
        stringResource(R.string.guest_benefit_backup),
        stringResource(R.string.guest_benefit_devices),
        stringResource(R.string.guest_benefit_ai),
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.surface, cardShape)
            .border(1.dp, colors.outline, cardShape)
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.guest_benefits_title),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.onSurface,
        )
        benefits.forEach { benefit ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = AutographTheme.extraColors.success,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = benefit,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurface,
                )
            }
        }
    }
}

@Composable
private fun ProfileEditorCard(
    state: SettingsUiState,
    cardShape: RoundedCornerShape,
    onChangePhotoClick: () -> Unit,
    onRemovePhotoClick: () -> Unit,
    onDraftNameChange: (String) -> Unit,
    onSaveProfile: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val canRemovePhoto = !state.draftPhotoUri.isNullOrBlank() && !state.isSavingProfile

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.surface, cardShape)
            .border(1.dp, colors.outline, cardShape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            UserAvatar(
                profile = UserProfile(
                    name = state.draftName,
                    email = state.savedEmail,
                    photoUri = state.draftPhotoUri,
                ),
                size = 72.dp,
                showOnlineDot = true,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.change_photo),
                    style = MaterialTheme.typography.labelMedium,
                    color = AutographTheme.extraColors.link,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(enabled = !state.isSavingProfile, onClick = onChangePhotoClick)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.remove_photo),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (canRemovePhoto) colors.onSurfaceVariant else colors.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(enabled = canRemovePhoto, onClick = onRemovePhotoClick)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }

        AutographTextField(
            value = state.draftName,
            onValueChange = onDraftNameChange,
            label = stringResource(R.string.name),
            placeholder = stringResource(R.string.placeholder_name),
            enabled = !state.isSavingProfile,
            onSubmit = { if (state.canSaveProfile) onSaveProfile() },
        )

        ReadOnlyDashedField(
            label = stringResource(R.string.email),
            value = state.savedEmail,
        )

        if (state.profileError != null) {
            FormErrorBanner(message = state.profileError)
        }

        val isLight = colors.background.luminance() > 0.5f
        val disabledBg = if (isLight) colors.outline.copy(alpha = 0.65f) else colors.outline.copy(alpha = 0.85f)
        AutographButton(
            text = stringResource(R.string.save_changes),
            onClick = onSaveProfile,
            enabled = state.canSaveProfile,
            isLoading = state.isSavingProfile,
            disabledContainerColor = disabledBg,
            disabledContentColor = colors.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ReadOnlyDashedField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val borderColor = colors.outline
    val cornerRadiusDp = 12.dp

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp, bottom = 7.dp),
        )
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .background(colors.background.copy(alpha = 0.5f), RoundedCornerShape(cornerRadiusDp))
                .drawBehind {
                    val strokeWidth = 1.dp.toPx()
                    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    drawRoundRect(
                        color = borderColor,
                        cornerRadius = CornerRadius(cornerRadiusDp.toPx(), cornerRadiusDp.toPx()),
                        style = Stroke(width = strokeWidth, pathEffect = dash),
                    )
                }
                .padding(horizontal = 14.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AccountAppearanceCard(
    darkThemeMode: Boolean?,
    editorTextSize: EditorTextSize,
    editorFont: EditorFont,
    ruledLines: Boolean,
    cardShape: RoundedCornerShape,
    onSelectThemeMode: (Boolean?) -> Unit,
    onSelectEditorTextSize: (EditorTextSize) -> Unit,
    onSelectEditorFont: (EditorFont) -> Unit,
    onToggleRuledLines: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.surface, cardShape)
            .border(1.dp, colors.outline, cardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.settings_theme),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onSurface,
            )
            ThemeSegmentedControl(
                darkThemeMode = darkThemeMode,
                onSelectThemeMode = onSelectThemeMode,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.settings_text_size),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onSurface,
            )
            SegmentedOptionRow(
                options = listOf(
                    EditorTextSize.Small to stringResource(R.string.text_size_small),
                    EditorTextSize.Medium to stringResource(R.string.text_size_medium),
                    EditorTextSize.Large to stringResource(R.string.text_size_large),
                ),
                selected = editorTextSize,
                onSelect = onSelectEditorTextSize,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.settings_font),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onSurface,
            )
            SegmentedOptionRow(
                options = listOf(
                    EditorFont.Inter to stringResource(R.string.font_inter),
                    EditorFont.SourceSerif to stringResource(R.string.font_source_serif),
                ),
                selected = editorFont,
                onSelect = onSelectEditorFont,
            )
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.settings_ruled_lines),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = ruledLines,
                onCheckedChange = onToggleRuledLines,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onPrimary,
                    checkedTrackColor = colors.primary,
                    uncheckedThumbColor = colors.onSurfaceVariant,
                    uncheckedTrackColor = colors.background,
                    uncheckedBorderColor = colors.outline,
                ),
            )
        }

        AppearancePreviewLine(
            textSize = editorTextSize,
            font = editorFont,
            ruledLines = ruledLines,
        )
    }
}

@Composable
private fun AppearancePreviewLine(
    textSize: EditorTextSize,
    font: EditorFont,
    ruledLines: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val lineColor = colors.outline.copy(alpha = 0.9f)
    val previewShape = RoundedCornerShape(12.dp)
    val fontSize = when (textSize) {
        EditorTextSize.Small -> 13.sp
        EditorTextSize.Medium -> 15.sp
        EditorTextSize.Large -> 18.sp
    }
    val lineHeight = when (textSize) {
        EditorTextSize.Small -> 20.sp
        EditorTextSize.Medium -> 23.sp
        EditorTextSize.Large -> 27.sp
    }
    val fontFamily = when (font) {
        EditorFont.Inter -> Inter
        EditorFont.SourceSerif -> SourceSerif
    }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .clip(previewShape)
            .background(colors.background, previewShape)
            .border(1.dp, colors.outline.copy(alpha = 0.6f), previewShape)
            .drawBehind {
                if (ruledLines) {
                    val stroke = 1.dp.toPx()
                    val y = size.height - 14.dp.toPx()
                    drawLine(
                        color = lineColor,
                        start = Offset(14.dp.toPx(), y),
                        end = Offset(size.width - 14.dp.toPx(), y),
                        strokeWidth = stroke,
                    )
                }
            }
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Text(
            text = stringResource(R.string.appearance_preview_text),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = fontFamily,
                fontSize = fontSize,
                lineHeight = lineHeight,
            ),
            color = colors.onSurface,
        )
    }
}

@Composable
private fun ThemeSegmentedControl(
    darkThemeMode: Boolean?,
    onSelectThemeMode: (Boolean?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val trackShape = RoundedCornerShape(14.dp)

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(trackShape)
            .background(colors.background, trackShape)
            .padding(4.dp),
    ) {
        OptionPill(
            label = stringResource(R.string.theme_light),
            iconRes = null,
            selected = darkThemeMode == false,
            onClick = { onSelectThemeMode(false) },
            modifier = Modifier.weight(1f),
        )
        OptionPill(
            label = stringResource(R.string.theme_dark),
            iconRes = null,
            selected = darkThemeMode == true,
            onClick = { onSelectThemeMode(true) },
            modifier = Modifier.weight(1f),
        )
        OptionPill(
            label = stringResource(R.string.theme_system),
            iconRes = null,
            selected = darkThemeMode == null,
            onClick = { onSelectThemeMode(null) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun <T> SegmentedOptionRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val trackShape = RoundedCornerShape(14.dp)

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(trackShape)
            .background(colors.background, trackShape)
            .padding(4.dp),
    ) {
        options.forEach { (value, label) ->
            OptionPill(
                label = label,
                iconRes = null,
                selected = selected == value,
                onClick = { onSelect(value) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun OptionPill(
    label: String,
    @DrawableRes iconRes: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isLight = colors.background.luminance() > 0.5f
    val shape = RoundedCornerShape(10.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(38.dp)
            .then(if (selected && isLight) Modifier.softShadow(shape) else Modifier)
            .clip(shape)
            .background(if (selected) colors.surface else Color.Transparent, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (selected) colors.onSurface else colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SettingsNavigationRow(
    label: String,
    onClick: () -> Unit,
    cardShape: RoundedCornerShape = RoundedCornerShape(18.dp),
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.surface, cardShape)
            .border(1.dp, colors.outline, cardShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Preview(name = "Guest · Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "Guest · Light", showBackground = true)
@Composable
private fun SettingsGuestPreview() {
    AutographTheme {
        Box(Modifier.background(MaterialTheme.colorScheme.background)) {
            SettingsContent(
                state = SettingsUiState(savedProfile = null),
                darkThemeMode = true,
                onSelectThemeMode = {},
                onDraftNameChange = {},
                onDraftPhotoChange = {},
                onSaveProfile = {},
                onSelectEditorTextSize = {},
                onSelectEditorFont = {},
                onToggleRuledLines = {},
                onOpenAbout = {},
                onLogOut = {},
            )
        }
    }
}

@Preview(name = "Account · Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "Account · Light", showBackground = true)
@Composable
private fun SettingsAccountPreview() {
    AutographTheme {
        Box(Modifier.background(MaterialTheme.colorScheme.background)) {
            SettingsContent(
                state = SettingsUiState(
                    savedProfile = UserProfile(name = "Andrea", email = "andrea@mail.com"),
                    draftName = "Andrea",
                    ruledLines = true,
                    editorFont = EditorFont.SourceSerif,
                ),
                darkThemeMode = true,
                onSelectThemeMode = {},
                onDraftNameChange = {},
                onDraftPhotoChange = {},
                onSaveProfile = {},
                onSelectEditorTextSize = {},
                onSelectEditorFont = {},
                onToggleRuledLines = {},
                onOpenAbout = {},
                onLogOut = {},
            )
        }
    }
}
