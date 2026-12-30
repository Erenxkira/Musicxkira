package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.data.model.AnimationMode
import com.example.data.model.AppSettings
import com.example.data.model.ArtworkStyle
import com.example.data.model.AudioFormatInfo
import com.example.data.model.LyricLine
import com.example.data.model.LyricsAlignment
import com.example.data.model.LyricsAnimationStyle
import com.example.data.model.LyricsState
import com.example.data.model.MusicSourceType
import com.example.data.model.RepeatModeOption
import com.example.data.model.Track
import com.example.data.model.formatMillis
import com.example.data.model.formatReleaseDate
import com.example.data.repository.DownloadProgress
import com.example.data.repository.DownloadStatus
import com.example.ui.theme.rememberKiraHaptics
import kotlinx.coroutines.delay
import com.example.playback.PlaybackUiState
import com.example.ui.components.AnimatedFavoriteButton
import com.example.ui.components.GlassEmptyOrErrorState
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassShimmerBox
import com.example.ui.components.LiquidAmbientBackground
import com.example.ui.components.TrackArtworkImage
import com.example.ui.components.YouTubeEmbedPlayer
import com.example.ui.components.YouTubePlayerController
import com.example.ui.components.springPress
import com.example.ui.theme.LocalAnimationMode
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.TabularTimestampStyle

