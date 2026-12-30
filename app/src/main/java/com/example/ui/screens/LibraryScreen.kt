package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.PlaylistSummary
import com.example.data.model.Track
import com.example.data.repository.DownloadProgress
import com.example.data.repository.formatStorageSize
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassEmptyOrErrorState
import com.example.ui.components.GlassPanel
import com.example.ui.components.TrackArtworkImage
import com.example.ui.components.TrackRowCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalGlassTokens
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    favorites: List<Track>,
    playlists: List<PlaylistSummary>,
    currentTrackId: String?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    bottomPadding: Dp,
    observeTracksForPlaylist: (Long) -> Flow<List<Track>>,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit,
    onRequestCreatePlaylist: () -> Unit,
    onRequestRenamePlaylist: (PlaylistSummary) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    recentlyPlayed: List<Track> = emptyList(),
    localTrackCount: Int = 0,
    favoriteArtistsCount: Int = 0,
    currentUser: FirebaseUser? = null,
    onOpenAccount: () -> Unit = onOpenSettings,
    onEditFavoriteArtists: () -> Unit = onOpenSettings,
    downloadedTracks: List<Track> = emptyList(),
    downloadedIds: Set<String> = emptySet(),
    downloadedTotalBytes: Long = 0L,
    activeDownloads: Map<String, DownloadProgress> = emptyMap(),
    onDownloadTrack: (Track) -> Unit = {},
    onCancelDownload: (String) -> Unit = {},
    onDeleteDownload: (String) -> Unit = {},
    onClearAllDownloads: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var activePlaylistId by remember { mutableStateOf<Long?>(null) }
    var isViewingDownloads by remember { mutableStateOf(false) }

    val activePlaylist = remember(activePlaylistId, playlists) {
        playlists.firstOrNull { it.id == activePlaylistId }
    }

    if (isViewingDownloads) {
        BackHandler { isViewingDownloads = false }
        DownloadsDetailContent(
            tracks = downloadedTracks,
            totalBytes = downloadedTotalBytes,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            favoriteIds = favoriteIds,
            bottomPadding = bottomPadding,
            onBack = { isViewingDownloads = false },
            onPlayTracks = onPlayTracks,
            onToggleFavorite = onToggleFavorite,
            onAddToPlaylist = onAddToPlaylist,
            onDeleteDownload = onDeleteDownload,
            onClearAll = onClearAllDownloads,
            modifier = modifier,
        )
        return
    }

    if (activePlaylist != null) {
        BackHandler { activePlaylistId = null }
        val playlistTracks by remember(activePlaylist.id) {
            observeTracksForPlaylist(activePlaylist.id)
        }.collectAsStateWithLifecycle(initialValue = emptyList())

        PlaylistDetailContent(
            playlist = activePlaylist,
            tracks = playlistTracks,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            favoriteIds = favoriteIds,
            bottomPadding = bottomPadding,
            onBack = { activePlaylistId = null },
            onPlayTracks = onPlayTracks,
            onToggleFavorite = onToggleFavorite,
            onAddToPlaylist = onAddToPlaylist,
            onRemoveTrack = { trackId -> onRemoveFromPlaylist(activePlaylist.id, trackId) },
            onRename = { onRequestRenamePlaylist(activePlaylist) },
            onDelete = {
                onDeletePlaylist(activePlaylist.id)
                activePlaylistId = null
            },
            downloadedIds = downloadedIds,
            activeDownloads = activeDownloads,
            onDownloadTrack = onDownloadTrack,
            onCancelDownload = onCancelDownload,
            modifier = modifier,
        )
        return
    }

    val glass = LocalGlassTokens.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("library_screen"),
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        // Top segmented Library | Playlists pill + right actions pill (Screenshot 6)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = glass.pillFill,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SegmentedHeaderPill(
                        label = stringResource(R.string.library_tab_library),
                        icon = Icons.Rounded.LibraryMusic,
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("library_tab_favorites"),
                    )
                    SegmentedHeaderPill(
                        label = stringResource(R.string.library_tab_playlists),
                        icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("library_tab_playlists"),
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = glass.pillFill,
                tonalElevation = 2.dp,
                modifier = Modifier.height(50.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 2.dp),
                ) {
                    IconButton(
                        onClick = onRequestCreatePlaylist,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("create_playlist_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_create_playlist),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(
                        onClick = onOpenAccount,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("library_account_button"),
                    ) {
                        UserAvatar(user = currentUser, size = 34.dp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (selectedTab == 0) {
                // 2-column NepTune-style quick-access tile grid (Screenshot 6)
                item(key = "library_tiles") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LibraryQuickTile(
                                title = stringResource(R.string.library_liked_music),
                                subtitle = stringResource(R.string.library_songs_count, favorites.size),
                                icon = Icons.Rounded.Favorite,
                                iconBrush = Brush.linearGradient(
                                    listOf(Color(0xFFEC4899), Color(0xFFA855F7))
                                ),
                                iconTint = Color.White,
                                onClick = {
                                    if (favorites.isNotEmpty()) {
                                        onPlayTracks(favorites, 0, false)
                                    }
                                },
                                previewThumbs = favorites.take(3).mapNotNull { it.artworkSmallUrl },
                                isFeatured = true,
                                modifier = Modifier.weight(1f),
                            )
                            LibraryQuickTile(
                                title = stringResource(R.string.library_local_files),
                                subtitle = stringResource(R.string.library_songs_count, localTrackCount),
                                icon = Icons.Rounded.FolderOpen,
                                iconBrush = Brush.linearGradient(
                                    listOf(Color(0xFF475569), Color(0xFF64748B))
                                ),
                                iconTint = Color.White,
                                onClick = onOpenSettings,
                                isFeatured = true,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LibraryCompactTile(
                                title = stringResource(R.string.library_replay),
                                subtitle = if (recentlyPlayed.isNotEmpty()) {
                                    stringResource(R.string.library_songs_count, recentlyPlayed.size)
                                } else {
                                    stringResource(R.string.library_replay_subtitle)
                                },
                                icon = Icons.Rounded.History,
                                onClick = {
                                    if (recentlyPlayed.isNotEmpty()) {
                                        onPlayTracks(recentlyPlayed, 0, false)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            LibraryCompactTile(
                                title = stringResource(R.string.library_favourite_artists),
                                subtitle = stringResource(R.string.library_artists_count, favoriteArtistsCount),
                                icon = Icons.Rounded.Star,
                                onClick = onEditFavoriteArtists,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LibraryCompactTile(
                                title = stringResource(R.string.library_downloads),
                                subtitle = if (downloadedTracks.isNotEmpty()) {
                                    "${downloadedTracks.size} · ${formatStorageSize(downloadedTotalBytes)}"
                                } else {
                                    "Listen offline"
                                },
                                icon = Icons.Rounded.DownloadDone,
                                onClick = { isViewingDownloads = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("library_downloads_tile"),
                            )
                            LibraryCompactTile(
                                title = stringResource(R.string.library_music_sources),
                                subtitle = stringResource(R.string.library_music_sources_subtitle),
                                icon = Icons.Rounded.Radio,
                                onClick = onOpenSettings,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Recently played horizontal row (Screenshot 6)
                if (recentlyPlayed.isNotEmpty()) {
                    item(key = "library_recently_played") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.library_recently_played),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                itemsIndexed(
                                    items = recentlyPlayed.take(12),
                                    key = { _, item -> "lib_recent_${item.id}" },
                                ) { idx, track ->
                                    Column(
                                        modifier = Modifier
                                            .width(126.dp)
                                            .clickable { onPlayTracks(recentlyPlayed, idx, false) },
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        TrackArtworkImage(
                                            artworkUrl = track.artworkSmallUrl ?: track.artworkUrl,
                                            contentDescription = track.title,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.size(126.dp),
                                        )
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Liked tracks list
                if (favorites.isEmpty()) {
                    item(key = "fav_empty") {
                        GlassEmptyOrErrorState(
                            icon = Icons.Rounded.FavoriteBorder,
                            title = stringResource(R.string.library_favorites_empty_title),
                            body = stringResource(R.string.library_favorites_empty_body),
                        )
                    }
                } else {
                    item(key = "fav_actions") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.library_liked_music),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${favorites.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onPlayTracks(favorites, 0, false) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.action_play_all), maxLines = 1)
                            }
                            GlassChip(
                                label = stringResource(R.string.action_shuffle_all),
                                selected = false,
                                leadingIcon = Icons.Rounded.Shuffle,
                                onClick = { onPlayTracks(favorites, 0, true) },
                            )
                        }
                    }
                    itemsIndexed(
                        items = favorites,
                        key = { _, item -> "fav_${item.id}" },
                    ) { index, track ->
                        TrackRowCard(
                            track = track,
                            isCurrent = currentTrackId == track.id,
                            isPlaying = isPlaying && currentTrackId == track.id,
                            isFavorite = true,
                            isDownloaded = downloadedIds.contains(track.id),
                            downloadProgress = activeDownloads[track.id],
                            onPlay = { onPlayTracks(favorites, index, false) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onDownloadClick = { onDownloadTrack(track) },
                            onCancelDownload = { onCancelDownload(track.id) },
                        )
                    }
                }
            } else {
                if (playlists.isEmpty()) {
                    item(key = "playlists_empty") {
                        GlassEmptyOrErrorState(
                            icon = Icons.Rounded.LibraryMusic,
                            title = stringResource(R.string.library_playlists_empty_title),
                            body = stringResource(R.string.library_playlists_empty_body),
                            actionLabel = stringResource(R.string.action_new_playlist),
                            onAction = onRequestCreatePlaylist,
                        )
                    }
                } else {
                    items(items = playlists, key = { "playlist_${it.id}" }) { playlist ->
                        PlaylistRowCard(
                            playlist = playlist,
                            onClick = { activePlaylistId = playlist.id },
                            onDelete = { onDeletePlaylist(playlist.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentedHeaderPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent
    val fg = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = fg,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LibraryQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBrush: Brush,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    previewThumbs: List<String> = emptyList(),
    isFeatured: Boolean = true,
) {
    GlassPanel(
        shape = RoundedCornerShape(22.dp),
        elevated = isFeatured,
        onClick = onClick,
        modifier = modifier.heightIn(min = 108.dp),
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBrush),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp),
                    )
                }
                if (previewThumbs.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                        previewThumbs.take(3).forEach { url ->
                            TrackArtworkImage(
                                artworkUrl = url,
                                contentDescription = null,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LibraryCompactTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassTokens.current
    GlassPanel(
        shape = RoundedCornerShape(20.dp),
        onClick = onClick,
        modifier = modifier.heightIn(min = 66.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(glass.activePillFill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PlaylistRowCard(
    playlist: PlaylistSummary,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    GlassPanel(
        shape = RoundedCornerShape(22.dp),
        elevated = true,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("playlist_card_${playlist.id}"),
        contentPadding = PaddingValues(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackArtworkImage(
                artworkUrl = playlist.coverArtworkUrl,
                contentDescription = playlist.name,
                modifier = Modifier.size(60.dp),
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(if (playlist.trackCount == 1) "1 track" else "${playlist.trackCount} tracks")
                        if (playlist.description.isNotBlank()) {
                            append(" · ${playlist.description}")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_playlist),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaylistDetailContent(
    playlist: PlaylistSummary,
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    downloadedIds: Set<String> = emptySet(),
    activeDownloads: Map<String, DownloadProgress> = emptyMap(),
    onDownloadTrack: (Track) -> Unit = {},
    onCancelDownload: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassPanel(shape = CircleShape, elevated = true, modifier = Modifier.size(48.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp),
            ) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                if (playlist.description.isNotBlank()) {
                    Text(
                        text = playlist.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onRename) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.cd_rename_playlist),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_playlist),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (tracks.isEmpty()) {
                item(key = "pl_empty") {
                    GlassEmptyOrErrorState(
                        icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        title = stringResource(R.string.library_playlist_empty_title),
                        body = stringResource(R.string.library_playlist_empty_body),
                    )
                }
            } else {
                item(key = "pl_controls") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 4.dp),
                    ) {
                        Button(
                            onClick = { onPlayTracks(tracks, 0, false) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_play_all),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        GlassChip(
                            label = stringResource(R.string.action_shuffle_all),
                            selected = false,
                            leadingIcon = Icons.Rounded.Shuffle,
                            onClick = { onPlayTracks(tracks, 0, true) },
                        )
                    }
                }
                itemsIndexed(
                    items = tracks,
                    key = { _, item -> "pl_${playlist.id}_${item.id}" },
                ) { index, track ->
                    TrackRowCard(
                        track = track,
                        isCurrent = currentTrackId == track.id,
                        isPlaying = isPlaying && currentTrackId == track.id,
                        isFavorite = favoriteIds.contains(track.id),
                        isDownloaded = downloadedIds.contains(track.id),
                        downloadProgress = activeDownloads[track.id],
                        onPlay = { onPlayTracks(tracks, index, false) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onDownloadClick = { onDownloadTrack(track) },
                        onCancelDownload = { onCancelDownload(track.id) },
                        onRemove = { onRemoveTrack(track.id) },
                        removeContentDescription = stringResource(R.string.cd_remove_from_playlist),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadsDetailContent(
    tracks: List<Track>,
    totalBytes: Long,
    currentTrackId: String?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("downloads_screen"),
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassPanel(shape = CircleShape, elevated = true, modifier = Modifier.size(48.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.library_downloads),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${tracks.size} songs · ${formatStorageSize(totalBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (tracks.isNotEmpty()) {
                TextButton(onClick = { confirmClear = true }) {
                    Text(stringResource(R.string.action_clear_downloads))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (tracks.isEmpty()) {
                item(key = "dl_empty") {
                    GlassEmptyOrErrorState(
                        icon = Icons.Rounded.DownloadDone,
                        title = stringResource(R.string.library_downloads_empty_title),
                        body = stringResource(R.string.library_downloads_empty_body),
                    )
                }
            } else {
                item(key = "dl_controls") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 4.dp),
                    ) {
                        Button(
                            onClick = { onPlayTracks(tracks, 0, false) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_play_all), maxLines = 1)
                        }
                        GlassChip(
                            label = stringResource(R.string.action_shuffle_all),
                            selected = false,
                            leadingIcon = Icons.Rounded.Shuffle,
                            onClick = { onPlayTracks(tracks, 0, true) },
                        )
                    }
                }
                itemsIndexed(
                    items = tracks,
                    key = { _, item -> "dl_${item.id}" },
                ) { index, track ->
                    TrackRowCard(
                        track = track,
                        isCurrent = currentTrackId == track.id,
                        isPlaying = isPlaying && currentTrackId == track.id,
                        isFavorite = favoriteIds.contains(track.id),
                        isDownloaded = true,
                        onPlay = { onPlayTracks(tracks, index, false) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onRemove = { onDeleteDownload(track.id) },
                        removeContentDescription = stringResource(R.string.action_delete),
                    )
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.downloads_clear_dialog_title)) },
            text = { Text(stringResource(R.string.downloads_clear_dialog_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearAll()
                }) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}
