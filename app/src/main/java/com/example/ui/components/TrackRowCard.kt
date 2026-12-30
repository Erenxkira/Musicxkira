package com.example.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MusicSourceType
import com.example.data.model.Track
import com.example.data.repository.DownloadProgress
import com.example.data.repository.DownloadStatus
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.TabularTimestampStyle

@Composable
fun TrackRowCard(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    modifier: Modifier = Modifier,
    isDownloaded: Boolean = false,
    downloadProgress: DownloadProgress? = null,
    onDownloadClick: (() -> Unit)? = null,
    onCancelDownload: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    removeContentDescription: String? = null,
) {
    val glass = LocalGlassTokens.current
    val canDownload = !track.isYouTube && !track.isLiveStream && !track.isPreview && track.sourceType != MusicSourceType.LOCAL

    GlassPanel(
        modifier = modifier
            .fillMaxWidth()
            .testTag("track_row_${track.id}"),
        shape = RoundedCornerShape(20.dp),
        fillColor = if (isCurrent) glass.activePillFill else glass.baseFill,
        borderWidth = if (isCurrent) 1.2.dp else 0.8.dp,
        onClick = onPlay,
        contentPadding = PaddingValues(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(54.dp)) {
                TrackArtworkImage(
                    artworkUrl = track.artworkSmallUrl ?: track.artworkUrl,
                    contentDescription = "${track.title} ${stringResource(R.string.cd_album_art)}",
                    modifier = Modifier.size(54.dp),
                    shape = RoundedCornerShape(14.dp),
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Color.Black.copy(alpha = 0.42f),
                                RoundedCornerShape(14.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                    color = if (isCurrent) {
                        glass.accentGlow.copy(alpha = 1f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    softWrap = false,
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
                        softWrap = false,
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
                    if (track.isLiveStream || track.durationSeconds > 0) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .size(3.dp)
                                .background(
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    CircleShape,
                                )
                        )
                        Text(
                            text = if (track.isPreview) "Preview" else track.formattedDuration,
                            style = TabularTimestampStyle,
                            color = if (track.isLiveStream || track.isPreview) {
                                glass.accentGlow.copy(alpha = 1f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                color = glass.pillFill,
                                shape = CircleShape,
                            )
                            .padding(horizontal = 7.dp, vertical = 1.5.dp),
                    ) {
                        Text(
                            text = when {
                                isDownloaded -> stringResource(R.string.badge_offline)
                                track.isPreview -> "${track.sourceName} · 30s"
                                else -> track.sourceName
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = glass.accentGlow.copy(alpha = 1f),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!track.albumName.isNullOrBlank()) {
                        Text(
                            text = track.albumName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }

            if (canDownload && onDownloadClick != null) {
                val isActive = downloadProgress != null &&
                    (downloadProgress.status == DownloadStatus.QUEUED || downloadProgress.status == DownloadStatus.DOWNLOADING)
                IconButton(
                    onClick = {
                        if (isActive) {
                            onCancelDownload?.invoke()
                        } else {
                            onDownloadClick()
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("download_btn_${track.id}"),
                ) {
                    when {
                        isActive -> {
                            val pct = downloadProgress?.progress ?: 0f
                            if (pct > 0f) {
                                CircularProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.2.dp,
                                    color = glass.accentGlow.copy(alpha = 1f),
                                )
                            } else {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = glass.accentGlow.copy(alpha = 1f),
                                )
                            }
                        }
                        isDownloaded -> {
                            Icon(
                                imageVector = Icons.Rounded.DownloadDone,
                                contentDescription = stringResource(R.string.cd_downloaded),
                                tint = glass.accentGlow.copy(alpha = 1f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = stringResource(R.string.cd_download),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            AnimatedFavoriteButton(
                isFavorite = isFavorite,
                onToggle = onToggleFavorite,
                iconSize = 20.dp,
                testTag = "fav_btn_${track.id}",
            )

            IconButton(
                onClick = onAddToPlaylist,
                modifier = Modifier.testTag("playlist_add_btn_${track.id}"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    contentDescription = stringResource(R.string.cd_add_to_playlist),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }

            if (onRemove != null) {
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = removeContentDescription ?: stringResource(R.string.cd_remove_from_playlist),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun TrackListShimmer(count: Int = 6) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        repeat(count) {
            GlassPanel(
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    GlassShimmerBox(
                        modifier = Modifier.size(54.dp),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        GlassShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .height(15.dp),
                            shape = CircleShape,
                        )
                        GlassShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth(0.42f)
                                .height(12.dp),
                            shape = CircleShape,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    GlassShimmerBox(
                        modifier = Modifier.size(28.dp),
                        shape = CircleShape,
                    )
                }
            }
        }
    }
}
