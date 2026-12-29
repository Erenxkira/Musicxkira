package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.playback.PlaybackUiState
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalReducedMotion

@Composable
fun MiniPlayerBar(
    playbackState: PlaybackUiState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = playbackState.currentTrack ?: return
    val glass = LocalGlassTokens.current
    val reducedMotion = LocalReducedMotion.current
    val progress = remember(playbackState.positionMs, playbackState.effectiveDurationMs) {
        if (playbackState.effectiveDurationMs > 0L) {
            (playbackState.positionMs.toFloat() / playbackState.effectiveDurationMs.toFloat())
                .coerceIn(0f, 1f)
        } else {
            0f
        }
    }

    val playInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }

    FrostedBarSurface(
        shape = RoundedCornerShape(24.dp),
        borderWidth = 1.1.dp,
        tintStrength = if (glass.miniPlayerTint) 0.16f else 0f,
        onClick = onExpand,
        modifier = modifier
            .fillMaxWidth()
            .testTag("mini_player_bar"),
        contentPadding = PaddingValues(0.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(
                    targetState = track,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(100)) togetherWith fadeOut(tween(100))
                        } else {
                            (fadeIn(tween(260)) + scaleIn(initialScale = 0.86f, animationSpec = tween(260))) togetherWith
                                fadeOut(tween(160))
                        }
                    },
                    label = "miniArtwork",
                ) { current ->
                    TrackArtworkImage(
                        artworkUrl = current.artworkSmallUrl ?: current.artworkUrl,
                        contentDescription = stringResource(R.string.cd_expand_player),
                        modifier = Modifier.size(46.dp),
                        shape = RoundedCornerShape(13.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                AnimatedContent(
                    targetState = track,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(100)) togetherWith fadeOut(tween(100))
                        } else {
                            (slideInVertically(tween(260)) { it / 2 } + fadeIn(tween(260))) togetherWith
                                (slideOutVertically(tween(160)) { -it / 3 } + fadeOut(tween(160)))
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    label = "miniTitle",
                ) { current ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = glass.accentGlow.copy(alpha = 1f),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (track.isYouTube) {
                                "${stringResource(R.string.source_youtube_label)} · ${track.artist}"
                            } else {
                                current.artist
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                IconButton(
                    onClick = if (track.isYouTube) onExpand else onTogglePlayPause,
                    interactionSource = playInteraction,
                    modifier = Modifier
                        .springPress(playInteraction, pressedScale = 0.86f)
                        .testTag("mini_play_pause_button"),
                ) {
                    if (playbackState.isBuffering && !track.isYouTube) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = glass.accentGlow,
                        )
                    } else {
                        Icon(
                            imageVector = if (!track.isYouTube && playbackState.isPlaying) {
                                Icons.Rounded.Pause
                            } else {
                                Icons.Rounded.PlayArrow
                            },
                            contentDescription = stringResource(
                                when {
                                    track.isYouTube -> R.string.youtube_open_video
                                    playbackState.isPlaying -> R.string.cd_pause
                                    else -> R.string.cd_play
                                }
                            ),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onNext,
                    interactionSource = nextInteraction,
                    modifier = Modifier
                        .springPress(nextInteraction, pressedScale = 0.86f)
                        .testTag("mini_next_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            // Hairline translucent progress indicator along bottom of mini player
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 5.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(glass.accentGlow),
                )
            }
        }
    }
}
