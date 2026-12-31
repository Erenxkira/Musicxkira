package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Track
import com.example.ui.HomeUiState
import com.example.ui.TrackListUiState
import com.example.ui.components.GlassEmptyOrErrorState
import com.example.ui.components.GlassPanel
import com.example.ui.components.TrackArtworkImage
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalGlassTokens
import com.google.firebase.auth.FirebaseUser

private data class RadioStationTile(
    val id: String,
    val title: String,
    val gradientColors: List<Color>,
    val tracks: List<Track>,
    val shuffle: Boolean = true,
)

private data class PersonalMixPoster(
    val id: String,
    val title: String,
    val badge: String,
    val subtitle: String,
    val coverUrl: String?,
    val accent: Color,
    val tracks: List<Track>,
)

@Composable
fun RadioScreen(
    homeState: HomeUiState,
    favorites: List<Track>,
    recentlyPlayed: List<Track>,
    currentUser: FirebaseUser?,
    bottomPadding: Dp,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassTokens.current
    val trendingTracks = remember(homeState.tracksState) {
        (homeState.tracksState as? TrackListUiState.Success)?.tracks.orEmpty()
    }
    val audioPool = remember(trendingTracks, homeState.recommendedTracks) {
        (homeState.recommendedTracks + trendingTracks).distinctBy { it.id }
    }
    val liveStations = remember(trendingTracks) {
        trendingTracks.filter { it.isLiveStream }.take(12)
    }

    val stations = remember(audioPool, trendingTracks, favorites, recentlyPlayed) {
        val newest = trendingTracks
            .sortedByDescending { it.releaseDate.orEmpty() }
            .ifEmpty { audioPool }
        listOf(
            RadioStationTile(
                id = "supermix",
                title = "My Supermix",
                gradientColors = listOf(Color(0xFFDCE1EA), Color(0xFF7B8596)),
                tracks = audioPool.ifEmpty { favorites },
            ),
            RadioStationTile(
                id = "discover",
                title = "Discover Mix",
                gradientColors = listOf(Color(0xFF6B73E8), Color(0xFF423F78)),
                tracks = trendingTracks.reversed().ifEmpty { audioPool },
            ),
            RadioStationTile(
                id = "new_release",
                title = "New Release Mix",
                gradientColors = listOf(Color(0xFFA95569), Color(0xFF4B2834)),
                tracks = newest,
            ),
            RadioStationTile(
                id = "replay",
                title = "Replay Mix",
                gradientColors = listOf(Color(0xFFAC8DC2), Color(0xFF6F5666)),
                tracks = recentlyPlayed.ifEmpty { favorites.ifEmpty { audioPool } },
                shuffle = false,
            ),
            RadioStationTile(
                id = "liked",
                title = "Liked Music",
                gradientColors = listOf(Color(0xFFC084FC), Color(0xFF9353B5)),
                tracks = favorites.ifEmpty { audioPool },
                shuffle = false,
            ),
        )
    }

    val mixPosters = remember(audioPool, homeState.recommendedTracks, favorites) {
        buildList {
            if (homeState.recommendedTracks.isNotEmpty()) {
                val artists = homeState.recommendedTracks.map { it.artist }.distinct().take(4).joinToString(", ")
                add(
                    PersonalMixPoster(
                        id = "mix_01",
                        title = "My Mix 1",
                        badge = "01",
                        subtitle = artists.ifBlank { "Tailored to your favourite artists" },
                        coverUrl = homeState.recommendedTracks.firstOrNull()?.artworkUrl
                            ?: homeState.recommendedTracks.firstOrNull()?.artworkSmallUrl,
                        accent = Color(0xFF7FA6B8),
                        tracks = homeState.recommendedTracks,
                    )
                )
            }
            val byGenre = audioPool
                .filter { !it.genre.isNullOrBlank() && !it.isYouTube }
                .groupBy { it.genre!!.trim() }
                .entries
                .filter { it.value.size >= 2 }
                .sortedByDescending { it.value.size }
                .take(4)

            val accents = listOf(
                Color(0xFF9CA8C4),
                Color(0xFF8FB4A5),
                Color(0xFFC4A09C),
                Color(0xFF9C98C9),
            )
            byGenre.forEachIndexed { idx, (genre, tracks) ->
                val number = (size + 1).toString().padStart(2, '0')
                val artists = tracks.map { it.artist }.distinct().take(4).joinToString(", ")
                add(
                    PersonalMixPoster(
                        id = "mix_$genre",
                        title = "$genre Mix",
                        badge = number,
                        subtitle = artists,
                        coverUrl = tracks.firstOrNull()?.artworkUrl ?: tracks.firstOrNull()?.artworkSmallUrl,
                        accent = accents[idx % accents.size],
                        tracks = tracks,
                    )
                )
            }
            if (favorites.isNotEmpty() && none { it.id == "mix_fav" }) {
                val number = (size + 1).toString().padStart(2, '0')
                add(
                    PersonalMixPoster(
                        id = "mix_fav",
                        title = "Favorites Radio",
                        badge = number,
                        subtitle = favorites.map { it.artist }.distinct().take(4).joinToString(", "),
                        coverUrl = favorites.firstOrNull()?.artworkUrl ?: favorites.firstOrNull()?.artworkSmallUrl,
                        accent = Color(0xFFC084FC),
                        tracks = favorites,
                    )
                )
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("radio_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "radio_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.radio_title),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(
                    onClick = onOpenAccount,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("radio_account_button"),
                ) {
                    UserAvatar(user = currentUser, size = 40.dp)
                }
            }
        }

        // 3-column station mix tiles (matching Screenshot 7)
        item(key = "radio_station_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                stations.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowItems.forEach { tile ->
                            StationSquareCard(
                                tile = tile,
                                onClick = {
                                    if (tile.tracks.isNotEmpty()) {
                                        onPlayTracks(tile.tracks, 0, tile.shuffle)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (audioPool.isEmpty() && favorites.isEmpty() && recentlyPlayed.isEmpty()) {
            item(key = "radio_empty") {
                GlassEmptyOrErrorState(
                    icon = Icons.Rounded.Radio,
                    title = stringResource(R.string.radio_your_mixes),
                    body = stringResource(R.string.radio_empty_body),
                )
            }
        } else if (mixPosters.isNotEmpty()) {
            item(key = "radio_mixes_header") {
                Text(
                    text = stringResource(R.string.radio_your_mixes),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            item(key = "radio_mixes_carousel") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(end = 4.dp),
                ) {
                    itemsIndexed(mixPosters, key = { _, item -> item.id }) { _, poster ->
                        PersonalMixPosterCard(
                            poster = poster,
                            accentGlow = glass.accentGlow,
                            onClick = {
                                if (poster.tracks.isNotEmpty()) {
                                    onPlayTracks(poster.tracks, 0, false)
                                }
                            },
                        )
                    }
                }
            }
        }

        if (liveStations.isNotEmpty()) {
            item(key = "live_radio_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Live Radio",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFEF4444).copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFF87171),
                        )
                    }
                }
            }

            itemsIndexed(liveStations, key = { _, station -> "live_${station.id}" }) { index, station ->
                LiveStationRowCard(
                    station = station,
                    onClick = { onPlayTracks(liveStations, index, false) },
                )
            }
        }
    }
}

