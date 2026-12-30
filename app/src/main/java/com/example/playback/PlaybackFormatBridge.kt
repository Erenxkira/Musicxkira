package com.example.playback

import android.os.Bundle
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Tracks
import com.example.data.model.AudioFormatInfo
import com.example.data.model.AudioQualityPreference
import com.example.data.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Bridges exact real-time ExoPlayer audio decoder format telemetry from KiraPlaybackService
 * to the UI layer without fabricating missing metadata fields.
 */
object PlaybackFormatBridge {
    private val _audioFormat = MutableStateFlow(AudioFormatInfo())
    val audioFormat: StateFlow<AudioFormatInfo> = _audioFormat.asStateFlow()

    private val _autoplayNext = MutableStateFlow(true)
    val autoplayNext: StateFlow<Boolean> = _autoplayNext.asStateFlow()

    private val _crossfadeSeconds = MutableStateFlow(0)
    val crossfadeSeconds: StateFlow<Int> = _crossfadeSeconds.asStateFlow()

    private val _fadeOnPauseAndSkip = MutableStateFlow(true)
    val fadeOnPauseAndSkip: StateFlow<Boolean> = _fadeOnPauseAndSkip.asStateFlow()

    private val _pauseAtZeroVolume = MutableStateFlow(false)
    val pauseAtZeroVolume: StateFlow<Boolean> = _pauseAtZeroVolume.asStateFlow()

    private val _stopOnTaskRemoved = MutableStateFlow(false)
    val stopOnTaskRemoved: StateFlow<Boolean> = _stopOnTaskRemoved.asStateFlow()

    private val _audioQuality = MutableStateFlow(AudioQualityPreference.LOSSLESS_BEST)
    val audioQuality: StateFlow<AudioQualityPreference> = _audioQuality.asStateFlow()

    fun setAudioQuality(quality: AudioQualityPreference) {
        _audioQuality.value = quality
    }

    fun setAutoplayNext(enabled: Boolean) {
        _autoplayNext.value = enabled
    }

    fun setCrossfadeSeconds(seconds: Int) {
        _crossfadeSeconds.value = seconds.coerceIn(0, 12)
    }

    fun setFadeOnPauseAndSkip(enabled: Boolean) {
        _fadeOnPauseAndSkip.value = enabled
    }

    fun setPauseAtZeroVolume(enabled: Boolean) {
        _pauseAtZeroVolume.value = enabled
    }

    fun setStopOnTaskRemoved(enabled: Boolean) {
        _stopOnTaskRemoved.value = enabled
    }

    fun update(formatInfo: AudioFormatInfo) {
        _audioFormat.value = formatInfo
    }

    fun reset() {
        _audioFormat.value = AudioFormatInfo()
    }

    fun extractFromTracksAndFormat(tracks: Tracks, decoderFormat: Format?): AudioFormatInfo {
        var selectedFormat: Format? = decoderFormat
        if (selectedFormat == null) {
            outer@ for (group in tracks.groups) {
                if (group.type == C.TRACK_TYPE_AUDIO && group.isSelected) {
                    for (i in 0 until group.length) {
                        if (group.isTrackSelected(i)) {
                            selectedFormat = group.getTrackFormat(i)
                            break@outer
                        }
                    }
                }
            }
        }
        return formatToInfo(selectedFormat)
    }

    fun formatToInfo(format: Format?): AudioFormatInfo {
        if (format == null) return AudioFormatInfo()

        val codecLabel = mapCodecName(format.sampleMimeType, format.codecs)
        val rawBitrate = when {
            format.averageBitrate != Format.NO_VALUE && format.averageBitrate > 0 -> format.averageBitrate
            format.bitrate != Format.NO_VALUE && format.bitrate > 0 -> format.bitrate
            format.peakBitrate != Format.NO_VALUE && format.peakBitrate > 0 -> format.peakBitrate
            else -> -1
        }
        val bitrateKbps = if (rawBitrate > 0) ((rawBitrate + 500) / 1000).coerceAtLeast(1) else null
        val sampleRateHz = if (format.sampleRate != Format.NO_VALUE && format.sampleRate > 0) {
            format.sampleRate
        } else {
            null
        }

        return AudioFormatInfo(
            codec = codecLabel,
            bitrateKbps = bitrateKbps,
            sampleRateHz = sampleRateHz,
        )
    }

    private fun mapCodecName(mimeType: String?, codecs: String?): String? {
        val normalized = mimeType?.lowercase()?.trim()
        return when (normalized) {
            "audio/mpeg", "audio/mpeg-l3", "audio/mp3" -> "MP3"
            "audio/mp4a-latm", "audio/aac", "audio/mp4" -> "AAC"
            "audio/flac" -> "FLAC"
            "audio/opus" -> "Opus"
            "audio/vorbis" -> "Vorbis"
            "audio/raw", "audio/wav", "audio/x-wav" -> "PCM / WAV"
            "audio/ac3" -> "AC-3"
            "audio/eac3" -> "E-AC-3"
            "audio/alac" -> "ALAC"
            "audio/webm" -> codecs?.takeIf { it.isNotBlank() }?.uppercase() ?: "WebM Audio"
            "audio/ogg" -> codecs?.takeIf { it.isNotBlank() }?.uppercase() ?: "Ogg Audio"
            null, "" -> codecs?.takeIf { it.isNotBlank() }?.uppercase()
            else -> normalized.removePrefix("audio/").uppercase().takeIf { it.isNotBlank() }
        }
    }
}

