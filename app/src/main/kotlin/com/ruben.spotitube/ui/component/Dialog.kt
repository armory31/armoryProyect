/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.component

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.R
import com.ruben.spotitube.ui.screens.settings.AccountSettings
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun AccountSettingsDialog(
    navController: NavController,
    onDismiss: () -> Unit,
    latestVersionName: String,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    onDismiss()
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ArmoryDialogDefaults.accountSettingsPadding)
                    .clip(ArmoryDialogDefaults.accountSettingsShape),
                shape = ArmoryDialogDefaults.accountSettingsShape,
                color = ArmoryDialogDefaults.accountSettingsContainerColor,
                tonalElevation = ArmoryDialogDefaults.accountSettingsTonalElevation,
            ) {
                AccountSettings(
                    navController = navController,
                    onClose = onDismiss,
                    latestVersionName = latestVersionName
                )
            }
        }
    }
}

@Composable
fun ActionPromptDialog(
    title: String? = null,
    titleBar: @Composable (RowScope.() -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    onReset: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    DefaultDialog(
        onDismiss = onDismiss,
        horizontalAlignment = Alignment.Start,
        buttonsFillWidth = true,
        buttonsArrangement = Arrangement.End,
        buttons = {
            if (onReset != null) {
                Row(modifier = Modifier.weight(1f)) {
                    TextButton(
                        onClick = { onReset() },
                        colors = ArmoryDialogDefaults.textButtonColors,
                    ) {
                        Text(
                            text = stringResource(R.string.reset),
                            color = ArmoryDialogDefaults.cancelButtonColor,
                        )
                    }
                }
            }

            if (onCancel != null) {
                TextButton(
                    onClick = { onCancel() },
                    colors = ArmoryDialogDefaults.textButtonColors,
                ) {
                    Text(
                        text = stringResource(android.R.string.cancel),
                        color = ArmoryDialogDefaults.cancelButtonColor,
                    )
                }
            }

            TextButton(
                onClick = { onConfirm() },
                colors = ArmoryDialogDefaults.textButtonColors,
            ) {
                Text(
                    text = stringResource(android.R.string.ok),
                    color = ArmoryDialogDefaults.confirmButtonColor,
                )
            }
        }
    ) {
        Column(modifier = Modifier.padding(ArmoryDialogDefaults.actionPromptInnerPadding)) {
            if (titleBar != null) {
                Row {
                    titleBar()
                }
            } else if (title != null) {
                Text(
                    text = title,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    style = AppTypography.sectionStyle,
                    color = ArmoryDialogDefaults.titleColor,
                )
                Spacer(Modifier.height(ArmoryDialogDefaults.titleContentSpacerHeight))
            }

            content()
        }
    }
}

@Composable
fun ListDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    DefaultDialog(
        onDismiss = onDismiss,
        modifier = modifier,
        contentPadding = ArmoryDialogDefaults.listDialogPadding,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LazyColumn(content = content)
    }
}

@Composable
fun InfoLabel(
    text: String
) = Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.padding(ArmoryDialogDefaults.infoLabelPadding)
) {
    Icon(
        painter = painterResource(id = R.drawable.info),
        contentDescription = null,
        tint = ArmoryDialogDefaults.infoIconTint,
        modifier = Modifier.padding(ArmoryDialogDefaults.infoIconPadding)
    )
    Text(
        text = text,
        style = AppTypography.captionStyle,
        color = ArmoryDialogDefaults.secondaryTextColor,
        modifier = Modifier.padding(ArmoryDialogDefaults.infoTextPadding)
    )
}

