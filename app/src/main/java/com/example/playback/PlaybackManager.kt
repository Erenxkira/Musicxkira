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
    private var pendingAction: ((MediaController) -> Unit)? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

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

    private var defaultShuffleSetting: Boolean = false
    private var defaultRepeatSetting: RepeatModeOption = RepeatModeOption.OFF

    fun applyPlaybackSettings(
        autoplayNext: Boolean,
        crossfadeSeconds: Int,
        defaultShuffle: Boolean,
        defaultRepeat: RepeatModeOption,
    ) {
        PlaybackFormatBridge.setAutoplayNext(autoplayNext)
        PlaybackFormatBridge.setCrossfadeSeconds(crossfadeSeconds)
        defaultShuffleSetting = defaultShuffle
        defaultRepeatSetting = defaultRepeat
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val player = controller
                if (player != null && player.mediaItemCount > 0) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = if (player.duration > 0L) player.duration else 0L
                    // Smooth volume fade-out/fade-in envelope when crossfade is configured
                    val fadeSec = PlaybackFormatBridge.crossfadeSeconds.value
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
                    } else if (player.volume < 0.99f) {
                        player.volume = 1f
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

    fun playTracks(tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean? = null) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(tracks.indices)
        PlaybackFormatBridge.reset()
        _state.update { it.copy(errorMessage = null) }
        val resolvedShuffle = shuffle ?: defaultShuffleSetting
        val resolvedRepeat = when (defaultRepeatSetting) {
            RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
            RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
        }
        withController { player ->
            val items = tracks.map { TrackMediaItemMapper.toMediaItem(it) }
            player.volume = 1f
            player.shuffleModeEnabled = resolvedShuffle
            if (player.mediaItemCount == 0) {
                player.repeatMode = resolvedRepeat
            }
            player.setMediaItems(items, safeIndex, 0L)
            player.prepare()
            player.play()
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
                player.volume = 1f
                player.seekToDefaultPosition(index)
                player.prepare()
                player.play()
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
        withController { player ->
            player.clearMediaItems()
            player.stop()
        }
    }

    fun togglePlayPause() {
        withController { player ->
            if (player.mediaItemCount == 0) return@withController
            if (player.isPlaying) {
                player.pause()
            } else {
                if (player.playbackState == Player.STATE_IDLE) {
                    player.prepare()
                }
                if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0L)
                }
                player.play()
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

    fun next() {
        withController { player ->
            if (player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
            } else if (player.mediaItemCount > 0) {
                player.seekToDefaultPosition(0)
            }
            if (!player.isPlaying) player.play()
        }
    }

    fun previous() {
        withController { player ->
            if (player.currentPosition > 3_500L) {
                player.seekTo(0L)
            } else if (player.hasPreviousMediaItem()) {
                player.seekToPreviousMediaItem()
            } else if (player.mediaItemCount > 0) {
                player.seekToDefaultPosition(player.mediaItemCount - 1)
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
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }
}
