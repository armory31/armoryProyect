/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.R
import com.ruben.spotitube.db.entities.PlaylistSongItem
import com.ruben.spotitube.viewmodels.FullContainerInfo

@Composable
fun CollectionInspectDialog(
    container: FullContainerInfo,
    songs: List<PlaylistSongItem>?,
    isLoading: Boolean,
    error: String?,
    isContainerChecked: Boolean,
    isSongChecked: (String) -> Boolean,
    onToggleContainer: () -> Unit,
    onToggleSong: (PlaylistSongItem) -> Unit,
    onUnselectSongInContainer: (String, List<PlaylistSongItem>) -> Unit,
    isProcessing: Boolean = false,
    onDismiss: () -> Unit
) {
    ListDialog(onDismiss = onDismiss) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ArmoryDialogDefaults.inspectItemHeaderPadding)
            ) {
                Text(
                    text = container.title,
                    style = AppTypography.titleStyle,
                    color = ArmoryDialogDefaults.bodyColor,
                    modifier = Modifier.weight(1f)
                )
                Checkbox(
                    enabled = !isProcessing,
                    checked = isContainerChecked,
                    onCheckedChange = { onToggleContainer() },
                    colors = ArmoryDialogDefaults.checkboxColors
                )
            }
        }

        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ArmoryDialogDefaults.contentPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ArmoryDialogDefaults.progressIndicatorColor)
                }
            }
        } else if (error != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ArmoryDialogDefaults.contentPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = error,
                        style = AppTypography.bodyStyle,
                        color = ArmoryDialogDefaults.errorColor
                    )
                }
            }
        } else {
            val songList = songs.orEmpty()
            if (songList.isEmpty()) {
                item {
                    EmptyPlaceholder(
                        icon = R.drawable.music_note,
                        text = stringResource(R.string.empty_collection)
                    )
                }
            } else {
                itemsIndexed(songList, key = { index, song -> "${song.id}_$index" }) { _, song ->
                    val isChecked = isContainerChecked || isSongChecked(song.id)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isProcessing) {
                                if (isContainerChecked) {
                                    onUnselectSongInContainer(song.id, songList)
                                } else {
                                    onToggleSong(song)
                                }
                            }
                            .padding(ArmoryDialogDefaults.inspectItemRowPadding)
                    ) {
                        AsyncImage(
                            model = song.thumbnailUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(ArmoryDialogDefaults.inspectItemThumbnailSize)
                                .clip(ArmoryDialogDefaults.inspectItemThumbnailShape)
                        )
                        Spacer(modifier = Modifier.width(ArmoryDialogDefaults.mediumSpacerHeight))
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
                        Checkbox(
                            enabled = !isProcessing,
                            checked = isChecked,
                            onCheckedChange = {
                                if (isContainerChecked) {
                                    onUnselectSongInContainer(song.id, songList)
                                } else {
                                    onToggleSong(song)
                                }
                            },
                            colors = ArmoryDialogDefaults.checkboxColors
                        )
                    }
                }
            }
        }
    }
}
