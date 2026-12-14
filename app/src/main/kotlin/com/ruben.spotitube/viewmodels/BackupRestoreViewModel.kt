/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.viewmodels

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruben.spotitube.R
import com.ruben.spotitube.db.MusicDatabase
import com.ruben.spotitube.db.entities.SavedArtistEntity
import com.ruben.spotitube.db.entities.SavedSongEntity
import com.ruben.spotitube.db.entities.Song
import com.ruben.spotitube.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStreamReader
import java.io.PushbackReader
import java.io.Reader
import javax.inject.Inject

data class BackupRestoreProgressUi(
    val title: String,
    val step: String,
    val percent: Int,
    val indeterminate: Boolean,
)

internal fun readCsvRecords(reader: Reader): Sequence<List<String>> =
    sequence {
        val pushbackReader = reader as? PushbackReader ?: PushbackReader(reader, 1)
        val record = ArrayList<String>(8)
        val field = StringBuilder(64)
        var inQuotes = false

        fun endField() {
            record.add(field.toString())
            field.setLength(0)
        }

        suspend fun SequenceScope<List<String>>.endRecord() {
            endField()
            val anyContent = record.any { it.isNotBlank() }
            if (anyContent) {
                yield(record.toList())
            }
            record.clear()
        }

        while (true) {
            val value = pushbackReader.read()
            if (value == -1) {
                if (field.isNotEmpty() || record.isNotEmpty()) {
                    endRecord()
                }
                break
            }

            when (val ch = value.toChar()) {
                '"' -> {
                    if (inQuotes) {
                        val next = pushbackReader.read()
                        if (next == '"'.code) {
                            field.append('"')
                        } else {
                            inQuotes = false
                            if (next != -1) pushbackReader.unread(next)
                        }
                    } else {
                        if (field.isEmpty()) {
                            inQuotes = true
                        } else {
                            field.append('"')
                        }
                    }
                }
                ',' -> {
                    if (inQuotes) {
                        field.append(',')
                    } else {
                        endField()
                    }
                }
                '\n' -> {
                    if (inQuotes) {
                        field.append('\n')
                    } else {
                        endRecord()
                    }
                }
                '\r' -> {
                    if (inQuotes) {
                        field.append('\r')
                    } else {
                        val next = pushbackReader.read()
                        if (next != '\n'.code && next != -1) pushbackReader.unread(next)
                        endRecord()
                    }
                }
                else -> field.append(ch)
            }
        }
    }

