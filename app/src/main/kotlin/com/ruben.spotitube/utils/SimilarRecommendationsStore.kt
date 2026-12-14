/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.utils

import android.content.Context
import com.ruben.spotitube.db.entities.SavedArtistEntity
import com.ruben.spotitube.innertube.models.AlbumItem
import com.ruben.spotitube.innertube.models.AlbumType
import com.ruben.spotitube.models.SimilarRecommendation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

@Serializable
data class SimilarArtistRefDto(
    val name: String,
    val id: String?,
)

@Serializable
data class SimilarAlbumItemDto(
    val browseId: String,
    val playlistId: String,
    val id: String,
    val title: String,
    val artists: List<SimilarArtistRefDto>?,
    val year: Int?,
    val thumbnail: String,
    val explicit: Boolean,
    val typeName: String?,
    val monthIndex: Int? = null,
)

@Serializable
data class SimilarRecommendationDto(
    val artistId: String,
    val artistName: String,
    val artistThumbnailUrl: String?,
    val artistChannelId: String?,
    val items: List<SimilarAlbumItemDto>,
)

@Serializable
data class SimilarRecommendationsCacheFile(
    val builtAt: Long,
    val recommendations: List<SimilarRecommendationDto>,
)

object SimilarRecommendationsStore {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()

    private fun getTargetFile(context: Context): File = File(context.filesDir, "similar_recommendations.json")
    private fun getTmpFile(context: Context): File = File(context.filesDir, "similar_recommendations.json.tmp")

    private fun loadInternal(context: Context): SimilarRecommendationsCacheFile? {
        return runCatching {
            val file = getTargetFile(context)
            if (!file.exists()) return null
            val content = file.readText()
            json.decodeFromString<SimilarRecommendationsCacheFile>(content)
        }.getOrNull()
    }

    suspend fun load(context: Context): SimilarRecommendationsCacheFile? = withContext(Dispatchers.IO) {
        mutex.withLock {
            loadInternal(context)
        }
    }

    suspend fun save(context: Context, recommendations: List<SimilarRecommendation>) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val cappedRecs = recommendations.take(10)
            val dtos = cappedRecs.map { rec ->
                val artistEntity = (rec.title as? com.ruben.spotitube.db.entities.Artist)?.artist
                val artistId = rec.title.id
                val artistName = rec.title.title
                val artistThumbnailUrl = rec.title.thumbnailUrl
                val artistChannelId = artistEntity?.channelId

                val albumDtos = rec.items.filterIsInstance<AlbumItem>().take(4).map { album ->
                    SimilarAlbumItemDto(
                        browseId = album.browseId,
                        playlistId = album.playlistId,
                        id = album.id,
                        title = album.title,
                        artists = album.artists?.map { SimilarArtistRefDto(it.name, it.id) },
                        year = album.year,
                        thumbnail = album.thumbnail,
                        explicit = album.explicit,
                        typeName = album.type?.name,
                        monthIndex = album.monthIndex,
                    )
                }

                SimilarRecommendationDto(
                    artistId = artistId,
                    artistName = artistName,
                    artistThumbnailUrl = artistThumbnailUrl,
                    artistChannelId = artistChannelId,
                    items = albumDtos,
                )
            }

            val cacheFile = SimilarRecommendationsCacheFile(
                builtAt = System.currentTimeMillis(),
                recommendations = dtos,
            )
            writeCacheFile(context, cacheFile)
        }
    }

    suspend fun clear(context: Context) = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                val file = getTargetFile(context)
                if (file.exists()) {
                    file.delete()
                }
            }
        }
    }

    private fun writeCacheFile(context: Context, cacheFile: SimilarRecommendationsCacheFile) {
        runCatching {
            val targetFile = getTargetFile(context)
            val tmpFile = getTmpFile(context)

            val content = json.encodeToString(cacheFile)
            tmpFile.writeText(content)

            try {
                Files.move(
                    tmpFile.toPath(),
                    targetFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: Exception) {
                if (!tmpFile.renameTo(targetFile)) {
                    Files.move(tmpFile.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }
            }
        }
    }

    fun dtoToRecommendations(cacheFile: SimilarRecommendationsCacheFile): List<SimilarRecommendation> {
        return cacheFile.recommendations.map { dto ->
            val savedArtist = SavedArtistEntity(
                id = dto.artistId,
                name = dto.artistName,
                thumbnailUrl = dto.artistThumbnailUrl,
                channelId = dto.artistChannelId,
            )
            val artistTitle = savedArtist.toArtist()

            val albumItems = dto.items.map { itemDto ->
                AlbumItem(
                    browseId = itemDto.browseId,
                    playlistId = itemDto.playlistId,
                    id = itemDto.id,
                    title = itemDto.title,
                    artists = itemDto.artists?.map { com.ruben.spotitube.innertube.models.Artist(it.name, it.id) },
                    year = itemDto.year,
                    thumbnail = itemDto.thumbnail,
                    explicit = itemDto.explicit,
                    type = itemDto.typeName?.let { name ->
                        runCatching { AlbumType.valueOf(name) }.getOrNull()
                    },
                    monthIndex = itemDto.monthIndex,
                )
            }

            SimilarRecommendation(
                title = artistTitle,
                items = albumItems,
            )
        }
    }
}
