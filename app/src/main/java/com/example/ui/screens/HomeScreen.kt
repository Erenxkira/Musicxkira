package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AUDIUS_GENRES
import com.example.data.model.Track
import com.example.data.model.TrendingTimeframe
import com.example.ui.HomeUiState
import com.example.ui.TrackListUiState
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassEmptyOrErrorState
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassShimmerBox
import com.example.ui.components.TrackArtworkImage
import com.example.ui.components.TrackListShimmer
import com.example.ui.components.TrackRowCard
import com.example.ui.theme.LocalGlassTokens

@Composable
fun HomeScreen(
    state: HomeUiState,
    currentTrackId: String?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    bottomPadding: Dp,
    onSelectGenre: (String) -> Unit,
    onSelectTimeframe: (TrendingTimeframe) -> Unit,
    onRetry: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassTokens.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "home_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.home_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                GlassPanel(
                    shape = CircleShape,
                    elevated = true,
                    modifier = Modifier.size(48.dp),
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("settings_gear_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = glass.accentGlow,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        item(key = "timeframe_row") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(TrendingTimeframe.entries, key = { it.apiValue }) { timeframe ->
                    GlassChip(
                        label = timeframe.label,
                        selected = state.selectedTimeframe == timeframe,
                        onClick = { onSelectTimeframe(timeframe) },
                        modifier = Modifier.testTag("timeframe_${timeframe.apiValue}"),
                    )
                }
            }
        }

        item(key = "genre_row") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(AUDIUS_GENRES, key = { it }) { genre ->
                    GlassChip(
                        label = genre,
                        selected = state.selectedGenre == genre,
                        onClick = { onSelectGenre(genre) },
                        modifier = Modifier.testTag("genre_$genre"),
                    )
                }
            }
        }

        when (val tracksState = state.tracksState) {
            is TrackListUiState.Loading -> {
                item(key = "hero_shimmer") {
                    GlassPanel(
                        shape = RoundedCornerShape(28.dp),
                        elevated = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            GlassShimmerBox(
                                modifier = Modifier.size(136.dp),
                                shape = RoundedCornerShape(22.dp),
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                GlassShimmerBox(
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(14.dp),
                                    shape = CircleShape,
                                )
                                GlassShimmerBox(
                                    modifier = Modifier
                                        .fillMaxWidth(0.9f)
                                        .height(22.dp),
                                    shape = CircleShape,
                                )
                                GlassShimmerBox(
                                    modifier = Modifier
                                        .fillMaxWidth(0.6f)
                                        .height(16.dp),
                                    shape = CircleShape,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                GlassShimmerBox(
                                    modifier = Modifier
                                        .width(110.dp)
                                        .height(40.dp),
                                    shape = CircleShape,
                                )
                            }
                        }
                    }
                }
                item(key = "list_shimmer") {
                    TrackListShimmer(count = 6)
                }
            }

            is TrackListUiState.Error -> {
                item(key = "home_error") {
                    GlassEmptyOrErrorState(
                        icon = Icons.Rounded.CloudOff,
                        title = stringResource(R.string.home_error_title),
                        body = tracksState.message,
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = onRetry,
                    )
                }
            }

            is TrackListUiState.NoSourcesEnabled -> {
                item(key = "home_no_sources") {
                    GlassEmptyOrErrorState(
                        icon = Icons.Rounded.Settings,
                        title = stringResource(R.string.sources_none_enabled_title),
                        body = stringResource(R.string.sources_none_enabled_body),
                        actionLabel = stringResource(R.string.action_open_settings),
                        onAction = onOpenSettings,
                    )
                }
            }

            is TrackListUiState.Empty -> {
                item(key = "home_empty") {
                    GlassEmptyOrErrorState(
                        icon = Icons.Rounded.MusicOff,
                        title = stringResource(R.string.home_empty_title),
                        body = stringResource(R.string.home_empty_body),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = onRetry,
                    )
                }
            }

            is TrackListUiState.Success -> {
                val tracks = tracksState.tracks
                val featured = tracks.first()
                item(key = "featured_hero_${featured.id}") {
                    FeaturedTrackHeroCard(
                        track = featured,
                        isCurrent = currentTrackId == featured.id,
                        isPlaying = isPlaying && currentTrackId == featured.id,
                        onPlayFeatured = { onPlayTracks(tracks, 0, false) },
                        onShuffleAll = { onPlayTracks(tracks, 0, true) },
                    )
                }

                item(key = "trending_section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.home_trending_tracks),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        )
                        Text(
                            text = "${tracks.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                itemsIndexed(
                    items = tracks,
                    key = { _, item -> "home_${item.id}" },
                ) { index, track ->
                    TrackRowCard(
                        track = track,
                        isCurrent = currentTrackId == track.id,
                        isPlaying = isPlaying && currentTrackId == track.id,
                        isFavorite = favoriteIds.contains(track.id),
                        onPlay = { onPlayTracks(tracks, index, false) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedTrackHeroCard(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlayFeatured: () -> Unit,
    onShuffleAll: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    GlassPanel(
        shape = RoundedCornerShape(30.dp),
        elevated = true,
        borderWidth = 1.2.dp,
        onClick = onPlayFeatured,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("featured_hero_card"),
        contentPadding = PaddingValues(16.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            glass.ambientPrimary.copy(alpha = if (glass.isDark) 0.14f else 0.18f),
                            Color.Transparent,
                        )
                    ),
                    RoundedCornerShape(20.dp),
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackArtworkImage(
                    artworkUrl = track.artworkUrl ?: track.artworkSmallUrl,
                    contentDescription = "${track.title} ${stringResource(R.string.cd_album_art)}",
                    modifier = Modifier.size(116.dp),
                    shape = RoundedCornerShape(20.dp),
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = glass.accentGlow.copy(alpha = 1f),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.home_featured_label).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = glass.accentGlow.copy(alpha = 1f),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isCurrent) {
                            glass.accentGlow.copy(alpha = 1f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = listOfNotNull(track.artist, track.genre, track.sourceName).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onPlayFeatured,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .heightIn(min = 48.dp)
                                .testTag("hero_play_button"),
                        ) {
                            Icon(
                                imageVector = if (isCurrent && isPlaying) {
                                    Icons.Rounded.Pause
                                } else {
                                    Icons.Rounded.PlayArrow
                                },
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_play_now),
                                style = MaterialTheme.typography.labelLarge,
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
                                onClick = onShuffleAll,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("hero_shuffle_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = stringResource(R.string.action_shuffle_all),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
