/*
 * ARMORY Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */



package com.ruben.spotitube.ui.screens.settings
import com.ruben.spotitube.AppTypography

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.BorderStroke
import com.ruben.spotitube.ArmoryTopBar
import com.ruben.spotitube.ArmoryColors
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.imageLoader
import com.ruben.spotitube.ui.LocalPlayerAwareWindowInsets
import com.ruben.spotitube.ui.LocalPlayerConnection
import com.ruben.spotitube.R
import com.ruben.spotitube.constants.MaxCanvasCacheSizeKey
import com.ruben.spotitube.constants.MaxImageCacheSizeKey
import com.ruben.spotitube.constants.MaxSongCacheSizeKey
import com.ruben.spotitube.constants.PauseListenHistoryKey
import com.ruben.spotitube.constants.SmartTrimmerKey
import com.ruben.spotitube.extensions.directorySizeBytes
import com.ruben.spotitube.extensions.tryOrNull
import com.ruben.spotitube.ui.component.ActionPromptDialog
import com.ruben.spotitube.ui.component.ListPreference
import com.ruben.spotitube.ui.component.PreferenceEntry
import com.ruben.spotitube.ui.component.SwitchPreference
import com.ruben.spotitube.ui.player.CanvasArtworkPlaybackCache
import com.ruben.spotitube.ui.utils.formatFileSize
import com.ruben.spotitube.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun StorageSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val imageDiskCache = context.imageLoader.diskCache ?: return
    val playerCache = LocalPlayerConnection.current?.service?.playerCache ?: return
    val downloadCache = LocalPlayerConnection.current?.service?.downloadCache ?: return

    val downloadCacheDir = remember { context.filesDir.resolve("download") }
    val playerCacheDir = remember { context.filesDir.resolve("exoplayer") }

    val coroutineScope = rememberCoroutineScope()
    val (smartTrimmer, onSmartTrimmerChange) = rememberPreference(
        key = SmartTrimmerKey,
        defaultValue = false
    )
    val (maxImageCacheSize, onMaxImageCacheSizeChange) = rememberPreference(
        key = MaxImageCacheSizeKey,
        defaultValue = 512
    )
    val (maxSongCacheSize, onMaxSongCacheSizeChange) = rememberPreference(
        key = MaxSongCacheSizeKey,
        defaultValue = 1024
    )
    val (maxCanvasCacheSize, onMaxCanvasCacheSizeChange) = rememberPreference(
        key = MaxCanvasCacheSizeKey,
        defaultValue = 256,
    )
    val (pauseListenHistory, onPauseListenHistoryChange) = rememberPreference(
        key = PauseListenHistoryKey,
        defaultValue = false,
    )
    var clearCacheDialog by remember { mutableStateOf(false) }
    var clearDownloads by remember { mutableStateOf(false) }
    var clearImageCacheDialog by remember { mutableStateOf(false) }
    var clearCanvasCacheDialog by remember { mutableStateOf(false) }

    var imageCacheSize by remember {
        mutableLongStateOf(0L)
    }
    var playerCacheSize by remember {
        mutableLongStateOf(0L)
    }
    var downloadCacheSize by remember {
        mutableLongStateOf(0L)
    }
    var canvasCacheSize by remember {
        androidx.compose.runtime.mutableIntStateOf(0)
    }
    val imageCacheProgress by animateFloatAsState(
        targetValue = if (imageDiskCache.maxSize > 0) {
            (imageCacheSize.toFloat() / imageDiskCache.maxSize).coerceIn(0f, 1f)
        } else 0f,
        label = "imageCacheProgress",
    )
    val maxSongCacheSizeBytes = if (maxSongCacheSize > 0) maxSongCacheSize * 1024 * 1024L else 0L
    val playerCacheProgress by animateFloatAsState(
        targetValue = if (maxSongCacheSizeBytes > 0) {
            (playerCacheSize.toFloat() / maxSongCacheSizeBytes).coerceIn(0f, 1f)
        } else 0f,
        label = "playerCacheProgress",
    )
    val canvasCacheProgress by animateFloatAsState(
        targetValue = if (maxCanvasCacheSize > 0) {
            (canvasCacheSize.toFloat() / maxCanvasCacheSize).coerceIn(0f, 1f)
        } else 0f,
        label = "canvasCacheProgress",
    )

    val isSmartTrimmerAvailable = maxImageCacheSize != 0 || maxSongCacheSize != 0
    LaunchedEffect(isSmartTrimmerAvailable) {
        if (!isSmartTrimmerAvailable && smartTrimmer) onSmartTrimmerChange(false)
    }

    LaunchedEffect(maxImageCacheSize) {
        if (maxImageCacheSize == 0) {
            coroutineScope.launch(Dispatchers.IO) {
                imageDiskCache.clear()
                com.ruben.spotitube.utils.ArtworkStorage.clear(context)
            }
        }
    }
    LaunchedEffect(maxSongCacheSize) {
        if (maxSongCacheSize == 0) {
            coroutineScope.launch(Dispatchers.IO) {
                playerCache.keys.forEach { key ->
                    playerCache.removeResource(key)
                }
            }
        }
    }
    LaunchedEffect(maxCanvasCacheSize) {
        CanvasArtworkPlaybackCache.setMaxSize(maxCanvasCacheSize)
        if (maxCanvasCacheSize == 0) {
            CanvasArtworkPlaybackCache.clear()
        }
    }

    LaunchedEffect(imageDiskCache) {
        while (isActive) {
            delay(500.milliseconds)
            imageCacheSize = withContext(Dispatchers.IO) { imageDiskCache.size }
        }
    }
    LaunchedEffect(playerCache, playerCacheDir) {
        while (isActive) {
            delay(500.milliseconds)
            playerCacheSize =
                withContext(Dispatchers.IO) {
                    val cacheSpace = tryOrNull { playerCache.cacheSpace } ?: 0L
                    if (cacheSpace == 0L) playerCacheDir.directorySizeBytes() else cacheSpace
                }
        }
    }
    LaunchedEffect(downloadCache, downloadCacheDir) {
        while (isActive) {
            delay(500.milliseconds)
            downloadCacheSize =
                withContext(Dispatchers.IO) {
                    val cacheSpace = tryOrNull { downloadCache.cacheSpace } ?: 0L
                    if (cacheSpace == 0L) downloadCacheDir.directorySizeBytes() else cacheSpace
                }
        }
    }
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(500.milliseconds)
            canvasCacheSize = withContext(Dispatchers.IO) { CanvasArtworkPlaybackCache.size() }
        }
    }

    androidx.compose.material3.Scaffold(
        containerColor = ArmoryColors.AbsoluteBlack,
        topBar = {
            ArmoryTopBar(
                title = stringResource(R.string.storage),
                onBack = navController::navigateUp,
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(ArmoryColors.AbsoluteBlack)
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            StorageOverviewCard(
                usedBytes = imageCacheSize + playerCacheSize + downloadCacheSize,
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, ArmoryColors.SurfaceBorder),
                colors = CardDefaults.cardColors(containerColor = ArmoryColors.SurfaceBlack),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                SwitchPreference(
                    title = { Text(stringResource(R.string.smart_trimmer)) },
                    description = stringResource(R.string.smart_trimmer_description),
                    checked = smartTrimmer && isSmartTrimmerAvailable,
                    onCheckedChange = onSmartTrimmerChange,
                    isEnabled = isSmartTrimmerAvailable,
                )
            }

        // --- Section: Downloads ---
        CacheCard(
            icon = R.drawable.ic_download,
            title = stringResource(R.string.downloaded_songs),
            description = stringResource(R.string.size_used, formatFileSize(downloadCacheSize)),
            progress = null,
            actions = {
                PreferenceEntry(
                    title = { Text(stringResource(R.string.clear_all_downloads)) },
                    onClick = { clearDownloads = true },
                )
            }
        )

        if (clearDownloads) {
            ActionPromptDialog(
                title = stringResource(R.string.clear_all_downloads),
                onDismiss = { clearDownloads = false },
                onConfirm = {
                    coroutineScope.launch(Dispatchers.IO) {
                        downloadCache.keys.forEach { key ->
                            downloadCache.removeResource(key)
                        }
                    }
                    clearDownloads = false
                },
                onCancel = { clearDownloads = false },
                content = {
                    Text(text = stringResource(R.string.clear_downloads_dialog))
                }
            )
        }

        // --- Section: Song cache ---
        CacheCard(
            icon = R.drawable.ic_music,
            title = stringResource(R.string.song_cache),
            description = if (maxSongCacheSize == -1) {
                stringResource(R.string.size_used, formatFileSize(playerCacheSize))
            } else {
                "${formatFileSize(playerCacheSize)} / ${formatFileSize(maxSongCacheSize * 1024 * 1024L)}"
            },
            progress = if (maxSongCacheSize > 0) playerCacheProgress else null,
            actions = {
                ListPreference(
                    title = { Text(stringResource(R.string.max_cache_size)) },
                    selectedValue = maxSongCacheSize,
                    values = listOf(0, 128, 256, 512, 1024, 2048, 4096, 8192, -1),
                    valueText = {
                        when (it) {
                            0 -> stringResource(R.string.disable)
                            -1 -> stringResource(R.string.unlimited)
                            else -> formatFileSize(it * 1024 * 1024L)
                        }
                    },
                    onValueSelected = onMaxSongCacheSizeChange,
                )
                PreferenceEntry(
                    title = { Text(stringResource(R.string.clear_song_cache)) },
                    onClick = { clearCacheDialog = true },
                )
            }
        )

        if (clearCacheDialog) {
            ActionPromptDialog(
                title = stringResource(R.string.clear_song_cache),
                onDismiss = { clearCacheDialog = false },
                onConfirm = {
                    coroutineScope.launch(Dispatchers.IO) {
                        playerCache.keys.forEach { key ->
                            playerCache.removeResource(key)
                        }
                    }
                    clearCacheDialog = false
                },
                onCancel = { clearCacheDialog = false },
                content = {
                    Text(text = stringResource(R.string.clear_song_cache_dialog))
                }
            )
        }

        if (maxSongCacheSize == 0) {
            WarningNotice(
                message = stringResource(R.string.song_cache_disabled_warning),
            )
        }

        // --- Section: Image cache ---
        CacheCard(
            icon = R.drawable.image,
            title = stringResource(R.string.image_cache),
            description = if (maxImageCacheSize > 0) {
                "${formatFileSize(imageCacheSize)} / ${formatFileSize(imageDiskCache.maxSize)}"
            } else {
                stringResource(R.string.disable)
            },
            progress = if (maxImageCacheSize > 0) imageCacheProgress else null,
            actions = {
                ListPreference(
                    title = { Text(stringResource(R.string.max_cache_size)) },
                    selectedValue = maxImageCacheSize,
                    values = listOf(0, 128, 256, 512, 1024, 2048, 4096, 8192),
                    valueText = {
                        when (it) {
                            0 -> stringResource(R.string.disable)
                            else -> formatFileSize(it * 1024 * 1024L)
                        }
                    },
                    onValueSelected = onMaxImageCacheSizeChange,
                )
                PreferenceEntry(
                    title = { Text(stringResource(R.string.clear_image_cache)) },
                    onClick = { clearImageCacheDialog = true },
                )
            }
        )

        if (clearImageCacheDialog) {
            ActionPromptDialog(
                title = stringResource(R.string.clear_image_cache),
                onDismiss = { clearImageCacheDialog = false },
                onConfirm = {
                    coroutineScope.launch(Dispatchers.IO) {
                        imageDiskCache.clear()
                        com.ruben.spotitube.utils.ArtworkStorage.clear(context)
                    }
                    clearImageCacheDialog = false
                },
                onCancel = { clearImageCacheDialog = false },
                content = {
                    Text(text = stringResource(R.string.clear_image_cache_dialog))
                }
            )
        }

        // --- Section: Canvas cache ---
        CacheCard(
            icon = R.drawable.motion_photos_on,
            title = stringResource(R.string.canvas_cache),
            description = if (maxCanvasCacheSize > 0) {
                stringResource(
                    R.string.canvas_cache_usage,
                    stringResource(R.string.canvas_cache_items, canvasCacheSize),
                    stringResource(R.string.canvas_cache_items, maxCanvasCacheSize),
                )
            } else {
                stringResource(R.string.disable)
            },
            progress = if (maxCanvasCacheSize > 0) canvasCacheProgress else null,
            actions = {
                ListPreference(
                    title = { Text(stringResource(R.string.max_cache_size)) },
                    selectedValue = maxCanvasCacheSize,
                    values = listOf(0, 64, 128, 256, 512, 1024),
                    valueText = {
                        when (it) {
                            0 -> stringResource(R.string.disable)
                            else -> stringResource(R.string.canvas_cache_items, it)
                        }
                    },
                    onValueSelected = onMaxCanvasCacheSizeChange,
                )
                PreferenceEntry(
                    title = { Text(stringResource(R.string.clear_canvas_cache)) },
                    onClick = { clearCanvasCacheDialog = true },
                )
            }
        )

        if (clearCanvasCacheDialog) {
            ActionPromptDialog(
                title = stringResource(R.string.clear_canvas_cache),
                onDismiss = { clearCanvasCacheDialog = false },
                onConfirm = {
                    CanvasArtworkPlaybackCache.clear()
                    clearCanvasCacheDialog = false
                },
                onCancel = { clearCanvasCacheDialog = false },
                content = {
                    Text(text = stringResource(R.string.clear_canvas_cache_dialog))
                }
            )
        }

        // --- Section: Playback History ---
        CacheCard(
            icon = R.drawable.history,
            title = stringResource(R.string.playback_history_settings_title),
            description = if (!pauseListenHistory) {
                stringResource(R.string.enabled)
            } else {
                stringResource(R.string.disabled)
            },
            progress = null,
            actions = {
                SwitchPreference(
                    title = { Text(stringResource(R.string.pause_listen_history)) },
                    description = stringResource(R.string.pause_listen_history_description),
                    checked = !pauseListenHistory,
                    onCheckedChange = { isSaved -> onPauseListenHistoryChange(!isSaved) },
                )
            }
        )

        if (pauseListenHistory) {
            WarningNotice(
                message = stringResource(R.string.history_disabled_warning),
            )
        }

    }
}
}

