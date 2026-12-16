/*
 * ARMORY Project (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.player

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.Player.STATE_BUFFERING
import androidx.media3.common.Player.STATE_READY
import androidx.navigation.NavController
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.ruben.spotitube.ui.LocalPlayerConnection
import com.ruben.spotitube.MiniPlayer
import com.ruben.spotitube.PlayerStatus
import com.ruben.spotitube.ArmoryColors
import com.ruben.spotitube.constants.BlurRadiusKey
import com.ruben.spotitube.constants.DisableBlurKey
import com.ruben.spotitube.constants.PlayerBackgroundStyle
import com.ruben.spotitube.constants.PlayerBackgroundStyleKey
import com.ruben.spotitube.constants.QueuePeekHeight
import com.ruben.spotitube.constants.SeekExtraSeconds
import com.ruben.spotitube.constants.SliderStyle
import com.ruben.spotitube.constants.SliderStyleKey
import com.ruben.spotitube.extensions.togglePlayPause
import com.ruben.spotitube.models.MediaMetadata
import com.ruben.spotitube.ui.component.BottomSheet
import com.ruben.spotitube.ui.component.BottomSheetState
import com.ruben.spotitube.ui.component.COLLAPSED_ANCHOR
import com.ruben.spotitube.ui.component.LocalBottomSheetPageState
import com.ruben.spotitube.ui.component.LocalMenuState
import com.ruben.spotitube.ui.component.bottomSheetDraggable
import com.ruben.spotitube.ui.component.rememberBottomSheetState
import com.ruben.spotitube.ui.theme.PlayerColorExtractor
import com.ruben.spotitube.utils.rememberEnumPreference
import com.ruben.spotitube.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

private const val SeekbarSettleToleranceMs = 1_500L

private fun getPlayerBackgroundAlpha(state: BottomSheetState): Float {
    val progress = ((state.value - state.collapsedBound) / (state.expandedBound - state.collapsedBound)).coerceIn(0f, 1f)
    val fadeProgress = if (progress < 0.2f) {
        ((0.2f - progress) / 0.2f).coerceIn(0f, 1f)
    } else {
        0f
    }
    return 1f - fadeProgress
}

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun BottomSheetPlayer(
    state: BottomSheetState,
    navController: NavController,
    modifier: Modifier = Modifier,
    navigationBarHeight: Dp = 0.dp,
) {
    val context = LocalContext.current
    val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val menuState = LocalMenuState.current

    val bottomSheetPageState = LocalBottomSheetPageState.current

    val playerConnection = LocalPlayerConnection.current ?: return

    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.DEFAULT
    )

    val (disableBlur) = rememberPreference(DisableBlurKey, false)
    val (blurRadius) = rememberPreference(BlurRadiusKey, 36f)
    val (incrementalSeekSkipEnabled) = rememberPreference(SeekExtraSeconds, defaultValue = false)
    var keyboardSkipMultiplier by remember { mutableIntStateOf(1) }
    var lastKeyboardTapTime by remember { mutableLongStateOf(0L) }

    val playbackState by playerConnection.playbackState.collectAsStateWithLifecycle()
    val isPlaying by playerConnection.isPlaying.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()
    val currentSong by playerConnection.currentSong.collectAsStateWithLifecycle(initialValue = null)

    val repeatMode by playerConnection.repeatMode.collectAsStateWithLifecycle()

    val sliderStyle by rememberEnumPreference(SliderStyleKey, SliderStyle.Standard)

    var position by rememberSaveable(mediaMetadata?.id) {
        mutableLongStateOf(playerConnection.player.currentPosition)
    }
    var duration by rememberSaveable(mediaMetadata?.id) {
        mutableLongStateOf(playerConnection.player.duration)
    }
    var sliderPosition by remember(mediaMetadata?.id) {
        mutableStateOf<Long?>(null)
    }
    var isUserSeeking by remember(mediaMetadata?.id) {
        mutableStateOf(false)
    }

    // Track loading state: when buffering or when user is seeking
    val isLoading = playbackState == STATE_BUFFERING || sliderPosition != null

    var gradientColors by remember {
        mutableStateOf<List<Color>>(emptyList())
    }

    // Cache for gradient colors to prevent re-extraction for same songs
    val gradientColorsCache = remember { mutableMapOf<String, List<Color>>() }

    // Default gradient colors for fallback
    val defaultGradientColors = listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant)
    val fallbackColor = MaterialTheme.colorScheme.surface.toArgb()

    LaunchedEffect(mediaMetadata?.id, playerBackground) {
        if (playerBackground == PlayerBackgroundStyle.GRADIENT || playerBackground == PlayerBackgroundStyle.COLORING || playerBackground == PlayerBackgroundStyle.BLUR_GRADIENT || playerBackground == PlayerBackgroundStyle.GLOW || playerBackground == PlayerBackgroundStyle.GLOW_ANIMATED) {
            val currentMetadata = mediaMetadata
            if (currentMetadata?.thumbnailUrl != null) {
                val cachedColors = gradientColorsCache[currentMetadata.id]
                if (cachedColors != null) {
                    gradientColors = cachedColors
                } else {
                    val request = ImageRequest.Builder(context)
                        .data(currentMetadata.thumbnailUrl)
                        .size(PlayerColorExtractor.Config.IMAGE_SIZE, PlayerColorExtractor.Config.IMAGE_SIZE)
                        .allowHardware(false)
                        .build()

                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            context.imageLoader.execute(request)
                        }
                    }.getOrNull()

                    if (result != null) {
                        val bitmap = result.image?.toBitmap()
                        if (bitmap != null) {
                            val palette = withContext(Dispatchers.Default) {
                                Palette.from(bitmap)
                                    .maximumColorCount(PlayerColorExtractor.Config.MAX_COLOR_COUNT)
                                    .resizeBitmapArea(PlayerColorExtractor.Config.BITMAP_AREA)
                                    .generate()
                            }

                            val extractedColors = PlayerColorExtractor.extractGradientColors(
                                palette = palette,
                                fallbackColor = fallbackColor
                            )

                            gradientColorsCache[currentMetadata.id] = extractedColors
                            gradientColors = extractedColors
                        } else {
                            gradientColors = defaultGradientColors
                        }
                    } else {
                        gradientColors = defaultGradientColors
                    }
                }
            } else {
                gradientColors = emptyList()
            }
        } else {
            gradientColors = emptyList()
        }
    }

    val textBackgroundColor = ArmoryColors.Gold1

    LaunchedEffect(mediaMetadata?.id, playbackState) {
        val startTime = SystemClock.elapsedRealtime()
        if (playbackState == STATE_READY) {
            while (isActive) {
                delay(100.milliseconds)
                val isTransitioning = playerConnection.player.currentMediaItem?.mediaId != mediaMetadata?.id
                val currentPlayerPosition = playerConnection.player.currentPosition
                val currentPlayerDuration = playerConnection.player.duration

                if (isTransitioning) {
                    val elapsedSinceStart = SystemClock.elapsedRealtime() - startTime
                    position = elapsedSinceStart
                    mediaMetadata?.let {
                        val metaDuration = it.duration.toLong() * 1000
                        duration = if (metaDuration > 0) metaDuration else 0L
                    }
                } else {
                    position = currentPlayerPosition
                    duration = currentPlayerDuration
                    if (!isUserSeeking) {
                        sliderPosition?.let { targetPosition ->
                            val clampedTargetPosition = when {
                                currentPlayerDuration > 0L -> {
                                    targetPosition.coerceIn(0L, currentPlayerDuration)
                                }
                                else -> targetPosition.coerceAtLeast(0L)
                            }
                            if (abs(currentPlayerPosition - clampedTargetPosition) <= SeekbarSettleToleranceMs) {
                                sliderPosition = null
                            }
                        }
                    }
                }
            }
        } else {
            mediaMetadata?.let {
                val metaDuration = it.duration.toLong() * 1000
                duration = if (metaDuration > 0) metaDuration else 0L
            }
            val currentPlayerPosition = playerConnection.player.currentPosition
            if (sliderPosition == null && currentPlayerPosition > 0L) {
                position = currentPlayerPosition
            }
        }
    }

    val dynamicQueuePeekHeight = QueuePeekHeight

    val dismissedBound = dynamicQueuePeekHeight + WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()

    val queueSheetState = rememberBottomSheetState(
        dismissedBound = 0.dp,
        expandedBound = state.expandedBound,
        collapsedBound = dismissedBound,
        initialAnchor = COLLAPSED_ANCHOR
    )

    val lyricsSheetState = rememberBottomSheetState(
        dismissedBound = 0.dp,
        expandedBound = state.expandedBound,
        collapsedBound = 0.dp,
        initialAnchor = 1
    )

    BackHandler(
        enabled =
            (!lyricsSheetState.isCollapsed && !lyricsSheetState.isDismissed) ||
                    (!queueSheetState.isCollapsed && !queueSheetState.isDismissed) ||
                    (!state.isCollapsed && !state.isDismissed)
    ) {
        when {
            !lyricsSheetState.isCollapsed && !lyricsSheetState.isDismissed -> lyricsSheetState.collapseSoft()
            !queueSheetState.isCollapsed && !queueSheetState.isDismissed -> queueSheetState.collapseSoft()
            !state.isCollapsed && !state.isDismissed -> state.collapseSoft()
        }
    }

    val focusRequester = remember { FocusRequester() }

    BottomSheet(
        state = state,
        modifier = modifier
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown || state.isCollapsed) return@onKeyEvent false

                when (keyEvent.key) {
                    Key.DirectionLeft -> {
                        val now = SystemClock.uptimeMillis()
                        if (incrementalSeekSkipEnabled && now - lastKeyboardTapTime < 1000) {
                            keyboardSkipMultiplier++
                        } else {
                            keyboardSkipMultiplier = 1
                        }
                        lastKeyboardTapTime = now
                        val skipAmount = 5000L * keyboardSkipMultiplier
                        playerConnection.player.seekTo(
                            (playerConnection.player.currentPosition - skipAmount).coerceAtLeast(
                                0
                            )
                        )
                        true
                    }

                    Key.DirectionRight -> {
                        val now = SystemClock.uptimeMillis()
                        if (incrementalSeekSkipEnabled && now - lastKeyboardTapTime < 1000) {
                            keyboardSkipMultiplier++
                        } else {
                            keyboardSkipMultiplier = 1
                        }
                        lastKeyboardTapTime = now
                        val skipAmount = 5000L * keyboardSkipMultiplier
                        playerConnection.player.seekTo(
                            (playerConnection.player.currentPosition + skipAmount).coerceAtMost(
                                playerConnection.player.duration
                            )
                        )
                        true
                    }

                    Key.DirectionUp -> {
                        playerConnection.service.playerVolume.value =
                            (playerConnection.service.playerVolume.value + 0.05f).coerceAtMost(1f)
                        true
                    }

                    Key.DirectionDown -> {
                        playerConnection.service.playerVolume.value =
                            (playerConnection.service.playerVolume.value - 0.05f).coerceAtLeast(0f)
                        true
                    }

                    Key.Spacebar -> {
                        playerConnection.player.togglePlayPause()
                        true
                    }

                    Key.N -> {
                        if (keyEvent.isShiftPressed) {
                            playerConnection.seekToNext()
                            true
                        } else false
                    }

                    Key.P -> {
                        if (keyEvent.isShiftPressed) {
                            playerConnection.seekToPrevious()
                            true
                        } else false
                    }

                    Key.L -> {
                        playerConnection.toggleSongSaved()
                        true
                    }

                    else -> false
                }
            },
        backgroundColor = when (playerBackground) {
            PlayerBackgroundStyle.BLUR, PlayerBackgroundStyle.GRADIENT -> {
                MaterialTheme.colorScheme.surface.copy(alpha = getPlayerBackgroundAlpha(state))
            }
            else -> {
                Color.Black.copy(alpha = getPlayerBackgroundAlpha(state))
            }
        },
        onDismiss = {
            playerConnection.service.stopAndClearPlayback()
        },
        collapsedContent = {
            val playerStatus = when {
                playbackState == STATE_BUFFERING -> PlayerStatus.LOADING
                isPlaying -> PlayerStatus.PLAYING
                else -> PlayerStatus.PAUSED
            }

            mediaMetadata?.let { metadata ->
                Box(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = navigationBarHeight)
                        .fillMaxWidth()
                        .graphicsLayer {
                            val progress = ((state.value - state.collapsedBound) / (state.expandedBound - state.collapsedBound)).coerceIn(0f, 1f)
                            alpha = (1f - (progress * 5f)).coerceIn(0f, 1f)
                        }
                        .bottomSheetDraggable(state)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = state::expandSoft,
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    MiniPlayer(
                        nowPlaying = metadata,
                        playerStatus = playerStatus,
                        onToggle = {
                            if (isPlaying) {
                                playerConnection.player.pause()
                            } else {
                                val st = playerConnection.player.playbackState
                                if (st == Player.STATE_IDLE || st == Player.STATE_ENDED) {
                                    playerConnection.player.prepare()
                                }
                                playerConnection.player.play()
                            }
                        },
                        onNext = { playerConnection.seekToNext() },
                        onPrevious = { playerConnection.seekToPrevious() },
                        onClick = { state.expandSoft() },
                        position = { position },
                        duration = { duration }
                    )
                }
            }
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val progress = ((state.value - state.collapsedBound) / (state.expandedBound - state.collapsedBound)).coerceIn(0f, 1f)
                    alpha = ((progress - 0.2f) * 1.25f).coerceIn(0f, 1f)
                }
                .bottomSheetDraggable(state)
        ) {
            val onSliderValueChange: (Long) -> Unit = {
                isUserSeeking = true
                sliderPosition = it
            }
            val onSliderValueChangeFinished: () -> Unit = {
                sliderPosition?.let {
                    val isTransitioning = playerConnection.player.currentMediaItem?.mediaId != mediaMetadata?.id
                    if (isTransitioning) {
                        playerConnection.player.seekToNext()
                        playerConnection.player.seekTo(it)
                    } else {
                        playerConnection.player.seekTo(it)
                    }
                    position = it
                }
                isUserSeeking = false
            }

            val enrichedMetadata = remember(mediaMetadata, currentSong) {
                val meta = mediaMetadata ?: return@remember null
                if (meta.album != null) return@remember meta
                val dbAlbum = currentSong?.album
                val dbAlbumId = currentSong?.song?.albumId
                when {
                    dbAlbum != null -> meta.copy(
                        album = MediaMetadata.Album(id = dbAlbum.id, title = dbAlbum.title)
                    )
                    dbAlbumId != null -> meta.copy(
                        album = MediaMetadata.Album(
                            id = dbAlbumId,
                            title = currentSong?.song?.albumName.orEmpty()
                        )
                    )
                    else -> meta
                }
            }

            val controlsContent: @Composable ColumnScope.(MediaMetadata) -> Unit = { mediaMetadata ->
                PlayerControlsContent(
                    mediaMetadata = mediaMetadata,
                    sliderStyle = sliderStyle,
                    playbackState = playbackState,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    repeatMode = repeatMode,
                    canSkipPrevious = playerConnection.canSkipPrevious.collectAsStateWithLifecycle().value,
                    canSkipNext = playerConnection.canSkipNext.collectAsStateWithLifecycle().value,
                    sliderPosition = sliderPosition,
                    position = { position },
                    duration = { duration },
                    playerConnection = playerConnection,
                    navController = navController,
                    state = state,
                    menuState = menuState,
                    bottomSheetPageState = bottomSheetPageState,
                    clipboardManager = clipboardManager,
                    context = context,
                    onSliderValueChange = onSliderValueChange,
                    onSliderValueChangeFinished = onSliderValueChangeFinished,
                )
            }

            if (!state.isCollapsed) {
                PlayerBackground(
                    playerBackground = playerBackground,
                    mediaMetadata = mediaMetadata,
                    gradientColors = gradientColors,
                    disableBlur = disableBlur,
                    blurRadius = blurRadius
                )
            }

            when (LocalConfiguration.current.orientation) {
                Configuration.ORIENTATION_LANDSCAPE -> {
                    Row(
                        modifier =
                            Modifier
                                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                                .padding(bottom = queueSheetState.collapsedBound + 48.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f),
                        ) {
                            val screenWidth = LocalConfiguration.current.screenWidthDp
                            val thumbnailSize = (screenWidth * 0.4).dp
                            Thumbnail(
                                sliderPositionProvider = { sliderPosition },
                                modifier = Modifier.size(thumbnailSize),
                                isPlayerExpanded = state.isExpanded
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .windowInsetsPadding(
                                        WindowInsets.systemBars.only(
                                            WindowInsetsSides.Top
                                        )
                                    ),
                        ) {
                            Spacer(Modifier.weight(1f))

                            enrichedMetadata?.let {
                                controlsContent(it)
                            }

                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                else -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier =
                            Modifier
                                .windowInsetsPadding(
                                    WindowInsets.systemBars.only(
                                        WindowInsetsSides.Horizontal
                                    )
                                )
                                .padding(bottom = queueSheetState.collapsedBound),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f),
                        ) {
                            Thumbnail(
                                sliderPositionProvider = { sliderPosition },
                                modifier = Modifier.nestedScroll(state.preUpPostDownNestedScrollConnection),
                                isPlayerExpanded = state.isExpanded
                            )
                        }

                        enrichedMetadata?.let {
                            controlsContent(it)
                        }

                        Spacer(Modifier.height(30.dp))
                    }
                }
            }
        }

        Queue(
            state = queueSheetState,
            playerBottomSheetState = state,
            navController = navController,
            backgroundColor = Color.Black,
            onBackgroundColor = ArmoryColors.Gold1,
            textBackgroundColor = textBackgroundColor,
            onShowLyrics = { lyricsSheetState.expandSoft() },
        )

        mediaMetadata?.let { metadata ->
            BottomSheet(
                state = lyricsSheetState,
                backgroundColor = Color.Unspecified,
                onDismiss = { },
                collapsedContent = {}
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            MaterialTheme.colorScheme.surface.copy(
                                alpha = lyricsSheetState.progress.coerceIn(0f, 1f)
                            )
                        )
                ) {
                    LyricsScreen(
                        mediaMetadata = metadata,
                        onBackClick = { lyricsSheetState.collapseSoft() },
                        navController = navController,
                        lyricsSyncOffset = 0,
                        modifier = modifier,
                    )
                }
            }
        }
    }
}
