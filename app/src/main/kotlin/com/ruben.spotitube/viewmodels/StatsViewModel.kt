/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruben.spotitube.constants.statToPeriod
import com.ruben.spotitube.db.MusicDatabase
import com.ruben.spotitube.db.entities.Album
import com.ruben.spotitube.db.entities.Artist
import com.ruben.spotitube.db.entities.SavedAlbumEntity
import com.ruben.spotitube.db.entities.SavedArtistEntity
import com.ruben.spotitube.db.entities.SongWithStats
import com.ruben.spotitube.models.toSong
import com.ruben.spotitube.sync.LibrarySummary
import com.ruben.spotitube.ui.screens.OptionStats
import com.ruben.spotitube.utils.SongMetadataLoader
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDateTime
import java.time.ZoneOffset
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatsViewModel
@Inject
constructor(
    val database: MusicDatabase,
) : ViewModel() {
    val librarySummary = database.getLibrarySummary()
        .stateIn(viewModelScope, SharingStarted.Lazily, LibrarySummary())

    val selectedOption = MutableStateFlow(OptionStats.CONTINUOUS)
    val indexChips = MutableStateFlow(0)

    val mostPlayedSongsStats =
        combine(
            selectedOption,
            indexChips,
        ) { first, second -> Pair(first, second) }
            .flatMapLatest { (selection, t) ->
                val fromTime = statToPeriod(selection, t)
                val toTime = if (selection == OptionStats.CONTINUOUS || t == 0) {
                    LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli()
                } else {
                    statToPeriod(selection, t - 1)
                }
                database.mostPlayedSongsStats(
                    fromTimeStamp = fromTime,
                    limit = 20,
                    toTimeStamp = toTime,
                )
            }.mapLatest { rows ->
                val meta = SongMetadataLoader.resolve(rows.map { it.id })
                rows.map { row ->
                    val songItem = meta[row.id]
                    SongWithStats(
                        id = row.id,
                        title = songItem?.title ?: "ID: ${row.id}",
                        thumbnailUrl = songItem?.thumbnail ?: "",
                        songCountListened = row.songCountListened,
                        timeListened = row.timeListened,
                        songItem = songItem,
                    )
                }
            }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val mostPlayedSongs =
        mostPlayedSongsStats
            .map { list -> list.mapNotNull { it.songItem?.toSong() } }
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val mostPlayedArtists =
        combine(
            selectedOption,
            indexChips,
        ) { first, second -> Pair(first, second) }
            .flatMapLatest { (selection, t) ->
                val fromTime = statToPeriod(selection, t)
                val toTime = if (selection == OptionStats.CONTINUOUS || t == 0) {
                    LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli()
                } else {
                    statToPeriod(selection, t - 1)
                }
                database.mostPlayedSongsStats(
                    fromTimeStamp = fromTime,
                    limit = 200,
                    toTimeStamp = toTime,
                )
            }.mapLatest { rows ->
                val songMap = SongMetadataLoader.resolve(rows.map { it.id })
                val artistCounts = mutableMapOf<String, Pair<Int, Long>>()
                rows.forEach { row ->
                    val songItem = songMap[row.id] ?: return@forEach
                    val artistId = songItem.artists.firstOrNull()?.id?.takeIf { it.isNotBlank() } ?: return@forEach
                    val current = artistCounts[artistId] ?: Pair(0, 0L)
                    artistCounts[artistId] = Pair(current.first + row.songCountListened, current.second + (row.timeListened ?: 0L))
                }
                val artistIds = artistCounts.keys.toList()
                val artistMetaMap = SongMetadataLoader.resolveArtists(artistIds)
                artistCounts.mapNotNull { (artistId, stats) ->
                    val meta = artistMetaMap[artistId]
                    val sampleSong = songMap.values.firstOrNull { it.artists.firstOrNull()?.id == artistId }
                    val name = meta?.name ?: sampleSong?.artists?.firstOrNull()?.name ?: artistId
                    val thumb = meta?.thumbnailUrl ?: sampleSong?.thumbnail
                    Artist(
                        artist = SavedArtistEntity(
                            id = artistId,
                            name = name,
                            thumbnailUrl = thumb,
                        ),
                        songCount = stats.first,
                        timeListened = (stats.second / 1000L).toInt(),
                    )
                }.filter { it.artist.isYouTubeArtist }.sortedByDescending { it.songCount }
            }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val mostPlayedAlbums =
        combine(
            selectedOption,
            indexChips,
        ) { first, second -> Pair(first, second) }
            .flatMapLatest { (selection, t) ->
                val fromTime = statToPeriod(selection, t)
                val toTime = if (selection == OptionStats.CONTINUOUS || t == 0) {
                    LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli()
                } else {
                    statToPeriod(selection, t - 1)
                }
                database.mostPlayedSongsStats(
                    fromTimeStamp = fromTime,
                    limit = 200,
                    toTimeStamp = toTime,
                )
            }.mapLatest { rows ->
                val songMap = SongMetadataLoader.resolve(rows.map { it.id })
                val albumCounts = mutableMapOf<String, Pair<Int, Long>>()
                rows.forEach { row ->
                    val songItem = songMap[row.id] ?: return@forEach
                    val albumId = songItem.album?.id?.takeIf { it.isNotBlank() } ?: return@forEach
                    val current = albumCounts[albumId] ?: Pair(0, 0L)
                    albumCounts[albumId] = Pair(current.first + row.songCountListened, current.second + (row.timeListened ?: 0L))
                }
                val albumIds = albumCounts.keys.toList()
                val albumMetaMap = SongMetadataLoader.resolveAlbums(albumIds)
                albumCounts.mapNotNull { (albumId, stats) ->
                    val meta = albumMetaMap[albumId]
                    val sampleSong = songMap.values.firstOrNull { it.album?.id == albumId }
                    val title = meta?.title ?: sampleSong?.album?.name ?: albumId
                    val thumb = meta?.thumbnailUrl ?: sampleSong?.thumbnail
                    val artistId = sampleSong?.artists?.firstOrNull()?.id
                    val artistName = meta?.artistName ?: sampleSong?.artists?.firstOrNull()?.name
                    Album(
                        album = SavedAlbumEntity(
                            id = albumId,
                            title = title,
                            artistId = artistId,
                            artistName = artistName,
                            thumbnailUrl = thumb,
                        ),
                        artists = listOfNotNull(
                            artistId?.let { SavedArtistEntity(id = it, name = artistName ?: "") }
                        ),
                        songCountListened = stats.first,
                        timeListened = stats.second,
                    )
                }.sortedByDescending { it.songCountListened ?: 0 }
            }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val firstEvent =
        database
            .firstEvent()
            .stateIn(viewModelScope, SharingStarted.Lazily, null)
}
