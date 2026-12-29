package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
enum class AccentMode(val label: String) {
    ALBUM_ART("Album art"),
    CUSTOM("Custom color"),
}

@Immutable
enum class AnimationMode(val label: String) {
    FULL("Full"),
    REDUCED("Reduced"),
    OFF("Off"),
}

@Immutable
enum class ArtworkStyle(val label: String) {
    SQUARE("Square"),
    ROUNDED("Rounded"),
    SPINNING_DISC("Spinning disc"),
}

@Immutable
enum class LyricsAlignment(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
}

@Immutable
enum class MusicSourceType(val label: String) {
    AUDIUS("Audius"),
    LOCAL("Local files"),
    DIRECT_AUDIO("Direct audio URL"),
    RADIO_STREAM("Radio stream"),
    JSON_PLAYLIST("JSON playlist"),
}

@Immutable
data class AppSettings(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val accentMode: AccentMode = AccentMode.ALBUM_ART,
    val customAccentArgb: Long = 0xFF67E8F9L,
    val glassBlurDp: Float = 16f, // 0f..28f
    val glassTransparency: Float = 0.50f, // 0f (very clear) .. 1f (very frosted)
    val animationMode: AnimationMode = AnimationMode.FULL,
    val artworkStyle: ArtworkStyle = ArtworkStyle.ROUNDED,
    val lyricsEnabled: Boolean = true,
    val lyricsTextSizeSp: Float = 19f, // 14f..28f
    val lyricsAlignment: LyricsAlignment = LyricsAlignment.CENTER,
    val autoplayNext: Boolean = true,
    val crossfadeSeconds: Int = 0, // 0..12
    val defaultShuffle: Boolean = false,
    val defaultRepeat: RepeatModeOption = RepeatModeOption.OFF,
    val audiusEnabled: Boolean = true,
    val localFilesEnabled: Boolean = true,
    val defaultSourceId: String = BUILTIN_AUDIUS_ID,
) {
    companion object {
        const val BUILTIN_AUDIUS_ID = "builtin_audius"
        const val BUILTIN_LOCAL_ID = "builtin_local"
    }
}

@Immutable
data class MusicSourceItem(
    val id: String,
    val name: String,
    val type: MusicSourceType,
    val url: String = "",
    val artist: String = "",
    val artworkUrl: String = "",
    val lyricsUrl: String = "",
    val isEnabled: Boolean = true,
    val isBuiltIn: Boolean = false,
    val trackCount: Int = 0,
    val createdAt: Long = 0L,
)

sealed interface SourceTestResult {
    data object Idle : SourceTestResult
    data object Testing : SourceTestResult
    data class Success(val summary: String, val trackCount: Int? = null) : SourceTestResult
    data class Failure(val error: String) : SourceTestResult
}

val ACCENT_COLOR_PRESETS: List<Pair<String, Long>> = listOf(
    "Cyan" to 0xFF67E8F9L,
    "Ocean" to 0xFF38BDF8L,
    "Indigo" to 0xFF818CF8L,
    "Lavender" to 0xFFC4B5FDL,
    "Rose" to 0xFFFB7185L,
    "Coral" to 0xFFFB923CL,
    "Amber" to 0xFFFBBF24L,
    "Emerald" to 0xFF34D399L,
)

const val JSON_PLAYLIST_EXAMPLE = """[
  {
    "title": "Midnight Drive",
    "artist": "Nova Synth",
    "audioUrl": "https://example.com/audio/midnight.mp3",
    "artworkUrl": "https://example.com/art/midnight.jpg",
    "lyricsUrl": "https://example.com/lyrics/midnight.lrc"
  }
]"""