@Composable
private fun StationSquareCard(
    tile: RadioStationTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = tile.tracks.isNotEmpty()
    Box(
        modifier = modifier
            .aspectRatio(0.95f)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(colors = tile.gradientColors))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(10.dp)
            .testTag("radio_tile_${tile.id}"),
    ) {
        Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = tile.title,
            tint = Color.White,
            modifier = Modifier
                .size(44.dp)
                .align(Alignment.Center)
                .padding(bottom = 12.dp),
        )
        Text(
            text = tile.title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                lineHeight = 14.sp,
            ),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun PersonalMixPosterCard(
    poster: PersonalMixPoster,
    accentGlow: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(228.dp)
            .height(296.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        poster.accent.copy(alpha = 0.85f),
                        Color(0xFF1A1E28),
                    )
                )
            )
            .clickable(onClick = onClick)
            .testTag("radio_poster_${poster.id}"),
    ) {
        // Artwork backdrop strip
        TrackArtworkImage(
            artworkUrl = poster.coverUrl,
            contentDescription = poster.title,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(178.dp)
                .align(Alignment.TopCenter),
        )
        // Top scrim + play badge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .padding(12.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.48f))
                .align(Alignment.TopStart),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        // Poster footer band
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF141822).copy(alpha = 0.1f),
                            Color(0xFF141822).copy(alpha = 0.92f),
                            Color(0xFF141822),
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = poster.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = poster.badge,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Light),
                    color = accentGlow.copy(alpha = 1f),
                )
            }
            Text(
                text = poster.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LiveStationRowCard(
    station: Track,
    onClick: () -> Unit,
) {
    val glass = LocalGlassTokens.current
    GlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_station_${station.id}"),
        shape = RoundedCornerShape(20.dp),
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TrackArtworkImage(
                artworkUrl = station.artworkSmallUrl ?: station.artworkUrl,
                contentDescription = station.title,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(50.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = station.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (station.isVerified) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Popular verified station",
                            tint = Color(0xFF60A5FA),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(glass.accentGlow.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play ${station.title}",
                    tint = glass.accentGlow.copy(alpha = 1f),
                )
            }
        }
    }
}
