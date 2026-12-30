package com.example.ui

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.auth.firebaseAuthOrNull
import com.example.data.auth.safeAuthStateFlow
import com.example.data.model.AppSettings
import com.example.data.model.ArtistItem
import com.example.data.model.LyricsState
import com.example.data.model.MusicSourceItem
import com.example.data.model.MusicSourceType
import com.example.data.model.PlaylistSummary
import com.example.data.model.SourceTestResult
import com.example.data.model.Track
import com.example.data.model.TrendingTimeframe
import com.example.data.repository.DownloadProgress
import com.example.data.repository.diversifyByArtist
import com.example.playback.AudioEffectsBridge
import com.example.playback.AudioEffectsConfig
import com.example.playback.AudioEffectsStatus
import com.example.playback.PlaybackFormatBridge
import com.example.playback.PlaybackUiState
import com.example.ui.components.YouTubePlaybackUiState
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

sealed interface TrackListUiState {
    data object Loading : TrackListUiState
    data class Success(val tracks: List<Track>) : TrackListUiState
    data object Empty : TrackListUiState
    data object NoSourcesEnabled : TrackListUiState
    data class Error(val message: String) : TrackListUiState
}

@Immutable
data class HomeUiState(
    val selectedGenre: String = "All",
    val selectedTimeframe: TrendingTimeframe = TrendingTimeframe.WEEK,
    val tracksState: TrackListUiState = TrackListUiState.Loading,
    val sourceNotice: String? = null,
    val favoriteArtists: List<ArtistItem> = emptyList(),
    val recommendedTracks: List<Track> = emptyList(),
)

@Immutable
data class OnboardingUiState(
    val isSettingsLoaded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val favoriteArtists: List<ArtistItem> = emptyList(),
    val artistsCatalog: List<ArtistItem> = emptyList(),
    val artistSearchResults: List<ArtistItem> = emptyList(),
    val artistSearchQuery: String = "",
    val isLoadingArtists: Boolean = false,
    val isSearchingArtists: Boolean = false,
    val artistError: String? = null,
    val isSyncingCloud: Boolean = false,
    val authMessage: String? = null,
    val selectedRegionFilter: String = "All",
)

@Immutable
data class SearchUiState(
    val query: String = "",
    val resultsState: TrackListUiState = TrackListUiState.Empty,
    val hasSearched: Boolean = false,
    val sourceNotice: String? = null,
)

enum class AppDestination {
    HOME,
    RADIO,
    SEARCH,
    LIBRARY,
}

class KiraViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private val musicRepository = container.musicRepository
    private val iTunesRepository = container.iTunesRepository
    private val youTubeRepository = container.youTubeRepository
    private val lyricsRepository = container.lyricsRepository
    private val libraryRepository = container.libraryRepository
    private val sourcesRepository = container.sourcesRepository
    private val downloadRepository = container.downloadRepository
    private val userSyncRepository = container.userSyncRepository
    private val settingsStore = container.settingsStore
    val playbackManager = container.playbackManager

    val playbackState: StateFlow<PlaybackUiState> = playbackManager.state

    val currentUser: StateFlow<FirebaseUser?> = safeAuthStateFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, firebaseAuthOrNull()?.currentUser)

    private val _onboardingState = MutableStateFlow(OnboardingUiState())
    val onboardingState: StateFlow<OnboardingUiState> = _onboardingState.asStateFlow()

    private val _youtubeState = MutableStateFlow(YouTubePlaybackUiState())
    val youtubeState: StateFlow<YouTubePlaybackUiState> = _youtubeState.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val localTracks: StateFlow<List<Track>> = sourcesRepository.localTracks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val customSourcesFlow: Flow<List<MusicSourceItem>> = sourcesRepository.customSources

    val effectsStatus: StateFlow<AudioEffectsStatus> = AudioEffectsBridge.status

    val allSources: StateFlow<List<MusicSourceItem>> = combine(
        settings,
        customSourcesFlow,
        localTracks,
    ) { currentSettings, custom, locals ->
        val builtInItunes = MusicSourceItem(
            id = AppSettings.BUILTIN_ITUNES_ID,
            name = "iTunes (Original Albums · 30s)",
            type = MusicSourceType.ITUNES,
            isEnabled = currentSettings.itunesEnabled,
            isBuiltIn = true,
        )
        val builtInAudius = MusicSourceItem(
            id = AppSettings.BUILTIN_AUDIUS_ID,
            name = "Audius (Full Streams)",
            type = MusicSourceType.AUDIUS,
            isEnabled = currentSettings.audiusEnabled,
            isBuiltIn = true,
        )
        val builtInYouTube = MusicSourceItem(
            id = AppSettings.BUILTIN_YOUTUBE_ID,
            name = "YouTube (music videos)",
            type = MusicSourceType.YOUTUBE,
            isEnabled = currentSettings.youtubeEnabled,
            isBuiltIn = true,
        )
        val builtInLocal = MusicSourceItem(
            id = AppSettings.BUILTIN_LOCAL_ID,
            name = "Local Files",
            type = MusicSourceType.LOCAL,
            isEnabled = currentSettings.localFilesEnabled,
            isBuiltIn = true,
            trackCount = locals.size,
        )
        val rawList = listOf(builtInItunes, builtInAudius, builtInYouTube, builtInLocal) + custom
        val orderList = currentSettings.sourceOrderCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (orderList.isEmpty()) {
            rawList
        } else {
            val rankMap = orderList.withIndex().associate { (i, id) -> id to i }
            rawList.sortedBy { rankMap[it.id] ?: Int.MAX_VALUE }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _lyricsState = MutableStateFlow<LyricsState>(LyricsState.Idle)
    val lyricsState: StateFlow<LyricsState> = _lyricsState.asStateFlow()

    private val _sourceTestResult = MutableStateFlow<SourceTestResult>(SourceTestResult.Idle)
    val sourceTestResult: StateFlow<SourceTestResult> = _sourceTestResult.asStateFlow()

    private val _youtubeKeyTestResult = MutableStateFlow<SourceTestResult>(SourceTestResult.Idle)
    val youtubeKeyTestResult: StateFlow<SourceTestResult> = _youtubeKeyTestResult.asStateFlow()

    val favorites: StateFlow<List<Track>> = libraryRepository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteIds: StateFlow<Set<String>> = libraryRepository.favoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val playlists: StateFlow<List<PlaylistSummary>> = libraryRepository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentlyPlayed: StateFlow<List<Track>> = settingsStore.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val downloadedTracks: StateFlow<List<Track>> = downloadRepository.downloadedTracks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val downloadedIds: StateFlow<Set<String>> = downloadRepository.downloadedIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val downloadedPaths: StateFlow<Map<String, String>> = downloadRepository.downloadedPaths
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val downloadedTotalBytes: StateFlow<Long> = downloadRepository.totalBytes
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    val activeDownloads: StateFlow<Map<String, DownloadProgress>> = downloadRepository.activeDownloads

    private val _downloadMessage = MutableStateFlow<String?>(null)
    val downloadMessage: StateFlow<String?> = _downloadMessage.asStateFlow()

    private var trendingJob: Job? = null
    private var recommendedJob: Job? = null
    private var artistSearchJob: Job? = null
    private var searchJob: Job? = null
    private var lyricsJob: Job? = null
    private var testJob: Job? = null
    private var ytTestJob: Job? = null
    private var lastLyricsTrackId: String? = null
    private var lastSourcesSignature: String = ""
    private var syncedUidOnStartup: String? = null

    init {
        observeOnboardingPrefs()
        observePlaybackSettings()
        observeCurrentTrackForLyrics()
        observeSourcesAndRefresh()
        observeRecentlyPlayed()
    }

    private fun observeOnboardingPrefs() {
        viewModelScope.launch {
            settingsStore.onboardingPrefs.collect { prefs ->
                val prevArtists = _onboardingState.value.favoriteArtists
                _onboardingState.update {
                    it.copy(
                        isSettingsLoaded = true,
                        onboardingCompleted = prefs.onboardingCompleted,
                        favoriteArtists = prefs.favoriteArtists,
                    )
                }
                if (!prefs.onboardingCompleted &&
                    _onboardingState.value.artistsCatalog.isEmpty() &&
                    !_onboardingState.value.isLoadingArtists
                ) {
                    loadPopularArtists()
                }
                _homeState.update { it.copy(favoriteArtists = prefs.favoriteArtists) }
                if (prefs.favoriteArtists != prevArtists && prefs.favoriteArtists.isNotEmpty()) {
                    loadRecommendationsForArtists(prefs.favoriteArtists)
                } else if (prefs.favoriteArtists.isEmpty()) {
                    recommendedJob?.cancel()
                    _homeState.update { it.copy(recommendedTracks = emptyList()) }
                }

                // If Firebase already restored a signed-in session on startup, check cloud state once
                val uid = firebaseAuthOrNull()?.currentUser?.uid
                if (!uid.isNullOrBlank() && syncedUidOnStartup != uid) {
                    syncedUidOnStartup = uid
                    syncCloudOnStartup(uid, prefs.onboardingCompleted, prefs.favoriteArtists)
                }
            }
        }
    }

    private fun syncCloudOnStartup(
        uid: String,
        localCompleted: Boolean,
        localArtists: List<ArtistItem>,
    ) {
        viewModelScope.launch {
            userSyncRepository.loadCloudUserState(uid).onSuccess { cloud ->
                if (cloud.onboardingCompleted) {
                    val mergedArtists = if (cloud.favoriteArtists.isNotEmpty()) {
                        cloud.favoriteArtists
                    } else {
                        localArtists
                    }
                    settingsStore.saveOnboardingState(completed = true, artists = mergedArtists)
                } else if (localCompleted && localArtists.isNotEmpty()) {
                    val user = firebaseAuthOrNull()?.currentUser
                    userSyncRepository.saveUserOnboarding(
                        userId = uid,
                        displayName = user?.displayName,
                        photoUrl = user?.photoUrl?.toString(),
                        onboardingCompleted = true,
                        artists = localArtists,
                    )
                }
            }
        }
    }

    fun loadPopularArtists(regionFilter: String = _onboardingState.value.selectedRegionFilter) {
        viewModelScope.launch {
            _onboardingState.update {
                it.copy(
                    isLoadingArtists = true,
                    artistError = null,
                    selectedRegionFilter = regionFilter,
                )
            }
            coroutineScope {
                val itunesDef = async {
                    iTunesRepository.getFeaturedArtists(regionFilter = regionFilter)
                        .getOrDefault(emptyList())
                }
                val audiusDef = async {
                    musicRepository.getPopularArtists(regionFilter = regionFilter)
                        .getOrDefault(emptyList())
                        .filter { it.isVerified }
                }
                val itunesArtists = itunesDef.await()
                val audiusVerified = audiusDef.await()
                val merged = (itunesArtists + audiusVerified).distinctBy { it.name.lowercase() }
                if (merged.isNotEmpty()) {
                    _onboardingState.update {
                        it.copy(
                            artistsCatalog = merged,
                            isLoadingArtists = false,
                            artistError = null,
                        )
                    }
                } else {
                    // Fallback to full Audius catalog if iTunes is unreachable
                    musicRepository.getPopularArtists(regionFilter = regionFilter)
                        .onSuccess { artists ->
                            _onboardingState.update {
                                it.copy(
                                    artistsCatalog = artists,
                                    isLoadingArtists = false,
                                    artistError = null,
                                )
                            }
                        }
                        .onFailure { err ->
                            _onboardingState.update {
                                it.copy(
                                    isLoadingArtists = false,
                                    artistError = err.localizedMessage ?: "Please check your connection and retry.",
                                )
                            }
                        }
                }
            }
        }
    }

    fun onArtistSearchChange(newQuery: String) {
        _onboardingState.update { it.copy(artistSearchQuery = newQuery) }
        artistSearchJob?.cancel()
        val trimmed = newQuery.trim()
        if (trimmed.isEmpty()) {
            _onboardingState.update {
                it.copy(artistSearchResults = emptyList(), isSearchingArtists = false)
            }
            return
        }
        _onboardingState.update { it.copy(isSearchingArtists = true) }
        artistSearchJob = viewModelScope.launch {
            delay(300L)
            coroutineScope {
                val itunesDef = async {
                    runCatching {
                        iTunesRepository.searchTracks(trimmed, limit = 10)
                            .getOrDefault(emptyList())
                            .map { t ->
                                val cleanArtist = t.artist.split(",", "&").firstOrNull()?.trim().orEmpty().ifBlank { t.artist }
                                ArtistItem(
                                    id = "itunes_artist_${cleanArtist.lowercase().hashCode()}",
                                    name = cleanArtist,
                                    handle = cleanArtist,
                                    photoUrl = t.artworkUrl ?: t.artworkSmallUrl,
                                    isVerified = true,
                                )
                            }
                    }.getOrDefault(emptyList())
                }
                val audiusDef = async {
                    musicRepository.searchArtists(trimmed).getOrDefault(emptyList())
                }
                val combined = (itunesDef.await() + audiusDef.await())
                    .distinctBy { it.name.lowercase() }
                _onboardingState.update {
                    it.copy(artistSearchResults = combined, isSearchingArtists = false)
                }
            }
        }
    }

    fun onGoogleSignedIn(
        user: FirebaseUser,
        fromOnboarding: Boolean,
        onNeedsArtistsStep: () -> Unit = {},
    ) {
        syncedUidOnStartup = user.uid
        viewModelScope.launch {
            _onboardingState.update { it.copy(isSyncingCloud = true, authMessage = null) }
            val localState = _onboardingState.value
            val cloudResult = userSyncRepository.loadCloudUserState(user.uid)

            cloudResult.onSuccess { cloud ->
                if (cloud.onboardingCompleted) {
                    val chosenArtists = if (cloud.favoriteArtists.isNotEmpty()) {
                        cloud.favoriteArtists
                    } else {
                        localState.favoriteArtists
                    }
                    settingsStore.saveOnboardingState(completed = true, artists = chosenArtists)
                    if (chosenArtists.isNotEmpty()) {
                        loadRecommendationsForArtists(chosenArtists)
                    }
                    _onboardingState.update { it.copy(isSyncingCloud = false, authMessage = null) }
                } else {
                    if (!fromOnboarding && localState.onboardingCompleted) {
                        // Guest already completed onboarding and signed in from Settings — upload local picks!
                        userSyncRepository.saveUserOnboarding(
                            userId = user.uid,
                            displayName = user.displayName,
                            photoUrl = user.photoUrl?.toString(),
                            onboardingCompleted = true,
                            artists = localState.favoriteArtists,
                        )
                    }
                    _onboardingState.update { it.copy(isSyncingCloud = false, authMessage = null) }
                    if (fromOnboarding) onNeedsArtistsStep()
                }
            }.onFailure {
                _onboardingState.update {
                    it.copy(
                        isSyncingCloud = false,
                        authMessage = null,
                    )
                }
                if (fromOnboarding) onNeedsArtistsStep()
            }
        }
    }

    fun completeOnboarding(artists: List<ArtistItem>) {
        val cleanArtists = artists.distinctBy { it.id }.take(50)
        viewModelScope.launch {
            settingsStore.saveOnboardingState(completed = true, artists = cleanArtists)
            _onboardingState.update {
                it.copy(
                    onboardingCompleted = true,
                    favoriteArtists = cleanArtists,
                    artistSearchQuery = "",
                    artistSearchResults = emptyList(),
                )
            }
            _homeState.update { it.copy(favoriteArtists = cleanArtists) }
            if (cleanArtists.isNotEmpty()) {
                loadRecommendationsForArtists(cleanArtists)
            } else {
                _homeState.update { it.copy(recommendedTracks = emptyList()) }
            }
            loadTrending()

            val user = firebaseAuthOrNull()?.currentUser
            if (user != null) {
                userSyncRepository.saveUserOnboarding(
                    userId = user.uid,
                    displayName = user.displayName,
                    photoUrl = user.photoUrl?.toString(),
                    onboardingCompleted = true,
                    artists = cleanArtists,
                )
            }
        }
    }

    fun skipArtistSelection() {
        completeOnboarding(emptyList())
    }

    fun updateFavoriteArtists(artists: List<ArtistItem>) {
        completeOnboarding(artists)
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            settingsStore.setOnboardingCompleted(false)
            _onboardingState.update { it.copy(onboardingCompleted = false) }
        }
    }

    fun clearSyncFlagOnSignOut() {
        syncedUidOnStartup = null
    }

    private fun observeRecentlyPlayed() {
        viewModelScope.launch {
            combine(
                playbackState.map { it.currentTrack },
                youtubeState.map { it.currentTrack },
            ) { audioTrack, ytTrack ->
                ytTrack ?: audioTrack
            }
                .distinctUntilChanged { old, new -> old?.id == new?.id }
                .collect { track ->
                    if (track != null) {
                        val updated = (listOf(track) + recentlyPlayed.value)
                            .distinctBy { it.id }
                            .take(25)
                        settingsStore.saveRecentlyPlayed(updated)
                    }
                }
        }
    }

    fun loadRecommendationsForArtists(artists: List<ArtistItem>) {
        recommendedJob?.cancel()
        val recentArtistNames = recentlyPlayed.value
            .map { it.artist.split(",", "&").firstOrNull()?.trim().orEmpty() }
            .filter { it.isNotBlank() }
        val likedArtistNames = favorites.value
            .map { it.artist.split(",", "&").firstOrNull()?.trim().orEmpty() }
            .filter { it.isNotBlank() }
        val seedNames = (artists.map { it.name } + recentArtistNames + likedArtistNames)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(6)

        if (seedNames.isEmpty()) {
            _homeState.update { it.copy(recommendedTracks = emptyList()) }
            return
        }
        val itunesOn = settings.value.itunesEnabled
        val audiusOn = settings.value.audiusEnabled
        recommendedJob = viewModelScope.launch {
            // Yield briefly so the primary Home trending feed always gets first bandwidth on cold launch
            delay(350L)
            val pickedBuckets = coroutineScope {
                seedNames.map { artistName ->
                    async {
                        val itunesTracks = if (itunesOn) {
                            withTimeoutOrNull(4_500L) {
                                iTunesRepository.searchTracks(artistName, limit = 12)
                                    .getOrDefault(emptyList())
                            }.orEmpty()
                        } else emptyList()
                        val audiusTracks = if (audiusOn) {
                            withTimeoutOrNull(4_500L) {
                                musicRepository.searchTracks(artistName, limit = 12)
                                    .getOrDefault(emptyList())
                                    .filter { it.isVerified }
                            }.orEmpty()
                        } else emptyList()
                        val needle = artistName.lowercase()
                        val merged = (itunesTracks + audiusTracks)
                            .filter { it.artist.lowercase().contains(needle) }
                            .ifEmpty { itunesTracks + audiusTracks }
                        diversifyByArtist(merged, maxPerArtist = 3).take(8)
                    }
                }.awaitAll()
            }
            // Interleave round-robin across selected/listened artists so feed feels balanced and personal
            val interleaved = mutableListOf<Track>()
            val seen = HashSet<String>()
            val maxDepth = pickedBuckets.maxOfOrNull { it.size } ?: 0
            for (depth in 0 until maxDepth) {
                for (bucket in pickedBuckets) {
                    val candidate = bucket.getOrNull(depth) ?: continue
                    if (seen.add(candidate.id)) {
                        interleaved.add(candidate)
                        if (interleaved.size >= 60) break
                    }
                }
                if (interleaved.size >= 60) break
            }
            _homeState.update { it.copy(recommendedTracks = diversifyByArtist(interleaved, maxPerArtist = 2)) }
        }
    }

    private fun observePlaybackSettings() {
        viewModelScope.launch {
            settings.collect { current ->
                PlaybackFormatBridge.setAudioQuality(current.audioQuality)
                playbackManager.applyPlaybackSettings(
                    autoplayNext = current.autoplayNext,
                    crossfadeSeconds = current.crossfadeSeconds,
                    fadeOnPauseAndSkip = current.fadeOnPauseAndSkip,
                    smartShuffle = current.smartShuffle,
                    noRepeatInSession = current.noRepeatInSession,
                    pauseAtZeroVolume = current.pauseAtZeroVolume,
                    stopOnTaskRemoved = current.stopOnTaskRemoved,
                    defaultShuffle = current.defaultShuffle,
                    defaultRepeat = current.defaultRepeat,
                )
                AudioEffectsBridge.updateConfig(
                    AudioEffectsConfig(
                        loudnessNormalization = current.loudnessNormalization,
                        volumeLevel = current.volumeLevel,
                        clarityEnabled = current.clarityEnabled,
                        spatialAudioEnabled = current.spatialAudioEnabled,
                        systemAudioEffects = current.systemAudioEffects,
                        equalizerEnabled = current.equalizerEnabled,
                        equalizerPreset = current.equalizerPreset,
                        equalizerBandLevelsCsv = current.equalizerBandLevelsCsv,
                    )
                )
            }
        }
    }

    private fun observeSourcesAndRefresh() {
        viewModelScope.launch {
            combine(
                allSources,
                settings.map { "${it.defaultSourceId}:${it.youtubeApiKey.hashCode()}" }.distinctUntilChanged(),
                localTracks,
            ) { sources, defaultAndKey, locals ->
                val sig = sources.joinToString("|") {
                    "${it.id}:${it.isEnabled}:${it.url}:${it.name}"
                } + "#dk=$defaultAndKey#local=${locals.size}"
                sig
            }.distinctUntilChanged().collect { sig ->
                val isFirst = lastSourcesSignature.isEmpty()
                lastSourcesSignature = sig
                if (isFirst || sig.isNotEmpty()) {
                    loadTrending()
                    if (_searchState.value.hasSearched && _searchState.value.query.isNotBlank()) {
                        submitSearch(_searchState.value.query)
                    }
                }
            }
        }
    }

    private fun observeCurrentTrackForLyrics() {
        viewModelScope.launch {
            combine(
                playbackState.map { it.currentTrack },
                youtubeState.map { it.currentTrack },
            ) { audioTrack, ytTrack ->
                ytTrack ?: audioTrack
            }
                .distinctUntilChanged { old, new -> old?.id == new?.id }
                .collect { track ->
                    if (track == null) {
                        lyricsJob?.cancel()
                        lastLyricsTrackId = null
                        _lyricsState.value = LyricsState.Idle
                    } else if (track.id != lastLyricsTrackId) {
                        fetchLyrics(track)
                    }
                }
        }
    }

    fun retryLyrics() {
        val track = youtubeState.value.currentTrack ?: playbackState.value.currentTrack ?: return
        lastLyricsTrackId = null
        fetchLyrics(track)
    }

    private fun fetchLyrics(track: Track) {
        lyricsJob?.cancel()
        lastLyricsTrackId = track.id
        _lyricsState.value = LyricsState.Loading
        lyricsJob = viewModelScope.launch {
            val result = lyricsRepository.fetchLyricsForTrack(track)
            if (lastLyricsTrackId == track.id) {
                _lyricsState.value = result
            }
        }
    }

    fun selectGenre(genre: String) {
        if (_homeState.value.selectedGenre == genre) return
        _homeState.update { it.copy(selectedGenre = genre) }
        loadTrending()
    }

    fun selectTimeframe(timeframe: TrendingTimeframe) {
        if (_homeState.value.selectedTimeframe == timeframe) return
        _homeState.update { it.copy(selectedTimeframe = timeframe) }
        loadTrending()
    }

    fun loadTrending() {
        trendingJob?.cancel()
        val genre = _homeState.value.selectedGenre
        val timeframe = _homeState.value.selectedTimeframe
        val currentSources = allSources.value
        val enabledSources = currentSources.filter { it.isEnabled }
        val defaultSourceId = settings.value.defaultSourceId

        if (currentSources.isNotEmpty() && enabledSources.isEmpty()) {
            _homeState.update { it.copy(tracksState = TrackListUiState.NoSourcesEnabled) }
            return
        }

        val itunesEnabled = enabledSources.any { it.id == AppSettings.BUILTIN_ITUNES_ID }
        val audiusEnabled = enabledSources.any { it.id == AppSettings.BUILTIN_AUDIUS_ID }
        val youtubeEnabled = enabledSources.any { it.id == AppSettings.BUILTIN_YOUTUBE_ID }
        val localEnabled = enabledSources.any { it.id == AppSettings.BUILTIN_LOCAL_ID }
        val customEnabled = enabledSources.filter { !it.isBuiltIn }
        val ytApiKey = settings.value.youtubeApiKey

        // Show cached tracks instantaneously when available (iTunes + Audius)
        val cachedItunes = if (itunesEnabled) iTunesRepository.peekTopTracks(genre) else null
        val cachedAudius = if (audiusEnabled) musicRepository.peekCachedTrending(genre = genre, timeframe = timeframe) else null
        val cachedCombined = diversifyByArtist((cachedItunes.orEmpty() + cachedAudius.orEmpty()).distinctBy { it.id }, maxPerArtist = 2)

        if (cachedCombined.isNotEmpty()) {
            _homeState.update {
                it.copy(tracksState = TrackListUiState.Success(cachedCombined), sourceNotice = null)
            }
        } else {
            _homeState.update { it.copy(tracksState = TrackListUiState.Loading, sourceNotice = null) }
        }

        trendingJob = viewModelScope.launch {
            var itunesError: String? = null
            var audiusError: String? = null
            var youtubeError: String? = null
            val buckets = java.util.concurrent.ConcurrentHashMap<String, List<Track>>()

            if (localEnabled) {
                val filteredLocals = localTracks.value.filter {
                    genre == "All" || it.genre.equals(genre, ignoreCase = true)
                }
                buckets[AppSettings.BUILTIN_LOCAL_ID] =
                    if (genre == "All") localTracks.value else filteredLocals
            }

            fun buildOrderedTracks(): List<Track> {
                val ordered = buildList {
                    if (itunesEnabled) buckets[AppSettings.BUILTIN_ITUNES_ID]?.let { addAll(it) }
                    buckets[defaultSourceId]?.let { if (defaultSourceId != AppSettings.BUILTIN_ITUNES_ID) addAll(it) }
                    currentSources.forEach { src ->
                        if (src.id != defaultSourceId && src.id != AppSettings.BUILTIN_ITUNES_ID) {
                            buckets[src.id]?.let { addAll(it) }
                        }
                    }
                }.distinctBy { it.id }
                return diversifyByArtist(ordered, maxPerArtist = 2)
            }

            fun publishIfNonEmpty() {
                val ordered = buildOrderedTracks()
                if (ordered.isNotEmpty()) {
                    _homeState.update {
                        it.copy(
                            tracksState = TrackListUiState.Success(ordered),
                            sourceNotice = youtubeError,
                        )
                    }
                }
            }

            coroutineScope {
                val itunesJob = if (itunesEnabled) {
                    launch {
                        iTunesRepository.getTopTracks(genre)
                            .onSuccess { list ->
                                if (list.isNotEmpty()) {
                                    buckets[AppSettings.BUILTIN_ITUNES_ID] = list
                                    publishIfNonEmpty()
                                }
                            }
                            .onFailure { itunesError = it.localizedMessage }
                    }
                } else null

                val audiusFastJob = if (audiusEnabled) {
                    launch {
                        musicRepository.getTrendingFast(genre = genre, timeframe = timeframe)
                            .onSuccess { fastList ->
                                if (fastList.isNotEmpty()) {
                                    buckets[AppSettings.BUILTIN_AUDIUS_ID] = fastList
                                    publishIfNonEmpty()
                                }
                            }
                            .onFailure { audiusError = it.localizedMessage }

                        // Enrich quietly in background (page 2 + Bollywood/Punjabi mix) without blocking first paint
                        val extraList = musicRepository.getTrendingExtra(genre = genre, timeframe = timeframe)
                        if (extraList.isNotEmpty()) {
                            val current = buckets[AppSettings.BUILTIN_AUDIUS_ID].orEmpty()
                            buckets[AppSettings.BUILTIN_AUDIUS_ID] = diversifyByArtist(
                                (current + extraList).distinctBy { it.id },
                                maxPerArtist = 2,
                            )
                            publishIfNonEmpty()
                        }
                    }
                } else null

                val youtubeJob = if (youtubeEnabled) {
                    launch {
                        withTimeoutOrNull(7_000L) {
                            youTubeRepository.getTrendingMusicVideos(ytApiKey)
                                .onSuccess { list ->
                                    if (list.isNotEmpty()) {
                                        buckets[AppSettings.BUILTIN_YOUTUBE_ID] = list
                                        publishIfNonEmpty()
                                    }
                                }
                                .onFailure { youtubeError = it.localizedMessage }
                        }
                    }
                } else null

                val customJobs = customEnabled.map { source ->
                    launch {
                        val list = withTimeoutOrNull(7_000L) {
                            sourcesRepository.loadTracksFromCustomSource(source)
                        }.orEmpty()
                        if (list.isNotEmpty()) {
                            buckets[source.id] = list
                            publishIfNonEmpty()
                        }
                    }
                }

                publishIfNonEmpty()
                itunesJob?.join()
                audiusFastJob?.join()
                youtubeJob?.join()
                customJobs.forEach { it.join() }
            }

            val orderedTracks = buildOrderedTracks()
            val firstError = youtubeError ?: itunesError ?: audiusError
            _homeState.update {
                it.copy(
                    tracksState = when {
                        orderedTracks.isNotEmpty() -> TrackListUiState.Success(orderedTracks)
                        firstError != null -> TrackListUiState.Error(firstError)
                        else -> TrackListUiState.Empty
                    },
                    sourceNotice = if (orderedTracks.isNotEmpty()) youtubeError else null,
                )
            }
        }
    }

    fun onSearchQueryChange(newQuery: String) {
        _searchState.update { it.copy(query = newQuery) }
        searchJob?.cancel()
        val trimmed = newQuery.trim()
        if (trimmed.isEmpty()) {
            _searchState.update {
                it.copy(resultsState = TrackListUiState.Empty, hasSearched = false, sourceNotice = null)
            }
            return
        }

        _searchState.update { it.copy(resultsState = TrackListUiState.Loading, hasSearched = true, sourceNotice = null) }
        searchJob = viewModelScope.launch {
            delay(350L)
            executeSearch(trimmed)
        }
    }

    fun submitSearch(query: String) {
        val trimmed = query.trim()
        _searchState.update { it.copy(query = trimmed) }
        searchJob?.cancel()
        if (trimmed.isEmpty()) {
            _searchState.update {
                it.copy(resultsState = TrackListUiState.Empty, hasSearched = false, sourceNotice = null)
            }
            return
        }
        _searchState.update { it.copy(resultsState = TrackListUiState.Loading, hasSearched = true, sourceNotice = null) }
        searchJob = viewModelScope.launch {
            executeSearch(trimmed)
        }
    }

    private suspend fun executeSearch(query: String) {
        val currentSources = allSources.value
        val enabledSources = currentSources.filter { it.isEnabled }
        if (currentSources.isNotEmpty() && enabledSources.isEmpty()) {
            _searchState.update { it.copy(resultsState = TrackListUiState.NoSourcesEnabled, sourceNotice = null) }
            return
        }

        val defaultSourceId = settings.value.defaultSourceId
        val itunesEnabled = enabledSources.any { it.id == AppSettings.BUILTIN_ITUNES_ID }
        val audiusEnabled = enabledSources.any { it.id == AppSettings.BUILTIN_AUDIUS_ID }
        val youtubeEnabled = enabledSources.any { it.id == AppSettings.BUILTIN_YOUTUBE_ID }
        val localEnabled = enabledSources.any { it.id == AppSettings.BUILTIN_LOCAL_ID }
        val customEnabled = enabledSources.filter { !it.isBuiltIn }
        val ytApiKey = settings.value.youtubeApiKey
        val needle = query.lowercase()

        var itunesError: String? = null
        var audiusError: String? = null
        var youtubeError: String? = null
        val buckets = mutableMapOf<String, List<Track>>()

        coroutineScope {
            val itunesDeferred = if (itunesEnabled) {
                async {
                    iTunesRepository.searchTracks(query, limit = 30)
                        .onFailure { itunesError = it.localizedMessage }
                        .getOrDefault(emptyList())
                }
            } else null

            val audiusDeferred = if (audiusEnabled) {
                async {
                    withTimeoutOrNull(6_000L) {
                        musicRepository.searchTracks(query)
                            .onFailure { audiusError = it.localizedMessage }
                            .getOrDefault(emptyList())
                    }.orEmpty()
                }
            } else null

            val youtubeDeferred = if (youtubeEnabled) {
                async {
                    youTubeRepository.searchMusicVideos(ytApiKey, query)
                        .onFailure { youtubeError = it.localizedMessage }
                        .getOrDefault(emptyList())
                }
            } else null

            val customDeferreds = customEnabled.map { source ->
                source.id to async {
                    sourcesRepository.loadTracksFromCustomSource(source).filter { track ->
                        track.title.lowercase().contains(needle) ||
                            track.artist.lowercase().contains(needle) ||
                            (track.genre?.lowercase()?.contains(needle) == true) ||
                            track.sourceName.lowercase().contains(needle)
                    }
                }
            }

            if (itunesDeferred != null) {
                buckets[AppSettings.BUILTIN_ITUNES_ID] = itunesDeferred.await()
            }
            if (audiusDeferred != null) {
                buckets[AppSettings.BUILTIN_AUDIUS_ID] = audiusDeferred.await()
            }
            if (youtubeDeferred != null) {
                buckets[AppSettings.BUILTIN_YOUTUBE_ID] = youtubeDeferred.await()
            }
            if (localEnabled) {
                buckets[AppSettings.BUILTIN_LOCAL_ID] = localTracks.value.filter { track ->
                    track.title.lowercase().contains(needle) ||
                        track.artist.lowercase().contains(needle) ||
                        (track.genre?.lowercase()?.contains(needle) == true)
                }
            }
            customDeferreds.forEach { (id, def) ->
                buckets[id] = def.await()
            }
            awaitAll(*customDeferreds.map { it.second }.toTypedArray())
        }

        val combined = buildList {
            if (itunesEnabled) buckets[AppSettings.BUILTIN_ITUNES_ID]?.let { addAll(it) }
            buckets[defaultSourceId]?.let { if (defaultSourceId != AppSettings.BUILTIN_ITUNES_ID) addAll(it) }
            currentSources.forEach { src ->
                if (src.id != defaultSourceId && src.id != AppSettings.BUILTIN_ITUNES_ID) {
                    buckets[src.id]?.let { addAll(it) }
                }
            }
        }.distinctBy { it.id }

        if (itunesError != null && audiusError == null) {
            audiusError = itunesError
        }

        val firstError = youtubeError ?: audiusError
        _searchState.update {
            it.copy(
                resultsState = when {
                    combined.isNotEmpty() -> TrackListUiState.Success(combined)
                    firstError != null -> TrackListUiState.Error(firstError)
                    else -> TrackListUiState.Empty
                },
                sourceNotice = if (combined.isNotEmpty()) youtubeError else null,
            )
        }
    }

    // Unified playback routing with strict mutual exclusivity between YouTube & ExoPlayer
    fun playTracksWithRouting(
        tracks: List<Track>,
        startIndex: Int,
        shuffle: Boolean? = null,
        onOpenVideoScreen: () -> Unit,
    ) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(tracks.indices)
        val selected = tracks[safeIndex]
        if (selected.isYouTube) {
            playbackManager.pause()
            val ytQueue = tracks.filter { it.isYouTube }
            val ytIndex = ytQueue.indexOfFirst { it.id == selected.id }.coerceAtLeast(0)
            _youtubeState.value = YouTubePlaybackUiState(
                currentTrack = selected,
                queue = ytQueue,
                currentIndex = ytIndex,
                isPlaying = false,
                isBuffering = true,
                positionMs = 0L,
                durationMs = selected.durationSeconds * 1000L,
                errorMessage = null,
            )
            onOpenVideoScreen()
        } else {
            stopYouTube()
            val localMap = downloadedPaths.value
            val audioQueue = tracks
                .filterNot { it.isYouTube }
                .map { track ->
                    val localPath = localMap[track.id]
                    if (!localPath.isNullOrBlank() && java.io.File(localPath).exists()) {
                        track.copy(streamUrlOverride = Uri.fromFile(java.io.File(localPath)).toString())
                    } else {
                        track
                    }
                }
            val audioIndex = audioQueue.indexOfFirst { it.id == selected.id }.coerceAtLeast(0)
            playbackManager.playTracks(audioQueue, audioIndex, shuffle)
        }
    }

    fun downloadTrack(track: Track) {
        if (downloadedIds.value.contains(track.id)) {
            _downloadMessage.value = "\"${track.title}\" is already saved offline"
            return
        }
        downloadRepository.downloadTrack(track) { result ->
            result.onSuccess {
                _downloadMessage.value = "Downloaded \"${track.title}\" for offline listening"
            }.onFailure { err ->
                _downloadMessage.value = err.localizedMessage ?: "Download failed"
            }
        }
    }

    fun cancelDownload(trackId: String) {
        downloadRepository.cancelDownload(trackId)
    }

    fun deleteDownload(trackId: String) {
        viewModelScope.launch {
            downloadRepository.deleteDownload(trackId)
            _downloadMessage.value = "Removed from offline downloads"
        }
    }

    fun clearAllDownloads() {
        viewModelScope.launch {
            downloadRepository.clearAllDownloads()
            _downloadMessage.value = "All offline downloads cleared"
        }
    }

    fun clearDownloadMessage() {
        _downloadMessage.value = null
    }

    fun stopYouTube() {
        _youtubeState.value = YouTubePlaybackUiState()
    }

    fun onYouTubePlaybackState(isPlaying: Boolean, isBuffering: Boolean) {
        if (isPlaying) {
            // Ensure other audio never plays simultaneously with YouTube
            playbackManager.pause()
        }
        _youtubeState.update {
            it.copy(
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                errorMessage = if (isPlaying) null else it.errorMessage,
            )
        }
    }

    fun onYouTubeProgress(positionMs: Long, durationMs: Long) {
        _youtubeState.update {
            it.copy(
                positionMs = positionMs,
                durationMs = if (durationMs > 0L) durationMs else it.durationMs,
            )
        }
    }

    fun onYouTubeError(message: String) {
        _youtubeState.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = message,
            )
        }
    }

    fun onYouTubeVideoEnded() {
        val current = _youtubeState.value
        if (settings.value.autoplayNext && current.currentIndex < current.queue.lastIndex) {
            playYouTubeNext()
        } else {
            _youtubeState.update { it.copy(isPlaying = false, isBuffering = false) }
        }
    }

    fun playYouTubeNext() {
        val current = _youtubeState.value
        if (current.queue.isEmpty()) return
        val nextIndex = if (current.currentIndex < current.queue.lastIndex) current.currentIndex + 1 else 0
        playYouTubeQueueIndex(nextIndex)
    }

    fun playYouTubePrevious() {
        val current = _youtubeState.value
        if (current.queue.isEmpty()) return
        val prevIndex = if (current.currentIndex > 0) current.currentIndex - 1 else current.queue.lastIndex
        playYouTubeQueueIndex(prevIndex)
    }

    fun playYouTubeQueueIndex(index: Int) {
        val current = _youtubeState.value
        val track = current.queue.getOrNull(index) ?: return
        playbackManager.pause()
        _youtubeState.update {
            it.copy(
                currentTrack = track,
                currentIndex = index,
                isPlaying = false,
                isBuffering = true,
                positionMs = 0L,
                durationMs = track.durationSeconds * 1000L,
                errorMessage = null,
            )
        }
    }

    fun removeFromYouTubeQueue(index: Int) {
        _youtubeState.update { state ->
            if (index !in state.queue.indices) return@update state
            val updated = state.queue.toMutableList().apply { removeAt(index) }
            if (updated.isEmpty()) return@update YouTubePlaybackUiState()
            val newIndex = when {
                index < state.currentIndex -> state.currentIndex - 1
                index == state.currentIndex -> state.currentIndex.coerceAtMost(updated.lastIndex)
                else -> state.currentIndex
            }
            state.copy(
                queue = updated,
                currentIndex = newIndex,
                currentTrack = updated.getOrNull(newIndex),
            )
        }
    }

    fun moveYouTubeQueueItem(fromIndex: Int, toIndex: Int) {
        _youtubeState.update { state ->
            if (fromIndex !in state.queue.indices || toIndex !in state.queue.indices || fromIndex == toIndex) {
                return@update state
            }
            val updated = state.queue.toMutableList()
            val moved = updated.removeAt(fromIndex)
            updated.add(toIndex, moved)
            val currentId = state.currentTrack?.id
            val newIndex = updated.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
            state.copy(queue = updated, currentIndex = newIndex)
        }
    }

    fun saveYouTubeApiKey(apiKey: String) {
        viewModelScope.launch {
            settingsStore.update { it.copy(youtubeApiKey = apiKey.trim()) }
            _youtubeKeyTestResult.value = SourceTestResult.Idle
        }
    }

    fun clearYouTubeApiKey() {
        ytTestJob?.cancel()
        viewModelScope.launch {
            settingsStore.update { it.copy(youtubeApiKey = "") }
            _youtubeKeyTestResult.value = SourceTestResult.Idle
        }
    }

    fun testYouTubeApiKey(apiKey: String) {
        ytTestJob?.cancel()
        _youtubeKeyTestResult.value = SourceTestResult.Testing
        ytTestJob = viewModelScope.launch {
            _youtubeKeyTestResult.value = youTubeRepository.testApiKey(apiKey)
        }
    }

    fun clearYouTubeKeyTestResult() {
        ytTestJob?.cancel()
        _youtubeKeyTestResult.value = SourceTestResult.Idle
    }

    // Settings actions
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsStore.update(transform) }
    }

    fun resetCustomizationDefaults() {
        viewModelScope.launch { settingsStore.resetCustomizationDefaults() }
    }

    fun resetTips() {
        viewModelScope.launch {
            settingsStore.update { it.copy(showTips = true, tipsResetVersion = it.tipsResetVersion + 1) }
        }
    }

    fun resetSessionHistory() {
        playbackManager.resetSessionHistory()
    }

    // Music Sources actions
    fun toggleSourceEnabled(source: MusicSourceItem, enabled: Boolean) {
        viewModelScope.launch {
            when (source.id) {
                AppSettings.BUILTIN_ITUNES_ID -> settingsStore.update { it.copy(itunesEnabled = enabled) }
                AppSettings.BUILTIN_AUDIUS_ID -> settingsStore.update { it.copy(audiusEnabled = enabled) }
                AppSettings.BUILTIN_YOUTUBE_ID -> settingsStore.update { it.copy(youtubeEnabled = enabled) }
                AppSettings.BUILTIN_LOCAL_ID -> settingsStore.update { it.copy(localFilesEnabled = enabled) }
                else -> sourcesRepository.setCustomSourceEnabled(source.id, enabled)
            }
        }
    }

    fun moveSourceOrder(fromIndex: Int, toIndex: Int) {
        val currentIds = allSources.value.map { it.id }.toMutableList()
        if (fromIndex !in currentIds.indices || toIndex !in currentIds.indices || fromIndex == toIndex) return
        val moved = currentIds.removeAt(fromIndex)
        currentIds.add(toIndex, moved)
        viewModelScope.launch {
            settingsStore.update { it.copy(sourceOrderCsv = currentIds.joinToString(",")) }
        }
    }

    fun setDefaultSource(sourceId: String) {
        viewModelScope.launch {
            settingsStore.update { it.copy(defaultSourceId = sourceId) }
        }
    }

    fun testCustomSource(type: MusicSourceType, url: String) {
        testJob?.cancel()
        _sourceTestResult.value = SourceTestResult.Testing
        testJob = viewModelScope.launch {
            _sourceTestResult.value = sourcesRepository.testSource(type, url)
        }
    }

    fun clearSourceTestResult() {
        testJob?.cancel()
        _sourceTestResult.value = SourceTestResult.Idle
    }

    fun saveCustomSource(
        id: String?,
        name: String,
        type: MusicSourceType,
        url: String,
        artist: String,
        artworkUrl: String,
        lyricsUrl: String,
    ) {
        viewModelScope.launch {
            val existingEnabled = id?.let { targetId ->
                allSources.value.firstOrNull { it.id == targetId }?.isEnabled
            } ?: true
            sourcesRepository.saveCustomSource(
                id = id,
                name = name,
                type = type,
                url = url,
                artist = artist,
                artworkUrl = artworkUrl,
                lyricsUrl = lyricsUrl,
                isEnabled = existingEnabled,
            )
            _sourceTestResult.value = SourceTestResult.Idle
        }
    }

    fun deleteCustomSource(sourceId: String) {
        viewModelScope.launch {
            sourcesRepository.deleteCustomSource(sourceId)
            if (settings.value.defaultSourceId == sourceId) {
                settingsStore.update { it.copy(defaultSourceId = AppSettings.BUILTIN_AUDIUS_ID) }
            }
        }
    }

    fun importLocalFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            sourcesRepository.importLocalAudioFiles(uris)
        }
    }

    fun clearLocalFiles() {
        viewModelScope.launch {
            sourcesRepository.clearLocalTracks()
        }
    }

    // Library actions
    fun toggleFavorite(track: Track) {
        val isFav = favoriteIds.value.contains(track.id)
        viewModelScope.launch {
            libraryRepository.toggleFavorite(track, isFav)
        }
    }

    fun createPlaylist(name: String, description: String, onCreated: ((Long) -> Unit)? = null) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = libraryRepository.createPlaylist(name, description)
            onCreated?.invoke(id)
        }
    }

    fun renamePlaylist(playlistId: Long, name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            libraryRepository.renamePlaylist(playlistId, name, description)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            libraryRepository.deletePlaylist(playlistId)
        }
    }

    fun addTrackToPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            libraryRepository.addTrackToPlaylist(playlistId, track)
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            libraryRepository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun observeTracksForPlaylist(playlistId: Long): Flow<List<Track>> =
        libraryRepository.observeTracksForPlaylist(playlistId)

    fun observePlaylistIdsContainingTrack(trackId: String): Flow<Set<Long>> =
        libraryRepository.observePlaylistIdsContainingTrack(trackId)

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KiraViewModel(container) as T
        }
    }
}
