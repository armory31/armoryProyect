/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.screens.playlist

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.ArmoryColors
import com.ruben.spotitube.R
import com.ruben.spotitube.db.entities.PlaylistSongItem
import com.ruben.spotitube.db.entities.Song
import com.ruben.spotitube.ui.LocalDatabase
import com.ruben.spotitube.ui.LocalPlayerAwareWindowInsets
import com.ruben.spotitube.utils.CollectionSongsLoader
import com.ruben.spotitube.utils.CollectionType
import com.ruben.spotitube.viewmodels.AddSongsViewModel
import com.ruben.spotitube.viewmodels.FullContainerInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun Song.toPlaylistSongItem(): PlaylistSongItem {
    val artistNameText = artists.joinToString(", ") { it.name }.ifEmpty { song.artistName }
    return PlaylistSongItem(
        id = id,
        title = song.title,
        artistName = artistNameText,
        thumbnailUrl = song.thumbnailUrl,
        duration = song.duration,
        albumId = song.albumId,
        albumName = song.albumName,
        explicit = song.explicit
    )
}

@Composable
fun AddSongsScreen(
    navController: NavController,
    viewModel: AddSongsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val coroutineScope = rememberCoroutineScope()

    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val processingProgress by viewModel.processingProgress.collectAsStateWithLifecycle()

    val selectedSongsMap by viewModel.selectedSongsMap.collectAsStateWithLifecycle()
    val selectedContainersMap by viewModel.selectedContainersMap.collectAsStateWithLifecycle()

    val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
    val allAlbums by viewModel.allAlbums.collectAsStateWithLifecycle()
    val allPlaylists by viewModel.allPlaylists.collectAsStateWithLifecycle()

    val localQuery by viewModel.localQuery.collectAsStateWithLifecycle()

    // Inspect container dialog state
    var inspectContainer by remember { mutableStateOf<FullContainerInfo?>(null) }
    var inspectSongs by remember { mutableStateOf<List<PlaylistSongItem>?>(null) }
    var isLoadingInspect by remember { mutableStateOf(false) }
    var inspectError by remember { mutableStateOf<String?>(null) }
    var inspectJob by remember { mutableStateOf<Job?>(null) }

    fun inspectContainerSongs(container: FullContainerInfo) {
        inspectJob?.cancel()
        inspectContainer = container
        isLoadingInspect = true
        inspectSongs = null
        inspectError = null
        inspectJob = coroutineScope.launch(Dispatchers.IO) {
            val res = CollectionSongsLoader.fetchCollectionSongs(database, container.type, container.id)
            withContext(Dispatchers.Main) {
                res.fold(
                    onSuccess = { items ->
                        inspectSongs = items
                        isLoadingInspect = false
                    },
                    onFailure = {
                        inspectError = context.resources.getString(R.string.download_failed_for, container.title)
                        isLoadingInspect = false
                    }
                )
            }
        }
    }

    BackHandler(enabled = isProcessing) {
        // Block back navigation during processing
    }

    LaunchedEffect(Unit) {
        viewModel.resultFlow.collectLatest { summary ->
            val message = com.ruben.spotitube.utils.PlaylistInserter.addSongsSummaryMessage(context, summary)
            if (message.isNotBlank()) {
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
            if (!com.ruben.spotitube.utils.PlaylistInserter.shouldStayOpen(summary)) {
                navController.popBackStack()
            }
        }
    }

    // Inspect container dialog
    if (inspectContainer != null) {
        val container = inspectContainer!!
        com.ruben.spotitube.ui.component.CollectionInspectDialog(
            container = container,
            songs = inspectSongs,
            isLoading = isLoadingInspect,
            error = inspectError,
            isContainerChecked = selectedContainersMap.containsKey(container.id),
            isSongChecked = { songId -> selectedSongsMap.containsKey(songId) },
            onToggleContainer = { viewModel.toggleContainerSelection(container) },
            onToggleSong = { song -> viewModel.toggleSongSelection(song) },
            onUnselectSongInContainer = { songId, containerSongs ->
                viewModel.unselectSongInContainer(container.id, songId, containerSongs)
            },
            isProcessing = isProcessing,
            onDismiss = {
                inspectJob?.cancel()
                inspectContainer = null
                inspectSongs = null
                inspectError = null
            }
        )
    }

    val topStatusPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomPlayerPadding = LocalPlayerAwareWindowInsets.current.union(WindowInsets.ime).asPaddingValues().calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(top = topStatusPadding)
    ) {
        // Top Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            IconButton(
                enabled = !isProcessing,
                onClick = { navController.popBackStack() }
            ) {
                Icon(
                    painter = painterResource(R.drawable.arrow_back),
                    contentDescription = stringResource(R.string.add_songs_title),
                    tint = ArmoryColors.Gold1
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.add_songs_title),
                style = AppTypography.titleStyle,
                color = ArmoryColors.Gold1
            )
        }

        // Search and Local Collections
        val filteredSongs = remember(allSongs, localQuery) {
            if (localQuery.isBlank()) allSongs
            else allSongs.filter {
                val artistText = it.artists.joinToString(", ") { a -> a.name }.ifEmpty { it.song.artistName.orEmpty() }
                it.song.title.contains(localQuery, ignoreCase = true) || artistText.contains(localQuery, ignoreCase = true)
            }
        }
        val filteredAlbums = remember(allAlbums, localQuery) {
            if (localQuery.isBlank()) allAlbums
            else allAlbums.filter { it.album.title.contains(localQuery, ignoreCase = true) }
        }
        val filteredPlaylists = remember(allPlaylists, localQuery) {
            if (localQuery.isBlank()) allPlaylists
            else allPlaylists.filter { it.playlist.name.contains(localQuery, ignoreCase = true) }
        }

        Box(modifier = Modifier.weight(1f)) {
            Column(modifier = Modifier.fillMaxSize()) {
                OutlinedTextField(
                    enabled = !isProcessing,
                    value = localQuery,
                    onValueChange = { viewModel.localQuery.value = it },
                    placeholder = { Text(stringResource(R.string.search_library_placeholder)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ArmoryColors.Gold1,
                        unfocusedBorderColor = ArmoryColors.Silver4
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 120.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Canciones
                    if (filteredSongs.isNotEmpty()) {
                        item(key = "header_songs") {
                            Text(
                                text = stringResource(R.string.filter_songs).uppercase(),
                                style = AppTypography.labelStyle,
                                color = ArmoryColors.Gold1,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        items(filteredSongs, key = { "song_${it.id}" }) { song ->
                            val playlistItem = song.toPlaylistSongItem()
                            val isChecked = selectedSongsMap.containsKey(song.id)
                            val artistText = song.artists.joinToString(", ") { a -> a.name }.ifEmpty { song.song.artistName.orEmpty() }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isProcessing) { viewModel.toggleSongSelection(playlistItem) }
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                AsyncImage(
                                    model = song.song.thumbnailUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.song.title,
                                        style = AppTypography.bodyStyle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = artistText,
                                        style = AppTypography.labelStyle,
                                        color = ArmoryColors.Silver2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Checkbox(
                                    enabled = !isProcessing,
                                    checked = isChecked,
                                    onCheckedChange = { viewModel.toggleSongSelection(playlistItem) },
                                    colors = CheckboxDefaults.colors(checkedColor = ArmoryColors.Gold1)
                                )
                            }
                        }
                    }

                    // Álbumes
                    if (filteredAlbums.isNotEmpty()) {
                        item(key = "header_albums") {
                            Text(
                                text = stringResource(R.string.filter_albums).uppercase(),
                                style = AppTypography.labelStyle,
                                color = ArmoryColors.Gold1,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        items(filteredAlbums, key = { "album_${it.id}" }) { album ->
                            val containerInfo = FullContainerInfo(album.id, album.album.title, CollectionType.SAVED_ALBUM)
                            val isChecked = selectedContainersMap.containsKey(album.id)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isProcessing) {
                                        inspectContainerSongs(containerInfo)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                AsyncImage(
                                    model = album.album.thumbnailUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = album.album.title,
                                        style = AppTypography.bodyStyle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = album.artists.joinToString(", ") { it.name },
                                        style = AppTypography.labelStyle,
                                        color = ArmoryColors.Silver2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Checkbox(
                                    enabled = !isProcessing,
                                    checked = isChecked,
                                    onCheckedChange = { viewModel.toggleContainerSelection(containerInfo) },
                                    colors = CheckboxDefaults.colors(checkedColor = ArmoryColors.Gold1)
                                )
                            }
                        }
                    }

                    // Playlists
                    if (filteredPlaylists.isNotEmpty()) {
                        item(key = "header_playlists") {
                            Text(
                                text = stringResource(R.string.filter_playlists).uppercase(),
                                style = AppTypography.labelStyle,
                                color = ArmoryColors.Gold1,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        items(filteredPlaylists, key = { "playlist_${it.id}" }) { playlist ->
                            val containerInfo = FullContainerInfo(playlist.id, playlist.playlist.name, CollectionType.SAVED_PLAYLIST)
                            val isChecked = selectedContainersMap.containsKey(playlist.id)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isProcessing) {
                                        inspectContainerSongs(containerInfo)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                AsyncImage(
                                    model = playlist.thumbnails.firstOrNull(),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.playlist.name,
                                        style = AppTypography.bodyStyle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = pluralStringResource(R.plurals.n_song, playlist.songCount, playlist.songCount),
                                        style = AppTypography.labelStyle,
                                        color = ArmoryColors.Silver2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Checkbox(
                                    enabled = !isProcessing,
                                    checked = isChecked,
                                    onCheckedChange = { viewModel.toggleContainerSelection(containerInfo) },
                                    colors = CheckboxDefaults.colors(checkedColor = ArmoryColors.Gold1)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Confirmation Bar
        val songCount = selectedSongsMap.size
        val containerCount = selectedContainersMap.size
        val hasSelection = songCount > 0 || containerCount > 0

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ArmoryColors.SurfaceBlack)
                .padding(bottom = bottomPlayerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isProcessing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        CircularProgressIndicator(color = ArmoryColors.Gold1, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = processingProgress,
                            style = AppTypography.bodyStyle,
                            color = ArmoryColors.Gold1
                        )
                    }
                }

                Button(
                    enabled = hasSelection && !isProcessing,
                    onClick = { viewModel.confirmAndAddSongs() },
                    colors = ButtonDefaults.buttonColors(containerColor = ArmoryColors.Gold1),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    val labelText = buildString {
                        if (!hasSelection) {
                            append(stringResource(R.string.add))
                        } else {
                            val parts = mutableListOf<String>()
                            if (songCount > 0) {
                                parts.add(pluralStringResource(R.plurals.n_song, songCount, songCount))
                            }
                            if (containerCount > 0) {
                                parts.add(pluralStringResource(R.plurals.n_albums_playlists, containerCount, containerCount))
                            }
                            val summaryStr = parts.joinToString(", ")
                            append(stringResource(R.string.add_songs_button_format, summaryStr))
                        }
                    }
                    Text(
                        text = labelText,
                        color = ArmoryColors.AbsoluteBlack,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}
