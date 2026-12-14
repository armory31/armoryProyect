/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.screens.search

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.ArmoryColors
import com.ruben.spotitube.R
import com.ruben.spotitube.db.entities.PlaylistSongItem
import com.ruben.spotitube.extensions.togglePlayPause
import com.ruben.spotitube.innertube.YouTube.SearchFilter.Companion.FILTER_ALBUM
import com.ruben.spotitube.innertube.YouTube.SearchFilter.Companion.FILTER_ARTIST
import com.ruben.spotitube.innertube.YouTube.SearchFilter.Companion.FILTER_COMMUNITY_PLAYLIST
import com.ruben.spotitube.innertube.YouTube.SearchFilter.Companion.FILTER_FEATURED_PLAYLIST
import com.ruben.spotitube.innertube.YouTube.SearchFilter.Companion.FILTER_SONG
import com.ruben.spotitube.innertube.YouTube.SearchFilter.Companion.FILTER_VIDEO
import com.ruben.spotitube.innertube.models.AlbumItem
import com.ruben.spotitube.innertube.models.ArtistItem
import com.ruben.spotitube.innertube.models.PlaylistItem
import com.ruben.spotitube.innertube.models.SongItem
import com.ruben.spotitube.models.toMediaMetadata
import com.ruben.spotitube.playback.queues.YouTubeQueue
import com.ruben.spotitube.ui.LocalDatabase
import com.ruben.spotitube.ui.LocalDownloadUtil
import com.ruben.spotitube.ui.LocalPlayerAwareWindowInsets
import com.ruben.spotitube.ui.LocalPlayerConnection
import com.ruben.spotitube.ui.component.AddReviewDialog
import com.ruben.spotitube.ui.component.ChipsRow
import com.ruben.spotitube.ui.component.CollectionInspectDialog
import com.ruben.spotitube.ui.component.LocalMenuState
import com.ruben.spotitube.ui.component.YouTubeListItem
import com.ruben.spotitube.ui.menu.YouTubeAlbumMenu
import com.ruben.spotitube.ui.menu.YouTubeArtistMenu
import com.ruben.spotitube.ui.menu.YouTubePlaylistMenu
import com.ruben.spotitube.ui.menu.YouTubeSongMenu
import com.ruben.spotitube.ui.screens.library.ConfirmDownloadDialog
import com.ruben.spotitube.ui.screens.library.startCollectionDownload
import com.ruben.spotitube.utils.CollectionSongsLoader
import com.ruben.spotitube.utils.CollectionSongsLoader.toPlaylistSongItem
import com.ruben.spotitube.utils.CollectionType
import com.ruben.spotitube.utils.PlaylistInserter
import com.ruben.spotitube.viewmodels.FullContainerInfo
import com.ruben.spotitube.viewmodels.OnlineAddViewModel
import com.ruben.spotitube.viewmodels.OnlineSearchSuggestionViewModel
import com.ruben.spotitube.viewmodels.OnlineSearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class OnlineDownloadTarget(
    val title: String,
    val id: String,
    val isPlaylist: Boolean,
    val thumbnailUrl: String?,
)

