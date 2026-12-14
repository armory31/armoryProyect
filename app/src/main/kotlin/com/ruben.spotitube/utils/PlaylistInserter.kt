/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.utils

import timber.log.Timber
import android.content.Context
import com.ruben.spotitube.App
import com.ruben.spotitube.R
import com.ruben.spotitube.db.MusicDatabase
import com.ruben.spotitube.db.entities.PlaylistSongItem
import com.ruben.spotitube.innertube.YouTube
import com.ruben.spotitube.viewmodels.AddSongsResultSummary
import com.ruben.spotitube.viewmodels.FullContainerInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.firstOrNull

object PlaylistInserter {

    suspend fun insert(
        database: MusicDatabase,
        playlistId: String,
        songs: List<PlaylistSongItem>,
        containers: List<FullContainerInfo>,
        onProgress: (String) -> Unit = {}
    ): AddSongsResultSummary {
        var insertedCount = 0
        var omittedCount = 0
        var youtubeFailedCount = 0
        val failedCollections = mutableListOf<String>()
        val allFetchedSongs = LinkedHashMap<String, PlaylistSongItem>()

        try {
            // 1. Fetch full containers
            containers.forEachIndexed { index, container ->
                onProgress(
                    App.instance.resources.getString(
                        R.string.progress_loading_container,
                        index + 1,
                        containers.size,
                        container.title
                    )
                )
                val result = CollectionSongsLoader.fetchCollectionSongs(database, container.type, container.id)
                result.fold(
                    onSuccess = { items ->
                        items.forEach { song ->
                            allFetchedSongs[song.id] = song
                        }
                    },
                    onFailure = {
                        failedCollections.add(container.title)
                    }
                )
            }

            // 2. Merge individually selected songs
            songs.forEach { song ->
                allFetchedSongs[song.id] = song
            }

            val candidates = allFetchedSongs.values.toList()
            if (candidates.isEmpty()) {
                return AddSongsResultSummary(0, 0, 0, failedCollections, isError = true)
            }

            // 3. Pre-filter existing songs in target playlist
            onProgress(App.instance.resources.getString(R.string.progress_checking_duplicates))
            val existingSongItems = database.playlistSongItems(playlistId).firstOrNull().orEmpty()
            val existingIds = existingSongItems.map { it.id }.toSet()

            val itemsToInsert = candidates.filter { it.id !in existingIds }
            omittedCount = candidates.size - itemsToInsert.size

            if (itemsToInsert.isEmpty()) {
                return AddSongsResultSummary(
                    insertedCount = 0,
                    omittedCount = omittedCount,
                    youtubeFailedCount = 0,
                    failedCollections = failedCollections,
                    isError = failedCollections.isNotEmpty()
                )
            }

            // 4. Single DAO insertion
            onProgress(App.instance.resources.getString(R.string.progress_inserting_songs, itemsToInsert.size))
            database.addSongsToPlaylist(playlistId, itemsToInsert)
            insertedCount = itemsToInsert.size

            // 5. YouTube Sync
            val targetPlaylist = database.getSavedPlaylist(playlistId)
            val browseId = targetPlaylist?.browseId

            if (!browseId.isNullOrBlank()) {
                onProgress(App.instance.resources.getString(R.string.progress_syncing_youtube))
                val youtubeCandidates = itemsToInsert.filter { !it.id.startsWith("CSV_") }
                youtubeCandidates.forEachIndexed { idx, item ->
                    onProgress(
                        App.instance.resources.getString(
                            R.string.progress_uploading_youtube,
                            idx + 1,
                            youtubeCandidates.size
                        )
                    )
                    val addResult = YouTube.addToPlaylist(browseId, item.id)
                    if (addResult.isFailure) {
                        youtubeFailedCount++
                    }
                }
            }

            return AddSongsResultSummary(
                insertedCount = insertedCount,
                omittedCount = omittedCount,
                youtubeFailedCount = youtubeFailedCount,
                failedCollections = failedCollections,
                isError = false
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Timber.e(e, "Error inserting songs into playlist")
            return AddSongsResultSummary(
                insertedCount = insertedCount,
                omittedCount = omittedCount,
                youtubeFailedCount = youtubeFailedCount,
                failedCollections = failedCollections,
                isError = true
            )
        }
    }

    fun addSongsSummaryMessage(context: Context, summary: AddSongsResultSummary): String {
        val parts = mutableListOf<String>()
        if (summary.insertedCount > 0) {
            parts.add(context.resources.getQuantityString(R.plurals.n_songs_inserted, summary.insertedCount, summary.insertedCount))
        } else if (summary.isError) {
            parts.add(context.resources.getString(R.string.add_songs_error_occurred))
        }

        if (summary.omittedCount > 0) {
            parts.add(context.resources.getQuantityString(R.plurals.n_songs_omitted, summary.omittedCount, summary.omittedCount))
        }
        if (summary.youtubeFailedCount > 0) {
            parts.add(context.resources.getQuantityString(R.plurals.n_songs_yt_failed, summary.youtubeFailedCount, summary.youtubeFailedCount))
        }
        if (summary.failedCollections.isNotEmpty()) {
            parts.add(context.resources.getString(R.string.add_songs_summary_failed_collections, summary.failedCollections.joinToString()))
        }

        return parts.joinToString(" ")
    }

    fun shouldStayOpen(summary: AddSongsResultSummary): Boolean {
        return summary.insertedCount == 0 && (summary.isError || summary.failedCollections.isNotEmpty())
    }
}
