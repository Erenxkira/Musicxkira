package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
enum class AccentMode(val label: String) {
    ALBUM_ART("Album art"),
    CUSTOM("Custom color"),
}

@Immutable
enum class PaletteStyle(val label: String) {
    TONAL("Tonal"),
    VIBRANT("Vibrant"),
    EXPRESSIVE("Expressive"),
    NEUTRAL("Neutral"),
    MONOCHROME("Monochrome"),
}

@Immutable
enum class GlassStyle(val label: String, val subtitle: String) {
    LIQUID_GLASS("Liquid Glass", "Translucent panels with specular rim & blur"),
    FROSTED("Frosted", "Higher-opacity satin glass for crisp legibility"),
    SOLID("Solid", "Flat opaque surfaces with subtle borders"),
}

@Immutable
enum class PerformanceProfile(val label: String, val subtitle: String) {
    HIGH("High performance", "Full blur, rich ambient motion & smooth springs"),
    BALANCED("Balanced", "Lighter blur with responsive animations"),
    LITE("Lite", "Minimal effects and reduced motion for older devices"),
}

@Immutable
enum class PageTransition(val label: String) {
    PUSH("Push"),
    FADE("Fade"),
    NONE("None"),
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
    CENTER("Centre"),
    RIGHT("Right"),
}

@Immutable
enum class LyricsAnimationStyle(val label: String, val subtitle: String) {
    FLUID("Fluid", "The current line grows and the rest soften"),
    SIMPLE("Simple", "Gentle highlight and scroll without scaling"),
    OFF("Off", "Instant jumps with zero line animations"),
}

@Immutable
enum class VolumeLevelOption(val label: String, val targetGainMb: Int) {
    QUIET("Quiet", -350),
    NORMAL("Normal", 0),
    LOUD("Loud", 450),
}

@Immutable
enum class MusicSourceType(val label: String) {
    AUDIUS("Audius"),
    LOCAL("Local files"),
    YOUTUBE("YouTube"),
    DIRECT_AUDIO("Direct audio URL"),
    RADIO_STREAM("Radio stream"),
    JSON_PLAYLIST("JSON playlist"),
    CUSTOM_API("Custom API"),
}

@Immutable
data class AppSettings(
    // Theme & Appearance
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val materialLook: Boolean = false,
    val pureBlack: Boolean = false,
    val accentMode: AccentMode = AccentMode.ALBUM_ART,
    val customAccentArgb: Long = 0xFF67E8F9L,
    val paletteStyle: PaletteStyle = PaletteStyle.TONAL,
    val miniPlayerTint: Boolean = true,
    val glassStyle: GlassStyle = GlassStyle.LIQUID_GLASS,
    val lighterGlass: Boolean = false,
    val frostedTopEdge: Boolean = true,
    val solidSystemBars: Boolean = false,
    val reduceDynamicBlur: Boolean = false,
    val glassBlurDp: Float = 16f, // 0f..28f
    val glassTransparency: Float = 0.50f, // 0f (very clear) .. 1f (very frosted)

    // Smoothness, Feel & Dock
    val performanceProfile: PerformanceProfile = PerformanceProfile.BALANCED,
    val liteMode: Boolean = false,
    val animationMode: AnimationMode = AnimationMode.FULL,
    val artworkStyle: ArtworkStyle = ArtworkStyle.ROUNDED,
    val hapticStrength: Int = 60, // 0..100
    val showTips: Boolean = true,
    val tipsResetVersion: Int = 0,
    val pageTransition: PageTransition = PageTransition.PUSH,
    val dockSlidesAway: Boolean = false,

    // Lyrics
    val lyricsEnabled: Boolean = true,
    val syncedLyricsEnabled: Boolean = true,
    val lyricsTextSizeSp: Float = 19f, // 14f..28f
    val lyricsAlignment: LyricsAlignment = LyricsAlignment.CENTER,
    val lyricsAnimation: LyricsAnimationStyle = LyricsAnimationStyle.FLUID,
    val lyricsGlow: Boolean = true,
    val lyricsBlurUnfocused: Boolean = true,
    val lyricsTakeScreen: Boolean = false,
    val lyricsKeepScreenOn: Boolean = true,
    val lyricsHideNavBar: Boolean = false,
    val lyricsHideStatusBar: Boolean = false,

    // Playback
    val autoplayNext: Boolean = true,
    val crossfadeSeconds: Int = 0, // 0..12
    val fadeOnPauseAndSkip: Boolean = true,
    val smartShuffle: Boolean = false,
    val noRepeatInSession: Boolean = false,
    val defaultShuffle: Boolean = false,
    val defaultRepeat: RepeatModeOption = RepeatModeOption.OFF,
    val pauseAtZeroVolume: Boolean = false,
    val stopOnTaskRemoved: Boolean = false,
    val videoModeEnabled: Boolean = true,
    val expandVideoWhilePlaying: Boolean = false,

    // Sound & Effects
    val audioQuality: AudioQualityPreference = AudioQualityPreference.LOSSLESS_BEST,
    val loudnessNormalization: Boolean = false,
    val volumeLevel: VolumeLevelOption = VolumeLevelOption.NORMAL,
    val clarityEnabled: Boolean = false,
    val spatialAudioEnabled: Boolean = false,
    val systemAudioEffects: Boolean = false,
    val equalizerEnabled: Boolean = false,
    val equalizerPreset: String = "Flat",
    val equalizerBandLevelsCsv: String = "",

    // Sources & Priority
    val audiusEnabled: Boolean = true,
    val indiaRadioEnabled: Boolean = true,
    val localFilesEnabled: Boolean = true,
    val youtubeEnabled: Boolean = false,
    val youtubeApiKey: String = "",
    val customApiKeys: Map<String, String> = emptyMap(),
    val defaultSourceId: String = BUILTIN_AUDIUS_ID,
    val sourceOrderCsv: String = "",
) {
    /** Effective blur accounting for Material look, Lite mode, Glass style, and Reduce dynamic blur. */
    val effectiveBlurDp: Float
        get() = when {
            materialLook || liteMode || reduceDynamicBlur || glassStyle == GlassStyle.SOLID -> 0f
            performanceProfile == PerformanceProfile.LITE -> 0f
            lighterGlass -> (glassBlurDp * 0.35f).coerceAtMost(6f)
            performanceProfile == PerformanceProfile.BALANCED -> (glassBlurDp * 0.7f).coerceAtMost(14f)
            else -> glassBlurDp
        }

    val effectiveAnimationMode: AnimationMode
        get() = when {
            liteMode || performanceProfile == PerformanceProfile.LITE -> AnimationMode.REDUCED
            else -> animationMode
        }

    companion object {
        const val BUILTIN_AUDIUS_ID = "builtin_audius"
        const val BUILTIN_INDIA_RADIO_ID = "builtin_india_radio"
        const val BUILTIN_LOCAL_ID = "builtin_local"
        const val BUILTIN_YOUTUBE_ID = "builtin_youtube"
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
    val apiKey: String = "",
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

const val CUSTOM_API_EXAMPLE = """{
  "results": [
    {
      "title": "Song Title",
      "artist": "Artist Name",
      "audioUrl": "https://api.example.com/stream/track.mp3",
      "artworkUrl": "https://api.example.com/art/cover.jpg",
      "duration": 215
    }
  ]
}"""
