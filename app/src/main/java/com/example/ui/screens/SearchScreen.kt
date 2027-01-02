package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AUDIUS_GENRES
import com.example.data.model.INDIA_MUSIC_CHIPS
import com.example.data.model.Track
import com.example.data.repository.DownloadProgress
import com.example.ui.SearchUiState
import com.example.ui.TrackListUiState
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassEmptyOrErrorState
import com.example.ui.components.GlassPanel
import com.example.ui.components.TrackListShimmer
import com.example.ui.components.TrackRowCard
import com.example.ui.theme.LocalGlassTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    state: SearchUiState,
    currentTrackId: String?,
    isPlaying: Boolean,
    favoriteIds: Set<String>,
    bottomPadding: Dp,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAudioSources: () -> Unit = onOpenSettings,
    downloadedIds: Set<String> = emptySet(),
    activeDownloads: Map<String, DownloadProgress> = emptyMap(),
    onDownloadTrack: (Track) -> Unit = {},
    onCancelDownload: (String) -> Unit = {},
    showYouTubeSetupHint: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val glass = LocalGlassTokens.current
    val focusManager = LocalFocusManager.current
    val uriHandler = LocalUriHandler.current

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
                text = stringResource(R.string.nav_search),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            )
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
        }
        Spacer(modifier = Modifier.height(12.dp))

        // Liquid glass search bar
        GlassPanel(
            shape = CircleShape,
            elevated = true,
            borderWidth = 1.1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp),
            contentPadding = PaddingValues(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = glass.accentGlow,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                BasicTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(glass.accentGlow),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                            onSubmitQuery(state.query)
                        }
                    ),
                    decorationBox = { innerTextField ->
                        if (state.query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_input"),
                )
                if (state.query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.testTag("clear_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!state.hasSearched) {
                item(key = "discover_prompt") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(R.string.search_indian_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            INDIA_MUSIC_CHIPS.forEach { chip ->
                                GlassChip(
                                    label = chip,
                                    selected = false,
                                    onClick = {
                                        focusManager.clearFocus()
                                        onSubmitQuery(chip)
                                    },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.search_discover_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AUDIUS_GENRES.filter { it != "All" && it !in INDIA_MUSIC_CHIPS }.forEach { genre ->
                                GlassChip(
                                    label = genre,
                                    selected = false,
                                    onClick = {
                                        focusManager.clearFocus()
                                        onSubmitQuery(genre)
                                    },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        GlassEmptyOrErrorState(
                            icon = Icons.Rounded.Search,
                            title = stringResource(R.string.nav_search),
                            body = stringResource(R.string.search_empty_prompt),
                        )
                    }
                }
            } else {
                state.sourceNotice?.takeIf { it.isNotBlank() }?.let { notice ->
                    item(key = "search_source_notice") {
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
                if (showYouTubeSetupHint) {
                    item(key = "youtube_full_songs_hint") {
                        GlassPanel(
                            shape = RoundedCornerShape(20.dp),
                            borderWidth = 0.9.dp,
                            onClick = onOpenAudioSources,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SmartDisplay,
                                        contentDescription = null,
                                        tint = glass.accentGlow.copy(alpha = 1f),
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "Search all original full songs",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "Audius only hosts indie uploads. Add a free YouTube Data API v3 key to search & play original studio songs right inside KiraTune.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    FilledTonalButton(
                                        onClick = onOpenAudioSources,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("setup_youtube_api_button"),
                                    ) {
                                        Text("Add free API key")
                                    }
                                    if (state.query.trim().isNotEmpty()) {
                                        TextButton(
                                            onClick = {
                                                val encoded = Uri.encode(state.query.trim())
                                                runCatching {
                                                    uriHandler.openUri("https://music.youtube.com/search?q=$encoded")
                                                }
                                            },
                                            colors = ButtonDefaults.textButtonColors(
                                                contentColor = glass.accentGlow.copy(alpha = 1f),
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("open_yt_music_search_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.OpenInNew,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("YouTube Music")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                when (val results = state.resultsState) {
                    is TrackListUiState.Loading -> {
                        item(key = "search_loading") {
                            TrackListShimmer(count = 6)
                        }
                    }

                    is TrackListUiState.Error -> {
                        item(key = "search_error") {
                            GlassEmptyOrErrorState(
                                icon = Icons.Rounded.CloudOff,
                                title = stringResource(R.string.search_error_title),
                                body = results.message,
                                actionLabel = stringResource(R.string.action_retry),
                                onAction = { onSubmitQuery(state.query) },
                            )
                        }
                    }

                    is TrackListUiState.NoSourcesEnabled -> {
                        item(key = "search_no_sources") {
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
                        item(key = "search_empty") {
                            GlassEmptyOrErrorState(
                                icon = Icons.Rounded.SearchOff,
                                title = stringResource(R.string.search_no_results_title),
                                body = stringResource(R.string.search_no_results_body),
                            )
                        }
                    }

                    is TrackListUiState.Success -> {
                        itemsIndexed(
                            items = results.tracks,
                            key = { _, item -> "search_${item.id}" },
                        ) { index, track ->
                            TrackRowCard(
                                track = track,
                                isCurrent = currentTrackId == track.id,
                                isPlaying = isPlaying && currentTrackId == track.id,
                                isFavorite = favoriteIds.contains(track.id),
                                isDownloaded = downloadedIds.contains(track.id),
                                downloadProgress = activeDownloads[track.id],
                                onPlay = { onPlayTracks(results.tracks, index) },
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
    }
}
