/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.ruben.spotitube.App
import com.ruben.spotitube.db.MusicDatabase
import com.ruben.spotitube.db.entities.PlaylistSongItem
import com.ruben.spotitube.utils.PlaylistInserter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnlineAddViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val database: MusicDatabase
) : ViewModel() {
    val addToPlaylistId: String? = savedStateHandle.get<String>("addTo")

    // Selection state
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

    fun removeSelectedSong(songId: String) {
        val current = LinkedHashMap(selectedSongsMap.value)
        current.remove(songId)
        selectedSongsMap.value = current
    }

    fun removeSelectedContainer(containerId: String) {
        val current = LinkedHashMap(selectedContainersMap.value)
        current.remove(containerId)
        selectedContainersMap.value = current
    }

    fun clear() {
        selectedSongsMap.value = LinkedHashMap()
        selectedContainersMap.value = LinkedHashMap()
    }

    fun confirm() {
        val playlistId = addToPlaylistId
        if (playlistId.isNullOrBlank() || _isProcessing.value) return
        _isProcessing.value = true

        val songsSnapshot = selectedSongsMap.value.values.toList()
        val containersSnapshot = selectedContainersMap.value.values.toList()

        App.instance.applicationScope.launch(Dispatchers.IO) {
            val summary = PlaylistInserter.insert(
                database = database,
                playlistId = playlistId,
                songs = songsSnapshot,
                containers = containersSnapshot,
                onProgress = { progressText ->
                    _processingProgress.value = progressText
                }
            )
            _isProcessing.value = false
            _resultChannel.send(summary)
        }
    }
}
