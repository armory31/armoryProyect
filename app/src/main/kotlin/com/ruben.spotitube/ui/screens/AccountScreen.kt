/*
 * ARMORY Project - Music Player (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.screens
import com.ruben.spotitube.AppTypography

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import java.io.FileOutputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ruben.spotitube.ui.LocalRestoreCoordinator
import com.ruben.spotitube.utils.dataStore
import com.ruben.spotitube.constants.InitialRestorePendingKey
import kotlinx.coroutines.flow.first
import com.ruben.spotitube.ArmoryGradients
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Slider
import com.ruben.spotitube.constants.PlayerBackgroundStyle
import com.ruben.spotitube.constants.PlayerBackgroundStyleKey
import com.ruben.spotitube.constants.PlayerCustomBlurKey
import com.ruben.spotitube.constants.PlayerCustomBrightnessKey
import com.ruben.spotitube.constants.PlayerCustomContrastKey
import com.ruben.spotitube.constants.SliderStyle
import com.ruben.spotitube.constants.SliderStyleKey
import com.ruben.spotitube.utils.rememberEnumPreference
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.ruben.spotitube.ArmoryTopBar
import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import com.ruben.spotitube.viewmodels.BackupRestoreViewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.ruben.spotitube.BuildConfig
import com.ruben.spotitube.ui.LocalDatabase
import com.ruben.spotitube.ui.LocalPlayerConnection
import com.ruben.spotitube.ui.LocalPlayerAwareWindowInsets
import com.ruben.spotitube.ui.LocalSyncManager
import com.ruben.spotitube.LoginActivity
import com.ruben.spotitube.R
import com.ruben.spotitube.playback.MusicService
import java.io.File
import com.ruben.spotitube.constants.AccountAvatarUriKey
import com.ruben.spotitube.constants.AccountNameKey
import com.ruben.spotitube.constants.PauseListenHistoryKey
import com.ruben.spotitube.ui.component.ActionPromptDialog
import com.ruben.spotitube.ui.component.TextFieldDialog
import com.ruben.spotitube.utils.SessionManager
import com.ruben.spotitube.utils.isInternetAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.ruben.spotitube.utils.rememberPreference
import com.ruben.spotitube.rememberAvatarUrl
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.withContext

@Composable
fun AccountScreen(
    navController: NavController,
) {
    val context = LocalContext.current
    val syncManager = LocalSyncManager.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current
    val session = remember { SessionManager(context) }
    val coroutineScope = rememberCoroutineScope()
    
    val (accountNamePref, onAccountNameChange) = rememberPreference(AccountNameKey, "")
    val (accountAvatarUriPref, onAccountAvatarUriChange) = rememberPreference(AccountAvatarUriKey, "")
    val (pauseListenHistory) = rememberPreference(PauseListenHistoryKey, false)
    val currentUser = remember { FirebaseAuth.getInstance().currentUser }

    val accountEmail = session.getEmail().ifEmpty { currentUser?.email ?: "" }
    val accountName = session.getNombre().takeIf { it.isNotBlank() && it != "Usuario" }
        ?: accountNamePref.takeIf { it.isNotBlank() }
        ?: currentUser?.displayName?.takeIf { it.isNotBlank() }
        ?: currentUser?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "Usuario"
    val avatarUrl = rememberAvatarUrl()

    var showLogoutConfirmation by rememberSaveable { mutableStateOf(false) }
    var showLogoutProgress by rememberSaveable { mutableStateOf(false) }
    var showEditNameDialog by rememberSaveable { mutableStateOf(false) }
    var showTemporaryAppearanceDialog by rememberSaveable { mutableStateOf(false) }
    var isBackupLoading by remember { mutableStateOf(false) }
    val restoreCoordinator = LocalRestoreCoordinator.current
    val isRestoring by restoreCoordinator.isRestoring.collectAsStateWithLifecycle()
    val backupRestoreViewModel: BackupRestoreViewModel = hiltViewModel()

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        uri?.let {
            backupRestoreViewModel.exportCsv(context, it)
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, selectedUri))
                    } else {
                        @Suppress("DEPRECATION")
                        MediaStore.Images.Media.getBitmap(context.contentResolver, selectedUri)
                    }
                    val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 256, 256, true)
                    val avatarFile = File(context.filesDir, "avatar_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(avatarFile).use { out ->
                        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                    }
                    val savedUriStr = Uri.fromFile(avatarFile).toString()
                    withContext(Dispatchers.Main) {
                        session.saveAvatarUri(savedUriStr)
                        onAccountAvatarUriChange(savedUriStr)
                        Toast.makeText(context, "Foto de perfil actualizada", Toast.LENGTH_SHORT).show()
                    }
                    context.filesDir.listFiles()?.filter { file ->
                        file.name.startsWith("avatar") && file.name.endsWith(".jpg") && file.name != avatarFile.name
                    }?.forEach { it.delete() }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Error al guardar imagen", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    if (showEditNameDialog) {
        TextFieldDialog(
            icon = { Icon(painterResource(R.drawable.edit), contentDescription = null) },
            title = { Text("Editar nombre") },
            initialTextFieldValue = TextFieldValue(accountName),
            onDone = { newName ->
                showEditNameDialog = false
                val trimmedName = newName.trim()
                if (trimmedName.isNotEmpty()) {
                    onAccountNameChange(trimmedName)
                    session.saveNombre(trimmedName)
                    currentUser?.let { user ->
                        coroutineScope.launch(Dispatchers.IO) {
                            val profileUpdates = UserProfileChangeRequest.Builder()
                                .setDisplayName(trimmedName)
                                .build()
                            user.updateProfile(profileUpdates)
                        }
                    }
                    Toast.makeText(context, "Nombre actualizado", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showEditNameDialog = false }
        )
    }

    if (showTemporaryAppearanceDialog) {
        TemporaryPlayerAppearanceDialog(
            onDismiss = { showTemporaryAppearanceDialog = false }
        )
    }

    if (isBackupLoading) {
        AlertDialog(
            onDismissRequest = { },
            confirmButton = { },
            title = { Text(stringResource(R.string.saving_backup_title)) },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.saving_backup_message))
                }
            },
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        )
    }

    if (isRestoring) {
        AlertDialog(
            onDismissRequest = { },
            confirmButton = { },
            title = { Text(stringResource(R.string.restoring_backup_title)) },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.restoring_backup_message))
                }
            },
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        )
    }

    if (showLogoutProgress) {
        AlertDialog(
            onDismissRequest = { },
            confirmButton = { },
            title = { Text("Cerrando sesión") },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text("Guardando copia de seguridad en Firebase y limpiando datos locales...")
                }
            },
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        )
    }

    if (showLogoutConfirmation) {
        ActionPromptDialog(
            title = stringResource(R.string.logout_confirmation_title),
            onDismiss = { showLogoutConfirmation = false },
            onConfirm = {
                showLogoutConfirmation = false
                showLogoutProgress = true
                coroutineScope.launch {
                    val result = syncManager.handleLogout(context)
                    showLogoutProgress = false
                    when (result) {
                        com.ruben.spotitube.sync.LogoutResult.SUCCESS -> {
                            playerConnection?.service?.stopAndClearPlayback()
                            File(context.filesDir, MusicService.PERSISTENT_QUEUE_FILE).delete()
                            File(context.filesDir, MusicService.PERSISTENT_AUTOMIX_FILE).delete()
                            File(context.filesDir, MusicService.PERSISTENT_PLAYER_STATE_FILE).delete()
                            session.logout()
                            (context as? Activity)?.finish()
                            context.startActivity(Intent(context, LoginActivity::class.java))
                        }
                        com.ruben.spotitube.sync.LogoutResult.RESTORE_PENDING -> {
                            restoreCoordinator.showLogoutConfirmDialog()
                        }
                        com.ruben.spotitube.sync.LogoutResult.PUSH_FAILED -> {
                            if (syncManager.profilePushFailed) {
                                Toast.makeText(context, R.string.profile_push_failed_warning, Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, R.string.logout_no_connection_warning, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
            },
            onCancel = { showLogoutConfirmation = false },
            content = {
                Text(
                    text = stringResource(R.string.logout_confirmation_message),
                    style = AppTypography.bodyStyle
                )
            }
        )
    }

    Scaffold(
        topBar = {
            ArmoryTopBar(
                title = stringResource(R.string.account),
                onBack = navController::navigateUp
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // ── Avatar Centrado Prominente (1/4 Superior) ──
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clickable { imagePickerLauncher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                // Contenedor del avatar recortado en círculo
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!avatarUrl.isNullOrEmpty()) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = "Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.account),
                            contentDescription = "Avatar",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(54.dp)
                        )
                    }
                }

                // Badge de edición
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.edit),
                        contentDescription = "Cambiar foto",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Nombre y Correo ──
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showEditNameDialog = true }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = accountName,
                    style = AppTypography.sectionStyle,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    painter = painterResource(R.drawable.edit),
                    contentDescription = "Editar nombre",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (accountEmail.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = accountEmail,
                    style = AppTypography.bodyStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── Cabecera CUENTA ──
            Text(
                text = "Cuenta",
                style = AppTypography.headlineStyle,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            // ── Recuadro CUENTA ──
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ArmoryGradients.ObsidianGradient),
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, ArmoryGradients.MetallicGold)
            ) {
                Column {
                    val accountItems = listOf(
                        AccountSettingItem(R.drawable.fire, stringResource(R.string.music_together), stringResource(R.string.integration)) { navController.navigate("settings/music_together") },
                        AccountSettingItem(R.drawable.add_circle, "Guardar copia de seguridad en Firebase", "Subida manual inmediata a la nube", isLoading = isBackupLoading) {
                            coroutineScope.launch {
                                if (isInternetAvailable(context)) {
                                    val isPending = context.dataStore.data.first()[InitialRestorePendingKey] ?: false
                                    if (isPending) {
                                        Toast.makeText(context, "Restauración pendiente: restaura primero tu biblioteca", Toast.LENGTH_LONG).show()
                                        return@launch
                                    }
                                    isBackupLoading = true
                                    try {
                                        val pushSuccess = syncManager.pushLibraryToCloud()
                                        if (!pushSuccess) {
                                            Toast.makeText(context, "Error al guardar copia", Toast.LENGTH_SHORT).show()
                                        } else if (syncManager.profilePushFailed) {
                                            Toast.makeText(context, R.string.profile_push_failed_warning, Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Copia de seguridad guardada con éxito", Toast.LENGTH_SHORT).show()
                                        }
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "Error al guardar copia", Toast.LENGTH_SHORT).show()
                                    } finally {
                                        isBackupLoading = false
                                    }
                                } else {
                                    Toast.makeText(context, "Sin conexión a internet", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        AccountSettingItem(R.drawable.cached, "Restaurar copia de seguridad en Firebase", "Descarga e importación manual desde la nube", isLoading = isRestoring) {
                            restoreCoordinator.executeRestore(isManual = true)
                        },
                        AccountSettingItem(
                            R.drawable.ic_download,
                            stringResource(R.string.export_csv_all_title),
                            stringResource(R.string.export_csv_subtitle)
                        ) {
                            exportCsvLauncher.launch("playlists_armory.csv")
                        },
                    ) + listOf(
                        AccountSettingItem(
                            R.drawable.logout,
                            stringResource(R.string.action_logout),
                            "Cierra tu sesión previa copia de seguridad",
                            titleColor = MaterialTheme.colorScheme.error,
                            iconTint = MaterialTheme.colorScheme.error
                        ) {
                            showLogoutConfirmation = true
                        }
                    )

                    accountItems.forEachIndexed { index, item ->
                        AccountOptionRow(
                            icon = painterResource(item.iconRes),
                            title = item.title,
                            subtitle = item.subtitle,
                            titleColor = item.titleColor ?: MaterialTheme.colorScheme.onSurface,
                            iconTint = item.iconTint ?: MaterialTheme.colorScheme.primary,
                            isLoading = item.isLoading,
                            onClick = item.onClick
                        )
                        if (index < accountItems.size - 1) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 56.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── Cabecera AJUSTES ──
            Text(                text = "Ajustes",
                style = AppTypography.headlineStyle,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            // ── Recuadro AJUSTES ──
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ArmoryGradients.ObsidianGradient),
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, ArmoryGradients.MetallicSilver)
            ) {
                Column {
                    val settingsItems = buildList {
                        if (!pauseListenHistory) {
                            add(
                                AccountSettingItem(
                                    R.drawable.trending_up,
                                    stringResource(R.string.stats),
                                    stringResource(R.string.stats_subtitle),
                                ) { navController.navigate("stats") }
                            )
                            add(
                                AccountSettingItem(
                                    R.drawable.calendar_today,
                                    stringResource(R.string.year_in_music),
                                    stringResource(R.string.year_in_music_subtitle),
                                ) { navController.navigate("year_in_music") }
                            )
                        }
                        add(
                            AccountSettingItem(
                                R.drawable.style,
                                "[TEMPORAL] Apariencia Reproductor",
                                "Fondo (Glow, Blur...) y barra de progreso",
                                titleColor = MaterialTheme.colorScheme.primary,
                                iconTint = MaterialTheme.colorScheme.primary
                            ) {
                                showTemporaryAppearanceDialog = true
                            }
                        )
                        add(AccountSettingItem(R.drawable.storage, stringResource(R.string.storage), stringResource(R.string.cache)) { navController.navigate("settings/storage") })
                        add(AccountSettingItem(R.drawable.update, stringResource(R.string.updates), BuildConfig.VERSION_NAME) { navController.navigate("settings/update") })
                    }

                    settingsItems.forEachIndexed { index, item ->
                        AccountOptionRow(
                            icon = painterResource(item.iconRes),
                            title = item.title,
                            subtitle = item.subtitle,
                            titleColor = item.titleColor ?: MaterialTheme.colorScheme.onSurface,
                            iconTint = item.iconTint ?: MaterialTheme.colorScheme.primary,
                            isLoading = item.isLoading,
                            onClick = item.onClick
                        )
                        if (index < settingsItems.size - 1) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 56.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun AccountOptionRow(
    icon: Painter,
    title: String,
    subtitle: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    isLoading: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isLoading, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = iconTint,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = AppTypography.titleStyle,
                fontWeight = FontWeight.SemiBold,
                color = titleColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = AppTypography.captionStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Icon(
            painter = painterResource(R.drawable.arrow_forward),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp)
        )
    }
}

private data class AccountSettingItem(
    val iconRes: Int,
    val title: String,
    val subtitle: String,
    val titleColor: Color? = null,
    val iconTint: Color? = null,
    val isLoading: Boolean = false,
    val onClick: () -> Unit
)

@Composable
private fun TemporaryPlayerAppearanceDialog(onDismiss: () -> Unit) {
    var playerBackgroundStyle by rememberEnumPreference(PlayerBackgroundStyleKey, PlayerBackgroundStyle.DEFAULT)
    var sliderStyle by rememberEnumPreference(SliderStyleKey, SliderStyle.Standard)

    val (playerCustomBlur, onPlayerCustomBlurChange) = rememberPreference(PlayerCustomBlurKey, 25f)
    val (playerCustomContrast, onPlayerCustomContrastChange) = rememberPreference(PlayerCustomContrastKey, 1f)
    val (playerCustomBrightness, onPlayerCustomBrightnessChange) = rememberPreference(PlayerCustomBrightnessKey, 1f)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = "TEMPORAL",
                        style = AppTypography.captionStyle,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "Ajustes del Reproductor",
                    style = AppTypography.titleStyle,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Background Style
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Estilo de Fondo",
                        style = AppTypography.labelStyle,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlayerBackgroundStyle.entries.forEach { bg ->
                            val selected = playerBackgroundStyle == bg
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { playerBackgroundStyle = bg }
                            ) {
                                Text(
                                    text = bg.name,
                                    style = AppTypography.captionStyle,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Custom Background Sliders
                if (playerBackgroundStyle == PlayerBackgroundStyle.CUSTOM) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Parámetros Fondo Personalizado", style = AppTypography.captionStyle, fontWeight = FontWeight.Bold)

                        Column {
                            Text("Desenfoque: ${playerCustomBlur.toInt()} dp", style = AppTypography.captionStyle)
                            Slider(
                                value = playerCustomBlur,
                                onValueChange = onPlayerCustomBlurChange,
                                valueRange = 0f..48f
                            )
                        }

                        Column {
                            Text("Contraste: ${String.format(java.util.Locale.US, "%.2f", playerCustomContrast)}", style = AppTypography.captionStyle)
                            Slider(
                                value = playerCustomContrast,
                                onValueChange = onPlayerCustomContrastChange,
                                valueRange = 0.5f..2.0f
                            )
                        }

                        Column {
                            Text("Brillo: ${String.format(java.util.Locale.US, "%.2f", playerCustomBrightness)}", style = AppTypography.captionStyle)
                            Slider(
                                value = playerCustomBrightness,
                                onValueChange = onPlayerCustomBrightnessChange,
                                valueRange = 0.5f..2.0f
                            )
                        }
                    }
                }

                // Slider Style
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Estilo de Barra de Progreso",
                        style = AppTypography.labelStyle,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SliderStyle.entries.forEach { slider ->
                            val selected = sliderStyle == slider
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { sliderStyle = slider }
                            ) {
                                Text(
                                    text = slider.name,
                                    style = AppTypography.captionStyle,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButton(onClick = onDismiss) {
                Text("Listo")
            }
        }
    )
}
