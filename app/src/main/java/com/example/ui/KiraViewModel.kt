package com.example.ui

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.model.AppSettings
import com.example.data.model.LyricsState
import com.example.data.model.MusicSourceItem
import com.example.data.model.MusicSourceType
import com.example.data.model.PlaylistSummary
import com.example.data.model.SourceTestResult
import com.example.data.model.Track
import com.example.data.model.TrendingTimeframe
import com.example.playback.PlaybackUiState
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
)

@Immutable
data class SearchUiState(
    val query: String = "",
    val resultsState: TrackListUiState = TrackListUiState.Empty,
    val hasSearched: Boolean = false,
)

enum class AppDestination {
    HOME,
    SEARCH,
    LIBRARY,
}

class KiraViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private val musicRepository = container.musicRepository
    private val lyricsRepository = container.lyricsRepository
    private val libraryRepository = container.libraryRepository
    private val sourcesRepository = container.sourcesRepository
    private val settingsStore = container.settingsStore
    val playbackManager = container.playbackManager

    val playbackState: StateFlow<PlaybackUiState> = playbackManager.state

    val settings: StateFlow<AppSettings> = settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val localTracks: StateFlow<List<Track>> = sourcesRepository.localTracks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val customSourcesFlow: Flow<List<MusicSourceItem>> = sourcesRepository.customSources

    val allSources: StateFlow<List<MusicSourceItem>> = combine(
        settings,
        customSourcesFlow,
        localTracks,
    ) { currentSettings, custom, locals ->
        val builtInAudius = MusicSourceItem(
            id = AppSettings.BUILTIN_AUDIUS_ID,
            name = "Audius",
            type = MusicSourceType.AUDIUS,
            isEnabled = currentSettings.audiusEnabled,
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
        listOf(builtInAudius, builtInLocal) + custom
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _lyricsState = MutableStateFlow<LyricsState>(LyricsState.Idle)
    val lyricsState: StateFlow<LyricsState> = _lyricsState.asStateFlow()

    private val _sourceTestResult = MutableStateFlow<SourceTestResult>(SourceTestResult.Idle)
    val sourceTestResult: StateFlow<SourceTestResult> = _sourceTestResult.asStateFlow()

    val favorites: StateFlow<List<Track>> = libraryRepository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteIds: StateFlow<Set<String>> = libraryRepository.favoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val playlists: StateFlow<List<PlaylistSummary>> = libraryRepository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var trendingJob: Job? = null
    private var searchJob: Job? = null
    private var lyricsJob: Job? = null
    private var testJob: Job? = null
    private var lastLyricsTrackId: String? = null
    private var lastSourcesSignature: String = ""

    init {
        observePlaybackSettings()
        observeCurrentTrackForLyrics()
        observeSourcesAndRefresh()
    }

    private fun observePlaybackSettings() {
        viewModelScope.launch {
            settings.collect { current ->
                playbackManager.applyPlaybackSettings(
                    autoplayNext = current.autoplayNext,
                    crossfadeSeconds = current.crossfadeSeconds,
                    defaultShuffle = current.defaultShuffle,
                    defaultRepeat = current.defaultRepeat,
                )
            }
        }
    }

    private fun observeSourcesAndRefresh() {
        viewModelScope.launch {
            combine(
                allSources,
                settings.map { it.defaultSourceId }.distinctUntilChanged(),
                localTracks,
            ) { sources, defaultId, locals ->
                val sig = sources.joinToString("|") {
                    "${it.id}:${it.isEnabled}:${it.url}:${it.name}"
                } + "#default=$defaultId#local=${locals.size}"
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
            playbackState
                .map { it.currentTrack }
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
        val track = playbackState.value.currentTrack ?: return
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

        val audiusEnabled = enabledSources.any { it.id == AppSettings.BUILTIN_AUDIUS_ID }
        val localEnabled = enabledSources.any { it.id == AppSettings.BUILTIN_LOCAL_ID }
        val customEnabled = enabledSources.filter { !it.isBuiltIn }

        _homeState.update { it.copy(tracksState = TrackListUiState.Loading) }

        trendingJob = viewModelScope.launch {
            var audiusError: String? = null
            val buckets = mutableMapOf<String, List<Track>>()

            coroutineScope {
                val audiusDeferred = if (audiusEnabled) {
                    async {
                        musicRepository.getTrendingTracks(genre = genre, timeframe = timeframe)
                            .onFailure { audiusError = it.localizedMessage }
                            .getOrDefault(emptyList())
                    }
                } else null

                val customDeferreds = customEnabled.map { source ->
                    source.id to async { sourcesRepository.loadTracksFromCustomSource(source) }
                }

                if (audiusDeferred != null) {
                    buckets[AppSettings.BUILTIN_AUDIUS_ID] = audiusDeferred.await()
                }
                if (localEnabled) {
                    val filteredLocals = localTracks.value.filter {
                        genre == "All" || it.genre.equals(genre, ignoreCase = true)
                    }
                    buckets[AppSettings.BUILTIN_LOCAL_ID] =
                        if (genre == "All") localTracks.value else filteredLocals
                }
                customDeferreds.forEach { (id, def) ->
                    buckets[id] = def.await()
                }
            }

            // Order tracks with user's default source first, followed by other enabled sources
            val orderedTracks = buildList {
                buckets[defaultSourceId]?.let { addAll(it) }
                buckets.forEach { (sourceId, tracks) ->
                    if (sourceId != defaultSourceId) addAll(tracks)
                }
            }

            _homeState.update {
                it.copy(
                    tracksState = when {
                        orderedTracks.isNotEmpty() -> TrackListUiState.Success(orderedTracks)
                        audiusError != null -> TrackListUiState.Error(audiusError)
                        else -> TrackListUiState.Empty
                    }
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
                it.copy(resultsState = TrackListUiState.Empty, hasSearched = false)
            }
            return
        }

        _searchState.update { it.copy(resultsState = TrackListUiState.Loading, hasSearched = true) }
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
                it.copy(resultsState = TrackListUiState.Empty, hasSearched = false)
            }
            return
        }
        _searchState.update { it.copy(resultsState = TrackListUiState.Loading, hasSearched = true) }
        searchJob = viewModelScope.launch {
            executeSearch(trimmed)
        }
    }

    private suspend fun executeSearch(query: String) {
        val currentSources = allSources.value
        val enabledSources = currentSources.filter { it.isEnabled }
        if (currentSources.isNotEmpty() && enabledSources.isEmpty()) {
            _searchState.update { it.copy(resultsState = TrackListUiState.NoSourcesEnabled) }
            return
        }

        val defaultSourceId = settings.value.defaultSourceId
        val audiusEnabled = enabledSources.any { it.id == AppSettings.BUILTIN_AUDIUS_ID }
        val localEnabled = enabledSources.any { it.id == AppSettings.BUILTIN_LOCAL_ID }
        val customEnabled = enabledSources.filter { !it.isBuiltIn }
        val needle = query.lowercase()

        var audiusError: String? = null
        val buckets = mutableMapOf<String, List<Track>>()

        coroutineScope {
            val audiusDeferred = if (audiusEnabled) {
                async {
                    musicRepository.searchTracks(query)
                        .onFailure { audiusError = it.localizedMessage }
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

            if (audiusDeferred != null) {
                buckets[AppSettings.BUILTIN_AUDIUS_ID] = audiusDeferred.await()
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
            buckets[defaultSourceId]?.let { addAll(it) }
            buckets.forEach { (id, tracks) ->
                if (id != defaultSourceId) addAll(tracks)
            }
        }

        _searchState.update {
            it.copy(
                resultsState = when {
                    combined.isNotEmpty() -> TrackListUiState.Success(combined)
                    audiusError != null -> TrackListUiState.Error(audiusError)
                    else -> TrackListUiState.Empty
                }
            )
        }
    }

    // Settings actions
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsStore.update(transform) }
    }

    fun resetCustomizationDefaults() {
        viewModelScope.launch { settingsStore.resetCustomizationDefaults() }
    }

    // Music Sources actions
    fun toggleSourceEnabled(source: MusicSourceItem, enabled: Boolean) {
        viewModelScope.launch {
            when (source.id) {
                AppSettings.BUILTIN_AUDIUS_ID -> settingsStore.update { it.copy(audiusEnabled = enabled) }
                AppSettings.BUILTIN_LOCAL_ID -> settingsStore.update { it.copy(localFilesEnabled = enabled) }
                else -> sourcesRepository.setCustomSourceEnabled(source.id, enabled)
            }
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
