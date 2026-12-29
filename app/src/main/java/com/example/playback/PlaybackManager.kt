package com.example.playback

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.AudioFormatInfo
import com.example.data.model.RepeatModeOption
import com.example.data.model.Track
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class PlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val audioFormat: AudioFormatInfo = AudioFormatInfo(),
    val errorMessage: String? = null,
) {
    val effectiveDurationMs: Long
        get() = when {
            durationMs > 0L -> durationMs
            currentTrack != null && currentTrack.durationSeconds > 0 ->
                currentTrack.durationSeconds * 1000L
            else -> 0L
        }
}

class PlaybackManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var fadeJob: Job? = null
    private var pendingAction: ((MediaController) -> Unit)? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val sessionPlayedTrackIds = mutableSetOf<String>()
    private var defaultShuffleSetting: Boolean = false
    private var defaultRepeatSetting: RepeatModeOption = RepeatModeOption.OFF
    private var smartShuffleSetting: Boolean = false
    private var noRepeatInSessionSetting: Boolean = false
    private var lastRecordedTrackId: String? = null

    init {
        connectController()
        scope.launch {
            PlaybackFormatBridge.audioFormat.collect { format ->
                _state.update { it.copy(audioFormat = format) }
            }
        }
    }

    private fun connectController() {
        val sessionToken = SessionToken(
            context,
            ComponentName(context, KiraPlaybackService::class.java),
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { mediaController ->
                        controller = mediaController
                        mediaController.addListener(playerListener)
                        syncStateFromPlayer(mediaController)
                        startProgressLoop()
                        pendingAction?.invoke(mediaController)
                        pendingAction = null
                    }
                    .onFailure { err ->
                        _state.update {
                            it.copy(errorMessage = err.localizedMessage ?: "Playback service unavailable")
                        }
                    }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncStateFromPlayer(player)
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "Could not stream this track. ${error.errorCodeName.replace('_', ' ')}",
                )
            }
        }
    }

    private fun syncStateFromPlayer(player: Player) {
        val queue = buildList {
            for (i in 0 until player.mediaItemCount) {
                TrackMediaItemMapper.fromMediaItem(player.getMediaItemAt(i))?.let { add(it) }
            }
        }
        val currentIndex = player.currentMediaItemIndex.takeIf { it in queue.indices } ?: -1
        val currentTrack = currentIndex.takeIf { it >= 0 }?.let { queue[it] }
        if (currentTrack != null && currentTrack.id != lastRecordedTrackId) {
            lastRecordedTrackId = currentTrack.id
            sessionPlayedTrackIds.add(currentTrack.id)
        }
        val rawDuration = player.duration
        val durationMs = if (rawDuration > 0L) rawDuration else 0L
        val repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }
        _state.update { previous ->
            previous.copy(
                currentTrack = currentTrack,
                queue = queue,
                currentIndex = currentIndex,
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = durationMs,
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = repeatMode,
                errorMessage = if (player.playbackState == Player.STATE_READY || player.isPlaying) {
                    null
                } else {
                    previous.errorMessage
                },
            )
        }
    }

    fun applyPlaybackSettings(
        autoplayNext: Boolean,
        crossfadeSeconds: Int,
        fadeOnPauseAndSkip: Boolean,
        smartShuffle: Boolean,
        noRepeatInSession: Boolean,
        pauseAtZeroVolume: Boolean,
        stopOnTaskRemoved: Boolean,
        defaultShuffle: Boolean,
        defaultRepeat: RepeatModeOption,
    ) {
        PlaybackFormatBridge.setAutoplayNext(autoplayNext)
        PlaybackFormatBridge.setCrossfadeSeconds(crossfadeSeconds)
        PlaybackFormatBridge.setFadeOnPauseAndSkip(fadeOnPauseAndSkip)
        PlaybackFormatBridge.setPauseAtZeroVolume(pauseAtZeroVolume)
        PlaybackFormatBridge.setStopOnTaskRemoved(stopOnTaskRemoved)
        smartShuffleSetting = smartShuffle
        noRepeatInSessionSetting = noRepeatInSession
        defaultShuffleSetting = defaultShuffle
        defaultRepeatSetting = defaultRepeat
    }

    fun resetSessionHistory() {
        sessionPlayedTrackIds.clear()
        lastRecordedTrackId = null
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val player = controller
                if (player != null && player.mediaItemCount > 0) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = if (player.duration > 0L) player.duration else 0L
                    val fadeSec = PlaybackFormatBridge.crossfadeSeconds.value
                    if (fadeJob?.isActive != true) {
                        if (fadeSec > 0 && player.isPlaying && dur > fadeSec * 2000L) {
                            val fadeMs = fadeSec * 1000f
                            val remaining = (dur - pos).toFloat()
                            val volume = when {
                                pos < fadeMs -> (pos / fadeMs).coerceIn(0.1f, 1f)
                                remaining < fadeMs && player.hasNextMediaItem() ->
                                    (remaining / fadeMs).coerceIn(0.1f, 1f)
                                else -> 1f
                            }
                            if (kotlin.math.abs(player.volume - volume) > 0.03f) {
                                player.volume = volume
                            }
                        } else if (player.volume < 0.99f && player.isPlaying) {
                            player.volume = 1f
                        }
                    }
                    _state.update {
                        if (it.positionMs != pos || (dur > 0L && it.durationMs != dur)) {
                            it.copy(
                                positionMs = pos,
                                durationMs = if (dur > 0L) dur else it.durationMs,
                            )
                        } else {
                            it
                        }
                    }
                }
                delay(if (controller?.isPlaying == true) 150L else 500L)
            }
        }
    }

    private fun withController(action: (MediaController) -> Unit) {
        val current = controller
        if (current != null) {
            action(current)
        } else {
            pendingAction = action
            connectController()
        }
    }

    private fun fadeVolume(player: MediaController, from: Float, to: Float, durationMs: Long = 160L, onEnd: () -> Unit = {}) {
        fadeJob?.cancel()
        if (!PlaybackFormatBridge.fadeOnPauseAndSkip.value) {
            player.volume = to
            onEnd()
            return
        }
        fadeJob = scope.launch {
            val steps = 8
            val stepDelay = (durationMs / steps).coerceAtLeast(10L)
            for (i in 1..steps) {
                val frac = i.toFloat() / steps
                player.volume = (from + (to - from) * frac).coerceIn(0f, 1f)
                delay(stepDelay)
            }
            onEnd()
        }
    }

    /** Interleaves tracks across distinct artists/sources so adjacent songs feel varied. */
    private fun smartShuffleOrder(tracks: List<Track>, anchor: Track): List<Track> {
        val remaining = tracks.filterNot { it.id == anchor.id }.shuffled().toMutableList()
        val result = mutableListOf(anchor)
        while (remaining.isNotEmpty()) {
            val lastArtist = result.last().artist.lowercase()
            val pickIdx = remaining.indexOfFirst { it.artist.lowercase() != lastArtist }
                .takeIf { it >= 0 } ?: 0
            result.add(remaining.removeAt(pickIdx))
        }
        return result
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean? = null) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(tracks.indices)
        val anchor = tracks[safeIndex]
        PlaybackFormatBridge.reset()
        _state.update { it.copy(errorMessage = null) }
        val resolvedShuffle = shuffle ?: defaultShuffleSetting
        val resolvedRepeat = when (defaultRepeatSetting) {
            RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
            RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
        }

        // Honor "Don't repeat in session" when starting a fresh list
        val baseTracks = if (noRepeatInSessionSetting && tracks.size > 1) {
            val unseen = tracks.filter { it.id == anchor.id || it.id !in sessionPlayedTrackIds }
            if (unseen.size > 1) unseen else tracks
        } else {
            tracks
        }

        val orderedTracks = if (resolvedShuffle && smartShuffleSetting && baseTracks.size > 2) {
            smartShuffleOrder(baseTracks, anchor)
        } else {
            baseTracks
        }
        val finalStartIdx = orderedTracks.indexOfFirst { it.id == anchor.id }.coerceAtLeast(0)

        withController { player ->
            fadeJob?.cancel()
            val items = orderedTracks.map { TrackMediaItemMapper.toMediaItem(it) }
            player.volume = if (PlaybackFormatBridge.fadeOnPauseAndSkip.value) 0.15f else 1f
            player.shuffleModeEnabled = if (smartShuffleSetting && resolvedShuffle) false else resolvedShuffle
            if (player.mediaItemCount == 0) {
                player.repeatMode = resolvedRepeat
            }
            player.setMediaItems(items, finalStartIdx, 0L)
            player.prepare()
            player.play()
            fadeVolume(player, player.volume, 1f, durationMs = 200L)
        }
    }

    fun playSingleTrack(track: Track) {
        playTracks(listOf(track), startIndex = 0, shuffle = false)
    }

    fun addToQueue(track: Track) {
        withController { player ->
            player.addMediaItem(TrackMediaItemMapper.toMediaItem(track))
            if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            }
        }
    }

    fun playQueueIndex(index: Int) {
        withController { player ->
            if (index in 0 until player.mediaItemCount) {
                fadeVolume(player, player.volume, 0.05f, durationMs = 110L) {
                    player.seekToDefaultPosition(index)
                    player.prepare()
                    player.play()
                    fadeVolume(player, 0.05f, 1f, durationMs = 160L)
                }
            }
        }
    }

    fun removeFromQueue(index: Int) {
        withController { player ->
            if (index in 0 until player.mediaItemCount) {
                player.removeMediaItem(index)
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        withController { player ->
            if (fromIndex in 0 until player.mediaItemCount &&
                toIndex in 0 until player.mediaItemCount &&
                fromIndex != toIndex
            ) {
                player.moveMediaItem(fromIndex, toIndex)
            }
        }
    }

    fun clearQueue() {
        PlaybackFormatBridge.reset()
        fadeJob?.cancel()
        withController { player ->
            player.clearMediaItems()
            player.stop()
        }
    }

    fun pause() {
        withController { player ->
            if (player.isPlaying) {
                fadeVolume(player, player.volume, 0.02f, durationMs = 140L) {
                    player.pause()
                    player.volume = 1f
                }
            }
        }
    }

    fun togglePlayPause() {
        withController { player ->
            if (player.mediaItemCount == 0) return@withController
            if (player.isPlaying) {
                fadeVolume(player, player.volume, 0.02f, durationMs = 150L) {
                    player.pause()
                    player.volume = 1f
                }
            } else {
                if (player.playbackState == Player.STATE_IDLE) {
                    player.prepare()
                }
                if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0L)
                }
                player.volume = if (PlaybackFormatBridge.fadeOnPauseAndSkip.value) 0.05f else 1f
                player.play()
                fadeVolume(player, player.volume, 1f, durationMs = 170L)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        withController { player ->
            val target = positionMs.coerceAtLeast(0L)
            player.seekTo(target)
            player.volume = 1f
            _state.update { it.copy(positionMs = target) }
        }
    }

    private fun findNextUnseenIndex(player: MediaController): Int {
        val current = player.currentMediaItemIndex
        val count = player.mediaItemCount
        if (count <= 1) return -1
        for (offset in 1 until count) {
            val candidate = (current + offset) % count
            val id = player.getMediaItemAt(candidate).mediaId
            if (id !in sessionPlayedTrackIds) return candidate
        }
        return -1
    }

    fun next() {
        withController { player ->
            if (player.mediaItemCount == 0) return@withController
            val targetIdx = if (noRepeatInSessionSetting) {
                findNextUnseenIndex(player)
            } else {
                -1
            }
            fadeVolume(player, player.volume, 0.05f, durationMs = 120L) {
                when {
                    targetIdx >= 0 -> player.seekToDefaultPosition(targetIdx)
                    player.hasNextMediaItem() -> player.seekToNextMediaItem()
                    else -> player.seekToDefaultPosition(0)
                }
                if (!player.isPlaying) player.play()
                fadeVolume(player, 0.05f, 1f, durationMs = 160L)
            }
        }
    }

    fun previous() {
        withController { player ->
            if (player.mediaItemCount == 0) return@withController
            if (player.currentPosition > 3_500L) {
                player.seekTo(0L)
                return@withController
            }
            fadeVolume(player, player.volume, 0.05f, durationMs = 120L) {
                when {
                    player.hasPreviousMediaItem() -> player.seekToPreviousMediaItem()
                    else -> player.seekToDefaultPosition(player.mediaItemCount - 1)
                }
                fadeVolume(player, 0.05f, 1f, durationMs = 160L)
            }
        }
    }

    fun toggleShuffle() {
        withController { player ->
            player.shuffleModeEnabled = !player.shuffleModeEnabled
        }
    }

    fun cycleRepeatMode() {
        withController { player ->
            player.repeatMode = when (player.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    fun dismissError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun release() {
        progressJob?.cancel()
        fadeJob?.cancel()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