@HiltViewModel
class BackupRestoreViewModel @Inject constructor(
    val database: MusicDatabase,
) : ViewModel() {
    private val _backupRestoreProgress = MutableStateFlow<BackupRestoreProgressUi?>(null)
    val backupRestoreProgress: StateFlow<BackupRestoreProgressUi?> = _backupRestoreProgress.asStateFlow()

    private fun emitProgress(
        title: String,
        step: String,
        percent: Int,
        indeterminate: Boolean,
    ) {
        _backupRestoreProgress.value =
            BackupRestoreProgressUi(
                title = title,
                step = step,
                percent = percent.coerceIn(0, 100),
                indeterminate = indeterminate,
            )
    }

    fun exportCsv(context: Context, uri: Uri) {
        val title = "Exportando CSV..."
        viewModelScope.launch(Dispatchers.IO) {
            _backupRestoreProgress.value = BackupRestoreProgressUi(
                title = title,
                step = "Cargando datos...",
                percent = 0,
                indeterminate = true
            )
            try {
                val playlists = database.allSavedPlaylists().first()
                val albums = database.allSavedAlbums().first()

                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    java.io.OutputStreamWriter(outputStream, Charsets.UTF_8).use { writer ->
                        writer.write("\"Track name\",\"Artist name\",\"Album\",\"Playlist name\",\"Type\",\"ISRC\",\"Spotify - id\"\n")

                        fun escapeCsvField(valStr: String?): String {
                            val str = valStr.orEmpty()
                            val escaped = str.replace("\"", "\"\"")
                            return "\"$escaped\""
                        }

                        for (playlist in playlists) {
                            for (song in playlist.songs) {
                                val trackName = escapeCsvField(song.title)
                                val artistName = escapeCsvField(song.artistName)
                                val albumName = escapeCsvField(song.albumName)
                                val playlistName = escapeCsvField(playlist.name)
                                writer.write("$trackName,$artistName,$albumName,$playlistName,\"Playlist\",\"\",\n")
                            }
                        }

                        for ((index, album) in albums.withIndex()) {
                            val percent = ((index + 1) * 100) / albums.size.coerceAtLeast(1)
                            emitProgress(
                                title = title,
                                step = "Exportando álbum ${index + 1} de ${albums.size}...",
                                percent = percent,
                                indeterminate = false
                            )

                            val albumId = album.id
                            val albumTitleEsc = escapeCsvField(album.title)
                            val defaultArtist = album.artistName.orEmpty()

                            val fetchedSongs = runCatching {
                                com.ruben.spotitube.innertube.YouTube.album(albumId).getOrNull()?.songs
                            }.getOrNull()

                            if (!fetchedSongs.isNullOrEmpty()) {
                                for (s in fetchedSongs) {
                                    val trackName = escapeCsvField(s.title)
                                    val artistName = escapeCsvField(s.artists.firstOrNull()?.name ?: defaultArtist)
                                    writer.write("$trackName,$artistName,$albumTitleEsc,$albumTitleEsc,\"Album\",\"\",\n")
                                }
                            } else {
                                val dbSongs = database.albumSongs(albumId).first()
                                if (dbSongs.isNotEmpty()) {
                                    for (s in dbSongs) {
                                        val trackName = escapeCsvField(s.song.title)
                                        val artistName = escapeCsvField(s.artists.firstOrNull()?.name ?: defaultArtist)
                                        writer.write("$trackName,$artistName,$albumTitleEsc,$albumTitleEsc,\"Album\",\"\",\n")
                                    }
                                } else {
                                    val artistNameEsc = escapeCsvField(defaultArtist)
                                    writer.write(",$artistNameEsc,$albumTitleEsc,$albumTitleEsc,\"Album\",\"\",\n")
                                }
                            }
                        }
                    }
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, R.string.export_csv_success, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                reportException(e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, context.getString(R.string.export_csv_error) + ": ${e.message}", Toast.LENGTH_LONG).show()
                }
            } finally {
                _backupRestoreProgress.value = null
            }
        }
    }

    fun exportAlbumCsv(
        context: Context,
        uri: Uri,
        albumId: String,
        albumTitle: String,
        defaultArtist: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    java.io.OutputStreamWriter(outputStream, Charsets.UTF_8).use { writer ->
                        writer.write("\"Track name\",\"Artist name\",\"Album\",\"Playlist name\",\"Type\",\"ISRC\",\"Spotify - id\"\n")

                        fun escape(valStr: String?): String {
                            val str = valStr.orEmpty()
                            val escaped = str.replace("\"", "\"\"")
                            return "\"$escaped\""
                        }

                        val albumTitleEsc = escape(albumTitle)
                        val fetchedSongs = runCatching {
                            com.ruben.spotitube.innertube.YouTube.album(albumId).getOrNull()?.songs
                        }.getOrNull()

                        if (!fetchedSongs.isNullOrEmpty()) {
                            for (s in fetchedSongs) {
                                val trackName = escape(s.title)
                                val artistName = escape(s.artists.firstOrNull()?.name ?: defaultArtist)
                                writer.write("$trackName,$artistName,$albumTitleEsc,$albumTitleEsc,\"Album\",\"\",\n")
                            }
                        } else {
                            val dbSongs = database.albumSongs(albumId).first()
                            if (dbSongs.isNotEmpty()) {
                                for (s in dbSongs) {
                                    val trackName = escape(s.song.title)
                                    val artistName = escape(s.artists.firstOrNull()?.name ?: defaultArtist)
                                    writer.write("$trackName,$artistName,$albumTitleEsc,$albumTitleEsc,\"Album\",\"\",\n")
                                }
                            } else {
                                val artistNameEsc = escape(defaultArtist)
                                writer.write(",$artistNameEsc,$albumTitleEsc,$albumTitleEsc,\"Album\",\"\",\n")
                            }
                        }
                    }
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, R.string.export_csv_success, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                reportException(e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, context.getString(R.string.export_csv_error) + ": ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

data class CsvImportGroup(
    val name: String?,
    val songs: ArrayList<Song>
)

data class CsvImportResult(
    val playlistName: String?,
    val songs: ArrayList<Song>,
    val groups: List<CsvImportGroup> = emptyList()
)

    private fun normalizeCsvHeaderCell(value: String): String =
        value
            .trim()
            .trimStart('\uFEFF')
            .lowercase()
            .replace(" ", "")
            .replace("_", "")
            .replace("-", "")

    suspend fun importPlaylistFromCsv(context: Context, uri: Uri): CsvImportResult {
        return withContext(Dispatchers.IO) {
            val groupsMap = LinkedHashMap<String?, ArrayList<Song>>()

            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val reader = PushbackReader(InputStreamReader(stream, Charsets.UTF_8), 1)
                    val iterator = readCsvRecords(reader).iterator()
                    if (!iterator.hasNext()) return@use CsvImportResult(null, arrayListOf(), emptyList())

                    val firstRecord = iterator.next()
                    val normalizedHeader = firstRecord.map(::normalizeCsvHeaderCell)

                    val titleIndex =
                        normalizedHeader.indexOfFirst { it == "title" || it == "tracktitle" || it == "songtitle" || it == "trackname" || it == "name" }
                    val artistIndex =
                        normalizedHeader.indexOfFirst { it == "artist" || it == "artists" || it == "artistname" }
                    val playlistNameIndex =
                        normalizedHeader.indexOfFirst { it == "playlistname" || it == "playlist" }

                    val hasHeader = titleIndex >= 0 && artistIndex >= 0
                    val resolvedTitleIndex = if (hasHeader) titleIndex else 0
                    val resolvedArtistIndex = if (hasHeader) artistIndex else 1

                    fun addFromRecord(record: List<String>) {
                        val groupName = if (playlistNameIndex >= 0) {
                            record.getOrNull(playlistNameIndex)?.trim()?.takeIf { it.isNotBlank() }
                        } else null

                        val titleRaw = record.getOrNull(resolvedTitleIndex).orEmpty()
                        val artistRaw = record.getOrNull(resolvedArtistIndex).orEmpty()

                        val title = titleRaw.trim().trimStart('\uFEFF')
                        if (title.isBlank()) return

                        val artistStr = artistRaw.trim()
                        val artists =
                            artistStr
                                .split(';', '|')
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .map { SavedArtistEntity(id = "", name = it) }

                        val song = Song(
                            song = SavedSongEntity(id = "", title = title),
                            artists = artists.ifEmpty { listOf(SavedArtistEntity("", "")) },
                        )

                        groupsMap.getOrPut(groupName) { arrayListOf() }.add(song)
                    }

                    if (!hasHeader) {
                        addFromRecord(firstRecord)
                    }
                    while (iterator.hasNext()) {
                        addFromRecord(iterator.next())
                    }
                }
            }.onFailure {
                reportException(it)
            }

            val resultGroups = groupsMap.map { (name, songsInGroup) ->
                val deduplicatedGroup = songsInGroup.distinctBy {
                    Pair(
                        it.song.title.lowercase().trim(),
                        it.artists.firstOrNull()?.name?.lowercase()?.trim().orEmpty()
                    )
                }
                CsvImportGroup(name = name, songs = ArrayList(deduplicatedGroup))
            }

            val totalSongs = resultGroups.sumOf { it.songs.size }

            if (totalSongs == 0) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        "No songs found. Invalid file, or perhaps no song matches were found.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            val firstPlaylistName = resultGroups.firstOrNull { !it.name.isNullOrBlank() }?.name ?: resultGroups.firstOrNull()?.name
            val allSongsCombined = ArrayList(resultGroups.flatMap { it.songs })

            CsvImportResult(
                playlistName = firstPlaylistName,
                songs = allSongsCombined,
                groups = resultGroups
            )
        }
    }

    suspend fun loadM3UOnline(
        context: Context,
        uri: Uri,
    ): ArrayList<Song> {
        val songs =
            withContext(Dispatchers.IO) {
                val out = ArrayList<Song>()

                runCatching {
                    context.applicationContext.contentResolver.openInputStream(uri)?.use { stream ->
                        val lines = stream.bufferedReader().readLines()
                        if (lines.firstOrNull()?.startsWith("#EXTM3U") == true) {
                            lines.forEach { rawLine ->
                                if (rawLine.startsWith("#EXTINF:")) {
                                    val artists =
                                        rawLine
                                            .substringAfter("#EXTINF:")
                                            .substringAfter(',')
                                            .substringBefore(" - ")
                                            .split(';')
                                    val title =
                                        rawLine
                                            .substringAfter("#EXTINF:")
                                            .substringAfter(',')
                                            .substringAfter(" - ")

                                    out.add(
                                        Song(
                                            song = SavedSongEntity(id = "", title = title),
                                            artists = artists.map { SavedArtistEntity("", it) },
                                        )
                                    )
                                }
                            }
                        }
                    }
                }.onFailure {
                    reportException(it)
                }

                out
            }

        if (songs.isEmpty()) {
            Toast.makeText(
                context,
                "No songs found. Invalid file, or perhaps no song matches were found.",
                Toast.LENGTH_SHORT
            ).show()
        }

        return songs
    }
}