@Composable
fun NowPlayingSheet(
    playbackState: PlaybackUiState,
    lyricsState: LyricsState,
    settings: AppSettings,
    isFavorite: Boolean,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onRetryLyrics: () -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onClearQueue: () -> Unit,
    isVideoScreenVisible: Boolean = true,
    youtubeController: YouTubePlayerController = remember { YouTubePlayerController() },
    onYouTubePlaybackStateChange: (Boolean, Boolean) -> Unit = { _, _ -> },
    onYouTubeProgressChange: (Long, Long) -> Unit = { _, _ -> },
    onYouTubeVideoEnded: () -> Unit = {},
    onYouTubeError: (String) -> Unit = {},
    isDownloaded: Boolean = false,
    downloadProgress: DownloadProgress? = null,
    onDownloadTrack: (Track) -> Unit = {},
    onCancelDownload: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val track = playbackState.currentTrack ?: return
    val glass = LocalGlassTokens.current
    val reducedMotion = LocalReducedMotion.current
    val haptic = rememberKiraHaptics()
    val view = LocalView.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Track/Video, 1=Lyrics, 2=Queue
    var showVideoMode by remember(track.id) { mutableStateOf(track.isYouTube && settings.videoModeEnabled) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var lyricsControlsVisible by remember { mutableStateOf(true) }

    // Keep screen on & hide system bars when viewing Lyrics (always restored on exit)
    val onLyricsPage = selectedTab == 1 && settings.lyricsEnabled
    androidx.compose.runtime.DisposableEffect(
        onLyricsPage,
        settings.lyricsKeepScreenOn,
        settings.lyricsHideStatusBar,
        settings.lyricsHideNavBar,
        isVideoScreenVisible,
    ) {
        val window = (view.context as? android.app.Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevKeepOn = view.keepScreenOn
        if (onLyricsPage && isVideoScreenVisible) {
            if (settings.lyricsKeepScreenOn) view.keepScreenOn = true
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (settings.lyricsHideStatusBar) {
                controller?.hide(WindowInsetsCompat.Type.statusBars())
            }
            if (settings.lyricsHideNavBar) {
                controller?.hide(WindowInsetsCompat.Type.navigationBars())
            }
        }
        onDispose {
            view.keepScreenOn = prevKeepOn
            controller?.show(WindowInsetsCompat.Type.statusBars())
            controller?.show(WindowInsetsCompat.Type.navigationBars())
        }
    }

    // "Lyrics take the screen": auto-hide header & dock after 3.5s on Lyrics page
    LaunchedEffect(onLyricsPage, settings.lyricsTakeScreen, lyricsControlsVisible) {
        if (onLyricsPage && settings.lyricsTakeScreen && lyricsControlsVisible) {
            delay(3_500L)
            lyricsControlsVisible = false
        } else if (!onLyricsPage || !settings.lyricsTakeScreen) {
            lyricsControlsVisible = true
        }
    }

    // Always land on Video view when opening a YouTube music video so the player is visible
    LaunchedEffect(track.id, track.isYouTube, settings.videoModeEnabled) {
        if (track.isYouTube && settings.videoModeEnabled) {
            selectedTab = 0
            showVideoMode = true
        } else {
            showVideoMode = false
        }
    }

    // Pause YouTube whenever user leaves Track tab or switches away from Video mode
    LaunchedEffect(selectedTab, showVideoMode, isVideoScreenVisible, track.isYouTube) {
        if (track.isYouTube && (!isVideoScreenVisible || selectedTab != 0 || !showVideoMode)) {
            youtubeController.pause()
        }
    }

    LaunchedEffect(settings.lyricsEnabled) {
        if (!settings.lyricsEnabled && selectedTab == 1) {
            selectedTab = 0
        }
    }

    BackHandler(onBack = {
        if (selectedTab != 0) selectedTab = 0 else onCollapse()
    })

    val animatedDragY by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "dragDismiss",
    )

    LiquidAmbientBackground(
        intensity = 1.25f,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { translationY = animatedDragY.coerceAtLeast(0f) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp)
                .align(Alignment.TopCenter)
                .widthIn(max = 560.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Drag handle + Header (full subtitle on Track view, compact mini-header on Lyrics/Queue!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffsetY > 180f) {
                                    onCollapse()
                                }
                                dragOffsetY = 0f
                            },
                            onDragCancel = { dragOffsetY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                if (dragAmount > 0f || dragOffsetY > 0f) {
                                    dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                                }
                            },
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                if (lyricsControlsVisible) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)),
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (selectedTab == 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onCollapse,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("collapse_now_playing_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.cd_collapse_player),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.np_playing_from, track.sourceName),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { onAddToPlaylist(track) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("now_playing_add_playlist_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                contentDescription = stringResource(R.string.cd_add_to_playlist),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                } else {
                    // Compact mini-header matching Screenshots 12 & 13!
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TrackArtworkImage(
                            artworkUrl = track.artworkSmallUrl ?: track.artworkUrl,
                            contentDescription = track.title,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .size(46.dp)
                                .clickable { selectedTab = 0 },
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTab = 0 },
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (track.isVerified) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "Verified artist",
                                        tint = glass.accentGlow.copy(alpha = 1f),
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                        AnimatedFavoriteButton(
                            isFavorite = isFavorite,
                            onToggle = { onToggleFavorite(track) },
                            iconSize = 22.dp,
                            testTag = "np_compact_favorite_button",
                        )
                        IconButton(onClick = { showDetailsDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = stringResource(R.string.np_cd_details),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                    } else {
                        fadeIn(tween(240)) togetherWith fadeOut(tween(160))
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "nowPlayingTab",
            ) { tab ->
                when (tab) {
                    0 -> TrackPlayerTab(
                        track = track,
                        playbackState = playbackState,
                        lyricsState = lyricsState,
                        lyricsEnabled = settings.lyricsEnabled,
                        artworkStyle = settings.artworkStyle,
                        videoModeEnabled = settings.videoModeEnabled,
                        expandVideoWhilePlaying = settings.expandVideoWhilePlaying,
                        isFavorite = isFavorite,
                        showVideoMode = showVideoMode,
                        onSelectVideoMode = {
                            haptic()
                            showVideoMode = it
                        },
                        isVideoVisible = isVideoScreenVisible && selectedTab == 0 && showVideoMode,
                        youtubeController = youtubeController,
                        onYouTubePlaybackStateChange = onYouTubePlaybackStateChange,
                        onYouTubeProgressChange = onYouTubeProgressChange,
                        onYouTubeVideoEnded = onYouTubeVideoEnded,
                        onYouTubeError = onYouTubeError,
                        onTogglePlayPause = {
                            haptic()
                            onTogglePlayPause()
                        },
                        onSeekTo = onSeekTo,
                        onNext = {
                            haptic()
                            onNext()
                        },
                        onPrevious = {
                            haptic()
                            onPrevious()
                        },
                        onToggleFavorite = {
                            haptic()
                            onToggleFavorite(track)
                        },
                        onOpenLyrics = {
                            if (settings.lyricsEnabled) {
                                haptic()
                                selectedTab = 1
                            }
                        },
                        onOpenDetails = { showDetailsDialog = true },
                        isDownloaded = isDownloaded,
                        downloadProgress = downloadProgress,
                        onDownloadClick = { onDownloadTrack(track) },
                        onCancelDownload = { onCancelDownload(track.id) },
                    )

                    1 -> if (settings.lyricsEnabled) {
                        SyncedLyricsTab(
                            lyricsState = lyricsState,
                            positionMs = playbackState.positionMs,
                            textSizeSp = settings.lyricsTextSizeSp,
                            alignment = settings.lyricsAlignment,
                            syncedEnabled = settings.syncedLyricsEnabled,
                            animationStyle = settings.lyricsAnimation,
                            glowOnActiveLine = settings.lyricsGlow,
                            blurUnfocused = settings.lyricsBlurUnfocused,
                            onSurfaceTap = {
                                if (settings.lyricsTakeScreen) {
                                    lyricsControlsVisible = !lyricsControlsVisible
                                }
                            },
                            onSeekTo = { pos ->
                                haptic()
                                onSeekTo(pos)
                            },
                            onRetry = onRetryLyrics,
                        )
                    } else {
                        GlassEmptyOrErrorState(
                            icon = Icons.Rounded.Lyrics,
                            title = stringResource(R.string.settings_lyrics_disabled_title),
                            body = stringResource(R.string.settings_lyrics_disabled_body),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    else -> QueueManagerTab(
                        queue = playbackState.queue,
                        currentIndex = playbackState.currentIndex,
                        isPlaying = playbackState.isPlaying,
                        onJumpTo = onPlayQueueIndex,
                        onRemove = onRemoveFromQueue,
                        onMove = onMoveQueueItem,
                        onClear = onClearQueue,
                    )
                }
            }

            // Bottom dock (auto-hides during immersive Lyrics when "Lyrics take the screen" is on)
            if (lyricsControlsVisible) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (selectedTab == 1) MaterialTheme.colorScheme.onSurface else glass.pillFill,
                    onClick = {
                        if (settings.lyricsEnabled) {
                            selectedTab = if (selectedTab == 1) 0 else 1
                        }
                    },
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("np_tab_lyrics"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = stringResource(R.string.tab_lyrics),
                            tint = if (selectedTab == 1) {
                                MaterialTheme.colorScheme.surface
                            } else if (settings.lyricsEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            },
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                // Center segmented pill
                Surface(
                    shape = CircleShape,
                    color = glass.pillFill,
                    modifier = Modifier.height(50.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    ) {
                        IconButton(
                            onClick = onToggleShuffle,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("np_shuffle_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = stringResource(R.string.cd_shuffle),
                                tint = if (playbackState.shuffleEnabled) {
                                    glass.accentGlow.copy(alpha = 1f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = onCycleRepeat,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("np_repeat_button"),
                        ) {
                            Icon(
                                imageVector = if (playbackState.repeatMode == RepeatModeOption.ONE) {
                                    Icons.Rounded.RepeatOne
                                } else {
                                    Icons.Rounded.Repeat
                                },
                                contentDescription = stringResource(R.string.cd_repeat),
                                tint = if (playbackState.repeatMode != RepeatModeOption.OFF) {
                                    glass.accentGlow.copy(alpha = 1f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = { showDetailsDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("np_details_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = stringResource(R.string.np_cd_details),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (selectedTab == 2) MaterialTheme.colorScheme.onSurface else glass.pillFill,
                    onClick = { selectedTab = if (selectedTab == 2) 0 else 2 },
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("np_tab_queue"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = stringResource(R.string.tab_queue),
                            tint = if (selectedTab == 2) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            }
        }
    }

    if (showDetailsDialog) {
        TrackDetailsDialog(
            track = track,
            effectiveDurationMs = playbackState.effectiveDurationMs,
            audioFormat = playbackState.audioFormat,
            onDismiss = { showDetailsDialog = false },
        )
    }
}

@Composable
private fun TrackPlayerTab(
    track: Track,
    playbackState: PlaybackUiState,
    lyricsState: LyricsState,
    lyricsEnabled: Boolean,
    artworkStyle: ArtworkStyle,
    videoModeEnabled: Boolean,
    expandVideoWhilePlaying: Boolean,
    isFavorite: Boolean,
    showVideoMode: Boolean,
    onSelectVideoMode: (Boolean) -> Unit,
    isVideoVisible: Boolean,
    youtubeController: YouTubePlayerController,
    onYouTubePlaybackStateChange: (Boolean, Boolean) -> Unit,
    onYouTubeProgressChange: (Long, Long) -> Unit,
    onYouTubeVideoEnded: () -> Unit,
    onYouTubeError: (String) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenDetails: () -> Unit,
    isDownloaded: Boolean = false,
    downloadProgress: DownloadProgress? = null,
    onDownloadClick: () -> Unit = {},
    onCancelDownload: () -> Unit = {},
) {
    val glass = LocalGlassTokens.current
    val animMode = LocalAnimationMode.current
    val reducedMotion = LocalReducedMotion.current
    val scrollState = rememberScrollState()

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }

    val durationMs = playbackState.effectiveDurationMs
    val currentSliderFraction = if (isScrubbing) {
        scrubValue
    } else if (durationMs > 0L) {
        (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayedPositionMs = if (isScrubbing && durationMs > 0L) {
        (scrubValue * durationMs).toLong()
    } else {
        playbackState.positionMs
    }

    val playScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying && !reducedMotion) 1f else if (animMode == AnimationMode.OFF) 1f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "artPlayingScale",
    )

    val discRotation = if (artworkStyle == ArtworkStyle.SPINNING_DISC && playbackState.isPlaying && animMode != AnimationMode.OFF) {
        val infiniteTransition = rememberInfiniteTransition(label = "discSpin")
        val angle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (animMode == AnimationMode.REDUCED) 24_000 else 12_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "discAngle",
        )
        angle
    } else {
        0f
    }

    val artShape = when (artworkStyle) {
        ArtworkStyle.SQUARE -> RoundedCornerShape(8.dp)
        ArtworkStyle.ROUNDED -> RoundedCornerShape(26.dp)
        ArtworkStyle.SPINNING_DISC -> CircleShape
    }

    val qualityLabel = remember(track, playbackState.audioFormat, isDownloaded) {
        val codec = playbackState.audioFormat.codec?.takeIf { it.isNotBlank() }
        val kbps = playbackState.audioFormat.bitrateKbps?.takeIf { it > 0 }?.let { "$it kbps" }
        val src = when {
            isDownloaded -> "Offline"
            track.isPreview -> "${track.sourceName} · 30s Preview"
            else -> track.sourceName
        }
        listOfNotNull(src, codec, kbps).joinToString(" · ")
    }
    val canDownload = !track.isYouTube && !track.isLiveStream && !track.isPreview && track.sourceType != MusicSourceType.LOCAL

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(top = 6.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Artwork OR uncovered official YouTube IFrame Player (>= 200x200dp)
        val ytVideoId = track.youtubeVideoId
        if (showVideoMode && track.isYouTube && ytVideoId != null) {
            val videoWidthFrac by animateFloatAsState(
                targetValue = if (expandVideoWhilePlaying && playbackState.isPlaying) 1f else 0.96f,
                animationSpec = tween(260),
                label = "videoExpandWidth",
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(videoWidthFrac)
                    .clip(RoundedCornerShape(if (expandVideoWhilePlaying && playbackState.isPlaying) 16.dp else 22.dp))
                    .background(Color.Black),
            ) {
                YouTubeEmbedPlayer(
                    videoId = ytVideoId,
                    isVisibleAndActive = isVideoVisible,
                    controller = youtubeController,
                    onPlaybackStateChange = onYouTubePlaybackStateChange,
                    onProgressChange = onYouTubeProgressChange,
                    onVideoEnded = onYouTubeVideoEnded,
                    onError = onYouTubeError,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.youtube_embed_notice),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        } else if (showVideoMode && !track.isYouTube) {
            // Audio-only track notice when user taps Video toggle
            GlassPanel(
                shape = RoundedCornerShape(26.dp),
                elevated = true,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .aspectRatio(1f),
                contentPadding = PaddingValues(24.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SmartDisplay,
                        contentDescription = null,
                        tint = glass.accentGlow.copy(alpha = 1f),
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.np_video_unavailable_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.np_video_unavailable_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            AnimatedContent(
                targetState = track,
                transitionSpec = {
                    if (animMode == AnimationMode.OFF) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else if (reducedMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                    } else {
                        (scaleIn(initialScale = 0.90f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                            fadeIn(tween(300))) togetherWith fadeOut(tween(160))
                    }
                },
                label = "nowPlayingArtwork",
            ) { current ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            scaleX = playScale
                            scaleY = playScale
                            rotationZ = discRotation
                        }
                        .shadow(
                            elevation = 24.dp,
                            shape = artShape,
                            ambientColor = glass.ambientPrimary,
                            spotColor = glass.ambientPrimary,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    TrackArtworkImage(
                        artworkUrl = current.artworkUrl ?: current.artworkSmallUrl,
                        contentDescription = "${current.title} ${stringResource(R.string.cd_album_art)}",
                        modifier = Modifier.fillMaxSize(),
                        shape = artShape,
                    )
                    if (artworkStyle == ArtworkStyle.SPINNING_DISC) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(2.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                        )
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.38f))
                                .border(2.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.background),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Song | Video pill toggle (only shown when Video mode setting is enabled)
        if (videoModeEnabled || track.isYouTube) {
            Surface(
                shape = CircleShape,
                color = glass.pillFill,
                modifier = Modifier.height(44.dp),
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ModeSegmentButton(
                        label = stringResource(R.string.np_mode_song),
                        selected = !showVideoMode,
                        onClick = { onSelectVideoMode(false) },
                    )
                    ModeSegmentButton(
                        label = stringResource(R.string.np_mode_video),
                        selected = showVideoMode,
                        onClick = { onSelectVideoMode(true) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Left-aligned Title + Artist + circular Heart / More buttons (Screenshot 14)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (track.isVerified) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Verified artist",
                            tint = glass.accentGlow.copy(alpha = 1f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                if (!track.albumName.isNullOrBlank()) {
                    Text(
                        text = track.albumName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (canDownload) {
                val isActiveDl = downloadProgress != null &&
                    (downloadProgress.status == DownloadStatus.QUEUED || downloadProgress.status == DownloadStatus.DOWNLOADING)
                Surface(
                    shape = CircleShape,
                    color = if (isDownloaded) glass.accentGlow.copy(alpha = 0.16f) else glass.pillFill,
                    onClick = {
                        if (isActiveDl) onCancelDownload() else onDownloadClick()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("np_download_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            isActiveDl -> {
                                val pct = downloadProgress?.progress ?: 0f
                                if (pct > 0f) {
                                    CircularProgressIndicator(
                                        progress = { pct },
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.4.dp,
                                        color = glass.accentGlow.copy(alpha = 1f),
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.2.dp,
                                        color = glass.accentGlow.copy(alpha = 1f),
                                    )
                                }
                            }
                            isDownloaded -> {
                                Icon(
                                    imageVector = Icons.Rounded.DownloadDone,
                                    contentDescription = stringResource(R.string.cd_downloaded),
                                    tint = glass.accentGlow.copy(alpha = 1f),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = stringResource(R.string.cd_download),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            AnimatedFavoriteButton(
                isFavorite = isFavorite,
                onToggle = onToggleFavorite,
                iconSize = 22.dp,
                inactiveTint = MaterialTheme.colorScheme.onSurface,
                showContainerCircle = true,
                testTag = "np_favorite_button",
            )
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = CircleShape,
                color = glass.pillFill,
                onClick = onOpenDetails,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = stringResource(R.string.np_cd_details),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Honest status chips: Lossless / FLAC (only when truly lossless) & Offline
        if (playbackState.audioFormat.isLossless || isDownloaded) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (playbackState.audioFormat.isLossless) {
                    Surface(
                        shape = CircleShape,
                        color = glass.accentGlow.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = "${playbackState.audioFormat.codecDisplay} · ${stringResource(R.string.badge_lossless)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = glass.accentGlow.copy(alpha = 1f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                if (isDownloaded) {
                    Surface(
                        shape = CircleShape,
                        color = glass.pillFill,
                    ) {
                        Text(
                            text = stringResource(R.string.badge_offline),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        // Pill status chip for lyrics right under artist (Screenshot 14)
        if (lyricsEnabled) {
            Spacer(modifier = Modifier.height(10.dp))
            val lyricsLabel = when (lyricsState) {
                is LyricsState.Loading, is LyricsState.Idle -> stringResource(R.string.np_lyrics_setup)
                is LyricsState.Synced -> stringResource(R.string.np_lyrics_ready_synced)
                is LyricsState.Plain -> stringResource(R.string.np_lyrics_ready_plain)
                is LyricsState.Instrumental -> stringResource(R.string.lyrics_instrumental)
                is LyricsState.NotFound -> stringResource(R.string.lyrics_not_found)
                is LyricsState.Error -> stringResource(R.string.lyrics_error)
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = CircleShape,
                    color = glass.pillFill,
                    onClick = onOpenLyrics,
                    modifier = Modifier.heightIn(min = 38.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (lyricsState is LyricsState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = glass.accentGlow,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Lyrics,
                                contentDescription = null,
                                tint = glass.accentGlow.copy(alpha = 1f),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            text = lyricsLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        playbackState.errorMessage?.let { err ->
            Spacer(modifier = Modifier.height(8.dp))
            GlassPanel(
                shape = RoundedCornerShape(16.dp),
                fillColor = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Slim seek slider + timestamps + honest source/format line
        Slider(
            value = currentSliderFraction,
            onValueChange = {
                isScrubbing = true
                scrubValue = it
            },
            onValueChangeFinished = {
                if (durationMs > 0L && !track.isLiveStream) {
                    onSeekTo((scrubValue * durationMs).toLong())
                }
                isScrubbing = false
            },
            enabled = !track.isLiveStream,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.onSurface,
                activeTrackColor = MaterialTheme.colorScheme.onSurface,
                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("np_seek_slider"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (track.isLiveStream) "LIVE" else formatMillis(displayedPositionMs),
                style = TabularTimestampStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = qualityLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Text(
                text = if (track.isLiveStream) "Stream" else formatMillis(durationMs),
                style = TabularTimestampStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Large centered transport controls (Screenshot 14)
        val prevInteraction = remember { MutableInteractionSource() }
        val playInteraction = remember { MutableInteractionSource() }
        val nextInteraction = remember { MutableInteractionSource() }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            IconButton(
                onClick = onPrevious,
                interactionSource = prevInteraction,
                modifier = Modifier
                    .size(56.dp)
                    .springPress(prevInteraction, pressedScale = 0.86f)
                    .testTag("np_prev_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.cd_previous),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(44.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(74.dp)
                    .springPress(playInteraction, pressedScale = 0.90f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = playInteraction,
                        indication = null,
                        onClick = onTogglePlayPause,
                    )
                    .testTag("np_play_pause_button"),
                contentAlignment = Alignment.Center,
            ) {
                if (playbackState.isBuffering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(36.dp),
                        strokeWidth = 3.dp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                } else {
                    Icon(
                        imageVector = if (playbackState.isPlaying) {
                            Icons.Rounded.Pause
                        } else {
                            Icons.Rounded.PlayArrow
                        },
                        contentDescription = stringResource(
                            if (playbackState.isPlaying) R.string.cd_pause else R.string.cd_play
                        ),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(58.dp),
                    )
                }
            }

            IconButton(
                onClick = onNext,
                interactionSource = nextInteraction,
                modifier = Modifier
                    .size(56.dp)
                    .springPress(nextInteraction, pressedScale = 0.86f)
                    .testTag("np_next_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.cd_next),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(44.dp),
                )
            }
        }
    }
}

@Composable
private fun ModeSegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .height(38.dp)
            .widthIn(min = 82.dp)
            .clip(CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun TrackDetailsDialog(
    track: Track,
    effectiveDurationMs: Long,
    audioFormat: AudioFormatInfo,
    onDismiss: () -> Unit,
) {
    val unknown = stringResource(R.string.value_unknown)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(stringResource(R.string.details_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailRow(stringResource(R.string.detail_genre), track.genre?.takeIf { it.isNotBlank() } ?: unknown)
                DetailRow(
                    stringResource(R.string.detail_duration),
                    when {
                        track.isLiveStream -> "LIVE"
                        effectiveDurationMs > 0L -> formatMillis(effectiveDurationMs)
                        else -> unknown
                    },
                )
                DetailRow(stringResource(R.string.detail_release_date), formatReleaseDate(track.releaseDate))
                DetailRow("Source", track.sourceName)
                DetailRow(stringResource(R.string.detail_codec), audioFormat.codecDisplay)
                DetailRow(stringResource(R.string.detail_bitrate), audioFormat.bitrateDisplay)
                DetailRow(stringResource(R.string.detail_sample_rate), audioFormat.sampleRateDisplay)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cd_close))
            }
        },
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SyncedLyricsTab(
    lyricsState: LyricsState,
    positionMs: Long,
    textSizeSp: Float,
    alignment: LyricsAlignment,
    syncedEnabled: Boolean,
    animationStyle: LyricsAnimationStyle,
    glowOnActiveLine: Boolean,
    blurUnfocused: Boolean,
    onSurfaceTap: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    val reducedMotion = LocalReducedMotion.current
    val textAlign = when (alignment) {
        LyricsAlignment.LEFT -> TextAlign.Start
        LyricsAlignment.CENTER -> TextAlign.Center
        LyricsAlignment.RIGHT -> TextAlign.End
    }

    when (lyricsState) {
        is LyricsState.Idle, is LyricsState.Loading -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = glass.pillFill,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = glass.accentGlow,
                        )
                        Text(
                            text = stringResource(R.string.np_lyrics_setup),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                val widths = listOf(0.86f, 0.72f, 0.92f, 0.64f, 0.80f, 0.58f, 0.88f, 0.74f)
                widths.forEach { w ->
                    GlassShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(w)
                            .height(22.dp),
                        shape = RoundedCornerShape(10.dp),
                    )
                }
            }
        }

        is LyricsState.Instrumental -> {
            GlassEmptyOrErrorState(
                icon = Icons.Rounded.Waves,
                title = stringResource(R.string.lyrics_instrumental),
                body = stringResource(R.string.lyrics_not_found),
                modifier = Modifier.fillMaxSize(),
            )
        }

        is LyricsState.NotFound -> {
            GlassEmptyOrErrorState(
                icon = Icons.Rounded.Lyrics,
                title = stringResource(R.string.lyrics_not_found),
                body = stringResource(R.string.lyrics_not_found),
                modifier = Modifier.fillMaxSize(),
            )
        }

        is LyricsState.Error -> {
            GlassEmptyOrErrorState(
                icon = Icons.Rounded.Lyrics,
                title = stringResource(R.string.lyrics_error),
                body = lyricsState.message,
                actionLabel = stringResource(R.string.action_retry),
                onAction = onRetry,
                modifier = Modifier.fillMaxSize(),
            )
        }

        is LyricsState.Plain -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onSurfaceTap,
                    ),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "unsynced_badge") {
                    Text(
                        text = stringResource(R.string.lyrics_unsynced_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.accentGlow.copy(alpha = 1f),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = textAlign,
                    )
                }
                itemsIndexed(lyricsState.lines, key = { idx, _ -> "plain_$idx" }) { _, line ->
                    Text(
                        text = if (line.isBlank()) " " else line,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = textSizeSp.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = (textSizeSp + 8f).sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                        textAlign = textAlign,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                    )
                }
            }
        }

        is LyricsState.Synced -> {
            val lines = lyricsState.lines
            val listState = rememberLazyListState()
            val activeIndex = remember(positionMs, lines, syncedEnabled) {
                if (!syncedEnabled) {
                    -1
                } else {
                    var found = -1
                    for (i in lines.indices) {
                        if (positionMs >= lines[i].timeMs - 150L) {
                            found = i
                        } else {
                            break
                        }
                    }
                    found
                }
            }

            LaunchedEffect(activeIndex, syncedEnabled, animationStyle) {
                if (syncedEnabled && activeIndex >= 0) {
                    val target = (activeIndex - 2).coerceAtLeast(0)
                    if (reducedMotion || animationStyle == LyricsAnimationStyle.OFF) {
                        listState.scrollToItem(target)
                    } else {
                        listState.animateScrollToItem(target)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onSurfaceTap,
                    ),
            ) {
                Text(
                    text = if (syncedEnabled) {
                        stringResource(R.string.lyrics_synced_hint)
                    } else {
                        stringResource(R.string.lyrics_unsynced_badge)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = textAlign,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("synced_lyrics_list"),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(lines, key = { idx, line -> "${idx}_${line.timeMs}" }) { index, line ->
                        LyricLineRow(
                            line = line,
                            isActive = syncedEnabled && index == activeIndex,
                            isPast = syncedEnabled && index < activeIndex,
                            baseTextSizeSp = textSizeSp,
                            textAlign = textAlign,
                            animationStyle = animationStyle,
                            glowOnActiveLine = glowOnActiveLine,
                            blurUnfocused = blurUnfocused && syncedEnabled && activeIndex >= 0,
                            onTap = { onSeekTo(line.timeMs) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricLineRow(
    line: LyricLine,
    isActive: Boolean,
    isPast: Boolean,
    baseTextSizeSp: Float,
    textAlign: TextAlign,
    animationStyle: LyricsAnimationStyle,
    glowOnActiveLine: Boolean,
    blurUnfocused: Boolean,
    onTap: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    val reducedMotion = LocalReducedMotion.current
    val useFluidScale = animationStyle == LyricsAnimationStyle.FLUID && !reducedMotion
    val scale by animateFloatAsState(
        targetValue = if (isActive && useFluidScale) 1.04f else 1f,
        animationSpec = if (animationStyle == LyricsAnimationStyle.OFF) {
            tween(0)
        } else {
            spring(stiffness = Spring.StiffnessMediumLow)
        },
        label = "lyricScale",
    )

    val textColor = when {
        isActive -> MaterialTheme.colorScheme.onSurface
        isPast -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (blurUnfocused) 0.44f else 0.56f)
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = if (blurUnfocused) 0.52f else 0.72f)
    }
    val resolvedSize = if (isActive && animationStyle == LyricsAnimationStyle.FLUID) {
        baseTextSizeSp + 3f
    } else if (isActive) {
        baseTextSizeSp + 1f
    } else {
        baseTextSizeSp
    }

    val blurMod = if (blurUnfocused && !isActive && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        Modifier.blur(1.8.dp)
    } else {
        Modifier
    }

    val glowModifier = if (isActive && glowOnActiveLine) {
        Modifier.background(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    glass.accentGlow.copy(alpha = 0.22f),
                    glass.ambientPrimary.copy(alpha = 0.26f),
                    glass.accentGlow.copy(alpha = 0.16f),
                )
            ),
            shape = RoundedCornerShape(18.dp),
        )
    } else if (isActive) {
        Modifier.background(glass.activePillFill, RoundedCornerShape(16.dp))
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .then(glowModifier)
            .clickable(onClick = onTap)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = line.text,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                fontSize = resolvedSize.sp,
                lineHeight = (resolvedSize + 7f).sp,
            ),
            color = textColor,
            textAlign = textAlign,
            modifier = Modifier
                .fillMaxWidth()
                .then(blurMod),
        )
    }
}

@Composable
private fun QueueManagerTab(
    queue: List<Track>,
    currentIndex: Int,
    isPlaying: Boolean,
    onJumpTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClear: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    if (queue.isEmpty()) {
        GlassEmptyOrErrorState(
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            title = stringResource(R.string.queue_empty),
            body = stringResource(R.string.queue_empty),
            modifier = Modifier.fillMaxSize(),
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.tab_queue),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(onClick = onClear) {
                Text(
                    text = stringResource(R.string.action_clear_queue),
                    color = glass.accentGlow.copy(alpha = 1f),
                    maxLines = 1,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(queue, key = { idx, item -> "q_${idx}_${item.id}" }) { index, track ->
                val isCurrent = index == currentIndex
                val showUpNextHeader = index == currentIndex + 1
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isCurrent) {
                        Text(
                            text = stringResource(R.string.queue_now_playing),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    } else if (showUpNextHeader) {
                        Text(
                            text = stringResource(R.string.np_up_next),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }

                    GlassPanel(
                        shape = RoundedCornerShape(18.dp),
                        fillColor = if (isCurrent) glass.activePillFill else glass.baseFill,
                        borderWidth = if (isCurrent) 1.2.dp else 0.7.dp,
                        onClick = { onJumpTo(index) },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TrackArtworkImage(
                                artworkUrl = track.artworkSmallUrl ?: track.artworkUrl,
                                contentDescription = track.title,
                                modifier = Modifier.size(46.dp),
                                shape = RoundedCornerShape(12.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp),
                            ) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
                                    color = if (isCurrent) glass.accentGlow.copy(alpha = 1f) else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (isCurrent && isPlaying) {
                                        "${stringResource(R.string.queue_now_playing)} · ${track.artist}"
                                    } else {
                                        "${track.artist} · ${track.sourceName}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (index > 0) {
                                IconButton(onClick = { onMove(index, index - 1) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = stringResource(R.string.cd_move_up),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (index < queue.lastIndex) {
                                IconButton(onClick = { onMove(index, index + 1) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = stringResource(R.string.cd_move_down),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            IconButton(onClick = { onRemove(index) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_remove_from_queue),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
