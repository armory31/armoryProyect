/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.component

import timber.log.Timber
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.R
import com.ruben.spotitube.db.MusicDatabase
import com.ruben.spotitube.db.entities.SavedPlaylistEntity
import com.ruben.spotitube.innertube.YouTube
import com.ruben.spotitube.innertube.models.SongItem
import com.ruben.spotitube.ui.LocalDatabase
import com.ruben.spotitube.ui.LocalSyncManager
import com.ruben.spotitube.viewmodels.BackupRestoreViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.apache.commons.lang3.RandomStringUtils

enum class CreatePlaylistMode {
    COMBINED,
    CREATE,
    IMPORT
}

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    initialTextFieldValue: String? = null,
    mode: CreatePlaylistMode = CreatePlaylistMode.COMBINED,
    onCreated: ((String) -> Unit)? = null,
) {
    val syncManager = LocalSyncManager.current
    val database = LocalDatabase.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val backupRestoreViewModel: BackupRestoreViewModel = hiltViewModel()

    var isImportingCsv by remember { mutableStateOf(false) }
    var processedCount by remember { mutableIntStateOf(0) }
    var totalCount by remember { mutableIntStateOf(0) }
    var selectedCsvUri by remember { mutableStateOf<Uri?>(null) }
    var textState by remember { mutableStateOf(TextFieldValue(initialTextFieldValue ?: "")) }
    var showWebBrowserDialog by rememberSaveable { mutableStateOf(false) }

    val defaultPlaylistCsvName = stringResource(R.string.default_csv_playlist_name)
    val noSongsFoundMsg = stringResource(R.string.no_songs_found_in_csv)
    val playlistImportedSuccessMsg = stringResource(R.string.playlist_imported_successfully)
    val playlistsImportedSuccessFormat = stringResource(R.string.playlists_imported_successfully)
    val importErrorFormat = stringResource(R.string.import_error)

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        selectedCsvUri = uri
        var fileName = defaultPlaylistCsvName
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIndex >= 0) {
                val displayName = cursor.getString(nameIndex)
                if (!displayName.isNullOrBlank()) {
                    fileName = displayName.replace(Regex("(?i)\\.csv$"), "")
                }
            }
        }
        textState = TextFieldValue(fileName)
    }

    fun startImport(uri: Uri, playlistName: String, isTemporaryFile: Boolean) {
        isImportingCsv = true
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val playlistIds = importCsvPlaylistAndFetchMetadata(
                    context = context,
                    uri = uri,
                    database = database,
                    viewModel = backupRestoreViewModel,
                    customName = playlistName,
                    onProgress = { p, t ->
                        processedCount = p
                        totalCount = t
                    }
                )
                withContext(Dispatchers.Main) {
                    isImportingCsv = false
                    when {
                        playlistIds.isEmpty() -> {
                            Toast.makeText(context, noSongsFoundMsg, Toast.LENGTH_SHORT).show()
                        }
                        playlistIds.size == 1 -> {
                            Toast.makeText(context, playlistImportedSuccessMsg, Toast.LENGTH_SHORT).show()
                        }
                        else -> {
                            Toast.makeText(context, String.format(playlistsImportedSuccessFormat, playlistIds.size), Toast.LENGTH_SHORT).show()
                        }
                    }
                    onDismiss()
                }
            } catch (e: Exception) {
                Timber.e(e, "Error importing CSV playlist")
                withContext(Dispatchers.Main) {
                    isImportingCsv = false
                    Toast.makeText(context, String.format(importErrorFormat, e.message.orEmpty()), Toast.LENGTH_SHORT).show()
                    onDismiss()
                }
            } finally {
                if (isTemporaryFile) {
                    runCatching {
                        if (uri.scheme == "file" && uri.path != null) {
                            val file = java.io.File(uri.path!!)
                            if (file.canonicalPath.startsWith(context.cacheDir.canonicalPath)) {
                                file.delete()
                            }
                        }
                    }
                }
            }
        }
    }

    val okEnabled = when (mode) {
        CreatePlaylistMode.COMBINED -> textState.text.trim().isNotEmpty()
        CreatePlaylistMode.CREATE -> textState.text.trim().isNotEmpty()
        CreatePlaylistMode.IMPORT -> selectedCsvUri != null && textState.text.trim().isNotEmpty()
    }

    DefaultDialog(
        onDismiss = { if (!isImportingCsv) onDismiss() },
        icon = { Icon(painter = painterResource(R.drawable.playlist_add), contentDescription = null) },
        title = {
            Text(
                text = when {
                    isImportingCsv -> stringResource(R.string.importing_csv_playlist)
                    mode == CreatePlaylistMode.IMPORT -> stringResource(R.string.import_csv_playlist)
                    selectedCsvUri != null -> stringResource(R.string.import_csv_playlist)
                    else -> stringResource(R.string.create_playlist)
                }
            )
        },
        buttons = {
            if (!isImportingCsv) {
                TextButton(
                    onClick = onDismiss,
                    colors = ArmoryDialogDefaults.textButtonColors,
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }
                TextButton(
                    enabled = okEnabled,
                    onClick = {
                        val playlistName = textState.text.trim()
                        val uri = selectedCsvUri
                        if (mode != CreatePlaylistMode.CREATE && uri != null) {
                            startImport(uri, playlistName, isTemporaryFile = false)
                        } else {
                            coroutineScope.launch(Dispatchers.IO) {
                                val browseId: String? = null
                                val playlistId = syncManager.createPlaylist(playlistName, browseId)
                                withContext(Dispatchers.Main) {
                                    onCreated?.invoke(playlistId)
                                    onDismiss()
                                }
                            }
                        }
                    },
                    colors = ArmoryDialogDefaults.textButtonColors,
                ) {
                    Text(text = stringResource(android.R.string.ok))
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            if (isImportingCsv) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                ) {
                    CircularProgressIndicator(color = ArmoryDialogDefaults.progressIndicatorColor)
                    Spacer(modifier = Modifier.height(12.dp))
                    if (totalCount > 0) {
                        val percent = ((processedCount.toFloat() / totalCount.toFloat()) * 100).toInt()
                        Text(
                            text = stringResource(R.string.processing_csv_progress, processedCount, totalCount, percent),
                            style = AppTypography.bodyStyle,
                            fontWeight = FontWeight.SemiBold,
                            color = ArmoryDialogDefaults.bodyColor
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.starting_import),
                            style = AppTypography.bodyStyle,
                            color = ArmoryDialogDefaults.bodyColor
                        )
                    }
                }
            } else {
                TextField(
                    value = textState,
                    onValueChange = { textState = it },
                    placeholder = { Text(text = stringResource(R.string.playlist_name)) },
                    singleLine = true,
                    colors = ArmoryDialogDefaults.textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                if (mode != CreatePlaylistMode.CREATE) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { csvLauncher.launch("*/*") },
                        colors = ArmoryDialogDefaults.outlinedButtonColors,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(painter = painterResource(R.drawable.add), contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedCsvUri != null) {
                                stringResource(R.string.csv_selected_change)
                            } else {
                                stringResource(R.string.load_from_csv)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showWebBrowserDialog = true },
                        colors = ArmoryDialogDefaults.outlinedButtonColors,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(painter = painterResource(R.drawable.link), contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.import_from_web))
                    }
                }
            }
        }
    }

    if (showWebBrowserDialog) {
        WebImportDialog(
            initialUrl = "https://www.tunemymusic.com",
            onDismiss = { showWebBrowserDialog = false },
            onCsvCaptured = { uri, fileName ->
                showWebBrowserDialog = false
                val cleanName = fileName.replace(Regex("(?i)\\.csv$"), "").ifBlank { defaultPlaylistCsvName }
                selectedCsvUri = uri
                textState = TextFieldValue(cleanName)
                startImport(uri, cleanName, isTemporaryFile = true)
            }
        )
    }
}

