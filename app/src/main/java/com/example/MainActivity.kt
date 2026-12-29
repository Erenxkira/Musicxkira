package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AnimationMode
import com.example.data.model.MusicSourceItem
import com.example.data.model.PlaylistSummary
import com.example.data.model.ThemePreference
import com.example.data.model.Track
import com.example.ui.AppDestination
import com.example.ui.KiraViewModel
import com.example.ui.components.AddOrEditSourceSheet
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.FrostedBarSurface
import com.example.ui.components.GlassPanel
import com.example.ui.components.LiquidAmbientBackground
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.PlaylistEditorDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AlbumPaletteExtractor
import com.example.ui.theme.AmbientPalette
import com.example.ui.theme.KiraMusicTheme
import com.example.ui.theme.LocalAnimationMode
import com.example.ui.theme.LocalGlassTokens

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as KiraApplication).container
        setContent {
            val viewModel: KiraViewModel = viewModel(
                factory = KiraViewModel.Factory(appContainer),
            )
            KiraMusicApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun KiraMusicApp(viewModel: KiraViewModel) {
    val context = LocalContext.current
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allSources by viewModel.allSources.collectAsStateWithLifecycle()
    val localTracks by viewModel.localTracks.collectAsStateWithLifecycle()
    val sourceTestResult by viewModel.sourceTestResult.collectAsStateWithLifecycle()

    val systemDark = isSystemInDarkTheme()
    val isDark = when (settings.themePreference) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    var ambientPalette by remember(isDark) {
        mutableStateOf(if (isDark) AmbientPalette.DefaultDark else AmbientPalette.DefaultLight)
    }

    val artForPalette = playbackState.currentTrack?.artworkSmallUrl
        ?: playbackState.currentTrack?.artworkUrl

    LaunchedEffect(artForPalette, isDark) {
        ambientPalette = AlbumPaletteExtractor.extract(
            context = context,
            imageUrl = artForPalette,
            isDark = isDark,
        )
    }

    // Request notification permission gently on Android 13+ when user starts playing music
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Playback continues either way */ },
    )
    var askedNotificationPermission by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(playbackState.isPlaying) {
        if (playbackState.isPlaying && !askedNotificationPermission && Build.VERSION.SDK_INT >= 33) {
            askedNotificationPermission = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Zero-permission Storage Access Framework picker for importing local audio files
    val localAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                viewModel.importLocalFiles(uris)
            }
        },
    )

    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.HOME) }
    var isNowPlayingExpanded by rememberSaveable { mutableStateOf(false) }
    var isSettingsOpen by rememberSaveable { mutableStateOf(false) }
    var trackForPlaylistSheet by remember { mutableStateOf<Track?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var playlistToRename by remember { mutableStateOf<PlaylistSummary?>(null) }
    var showAddSourceSheet by remember { mutableStateOf(false) }
    var editingSource by remember { mutableStateOf<MusicSourceItem?>(null) }

    LaunchedEffect(playbackState.currentTrack) {
        if (playbackState.currentTrack == null) {
            isNowPlayingExpanded = false
        }
    }

    KiraMusicTheme(
        settings = settings,
        ambientPalette = ambientPalette,
    ) {
        val animMode = LocalAnimationMode.current
        val glass = LocalGlassTokens.current

        Box(modifier = Modifier.fillMaxSize()) {
            LiquidAmbientBackground(modifier = Modifier.fillMaxSize()) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 700.dp
                    val hasMiniPlayer = playbackState.currentTrack != null
                    val density = LocalDensity.current
                    val navInsetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    var bottomDockHeightPx by remember { mutableIntStateOf(0) }
                    val fallbackDockHeight = navInsetBottom + if (useRail) {
                        if (hasMiniPlayer) 88.dp else 16.dp
                    } else {
                        if (hasMiniPlayer) 168.dp else 96.dp
                    }
                    val measuredDockHeight = if (bottomDockHeightPx > 0) {
                        maxOf(with(density) { bottomDockHeightPx.toDp() }, navInsetBottom)
                    } else {
                        fallbackDockHeight
                    }
                    val contentBottomPadding = measuredDockHeight + 12.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = if (glass.isDark) {
                                    Color(0xFF0E1422).copy(alpha = 0.94f)
                                } else {
                                    Color(0xFFF6F8FC).copy(alpha = 0.94f)
                                },
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .windowInsetsPadding(WindowInsets.navigationBars),
                            ) {
                                Spacer(modifier = Modifier.height(16.dp))
                                NavTab.entries.forEach { tab ->
                                    val selected = currentDestination == tab.destination
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentDestination = tab.destination },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.statusBars),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 720.dp),
                            ) {
                                when (currentDestination) {
                                    AppDestination.HOME -> HomeScreen(
                                        state = homeState,
                                        currentTrackId = playbackState.currentTrack?.id,
                                        isPlaying = playbackState.isPlaying,
                                        favoriteIds = favoriteIds,
                                        bottomPadding = contentBottomPadding,
                                        onSelectGenre = viewModel::selectGenre,
                                        onSelectTimeframe = viewModel::selectTimeframe,
                                        onRetry = viewModel::loadTrending,
                                        onPlayTracks = { tracks, idx, shuffle ->
                                            viewModel.playbackManager.playTracks(tracks, idx, shuffle)
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onAddToPlaylist = { trackForPlaylistSheet = it },
                                        onOpenSettings = { isSettingsOpen = true },
                                    )

                                    AppDestination.SEARCH -> SearchScreen(
                                        state = searchState,
                                        currentTrackId = playbackState.currentTrack?.id,
                                        isPlaying = playbackState.isPlaying,
                                        favoriteIds = favoriteIds,
                                        bottomPadding = contentBottomPadding,
                                        onQueryChange = viewModel::onSearchQueryChange,
                                        onSubmitQuery = viewModel::submitSearch,
                                        onPlayTracks = { tracks, idx ->
                                            viewModel.playbackManager.playTracks(tracks, idx, null)
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onAddToPlaylist = { trackForPlaylistSheet = it },
                                        onOpenSettings = { isSettingsOpen = true },
                                    )

                                    AppDestination.LIBRARY -> LibraryScreen(
                                        favorites = favorites,
                                        playlists = playlists,
                                        currentTrackId = playbackState.currentTrack?.id,
                                        isPlaying = playbackState.isPlaying,
                                        favoriteIds = favoriteIds,
                                        bottomPadding = contentBottomPadding,
                                        observeTracksForPlaylist = viewModel::observeTracksForPlaylist,
                                        onPlayTracks = { tracks, idx, shuffle ->
                                            viewModel.playbackManager.playTracks(tracks, idx, shuffle)
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onAddToPlaylist = { trackForPlaylistSheet = it },
                                        onRemoveFromPlaylist = viewModel::removeTrackFromPlaylist,
                                        onRequestCreatePlaylist = { showCreatePlaylistDialog = true },
                                        onRequestRenamePlaylist = { playlistToRename = it },
                                        onDeletePlaylist = viewModel::deletePlaylist,
                                        onOpenSettings = { isSettingsOpen = true },
                                    )
                                }
                            }
                        }
                    }

                    // Bottom floating liquid-glass MiniPlayer + NavigationBar dock (measured dynamically)
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .onSizeChanged { size ->
                                if (!isSettingsOpen && !isNowPlayingExpanded) {
                                    bottomDockHeightPx = size.height
                                }
                            }
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AnimatedVisibility(
                            visible = playbackState.currentTrack != null && !isNowPlayingExpanded && !isSettingsOpen,
                            enter = when (animMode) {
                                AnimationMode.OFF -> fadeIn(tween(0))
                                AnimationMode.REDUCED -> fadeIn(tween(120))
                                AnimationMode.FULL -> slideInVertically(
                                    spring(dampingRatio = Spring.DampingRatioLowBouncy)
                                ) { it } + fadeIn()
                            },
                            exit = when (animMode) {
                                AnimationMode.OFF -> fadeOut(tween(0))
                                AnimationMode.REDUCED -> fadeOut(tween(100))
                                AnimationMode.FULL -> slideOutVertically { it } + fadeOut()
                            },
                        ) {
                            MiniPlayerBar(
                                playbackState = playbackState,
                                onExpand = { isNowPlayingExpanded = true },
                                onTogglePlayPause = viewModel.playbackManager::togglePlayPause,
                                onNext = viewModel.playbackManager::next,
                            )
                        }

                        if (!useRail && !isSettingsOpen) {
                            LiquidGlassNavBar(
                                currentDestination = currentDestination,
                                onSelect = { currentDestination = it },
                            )
                        }
                    }
                }
            }

            // Full-screen Settings overlay
            AnimatedVisibility(
                visible = isSettingsOpen,
                enter = when (animMode) {
                    AnimationMode.OFF -> fadeIn(tween(0))
                    AnimationMode.REDUCED -> fadeIn(tween(140))
                    AnimationMode.FULL -> slideInHorizontally(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    ) { it } + fadeIn(tween(220))
                },
                exit = when (animMode) {
                    AnimationMode.OFF -> fadeOut(tween(0))
                    AnimationMode.REDUCED -> fadeOut(tween(120))
                    AnimationMode.FULL -> slideOutHorizontally(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                        )
                    ) { it } + fadeOut(tween(180))
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                SettingsScreen(
                    settings = settings,
                    allSources = allSources,
                    localTrackCount = localTracks.size,
                    onBack = { isSettingsOpen = false },
                    onUpdateSettings = viewModel::updateSettings,
                    onResetDefaults = viewModel::resetCustomizationDefaults,
                    onToggleSourceEnabled = viewModel::toggleSourceEnabled,
                    onSetDefaultSource = viewModel::setDefaultSource,
                    onAddCustomSource = {
                        viewModel.clearSourceTestResult()
                        editingSource = null
                        showAddSourceSheet = true
                    },
                    onEditCustomSource = { source ->
                        viewModel.clearSourceTestResult()
                        editingSource = source
                        showAddSourceSheet = true
                    },
                    onDeleteCustomSource = viewModel::deleteCustomSource,
                    onImportLocalFiles = { localAudioPicker.launch(arrayOf("audio/*")) },
                    onClearLocalFiles = viewModel::clearLocalFiles,
                )
            }

            // Full-screen expandable Now Playing overlay
            AnimatedVisibility(
                visible = isNowPlayingExpanded && playbackState.currentTrack != null && !isSettingsOpen,
                enter = when (animMode) {
                    AnimationMode.OFF -> fadeIn(tween(0))
                    AnimationMode.REDUCED -> fadeIn(tween(140))
                    AnimationMode.FULL -> slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    ) { it } + fadeIn(tween(220))
                },
                exit = when (animMode) {
                    AnimationMode.OFF -> fadeOut(tween(0))
                    AnimationMode.REDUCED -> fadeOut(tween(120))
                    AnimationMode.FULL -> slideOutVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                        )
                    ) { it } + fadeOut(tween(180))
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                val activeId = playbackState.currentTrack?.id
                NowPlayingSheet(
                    playbackState = playbackState,
                    lyricsState = lyricsState,
                    settings = settings,
                    isFavorite = activeId != null && favoriteIds.contains(activeId),
                    onCollapse = { isNowPlayingExpanded = false },
                    onTogglePlayPause = viewModel.playbackManager::togglePlayPause,
                    onSeekTo = viewModel.playbackManager::seekTo,
                    onNext = viewModel.playbackManager::next,
                    onPrevious = viewModel.playbackManager::previous,
                    onToggleShuffle = viewModel.playbackManager::toggleShuffle,
                    onCycleRepeat = viewModel.playbackManager::cycleRepeatMode,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onAddToPlaylist = { trackForPlaylistSheet = it },
                    onRetryLyrics = viewModel::retryLyrics,
                    onPlayQueueIndex = viewModel.playbackManager::playQueueIndex,
                    onRemoveFromQueue = viewModel.playbackManager::removeFromQueue,
                    onMoveQueueItem = viewModel.playbackManager::moveQueueItem,
                    onClearQueue = viewModel.playbackManager::clearQueue,
                )
            }

            // Modals
            trackForPlaylistSheet?.let { track ->
                val containingIds by remember(track.id) {
                    viewModel.observePlaylistIdsContainingTrack(track.id)
                }.collectAsStateWithLifecycle(initialValue = emptySet())

                AddToPlaylistSheet(
                    track = track,
                    playlists = playlists,
                    containingPlaylistIds = containingIds,
                    onDismiss = { trackForPlaylistSheet = null },
                    onAddToPlaylist = { playlistId ->
                        viewModel.addTrackToPlaylist(playlistId, track)
                    },
                    onCreateNewPlaylist = {
                        showCreatePlaylistDialog = true
                    },
                )
            }

            if (showCreatePlaylistDialog) {
                PlaylistEditorDialog(
                    title = stringResource(R.string.dialog_create_playlist_title),
                    confirmLabel = stringResource(R.string.action_create),
                    onDismiss = { showCreatePlaylistDialog = false },
                    onConfirm = { name, desc ->
                        val pendingTrack = trackForPlaylistSheet
                        viewModel.createPlaylist(name, desc) { newId ->
                            if (pendingTrack != null) {
                                viewModel.addTrackToPlaylist(newId, pendingTrack)
                            }
                        }
                        showCreatePlaylistDialog = false
                    },
                )
            }

            playlistToRename?.let { playlist ->
                PlaylistEditorDialog(
                    title = stringResource(R.string.dialog_rename_playlist_title),
                    confirmLabel = stringResource(R.string.action_save),
                    initialName = playlist.name,
                    initialDescription = playlist.description,
                    onDismiss = { playlistToRename = null },
                    onConfirm = { name, desc ->
                        viewModel.renamePlaylist(playlist.id, name, desc)
                        playlistToRename = null
                    },
                )
            }

            if (showAddSourceSheet) {
                AddOrEditSourceSheet(
                    editingSource = editingSource,
                    testResult = sourceTestResult,
                    onTestSource = viewModel::testCustomSource,
                    onClearTestResult = viewModel::clearSourceTestResult,
                    onSave = { id, name, type, url, artist, artworkUrl, lyricsUrl ->
                        viewModel.saveCustomSource(
                            id = id,
                            name = name,
                            type = type,
                            url = url,
                            artist = artist,
                            artworkUrl = artworkUrl,
                            lyricsUrl = lyricsUrl,
                        )
                        showAddSourceSheet = false
                        editingSource = null
                    },
                    onDismiss = {
                        viewModel.clearSourceTestResult()
                        showAddSourceSheet = false
                        editingSource = null
                    },
                )
            }
        }
    }
}

private enum class NavTab(
    val destination: AppDestination,
    val labelRes: Int,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val testTag: String,
) {
    HOME(AppDestination.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    SEARCH(AppDestination.SEARCH, R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search, "nav_search"),
    LIBRARY(AppDestination.LIBRARY, R.string.nav_library, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
}

@Composable
private fun LiquidGlassNavBar(
    currentDestination: AppDestination,
    onSelect: (AppDestination) -> Unit,
) {
    val glass = LocalGlassTokens.current
    FrostedBarSurface(
        shape = RoundedCornerShape(30.dp),
        borderWidth = 1.1.dp,
        tintStrength = 0.12f,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            NavTab.entries.forEach { tab ->
                val selected = currentDestination == tab.destination
                GlassPanel(
                    shape = CircleShape,
                    fillColor = if (selected) glass.activePillFill else Color.Transparent,
                    borderWidth = if (selected) 0.9.dp else 0.dp,
                    onClick = { onSelect(tab.destination) },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag(tab.testTag),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                            contentDescription = stringResource(tab.labelRes),
                            tint = if (selected) {
                                glass.accentGlow.copy(alpha = 1f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) {
                                glass.accentGlow.copy(alpha = 1f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
