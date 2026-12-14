/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.screens.library
import com.ruben.spotitube.AppTypography

import android.net.Uri
import com.ruben.spotitube.ArmoryGradients

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.compose.AsyncImage
import com.ruben.spotitube.ArmoryColors
import com.ruben.spotitube.ArmoryFilterChip
import com.ruben.spotitube.ui.LocalDatabase
import com.ruben.spotitube.ui.LocalPlayerAwareWindowInsets
import com.ruben.spotitube.R
import com.ruben.spotitube.constants.MaxSongCacheSizeKey
import com.ruben.spotitube.constants.PauseListenHistoryKey
import com.ruben.spotitube.constants.PlaylistSortDescendingKey
import com.ruben.spotitube.constants.PlaylistSortType
import com.ruben.spotitube.constants.PlaylistSortTypeKey
import com.ruben.spotitube.constants.PlaylistTagsFilterKey
import com.ruben.spotitube.constants.ShowCachedPlaylistKey
import com.ruben.spotitube.constants.ShowSavedPlaylistKey
import com.ruben.spotitube.constants.ShowTopPlaylistKey
import com.ruben.spotitube.constants.TopSize
import com.ruben.spotitube.constants.AlbumSortType
import com.ruben.spotitube.constants.AlbumSortTypeKey
import com.ruben.spotitube.constants.ArtistSortType
import com.ruben.spotitube.constants.ArtistSortTypeKey
import com.ruben.spotitube.db.entities.Album
import com.ruben.spotitube.db.entities.Artist
import com.ruben.spotitube.db.entities.Playlist
import com.ruben.spotitube.db.entities.PlaylistEntity
import com.ruben.spotitube.extensions.move
import com.ruben.spotitube.ui.LocalPlayerConnection
import com.ruben.spotitube.constants.LibraryFilter
import com.ruben.spotitube.db.entities.DownloadOriginType
import com.ruben.spotitube.db.entities.DownloadedOriginRow
import com.ruben.spotitube.ui.component.LibraryAlbumListItem
import com.ruben.spotitube.ui.component.LibraryArtistListItem
import com.ruben.spotitube.ui.component.LibraryPlaylistListItem
import com.ruben.spotitube.ui.component.CreatePlaylistDialog
import com.ruben.spotitube.ui.component.ListDialog
import com.ruben.spotitube.ui.component.LocalMenuState
import com.ruben.spotitube.utils.rememberEnumPreference
import com.ruben.spotitube.utils.rememberPreference
import com.ruben.spotitube.viewmodels.LibraryAlbumsViewModel
import com.ruben.spotitube.viewmodels.LibraryArtistsViewModel
import com.ruben.spotitube.viewmodels.LibraryPlaylistsViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState



