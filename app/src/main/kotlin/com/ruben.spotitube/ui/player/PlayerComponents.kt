/*
 * ARMORY Project (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.ui.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Player.STATE_ENDED
import androidx.navigation.NavController
import androidx.window.core.layout.WindowWidthSizeClass
import coil3.compose.AsyncImage
import com.ruben.spotitube.AppTypography
import com.ruben.spotitube.ArmoryColors
import com.ruben.spotitube.ArmoryGradients
import com.ruben.spotitube.PlayerSliderColors
import com.ruben.spotitube.R
import com.ruben.spotitube.constants.PlayerBackgroundStyle
import com.ruben.spotitube.constants.PlayerHorizontalPadding
import com.ruben.spotitube.constants.SliderStyle
import com.ruben.spotitube.extensions.togglePlayPause
import com.ruben.spotitube.extensions.toggleRepeatMode
import com.ruben.spotitube.extensions.toggleShuffleMode
import com.ruben.spotitube.models.MediaMetadata
import com.ruben.spotitube.playback.PlayerConnection
import com.ruben.spotitube.ui.LocalLibraryStateHolder
import com.ruben.spotitube.ui.component.BottomSheetPageState
import com.ruben.spotitube.ui.component.BottomSheetState
import com.ruben.spotitube.ui.component.MenuState
import com.ruben.spotitube.ui.component.PlayerSliderTrack
import com.ruben.spotitube.ui.menu.PlayerMenu
import com.ruben.spotitube.ui.theme.PlayerBackgroundColorUtils
import com.ruben.spotitube.ui.utils.ShowMediaInfo
import com.ruben.spotitube.ui.utils.highRes
import com.ruben.spotitube.utils.makeTimeString
import com.ruben.spotitube.utils.shareItem
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin
import me.saket.squiggles.SquigglySlider

@Composable
fun PlayerTitleSection(
    mediaMetadata: MediaMetadata,
    textBackgroundColor: Color,
    navController: NavController,
    state: BottomSheetState,
    clipboardManager: ClipboardManager,
    context: Context
) {
    AnimatedContent(
        targetState = mediaMetadata.title,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "",
    ) { title ->
        Text(
            text = title,
            style = AppTypography.headlineStyle,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = textBackgroundColor,
            modifier =
                Modifier
                    .basicMarquee()
                    .combinedClickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {
                            if (mediaMetadata.album != null) {
                                state.snapTo(state.collapsedBound)
                                navController.navigate("album/${mediaMetadata.album.id}")
                            }
                        },
                        onLongClick = {
                            val clip = ClipData.newPlainText("Copied Title", title)
                            clipboardManager.setPrimaryClip(clip)
                            Toast.makeText(context, "Copied Title", Toast.LENGTH_SHORT).show()
                        }
                    ),
        )
    }

    Spacer(Modifier.height(6.dp))

    val artistsText = remember(mediaMetadata.artists) {
        mediaMetadata.artists.joinToString(separator = ", ") { artist -> artist.name }
    }

    if (artistsText.isNotBlank()) {
        Text(
            text = artistsText,
            style = AppTypography.bodyStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = textBackgroundColor,
            modifier = Modifier
                .fillMaxWidth()
                .basicMarquee()
        )
    }
}

@Composable
fun PlayerTopActions(
    mediaMetadata: MediaMetadata,
    playerConnection: PlayerConnection,
    navController: NavController,
    menuState: MenuState,
    state: BottomSheetState,
    bottomSheetPageState: BottomSheetPageState,
    context: Context,
    currentSongSaved: Boolean
) {
    val onShare = {
        shareItem(
            context,
            "song",
            mediaMetadata.id,
            mediaMetadata.title,
            mediaMetadata.artists.firstOrNull()?.name,
            mediaMetadata.thumbnailUrl
        )
    }

    val onMore = {
        menuState.show {
            PlayerMenu(
                mediaMetadata = mediaMetadata,
                navController = navController,
                playerBottomSheetState = state,
                onShowDetailsDialog = {
                    bottomSheetPageState.show {
                        ShowMediaInfo(mediaMetadata.id)
                    }
                },
                onDismiss = menuState::dismiss
            )
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onShare,
            shape = RoundedCornerShape(14.dp),
            color = ArmoryColors.Diamond2.copy(alpha = 0.12f),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(R.drawable.share),
                    contentDescription = null,
                    tint = ArmoryColors.Diamond2,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Surface(
            onClick = { playerConnection.toggleSongSaved() },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(
                        if (currentSongSaved)
                            R.drawable.favorite
                        else R.drawable.favorite_border
                    ),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // More menu button - cinematic glass card
        Surface(
            onClick = onMore,
            shape = RoundedCornerShape(14.dp),
            color = ArmoryColors.Silver3.copy(alpha = 0.18f),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(R.drawable.more_horiz),
                    contentDescription = null,
                    tint = ArmoryColors.Silver3,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun PlayerSlider(
    sliderStyle: SliderStyle,
    sliderPosition: Long?,
    position: Long,
    duration: Long,
    isPlaying: Boolean,
    onValueChange: (Long) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    StyledPlaybackSlider(
        sliderStyle = sliderStyle,
        value = (sliderPosition ?: position).toFloat(),
        valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
        onValueChange = { onValueChange(it.toLong()) },
        onValueChangeFinished = onValueChangeFinished,
        isPlaying = isPlaying,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StyledPlaybackSlider(
    sliderStyle: SliderStyle,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = PlayerSliderColors.getSliderColors()
    when (sliderStyle) {
        SliderStyle.Standard -> {
            Slider(
                value = value,
                valueRange = valueRange,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                colors = colors,
                modifier = modifier
            )
        }

        SliderStyle.Wavy, SliderStyle.Circular -> {
            SquigglySlider(
                value = value,
                valueRange = valueRange,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                colors = colors,
                modifier = modifier,
                squigglesSpec = SquigglySlider.SquigglesSpec(
                    amplitude = if (isPlaying) 2.dp else 0.dp,
                    strokeWidth = 6.dp
                )
            )
        }

        SliderStyle.Thick, SliderStyle.Simple -> {
            val trackHeight = if (sliderStyle == SliderStyle.Thick) 12.dp else 3.dp
            Slider(
                value = value,
                valueRange = valueRange,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                colors = colors,
                thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                track = { sliderState ->
                    PlayerSliderTrack(
                        sliderState = sliderState,
                        colors = colors,
                        trackHeight = trackHeight
                    )
                },
                modifier = modifier
            )
        }
    }
}

@Composable
fun PlayerTimeLabel(
    sliderPosition: Long?,
    position: Long,
    duration: Long,
    textBackgroundColor: Color,
    showRemainingTime: Boolean = false,
    modifier: Modifier = Modifier,
    centerContent: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = makeTimeString(sliderPosition ?: position),
            style = AppTypography.captionStyle,
            color = textBackgroundColor.copy(alpha = 0.8f),
            modifier = Modifier.align(Alignment.CenterStart),
        )

        if (centerContent != null) {
            Box(modifier = Modifier.align(Alignment.Center)) {
                centerContent()
            }
        }

        Text(
            text =
                if (duration != C.TIME_UNSET) {
                    if (showRemainingTime) {
                        "-" + makeTimeString((duration - (sliderPosition ?: position)).coerceAtLeast(0L))
                    } else {
                        makeTimeString(duration)
                    }
                } else {
                    ""
                },
            style = AppTypography.captionStyle,
            color = textBackgroundColor.copy(alpha = 0.8f),
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

@Composable
fun PlayerPlaybackControls(
    playbackState: Int,
    isPlaying: Boolean,
    isLoading: Boolean,
    repeatMode: Int,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    playerConnection: PlayerConnection,
    horizontalPadding: Dp
) {
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsStateWithLifecycle()

    val togglePlayback = {
        if (playbackState == STATE_ENDED) {
            playerConnection.player.seekTo(0, 0)
            playerConnection.player.playWhenReady = true
        } else {
            playerConnection.player.togglePlayPause()
        }
    }

    fun playPauseIcon(playbackState: Int, isPlaying: Boolean): Int {
        return when {
            playbackState == STATE_ENDED -> R.drawable.replay
            isPlaying -> R.drawable.pause
            else -> R.drawable.play
        }
    }

    val repeatIcon = if (repeatMode == Player.REPEAT_MODE_ONE) R.drawable.repeat_one else R.drawable.repeat

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
    ) {
        val baseLarge = 56.dp
        val baseSmall = 46.dp
        val baseGap = 12.dp
        val baseLargeIcon = 28.dp
        val baseSmallIcon = 22.dp
        val baseLargeRadius = 18.dp
        val baseSmallRadius = 16.dp
        val centerSize = 88.dp
        val centerPadding = 40.dp
        val sideTotal = (maxWidth - centerSize - centerPadding) / 2f
        val scale =
            ((sideTotal - baseGap) / (baseLarge + baseSmall)).coerceAtMost(1f).coerceAtLeast(0.6f)
        val large = baseLarge * scale
        val small = baseSmall * scale
        val gap = baseGap * scale
        val largeIcon = baseLargeIcon * scale
        val smallIcon = baseSmallIcon * scale
        val largeRadius = baseLargeRadius * scale
        val smallRadius = baseSmallRadius * scale

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(small)
                        .clip(RoundedCornerShape(smallRadius))
                        .background(
                            brush = ArmoryGradients.MetallicCopper,
                            alpha = if (shuffleModeEnabled) 1f else 0.75f
                        )
                        .clickable {
                            playerConnection.player.toggleShuffleMode()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.shuffle),
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(smallIcon)
                    )
                }

                Spacer(modifier = Modifier.width(gap))

                Box(
                    modifier = Modifier
                        .size(large)
                        .clip(RoundedCornerShape(largeRadius))
                        .background(
                            brush = ArmoryGradients.MetallicSilver,
                            alpha = if (canSkipPrevious) 1f else 0.6f
                        )
                        .clickable(enabled = canSkipPrevious) { playerConnection.seekToPrevious() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.skip_previous),
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(largeIcon)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .size(88.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(brush = ArmoryGradients.MetallicGold)
                    .clickable(onClick = togglePlayback),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularWavyProgressIndicator(
                        modifier = Modifier.size(40.dp),
                        color = Color.Black,
                    )
                } else {
                    Icon(
                        painter = painterResource(playPauseIcon(playbackState, isPlaying)),
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(large)
                        .clip(RoundedCornerShape(largeRadius))
                        .background(
                            brush = ArmoryGradients.MetallicSilver,
                            alpha = if (canSkipNext) 1f else 0.6f
                        )
                        .clickable(enabled = canSkipNext) { playerConnection.seekToNext() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.skip_next),
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(largeIcon)
                    )
                }

                Spacer(modifier = Modifier.width(gap))

                Box(
                    modifier = Modifier
                        .size(small)
                        .clip(RoundedCornerShape(smallRadius))
                        .background(
                            brush = ArmoryGradients.MetallicCopper,
                            alpha = if (repeatMode != Player.REPEAT_MODE_OFF) 1f else 0.75f
                        )
                        .clickable { playerConnection.player.toggleRepeatMode() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(repeatIcon),
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(smallIcon)
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerControlsContent(
    mediaMetadata: MediaMetadata,
    sliderStyle: SliderStyle,
    playbackState: Int,
    isPlaying: Boolean,
    isLoading: Boolean,
    repeatMode: Int,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    sliderPosition: Long?,
    position: Long,
    duration: Long,
    playerConnection: PlayerConnection,
    navController: NavController,
    state: BottomSheetState,
    menuState: MenuState,
    bottomSheetPageState: BottomSheetPageState,
    clipboardManager: ClipboardManager,
    context: Context,
    onSliderValueChange: (Long) -> Unit,
    onSliderValueChangeFinished: () -> Unit,
) {
    val libraryStateHolder = LocalLibraryStateHolder.current
    val currentSongSaved by libraryStateHolder.isSavedSong(mediaMetadata.id).collectAsStateWithLifecycle(initialValue = false)

    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val isCompact = windowSizeClass.windowWidthSizeClass == WindowWidthSizeClass.COMPACT
    val horizontalPadding = if (isCompact) 16.dp else PlayerHorizontalPadding

    val goldColor = ArmoryColors.Gold1

    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            PlayerTitleSection(
                mediaMetadata = mediaMetadata,
                textBackgroundColor = goldColor,
                navController = navController,
                state = state,
                clipboardManager = clipboardManager,
                context = context
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        PlayerTopActions(
            mediaMetadata = mediaMetadata,
            playerConnection = playerConnection,
            navController = navController,
            menuState = menuState,
            state = state,
            bottomSheetPageState = bottomSheetPageState,
            context = context,
            currentSongSaved = currentSongSaved
        )
    }

    Spacer(Modifier.height(12.dp))

    PlayerSlider(
        sliderStyle = sliderStyle,
        sliderPosition = sliderPosition,
        position = position,
        duration = duration,
        isPlaying = isPlaying,
        onValueChange = onSliderValueChange,
        onValueChangeFinished = onSliderValueChangeFinished,
        modifier = Modifier.padding(horizontal = horizontalPadding)
    )

    Spacer(Modifier.height(4.dp))

    PlayerTimeLabel(
        sliderPosition = sliderPosition,
        position = position,
        duration = duration,
        textBackgroundColor = goldColor,
        showRemainingTime = false,
        modifier = Modifier.padding(horizontal = horizontalPadding + 4.dp),
        centerContent = null
    )

    Spacer(Modifier.height(12.dp))

    PlayerPlaybackControls(
        playbackState = playbackState,
        isPlaying = isPlaying,
        isLoading = isLoading,
        repeatMode = repeatMode,
        canSkipPrevious = canSkipPrevious,
        canSkipNext = canSkipNext,
        playerConnection = playerConnection,
        horizontalPadding = horizontalPadding
    )
}

@Composable
private fun BlurredThumbnail(
    thumbnailUrl: String,
    shouldApplyBlur: Boolean,
    effectiveBlurRadius: Float
) {
    AsyncImage(
        model = thumbnailUrl.highRes(),
        contentDescription = "Blurred background",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().let {
            if (shouldApplyBlur) it.blur(radius = effectiveBlurRadius.dp) else it
        }
    )
}

@Composable
fun PlayerBackground(
    playerBackground: PlayerBackgroundStyle,
    mediaMetadata: MediaMetadata?,
    gradientColors: List<Color>,
    disableBlur: Boolean,
    blurRadius: Float,
    playerCustomImageUri: String,
    playerCustomBlur: Float,
    playerCustomContrast: Float,
    playerCustomBrightness: Float
) {
    val effectiveBlurRadius = blurRadius.coerceIn(0f, 48f)
    val shouldApplyBlur = !disableBlur && effectiveBlurRadius > 0f
    Box(modifier = Modifier.fillMaxSize()) {
        when (playerBackground) {
            PlayerBackgroundStyle.BLUR -> {
                AnimatedContent(
                    targetState = mediaMetadata?.thumbnailUrl,
                    transitionSpec = {
                        fadeIn(tween(1000)) togetherWith fadeOut(tween(1000))
                    },
                    label = ""
                ) { thumbnailUrl ->
                    if (thumbnailUrl != null) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            BlurredThumbnail(
                                thumbnailUrl = thumbnailUrl,
                                shouldApplyBlur = shouldApplyBlur,
                                effectiveBlurRadius = effectiveBlurRadius
                            )
                            val overlayStops = remember(gradientColors) {
                                PlayerBackgroundColorUtils.buildBlurOverlayStops(gradientColors)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(colorStops = overlayStops))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(ArmoryColors.SurfaceBlack.copy(alpha = 0.15f))
                            )
                        }
                    }
                }
            }

            PlayerBackgroundStyle.GRADIENT -> {
                AnimatedContent(
                    targetState = gradientColors,
                    transitionSpec = {
                        fadeIn(tween(1000)) togetherWith fadeOut(tween(1000))
                    },
                    label = ""
                ) { colors ->
                    if (colors.isNotEmpty()) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            val gradientColorStops = remember(colors) {
                                if (colors.size >= 3) {
                                    arrayOf(
                                        0.0f to colors[0].copy(alpha = 0.85f),
                                        0.5f to colors[1].copy(alpha = 0.65f),
                                        1.0f to ArmoryColors.SurfaceBlack.copy(alpha = 0.95f)
                                    )
                                } else {
                                    arrayOf(
                                        0.0f to colors[0].copy(alpha = 0.8f),
                                        0.6f to colors[0].copy(alpha = 0.45f),
                                        1.0f to ArmoryColors.SurfaceBlack
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(colorStops = gradientColorStops))
                            )
                            // Keep a gentle dark overlay to ensure text contrast on bright artwork
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.18f))
                            )
                        }
                    }
                }
            }

            PlayerBackgroundStyle.COLORING -> {
                AnimatedContent(
                    targetState = gradientColors,
                    transitionSpec = {
                        fadeIn(tween(1000)) togetherWith fadeOut(tween(1000))
                    },
                    label = ""
                ) { colors ->
                    if (colors.isNotEmpty()) {
                        val baseColor = PlayerBackgroundColorUtils.ensureComfortableColor(colors.first())
                        val gradientStops = remember(baseColor) {
                            PlayerBackgroundColorUtils.buildColoringStops(baseColor)
                        }
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.fillMaxSize().background(baseColor))
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(colorStops = gradientStops))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.25f))
                            )
                        }
                    }
                }
            }

            PlayerBackgroundStyle.BLUR_GRADIENT -> {
                AnimatedContent(
                    targetState = mediaMetadata?.thumbnailUrl,
                    transitionSpec = {
                        fadeIn(tween(1000)) togetherWith fadeOut(tween(1000))
                    },
                    label = ""
                ) { thumbnailUrl ->
                    if (thumbnailUrl != null) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            BlurredThumbnail(
                                thumbnailUrl = thumbnailUrl,
                                shouldApplyBlur = shouldApplyBlur,
                                effectiveBlurRadius = effectiveBlurRadius
                            )
                            val gradientColorStops = remember(gradientColors) {
                                PlayerBackgroundColorUtils.buildBlurGradientStops(gradientColors)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(colorStops = gradientColorStops))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.05f))
                            )
                        }
                    }
                }
            }

            PlayerBackgroundStyle.CUSTOM -> {
                AnimatedContent(
                    targetState = playerCustomImageUri,
                    transitionSpec = {
                        fadeIn(tween(1000)) togetherWith fadeOut(tween(1000))
                    },
                    label = ""
                ) { uri ->
                    if (uri.isNotBlank()) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            val cm = remember(playerCustomContrast, playerCustomBrightness) {
                                val t = (1f - playerCustomContrast) * 128f + (playerCustomBrightness - 1f) * 255f
                                val matrix = floatArrayOf(
                                    playerCustomContrast, 0f, 0f, 0f, t,
                                    0f, playerCustomContrast, 0f, 0f, t,
                                    0f, 0f, playerCustomContrast, 0f, t,
                                    0f, 0f, 0f, 1f, 0f,
                                )
                                ColorMatrix(matrix)
                            }

                            val modelUri = remember(uri) { uri.toUri() }
                            val effectiveCustomBlur = playerCustomBlur.coerceIn(0f, 48f)

                            AsyncImage(
                                model = modelUri,
                                contentDescription = "Custom background",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().let {
                                    if (disableBlur) it else it.blur(radius = effectiveCustomBlur.dp)
                                },
                                colorFilter = ColorFilter.colorMatrix(cm)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.4f))
                            )
                        }
                    }
                }
            }

            PlayerBackgroundStyle.GLOW -> {
                AnimatedContent(
                    targetState = gradientColors,
                    transitionSpec = {
                        fadeIn(tween(1200)) togetherWith fadeOut(tween(1200))
                    },
                    label = ""
                ) { colors ->
                    if (colors.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithCache {
                                    val width = size.width
                                    val height = size.height

                                    // Use a dark base, but the gradients will cover most of it
                                    val baseColor = Color(0xFF050505)

                                    // Extract up to 6 colors
                                    val color1 = colors.getOrElse(0) { Color.DarkGray }
                                    val color2 = colors.getOrElse(1) { color1 }
                                    val color3 = colors.getOrElse(2) { color2 }
                                    val color4 = colors.getOrElse(3) { color1 }
                                    val color5 = colors.getOrElse(4) { color2 }
                                    val color6 = colors.getOrElse(5) { color3 }

                                    // Top-Left Large Glow (Primary)
                                    val brush1 = Brush.radialGradient(
                                        colors = listOf(
                                            color1.copy(alpha = 0.8f),
                                            color1.copy(alpha = 0.5f),
                                            Color.Transparent
                                        ),
                                        center = Offset(width * 0.2f, height * 0.25f),
                                        radius = width * 1.2f
                                    )

                                    // Bottom-Right Large Glow (Secondary)
                                    val brush2 = Brush.radialGradient(
                                        colors = listOf(
                                            color2.copy(alpha = 0.75f),
                                            color2.copy(alpha = 0.45f),
                                            Color.Transparent
                                        ),
                                        center = Offset(width * 0.85f, height * 0.8f),
                                        radius = width * 1.1f
                                    )

                                    // Top-Right Glow (Tertiary)
                                    val brush3 = Brush.radialGradient(
                                        colors = listOf(
                                            color3.copy(alpha = 0.7f),
                                            color3.copy(alpha = 0.4f),
                                            Color.Transparent
                                        ),
                                        center = Offset(width * 0.9f, height * 0.15f),
                                        radius = width * 1.0f
                                    )

                                    // Bottom-Left (Quaternary)
                                    val brush4 = Brush.radialGradient(
                                        colors = listOf(
                                            color4.copy(alpha = 0.65f),
                                            color4.copy(alpha = 0.35f),
                                            Color.Transparent
                                        ),
                                        center = Offset(width * 0.1f, height * 0.9f),
                                        radius = width * 1.0f
                                    )

                                    // Top-Center (Quinary)
                                    val brush5 = Brush.radialGradient(
                                        colors = listOf(
                                            color5.copy(alpha = 0.6f),
                                            color5.copy(alpha = 0.3f),
                                            Color.Transparent
                                        ),
                                        center = Offset(width * 0.5f, height * 0.1f),
                                        radius = width * 0.9f
                                    )

                                    // Bottom-Center (Senary)
                                    val brush6 = Brush.radialGradient(
                                        colors = listOf(
                                            color6.copy(alpha = 0.6f),
                                            color6.copy(alpha = 0.3f),
                                            Color.Transparent
                                        ),
                                        center = Offset(width * 0.5f, height * 0.95f),
                                        radius = width * 0.9f
                                    )

                                    onDrawBehind {
                                        drawRect(color = baseColor)
                                        drawRect(brush = brush1)
                                        drawRect(brush = brush2)
                                        drawRect(brush = brush3)
                                        drawRect(brush = brush4)
                                        drawRect(brush = brush5)
                                        drawRect(brush = brush6)
                                    }
                                }
                        )
                    }
                }
            }

            PlayerBackgroundStyle.GLOW_ANIMATED -> {
                AnimatedContent(
                    targetState = gradientColors,
                    transitionSpec = {
                        fadeIn(tween(1200)) togetherWith fadeOut(tween(1200))
                    },
                    label = "GlowAnimatedContent"
                ) { colors ->
                    if (colors.isNotEmpty()) {
                        val infiniteTransition = rememberInfiniteTransition(label = "GlowAnimation")

                        val progress by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(20000, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "glowProgress"
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawBehind {
                                    val currentProgress = progress
                                    fun rotatedColorAt(index: Int): Color {
                                        val size = colors.size
                                        val idx = index.toFloat() + currentProgress * size
                                        val a = floor(idx).toInt() % size
                                        val b = (a + 1) % size
                                        val frac = idx - floor(idx)
                                        return lerp(colors[a], colors[b], frac)
                                    }

                                    fun oscillate(min: Float, max: Float, phase: Float): Float {
                                        val v = sin(2f * PI.toFloat() * (currentProgress + phase))
                                        return min + (max - min) * ((v + 1f) * 0.5f)
                                    }

                                    val color1 = rotatedColorAt(0)
                                    val color2 = rotatedColorAt(1)
                                    val color3 = rotatedColorAt(2)
                                    val color4 = rotatedColorAt(3)
                                    val color5 = rotatedColorAt(4)
                                    val color6 = rotatedColorAt(5)

                                    val o1x = oscillate(0.0f, 1.0f, 0.00f)
                                    val o1y = oscillate(0.0f, 0.5f, 0.07f)
                                    val r1 = oscillate(0.8f, 1.6f, 0.12f)

                                    val o2x = oscillate(1.0f, 0.0f, 0.2f)
                                    val o2y = oscillate(0.5f, 1.0f, 0.25f)
                                    val r2 = oscillate(0.7f, 1.5f, 0.18f)

                                    val o3x = oscillate(0.2f, 0.8f, 0.33f)
                                    val o3y = oscillate(0.8f, 0.2f, 0.36f)
                                    val r3 = oscillate(0.6f, 1.4f, 0.18f)

                                    val o4x = oscillate(0.3f, 0.7f, 0.44f)
                                    val o4y = oscillate(0.2f, 0.8f, 0.41f)
                                    val r4 = oscillate(0.9f, 1.7f, 0.47f)

                                    val o5x = oscillate(0.4f, 0.6f, 0.55f)
                                    val o5y = oscillate(0.0f, 1.0f, 0.51f)
                                    val r5 = oscillate(0.7f, 1.5f, 0.58f)

                                    val o6x = oscillate(0.0f, 1.0f, 0.66f)
                                    val o6y = oscillate(0.5f, 0.7f, 0.62f)
                                    val r6 = oscillate(0.8f, 1.8f, 0.69f)

                                    val width = size.width
                                    val height = size.height
                                    val baseColor = Color(0xFF050505)

                                    val brush1 = Brush.radialGradient(
                                        colors = listOf(color1.copy(alpha = 0.85f), color1.copy(alpha = 0.5f), Color.Transparent),
                                        center = Offset(width * o1x, height * o1y),
                                        radius = width * r1
                                    )
                                    val brush2 = Brush.radialGradient(
                                        colors = listOf(color2.copy(alpha = 0.8f), color2.copy(alpha = 0.45f), Color.Transparent),
                                        center = Offset(width * o2x, height * o2y),
                                        radius = width * r2
                                    )
                                    val brush3 = Brush.radialGradient(
                                        colors = listOf(color3.copy(alpha = 0.75f), color3.copy(alpha = 0.4f), Color.Transparent),
                                        center = Offset(width * o3x, height * o3y),
                                        radius = width * r3
                                    )
                                    val brush4 = Brush.radialGradient(
                                        colors = listOf(color4.copy(alpha = 0.7f), color4.copy(alpha = 0.35f), Color.Transparent),
                                        center = Offset(width * o4x, height * o4y),
                                        radius = width * r4
                                    )
                                    val brush5 = Brush.radialGradient(
                                        colors = listOf(color5.copy(alpha = 0.65f), color5.copy(alpha = 0.3f), Color.Transparent),
                                        center = Offset(width * o5x, height * o5y),
                                        radius = width * r5
                                    )
                                    val brush6 = Brush.radialGradient(
                                        colors = listOf(color6.copy(alpha = 0.6f), color6.copy(alpha = 0.25f), Color.Transparent),
                                        center = Offset(width * o6x, height * o6y),
                                        radius = width * r6
                                    )

                                    drawRect(color = baseColor)
                                    drawRect(brush = brush1)
                                    drawRect(brush = brush2)
                                    drawRect(brush = brush3)
                                    drawRect(brush = brush4)
                                    drawRect(brush = brush5)
                                    drawRect(brush = brush6)
                                }
                        )
                    }
                }
            }

            else -> {
                // DEFAULT or other modes - no background
            }
        }
    }
}
