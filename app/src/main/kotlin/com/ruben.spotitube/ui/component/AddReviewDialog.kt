/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.R
import com.ruben.spotitube.db.entities.PlaylistSongItem
import com.ruben.spotitube.viewmodels.FullContainerInfo

@Composable
fun AddReviewDialog(
    selectedContainers: List<FullContainerInfo>,
    selectedSongs: List<PlaylistSongItem>,
    isProcessing: Boolean,
    processingProgress: String,
    onRemoveContainer: (String) -> Unit,
    onRemoveSong: (String) -> Unit,
    onConfirm: () -> Unit,
    onContinue: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    DefaultDialog(
        onDismiss = { if (!isProcessing) onDismiss() },
        icon = { Icon(painter = painterResource(R.drawable.playlist_add), contentDescription = null) },
        title = { Text(text = stringResource(R.string.review_selection), color = ArmoryDialogDefaults.titleColor) },
        buttons = {
            if (!isProcessing) {
                TextButton(onClick = onCancel, colors = ArmoryDialogDefaults.textButtonColors) {
                    Text(text = stringResource(android.R.string.cancel), color = ArmoryDialogDefaults.cancelButtonColor)
                }
                TextButton(onClick = onContinue, colors = ArmoryDialogDefaults.textButtonColors) {
                    Text(text = stringResource(R.string.continue_action), color = ArmoryDialogDefaults.confirmButtonColor)
                }
                TextButton(
                    enabled = selectedContainers.isNotEmpty() || selectedSongs.isNotEmpty(),
                    onClick = onConfirm,
                    colors = ArmoryDialogDefaults.textButtonColors,
                ) {
                    Text(
                        text = stringResource(R.string.confirm_action),
                        color = ArmoryDialogDefaults.accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isProcessing) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                ) {
                    CircularProgressIndicator(color = ArmoryDialogDefaults.progressIndicatorColor)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = processingProgress,
                        style = AppTypography.bodyStyle,
                        color = ArmoryDialogDefaults.accentColor
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = ArmoryDialogDefaults.reviewDialogMaxHeight)
                ) {
                    if (selectedContainers.isNotEmpty()) {
                        item {
                            Text(
                                text = pluralStringResource(R.plurals.n_albums_playlists, selectedContainers.size, selectedContainers.size).uppercase(),
                                style = AppTypography.labelStyle,
                                color = ArmoryDialogDefaults.accentColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        items(selectedContainers, key = { "container_${it.id}" }) { container ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(ArmoryDialogDefaults.reviewItemRowPadding)
                            ) {
                                Text(
                                    text = container.title,
                                    style = AppTypography.bodyStyle,
                                    color = ArmoryDialogDefaults.bodyColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onRemoveContainer(container.id) }) {
                                    Icon(
                                        painter = painterResource(R.drawable.close),
                                        contentDescription = stringResource(R.string.remove),
                                        tint = ArmoryDialogDefaults.secondaryTextColor,
                                        modifier = Modifier.size(ArmoryDialogDefaults.reviewItemIconSize)
                                    )
                                }
                            }
                        }
                    }

                    if (selectedSongs.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.filter_songs).uppercase(),
                                style = AppTypography.labelStyle,
                                color = ArmoryDialogDefaults.accentColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        items(selectedSongs, key = { "song_${it.id}" }) { song ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(ArmoryDialogDefaults.reviewItemRowPadding)
                            ) {
                                AsyncImage(
                                    model = song.thumbnailUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(ArmoryDialogDefaults.reviewItemThumbnailSize)
                                        .clip(ArmoryDialogDefaults.reviewItemThumbnailShape)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.title,
                                        style = AppTypography.bodyStyle,
                                        color = ArmoryDialogDefaults.bodyColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!song.artistName.isNullOrBlank()) {
                                        Text(
                                            text = song.artistName,
                                            style = AppTypography.labelStyle,
                                            color = ArmoryDialogDefaults.secondaryTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { onRemoveSong(song.id) }) {
                                    Icon(
                                        painter = painterResource(R.drawable.close),
                                        contentDescription = stringResource(R.string.remove),
                                        tint = ArmoryDialogDefaults.secondaryTextColor,
                                        modifier = Modifier.size(ArmoryDialogDefaults.reviewItemIconSize)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
