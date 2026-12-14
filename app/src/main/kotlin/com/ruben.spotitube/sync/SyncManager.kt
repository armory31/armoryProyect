package com.ruben.spotitube.sync

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.ruben.spotitube.constants.AccountAvatarUriKey
import com.ruben.spotitube.constants.AccountNameKey
import com.ruben.spotitube.constants.InitialRestorePendingKey
import com.ruben.spotitube.constants.TogetherCustomAvatarUriKey
import com.ruben.spotitube.constants.TogetherDisplayNameKey
import com.ruben.spotitube.db.MusicDatabase
import com.ruben.spotitube.db.entities.PlaylistEntity
import com.ruben.spotitube.db.entities.SavedAlbumEntity
import com.ruben.spotitube.db.entities.SavedArtistEntity
import com.ruben.spotitube.db.entities.SavedPlaylistEntity
import com.ruben.spotitube.db.entities.SavedSongEntity
import com.ruben.spotitube.innertube.YouTube
import com.ruben.spotitube.sync.worker.SyncWorker
import com.ruben.spotitube.utils.SongItemMemoryCache
import com.ruben.spotitube.utils.dataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import timber.log.Timber
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncManager @Inject constructor(
    private val database: MusicDatabase,
    private val authManager: ArmoryAuthManager,
    @ApplicationContext private val context: Context,
) {
    @Volatile var profilePushFailed: Boolean = false

    private var _db: FirebaseFirestore? = null
    private suspend fun getFirestore(): FirebaseFirestore = withContext(Dispatchers.IO) {
        _db ?: FirebaseFirestore.getInstance().also { _db = it }
    }

    fun setupSyncWorker(ctx: Context = context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncWorkRequest = PeriodicWorkRequestBuilder<SyncWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
            "SyncWorker",
            ExistingPeriodicWorkPolicy.KEEP,
            syncWorkRequest,
        )
    }

    fun schedulePeriodicSync(ctx: Context = context) {
        setupSyncWorker(ctx)
    }

    suspend fun syncLibrary() = withContext(Dispatchers.IO) {
        try {
            Timber.i("SyncManager: Background backup started (Cloud is backup only)")
            pushPayloadToCloud()
        } catch (e: Exception) {
            if (e !is CancellationException) {
                Timber.e(e, "SyncManager: Critical error in background backup")
            }
        }
    }



    private fun avatarFileFromUri(uriStr: String): File? {
        if (uriStr.isBlank()) return null
        val path = runCatching { android.net.Uri.parse(uriStr).path }.getOrNull() ?: return null
        val file = File(path)
        return if (file.exists()) file else null
    }

    private fun currentAvatarFile(): File? {
        return avatarFileFromUri(com.ruben.spotitube.utils.SessionManager(context).getAvatarUri())
    }

    private fun encodeProfilePhoto(avatarFile: File?, photoUrl: String?): String {
        val bitmap = avatarFile?.takeIf(File::exists)?.let {
            android.graphics.BitmapFactory.decodeFile(it.absolutePath)
        } ?: photoUrl?.takeIf { android.net.Uri.parse(it).scheme == "https" }?.let { url ->
            val connection = java.net.URL(url).openConnection().apply {
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            connection.getInputStream().use { input ->
                android.graphics.BitmapFactory.decodeStream(input)
            }
        } ?: return ""

        val scaledBitmap = if (bitmap.width > 256 || bitmap.height > 256) {
            val scale = minOf(256f / bitmap.width, 256f / bitmap.height)
            android.graphics.Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            ).also { if (it !== bitmap) bitmap.recycle() }
        } else {
            bitmap
        }

        return java.io.ByteArrayOutputStream().use { output ->
            scaledBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, output)
            if (scaledBitmap !== bitmap) scaledBitmap.recycle()
            android.util.Base64.encodeToString(output.toByteArray(), android.util.Base64.NO_WRAP)
        }
    }

    suspend fun pushPayloadToCloud(): Boolean = withContext(Dispatchers.IO) {
        profilePushFailed = false
        val isPendingAtStart = context.dataStore.data.first()[InitialRestorePendingKey] ?: false
        if (isPendingAtStart) {
            Timber.w("SyncManager: Cloud push cancelled because initial cloud restore is pending")
            return@withContext false
        }
        try {
            authManager.refreshSessionSilently()
            val firebaseAuth = authManager.getFirebaseAuth()
            val uid = authManager.currentUserUid.first() ?: firebaseAuth.currentUser?.uid
            if (uid.isNullOrBlank()) {
                Timber.w("SyncManager: Cannot push payload, UID is null or unauthenticated")
                return@withContext false
            }

            val db = getFirestore()
            val session = com.ruben.spotitube.utils.SessionManager(context)
            val prefs = context.dataStore.data.first()
            val name = listOfNotNull(
                session.getNombre(),
                prefs[AccountNameKey],
                firebaseAuth.currentUser?.displayName,
                firebaseAuth.currentUser?.email?.substringBefore("@")
            ).firstOrNull { it.isNotBlank() && it != "Usuario" }.orEmpty()

            val photoBase64 = encodeProfilePhoto(
                currentAvatarFile(),
                firebaseAuth.currentUser?.photoUrl?.toString(),
            )

            val profileMap = mutableMapOf<String, Any>()
            if (name.isNotEmpty()) {
                profileMap["name"] = name
            }
            if (photoBase64.isNotEmpty()) {
                profileMap["photoBase64"] = photoBase64
            }

            val togetherAvatarFile = avatarFileFromUri(prefs[TogetherCustomAvatarUriKey].orEmpty())
            val togetherPhotoBase64 = if (togetherAvatarFile != null && togetherAvatarFile.exists()) {
                runCatching {
                    val bytes = togetherAvatarFile.readBytes()
                    android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                }.getOrDefault("")
            } else ""

            profileMap["togetherName"] = prefs[TogetherDisplayNameKey].orEmpty()
            profileMap["togetherPhotoBase64"] = togetherPhotoBase64

            val rawSavedSongs = database.allSavedSongs().first()
            val rawSavedArtists = database.allSavedArtists().first()
            val rawSavedAlbums = database.allSavedAlbums().first()
            val rawSavedPlaylists = database.allSavedPlaylists().first()

            val rawSavedSongsCount = rawSavedSongs.size
            val rawSavedArtistsCount = rawSavedArtists.size
            val rawSavedAlbumsCount = rawSavedAlbums.size
            val rawSavedPlaylistsCount = rawSavedPlaylists.size

            val part1Ref = db.collection("users").document("${uid}_part1")
            if (rawSavedSongsCount == 0 && rawSavedArtistsCount == 0 &&
                rawSavedAlbumsCount == 0 && rawSavedPlaylistsCount == 0) {
                Timber.w("SyncManager: Room database is completely empty, skipping cloud push to prevent data loss")
                part1Ref.set(profileMap, SetOptions.merge()).await()
                return@withContext true
            }

        val previousTotalParts = runCatching { part1Ref.get().await().getLong("totalParts")?.toInt() }.getOrNull()

            val missingDurationSongIds = rawSavedSongs.filter { it.duration <= 0 }.map { it.id }
            val durationMap = mutableMapOf<String, Int>()

            if (missingDurationSongIds.isNotEmpty()) {
                missingDurationSongIds.chunked(50).forEach { chunk ->
                    try {
                        val refetchedList = YouTube.queue(chunk).getOrNull()
                        refetchedList?.forEach { songItem ->
                            val d = songItem.duration ?: 0
                            if (d > 0) {
                                durationMap[songItem.id] = d
                            }
                        }
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                }
            }
            }

            val savedSongs = rawSavedSongs.map { s ->
                val duration = if (s.duration <= 0) (durationMap[s.id] ?: s.duration) else s.duration

                val needsSongWithArtists = s.artistId == null ||
                        s.artistName == null ||
                        s.artistName.isBlank() ||
                        s.artistName.toLongOrNull() != null ||
                        s.artistName.toIntOrNull() != null

                val songWithArtists = if (needsSongWithArtists) database.getSongById(s.id) else null
            val artist = songWithArtists?.artists?.firstOrNull()
            val rawName = s.artistName ?: artist?.name ?: ""
            val cleanArtistName = if (rawName.toLongOrNull() != null || rawName.toIntOrNull() != null) (artist?.name ?: "") else rawName
            FavoriteSongDto(
                videoId = s.id,
                title = s.title,
                artistId = s.artistId ?: artist?.id ?: "",
                artistName = cleanArtistName,
                thumbnailUrl = s.thumbnailUrl,
                albumId = s.albumId,
                albumName = s.albumName,
                duration = maxOf(0L, duration.toLong()),
                savedAt = s.savedAt.toEpochSecond(ZoneOffset.UTC),
            )
        }
            val savedArtists = rawSavedArtists.map { a ->
            FavoriteArtistDto(
                id = a.id,
                name = a.name,
                thumbnailUrl = a.thumbnailUrl,
                channelId = a.channelId,
                savedAt = a.savedAt.toEpochSecond(ZoneOffset.UTC),
            )
        }
        val savedAlbums = rawSavedAlbums.map { al ->
            FavoriteAlbumDto(
                id = al.id,
                title = al.title,
                artistId = al.artistId ?: "",
                artistName = al.artistName ?: "",
                thumbnailUrl = al.thumbnailUrl,
                songCount = al.songCount,
                duration = al.duration,
                savedAt = al.savedAt.toEpochSecond(ZoneOffset.UTC),
            )
        }

        val savedPlaylists = rawSavedPlaylists.map { p ->
            val songs = p.songs.mapIndexed { index, item ->
                PlaylistSongDto(
                    id = item.id,
                    title = item.title,
                    artistName = item.artistName ?: "Unknown",
                    thumbnailUrl = item.thumbnailUrl,
                    duration = item.duration,
                    albumId = item.albumId,
                    albumName = item.albumName,
                    explicit = item.explicit,
                    setVideoId = item.setVideoId,
                    position = index,
                )
            }
            PlaylistDto(
                id = p.id,
                name = p.name,
                browseId = p.browseId,
                isEditable = p.isEditable,
                thumbnailUrl = p.thumbnailUrl,
                createdAt = p.createdAt.toString(),
                songs = songs,
            )
        }

        val songsList = savedSongs.map {
            val cleanName = if (it.artistName.toLongOrNull() != null || it.artistName.toIntOrNull() != null) "" else it.artistName
            mapOf("videoId" to it.videoId, "title" to it.title, "artistId" to it.artistId, "artistName" to cleanName, "thumbnailUrl" to (it.thumbnailUrl ?: ""), "albumId" to (it.albumId ?: ""), "albumName" to (it.albumName ?: ""), "duration" to it.duration, "savedAt" to it.savedAt)
        }
        val albumsList = savedAlbums.map { mapOf("id" to it.id, "title" to it.title, "artistId" to it.artistId, "artistName" to it.artistName, "thumbnailUrl" to (it.thumbnailUrl ?: ""), "songCount" to it.songCount, "duration" to it.duration, "savedAt" to it.savedAt) }
        val artistsList = savedArtists.map { mapOf("id" to it.id, "name" to it.name, "thumbnailUrl" to (it.thumbnailUrl ?: ""), "channelId" to (it.channelId ?: ""), "savedAt" to it.savedAt) }
        val playlistsList = savedPlaylists.map { p ->
            mapOf(
                "id" to p.id,
                "name" to p.name,
                "browseId" to (p.browseId ?: ""),
                "isEditable" to p.isEditable,
                "thumbnailUrl" to (p.thumbnailUrl ?: ""),
                "createdAt" to (p.createdAt ?: ""),
                "songs" to p.songs.map { mapOf("id" to it.id, "title" to it.title, "artistName" to (it.artistName ?: ""), "thumbnailUrl" to (it.thumbnailUrl ?: ""), "duration" to it.duration, "albumId" to (it.albumId ?: ""), "albumName" to (it.albumName ?: ""), "explicit" to it.explicit, "setVideoId" to (it.setVideoId ?: ""), "position" to it.position) },
            )
        }

        fun estimateEntrySize(entry: Map<String, Any?>): Int {
            var sz = 50
            for ((k, v) in entry) {
                sz += k.length + (v?.toString()?.length ?: 0) + 10
            }
            return sz
        }

        val MAX_PART_BYTES = 600_000
        val parts = mutableListOf<MutableMap<String, Any>>()

        fun createEmptyPart(): MutableMap<String, Any> {
            return mutableMapOf(
                "savedsong" to mutableListOf<Map<String, Any?>>(),
                "savedalbum" to mutableListOf<Map<String, Any?>>(),
                "savedartist" to mutableListOf<Map<String, Any?>>(),
                "savedplaylist" to mutableListOf<Map<String, Any?>>(),
            )
        }

        var currentPart = createEmptyPart()
        var currentPartBytes = 0

        fun addEntry(listKey: String, entry: Map<String, Any?>) {
            val entryBytes = estimateEntrySize(entry)
            if (currentPartBytes + entryBytes > MAX_PART_BYTES && currentPartBytes > 0) {
                parts.add(currentPart)
                currentPart = createEmptyPart()
                currentPartBytes = 0
            }
            @Suppress("UNCHECKED_CAST")
            (currentPart[listKey] as MutableList<Map<String, Any?>>).add(entry)
            currentPartBytes += entryBytes
        }

        songsList.forEach { addEntry("savedsong", it) }
        albumsList.forEach { addEntry("savedalbum", it) }
        artistsList.forEach { addEntry("savedartist", it) }
        playlistsList.forEach { addEntry("savedplaylist", it) }

        parts.add(currentPart)

        val totalParts = parts.size
        val lastSync = System.currentTimeMillis()

        parts.forEach { part ->
            part["lastSync"] = lastSync
            part["totalParts"] = totalParts
        }
        parts[0].putAll(profileMap)

        val isPendingBeforeWrite = context.dataStore.data.first()[InitialRestorePendingKey] ?: false
        if (isPendingBeforeWrite) {
            Timber.w("SyncManager: Cloud push cancelled before write block due to pending restore")
            return@withContext false
        }

        withContext(Dispatchers.IO + NonCancellable) {
                for (i in 2..totalParts) {
                    db.collection("users").document("${uid}_part$i").set(parts[i - 1]).await()
                }
                part1Ref.set(parts[0], SetOptions.merge()).await()

                if (previousTotalParts != null && previousTotalParts > totalParts) {
                    for (k in (totalParts + 1)..previousTotalParts) {
                        runCatching { db.collection("users").document("${uid}_part$k").delete().await() }
                    }
                }
            }
            Timber.i("SyncManager: Cloud push completed in $totalParts part(s)")
            true
        } catch (e: Exception) {
            Timber.w(e, "SyncManager: Cloud push failed")
            false
        }
    }



    private fun jsonToPayload(jsonStr: String): SavedAndHistoryPayloadDto {
        val root = JSONObject(jsonStr)

        val savedSongs = mutableListOf<FavoriteSongDto>()
        val savedSongsArr = root.optJSONArray("savedsong") ?: root.optJSONArray("savedSongs") ?: root.optJSONArray("favorites")
        if (savedSongsArr != null) {
            for (i in 0 until savedSongsArr.length()) {
                val obj = savedSongsArr.getJSONObject(i)
                savedSongs.add(
                    FavoriteSongDto(
                        videoId = obj.optString("videoId"),
                        title = obj.optString("title"),
                        artistId = obj.optString("artistId"),
                        artistName = obj.optString("artistName"),
                        thumbnailUrl = obj.optString("thumbnailUrl").ifEmpty { null },
                        albumId = obj.optString("albumId").ifEmpty { null },
                        albumName = obj.optString("albumName").ifEmpty { null },
                        duration = obj.optLong("duration"),
                        savedAt = obj.optLong("savedAt"),
                    ),
                )
            }
        }

        val savedArtists = mutableListOf<FavoriteArtistDto>()
        val savedArtistsArr = root.optJSONArray("savedartist") ?: root.optJSONArray("savedArtists") ?: root.optJSONArray("artists")
        if (savedArtistsArr != null) {
            for (i in 0 until savedArtistsArr.length()) {
                val obj = savedArtistsArr.getJSONObject(i)
                savedArtists.add(
                    FavoriteArtistDto(
                        id = obj.optString("id"),
                        name = obj.optString("name"),
                        thumbnailUrl = obj.optString("thumbnailUrl").ifEmpty { null },
                        channelId = obj.optString("channelId").ifEmpty { null },
                        savedAt = obj.optLong("savedAt"),
                    ),
                )
            }
        }

        val savedAlbums = mutableListOf<FavoriteAlbumDto>()
        val savedAlbumsArr = root.optJSONArray("savedalbum") ?: root.optJSONArray("savedAlbums") ?: root.optJSONArray("albums")
        if (savedAlbumsArr != null) {
            for (i in 0 until savedAlbumsArr.length()) {
                val obj = savedAlbumsArr.getJSONObject(i)
                savedAlbums.add(
                    FavoriteAlbumDto(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        artistId = obj.optString("artistId"),
                        artistName = obj.optString("artistName"),
                        thumbnailUrl = obj.optString("thumbnailUrl").ifEmpty { null },
                        songCount = obj.optInt("songCount"),
                        duration = obj.optInt("duration"),
                        savedAt = obj.optLong("savedAt"),
                    ),
                )
            }
        }

        val savedPlaylists = mutableListOf<PlaylistDto>()
        val savedPlaylistsArr = root.optJSONArray("savedplaylist") ?: root.optJSONArray("savedPlaylists") ?: root.optJSONArray("playlists")
        if (savedPlaylistsArr != null) {
            for (i in 0 until savedPlaylistsArr.length()) {
                val obj = savedPlaylistsArr.getJSONObject(i)
                val songsList = mutableListOf<PlaylistSongDto>()
                val songsArr = obj.optJSONArray("songs")
                if (songsArr != null) {
                    for (j in 0 until songsArr.length()) {
                        val sObj = songsArr.getJSONObject(j)
                        songsList.add(
                            PlaylistSongDto(
                                id = sObj.optString("id"),
                                title = sObj.optString("title"),
                                artistName = sObj.optString("artistName").ifEmpty { null },
                                thumbnailUrl = sObj.optString("thumbnailUrl").ifEmpty { null },
                                duration = sObj.optInt("duration", -1),
                                albumId = sObj.optString("albumId").ifEmpty { null },
                                albumName = sObj.optString("albumName").ifEmpty { null },
                                explicit = sObj.optBoolean("explicit", false),
                                setVideoId = sObj.optString("setVideoId").ifEmpty { null },
                                position = sObj.optInt("position"),
                            ),
                        )
                    }
                }
                savedPlaylists.add(
                    PlaylistDto(
                        id = obj.optString("id"),
                        name = obj.optString("name"),
                        browseId = obj.optString("browseId").ifEmpty { null },
                        isEditable = obj.optBoolean("isEditable"),
                        thumbnailUrl = obj.optString("thumbnailUrl").ifEmpty { null },
                        createdAt = obj.optString("createdAt").ifEmpty { null },
                        songs = songsList,
                    ),
                )
            }
        }

        return SavedAndHistoryPayloadDto(
            savedSongs = savedSongs,
            savedArtists = savedArtists,
            savedAlbums = savedAlbums,
            savedPlaylists = savedPlaylists,
        )
    }

    @Suppress("UNUSED_PARAMETER")
    suspend fun pushLibraryToCloud(isMigration: Boolean = false) = withContext(Dispatchers.IO) {
        pushPayloadToCloud()
    }



    private suspend fun getDocOrHandleFirestoreError(docRef: DocumentReference): DocumentSnapshot {
        try {
            return docRef.get(Source.SERVER).await()
        } catch (e: FirebaseFirestoreException) {
            Timber.e(
                e,
                "Firestore operation failed code=${e.code} msg=${e.message} path=${docRef.path}"
            )
            when (e.code) {
                FirebaseFirestoreException.Code.UNAUTHENTICATED -> {
                    throw SessionExpiredException("Sesión caducada en Firebase.", e)
                }
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    throw CloudAccessException("Firebase denegó el acceso (PERMISSION_DENIED): ${e.message}", e)
                }
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> {
                    throw CloudAccessException("No se pudo conectar con la nube.", e)
                }
                else -> {
                    throw CloudAccessException("Error de Firebase (${e.code}): ${e.message}", e)
                }
            }
        }
    }

    suspend fun getUserLibrary(): UserLibraryDto = withContext(Dispatchers.IO) {
        authManager.refreshSessionSilently()
        val firebaseAuth = authManager.getFirebaseAuth()
        val uid = authManager.currentUserUid.first() ?: firebaseAuth.currentUser?.uid

        if (uid.isNullOrBlank()) {
            throw SessionExpiredException()
        }

        val db = getFirestore()
        val part1Ref = db.collection("users").document("${uid}_part1")
        val part1Doc = getDocOrHandleFirestoreError(part1Ref)

        if (!part1Doc.exists()) throw NoBackupFoundException()

        val chunkData = part1Doc.getString("chunkData")
        val jsonString = if (!chunkData.isNullOrBlank()) {
            val stringBuilder = StringBuilder(chunkData)
            val totalParts = part1Doc.getLong("totalParts")?.toInt() ?: 1
            for (i in 2..totalParts) {
                val partRef = db.collection("users").document("${uid}_part$i")
                val partDoc = getDocOrHandleFirestoreError(partRef)
                stringBuilder.append(partDoc.getString("chunkData") ?: "")
            }
            stringBuilder.toString()
        } else {
            val totalParts = part1Doc.getLong("totalParts")?.toInt() ?: 1
            val combinedMap = mutableMapOf<String, Any?>()
            val listKeys = listOf("savedsong", "savedalbum", "savedartist", "savedplaylist")

            for (key in listKeys) {
                combinedMap[key] = mutableListOf<Any?>()
            }

            for (i in 1..totalParts) {
                val doc = if (i == 1) part1Doc else {
                    val docRef = db.collection("users").document("${uid}_part$i")
                    getDocOrHandleFirestoreError(docRef)
                }
                val data = doc.data ?: continue
                for (key in listKeys) {
                    val partList = data[key] as? List<*>
                    if (!partList.isNullOrEmpty()) {
                        @Suppress("UNCHECKED_CAST")
                        (combinedMap[key] as MutableList<Any?>).addAll(partList)
                    }
                }
                if (data.containsKey("lastSync")) combinedMap["lastSync"] = data["lastSync"]
                if (data.containsKey("totalParts")) combinedMap["totalParts"] = data["totalParts"]
            }

            JSONObject(combinedMap as Map<*, *>).toString()
        }

        if (jsonString.isBlank()) throw NoBackupFoundException()

        val payload = jsonToPayload(jsonString)
        UserLibraryDto(
            favorites = payload.savedSongs,
            albums = payload.savedAlbums,
            artists = payload.savedArtists,
            playlists = payload.savedPlaylists,
            metadata = payload.metadata,
        )
    }

    suspend fun applyLibraryToLocal(library: UserLibraryDto) = withContext(Dispatchers.IO) {
        database.withTransaction {
            library.favorites.forEach { sDto ->
                val savedAtSec = if (sDto.savedAt > 1_000_000_000_000L) sDto.savedAt / 1000 else sDto.savedAt
                database.insertSavedSong(
                    SavedSongEntity(
                        id = sDto.videoId,
                        title = sDto.title,
                        artistId = sDto.artistId.ifEmpty { null },
                        artistName = sDto.artistName.ifEmpty { null },
                        duration = sDto.duration.toInt(),
                        thumbnailUrl = sDto.thumbnailUrl,
                        albumId = sDto.albumId,
                        albumName = sDto.albumName,
                        savedAt = LocalDateTime.ofEpochSecond(savedAtSec, 0, ZoneOffset.UTC),
                    )
                )
            }
            library.artists.forEach { aDto ->
                val savedAtSec = if (aDto.savedAt > 1_000_000_000_000L) aDto.savedAt / 1000 else aDto.savedAt
                database.insertSavedArtist(
                    SavedArtistEntity(
                        id = aDto.id,
                        name = aDto.name,
                        thumbnailUrl = aDto.thumbnailUrl,
                        channelId = aDto.channelId,
                        savedAt = LocalDateTime.ofEpochSecond(savedAtSec, 0, ZoneOffset.UTC),
                    )
                )
            }
            library.albums.forEach { alDto ->
                val savedAtSec = if (alDto.savedAt > 1_000_000_000_000L) alDto.savedAt / 1000 else alDto.savedAt
                database.insertSavedAlbum(
                    SavedAlbumEntity(
                        id = alDto.id,
                        title = alDto.title,
                        artistId = alDto.artistId.ifEmpty { null },
                        artistName = alDto.artistName.ifEmpty { null },
                        songCount = alDto.songCount,
                        duration = alDto.duration,
                        thumbnailUrl = alDto.thumbnailUrl,
                        savedAt = LocalDateTime.ofEpochSecond(savedAtSec, 0, ZoneOffset.UTC),
                    )
                )
            }
            library.playlists.forEach { pDto ->
                val songItems = pDto.songs.sortedBy { it.position }.map { sDto ->
                    com.ruben.spotitube.db.entities.PlaylistSongItem(
                        id = sDto.id,
                        title = sDto.title,
                        artistName = sDto.artistName?.ifEmpty { null },
                        thumbnailUrl = sDto.thumbnailUrl,
                        duration = sDto.duration,
                        albumId = sDto.albumId?.ifEmpty { null },
                        albumName = sDto.albumName?.ifEmpty { null },
                        explicit = sDto.explicit,
                        setVideoId = sDto.setVideoId?.ifEmpty { null },
                    )
                }
                val parsedCreatedAt = runCatching { LocalDateTime.parse(pDto.createdAt) }.getOrNull()
                database.insertSavedPlaylist(
                    SavedPlaylistEntity(
                        id = pDto.id,
                        name = pDto.name,
                        browseId = pDto.browseId,
                        isEditable = pDto.isEditable,
                        thumbnailUrl = pDto.thumbnailUrl,
                        songs = songItems,
                        createdAt = parsedCreatedAt ?: LocalDateTime.now(),
                    )
                )
            }
        }
    }

    suspend fun forceLogoutCleanup(ctx: Context = context) = withContext(Dispatchers.IO) {
        authManager.clearAccountInfo()
        com.ruben.spotitube.utils.SessionManager(ctx).logout()
        database.clearAllTables()
        SongItemMemoryCache.clear()
        com.ruben.spotitube.utils.SimilarRecommendationsStore.clear(ctx)
        context.filesDir.listFiles()?.filter { file ->
            (file.name.startsWith("avatar") || file.name.startsWith("together_avatar")) && file.name.endsWith(".jpg")
        }?.forEach { it.delete() }
        context.dataStore.edit {
            it.remove(AccountNameKey)
            it.remove(AccountAvatarUriKey)
            it.remove(TogetherDisplayNameKey)
            it.remove(TogetherCustomAvatarUriKey)
            it[InitialRestorePendingKey] = false
        }
    }

    suspend fun handleLogout(ctx: Context = context): LogoutResult = withContext(Dispatchers.IO) {
        try {
            val isRestorePending = context.dataStore.data.first()[InitialRestorePendingKey] ?: false
            if (isRestorePending) {
                Timber.w("SyncManager: Cannot logout automatically while initial restore is pending")
                return@withContext LogoutResult.RESTORE_PENDING
            }

            val pushSuccess = pushPayloadToCloud()
            if (!pushSuccess || profilePushFailed) return@withContext LogoutResult.PUSH_FAILED

            forceLogoutCleanup(ctx)
            LogoutResult.SUCCESS
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Timber.e(e, "SyncManager: Error in handleLogout")
            LogoutResult.PUSH_FAILED
        }
    }

    suspend fun restoreProfile() = withContext(Dispatchers.IO) {
        try {
            val firebaseAuth = authManager.getFirebaseAuth()
            val uid = authManager.currentUserUid.first() ?: firebaseAuth.currentUser?.uid
            if (uid.isNullOrBlank()) return@withContext

            val db = getFirestore()
            val part1Ref = db.collection("users").document("${uid}_part1")
            val part1Doc = getDocOrHandleFirestoreError(part1Ref)
            val hasProfileInPart1 = part1Doc.exists() && listOf(
                "name",
                "photoBase64",
                "togetherName",
                "togetherPhotoBase64",
            ).any(part1Doc::contains)
            val doc = if (hasProfileInPart1) {
                part1Doc
            } else {
                val profileRef = db.collection("users").document("${uid}_profile")
                getDocOrHandleFirestoreError(profileRef)
            }
            if (doc.exists()) {
                val name = doc.getString("name") ?: ""
                val photoBase64 = doc.getString("photoBase64") ?: ""

                val session = com.ruben.spotitube.utils.SessionManager(context)
                if (name.isNotBlank()) {
                    session.saveNombre(name)
                    context.dataStore.edit { it[AccountNameKey] = name }
                }

                if (photoBase64.isNotBlank()) {
                    val bytes = android.util.Base64.decode(photoBase64, android.util.Base64.NO_WRAP)
                    context.filesDir.listFiles()?.filter { file ->
                        file.name.startsWith("avatar") && file.name.endsWith(".jpg")
                    }?.forEach { it.delete() }
                    val avatarFile = File(context.filesDir, "avatar_${System.currentTimeMillis()}.jpg")
                    avatarFile.writeBytes(bytes)
                    val uriStr = android.net.Uri.fromFile(avatarFile).toString()
                    context.dataStore.edit { it[AccountAvatarUriKey] = uriStr }
                    session.saveAvatarUri(uriStr)
                }

                val togetherName = doc.getString("togetherName") ?: ""
                val togetherPhotoBase64 = doc.getString("togetherPhotoBase64") ?: ""

                if (togetherName.isNotBlank()) {
                    context.dataStore.edit { it[TogetherDisplayNameKey] = togetherName }
                }

                if (togetherPhotoBase64.isNotBlank()) {
                    val bytes = android.util.Base64.decode(togetherPhotoBase64, android.util.Base64.NO_WRAP)
                    context.filesDir.listFiles()?.filter { file ->
                        file.name.startsWith("together_avatar") && file.name.endsWith(".jpg")
                    }?.forEach { it.delete() }
                    val togetherAvatarFile = File(context.filesDir, "together_avatar_${System.currentTimeMillis()}.jpg")
                    togetherAvatarFile.writeBytes(bytes)
                    val uriStr = android.net.Uri.fromFile(togetherAvatarFile).toString()
                    context.dataStore.edit { it[TogetherCustomAvatarUriKey] = uriStr }
                }
            }
        } catch (e: Exception) {
            if (e is CloudAccessException || e is SessionExpiredException || e is CancellationException) {
                throw e
            }
            Timber.w(e, "SyncManager: Error restoring profile")
        }
    }

    suspend fun toggleSongSaved(song: SavedSongEntity) = withContext(Dispatchers.IO) {
        val existingSaved = database.getSavedSong(song.id)
        if (existingSaved != null) {
            database.deleteSavedSong(song.id)
        } else {
            database.insertSavedSong(
                SavedSongEntity(
                    id = song.id,
                    title = song.title,
                    artistId = song.artistId,
                    artistName = song.artistName,
                    duration = song.duration,
                    thumbnailUrl = song.thumbnailUrl,
                    albumId = song.albumId,
                    albumName = song.albumName,
                    explicit = song.explicit,
                    year = song.year
                )
            )
        }
    }

    suspend fun setSaved(songs: List<SavedSongEntity>, saved: Boolean) = withContext(Dispatchers.IO) {
        database.withTransaction {
            if (saved) {
                songs.forEach { database.insertSavedSong(it) }
            } else {
                songs.forEach { database.deleteSavedSong(it.id) }
            }
        }
    }

    suspend fun toggleAlbumSaved(album: SavedAlbumEntity) = withContext(Dispatchers.IO) {
        val existingSaved = database.getSavedAlbum(album.id)
        if (existingSaved != null) {
            database.deleteSavedAlbum(album.id)
        } else {
            database.insertSavedAlbum(album)
        }
    }

    suspend fun toggleAlbumSaved(
        albumId: String,
        title: String,
        artistId: String? = null,
        artistName: String? = null,
        songCount: Int = 0,
        duration: Int = 0,
        thumbnailUrl: String? = null,
        year: Int? = null,
    ) = toggleAlbumSaved(
        SavedAlbumEntity(
            id = albumId,
            title = title,
            artistId = artistId,
            artistName = artistName,
            songCount = songCount,
            duration = duration,
            thumbnailUrl = thumbnailUrl,
            year = year,
        )
    )

    suspend fun toggleArtistSaved(artist: SavedArtistEntity) = withContext(Dispatchers.IO) {
        val existingSaved = database.getSavedArtist(artist.id)
        if (existingSaved != null) {
            database.deleteSavedArtist(artist.id)
        } else {
            database.insertSavedArtist(
                SavedArtistEntity(
                    id = artist.id,
                    name = artist.name,
                    thumbnailUrl = artist.thumbnailUrl,
                    channelId = artist.channelId,
                ),
            )
        }
    }

    suspend fun togglePlaylistSaved(playlist: PlaylistEntity) = withContext(Dispatchers.IO) {
        val pId = playlist.browseId ?: playlist.id
        val existingSaved = database.getSavedPlaylist(pId) ?: database.getSavedPlaylist(playlist.id)

        if (existingSaved != null) {
            database.deleteSavedPlaylist(pId)
            database.deleteSavedPlaylist(playlist.id)
            if (existingSaved.browseId != null) {
                database.deleteSavedPlaylist(existingSaved.browseId)
            }
        } else {
            database.insertSavedPlaylist(
                SavedPlaylistEntity(
                    id = playlist.id,
                    name = playlist.name,
                    browseId = playlist.browseId,
                    isEditable = playlist.isEditable,
                    thumbnailUrl = playlist.thumbnailUrl,
                ),
            )
        }
    }

    suspend fun createPlaylist(name: String, browseId: String? = null): String {
        val id = SavedPlaylistEntity.generatePlaylistId()
        val playlist = SavedPlaylistEntity(
            id = id,
            name = name,
            browseId = browseId,
            createdAt = LocalDateTime.now(),
            isEditable = true,
        )
        withContext(Dispatchers.IO) {
            database.insertSavedPlaylist(playlist)
        }
        return id
    }



    suspend fun addAlbumSongsToPlaylist(playlistId: String, albumId: String) {
        withContext(Dispatchers.IO) {
            val albumPage = com.ruben.spotitube.innertube.YouTube.album(albumId).getOrNull() ?: return@withContext
            val items = albumPage.songs.map { song ->
                com.ruben.spotitube.db.entities.PlaylistSongItem(
                    id = song.id,
                    title = song.title,
                    artistName = song.artists.joinToString(", ") { it.name }.ifEmpty { null },
                    thumbnailUrl = song.thumbnail,
                    duration = song.duration ?: -1,
                    albumId = song.album?.id ?: albumId,
                    albumName = song.album?.name ?: albumPage.album.title,
                    explicit = song.explicit
                )
            }
            if (items.isNotEmpty()) {
                database.addSongsToPlaylist(playlistId, items)
            }
        }
    }

    suspend fun deletePlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        val cleanId = playlistId.removePrefix("VL")
        database.deleteSavedPlaylist(playlistId)
        database.deleteSavedPlaylist(cleanId)
        database.deleteSavedPlaylist("VL$cleanId")
        database.deletePlaylistById(playlistId)
        database.deletePlaylistById(cleanId)
    }
}
