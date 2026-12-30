package com.example.playback

import android.app.PendingIntent
import android.content.Intent
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class KiraPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null
    private var audioEffectsManager: AudioEffectsManager? = null
    private var volumeObserver: ContentObserver? = null
    private var lastMediaVolume: Int = -1
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
            .setUserAgent("KiraTune/1.0 (Android)")

        val dataSourceFactory = DefaultDataSource.Factory(this, httpDataSourceFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setPauseAtEndOfMediaItems(!PlaybackFormatBridge.autoplayNext.value)
            .build()

        val effects = AudioEffectsManager(this)
        audioEffectsManager = effects
        effects.attachToSession(exoPlayer.audioSessionId)

        serviceScope.launch {
            PlaybackFormatBridge.autoplayNext.collect { autoplay ->
                exoPlayer.pauseAtEndOfMediaItems = !autoplay
            }
        }
        serviceScope.launch {
            AudioEffectsBridge.config.collect { config ->
                effects.applyConfig(config)
            }
        }
        serviceScope.launch {
            PlaybackFormatBridge.audioQuality.collect { quality ->
                val preferredMimeTypes = when (quality) {
                    com.example.data.model.AudioQualityPreference.LOSSLESS_BEST -> arrayOf(
                        "audio/flac",
                        "audio/alac",
                        "audio/raw",
                        "audio/wav",
                        "audio/opus",
                        "audio/mp4a-latm",
                        "audio/mpeg",
                    )
                    com.example.data.model.AudioQualityPreference.HIGH -> arrayOf(
                        "audio/opus",
                        "audio/mp4a-latm",
                        "audio/mpeg",
                        "audio/flac",
                    )
                    com.example.data.model.AudioQualityPreference.STANDARD -> arrayOf(
                        "audio/opus",
                        "audio/mp4a-latm",
                        "audio/mpeg",
                    )
                    com.example.data.model.AudioQualityPreference.DATA_SAVER -> arrayOf(
                        "audio/opus",
                        "audio/mp4a-latm",
                    )
                }
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setMaxAudioBitrate(quality.maxBitrateBps)
                    .setPreferredAudioMimeTypes(*preferredMimeTypes)
                    .build()
            }
        }

        // Observe STREAM_MUSIC volume so "Pause at zero volume" actually pauses when muted
        val audioManager = getSystemService(AudioManager::class.java)
        lastMediaVolume = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: -1
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val vol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: return
                if (PlaybackFormatBridge.pauseAtZeroVolume.value &&
                    lastMediaVolume > 0 && vol == 0 && exoPlayer.isPlaying
                ) {
                    exoPlayer.pause()
                }
                lastMediaVolume = vol
            }
        }
        volumeObserver = observer
        runCatching {
            contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        }

        exoPlayer.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                effects.attachToSession(audioSessionId)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                PlaybackFormatBridge.reset()
                updateFormat(exoPlayer, exoPlayer.currentTracks)
            }

            override fun onTracksChanged(tracks: Tracks) {
                updateFormat(exoPlayer, tracks)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    effects.attachToSession(exoPlayer.audioSessionId)
                    updateFormat(exoPlayer, exoPlayer.currentTracks)
                }
            }
        })

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        player = exoPlayer
        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(sessionActivityIntent)
            .build()
    }

    @OptIn(UnstableApi::class)
    private fun updateFormat(exoPlayer: ExoPlayer, tracks: Tracks) {
        val info = PlaybackFormatBridge.extractFromTracksAndFormat(
            tracks = tracks,
            decoderFormat = exoPlayer.audioFormat,
        )
        PlaybackFormatBridge.update(info)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (PlaybackFormatBridge.stopOnTaskRemoved.value) {
            currentPlayer?.pause()
            currentPlayer?.stop()
            stopSelf()
            return
        }
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        volumeObserver?.let { obs ->
            runCatching { contentResolver.unregisterContentObserver(obs) }
        }
        volumeObserver = null
        audioEffectsManager?.release()
        audioEffectsManager = null
        PlaybackFormatBridge.reset()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        player = null
        super.onDestroy()
    }
}