@Composable
fun LibraryPlaylistsScreen(
    navController: NavController,
    headerContent: @Composable () -> Unit,
    filterType: LibraryFilter = LibraryFilter.PLAYLISTS,
    onFilterTypeChange: (LibraryFilter) -> Unit = {},
    viewModel: LibraryPlaylistsViewModel = run {
        val context = androidx.compose.ui.platform.LocalContext.current
        val owner = remember(context) {
            var ctx = context
            while (ctx is android.content.ContextWrapper) {
                if (ctx is androidx.activity.ComponentActivity) return@remember ctx
                ctx = ctx.baseContext
            }
            null
        }
        if (owner != null) hiltViewModel(viewModelStoreOwner = owner) else hiltViewModel()
    },
    albumsViewModel: LibraryAlbumsViewModel = run {
        val context = androidx.compose.ui.platform.LocalContext.current
        val owner = remember(context) {
            var ctx = context
            while (ctx is android.content.ContextWrapper) {
                if (ctx is androidx.activity.ComponentActivity) return@remember ctx
                ctx = ctx.baseContext
            }
            null
        }
        if (owner != null) hiltViewModel(viewModelStoreOwner = owner) else hiltViewModel()
    },
    artistsViewModel: LibraryArtistsViewModel = run {
        val context = androidx.compose.ui.platform.LocalContext.current
        val owner = remember(context) {
            var ctx = context
            while (ctx is android.content.ContextWrapper) {
                if (ctx is androidx.activity.ComponentActivity) return@remember ctx
                ctx = ctx.baseContext
            }
            null
        }
        if (owner != null) hiltViewModel(viewModelStoreOwner = owner) else hiltViewModel()
    },
    initialTextFieldValue: String? = null,
    allowSyncing: Boolean = true,
) {
    val menuState = LocalMenuState.current
    val coroutineScope = rememberCoroutineScope()
    val database = LocalDatabase.current

    val playerConnection = LocalPlayerConnection.current
    val isPlaying by playerConnection?.isPlaying?.collectAsStateWithLifecycle(initialValue = false) ?: remember { mutableStateOf(false) }
    val mediaMetadata by playerConnection?.mediaMetadata?.collectAsStateWithLifecycle(initialValue = null) ?: remember { mutableStateOf(null) }

    val albums by albumsViewModel.allAlbums.collectAsStateWithLifecycle()
    val artists by artistsViewModel.allArtists.collectAsStateWithLifecycle()

    val (sortType, onSortTypeChange) = rememberEnumPreference(
        PlaylistSortTypeKey,
        PlaylistSortType.CUSTOM,
    )
    val (sortDescending, onSortDescendingChange) = rememberPreference(
        PlaylistSortDescendingKey,
        true,
    )
    val (selectedTagsFilter) = rememberPreference(PlaylistTagsFilterKey, "")
    val selectedTagIds = remember(selectedTagsFilter) {
        selectedTagsFilter.split(",").filter { it.isNotBlank() }.toSet()
    }
    val filteredPlaylistIds by database.playlistIdsByTags(
        if (selectedTagIds.isEmpty()) emptyList() else selectedTagIds.toList(),
    ).collectAsStateWithLifecycle(initialValue = emptyList())
    val downloadedPlaylists by database.downloadedOriginRows(DownloadOriginType.PLAYLIST)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val downloadedAlbums by database.downloadedOriginRows(DownloadOriginType.ALBUM)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val playlists by viewModel.allPlaylists.collectAsStateWithLifecycle()
    val visiblePlaylists = remember(playlists, selectedTagIds, filteredPlaylistIds) {
        playlists.filter { playlist ->
            val name = playlist.playlist.name
            val matchesName = !name.contains("episode", ignoreCase = true)
            val matchesTags = selectedTagIds.isEmpty() || playlist.id in filteredPlaylistIds
            matchesName && matchesTags
        }
    }
    val downloadedOrigins = when (filterType) {
        LibraryFilter.PLAYLISTS -> downloadedPlaylists
        LibraryFilter.ALBUMS -> downloadedAlbums
        else -> emptyList()
    }
    val downloadedOriginType = when (filterType) {
        LibraryFilter.PLAYLISTS -> DownloadOriginType.PLAYLIST
        else -> DownloadOriginType.ALBUM
    }
    var showDownloadedOrigins by rememberSaveable(key = "showDownloadedOrigins_${filterType.name}") {
        mutableStateOf(false)
    }
    var showSavedPlaylistAddMenu by rememberSaveable { mutableStateOf(false) }
    var showCreatePlaylistDialog by rememberSaveable { mutableStateOf(false) }
    var showImportPlaylistDialog by rememberSaveable { mutableStateOf(false) }
    var showDownloadedPlaylistMenu by rememberSaveable { mutableStateOf(false) }
    var showDownloadedAlbumMenu by rememberSaveable { mutableStateOf(false) }
    var showLocalPlaylistDownloadPicker by rememberSaveable { mutableStateOf(false) }
    var showLocalAlbumDownloadPicker by rememberSaveable { mutableStateOf(false) }

    if (showSavedPlaylistAddMenu) {
        ListDialog(onDismiss = { showSavedPlaylistAddMenu = false }) {
            item {
                Text(
                    text = stringResource(R.string.create_playlist),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showSavedPlaylistAddMenu = false
                            showCreatePlaylistDialog = true
                        }
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
            item {
                Text(
                    text = stringResource(R.string.search_playlist),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showSavedPlaylistAddMenu = false
                            navController.navigate("library_search/PLAYLISTS")
                        }
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
            item {
                Text(
                    text = stringResource(R.string.import_playlist),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showSavedPlaylistAddMenu = false
                            showImportPlaylistDialog = true
                        }
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            mode = com.ruben.spotitube.ui.component.CreatePlaylistMode.CREATE,
            onDismiss = { showCreatePlaylistDialog = false },
        )
    }

    if (showImportPlaylistDialog) {
        CreatePlaylistDialog(
            mode = com.ruben.spotitube.ui.component.CreatePlaylistMode.IMPORT,
            onDismiss = { showImportPlaylistDialog = false },
        )
    }

    if (showDownloadedPlaylistMenu) {
        ListDialog(onDismiss = { showDownloadedPlaylistMenu = false }) {
            item {
                Text(
                    text = stringResource(R.string.download_online),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showDownloadedPlaylistMenu = false
                            navController.navigate("library_search/PLAYLISTS?download=true")
                        }
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
            item {
                Text(
                    text = stringResource(R.string.download_local),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showDownloadedPlaylistMenu = false
                            showLocalPlaylistDownloadPicker = true
                        }
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
        }
    }

    if (showDownloadedAlbumMenu) {
        ListDialog(onDismiss = { showDownloadedAlbumMenu = false }) {
            item {
                Text(
                    text = stringResource(R.string.download_online),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showDownloadedAlbumMenu = false
                            navController.navigate("library_search/ALBUMS?download=true")
                        }
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
            item {
                Text(
                    text = stringResource(R.string.download_local),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showDownloadedAlbumMenu = false
                            showLocalAlbumDownloadPicker = true
                        }
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                )
            }
        }
    }

    if (showLocalPlaylistDownloadPicker) {
        LocalPlaylistDownloadPickerDialog(
            playlists = playlists,
            onDismiss = { showLocalPlaylistDownloadPicker = false }
        )
    }

    if (showLocalAlbumDownloadPicker) {
        LocalAlbumDownloadPickerDialog(
            albums = albums,
            onDismiss = { showLocalAlbumDownloadPicker = false }
        )
    }

    val savedTitle = stringResource(R.string.liked)
    val downloadedTitle = stringResource(R.string.offline)
    val cachedTitle = stringResource(R.string.cached_playlist)
    val topTitle = stringResource(R.string.my_top_50)

    val savedPlaylist = remember(savedTitle) {
        Playlist(
            playlist = PlaylistEntity(id = "AUTO_LIKED_PLAYLISTS", name = savedTitle, isEditable = false),
            songCount = 0,
            songThumbnails = emptyList(),
        )
    }
    val downloadPlaylist = remember(downloadedTitle) {
        Playlist(
            playlist = PlaylistEntity(id = "AUTO_DOWNLOADED_PLAYLISTS", name = downloadedTitle, isEditable = false),
            songCount = 0,
            songThumbnails = emptyList(),
        )
    }
    val cachePlaylist = remember(cachedTitle) {
        Playlist(
            playlist = PlaylistEntity(id = "AUTO_CACHED_PLAYLISTS", name = cachedTitle, isEditable = false),
            songCount = 0,
            songThumbnails = emptyList(),
        )
    }
    val topPlaylist = remember(topTitle) {
        Playlist(
            playlist = PlaylistEntity(id = "AUTO_TOP_PLAYLISTS", name = topTitle, isEditable = false),
            songCount = 0,
            songThumbnails = emptyList(),
        )
    }

    val (showLiked) = rememberPreference(ShowSavedPlaylistKey, true)
    val (showCached) = rememberPreference(ShowCachedPlaylistKey, true)
    val (showTop) = rememberPreference(ShowTopPlaylistKey, true)
    val (maxSongCacheSize) = rememberPreference(MaxSongCacheSizeKey, 1024)
    val (pauseListenHistory) = rememberPreference(PauseListenHistoryKey, false)
    val (topSize) = rememberPreference(TopSize, "50")

    val showCachedEffective = showCached && maxSongCacheSize != 0
    val showTopEffective = showTop && !pauseListenHistory

    val shortcuts = buildList {
        if (showLiked) {
            add(
                LibraryShortcutItem(
                    id = "liked",
                    title = savedPlaylist.playlist.name,
                    iconRes = R.drawable.favorite,
                    route = "auto_playlist/liked",
                    accentColor = ArmoryColors.Copper2,
                ),
            )
        }
        add(
            LibraryShortcutItem(
                id = "downloaded",
                title = downloadPlaylist.playlist.name,
                iconRes = R.drawable.offline,
                route = "auto_playlist/downloaded",
                accentColor = ArmoryColors.Silver2,
            ),
        )
        if (showCachedEffective) {
            add(
                LibraryShortcutItem(
                    id = "cached",
                    title = cachePlaylist.playlist.name,
                    iconRes = R.drawable.cached,
                    route = "cache_playlist/cached",
                    accentColor = ArmoryColors.Gold2,
                ),
            )
        }
        if (showTopEffective) {
            add(
                LibraryShortcutItem(
                    id = "top",
                    title = topPlaylist.playlist.name,
                    iconRes = R.drawable.trending_up,
                    route = "top_playlist/$topSize",
                    accentColor = ArmoryColors.Gold1,
                ),
            )
        }
    }

    val lazyListState = rememberLazyListState()
    val canEnterReorderMode = sortType == PlaylistSortType.CUSTOM && selectedTagIds.isEmpty()
    var reorderEnabled by rememberSaveable { mutableStateOf(false) }
    val canReorderPlaylists = canEnterReorderMode && reorderEnabled && filterType == LibraryFilter.PLAYLISTS && !showDownloadedOrigins
    val canReorderAlbums = reorderEnabled && filterType == LibraryFilter.ALBUMS && !showDownloadedOrigins
    val canReorderArtists = reorderEnabled && filterType == LibraryFilter.ARTISTS
    val playlistSectionLeadingItems = 4 + if (shortcuts.isNotEmpty()) 1 else 0
    val mutableVisiblePlaylists = remember { mutableStateListOf<Playlist>() }
    val mutableAlbums = remember { mutableStateListOf<Album>() }
    val mutableArtists = remember { mutableStateListOf<Artist>() }
    val (_, setAlbumSortType) = rememberEnumPreference(AlbumSortTypeKey, AlbumSortType.CREATE_DATE)
    val (_, setArtistSortType) = rememberEnumPreference(ArtistSortTypeKey, ArtistSortType.CREATE_DATE)
    var dragInfo by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val reorderableState = rememberReorderableLazyListState(
        lazyListState = lazyListState,
        scrollThresholdPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
    ) { from, to ->
        if (from.index < playlistSectionLeadingItems || to.index < playlistSectionLeadingItems) {
            return@rememberReorderableLazyListState
        }

        val fromIndex = from.index - playlistSectionLeadingItems
        val toIndex = to.index - playlistSectionLeadingItems

        when {
            canReorderPlaylists -> {
                if (fromIndex !in mutableVisiblePlaylists.indices || toIndex !in mutableVisiblePlaylists.indices) {
                    return@rememberReorderableLazyListState
                }
                val currentDragInfo = dragInfo
                dragInfo = if (currentDragInfo == null) fromIndex to toIndex else currentDragInfo.first to toIndex
                mutableVisiblePlaylists.move(fromIndex, toIndex)
            }
            canReorderAlbums -> {
                if (fromIndex !in mutableAlbums.indices || toIndex !in mutableAlbums.indices) {
                    return@rememberReorderableLazyListState
                }
                val currentDragInfo = dragInfo
                dragInfo = if (currentDragInfo == null) fromIndex to toIndex else currentDragInfo.first to toIndex
                mutableAlbums.move(fromIndex, toIndex)
            }
            canReorderArtists -> {
                if (fromIndex !in mutableArtists.indices || toIndex !in mutableArtists.indices) {
                    return@rememberReorderableLazyListState
                }
                val currentDragInfo = dragInfo
                dragInfo = if (currentDragInfo == null) fromIndex to toIndex else currentDragInfo.first to toIndex
                mutableArtists.move(fromIndex, toIndex)
            }
            else -> return@rememberReorderableLazyListState
        }
    }

    LaunchedEffect(visiblePlaylists, albums, artists, canReorderPlaylists, canReorderAlbums, canReorderArtists, reorderableState.isAnyItemDragging, dragInfo) {
        val distinctAlbums = albums.distinctBy { it.id }

        if (!canReorderPlaylists) {
            mutableVisiblePlaylists.clear()
            mutableVisiblePlaylists.addAll(visiblePlaylists)
        } else if (!reorderableState.isAnyItemDragging && dragInfo == null) {
            mutableVisiblePlaylists.clear()
            mutableVisiblePlaylists.addAll(visiblePlaylists)
        }

        if (!canReorderAlbums) {
            mutableAlbums.clear()
            mutableAlbums.addAll(distinctAlbums)
        } else if (!reorderableState.isAnyItemDragging && dragInfo == null) {
            mutableAlbums.clear()
            mutableAlbums.addAll(distinctAlbums)
        }

        if (!canReorderArtists) {
            mutableArtists.clear()
            mutableArtists.addAll(artists)
        } else if (!reorderableState.isAnyItemDragging && dragInfo == null) {
            mutableArtists.clear()
            mutableArtists.addAll(artists)
        }
    }

    LaunchedEffect(reorderableState.isAnyItemDragging, canReorderPlaylists, canReorderAlbums, canReorderArtists) {
        if (!(canReorderPlaylists || canReorderAlbums || canReorderArtists) || reorderableState.isAnyItemDragging) return@LaunchedEffect

        dragInfo ?: return@LaunchedEffect
        when {
            canReorderPlaylists -> viewModel.savePlaylistOrder(mutableVisiblePlaylists.map { it.id })
            canReorderAlbums -> albumsViewModel.saveAlbumOrder(mutableAlbums.map { it.id })
            canReorderArtists -> artistsViewModel.saveArtistOrder(mutableArtists.map { it.id })
        }
        dragInfo = null
    }

    LaunchedEffect(canEnterReorderMode) {
        if (!canEnterReorderMode) reorderEnabled = false
    }

    LaunchedEffect(canReorderAlbums) {
        if (canReorderAlbums) setAlbumSortType(AlbumSortType.CUSTOM)
    }

    LaunchedEffect(canReorderArtists) {
        if (canReorderArtists) setArtistSortType(ArtistSortType.CUSTOM)
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val scrollToTop = backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsStateWithLifecycle()

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            lazyListState.animateScrollToItem(0)
            backStackEntry?.savedStateHandle?.set("scrollToTop", false)
        }
    }



    Box(
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = lazyListState,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 120.dp),
        ) {
            item(key = "header") {
                headerContent()
            }

            item(key = "songs_button") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            brush = ArmoryGradients.MetallicGold,
                            shape = RoundedCornerShape(16.dp),
                        )
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Canciones",
                        style = AppTypography.labelStyle,
                        color = ArmoryColors.AbsoluteBlack,
                    )
                }
            }

            if (shortcuts.isNotEmpty()) {
                item(key = "shortcuts") {
                    LibraryShortcutsRow(
                        shortcuts = shortcuts,
                        onClick = { navController.navigate(it) },
                    )
                }
            }

            item(key = "filter_chips") {
                LibraryFilterChipsRow(
                    selectedFilter = filterType,
                    onFilterSelected = onFilterTypeChange,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            if (filterType == LibraryFilter.ARTISTS) {
                item(key = "playlist_section_header") {
                    val headerTitle = stringResource(R.string.artists)
                    val headerSummary = pluralStringResource(R.plurals.n_artist, artists.size, artists.size)
                    PlaylistHeaderSplitRow(
                        title = headerTitle,
                        summary = headerSummary,
                        button1IconRes = R.drawable.add,
                        onButton1Click = { navController.navigate("library_search/ARTISTS") },
                        button2IconRes = if (reorderEnabled) R.drawable.lock_open else R.drawable.lock,
                        onButton2Click = { reorderEnabled = !reorderEnabled },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            } else {
                item(key = "collection_header_${filterType.name}") {
                    val btn2Icon = if (reorderEnabled) R.drawable.lock_open else R.drawable.lock
                    SectionPanelRow(
                        title = if (showDownloadedOrigins) "Descargas" else "Guardadas",
                        onToggle = { showDownloadedOrigins = !showDownloadedOrigins },
                        button1IconRes = R.drawable.add,
                        onButton1Click = {
                            if (!showDownloadedOrigins) {
                                if (filterType == LibraryFilter.PLAYLISTS) {
                                    showSavedPlaylistAddMenu = true
                                } else {
                                    navController.navigate("library_search/ALBUMS")
                                }
                            } else {
                                if (filterType == LibraryFilter.PLAYLISTS) {
                                    showDownloadedPlaylistMenu = true
                                } else {
                                    showDownloadedAlbumMenu = true
                                }
                            }
                        },
                        button2IconRes = btn2Icon,
                        onButton2Click = { reorderEnabled = !reorderEnabled },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            if (filterType != LibraryFilter.ARTISTS && !showDownloadedOrigins) {
                when (filterType) {
                    LibraryFilter.PLAYLISTS -> {
                        if (canReorderPlaylists) {
                            itemsIndexed(
                                items = mutableVisiblePlaylists,
                                key = { _, item -> item.id },
                            ) { _, playlist ->
                                ReorderableItem(
                                    state = reorderableState,
                                    key = playlist.id,
                                ) {
                                    LibraryPlaylistListItem(
                                        navController = navController,
                                        menuState = menuState,
                                        coroutineScope = coroutineScope,
                                        playlist = playlist,
                                        showDragHandle = true,
                                        dragHandleModifier = Modifier.draggableHandle(),
                                        modifier = Modifier
                                            .padding(horizontal = 16.dp)
                                            .animateItem(),
                                    )
                                }
                            }
                        } else {
                            items(
                                items = visiblePlaylists,
                                key = { it.id },
                            ) { playlist ->
                                LibraryPlaylistListItem(
                                    navController = navController,
                                    menuState = menuState,
                                    coroutineScope = coroutineScope,
                                    playlist = playlist,
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp)
                                        .animateItem(),
                                )
                            }
                        }
                    }
                    LibraryFilter.ALBUMS -> {
                        if (canReorderAlbums) {
                            itemsIndexed(
                                items = mutableAlbums,
                                key = { _, a -> "album_${a.id}" },
                            ) { _, album ->
                                ReorderableItem(
                                    state = reorderableState,
                                    key = "album_${album.id}",
                                ) {
                                    LibraryAlbumListItem(
                                        navController = navController,
                                        menuState = menuState,
                                        album = album,
                                        isActive = album.id == mediaMetadata?.album?.id,
                                        isPlaying = isPlaying ?: false,
                                        showDragHandle = true,
                                        dragHandleModifier = Modifier.draggableHandle(),
                                        modifier = Modifier
                                            .padding(horizontal = 16.dp)
                                            .animateItem(),
                                    )
                                }
                            }
                        } else {
                            items(
                                items = albums.distinctBy { it.id },
                                key = { "album_${it.id}" },
                            ) { album ->
                                LibraryAlbumListItem(
                                    navController = navController,
                                    menuState = menuState,
                                    album = album,
                                    isActive = album.id == mediaMetadata?.album?.id,
                                    isPlaying = isPlaying ?: false,
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp)
                                        .animateItem(),
                                )
                            }
                        }
                    }
                    else -> {}
                }
            }

            if (filterType == LibraryFilter.ARTISTS) {
                if (canReorderArtists) {
                    itemsIndexed(
                        items = mutableArtists,
                        key = { _, artist -> "artist_${artist.id}" },
                    ) { _, artist ->
                        ReorderableItem(
                            state = reorderableState,
                            key = "artist_${artist.id}",
                        ) {
                            LibraryArtistListItem(
                                navController = navController,
                                menuState = menuState,
                                coroutineScope = coroutineScope,
                                artist = artist,
                                showDragHandle = true,
                                dragHandleModifier = Modifier.draggableHandle(),
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .animateItem(),
                            )
                        }
                    }
                } else {
                    items(
                        items = artists,
                        key = { "artist_${it.id}" },
                    ) { artist ->
                        LibraryArtistListItem(
                            navController = navController,
                            menuState = menuState,
                            coroutineScope = coroutineScope,
                            artist = artist,
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .animateItem(),
                        )
                    }
                }
            } else if (showDownloadedOrigins) {
                if (downloadedOrigins.isEmpty()) {
                    item(key = "downloaded_empty_${filterType.name}") {
                        Text(
                            text = "Sin descargas",
                            style = AppTypography.bodyStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                } else {
                    items(
                        items = downloadedOrigins,
                        key = { "dl_${filterType.name}_${it.originId}" },
                    ) { row ->
                        DownloadedOriginListItem(
                            row = row,
                            type = downloadedOriginType,
                            navController = navController,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryFilterChipsRow(
    selectedFilter: LibraryFilter,
    onFilterSelected: (LibraryFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            LibraryFilter.PLAYLISTS to "Playlists",
            LibraryFilter.ALBUMS to "Álbumes",
            LibraryFilter.ARTISTS to "Artistas",
        ).forEach { (filter, label) ->
            ArmoryFilterChip(
                selected = selectedFilter == filter,
                onClick = { onFilterSelected(filter) },
                label = {
                    Text(
                        label,
                        style = AppTypography.labelStyle.copy(
                            color = if (selectedFilter == filter) ArmoryColors.AbsoluteBlack else ArmoryColors.Gold0
                        )
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SectionPanelRow(
    title: String,
    onToggle: () -> Unit,
    button1IconRes: Int? = null,
    onButton1Click: () -> Unit = {},
    button2IconRes: Int? = null,
    onButton2Click: () -> Unit = {},
    modifier: Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .weight(if (button1IconRes != null || button2IconRes != null) 3f else 1f)
                .height(40.dp)
                .background(
                    brush = ArmoryGradients.MetallicSilverHeader,
                    shape = RoundedCornerShape(16.dp),
                )
                .combinedClickable(onClick = onToggle),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title.uppercase(),
                    style = AppTypography.labelStyle.copy(
                        color = ArmoryColors.AbsoluteBlack,
                        letterSpacing = 1.sp,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    painter = painterResource(R.drawable.expand_more),
                    contentDescription = "Cambiar sección",
                    tint = ArmoryColors.AbsoluteBlack.copy(alpha = 0.55f),
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(20.dp),
                )
            }
        }

        if (button1IconRes != null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .background(
                        brush = ArmoryGradients.MetallicCopper,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .combinedClickable(onClick = onButton1Click),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(button1IconRes),
                    contentDescription = null,
                    tint = ArmoryColors.AbsoluteBlack,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        if (button2IconRes != null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .background(
                        brush = ArmoryGradients.MetallicCopper,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .combinedClickable(onClick = onButton2Click),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(button2IconRes),
                    contentDescription = null,
                    tint = ArmoryColors.AbsoluteBlack,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun DownloadedOriginListItem(
    row: DownloadedOriginRow,
    type: String,
    navController: NavController,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                navController.navigate("downloaded_origin/$type/${Uri.encode(row.originId)}")
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = row.originThumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(8.dp)),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        ) {
            Text(
                text = row.originTitle.takeUnless { it.isNullOrEmpty() } ?: "Sin título",
                style = AppTypography.titleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = pluralStringResource(R.plurals.n_song, row.songCount, row.songCount),
                style = AppTypography.bodyStyle,
            )
        }
    }
}


@Composable
private fun PlaylistHeaderSplitRow(
    title: String,
    summary: String,
    button1IconRes: Int? = R.drawable.add,
    onButton1Click: () -> Unit = {},
    button2IconRes: Int? = R.drawable.lock,
    onButton2Click: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        // 3/5 - Bloque Plata con Título y contador
        Box(
            modifier = Modifier
                .weight(3f)
                .height(40.dp)
                .background(
                    brush = ArmoryGradients.MetallicSilverHeader,
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title.uppercase(), style = AppTypography.titleStyle.copy(color = ArmoryColors.AbsoluteBlack, letterSpacing = 1.sp))
                Text(summary, style = AppTypography.labelStyle.copy(color = ArmoryColors.AbsoluteBlack))
            }
        }

        // 1/5 - Bloque Bronce con Botón 1
        Box(
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .background(
                    brush = ArmoryGradients.MetallicCopper,
                    shape = RoundedCornerShape(16.dp)
                )
                .combinedClickable(onClick = onButton1Click),
            contentAlignment = Alignment.Center
        ) {
            if (button1IconRes != null) {
                Icon(
                    painter = painterResource(button1IconRes),
                    contentDescription = null,
                    tint = ArmoryColors.AbsoluteBlack,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // 1/5 - Bloque Bronce con Botón 2
        Box(
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .background(
                    brush = ArmoryGradients.MetallicCopper,
                    shape = RoundedCornerShape(16.dp)
                )
                .combinedClickable(onClick = onButton2Click),
            contentAlignment = Alignment.Center
        ) {
            if (button2IconRes != null) {
                Icon(
                    painter = painterResource(button2IconRes),
                    contentDescription = null,
                    tint = ArmoryColors.AbsoluteBlack,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}