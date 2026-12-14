/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.screens.library

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ruben.spotitube.App
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.R
import com.ruben.spotitube.db.MusicDatabase
import com.ruben.spotitube.db.entities.Album
import com.ruben.spotitube.db.entities.DownloadOriginType
import com.ruben.spotitube.db.entities.Playlist
import com.ruben.spotitube.db.entities.PlaylistSongItem
import com.ruben.spotitube.models.DownloadedSongMetadata
import com.ruben.spotitube.playback.DownloadUtil
import com.ruben.spotitube.ui.LocalDatabase
import com.ruben.spotitube.ui.LocalDownloadUtil
import com.ruben.spotitube.ui.component.DefaultDialog
import com.ruben.spotitube.ui.component.ListDialog
import com.ruben.spotitube.utils.CollectionSongsLoader
import com.ruben.spotitube.utils.CollectionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun PlaylistSongItem.toDownloadedSongMetadata(): DownloadedSongMetadata = DownloadedSongMetadata(
    id = id,
    title = title,
    artistName = artistName,
    thumbnailUrl = thumbnailUrl,
    duration = duration,
    albumId = albumId,
    albumName = albumName,
    explicit = explicit
)

fun startCollectionDownload(
    context: Context,
    database: MusicDatabase,
    downloadUtil: DownloadUtil,
    type: CollectionType,
    id: String,
    title: String,
    thumbnailUrl: String?,
) {
    Toast.makeText(
        context,
        context.resources.getString(R.string.download_preparing, title),
        Toast.LENGTH_SHORT
    ).show()

    val originType = when (type) {
        CollectionType.ONLINE_PLAYLIST, CollectionType.SAVED_PLAYLIST -> DownloadOriginType.PLAYLIST
        CollectionType.ONLINE_ALBUM, CollectionType.SAVED_ALBUM -> DownloadOriginType.ALBUM
    }

    App.instance.applicationScope.launch(Dispatchers.IO) {
        val rawOriginId = if (type == CollectionType.SAVED_PLAYLIST) {
            database.getSavedPlaylist(id)?.browseId ?: id
        } else id
        val originId = if (originType == DownloadOriginType.PLAYLIST) rawOriginId.removePrefix("VL") else id

        val result = CollectionSongsLoader.fetchCollectionSongs(database, type, id)
        result.fold(
            onSuccess = { items ->
                if (items.isNotEmpty()) {
                    runCatching {
                        downloadUtil.enqueue(
                            originType,
                            originId,
                            title,
                            thumbnailUrl,
                            items.map { it.toDownloadedSongMetadata() }
                        )
                    }.fold(
                        onSuccess = {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(
                                    context,
                                    context.resources.getString(R.string.download_started, title),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onFailure = {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(
                                    context,
                                    context.resources.getString(R.string.download_failed_for, title),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    )
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            context,
                            context.resources.getString(R.string.no_songs_to_download),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            onFailure = {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        context.resources.getString(R.string.download_failed_for, title),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }
}

@Composable
fun ConfirmDownloadDialog(
    title: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    DefaultDialog(
        onDismiss = onDismiss,
        icon = { Icon(painter = painterResource(R.drawable.download), contentDescription = null) },
        title = { Text(text = stringResource(R.string.confirm_download_title)) },
        buttons = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
            TextButton(
                onClick = {
                    onConfirm()
                    onDismiss()
                }
            ) {
                Text(text = stringResource(R.string.download))
            }
        }
    ) {
        Text(
            text = stringResource(R.string.confirm_download_message, title),
            style = AppTypography.bodyStyle,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    }
}

@Composable
fun LocalPlaylistDownloadPickerDialog(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
) {
    val database = LocalDatabase.current
    val downloadUtil = LocalDownloadUtil.current
    val context = LocalContext.current
    var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }

    if (selectedPlaylist != null) {
        val targetPlaylist = selectedPlaylist!!
        ConfirmDownloadDialog(
            title = targetPlaylist.playlist.name,
            onConfirm = {
                startCollectionDownload(
                    context = context,
                    database = database,
                    downloadUtil = downloadUtil,
                    type = CollectionType.SAVED_PLAYLIST,
                    id = targetPlaylist.id,
                    title = targetPlaylist.playlist.name,
                    thumbnailUrl = targetPlaylist.thumbnails.firstOrNull()
                )
                onDismiss()
            },
            onDismiss = { selectedPlaylist = null }
        )
    } else {
        ListDialog(onDismiss = onDismiss) {
            item {
                Text(
                    text = stringResource(R.string.select_playlist_to_download),
                    style = AppTypography.titleStyle,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                )
            }
            if (playlists.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.empty_saved_playlists),
                        style = AppTypography.bodyStyle,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }
            } else {
                items(playlists, key = { it.id }) { playlist ->
                    Text(
                        text = playlist.playlist.name,
                        style = AppTypography.bodyStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPlaylist = playlist }
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LocalAlbumDownloadPickerDialog(
    albums: List<Album>,
    onDismiss: () -> Unit,
) {
    val database = LocalDatabase.current
    val downloadUtil = LocalDownloadUtil.current
    val context = LocalContext.current
    val distinctAlbums = remember(albums) { albums.distinctBy { it.id } }
    var selectedAlbum by remember { mutableStateOf<Album?>(null) }

    if (selectedAlbum != null) {
        val targetAlbum = selectedAlbum!!
        ConfirmDownloadDialog(
            title = targetAlbum.album.title,
            onConfirm = {
                startCollectionDownload(
                    context = context,
                    database = database,
                    downloadUtil = downloadUtil,
                    type = CollectionType.SAVED_ALBUM,
                    id = targetAlbum.id,
                    title = targetAlbum.album.title,
                    thumbnailUrl = targetAlbum.album.thumbnailUrl
                )
                onDismiss()
            },
            onDismiss = { selectedAlbum = null }
        )
    } else {
        ListDialog(onDismiss = onDismiss) {
            item {
                Text(
                    text = stringResource(R.string.select_album_to_download),
                    style = AppTypography.titleStyle,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                )
            }
            if (distinctAlbums.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.empty_saved_albums),
                        style = AppTypography.bodyStyle,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }
            } else {
                items(distinctAlbums, key = { it.id }) { album ->
                    Text(
                        text = album.album.title,
                        style = AppTypography.bodyStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedAlbum = album }
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}
