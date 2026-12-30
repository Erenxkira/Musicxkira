package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val artistHandle: String,
    val artworkUrl: String?,
    val artworkSmallUrl: String?,
    val genre: String?,
    val durationSeconds: Int,
    val releaseDate: String?,
    val playCount: Long = 0L,
    val favoriteCount: Long = 0L,
    val sourceId: String = AppSettings.BUILTIN_AUDIUS_ID,
    val sourceName: String = "Audius",
    val sourceType: MusicSourceType = MusicSourceType.AUDIUS,
    val streamUrlOverride: String? = null,
    val lyricsUrlOverride: String? = null,
    val isLiveStream: Boolean = false,
    val isVerified: Boolean = false,
    val albumName: String? = null,
    val isPreview: Boolean = false,
) {
    val streamUrl: String
        get() = streamUrlOverride?.takeIf { it.isNotBlank() }
            ?: "https://api.audius.co/v1/tracks/$id/stream?app_name=KiraTune"

    val isYouTube: Boolean
        get() = sourceType == MusicSourceType.YOUTUBE || sourceId == AppSettings.BUILTIN_YOUTUBE_ID

    val youtubeVideoId: String?
        get() {
            if (!isYouTube) return null
            val fromId = id.removePrefix("yt_")
            if (YOUTUBE_VIDEO_ID_REGEX.matches(fromId)) return fromId
            return streamUrlOverride?.let(::extractYouTubeVideoId)
        }

    val formattedDuration: String
        get() = if (isLiveStream) "LIVE" else formatSeconds(durationSeconds)
}

val YOUTUBE_VIDEO_ID_REGEX = Regex("""^[A-Za-z0-9_-]{11}$""")

fun extractYouTubeVideoId(url: String): String? {
    val trimmed = url.trim()
    val patterns = listOf(
        Regex("""[?&]v=([A-Za-z0-9_-]{11})"""),
        Regex("""youtu\.be/([A-Za-z0-9_-]{11})"""),
        Regex("""youtube\.com/embed/([A-Za-z0-9_-]{11})"""),
    )
    for (pattern in patterns) {
        val candidate = pattern.find(trimmed)?.groupValues?.getOrNull(1)
        if (candidate != null && YOUTUBE_VIDEO_ID_REGEX.matches(candidate)) {
            return candidate
        }
    }
    return null
}

@Immutable
data class AudioFormatInfo(
    val codec: String? = null,
    val bitrateKbps: Int? = null,
    val sampleRateHz: Int? = null,
) {
    val codecDisplay: String
        get() = codec?.takeIf { it.isNotBlank() } ?: "Unknown"

    val bitrateDisplay: String
        get() = bitrateKbps?.takeIf { it > 0 }?.let { "$it kbps" } ?: "Unknown"

    val sampleRateDisplay: String
        get() = sampleRateHz?.takeIf { it > 0 }?.let { hz ->
            if (hz % 1000 == 0) {
                "${hz / 1000} kHz"
            } else {
                String.format(java.util.Locale.US, "%.1f kHz", hz / 1000.0)
            }
        } ?: "Unknown"

    val isLossless: Boolean
        get() = when (codec?.uppercase()?.trim()) {
            "FLAC", "ALAC", "PCM / WAV", "WAV", "PCM", "AIFF" -> true
            else -> false
        }
}

enum class AudioQualityPreference(
    val label: String,
    val subtitle: String,
    val maxBitrateBps: Int,
) {
    LOSSLESS_BEST(
        label = "Best / Lossless (FLAC)",
        subtitle = "Prefers FLAC, ALAC & WAV whenever the source or local file supports it",
        maxBitrateBps = Int.MAX_VALUE,
    ),
    HIGH(
        label = "High (320 kbps)",
        subtitle = "Best balance of detail and smooth streaming",
        maxBitrateBps = 320_000,
    ),
    STANDARD(
        label = "Standard (160 kbps)",
        subtitle = "Good clarity with moderate data usage",
        maxBitrateBps = 160_000,
    ),
    DATA_SAVER(
        label = "Data Saver (96 kbps)",
        subtitle = "Lowest bandwidth for slow connections",
        maxBitrateBps = 96_000,
    ),
}

@Immutable
data class LyricLine(
    val timeMs: Long,
    val text: String,
)

