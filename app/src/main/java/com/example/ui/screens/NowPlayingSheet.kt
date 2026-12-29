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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AnimationMode
import com.example.data.model.AppSettings
import com.example.data.model.ArtworkStyle
import com.example.data.model.AudioFormatInfo
import com.example.data.model.LyricLine
import com.example.data.model.LyricsAlignment
import com.example.data.model.LyricsState
import com.example.data.model.RepeatModeOption
import com.example.data.model.Track
import com.example.data.model.formatMillis
import com.example.data.model.formatReleaseDate
import com.example.playback.PlaybackUiState
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassEmptyOrErrorState
import com.example.ui.components.GlassPanel
import com.example.ui.components.LiquidAmbientBackground
import com.example.ui.components.TrackArtworkImage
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
    modifier: Modifier = Modifier,
) {
    val track = playbackState.currentTrack ?: return
    val glass = LocalGlassTokens.current
    val reducedMotion = LocalReducedMotion.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Track, 1=Lyrics, 2=Queue
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    // If user disables lyrics in Settings while on Lyrics tab, switch smoothly back to Track
    LaunchedEffect(settings.lyricsEnabled) {
        if (!settings.lyricsEnabled && selectedTab == 1) {
            selectedTab = 0
        }
    }

    BackHandler(onBack = onCollapse)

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
            // Drag handle + Top bar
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
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    GlassPanel(
                        shape = CircleShape,
                        fillColor = glass.pillFill,
                        modifier = Modifier.size(48.dp),
                    ) {
                        IconButton(
                            onClick = onCollapse,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("collapse_now_playing_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.cd_collapse_player),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.now_playing_label).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track.sourceName,
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.accentGlow.copy(alpha = 1f),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    GlassPanel(
                        shape = CircleShape,
                        fillColor = glass.pillFill,
                        modifier = Modifier.size(48.dp),
                    ) {
                        IconButton(
                            onClick = { onAddToPlaylist(track) },
                            modifier = Modifier
                                .fillMaxSize()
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
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode switcher (Track | optional Lyrics | Queue)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassChip(
                    label = stringResource(R.string.tab_track),
                    selected = selectedTab == 0,
                    leadingIcon = Icons.Rounded.MusicNote,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.testTag("np_tab_track"),
                )
                if (settings.lyricsEnabled) {
                    GlassChip(
                        label = stringResource(R.string.tab_lyrics),
                        selected = selectedTab == 1,
                        leadingIcon = Icons.Rounded.Lyrics,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("np_tab_lyrics"),
                    )
                }
                GlassChip(
                    label = stringResource(R.string.tab_queue),
                    selected = selectedTab == 2,
                    leadingIcon = Icons.AutoMirrored.Rounded.QueueMusic,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.testTag("np_tab_queue"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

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
                        artworkStyle = settings.artworkStyle,
                        isFavorite = isFavorite,
                        onTogglePlayPause = onTogglePlayPause,
                        onSeekTo = onSeekTo,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onToggleShuffle = onToggleShuffle,
                        onCycleRepeat = onCycleRepeat,
                        onToggleFavorite = { onToggleFavorite(track) },
                    )

                    1 -> if (settings.lyricsEnabled) {
                        SyncedLyricsTab(
                            lyricsState = lyricsState,
                            positionMs = playbackState.positionMs,
                            textSizeSp = settings.lyricsTextSizeSp,
                            alignment = settings.lyricsAlignment,
                            onSeekTo = onSeekTo,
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
        }
    }
}

@Composable
private fun TrackPlayerTab(
    track: Track,
    playbackState: PlaybackUiState,
    artworkStyle: ArtworkStyle,
    isFavorite: Boolean,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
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
        targetValue = if (playbackState.isPlaying && !reducedMotion) 1f else if (animMode == AnimationMode.OFF) 1f else 0.94f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "artPlayingScale",
    )

    // Smooth continuous rotation when artwork style is SPINNING_DISC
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
        ArtworkStyle.SQUARE -> RoundedCornerShape(6.dp)
        ArtworkStyle.ROUNDED -> RoundedCornerShape(30.dp)
        ArtworkStyle.SPINNING_DISC -> CircleShape
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Artwork with smooth scale + fade transition on every song change
        AnimatedContent(
            targetState = track,
            transitionSpec = {
                if (animMode == AnimationMode.OFF) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else if (reducedMotion) {
                    fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                } else {
                    (scaleIn(
                        initialScale = 0.88f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ) + fadeIn(tween(340))) togetherWith fadeOut(tween(180))
                }
            },
            label = "nowPlayingArtwork",
        ) { current ->
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .aspectRatio(1f)
                    .padding(vertical = 8.dp)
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
                    // Subtle glass vinyl rim + center spindle hole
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

        Spacer(modifier = Modifier.height(14.dp))

        // Song title + artist sliding transition on song change
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedContent(
                targetState = track,
                transitionSpec = {
                    if (animMode == AnimationMode.OFF) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else if (reducedMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                    } else {
                        (slideInVertically(tween(320)) { it / 2 } + fadeIn(tween(320))) togetherWith
                            (slideOutVertically(tween(180)) { -it / 3 } + fadeOut(tween(180)))
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                label = "nowPlayingTitle",
            ) { current ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = current.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = current.artist,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("np_favorite_button"),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(R.string.cd_favorite),
                    tint = if (isFavorite) Color(0xFFFB7185) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp),
                )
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

        // Seek scrubber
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
                thumbColor = glass.accentGlow,
                activeTrackColor = glass.accentGlow,
                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("np_seek_slider"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (track.isLiveStream) "LIVE" else formatMillis(displayedPositionMs),
                style = TabularTimestampStyle,
                color = if (track.isLiveStream) glass.accentGlow else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (track.isLiveStream) "Stream" else formatMillis(durationMs),
                style = TabularTimestampStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        val prevInteraction = remember { MutableInteractionSource() }
        val playInteraction = remember { MutableInteractionSource() }
        val nextInteraction = remember { MutableInteractionSource() }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier.testTag("np_shuffle_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = stringResource(R.string.cd_shuffle),
                    tint = if (playbackState.shuffleEnabled) {
                        glass.accentGlow
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(24.dp),
                )
            }

            IconButton(
                onClick = onPrevious,
                interactionSource = prevInteraction,
                modifier = Modifier
                    .springPress(prevInteraction, pressedScale = 0.86f)
                    .testTag("np_prev_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.cd_previous),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(38.dp),
                )
            }

            GlassPanel(
                shape = CircleShape,
                fillColor = MaterialTheme.colorScheme.primary,
                borderWidth = 1.2.dp,
                onClick = onTogglePlayPause,
                modifier = Modifier
                    .size(72.dp)
                    .springPress(playInteraction, pressedScale = 0.90f)
                    .testTag("np_play_pause_button"),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (playbackState.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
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
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
            }

            IconButton(
                onClick = onNext,
                interactionSource = nextInteraction,
                modifier = Modifier
                    .springPress(nextInteraction, pressedScale = 0.86f)
                    .testTag("np_next_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.cd_next),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(38.dp),
                )
            }

            IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier.testTag("np_repeat_button"),
            ) {
                Icon(
                    imageVector = if (playbackState.repeatMode == RepeatModeOption.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    },
                    contentDescription = stringResource(R.string.cd_repeat),
                    tint = if (playbackState.repeatMode != RepeatModeOption.OFF) {
                        glass.accentGlow
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        TrackDetailsGlassCard(
            track = track,
            effectiveDurationMs = durationMs,
            audioFormat = playbackState.audioFormat,
        )
    }
}

@Composable
private fun TrackDetailsGlassCard(
    track: Track,
    effectiveDurationMs: Long,
    audioFormat: AudioFormatInfo,
) {
    val unknown = stringResource(R.string.value_unknown)
    val genreDisplay = track.genre?.takeIf { it.isNotBlank() } ?: unknown
    val durationDisplay = when {
        track.isLiveStream -> "LIVE"
        effectiveDurationMs > 0L -> formatMillis(effectiveDurationMs)
        else -> unknown
    }
    val releaseDisplay = formatReleaseDate(track.releaseDate)

    GlassPanel(
        shape = RoundedCornerShape(24.dp),
        elevated = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("np_details_card"),
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Waves,
                        contentDescription = null,
                        tint = LocalGlassTokens.current.accentGlow.copy(alpha = 1f),
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.details_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = track.sourceName,
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalGlassTokens.current.accentGlow.copy(alpha = 1f),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DetailMetricCell(
                    label = stringResource(R.string.detail_genre),
                    value = genreDisplay,
                    modifier = Modifier.weight(1f),
                )
                DetailMetricCell(
                    label = stringResource(R.string.detail_duration),
                    value = durationDisplay,
                    isMono = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DetailMetricCell(
                    label = stringResource(R.string.detail_release_date),
                    value = releaseDisplay,
                    modifier = Modifier.weight(1f),
                )
                DetailMetricCell(
                    label = stringResource(R.string.detail_codec),
                    value = audioFormat.codecDisplay,
                    isMono = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DetailMetricCell(
                    label = stringResource(R.string.detail_bitrate),
                    value = audioFormat.bitrateDisplay,
                    isMono = true,
                    modifier = Modifier.weight(1f),
                )
                DetailMetricCell(
                    label = stringResource(R.string.detail_sample_rate),
                    value = audioFormat.sampleRateDisplay,
                    isMono = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DetailMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    isMono: Boolean = false,
) {
    GlassPanel(
        shape = RoundedCornerShape(14.dp),
        fillColor = LocalGlassTokens.current.pillFill,
        borderWidth = 0.7.dp,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                style = if (isMono) {
                    TabularTimestampStyle.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                } else {
                    MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                },
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SyncedLyricsTab(
    lyricsState: LyricsState,
    positionMs: Long,
    textSizeSp: Float,
    alignment: LyricsAlignment,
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
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = glass.accentGlow, strokeWidth = 2.5.dp)
                    Text(
                        text = stringResource(R.string.lyrics_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "unsynced_badge") {
                    Text(
                        text = stringResource(R.string.lyrics_unsynced_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.accentGlow,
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
            val activeIndex = remember(positionMs, lines) {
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

            LaunchedEffect(activeIndex) {
                if (activeIndex >= 0) {
                    val target = (activeIndex - 2).coerceAtLeast(0)
                    if (reducedMotion) {
                        listState.scrollToItem(target)
                    } else {
                        listState.animateScrollToItem(target)
                    }
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = stringResource(R.string.lyrics_synced_hint),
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
                    contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(lines, key = { idx, line -> "${idx}_${line.timeMs}" }) { index, line ->
                        LyricLineRow(
                            line = line,
                            isActive = index == activeIndex,
                            isPast = index < activeIndex,
                            baseTextSizeSp = textSizeSp,
                            textAlign = textAlign,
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
    onTap: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    val reducedMotion = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (isActive && !reducedMotion) 1.03f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "lyricScale",
    )

    val textColor = when {
        isActive -> MaterialTheme.colorScheme.onSurface
        isPast -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.56f)
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
    }

    val resolvedSize = if (isActive) (baseTextSizeSp + 2.5f) else baseTextSizeSp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(if (isActive) glass.activePillFill else Color.Transparent)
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
            modifier = Modifier.fillMaxWidth(),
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
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${stringResource(R.string.tab_queue)} (${queue.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            TextButton(onClick = onClear) {
                Text(
                    text = stringResource(R.string.action_clear_queue),
                    color = glass.accentGlow.copy(alpha = 1f),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(queue, key = { idx, item -> "q_${idx}_${item.id}" }) { index, track ->
                val isCurrent = index == currentIndex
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
