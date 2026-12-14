/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruben.spotitube.App
import com.ruben.spotitube.constants.AlbumSortType
import com.ruben.spotitube.constants.PlaylistSortType
import com.ruben.spotitube.constants.SongSortType
import com.ruben.spotitube.db.MusicDatabase
import com.ruben.spotitube.db.entities.PlaylistSongItem
import com.ruben.spotitube.utils.CollectionType
import com.ruben.spotitube.utils.PlaylistInserter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddSongsResultSummary(
    val insertedCount: Int,
    val omittedCount: Int,
    val youtubeFailedCount: Int,
    val failedCollections: List<String> = emptyList(),
    val isError: Boolean = false
)

data class FullContainerInfo(
    val id: String,
    val title: String,
    val type: CollectionType
)

@HiltViewModel
class AddSongsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val database: MusicDatabase
) : ViewModel() {
    val playlistId: String = savedStateHandle.get<String>("playlistId")!!

    // Local library flows
    val allSongs = database.songs(sortType = SongSortType.NAME, descending = false)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val allAlbums = database.albums(sortType = AlbumSortType.NAME, descending = false)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val allPlaylists = database.playlists(sortType = PlaylistSortType.NAME, descending = false)
        .map { playlists -> playlists.filter { it.id != playlistId } }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Search query state
    val localQuery = MutableStateFlow("")

    // Selection State
    val selectedSongsMap = MutableStateFlow<LinkedHashMap<String, PlaylistSongItem>>(LinkedHashMap())
    val selectedContainersMap = MutableStateFlow<LinkedHashMap<String, FullContainerInfo>>(LinkedHashMap())

    // Processing state
    private val _isProcessing = MutableStateFlow(false)
    val isProcessing = _isProcessing.asStateFlow()

    private val _processingProgress = MutableStateFlow("")
    val processingProgress = _processingProgress.asStateFlow()

    private val _resultChannel = Channel<AddSongsResultSummary>(Channel.BUFFERED)
    val resultFlow = _resultChannel.receiveAsFlow()

    fun toggleSongSelection(song: PlaylistSongItem) {
        val current = LinkedHashMap(selectedSongsMap.value)
        if (current.containsKey(song.id)) {
            current.remove(song.id)
        } else {
            current[song.id] = song
        }
        selectedSongsMap.value = current
    }

    fun toggleContainerSelection(container: FullContainerInfo) {
        val current = LinkedHashMap(selectedContainersMap.value)
        if (current.containsKey(container.id)) {
            current.remove(container.id)
        } else {
            current[container.id] = container
        }
        selectedContainersMap.value = current
    }

    fun unselectSongInContainer(containerId: String, songIdToUnselect: String, containerSongs: List<PlaylistSongItem>) {
        val currentContainers = LinkedHashMap(selectedContainersMap.value)
        val currentSongs = LinkedHashMap(selectedSongsMap.value)

        if (currentContainers.containsKey(containerId)) {
            currentContainers.remove(containerId)
            selectedContainersMap.value = currentContainers

            containerSongs.filter { it.id != songIdToUnselect }.forEach { song ->
                currentSongs[song.id] = song
            }
            currentSongs.remove(songIdToUnselect)
            selectedSongsMap.value = currentSongs
        } else {
            currentSongs.remove(songIdToUnselect)
            selectedSongsMap.value = currentSongs
        }
    }

    fun confirmAndAddSongs() {
        if (_isProcessing.value) return
        _isProcessing.value = true

        val snapshotSongs = selectedSongsMap.value.values.toList()
        val snapshotContainers = selectedContainersMap.value.values.toList()

        App.instance.applicationScope.launch(Dispatchers.IO) {
            val summary = PlaylistInserter.insert(
                database = database,
                playlistId = playlistId,
                songs = snapshotSongs,
                containers = snapshotContainers,
                onProgress = { progressText ->
                    _processingProgress.value = progressText
                }
            )
            _isProcessing.value = false
            _resultChannel.send(summary)
        }
    }
}
