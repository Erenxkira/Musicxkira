package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassEmptyOrErrorState
import com.example.ui.components.GlassPanel
import com.example.ui.components.TrackArtworkImage
import com.example.ui.components.TrackRowCard
import com.example.ui.theme.LocalGlassTokens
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
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var activePlaylistId by remember { mutableStateOf<Long?>(null) }

    val activePlaylist = remember(activePlaylistId, playlists) {
        playlists.firstOrNull { it.id == activePlaylistId }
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
            modifier = modifier,
        )
        return
    }

    val glass = LocalGlassTokens.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.library_title),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassPanel(
                    shape = CircleShape,
                    elevated = true,
                    modifier = Modifier.size(48.dp),
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = glass.accentGlow,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                GlassPanel(
                    shape = CircleShape,
                    elevated = true,
                    modifier = Modifier.size(48.dp),
                ) {
                    IconButton(
                        onClick = onRequestCreatePlaylist,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("create_playlist_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_create_playlist),
                            tint = glass.accentGlow,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            GlassChip(
                label = "${stringResource(R.string.library_tab_favorites)} (${favorites.size})",
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                modifier = Modifier.testTag("library_tab_favorites"),
            )
            GlassChip(
                label = "${stringResource(R.string.library_tab_playlists)} (${playlists.size})",
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                modifier = Modifier.testTag("library_tab_playlists"),
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (selectedTab == 0) {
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
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 4.dp),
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
                            onPlay = { onPlayTracks(favorites, index, false) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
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
                        onPlay = { onPlayTracks(tracks, index, false) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onRemove = { onRemoveTrack(track.id) },
                        removeContentDescription = stringResource(R.string.cd_remove_from_playlist),
                    )
                }
            }
        }
    }
}