@Composable
fun TextFieldDialog(
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    initialTextFieldValue: TextFieldValue = TextFieldValue(), // legacy
    placeholder: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    autoFocus: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 10,
    isInputValid: (String) -> Boolean = { it.isNotEmpty() },
    onDone: (String) -> Unit = {},

    // new multi-field support
    textFields: List<Pair<String, TextFieldValue>>? = null,
    onTextFieldsChange: ((Int, TextFieldValue) -> Unit)? = null,
    onDoneMultiple: ((List<String>) -> Unit)? = null,

    onDismiss: () -> Unit,
    extraContent: (@Composable () -> Unit)? = null,
) {
    val legacyFieldState = remember { mutableStateOf(initialTextFieldValue) }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (autoFocus) {
            delay(300.milliseconds)
            focusRequester.requestFocus()
        }
    }

    DefaultDialog(
        onDismiss = onDismiss,
        modifier = modifier,
        icon = icon,
        title = title,
        contentScrollable = true,
        buttons = {
            TextButton(
                onClick = onDismiss,
                colors = ArmoryDialogDefaults.textButtonColors,
            ) {
                Text(text = stringResource(android.R.string.cancel))
            }

            val isValid = textFields?.all { isInputValid(it.second.text) }
                ?: isInputValid(legacyFieldState.value.text)

            TextButton(
                enabled = isValid,
                onClick = {
                    if (textFields != null && onDoneMultiple != null) {
                        onDoneMultiple(textFields.map { it.second.text })
                    } else {
                        onDone(legacyFieldState.value.text)
                    }
                    onDismiss()
                },
                colors = ArmoryDialogDefaults.textButtonColors,
            ) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
    ) {
        Column {
            if (textFields != null) {
                textFields.forEachIndexed { index, (label, value) ->
                    TextField(
                        value = value,
                        onValueChange = { onTextFieldsChange?.invoke(index, it) },
                        placeholder = { Text(label) },
                        singleLine = singleLine,
                        maxLines = maxLines,
                        colors = ArmoryDialogDefaults.textFieldColors,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (onDoneMultiple != null) {
                                    onDoneMultiple(textFields.map { it.second.text })
                                    onDismiss()
                                }
                            },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(ArmoryDialogDefaults.textFieldPaddingBottom)
                            .then(if (index == 0) Modifier.focusRequester(focusRequester) else Modifier)
                    )
                }
            } else {
                TextField(
                    value = legacyFieldState.value,
                    onValueChange = { legacyFieldState.value = it },
                    placeholder = placeholder,
                    singleLine = singleLine,
                    maxLines = maxLines,
                    colors = ArmoryDialogDefaults.textFieldColors,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            onDone(legacyFieldState.value.text)
                            onDismiss()
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }

            extraContent?.invoke()
        }
    }
}

