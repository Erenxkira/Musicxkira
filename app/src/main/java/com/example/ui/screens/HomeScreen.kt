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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AUDIUS_GENRES
import com.example.data.model.Track
import com.example.data.model.TrendingTimeframe
import com.example.data.repository.DownloadProgress
import com.example.data.repository.diversifyByArtist
import com.example.ui.HomeUiState
import com.example.ui.TrackListUiState
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassEmptyOrErrorState
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassShimmerBox
import com.example.ui.components.TrackArtworkImage
import com.example.ui.components.TrackListShimmer
import com.example.ui.components.TrackRowCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalGlassTokens
import com.google.firebase.auth.FirebaseUser
import java.util.Calendar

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
    recentlyPlayed: List<Track> = emptyList(),
    favorites: List<Track> = emptyList(),
    currentUser: FirebaseUser? = null,
    onOpenAccount: () -> Unit = onOpenSettings,
    onEditFavoriteArtists: () -> Unit = onOpenSettings,
    onOpenRadio: () -> Unit = {},
    downloadedIds: Set<String> = emptySet(),
    activeDownloads: Map<String, DownloadProgress> = emptyMap(),
    onDownloadTrack: (Track) -> Unit = {},
    onCancelDownload: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassTokens.current
    val greetingRes = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> R.string.greeting_morning
            in 12..16 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        }
    }
    val dayPartLabel = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Morning"
            in 12..16 -> "Afternoon"
            in 17..21 -> "Evening"
            else -> "Late night"
        }
    }
    val displayName = currentUser?.displayName?.trim()?.takeIf { it.isNotEmpty() }
        ?: stringResource(R.string.greeting_default_name)

    val trendingTracks = (state.tracksState as? TrackListUiState.Success)?.tracks.orEmpty()
    val audioTracks = remember(trendingTracks) { trendingTracks.filterNot { it.isYouTube } }
    val videoTracks = remember(trendingTracks) { trendingTracks.filter { it.isYouTube } }

    val speedDialTracks = remember(recentlyPlayed, favorites, state.recommendedTracks, audioTracks) {
        diversifyByArtist(
            (state.recommendedTracks + audioTracks + favorites + recentlyPlayed)
                .filterNot { it.isPreview }
                .distinctBy { it.id },
            maxPerArtist = 2,
        ).take(9)
    }

    val daylistTracks = remember(state.recommendedTracks, audioTracks, favorites) {
        diversifyByArtist(
            (state.recommendedTracks + audioTracks + favorites)
                .filterNot { it.isYouTube || it.isPreview }
                .distinctBy { it.id },
            maxPerArtist = 2,
        ).take(40)
    }

    val genreMixCards = remember(audioTracks, state.recommendedTracks) {
        val pool = (state.recommendedTracks + audioTracks).distinctBy { it.id }
        val grouped = pool
            .filter { !it.genre.isNullOrBlank() }
            .groupBy { it.genre!!.trim() }
            .entries
            .sortedByDescending { it.value.size }
            .take(6)
        grouped.map { (g, t) -> g to t }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Greeting header with top-right Settings & Avatar pill (Screenshot 5)
        item(key = "home_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    ) {
                        Text(
                            text = stringResource(greetingRes),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Dual top-right frosted pill matching Screenshot 5
                    Surface(
                        shape = CircleShape,
                        color = glass.pillFill,
                        tonalElevation = 2.dp,
                        modifier = Modifier.height(50.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        ) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("settings_gear_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.cd_settings),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            IconButton(
                                onClick = onOpenAccount,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_account_button"),
                            ) {
                                UserAvatar(user = currentUser, size = 34.dp)
                            }
                        }
                    }
                }

                // Pill badge ("<N> favourite artists" or "Pick your favourite artists")
                Surface(
                    shape = CircleShape,
                    color = glass.activePillFill,
                    onClick = onEditFavoriteArtists,
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("home_artists_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = glass.accentGlow.copy(alpha = 1f),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (state.favoriteArtists.isNotEmpty()) {
                                stringResource(R.string.home_artists_badge, state.favoriteArtists.size)
                            } else {
                                stringResource(R.string.home_pick_artists_badge)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        state.sourceNotice?.takeIf { it.isNotBlank() }?.let { notice ->
            item(key = "home_source_notice") {
                GlassPanel(
                    shape = RoundedCornerShape(18.dp),
                    fillColor = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    borderWidth = 0.9.dp,
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        when (val tracksState = state.tracksState) {
            is TrackListUiState.Loading -> {
                item(key = "speed_dial_shimmer") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(3) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                repeat(3) {
                                    GlassShimmerBox(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f),
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "list_shimmer") {
                    TrackListShimmer(count = 4)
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
                // 2. Speed dial 3x3 square artwork grid (Screenshot 5)
                if (speedDialTracks.isNotEmpty()) {
                    item(key = "speed_dial_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenRadio),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                UserAvatar(user = currentUser, size = 40.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayName.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 1.1.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(R.string.home_speed_dial),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                speedDialTracks.chunked(3).forEachIndexed { rowIdx, rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        rowItems.forEachIndexed { colIdx, track ->
                                            val globalIdx = rowIdx * 3 + colIdx
                                            SpeedDialTile(
                                                track = track,
                                                isCurrent = currentTrackId == track.id,
                                                accentGlow = glass.accentGlow,
                                                onClick = { onPlayTracks(speedDialTracks, globalIdx, false) },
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
                    }
                }

                // 3. YOUR DAYLIST featured card (Screenshot 5)
                if (daylistTracks.isNotEmpty()) {
                    item(key = "daylist_card") {
                        DaylistFeaturedCard(
                            tracks = daylistTracks,
                            dayPart = dayPartLabel,
                            onPlay = { onPlayTracks(daylistTracks, 0, true) },
                        )
                    }
                }

                // 4. Quick picks compact vertical list (Screenshot 2)
                if (trendingTracks.isNotEmpty()) {
                    val quickPicks = trendingTracks.take(10)
                    item(key = "quick_picks_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.home_quick_picks),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = onOpenRadio,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = stringResource(R.string.nav_radio),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                quickPicks.forEachIndexed { idx, track ->
                                    TrackRowCard(
                                        track = track,
                                        isCurrent = currentTrackId == track.id,
                                        isPlaying = isPlaying && currentTrackId == track.id,
                                        isFavorite = favoriteIds.contains(track.id),
                                        isDownloaded = downloadedIds.contains(track.id),
                                        downloadProgress = activeDownloads[track.id],
                                        onPlay = { onPlayTracks(quickPicks, idx, false) },
                                        onToggleFavorite = { onToggleFavorite(track) },
                                        onAddToPlaylist = { onAddToPlaylist(track) },
                                        onDownloadClick = { onDownloadTrack(track) },
                                        onCancelDownload = { onCancelDownload(track.id) },
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Your genres 2x2 collage mix cards (Screenshot 2)
                if (genreMixCards.isNotEmpty()) {
                    item(key = "your_genres_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column {
                                Text(
                                    text = stringResource(R.string.home_your_genres),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.home_your_genres_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(end = 4.dp),
                            ) {
                                items(genreMixCards, key = { "gmix_${it.first}" }) { (genre, tracks) ->
                                    GenreCollageMixCard(
                                        genre = genre,
                                        tracks = tracks,
                                        onClick = {
                                            if (AUDIUS_GENRES.contains(genre)) {
                                                onSelectGenre(genre)
                                            }
                                            onPlayTracks(tracks, 0, true)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Listen again (recently played)
                if (recentlyPlayed.isNotEmpty()) {
                    item(key = "listen_again_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.home_listen_again),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(end = 4.dp),
                            ) {
                                itemsIndexed(recentlyPlayed.take(10), key = { _, item -> "la_${item.id}" }) { idx, track ->
                                    SquareTrackCard(
                                        track = track,
                                        isCurrent = currentTrackId == track.id,
                                        accentGlow = glass.accentGlow,
                                        onClick = { onPlayTracks(recentlyPlayed, idx, false) },
                                    )
                                }
                            }
                        }
                    }
                }

                // 7. For you (from favourite artists)
                if (state.favoriteArtists.isNotEmpty() && state.recommendedTracks.isNotEmpty()) {
                    item(key = "for_you_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.home_for_you_title),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.home_for_you_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.accentGlow.copy(alpha = 1f),
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.testTag("home_for_you_carousel"),
                            ) {
                                itemsIndexed(
                                    items = state.recommendedTracks,
                                    key = { _, item -> "foryou_${item.id}" },
                                ) { idx, track ->
                                    SquareTrackCard(
                                        track = track,
                                        isCurrent = currentTrackId == track.id,
                                        accentGlow = glass.accentGlow,
                                        onClick = { onPlayTracks(state.recommendedTracks, idx, false) },
                                        modifier = Modifier.testTag("for_you_track_${track.id}"),
                                    )
                                }
                            }
                        }
                    }
                }

                // 8. Music videos for you (only shown when YouTube source returns videos)
                if (videoTracks.isNotEmpty()) {
                    item(key = "music_videos_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SmartDisplay,
                                    contentDescription = null,
                                    tint = glass.accentGlow.copy(alpha = 1f),
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = stringResource(R.string.home_music_videos),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                itemsIndexed(videoTracks.take(10), key = { _, item -> "yt_${item.id}" }) { idx, track ->
                                    SquareTrackCard(
                                        track = track,
                                        isCurrent = currentTrackId == track.id,
                                        accentGlow = glass.accentGlow,
                                        onClick = { onPlayTracks(videoTracks, idx, false) },
                                    )
                                }
                            }
                        }
                    }
                }

                // 9. Explore by timeframe & genre + Full Trending list
                item(key = "explore_filters") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.home_trending_tracks),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${trendingTracks.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(TrendingTimeframe.entries, key = { it.apiValue }) { timeframe ->
                                GlassChip(
                                    label = timeframe.label,
                                    selected = state.selectedTimeframe == timeframe,
                                    onClick = { onSelectTimeframe(timeframe) },
                                    modifier = Modifier.testTag("timeframe_${timeframe.apiValue}"),
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                }

                itemsIndexed(
                    items = trendingTracks,
                    key = { _, item -> "home_${item.id}" },
                ) { index, track ->
                    TrackRowCard(
                        track = track,
                        isCurrent = currentTrackId == track.id,
                        isPlaying = isPlaying && currentTrackId == track.id,
                        isFavorite = favoriteIds.contains(track.id),
                        isDownloaded = downloadedIds.contains(track.id),
                        downloadProgress = activeDownloads[track.id],
                        onPlay = { onPlayTracks(trendingTracks, index, false) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onDownloadClick = { onDownloadTrack(track) },
                        onCancelDownload = { onCancelDownload(track.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedDialTile(
    track: Track,
    isCurrent: Boolean,
    accentGlow: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("speed_dial_${track.id}"),
    ) {
        TrackArtworkImage(
            artworkUrl = track.artworkSmallUrl ?: track.artworkUrl,
            contentDescription = track.title,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                    )
                )
        )
        Text(
            text = track.title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = if (isCurrent) accentGlow.copy(alpha = 1f) else Color.White,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun DaylistFeaturedCard(
    tracks: List<Track>,
    dayPart: String,
    onPlay: () -> Unit,
) {
    val topGenres = remember(tracks) {
        val g = tracks.mapNotNull { it.genre?.takeIf { s -> s.isNotBlank() } }.distinct().take(2)
        if (g.isEmpty()) "Fresh Mix" else g.joinToString(" & ")
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF28556B),
                        Color(0xFF425469),
                        Color(0xFF6B7785),
                    )
                )
            )
            .clickable(onClick = onPlay)
            .padding(18.dp)
            .testTag("home_daylist_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.home_your_daylist),
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1,
                    )
                }
                Text(
                    text = "$topGenres, $dayPart",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${tracks.size} songs · ${stringResource(R.string.home_daylist_subtitle)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onPlay,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF131922),
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("daylist_play_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_play_now),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            // 2x2 mini artwork collage on right (Screenshot 5)
            val collage = tracks.take(4)
            Column(
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(18.dp)),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TrackArtworkImage(
                        artworkUrl = collage.getOrNull(0)?.artworkSmallUrl,
                        contentDescription = null,
                        shape = RoundedCornerShape(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    )
                    TrackArtworkImage(
                        artworkUrl = collage.getOrNull(1)?.artworkSmallUrl,
                        contentDescription = null,
                        shape = RoundedCornerShape(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    )
                }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TrackArtworkImage(
                        artworkUrl = collage.getOrNull(2)?.artworkSmallUrl,
                        contentDescription = null,
                        shape = RoundedCornerShape(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    )
                    TrackArtworkImage(
                        artworkUrl = collage.getOrNull(3)?.artworkSmallUrl,
                        contentDescription = null,
                        shape = RoundedCornerShape(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun GenreCollageMixCard(
    genre: String,
    tracks: List<Track>,
    onClick: () -> Unit,
) {
    val collage = tracks.take(4)
    val artistsLine = remember(tracks) {
        tracks.map { it.artist }.distinct().take(3).joinToString(", ")
    }
    Column(
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(156.dp)
                .clip(RoundedCornerShape(20.dp)),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.weight(1f)) {
                    TrackArtworkImage(
                        artworkUrl = collage.getOrNull(0)?.artworkSmallUrl,
                        contentDescription = genre,
                        shape = RoundedCornerShape(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    )
                    TrackArtworkImage(
                        artworkUrl = collage.getOrNull(1)?.artworkSmallUrl,
                        contentDescription = null,
                        shape = RoundedCornerShape(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    )
                }
                Row(modifier = Modifier.weight(1f)) {
                    TrackArtworkImage(
                        artworkUrl = collage.getOrNull(2)?.artworkSmallUrl,
                        contentDescription = null,
                        shape = RoundedCornerShape(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    )
                    TrackArtworkImage(
                        artworkUrl = collage.getOrNull(3)?.artworkSmallUrl,
                        contentDescription = null,
                        shape = RoundedCornerShape(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "$genre Mix",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFB7185))
                )
            }
        }
        Text(
            text = artistsLine,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SquareTrackCard(
    track: Track,
    isCurrent: Boolean,
    accentGlow: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(142.dp)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(modifier = Modifier.size(142.dp)) {
            TrackArtworkImage(
                artworkUrl = track.artworkSmallUrl ?: track.artworkUrl,
                contentDescription = track.title,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxSize(),
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = accentGlow.copy(alpha = 1f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = if (isCurrent) accentGlow.copy(alpha = 1f) else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
