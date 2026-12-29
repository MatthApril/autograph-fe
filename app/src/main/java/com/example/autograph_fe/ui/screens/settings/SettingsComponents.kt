package com.example.autograph_fe.ui.screens.settings

import android.app.Activity
import android.util.Log

import com.example.autograph_fe.BuildConfig
import com.example.autograph_fe.ui.auth.GoogleAuthManager
import kotlinx.coroutines.launch

import androidx.annotation.DrawableRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.autograph_fe.AutographApp
import com.example.autograph_fe.data.sync.SyncScheduler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.autograph_fe.R
import com.example.autograph_fe.data.model.UserProfile
import com.example.autograph_fe.ui.components.AutographButton
import com.example.autograph_fe.ui.components.ButtonVariant
import com.example.autograph_fe.ui.screens.home.UserAvatar
import com.example.autograph_fe.ui.theme.softShadow

@Composable
fun SettingsContent(
    profile: UserProfile?,
    darkThemeMode: Boolean?,
    onSelectThemeMode: (Boolean?) -> Unit,
    onLogOut: () -> Unit,
    isLoggingOut: Boolean = false,
    logoutError: String? = null,
    onDismissLogoutError: () -> Unit = {},
    onLogin: () -> Unit = {},
    onRegister: () -> Unit = {},
    onGoogleSignIn: (isNewUser: Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    onUpdateProfile: (String, String?) -> Unit = { _, _ -> },
) {
    val colors = MaterialTheme.colorScheme
    val cardShape = RoundedCornerShape(18.dp)
    var showEditProfile by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val app = context.applicationContext as? AutographApp
    val scope = rememberCoroutineScope()
    val googleAuthManager = remember(context) {
        (context as? Activity)?.let { GoogleAuthManager(it) }
    }
    var googleLoading by remember { mutableStateOf(false) }
    var googleError by remember { mutableStateOf<String?>(null) }
    val lastSync = app?.userPreferences?.lastSync?.collectAsStateWithLifecycle(initialValue = null)?.value
    var name by remember(profile?.name) { mutableStateOf(profile?.name.orEmpty()) }
    var photo by remember(profile?.photoUri) { mutableStateOf(profile?.photoUri) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        if (it != null) photo = it.toString()
    }
    if (showEditProfile) {
        AlertDialog(onDismissRequest = { showEditProfile = false }, title = { Text("Edit profile") },
            text = {
                Column {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") })
                    TextButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Choose photo") }
                    TextButton(onClick = { photo = null }) { Text("Remove photo") }
                }
            },
            confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = {
                onUpdateProfile(name, photo)
                showEditProfile = false
            }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text("Cancel") } })
    }

    val displayName = profile?.name?.takeIf { it.isNotBlank() } ?: "Guest"
    val displayEmail = profile?.email?.takeIf { it.isNotBlank() } ?: ""
    val isGuest = displayName.equals("Guest", ignoreCase = true) && displayEmail.isBlank()

    if (logoutError != null) {
        AlertDialog(
            onDismissRequest = onDismissLogoutError,
            title = { Text("Could not log out") },
            text = { Text("Your latest changes could not be synced. Please try again while online. $logoutError") },
            confirmButton = { TextButton(onClick = onDismissLogoutError) { Text("OK") } },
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

        item(key = "profile_card") {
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
                    profile = profile,
                    size = 54.dp,
                    showOnlineDot = true,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = displayEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { showEditProfile = true },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, colors.outline),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.edit),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurface,
                    )
                }
            }
        }

        item(key = "appearance_section") {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.settings_appearance),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 2.dp, bottom = 10.dp),
                )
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
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                    ) {
                        ThemeMiniPreviewBadge()
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_theme),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.settings_theme_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.background.copy(alpha = 0.7f))
                            .padding(6.dp),
                    ) {
                        ThemeOptionPill(
                            label = stringResource(R.string.theme_light),
                            iconRes = R.drawable.ic_light_mode,
                            selected = darkThemeMode == false,
                            onClick = { onSelectThemeMode(false) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeOptionPill(
                            label = stringResource(R.string.theme_dark),
                            iconRes = R.drawable.ic_dark_mode,
                            selected = darkThemeMode == true,
                            onClick = { onSelectThemeMode(true) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeOptionPill(
                            label = stringResource(R.string.theme_system),
                            iconRes = null,
                            selected = darkThemeMode == null,
                            onClick = { onSelectThemeMode(null) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item(key = "account_action_buttons") {
            if (isGuest) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            variant = ButtonVariant.Secondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    AutographButton(
                        text = stringResource(R.string.continue_with_google),
                        onClick = {
                            val manager = googleAuthManager
                            if (manager != null && !googleLoading) {
                                googleLoading = true
                                googleError = null
                                scope.launch {
                                    try {
                                        val token = manager.getGoogleCreds(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                                        val result = app?.authRepository?.signInWithGoogle(token)
                                        if (result == null) {
                                            googleLoading = false
                                            googleError = "Google Sign-In is unavailable"
                                        } else {
                                            result.onSuccess { signIn ->
                                                scope.launch {
                                                    app.profileRepository.saveLoggedInUser(signIn.user)
                                                    googleLoading = false
                                                    onGoogleSignIn(signIn.isNewUser)
                                                }
                                            }.onFailure { error ->
                                                googleLoading = false
                                                googleError = error.message ?: "Google Sign-In failed"
                                            }
                                        }
                                    } catch (error: Exception) {
                                        Log.e("GoogleAuth", "Guest Google Sign-In failed", error)
                                        googleLoading = false
                                        googleError = error.message ?: "Google Sign-In failed"
                                    }
                                }
                            }
                        },
                        variant = ButtonVariant.Secondary,
                        isLoading = googleLoading,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                AutographButton(
                    onClick = onLogOut,
                    text = stringResource(R.string.log_out),
                    variant = ButtonVariant.Secondary,
                    isLoading = isLoggingOut,
                    containerColor = colors.surface,
                    contentColor = colors.error,
                    borderColor = colors.error,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ThemeMiniPreviewBadge() {
    val colors = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.background)
            .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
            .padding(9.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(CircleShape)
                .background(colors.primary),
        )
        Box(
            Modifier
                .fillMaxWidth(0.75f)
                .height(3.dp)
                .clip(CircleShape)
                .background(colors.outline),
        )
        Box(
            Modifier
                .fillMaxWidth(0.55f)
                .height(3.dp)
                .clip(CircleShape)
                .background(colors.outline),
        )
    }
}

@Composable
private fun ThemeOptionPill(
    label: String,
    @DrawableRes iconRes: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isLight = colors.background.luminance() > 0.5f
    val shape = RoundedCornerShape(12.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(40.dp)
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
        )
    }
}