suspend fun importCsvPlaylistAndFetchMetadata(
    context: Context,
    uri: Uri,
    database: MusicDatabase,
    viewModel: BackupRestoreViewModel,
    customName: String = "",
    onProgress: ((processed: Int, total: Int) -> Unit)? = null
): List<String> {
    val csvResult = viewModel.importPlaylistFromCsv(context, uri)
    val groups = csvResult.groups.filter { it.songs.isNotEmpty() }
    if (groups.isEmpty()) return emptyList()

    val totalCount = groups.sumOf { it.songs.size }
    onProgress?.invoke(0, totalCount)

    val createdPlaylistIds = mutableListOf<String>()
    val songIdCache = mutableMapOf<String, String>()
    var processedCount = 0

    val fallbackName = context.getString(R.string.default_csv_playlist_name)

    for (group in groups) {
        val playlistName = group.name?.takeIf { it.isNotBlank() } ?: customName.ifBlank { fallbackName }
        val playlistId = SavedPlaylistEntity.generatePlaylistId()
        database.insertSavedPlaylist(
            SavedPlaylistEntity(
                id = playlistId,
                name = playlistName,
                isEditable = true
            )
        )
        createdPlaylistIds.add(playlistId)

        for (songItem in group.songs) {
            var songId = songItem.song.id
            val title = songItem.song.title
            val artistName = songItem.artists.firstOrNull()?.name.orEmpty()
            val cacheKey = "${title.trim().lowercase()}|${artistName.trim().lowercase()}"

            if (songId.isBlank()) {
                if (songIdCache.containsKey(cacheKey)) {
                    songId = songIdCache[cacheKey].orEmpty()
                } else {
                    val query = "$title $artistName".trim()
                    if (query.isNotEmpty()) {
                        val searchResult = YouTube.search(query, YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items?.filterIsInstance<SongItem>()?.firstOrNull()
                        if (searchResult != null) {
                            songId = searchResult.id
                        } else {
                            songId = "CSV_" + RandomStringUtils.insecure().nextAlphanumeric(8)
                        }
                    }
                    if (songId.isNotBlank()) {
                        songIdCache[cacheKey] = songId
                    }
                }
            }

            if (songId.isNotBlank()) {
                if (database.checkInPlaylist(playlistId, songId) == 0) {
                    val resolvedMap = com.ruben.spotitube.utils.SongMetadataLoader.resolve(listOf(songId), timeoutMs = 5000L)
                    val item = resolvedMap[songId]?.let { resolvedSong ->
                        com.ruben.spotitube.db.entities.PlaylistSongItem(
                            id = resolvedSong.id,
                            title = resolvedSong.title,
                            artistName = resolvedSong.artists.joinToString(", ") { it.name }.ifEmpty { null },
                            thumbnailUrl = resolvedSong.thumbnail,
                            duration = resolvedSong.duration ?: -1,
                            albumId = resolvedSong.album?.id,
                            albumName = resolvedSong.album?.name,
                            explicit = resolvedSong.explicit
                        )
                    }
                    if (item != null) {
                        database.addSongsToPlaylist(playlistId, listOf(item))
                    }
                }
            }
            processedCount++
            onProgress?.invoke(processedCount, totalCount)
        }
    }

    return createdPlaylistIds
}