@Composable
fun EditPlaylistDialog(
    initialName: String,
    initialThumbnailUrl: String?,
    fallbackThumbnails: List<String>,
    onDismiss: () -> Unit,
    onSave: (name: String, thumbnailUrl: String?) -> Unit,
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var nameField by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialName, TextRange(initialName.length)))
    }
    var thumbnailUrl by rememberSaveable { mutableStateOf(initialThumbnailUrl) }

    val previewThumbnails by remember(thumbnailUrl, fallbackThumbnails) {
        derivedStateOf {
            val custom = thumbnailUrl
            if (!custom.isNullOrBlank()) listOf(custom) else fallbackThumbnails
        }
    }

    fun releasePersistablePermissionIfPossible(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        val uri = runCatching { uriString.toUri() }.getOrNull() ?: return
        if (uri.scheme != "content") return
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    val pickCoverLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val old = thumbnailUrl
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            if (old != null && old != uri.toString()) {
                releasePersistablePermissionIfPossible(old)
            }
            thumbnailUrl = uri.toString()
        }

    val canSave by remember {
        derivedStateOf { nameField.text.isNotBlank() }
    }

    DefaultDialog(
        onDismiss = onDismiss,
        icon = { Icon(painter = painterResource(R.drawable.edit), contentDescription = null) },
        title = { Text(text = stringResource(R.string.edit_playlist)) },
        contentScrollable = true,
        buttons = {
            TextButton(
                onClick = onDismiss,
                colors = ArmoryDialogDefaults.textButtonColors,
            ) {
                Text(text = stringResource(android.R.string.cancel))
            }
            TextButton(
                enabled = canSave,
                onClick = {
                    keyboardController?.hide()
                    onSave(nameField.text.trim(), thumbnailUrl?.takeUnless { it.isBlank() })
                    onDismiss()
                },
                colors = ArmoryDialogDefaults.textButtonColors,
            ) {
                Text(text = stringResource(R.string.save))
            }
        },
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(modifier = Modifier.size(ArmoryDialogDefaults.editPlaylistCoverSize)) {
                val thumbnailSize = maxWidth
                val badgeSize = (thumbnailSize * ArmoryDialogDefaults.editBadgeSizeRatio).coerceIn(ArmoryDialogDefaults.editBadgeSizeMin, ArmoryDialogDefaults.editBadgeSizeMax)
                val badgePadding = (thumbnailSize * ArmoryDialogDefaults.editBadgePaddingRatio).coerceIn(ArmoryDialogDefaults.editBadgePaddingMin, ArmoryDialogDefaults.editBadgePaddingMax)
                val iconSize = (badgeSize * ArmoryDialogDefaults.editBadgeIconSizeRatio).coerceIn(ArmoryDialogDefaults.editBadgeIconSizeMin, ArmoryDialogDefaults.editBadgeIconSizeMax)

                PlaylistThumbnail(
                    thumbnails = previewThumbnails,
                    size = thumbnailSize,
                    placeHolder = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.queue_music),
                                contentDescription = null,
                                tint = LocalContentColor.current.copy(alpha = ArmoryDialogDefaults.editPlaylistPlaceholderIconAlpha),
                                modifier = Modifier.size(thumbnailSize / 2),
                            )
                        }
                    },
                    shape = ArmoryDialogDefaults.editPlaylistCoverShape,
                )

                Surface(
                    onClick = { pickCoverLauncher.launch(arrayOf("image/*")) },
                    shape = ArmoryDialogDefaults.editBadgeShape,
                    color = ArmoryDialogDefaults.editBadgeContainerColor,
                    shadowElevation = ArmoryDialogDefaults.editBadgeElevation,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(badgePadding)
                        .size(badgeSize),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.edit),
                            contentDescription = stringResource(R.string.change_playlist_cover),
                            tint = ArmoryDialogDefaults.editBadgeIconTint,
                            modifier = Modifier.size(iconSize),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(ArmoryDialogDefaults.titleContentSpacerHeight))

            val songCovers = remember(fallbackThumbnails) {
                fallbackThumbnails.distinct()
            }
            if (songCovers.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.choose_song_cover),
                    style = AppTypography.labelStyle,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .padding(ArmoryDialogDefaults.editPlaylistLabelBottomPadding)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(ArmoryDialogDefaults.buttonSpacing)
                ) {
                    songCovers.forEach { coverUrl ->
                        val shape = ArmoryDialogDefaults.editPlaylistSongCoverShape
                        Box(
                            modifier = Modifier
                                .size(ArmoryDialogDefaults.editPlaylistSongCoverSize)
                                .clip(shape)
                                .border(
                                    width = if (thumbnailUrl == coverUrl) ArmoryDialogDefaults.selectedBorderWidth else ArmoryDialogDefaults.unselectedBorderWidth,
                                    color = if (thumbnailUrl == coverUrl) {
                                        ArmoryDialogDefaults.selectedBorderColor
                                    } else {
                                        ArmoryDialogDefaults.unselectedBorderColor
                                    },
                                    shape = shape
                                )
                                .clickable {
                                    if (thumbnailUrl != coverUrl) {
                                        releasePersistablePermissionIfPossible(thumbnailUrl)
                                        thumbnailUrl = coverUrl
                                    }
                                }
                        ) {
                            AsyncImage(
                                model = coverUrl,
                                contentDescription = stringResource(R.string.choose_song_cover),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(ArmoryDialogDefaults.titleContentSpacerHeight))
            }

            if (!thumbnailUrl.isNullOrBlank()) {
                Button(
                    onClick = {
                        releasePersistablePermissionIfPossible(thumbnailUrl)
                        thumbnailUrl = null
                    },
                    colors = ArmoryDialogDefaults.buttonColors,
                ) {
                    Text(text = stringResource(R.string.remove_playlist_cover))
                }

                Spacer(modifier = Modifier.height(ArmoryDialogDefaults.titleContentSpacerHeight))
            }

            TextField(
                value = nameField,
                onValueChange = { nameField = it },
                placeholder = { Text(text = stringResource(R.string.playlist_name)) },
                singleLine = true,
                colors = ArmoryDialogDefaults.textFieldColors,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (!canSave) return@KeyboardActions
                        keyboardController?.hide()
                        onSave(nameField.text.trim(), thumbnailUrl?.takeUnless { it.isBlank() })
                        onDismiss()
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