@Composable
private fun WarningNotice(
    message: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ArmoryColors.Copper2.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = ArmoryColors.Copper2.copy(alpha = 0.12f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.info),
                contentDescription = null,
                tint = ArmoryColors.Copper1,
                modifier = Modifier.padding(end = 12.dp),
            )
            Text(
                text = message,
                style = AppTypography.captionStyle,
                color = ArmoryColors.Copper1,
            )
        }
    }
}

@Composable
private fun StorageOverviewCard(usedBytes: Long) {
Card(
    modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp),
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, ArmoryColors.SurfaceBorder),
    colors = CardDefaults.cardColors(containerColor = ArmoryColors.SurfaceBlack),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.storage),
            contentDescription = null,
            tint = ArmoryColors.Gold1,
            modifier = Modifier.padding(end = 14.dp),
        )
        Column {
            Text(
                text = stringResource(R.string.total_storage_usage),
                style = AppTypography.labelStyle,
                color = ArmoryColors.TextMuted,
            )
            Text(
                text = formatFileSize(usedBytes),
                style = AppTypography.headlineStyle,
                color = ArmoryColors.Gold1,
            )
        }
    }
}
}

@Composable
fun CacheCard(
    icon: Int,
    title: String,
    description: String,
    progress: Float?,
    actions: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, ArmoryColors.SurfaceBorder),
        colors = CardDefaults.cardColors(
            containerColor = ArmoryColors.SurfaceBlack,
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Card(
                    modifier = Modifier.padding(end = 14.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ArmoryColors.Gold2.copy(alpha = 0.32f)),
                    colors = CardDefaults.cardColors(containerColor = ArmoryColors.Gold2.copy(alpha = 0.1f)),
                ) {
                    androidx.compose.foundation.layout.Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(icon),
                            contentDescription = null,
                            tint = ArmoryColors.Gold1,
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = AppTypography.titleStyle,
                        color = ArmoryColors.Gold1,
                    )
                    Text(
                        description,
                        style = AppTypography.bodyStyle,
                        color = ArmoryColors.TextMuted,
                    )
                }
            }
            if (progress != null) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        color = ArmoryColors.Gold2,
                        trackColor = ArmoryColors.SurfaceElevated,
                        strokeCap = StrokeCap.Round,
                    )
                    // percent label
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = AppTypography.captionStyle,
                        color = ArmoryColors.Gold1,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            actions()
        }
    }
}