sealed interface LyricsState {
    data object Idle : LyricsState
    data object Loading : LyricsState
    data class Synced(val lines: List<LyricLine>) : LyricsState
    data class Plain(val lines: List<String>) : LyricsState
    data object Instrumental : LyricsState
    data object NotFound : LyricsState
    data class Error(val message: String) : LyricsState
}

enum class TrendingTimeframe(val apiValue: String, val label: String) {
    WEEK("week", "This Week"),
    MONTH("month", "This Month"),
    ALL_TIME("allTime", "All Time"),
}

enum class RepeatModeOption {
    OFF,
    ALL,
    ONE,
}

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

@Immutable
data class PlaylistSummary(
    val id: Long,
    val name: String,
    val description: String,
    val trackCount: Int,
    val coverArtworkUrl: String?,
    val createdAt: Long,
)

fun formatSeconds(totalSeconds: Int): String {
    if (totalSeconds <= 0) return "0:00"
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

fun formatMillis(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = (ms / 1000L).toInt()
    return formatSeconds(totalSeconds)
}

fun formatReleaseDate(raw: String?): String {
    if (raw.isNullOrBlank()) return "Unknown"
    val cleaned = raw.trim()
    val datePart = cleaned.take(10)
    val regex = Regex("""^(\d{4})-(\d{2})-(\d{2})$""")
    val match = regex.matchEntire(datePart) ?: return cleaned
    val year = match.groupValues[1]
    val month = match.groupValues[2].toIntOrNull() ?: return datePart
    val day = match.groupValues[3].toIntOrNull() ?: return datePart
    val monthName = when (month) {
        1 -> "Jan"
        2 -> "Feb"
        3 -> "Mar"
        4 -> "Apr"
        5 -> "May"
        6 -> "Jun"
        7 -> "Jul"
        8 -> "Aug"
        9 -> "Sep"
        10 -> "Oct"
        11 -> "Nov"
        12 -> "Dec"
        else -> return datePart
    }
    return "$monthName $day, $year"
}

val AUDIUS_GENRES = listOf(
    "All",
    "Bollywood",
    "Punjabi",
    "Hindi Lofi",
    "Tamil",
    "Telugu",
    "Indian Indie",
    "Sufi",
    "Desi Hip-Hop",
    "Electronic",
    "Hip-Hop/Rap",
    "Pop",
    "House",
    "Lo-Fi",
    "R&B/Soul",
    "Ambient",
    "Rock",
    "Indie",
    "Jazz",
    "Synthwave",
    "Techno",
    "Drum & Bass",
)

val INDIAN_GENRE_FILTERS = setOf(
    "Bollywood",
    "Punjabi",
    "Hindi Lofi",
    "Tamil",
    "Telugu",
    "Indian Indie",
    "Sufi",
    "Desi Hip-Hop",
)

val INDIA_FEATURED_ARTIST_QUERIES = listOf(
    "Arijit Singh",
    "A. R. Rahman",
    "Diljit Dosanjh",
    "Shreya Ghoshal",
    "Anirudh",
    "AP Dhillon",
    "Pritam",
    "Atif Aslam",
    "Karan Aujla",
    "Sidhu Moose Wala",
    "Shubh",
    "Ritviz",
    "Prateek Kuhad",
    "Divine",
    "Badshah",
    "Jubin Nautiyal",
    "Neha Kakkar",
    "Sonu Nigam",
    "Sunidhi Chauhan",
    "Vishal-Shekhar",
    "Shankar Mahadevan",
    "Armaan Malik",
    "Darshan Raval",
    "Sachet-Parampara",
)

val INDIA_MUSIC_CHIPS = listOf(
    "Bollywood",
    "Punjabi",
    "Hindi Lofi",
    "Tamil",
    "Telugu",
    "Indian Indie",
    "Sufi",
    "Desi Hip-Hop",
    "Arijit Singh",
    "A. R. Rahman",
    "Diljit Dosanjh",
    "AP Dhillon",
    "Shreya Ghoshal",
    "Anirudh",
    "Pritam",
    "Atif Aslam",
    "Karan Aujla",
    "Sidhu Moose Wala",
    "Shubh",
    "Ritviz",
    "Prateek Kuhad",
    "Divine",
    "Badshah",
    "Jubin Nautiyal",
)

val ARTIST_REGION_FILTERS = listOf(
    "All",
    "Indian",
    "Bollywood",
    "Punjabi",
    "South",
    "Indie",
    "Global",
)