object TrackMediaItemMapper {
    private const val EXTRA_HANDLE = "kira_artist_handle"
    private const val EXTRA_ART_LARGE = "kira_art_large"
    private const val EXTRA_ART_SMALL = "kira_art_small"
    private const val EXTRA_GENRE = "kira_genre"
    private const val EXTRA_DURATION_SEC = "kira_duration_sec"
    private const val EXTRA_RELEASE_DATE = "kira_release_date"
    private const val EXTRA_SOURCE_ID = "kira_source_id"
    private const val EXTRA_SOURCE_NAME = "kira_source_name"
    private const val EXTRA_SOURCE_TYPE = "kira_source_type"
    private const val EXTRA_STREAM_OVERRIDE = "kira_stream_override"
    private const val EXTRA_LYRICS_OVERRIDE = "kira_lyrics_override"
    private const val EXTRA_IS_LIVE = "kira_is_live"
    private const val EXTRA_IS_VERIFIED = "kira_is_verified"
    private const val EXTRA_ALBUM_NAME = "kira_album_name"
    private const val EXTRA_IS_PREVIEW = "kira_is_preview"

    fun toMediaItem(track: Track): MediaItem {
        val extras = Bundle().apply {
            putString(EXTRA_HANDLE, track.artistHandle)
            putString(EXTRA_ART_LARGE, track.artworkUrl)
            putString(EXTRA_ART_SMALL, track.artworkSmallUrl)
            putString(EXTRA_GENRE, track.genre)
            putInt(EXTRA_DURATION_SEC, track.durationSeconds)
            putString(EXTRA_RELEASE_DATE, track.releaseDate)
            putString(EXTRA_SOURCE_ID, track.sourceId)
            putString(EXTRA_SOURCE_NAME, track.sourceName)
            putString(EXTRA_SOURCE_TYPE, track.sourceType.name)
            putString(EXTRA_STREAM_OVERRIDE, track.streamUrlOverride)
            putString(EXTRA_LYRICS_OVERRIDE, track.lyricsUrlOverride)
            putBoolean(EXTRA_IS_LIVE, track.isLiveStream)
            putBoolean(EXTRA_IS_VERIFIED, track.isVerified)
            putString(EXTRA_ALBUM_NAME, track.albumName)
            putBoolean(EXTRA_IS_PREVIEW, track.isPreview)
        }
        val artworkUri = (track.artworkUrl ?: track.artworkSmallUrl)
            ?.let { android.net.Uri.parse(it) }

        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setGenre(track.genre)
            .setArtworkUri(artworkUri)
            .setExtras(extras)
            .build()

        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(track.streamUrl)
            .setMediaMetadata(metadata)
            .build()
    }

    fun fromMediaItem(mediaItem: MediaItem): Track? {
        val id = mediaItem.mediaId.takeIf { it.isNotBlank() } ?: return null
        val meta = mediaItem.mediaMetadata
        val extras = meta.extras
        val title = meta.title?.toString()?.takeIf { it.isNotBlank() } ?: return null
        val artist = meta.artist?.toString()?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
        val artUriStr = meta.artworkUri?.toString()
        val sourceTypeRaw = extras?.getString(EXTRA_SOURCE_TYPE)

        return Track(
            id = id,
            title = title,
            artist = artist,
            artistHandle = extras?.getString(EXTRA_HANDLE) ?: artist,
            artworkUrl = extras?.getString(EXTRA_ART_LARGE) ?: artUriStr,
            artworkSmallUrl = extras?.getString(EXTRA_ART_SMALL) ?: artUriStr,
            genre = extras?.getString(EXTRA_GENRE) ?: meta.genre?.toString(),
            durationSeconds = extras?.getInt(EXTRA_DURATION_SEC, 0) ?: 0,
            releaseDate = extras?.getString(EXTRA_RELEASE_DATE),
            sourceId = extras?.getString(EXTRA_SOURCE_ID)
                ?: com.example.data.model.AppSettings.BUILTIN_AUDIUS_ID,
            sourceName = extras?.getString(EXTRA_SOURCE_NAME) ?: "Audius",
            sourceType = runCatching {
                com.example.data.model.MusicSourceType.valueOf(sourceTypeRaw ?: "AUDIUS")
            }.getOrDefault(com.example.data.model.MusicSourceType.AUDIUS),
            streamUrlOverride = extras?.getString(EXTRA_STREAM_OVERRIDE),
            lyricsUrlOverride = extras?.getString(EXTRA_LYRICS_OVERRIDE),
            isLiveStream = extras?.getBoolean(EXTRA_IS_LIVE, false) ?: false,
            isVerified = extras?.getBoolean(EXTRA_IS_VERIFIED, false) ?: false,
            albumName = extras?.getString(EXTRA_ALBUM_NAME)?.takeIf { it.isNotBlank() },
            isPreview = extras?.getBoolean(EXTRA_IS_PREVIEW, false) ?: false,
        )
    }
}
