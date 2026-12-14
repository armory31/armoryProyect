/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.utils

import com.ruben.spotitube.db.MusicDatabase
import com.ruben.spotitube.db.entities.PlaylistSongItem
import com.ruben.spotitube.innertube.YouTube
import com.ruben.spotitube.innertube.models.SongItem
import com.ruben.spotitube.innertube.utils.completed
import com.ruben.spotitube.ui.utils.resize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.firstOrNull

enum class CollectionType {
    ONLINE_PLAYLIST,
    ONLINE_ALBUM,
    SAVED_PLAYLIST,
    SAVED_ALBUM
}

object CollectionSongsLoader {

    fun SongItem.toPlaylistSongItem(
        fallbackAlbumId: String? = null,
        fallbackAlbumName: String? = null,
    ): PlaylistSongItem {
        return PlaylistSongItem(
            id = id,
            title = title,
            artistName = artists.joinToString(", ") { it.name }.ifEmpty { null },
            thumbnailUrl = thumbnail.resize(544, 544),
            duration = duration ?: -1,
            albumId = album?.id ?: fallbackAlbumId,
            albumName = album?.name ?: fallbackAlbumName,
            explicit = explicit,
            setVideoId = null
        )
    }

    suspend fun fetchCollectionSongs(
        database: MusicDatabase,
        type: CollectionType,
        id: String
    ): Result<List<PlaylistSongItem>> {
        return try {
            val items = when (type) {
                CollectionType.ONLINE_PLAYLIST -> {
                    val playlistPage = YouTube.playlist(id).completed().getOrThrow()
                    playlistPage.songs.map { it.toPlaylistSongItem() }
                }
                CollectionType.ONLINE_ALBUM, CollectionType.SAVED_ALBUM -> {
                    val albumPage = YouTube.album(id).getOrThrow()
                    val albumId = albumPage.album.id
                    val albumTitle = albumPage.album.title
                    albumPage.songs.map { it.toPlaylistSongItem(fallbackAlbumId = albumId, fallbackAlbumName = albumTitle) }
                }
                CollectionType.SAVED_PLAYLIST -> {
                    val localSongs = database.playlistSongItems(id).firstOrNull().orEmpty()
                    if (localSongs.isNotEmpty()) {
                        localSongs.map { it.copy(setVideoId = null) }
                    } else {
                        val savedPlaylist = database.getSavedPlaylist(id)
                        val browseId = savedPlaylist?.browseId
                        if (!browseId.isNullOrBlank()) {
                            val playlistPage = YouTube.playlist(browseId).completed().getOrThrow()
                            playlistPage.songs.map { it.toPlaylistSongItem() }
                        } else {
                            emptyList()
                        }
                    }
                }
            }
            Result.success(items)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(e)
        }
    }
}