@Composable
fun OnlineSearchScreen(
    query: String,
    onQueryChange: (TextFieldValue) -> Unit,
    navController: NavController,
    onSearch: (String) -> Unit,
    onDismiss: () -> Unit,
    initialSearchType: String? = null,
    isDownloadMode: Boolean = false,
    addToPlaylistId: String? = null,
    onlineAddViewModel: OnlineAddViewModel = hiltViewModel(),
    viewModel: OnlineSearchSuggestionViewModel = hiltViewModel(),
    onlineSearchViewModel: OnlineSearchViewModel = hiltViewModel(),
) {
    val database = LocalDatabase.current
    val downloadUtil = LocalDownloadUtil.current
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val scope = rememberCoroutineScope()
    val isPlaying by playerConnection.isPlaying.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()
    val viewState by viewModel.viewState.collectAsStateWithLifecycle()

    val searchFilter by onlineSearchViewModel.filter.collectAsStateWithLifecycle()
    val searchSummary = onlineSearchViewModel.summaryPage

    val isAddToMode = addToPlaylistId != null

    // Online Add ViewModel states (when in addTo mode)
    val selectedSongsMap by onlineAddViewModel.selectedSongsMap.collectAsStateWithLifecycle()
    val selectedContainersMap by onlineAddViewModel.selectedContainersMap.collectAsStateWithLifecycle()
    val isProcessing by onlineAddViewModel.isProcessing.collectAsStateWithLifecycle()
    val processingProgress by onlineAddViewModel.processingProgress.collectAsStateWithLifecycle()

    var showReviewDialog by remember { mutableStateOf(false) }

    // Inspect container state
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

    if (isAddToMode) {
        val songCount = selectedSongsMap.size
        val containerCount = selectedContainersMap.size
        val hasSelection = songCount > 0 || containerCount > 0

        BackHandler(enabled = isProcessing || hasSelection) {
            if (!isProcessing && hasSelection) {
                showReviewDialog = true
            }
        }

        LaunchedEffect(Unit) {
            onlineAddViewModel.resultFlow.collectLatest { summary ->
                val message = PlaylistInserter.addSongsSummaryMessage(context, summary)
                if (message.isNotBlank()) {
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
                if (!PlaylistInserter.shouldStayOpen(summary)) {
                    showReviewDialog = false
                    navController.popBackStack()
                }
            }
        }
    }

    if (showReviewDialog) {
        AddReviewDialog(
            selectedContainers = selectedContainersMap.values.toList(),
            selectedSongs = selectedSongsMap.values.toList(),
            isProcessing = isProcessing,
            processingProgress = processingProgress,
            onRemoveContainer = { onlineAddViewModel.removeSelectedContainer(it) },
            onRemoveSong = { onlineAddViewModel.removeSelectedSong(it) },
            onConfirm = { onlineAddViewModel.confirm() },
            onContinue = { showReviewDialog = false },
            onCancel = {
                showReviewDialog = false
                onlineAddViewModel.clear()
                navController.popBackStack()
            },
            onDismiss = { if (!isProcessing) showReviewDialog = false }
        )
    }

    if (inspectContainer != null) {
        val container = inspectContainer!!
        CollectionInspectDialog(
            container = container,
            songs = inspectSongs,
            isLoading = isLoadingInspect,
            error = inspectError,
            isContainerChecked = selectedContainersMap.containsKey(container.id),
            isSongChecked = { songId -> selectedSongsMap.containsKey(songId) },
            onToggleContainer = { onlineAddViewModel.toggleContainerSelection(container) },
            onToggleSong = { song -> onlineAddViewModel.toggleSongSelection(song) },
            onUnselectSongInContainer = { songId, containerSongs ->
                onlineAddViewModel.unselectSongInContainer(container.id, songId, containerSongs)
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

    var downloadTarget by remember { mutableStateOf<OnlineDownloadTarget?>(null) }

    if (downloadTarget != null) {
        val target = downloadTarget!!
        ConfirmDownloadDialog(
            title = target.title,
            onConfirm = {
                val collectionType = if (target.isPlaylist) CollectionType.ONLINE_PLAYLIST else CollectionType.ONLINE_ALBUM
                startCollectionDownload(
                    context = context,
                    database = database,
                    downloadUtil = downloadUtil,
                    type = collectionType,
                    id = target.id,
                    title = target.title,
                    thumbnailUrl = target.thumbnailUrl
                )
            },
            onDismiss = { downloadTarget = null }
        )
    }

    val itemsPage by remember(searchFilter) {
        derivedStateOf {
            searchFilter?.value?.let { filterValue ->
                onlineSearchViewModel.viewStateMap[filterValue]
            }
        }
    }

    val lazyListState = rememberLazyListState()

    LaunchedEffect(initialSearchType, isDownloadMode, isAddToMode) {
        onlineSearchViewModel.filter.value = when (initialSearchType) {
            "PLAYLISTS" -> FILTER_COMMUNITY_PLAYLIST
            "ALBUMS" -> FILTER_ALBUM
            "ARTISTS" -> FILTER_ARTIST
            else -> when {
                isDownloadMode -> FILTER_COMMUNITY_PLAYLIST
                isAddToMode -> FILTER_SONG
                else -> null
            }
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { lazyListState.firstVisibleItemScrollOffset }
            .drop(1)
            .collect {
                keyboardController?.hide()
            }
    }

    LaunchedEffect(query) {
        viewModel.query.value = query
        if (query.isNotBlank()) {
            onlineSearchViewModel.performSearch(query)
        }
    }

    val currentQuery by rememberUpdatedState(query)

    LaunchedEffect(lazyListState, itemsPage?.items?.size) {
        snapshotFlow {
            lazyListState.layoutInfo.visibleItemsInfo.any { it.key == "loading_online" }
        }.collect { shouldLoadMore ->
            if (shouldLoadMore && currentQuery.isNotBlank()) {
                onlineSearchViewModel.loadMore()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Barra de Filtros por Categoría cuando hay búsqueda activa
        if (query.isNotBlank()) {
            val isPlaylistDownload = isDownloadMode && initialSearchType == "PLAYLISTS"
            if (!isDownloadMode || isPlaylistDownload || isAddToMode) {
                val chips = when {
                    isAddToMode -> listOf(
                        null to stringResource(R.string.filter_all),
                        FILTER_SONG to stringResource(R.string.filter_songs),
                        FILTER_ALBUM to stringResource(R.string.filter_albums),
                        FILTER_COMMUNITY_PLAYLIST to stringResource(R.string.filter_community_playlists),
                        FILTER_FEATURED_PLAYLIST to stringResource(R.string.filter_featured_playlists),
                    )
                    isPlaylistDownload -> listOf(
                        FILTER_COMMUNITY_PLAYLIST to stringResource(R.string.filter_community_playlists),
                        FILTER_FEATURED_PLAYLIST to stringResource(R.string.filter_featured_playlists),
                    )
                    else -> listOf(
                        null to stringResource(R.string.filter_all),
                        FILTER_SONG to stringResource(R.string.filter_songs),
                        FILTER_VIDEO to stringResource(R.string.filter_videos),
                        FILTER_ALBUM to stringResource(R.string.filter_albums),
                        FILTER_ARTIST to stringResource(R.string.filter_artists),
                        FILTER_COMMUNITY_PLAYLIST to stringResource(R.string.filter_community_playlists),
                    )
                }
                ChipsRow(
                    chips = chips,
                    currentValue = searchFilter,
                    onValueUpdate = { newFilter ->
                        if (!isProcessing && onlineSearchViewModel.filter.value != newFilter) {
                            onlineSearchViewModel.filter.value = newFilter
                        }
                        coroutineScope.launch {
                            lazyListState.animateScrollToItem(0)
                        }
                    },
                    icons = mapOf(
                        null to R.drawable.search,
                        FILTER_SONG to R.drawable.music_note,
                        FILTER_VIDEO to R.drawable.slow_motion_video,
                        FILTER_ALBUM to R.drawable.album,
                        FILTER_ARTIST to R.drawable.person,
                        FILTER_COMMUNITY_PLAYLIST to R.drawable.queue_music,
                        FILTER_FEATURED_PLAYLIST to R.drawable.playlist_play,
                    ),
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
                modifier = Modifier.fillMaxSize().imePadding()
            ) {
                if (query.isBlank()) {
                    items(viewState.history, key = { "history_${it.query}" }) { history ->
                        SuggestionItem(
                            query = history.query,
                            online = false,
                            onClick = {
                                if (!isProcessing) {
                                    onSearch(history.query)
                                    onDismiss()
                                }
                            },
                            onDelete = {
                                if (!isProcessing) {
                                    database.query {
                                        delete(history)
                                    }
                                }
                            },
                            onFillTextField = {
                                if (!isProcessing) {
                                    onQueryChange(TextFieldValue(history.query, TextRange(history.query.length)))
                                }
                            },
                            modifier = Modifier.animateItem()
                        )
                    }

                    items(viewState.suggestions, key = { "suggestion_$it" }) { q ->
                        SuggestionItem(
                            query = q,
                            online = true,
                            onClick = {
                                if (!isProcessing) {
                                    onSearch(q)
                                    onDismiss()
                                }
                            },
                            onFillTextField = {
                                if (!isProcessing) {
                                    onQueryChange(TextFieldValue(q, TextRange(q.length)))
                                }
                            },
                            modifier = Modifier.animateItem()
                        )
                    }
                } else {
                    // MODO BÚSQUEDA ACTIVADO CON O SIN FILTRO
                    if (searchFilter == null) {
                        val summaries = searchSummary?.summaries.orEmpty()
                        summaries.forEachIndexed { index, summary ->
                            val visibleItems = if (isAddToMode) {
                                summary.items.filter { it !is ArtistItem }
                            } else summary.items

                            if (visibleItems.isNotEmpty()) {
                                if (index > 0) {
                                    item(key = "divider_$index") {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                        )
                                    }
                                }

                                item(key = "section_header_${summary.title}_$index") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(16.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = summary.title,
                                            style = AppTypography.labelStyle,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                items(visibleItems.distinctBy { it.id }, key = { "sum_${it.id}_$index" }) { item ->
                                    val isChecked = when (item) {
                                        is SongItem -> selectedSongsMap.containsKey(item.id)
                                        is AlbumItem, is PlaylistItem -> selectedContainersMap.containsKey(item.id)
                                        else -> false
                                    }

                                    YouTubeListItem(
                                        item = item,
                                        isActive = when (item) {
                                            is SongItem -> mediaMetadata?.id == item.id
                                            is AlbumItem -> mediaMetadata?.album?.id == item.id
                                            else -> false
                                        },
                                        isPlaying = isPlaying,
                                        trailingContent = {
                                            if (isAddToMode) {
                                                when (item) {
                                                    is SongItem -> {
                                                        val playlistItem = item.toPlaylistSongItem()
                                                        Checkbox(
                                                            enabled = !isProcessing,
                                                            checked = isChecked,
                                                            onCheckedChange = { onlineAddViewModel.toggleSongSelection(playlistItem) },
                                                            colors = CheckboxDefaults.colors(checkedColor = ArmoryColors.Gold1)
                                                        )
                                                    }
                                                    is AlbumItem -> {
                                                        val containerInfo = FullContainerInfo(item.id, item.title, CollectionType.ONLINE_ALBUM)
                                                        Checkbox(
                                                            enabled = !isProcessing,
                                                            checked = isChecked,
                                                            onCheckedChange = { onlineAddViewModel.toggleContainerSelection(containerInfo) },
                                                            colors = CheckboxDefaults.colors(checkedColor = ArmoryColors.Gold1)
                                                        )
                                                    }
                                                    is PlaylistItem -> {
                                                        val containerInfo = FullContainerInfo(item.id, item.title, CollectionType.ONLINE_PLAYLIST)
                                                        Checkbox(
                                                            enabled = !isProcessing,
                                                            checked = isChecked,
                                                            onCheckedChange = { onlineAddViewModel.toggleContainerSelection(containerInfo) },
                                                            colors = CheckboxDefaults.colors(checkedColor = ArmoryColors.Gold1)
                                                        )
                                                    }
                                                    else -> {}
                                                }
                                            } else if (!isDownloadMode) {
                                                IconButton(
                                                    onClick = {
                                                        menuState.show {
                                                            when (item) {
                                                                is SongItem -> YouTubeSongMenu(song = item, navController = navController, onDismiss = { menuState.dismiss(); onDismiss() })
                                                                is AlbumItem -> YouTubeAlbumMenu(albumItem = item, navController = navController, onDismiss = { menuState.dismiss(); onDismiss() })
                                                                is ArtistItem -> YouTubeArtistMenu(artist = item, onDismiss = { menuState.dismiss(); onDismiss() })
                                                                is PlaylistItem -> YouTubePlaylistMenu(playlist = item, coroutineScope = scope, onDismiss = { menuState.dismiss(); onDismiss() })
                                                            }
                                                        }
                                                    }
                                                ) {
                                                    Icon(painter = painterResource(R.drawable.more_vert), contentDescription = null)
                                                }
                                            }
                                        },
                                        modifier = Modifier.clickable(enabled = !isProcessing) {
                                            if (isAddToMode) {
                                                when (item) {
                                                    is SongItem -> onlineAddViewModel.toggleSongSelection(item.toPlaylistSongItem())
                                                    is AlbumItem -> inspectContainerSongs(FullContainerInfo(item.id, item.title, CollectionType.ONLINE_ALBUM))
                                                    is PlaylistItem -> inspectContainerSongs(FullContainerInfo(item.id, item.title, CollectionType.ONLINE_PLAYLIST))
                                                    else -> {}
                                                }
                                            } else if (isDownloadMode) {
                                                when (item) {
                                                    is AlbumItem -> downloadTarget = OnlineDownloadTarget(item.title, item.id, false, item.thumbnail)
                                                    is PlaylistItem -> downloadTarget = OnlineDownloadTarget(item.title, item.id, true, item.thumbnail)
                                                    else -> {}
                                                }
                                            } else {
                                                when (item) {
                                                    is SongItem -> {
                                                        if (item.id == mediaMetadata?.id) playerConnection.player.togglePlayPause()
                                                        else { playerConnection.playQueue(YouTubeQueue.radio(item.toMediaMetadata())); onDismiss() }
                                                    }
                                                    is AlbumItem -> { navController.navigate("album/${item.id}"); onDismiss() }
                                                    is ArtistItem -> { navController.navigate("artist/${item.id}"); onDismiss() }
                                                    is PlaylistItem -> { navController.navigate("online_playlist/${item.id}"); onDismiss() }
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        // MODO FILTRADO (Canciones, Álbumes, Playlists)
                        val rawFilterItems = itemsPage?.items.orEmpty()
                        val filterItems = if (isAddToMode) rawFilterItems.filter { it !is ArtistItem } else rawFilterItems

                        items(filterItems.distinctBy { it.id }, key = { "filt_${it.id}" }) { item ->
                            val isChecked = when (item) {
                                is SongItem -> selectedSongsMap.containsKey(item.id)
                                is AlbumItem, is PlaylistItem -> selectedContainersMap.containsKey(item.id)
                                else -> false
                            }

                            YouTubeListItem(
                                item = item,
                                isActive = when (item) {
                                    is SongItem -> mediaMetadata?.id == item.id
                                    is AlbumItem -> mediaMetadata?.album?.id == item.id
                                    else -> false
                                },
                                isPlaying = isPlaying,
                                trailingContent = {
                                    if (isAddToMode) {
                                        when (item) {
                                            is SongItem -> {
                                                val playlistItem = item.toPlaylistSongItem()
                                                Checkbox(
                                                    enabled = !isProcessing,
                                                    checked = isChecked,
                                                    onCheckedChange = { onlineAddViewModel.toggleSongSelection(playlistItem) },
                                                    colors = CheckboxDefaults.colors(checkedColor = ArmoryColors.Gold1)
                                                )
                                            }
                                            is AlbumItem -> {
                                                val containerInfo = FullContainerInfo(item.id, item.title, CollectionType.ONLINE_ALBUM)
                                                Checkbox(
                                                    enabled = !isProcessing,
                                                    checked = isChecked,
                                                    onCheckedChange = { onlineAddViewModel.toggleContainerSelection(containerInfo) },
                                                    colors = CheckboxDefaults.colors(checkedColor = ArmoryColors.Gold1)
                                                )
                                            }
                                            is PlaylistItem -> {
                                                val containerInfo = FullContainerInfo(item.id, item.title, CollectionType.ONLINE_PLAYLIST)
                                                Checkbox(
                                                    enabled = !isProcessing,
                                                    checked = isChecked,
                                                    onCheckedChange = { onlineAddViewModel.toggleContainerSelection(containerInfo) },
                                                    colors = CheckboxDefaults.colors(checkedColor = ArmoryColors.Gold1)
                                                )
                                            }
                                            else -> {}
                                        }
                                    } else if (!isDownloadMode) {
                                        IconButton(
                                            onClick = {
                                                menuState.show {
                                                    when (item) {
                                                        is SongItem -> YouTubeSongMenu(song = item, navController = navController, onDismiss = { menuState.dismiss(); onDismiss() })
                                                        is AlbumItem -> YouTubeAlbumMenu(albumItem = item, navController = navController, onDismiss = { menuState.dismiss(); onDismiss() })
                                                        is ArtistItem -> YouTubeArtistMenu(artist = item, onDismiss = { menuState.dismiss(); onDismiss() })
                                                        is PlaylistItem -> YouTubePlaylistMenu(playlist = item, coroutineScope = scope, onDismiss = { menuState.dismiss(); onDismiss() })
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(painter = painterResource(R.drawable.more_vert), contentDescription = null)
                                        }
                                    }
                                },
                                modifier = Modifier.clickable(enabled = !isProcessing) {
                                    if (isAddToMode) {
                                        when (item) {
                                            is SongItem -> onlineAddViewModel.toggleSongSelection(item.toPlaylistSongItem())
                                            is AlbumItem -> inspectContainerSongs(FullContainerInfo(item.id, item.title, CollectionType.ONLINE_ALBUM))
                                            is PlaylistItem -> inspectContainerSongs(FullContainerInfo(item.id, item.title, CollectionType.ONLINE_PLAYLIST))
                                            else -> {}
                                        }
                                    } else if (isDownloadMode) {
                                        when (item) {
                                            is AlbumItem -> downloadTarget = OnlineDownloadTarget(item.title, item.id, false, item.thumbnail)
                                            is PlaylistItem -> downloadTarget = OnlineDownloadTarget(item.title, item.id, true, item.thumbnail)
                                            else -> {}
                                        }
                                    } else {
                                        when (item) {
                                            is SongItem -> {
                                                if (item.id == mediaMetadata?.id) playerConnection.player.togglePlayPause()
                                                else { playerConnection.playQueue(YouTubeQueue.radio(item.toMediaMetadata())); onDismiss() }
                                            }
                                            is AlbumItem -> { navController.navigate("album/${item.id}"); onDismiss() }
                                            is ArtistItem -> { navController.navigate("artist/${item.id}"); onDismiss() }
                                            is PlaylistItem -> { navController.navigate("online_playlist/${item.id}"); onDismiss() }
                                        }
                                    }
                                }
                            )
                        }

                        if (itemsPage?.continuation != null) {
                            item(key = "loading_online") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = ArmoryColors.Gold1, modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Confirmation Bar in isAddToMode
        if (isAddToMode) {
            val songCount = selectedSongsMap.size
            val containerCount = selectedContainersMap.size
            val hasSelection = songCount > 0 || containerCount > 0

            if (hasSelection) {
                val insets = LocalPlayerAwareWindowInsets.current.union(WindowInsets.ime).asPaddingValues()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ArmoryColors.SurfaceBlack)
                        .padding(bottom = insets.calculateBottomPadding())
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        enabled = !isProcessing,
                        onClick = { showReviewDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ArmoryColors.Gold1),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        val labelText = buildString {
                            val parts = mutableListOf<String>()
                            if (songCount > 0) parts.add(pluralStringResource(R.plurals.n_song, songCount, songCount))
                            if (containerCount > 0) parts.add(pluralStringResource(R.plurals.n_albums_playlists, containerCount, containerCount))
                            append(stringResource(R.string.add_songs_button_format, parts.joinToString(", ")))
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
}

@Composable
fun SuggestionItem(
    modifier: Modifier = Modifier,
    query: String,
    online: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit = {},
    onFillTextField: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(if (online) R.drawable.search else R.drawable.history),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = query,
            style = AppTypography.bodyStyle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!online) {
            IconButton(onClick = onDelete) {
                Icon(
                    painter = painterResource(R.drawable.close),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        IconButton(onClick = onFillTextField) {
            Icon(
                painter = painterResource(R.drawable.arrow_top_left),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
