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
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Radio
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
import com.example.ui.components.AccountSheet
import com.example.ui.components.AddOrEditSourceSheet
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.FrostedBarSurface
import com.example.ui.components.GlassPanel
import com.example.playback.PlaybackUiState
import com.example.ui.components.KiraSplashOverlay
import com.example.ui.components.LiquidAmbientBackground
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.PlaylistEditorDialog
import com.example.ui.components.YouTubePlayerController
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.EditFavoriteArtistsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.OnboardingFlow
import com.example.ui.screens.RadioScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import androidx.compose.foundation.background
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.ui.graphics.Brush
import com.example.data.model.PageTransition
import com.example.ui.theme.AlbumPaletteExtractor
import com.example.ui.theme.AmbientPalette
import com.example.ui.theme.KiraMusicTheme
import com.example.ui.theme.LocalAnimationMode
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.rememberKiraHaptics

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
    val youtubeState by viewModel.youtubeState.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allSources by viewModel.allSources.collectAsStateWithLifecycle()
    val effectsStatus by viewModel.effectsStatus.collectAsStateWithLifecycle()
    val localTracks by viewModel.localTracks.collectAsStateWithLifecycle()
    val sourceTestResult by viewModel.sourceTestResult.collectAsStateWithLifecycle()
    val youtubeKeyTestResult by viewModel.youtubeKeyTestResult.collectAsStateWithLifecycle()
    val onboardingState by viewModel.onboardingState.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val downloadedTracks by viewModel.downloadedTracks.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedIds.collectAsStateWithLifecycle()
    val downloadedTotalBytes by viewModel.downloadedTotalBytes.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val downloadMessage by viewModel.downloadMessage.collectAsStateWithLifecycle()
    val youtubeController = remember { YouTubePlayerController() }
    var tipDismissedVersion by rememberSaveable { mutableIntStateOf(-1) }
    var showSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(downloadMessage) {
        if (downloadMessage != null) {
            kotlinx.coroutines.delay(2_600L)
            viewModel.clearDownloadMessage()
        }
    }

    val isYouTubeMode = youtubeState.currentTrack != null
    val displayPlaybackState = remember(playbackState, youtubeState, isYouTubeMode) {
        if (isYouTubeMode) {
            PlaybackUiState(
                currentTrack = youtubeState.currentTrack,
                queue = youtubeState.queue,
                currentIndex = youtubeState.currentIndex,
                isPlaying = youtubeState.isPlaying,
                isBuffering = youtubeState.isBuffering,
                positionMs = youtubeState.positionMs,
                durationMs = youtubeState.durationMs,
                errorMessage = youtubeState.errorMessage,
            )
        } else {
            playbackState
        }
    }

    val systemDark = isSystemInDarkTheme()
    val isDark = when (settings.themePreference) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    var ambientPalette by remember(isDark) {
        mutableStateOf(if (isDark) AmbientPalette.DefaultDark else AmbientPalette.DefaultLight)
    }

    val artForPalette = displayPlaybackState.currentTrack?.artworkSmallUrl
        ?: displayPlaybackState.currentTrack?.artworkUrl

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
    var openSettingsToAudioSources by rememberSaveable { mutableStateOf(false) }
    var isAboutOpen by rememberSaveable { mutableStateOf(false) }
    var isAccountSheetOpen by remember { mutableStateOf(false) }
    var isEditingArtists by rememberSaveable { mutableStateOf(false) }
    var trackForPlaylistSheet by remember { mutableStateOf<Track?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var playlistToRename by remember { mutableStateOf<PlaylistSummary?>(null) }
    var showAddSourceSheet by remember { mutableStateOf(false) }
    var editingSource by remember { mutableStateOf<MusicSourceItem?>(null) }

    LaunchedEffect(displayPlaybackState.currentTrack) {
        if (displayPlaybackState.currentTrack == null) {
            isNowPlayingExpanded = false
        }
    }

    KiraMusicTheme(
        settings = settings,
        ambientPalette = ambientPalette,
    ) {
        val animMode = LocalAnimationMode.current
        val glass = LocalGlassTokens.current
        val haptic = rememberKiraHaptics()

        if (!onboardingState.isSettingsLoaded) {
            LiquidAmbientBackground(modifier = Modifier.fillMaxSize()) {}
            return@KiraMusicTheme
        }

        if (!onboardingState.onboardingCompleted) {
            Box(modifier = Modifier.fillMaxSize()) {
                OnboardingFlow(
                    state = onboardingState,
                    onGoogleSignedIn = { user, fromOnboarding, onNeedsArtistsStep ->
                        viewModel.onGoogleSignedIn(user, fromOnboarding, onNeedsArtistsStep)
                    },
                    onArtistSearchChange = viewModel::onArtistSearchChange,
                    onRetryLoadArtists = { viewModel.loadPopularArtists() },
                    onRegionFilterChange = { region -> viewModel.loadPopularArtists(region) },
                    onFinishWithArtists = viewModel::completeOnboarding,
                    onSkipArtists = viewModel::skipArtistSelection,
                )
                if (showSplash) {
                    KiraSplashOverlay(onFinished = { showSplash = false })
                }
            }
            return@KiraMusicTheme
        }

        Box(modifier = Modifier.fillMaxSize()) {
            LiquidAmbientBackground(modifier = Modifier.fillMaxSize()) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 700.dp
                    val hasMiniPlayer = displayPlaybackState.currentTrack != null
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
                                NavigationRailItem(
                                    selected = currentDestination == AppDestination.SEARCH,
                                    onClick = { currentDestination = AppDestination.SEARCH },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentDestination == AppDestination.SEARCH) Icons.Rounded.Search else Icons.Outlined.Search,
                                            contentDescription = stringResource(R.string.nav_search),
                                        )
                                    },
                                    label = { Text(stringResource(R.string.nav_search)) },
                                )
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
                                        currentTrackId = displayPlaybackState.currentTrack?.id,
                                        isPlaying = displayPlaybackState.isPlaying,
                                        favoriteIds = favoriteIds,
                                        bottomPadding = contentBottomPadding,
                                        onSelectGenre = viewModel::selectGenre,
                                        onSelectTimeframe = viewModel::selectTimeframe,
                                        onRetry = viewModel::loadTrending,
                                        onPlayTracks = { tracks, idx, shuffle ->
                                            viewModel.playTracksWithRouting(
                                                tracks = tracks,
                                                startIndex = idx,
                                                shuffle = shuffle,
                                                onOpenVideoScreen = { isNowPlayingExpanded = true },
                                            )
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onAddToPlaylist = { trackForPlaylistSheet = it },
                                        onOpenSettings = { isSettingsOpen = true },
                                        recentlyPlayed = recentlyPlayed,
                                        favorites = favorites,
                                        currentUser = currentUser,
                                        onOpenAccount = { isAccountSheetOpen = true },
                                        onEditFavoriteArtists = {
                                            viewModel.onArtistSearchChange("")
                                            if (onboardingState.artistsCatalog.isEmpty()) {
                                                viewModel.loadPopularArtists()
                                            }
                                            isEditingArtists = true
                                        },
                                        onOpenRadio = { currentDestination = AppDestination.RADIO },
                                        downloadedIds = downloadedIds,
                                        activeDownloads = activeDownloads,
                                        onDownloadTrack = viewModel::downloadTrack,
                                        onCancelDownload = viewModel::cancelDownload,
                                    )

                                    AppDestination.RADIO -> RadioScreen(
                                        homeState = homeState,
                                        favorites = favorites,
                                        recentlyPlayed = recentlyPlayed,
                                        currentUser = currentUser,
                                        bottomPadding = contentBottomPadding,
                                        onPlayTracks = { tracks, idx, shuffle ->
                                            viewModel.playTracksWithRouting(
                                                tracks = tracks,
                                                startIndex = idx,
                                                shuffle = shuffle,
                                                onOpenVideoScreen = { isNowPlayingExpanded = true },
                                            )
                                        },
                                        onOpenAccount = { isAccountSheetOpen = true },
                                    )

                                    AppDestination.SEARCH -> SearchScreen(
                                        state = searchState,
                                        currentTrackId = displayPlaybackState.currentTrack?.id,
                                        isPlaying = displayPlaybackState.isPlaying,
                                        favoriteIds = favoriteIds,
                                        bottomPadding = contentBottomPadding,
                                        onQueryChange = viewModel::onSearchQueryChange,
                                        onSubmitQuery = viewModel::submitSearch,
                                        onPlayTracks = { tracks, idx ->
                                            viewModel.playTracksWithRouting(
                                                tracks = tracks,
                                                startIndex = idx,
                                                shuffle = null,
                                                onOpenVideoScreen = { isNowPlayingExpanded = true },
                                            )
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onAddToPlaylist = { trackForPlaylistSheet = it },
                                        onOpenSettings = {
                                            openSettingsToAudioSources = false
                                            isSettingsOpen = true
                                        },
                                        onOpenAudioSources = {
                                            openSettingsToAudioSources = true
                                            isSettingsOpen = true
                                        },
                                        downloadedIds = downloadedIds,
                                        activeDownloads = activeDownloads,
                                        onDownloadTrack = viewModel::downloadTrack,
                                        onCancelDownload = viewModel::cancelDownload,
                                        showYouTubeSetupHint = !settings.youtubeEnabled || settings.youtubeApiKey.isBlank(),
                                    )

                                    AppDestination.LIBRARY -> LibraryScreen(
                                        favorites = favorites,
                                        playlists = playlists,
                                        currentTrackId = displayPlaybackState.currentTrack?.id,
                                        isPlaying = displayPlaybackState.isPlaying,
                                        favoriteIds = favoriteIds,
                                        bottomPadding = contentBottomPadding,
                                        observeTracksForPlaylist = viewModel::observeTracksForPlaylist,
                                        onPlayTracks = { tracks, idx, shuffle ->
                                            viewModel.playTracksWithRouting(
                                                tracks = tracks,
                                                startIndex = idx,
                                                shuffle = shuffle,
                                                onOpenVideoScreen = { isNowPlayingExpanded = true },
                                            )
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onAddToPlaylist = { trackForPlaylistSheet = it },
                                        onRemoveFromPlaylist = viewModel::removeTrackFromPlaylist,
                                        onRequestCreatePlaylist = { showCreatePlaylistDialog = true },
                                        onRequestRenamePlaylist = { playlistToRename = it },
                                        onDeletePlaylist = viewModel::deletePlaylist,
                                        onOpenSettings = { isSettingsOpen = true },
                                        recentlyPlayed = recentlyPlayed,
                                        localTrackCount = localTracks.size,
                                        favoriteArtistsCount = onboardingState.favoriteArtists.size,
                                        currentUser = currentUser,
                                        onOpenAccount = { isAccountSheetOpen = true },
                                        onEditFavoriteArtists = {
                                            viewModel.onArtistSearchChange("")
                                            if (onboardingState.artistsCatalog.isEmpty()) {
                                                viewModel.loadPopularArtists()
                                            }
                                            isEditingArtists = true
                                        },
                                        downloadedTracks = downloadedTracks,
                                        downloadedIds = downloadedIds,
                                        downloadedTotalBytes = downloadedTotalBytes,
                                        activeDownloads = activeDownloads,
                                        onDownloadTrack = viewModel::downloadTrack,
                                        onCancelDownload = viewModel::cancelDownload,
                                        onDeleteDownload = viewModel::deleteDownload,
                                        onClearAllDownloads = viewModel::clearAllDownloads,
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
                                if (!isSettingsOpen && !isAboutOpen && !isNowPlayingExpanded) {
                                    bottomDockHeightPx = size.height
                                }
                            }
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Subtle dismissible tip pill above the bottom dock when "Show tips" is enabled
                        if (settings.showTips &&
                            tipDismissedVersion != settings.tipsResetVersion &&
                            !isSettingsOpen && !isAboutOpen && !isNowPlayingExpanded &&
                            currentDestination == AppDestination.HOME
                        ) {
                            GlassPanel(
                                shape = CircleShape,
                                elevated = true,
                                contentPadding = PaddingValues(start = 14.dp, end = 4.dp, top = 0.dp, bottom = 0.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lightbulb,
                                        contentDescription = null,
                                        tint = glass.accentGlow.copy(alpha = 1f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Tip: Open Settings to tune Equalizer, Glass & Lyrics",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    androidx.compose.material3.IconButton(
                                        onClick = { tipDismissedVersion = settings.tipsResetVersion },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Dismiss tip",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = displayPlaybackState.currentTrack != null && !isNowPlayingExpanded && !isSettingsOpen && !isAboutOpen,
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
                                playbackState = displayPlaybackState,
                                onExpand = { isNowPlayingExpanded = true },
                                onTogglePlayPause = {
                                    if (isYouTubeMode) {
                                        isNowPlayingExpanded = true
                                    } else {
                                        viewModel.playbackManager.togglePlayPause()
                                    }
                                },
                                onNext = {
                                    if (isYouTubeMode) {
                                        viewModel.playYouTubeNext()
                                        isNowPlayingExpanded = true
                                    } else {
                                        viewModel.playbackManager.next()
                                    }
                                },
                            )
                        }

                        if (!useRail && !isSettingsOpen && !isAboutOpen && !settings.dockSlidesAway) {
                            LiquidGlassNavBar(
                                currentDestination = currentDestination,
                                onSelect = {
                                    haptic()
                                    currentDestination = it
                                },
                            )
                        } else if (!useRail && !isSettingsOpen && !isAboutOpen && settings.dockSlidesAway) {
                            FrostedBarSurface(
                                shape = CircleShape,
                                borderWidth = 1.dp,
                                tintStrength = 0.08f,
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    NavTab.entries.forEach { tab ->
                                        val selected = currentDestination == tab.destination
                                        androidx.compose.material3.IconButton(
                                            onClick = {
                                                haptic()
                                                currentDestination = tab.destination
                                            },
                                            modifier = Modifier.size(48.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                                tint = if (selected) glass.accentGlow.copy(alpha = 1f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                    androidx.compose.material3.IconButton(
                                        onClick = {
                                            haptic()
                                            currentDestination = AppDestination.SEARCH
                                        },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (currentDestination == AppDestination.SEARCH) Icons.Rounded.Search else Icons.Outlined.Search,
                                            contentDescription = stringResource(R.string.nav_search),
                                            tint = if (currentDestination == AppDestination.SEARCH) glass.accentGlow.copy(alpha = 1f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Frosted top edge OR solid system bar backing
                    if (settings.solidSystemBars) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                                .background(MaterialTheme.colorScheme.background)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
                                .background(MaterialTheme.colorScheme.background)
                        )
                    } else if (glass.frostedTopEdge) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 18.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                            Color.Transparent,
                                        )
                                    )
                                )
                        )
                    }
                }
            }

            // Full-screen Settings overlay honoring PageTransition preference
            AnimatedVisibility(
                visible = isSettingsOpen,
                enter = when {
                    settings.pageTransition == PageTransition.NONE || animMode == AnimationMode.OFF -> fadeIn(tween(0))
                    settings.pageTransition == PageTransition.FADE || animMode == AnimationMode.REDUCED -> fadeIn(tween(150))
                    else -> slideInHorizontally(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    ) { it } + fadeIn(tween(220))
                },
                exit = when {
                    settings.pageTransition == PageTransition.NONE || animMode == AnimationMode.OFF -> fadeOut(tween(0))
                    settings.pageTransition == PageTransition.FADE || animMode == AnimationMode.REDUCED -> fadeOut(tween(130))
                    else -> slideOutHorizontally(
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
                    audioFormat = playbackState.audioFormat,
                    effectsStatus = effectsStatus,
                    youtubeKeyTestResult = youtubeKeyTestResult,
                    startOnAudioSources = openSettingsToAudioSources,
                    onBack = {
                        isSettingsOpen = false
                        openSettingsToAudioSources = false
                    },
                    onUpdateSettings = viewModel::updateSettings,
                    onResetDefaults = viewModel::resetCustomizationDefaults,
                    onResetTips = viewModel::resetTips,
                    onResetSessionHistory = viewModel::resetSessionHistory,
                    onToggleSourceEnabled = viewModel::toggleSourceEnabled,
                    onSetDefaultSource = viewModel::setDefaultSource,
                    onMoveSourceOrder = viewModel::moveSourceOrder,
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
                    onSaveYouTubeApiKey = viewModel::saveYouTubeApiKey,
                    onClearYouTubeApiKey = viewModel::clearYouTubeApiKey,
                    onTestYouTubeApiKey = viewModel::testYouTubeApiKey,
                    currentUser = currentUser,
                    favoriteArtists = onboardingState.favoriteArtists,
                    onGoogleSignedIn = { user ->
                        viewModel.onGoogleSignedIn(user, fromOnboarding = false)
                    },
                    onSignedOut = viewModel::clearSyncFlagOnSignOut,
                    onEditFavoriteArtists = {
                        viewModel.onArtistSearchChange("")
                        if (onboardingState.artistsCatalog.isEmpty()) {
                            viewModel.loadPopularArtists()
                        }
                        isEditingArtists = true
                    },
                    onOpenAbout = { isAboutOpen = true },
                )
            }

            // Full-screen About overlay (ALI x Kira, GitHub profile & source, version/build, Show welcome again)
            AnimatedVisibility(
                visible = isAboutOpen,
                enter = fadeIn(tween(180)) + slideInHorizontally { it / 2 },
                exit = fadeOut(tween(140)) + slideOutHorizontally { it / 2 },
                modifier = Modifier.fillMaxSize(),
            ) {
                AboutScreen(
                    onBack = { isAboutOpen = false },
                    onReplayOnboarding = {
                        isAboutOpen = false
                        isSettingsOpen = false
                        isNowPlayingExpanded = false
                        viewModel.replayOnboarding()
                    },
                )
            }

            // Full-screen Edit Favourite Artists overlay from Settings
            AnimatedVisibility(
                visible = isEditingArtists,
                enter = fadeIn(tween(180)) + slideInHorizontally { it / 2 },
                exit = fadeOut(tween(140)) + slideOutHorizontally { it / 2 },
                modifier = Modifier.fillMaxSize(),
            ) {
                EditFavoriteArtistsScreen(
                    state = onboardingState,
                    initialSelected = onboardingState.favoriteArtists,
                    onBack = {
                        viewModel.onArtistSearchChange("")
                        isEditingArtists = false
                    },
                    onArtistSearchChange = viewModel::onArtistSearchChange,
                    onRetryLoadArtists = { viewModel.loadPopularArtists() },
                    onRegionFilterChange = { region -> viewModel.loadPopularArtists(region) },
                    onSave = { selected ->
                        viewModel.updateFavoriteArtists(selected)
                        isEditingArtists = false
                    },
                )
            }

            // Full-screen expandable Now Playing / YouTube video overlay
            AnimatedVisibility(
                visible = isNowPlayingExpanded && displayPlaybackState.currentTrack != null && !isSettingsOpen && !isAboutOpen,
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
                val activeId = displayPlaybackState.currentTrack?.id
                NowPlayingSheet(
                    playbackState = displayPlaybackState,
                    lyricsState = lyricsState,
                    settings = settings,
                    isFavorite = activeId != null && favoriteIds.contains(activeId),
                    isDownloaded = activeId != null && downloadedIds.contains(activeId),
                    downloadProgress = activeId?.let { activeDownloads[it] },
                    onDownloadTrack = viewModel::downloadTrack,
                    onCancelDownload = viewModel::cancelDownload,
                    isVideoScreenVisible = isNowPlayingExpanded && !isSettingsOpen && !isAboutOpen,
                    youtubeController = youtubeController,
                    onYouTubePlaybackStateChange = viewModel::onYouTubePlaybackState,
                    onYouTubeProgressChange = viewModel::onYouTubeProgress,
                    onYouTubeVideoEnded = viewModel::onYouTubeVideoEnded,
                    onYouTubeError = viewModel::onYouTubeError,
                    onCollapse = {
                        if (isYouTubeMode) {
                            youtubeController.pause()
                            viewModel.onYouTubePlaybackState(isPlaying = false, isBuffering = false)
                        }
                        isNowPlayingExpanded = false
                    },
                    onTogglePlayPause = {
                        if (isYouTubeMode) {
                            if (youtubeState.isPlaying) {
                                youtubeController.pause()
                            } else {
                                viewModel.playbackManager.pause()
                                youtubeController.play()
                            }
                        } else {
                            viewModel.playbackManager.togglePlayPause()
                        }
                    },
                    onSeekTo = { targetMs ->
                        if (isYouTubeMode) {
                            youtubeController.seekToSeconds(targetMs / 1000f)
                            viewModel.onYouTubeProgress(targetMs, youtubeState.durationMs)
                        } else {
                            viewModel.playbackManager.seekTo(targetMs)
                        }
                    },
                    onNext = {
                        if (isYouTubeMode) {
                            viewModel.playYouTubeNext()
                        } else {
                            viewModel.playbackManager.next()
                        }
                    },
                    onPrevious = {
                        if (isYouTubeMode) {
                            viewModel.playYouTubePrevious()
                        } else {
                            viewModel.playbackManager.previous()
                        }
                    },
                    onToggleShuffle = {
                        if (!isYouTubeMode) viewModel.playbackManager.toggleShuffle()
                    },
                    onCycleRepeat = {
                        if (!isYouTubeMode) viewModel.playbackManager.cycleRepeatMode()
                    },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onAddToPlaylist = { trackForPlaylistSheet = it },
                    onRetryLyrics = viewModel::retryLyrics,
                    onPlayQueueIndex = { idx ->
                        if (isYouTubeMode) {
                            viewModel.playYouTubeQueueIndex(idx)
                        } else {
                            viewModel.playbackManager.playQueueIndex(idx)
                        }
                    },
                    onRemoveFromQueue = { idx ->
                        if (isYouTubeMode) {
                            viewModel.removeFromYouTubeQueue(idx)
                        } else {
                            viewModel.playbackManager.removeFromQueue(idx)
                        }
                    },
                    onMoveQueueItem = { from, to ->
                        if (isYouTubeMode) {
                            viewModel.moveYouTubeQueueItem(from, to)
                        } else {
                            viewModel.playbackManager.moveQueueItem(from, to)
                        }
                    },
                    onClearQueue = {
                        if (isYouTubeMode) {
                            youtubeController.pause()
                            viewModel.stopYouTube()
                        } else {
                            viewModel.playbackManager.clearQueue()
                        }
                    },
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
                    onSave = { id, name, type, url, artist, artworkUrl, lyricsUrl, apiKey ->
                        viewModel.saveCustomSource(
                            id = id,
                            name = name,
                            type = type,
                            url = url,
                            artist = artist,
                            artworkUrl = artworkUrl,
                            lyricsUrl = lyricsUrl,
                            apiKey = apiKey,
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
            if (isAccountSheetOpen) {
                AccountSheet(
                    currentUser = currentUser,
                    favoriteArtists = onboardingState.favoriteArtists,
                    onDismiss = { isAccountSheetOpen = false },
                    onGoogleSignedIn = { user ->
                        viewModel.onGoogleSignedIn(user, fromOnboarding = false)
                    },
                    onSignedOut = viewModel::clearSyncFlagOnSignOut,
                    onEditFavoriteArtists = {
                        viewModel.onArtistSearchChange("")
                        if (onboardingState.artistsCatalog.isEmpty()) {
                            viewModel.loadPopularArtists()
                        }
                        isEditingArtists = true
                    },
                    onOpenSettings = { isSettingsOpen = true },
                    onOpenAbout = { isAboutOpen = true },
                )
            }

            // Floating download status pill toast
            AnimatedVisibility(
                visible = downloadMessage != null && !showSplash,
                enter = slideInVertically { -it } + fadeIn(tween(180)),
                exit = slideOutVertically { -it } + fadeOut(tween(160)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 12.dp, start = 20.dp, end = 20.dp),
            ) {
                downloadMessage?.let { msg ->
                    GlassPanel(
                        shape = CircleShape,
                        elevated = true,
                        onClick = viewModel::clearDownloadMessage,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Cold-launch opening animation overlay
            if (showSplash) {
                KiraSplashOverlay(onFinished = { showSplash = false })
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
    RADIO(AppDestination.RADIO, R.string.nav_radio, Icons.Rounded.Radio, Icons.Outlined.Radio, "nav_radio"),
    LIBRARY(AppDestination.LIBRARY, R.string.nav_library, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
}

@Composable
private fun LiquidGlassNavBar(
    currentDestination: AppDestination,
    onSelect: (AppDestination) -> Unit,
) {
    val glass = LocalGlassTokens.current
    val searchSelected = currentDestination == AppDestination.SEARCH
    // Floating pill nav bar (Home | Radio | Library) + detached circular Search button (Screenshots 1, 5, 6, 7)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FrostedBarSurface(
            shape = CircleShape,
            borderWidth = 1.1.dp,
            tintStrength = 0.12f,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 64.dp),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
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

        // Detached circular frosted Search button on the right
        FrostedBarSurface(
            shape = CircleShape,
            borderWidth = if (searchSelected) 1.4.dp else 1.1.dp,
            tintStrength = if (searchSelected) 0.22f else 0.12f,
            onClick = { onSelect(AppDestination.SEARCH) },
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .size(62.dp)
                .testTag("nav_search"),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (searchSelected) Icons.Rounded.Search else Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.nav_search),
                    tint = if (searchSelected) {
                        glass.accentGlow.copy(alpha = 1f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}
