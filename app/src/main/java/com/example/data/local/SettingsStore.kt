package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AccentMode
import com.example.data.model.AnimationMode
import com.example.data.model.AppSettings
import com.example.data.model.ArtistItem
import com.example.data.model.ArtworkStyle
import com.example.data.model.AudioQualityPreference
import com.example.data.model.GlassStyle
import com.example.data.model.LyricsAlignment
import com.example.data.model.LyricsAnimationStyle
import com.example.data.model.MusicSourceType
import com.example.data.model.PageTransition
import com.example.data.model.PaletteStyle
import com.example.data.model.PerformanceProfile
import com.example.data.model.RepeatModeOption
import com.example.data.model.ThemePreference
import com.example.data.model.Track
import com.example.data.model.VolumeLevelOption
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "kira_settings")

data class OnboardingPrefs(
    val onboardingCompleted: Boolean = false,
    val favoriteArtists: List<ArtistItem> = emptyList(),
)

class SettingsStore(private val context: Context) {
    private val moshi = Moshi.Builder().build()
    private val artistListType = Types.newParameterizedType(List::class.java, ArtistItem::class.java)
    private val artistListAdapter = moshi.adapter<List<ArtistItem>>(artistListType)

    private object Keys {
        // Appearance & Glass
        val theme = stringPreferencesKey("theme_preference")
        val materialLook = booleanPreferencesKey("material_look")
        val pureBlack = booleanPreferencesKey("pure_black")
        val accentMode = stringPreferencesKey("accent_mode")
        val customAccentArgb = longPreferencesKey("custom_accent_argb")
        val paletteStyle = stringPreferencesKey("palette_style")
        val miniPlayerTint = booleanPreferencesKey("mini_player_tint")
        val glassStyle = stringPreferencesKey("glass_style")
        val lighterGlass = booleanPreferencesKey("lighter_glass")
        val frostedTopEdge = booleanPreferencesKey("frosted_top_edge")
        val solidSystemBars = booleanPreferencesKey("solid_system_bars")
        val reduceDynamicBlur = booleanPreferencesKey("reduce_dynamic_blur")
        val glassBlurDp = floatPreferencesKey("glass_blur_dp")
        val glassTransparency = floatPreferencesKey("glass_transparency")

        // Smoothness, Feel & Dock
        val performanceProfile = stringPreferencesKey("performance_profile")
        val liteMode = booleanPreferencesKey("lite_mode")
        val animationMode = stringPreferencesKey("animation_mode")
        val artworkStyle = stringPreferencesKey("artwork_style")
        val hapticStrength = intPreferencesKey("haptic_strength")
        val showTips = booleanPreferencesKey("show_tips")
        val tipsResetVersion = intPreferencesKey("tips_reset_version")
        val pageTransition = stringPreferencesKey("page_transition")
        val dockSlidesAway = booleanPreferencesKey("dock_slides_away")

        // Lyrics
        val lyricsEnabled = booleanPreferencesKey("lyrics_enabled")
        val syncedLyricsEnabled = booleanPreferencesKey("synced_lyrics_enabled")
        val lyricsTextSizeSp = floatPreferencesKey("lyrics_text_size_sp")
        val lyricsAlignment = stringPreferencesKey("lyrics_alignment")
        val lyricsAnimation = stringPreferencesKey("lyrics_animation")
        val lyricsGlow = booleanPreferencesKey("lyrics_glow")
        val lyricsBlurUnfocused = booleanPreferencesKey("lyrics_blur_unfocused")
        val lyricsTakeScreen = booleanPreferencesKey("lyrics_take_screen")
        val lyricsKeepScreenOn = booleanPreferencesKey("lyrics_keep_screen_on")
        val lyricsHideNavBar = booleanPreferencesKey("lyrics_hide_nav_bar")
        val lyricsHideStatusBar = booleanPreferencesKey("lyrics_hide_status_bar")

        // Playback
        val autoplayNext = booleanPreferencesKey("autoplay_next")
        val crossfadeSeconds = intPreferencesKey("crossfade_seconds")
        val fadeOnPauseAndSkip = booleanPreferencesKey("fade_on_pause_and_skip")
        val smartShuffle = booleanPreferencesKey("smart_shuffle")
        val noRepeatInSession = booleanPreferencesKey("no_repeat_in_session")
        val defaultShuffle = booleanPreferencesKey("default_shuffle")
        val defaultRepeat = stringPreferencesKey("default_repeat")
        val pauseAtZeroVolume = booleanPreferencesKey("pause_at_zero_volume")
        val stopOnTaskRemoved = booleanPreferencesKey("stop_on_task_removed")
        val videoModeEnabled = booleanPreferencesKey("video_mode_enabled")
        val expandVideoWhilePlaying = booleanPreferencesKey("expand_video_while_playing")

        // Sound & Effects
        val audioQuality = stringPreferencesKey("audio_quality")
        val loudnessNormalization = booleanPreferencesKey("loudness_normalization")
        val volumeLevel = stringPreferencesKey("volume_level")
        val clarityEnabled = booleanPreferencesKey("clarity_enabled")
        val spatialAudioEnabled = booleanPreferencesKey("spatial_audio_enabled")
        val systemAudioEffects = booleanPreferencesKey("system_audio_effects")
        val equalizerEnabled = booleanPreferencesKey("equalizer_enabled")
        val equalizerPreset = stringPreferencesKey("equalizer_preset")
        val equalizerBandLevelsCsv = stringPreferencesKey("equalizer_band_levels_csv")

        // Sources & Priority
        val audiusEnabled = booleanPreferencesKey("audius_enabled")
        val indiaRadioEnabled = booleanPreferencesKey("india_radio_enabled")
        val localFilesEnabled = booleanPreferencesKey("local_files_enabled")
        val youtubeEnabled = booleanPreferencesKey("youtube_enabled")
        val youtubeApiKey = stringPreferencesKey("youtube_api_key")
        val customApiKeysJson = stringPreferencesKey("custom_api_keys_json")
        val defaultSourceId = stringPreferencesKey("default_source_id")
        val sourceOrderCsv = stringPreferencesKey("source_order_csv")

        // Onboarding & History
        val onboardingCompleted = booleanPreferencesKey("onboarding_completed")
        val favoriteArtistsJson = stringPreferencesKey("favorite_artists_json")
        val recentlyPlayedJson = stringPreferencesKey("recently_played_json")
    }

    val onboardingPrefs: Flow<OnboardingPrefs> = context.settingsDataStore.data.map { prefs ->
        OnboardingPrefs(
            onboardingCompleted = prefs[Keys.onboardingCompleted] ?: false,
            favoriteArtists = decodeArtists(prefs[Keys.favoriteArtistsJson]),
        )
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        readSettings(prefs)
    }

    private fun readSettings(prefs: Preferences): AppSettings = AppSettings(
        themePreference = prefs[Keys.theme].toEnumOrDefault(ThemePreference.SYSTEM),
        materialLook = prefs[Keys.materialLook] ?: false,
        pureBlack = prefs[Keys.pureBlack] ?: false,
        accentMode = prefs[Keys.accentMode].toEnumOrDefault(AccentMode.ALBUM_ART),
        customAccentArgb = prefs[Keys.customAccentArgb] ?: 0xFF67E8F9L,
        paletteStyle = prefs[Keys.paletteStyle].toEnumOrDefault(PaletteStyle.TONAL),
        miniPlayerTint = prefs[Keys.miniPlayerTint] ?: true,
        glassStyle = prefs[Keys.glassStyle].toEnumOrDefault(GlassStyle.LIQUID_GLASS),
        lighterGlass = prefs[Keys.lighterGlass] ?: false,
        frostedTopEdge = prefs[Keys.frostedTopEdge] ?: true,
        solidSystemBars = prefs[Keys.solidSystemBars] ?: false,
        reduceDynamicBlur = prefs[Keys.reduceDynamicBlur] ?: false,
        glassBlurDp = (prefs[Keys.glassBlurDp] ?: 16f).coerceIn(0f, 28f),
        glassTransparency = (prefs[Keys.glassTransparency] ?: 0.50f).coerceIn(0f, 1f),
        performanceProfile = prefs[Keys.performanceProfile].toEnumOrDefault(PerformanceProfile.BALANCED),
        liteMode = prefs[Keys.liteMode] ?: false,
        animationMode = prefs[Keys.animationMode].toEnumOrDefault(AnimationMode.FULL),
        artworkStyle = prefs[Keys.artworkStyle].toEnumOrDefault(ArtworkStyle.ROUNDED),
        hapticStrength = (prefs[Keys.hapticStrength] ?: 60).coerceIn(0, 100),
        showTips = prefs[Keys.showTips] ?: true,
        tipsResetVersion = prefs[Keys.tipsResetVersion] ?: 0,
        pageTransition = prefs[Keys.pageTransition].toEnumOrDefault(PageTransition.PUSH),
        dockSlidesAway = prefs[Keys.dockSlidesAway] ?: false,
        lyricsEnabled = prefs[Keys.lyricsEnabled] ?: true,
        syncedLyricsEnabled = prefs[Keys.syncedLyricsEnabled] ?: true,
        lyricsTextSizeSp = (prefs[Keys.lyricsTextSizeSp] ?: 19f).coerceIn(14f, 28f),
        lyricsAlignment = prefs[Keys.lyricsAlignment].toEnumOrDefault(LyricsAlignment.CENTER),
        lyricsAnimation = prefs[Keys.lyricsAnimation].toEnumOrDefault(LyricsAnimationStyle.FLUID),
        lyricsGlow = prefs[Keys.lyricsGlow] ?: true,
        lyricsBlurUnfocused = prefs[Keys.lyricsBlurUnfocused] ?: true,
        lyricsTakeScreen = prefs[Keys.lyricsTakeScreen] ?: false,
        lyricsKeepScreenOn = prefs[Keys.lyricsKeepScreenOn] ?: true,
        lyricsHideNavBar = prefs[Keys.lyricsHideNavBar] ?: false,
        lyricsHideStatusBar = prefs[Keys.lyricsHideStatusBar] ?: false,
        autoplayNext = prefs[Keys.autoplayNext] ?: true,
        crossfadeSeconds = (prefs[Keys.crossfadeSeconds] ?: 0).coerceIn(0, 12),
        fadeOnPauseAndSkip = prefs[Keys.fadeOnPauseAndSkip] ?: true,
        smartShuffle = prefs[Keys.smartShuffle] ?: false,
        noRepeatInSession = prefs[Keys.noRepeatInSession] ?: false,
        defaultShuffle = prefs[Keys.defaultShuffle] ?: false,
        defaultRepeat = prefs[Keys.defaultRepeat].toEnumOrDefault(RepeatModeOption.OFF),
        pauseAtZeroVolume = prefs[Keys.pauseAtZeroVolume] ?: false,
        stopOnTaskRemoved = prefs[Keys.stopOnTaskRemoved] ?: false,
        videoModeEnabled = prefs[Keys.videoModeEnabled] ?: true,
        expandVideoWhilePlaying = prefs[Keys.expandVideoWhilePlaying] ?: false,
        audioQuality = prefs[Keys.audioQuality].toEnumOrDefault(AudioQualityPreference.LOSSLESS_BEST),
        loudnessNormalization = prefs[Keys.loudnessNormalization] ?: false,
        volumeLevel = prefs[Keys.volumeLevel].toEnumOrDefault(VolumeLevelOption.NORMAL),
        clarityEnabled = prefs[Keys.clarityEnabled] ?: false,
        spatialAudioEnabled = prefs[Keys.spatialAudioEnabled] ?: false,
        systemAudioEffects = prefs[Keys.systemAudioEffects] ?: false,
        equalizerEnabled = prefs[Keys.equalizerEnabled] ?: false,
        equalizerPreset = prefs[Keys.equalizerPreset] ?: "Flat",
        equalizerBandLevelsCsv = prefs[Keys.equalizerBandLevelsCsv].orEmpty(),
        audiusEnabled = prefs[Keys.audiusEnabled] ?: true,
        indiaRadioEnabled = prefs[Keys.indiaRadioEnabled] ?: true,
        localFilesEnabled = prefs[Keys.localFilesEnabled] ?: true,
        youtubeEnabled = prefs[Keys.youtubeEnabled] ?: false,
        youtubeApiKey = prefs[Keys.youtubeApiKey].orEmpty(),
        customApiKeys = decodeStringMap(prefs[Keys.customApiKeysJson]),
        defaultSourceId = prefs[Keys.defaultSourceId] ?: AppSettings.BUILTIN_AUDIUS_ID,
        sourceOrderCsv = prefs[Keys.sourceOrderCsv].orEmpty(),
    )

    suspend fun saveOnboardingState(completed: Boolean, artists: List<ArtistItem>) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.onboardingCompleted] = completed
            prefs[Keys.favoriteArtistsJson] = encodeArtists(artists)
        }
    }

    suspend fun saveFavoriteArtists(artists: List<ArtistItem>) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.favoriteArtistsJson] = encodeArtists(artists)
        }
    }

    val recentlyPlayed: Flow<List<Track>> = context.settingsDataStore.data.map { prefs ->
        decodeTracks(prefs[Keys.recentlyPlayedJson])
    }

    suspend fun saveRecentlyPlayed(tracks: List<Track>) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.recentlyPlayedJson] = encodeTracks(tracks.distinctBy { it.id }.take(25))
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.onboardingCompleted] = completed
        }
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.settingsDataStore.edit { prefs ->
            val next = transform(readSettings(prefs))
            prefs[Keys.theme] = next.themePreference.name
            prefs[Keys.materialLook] = next.materialLook
            prefs[Keys.pureBlack] = next.pureBlack
            prefs[Keys.accentMode] = next.accentMode.name
            prefs[Keys.customAccentArgb] = next.customAccentArgb
            prefs[Keys.paletteStyle] = next.paletteStyle.name
            prefs[Keys.miniPlayerTint] = next.miniPlayerTint
            prefs[Keys.glassStyle] = next.glassStyle.name
            prefs[Keys.lighterGlass] = next.lighterGlass
            prefs[Keys.frostedTopEdge] = next.frostedTopEdge
            prefs[Keys.solidSystemBars] = next.solidSystemBars
            prefs[Keys.reduceDynamicBlur] = next.reduceDynamicBlur
            prefs[Keys.glassBlurDp] = next.glassBlurDp.coerceIn(0f, 28f)
            prefs[Keys.glassTransparency] = next.glassTransparency.coerceIn(0f, 1f)
            prefs[Keys.performanceProfile] = next.performanceProfile.name
            prefs[Keys.liteMode] = next.liteMode
            prefs[Keys.animationMode] = next.animationMode.name
            prefs[Keys.artworkStyle] = next.artworkStyle.name
            prefs[Keys.hapticStrength] = next.hapticStrength.coerceIn(0, 100)
            prefs[Keys.showTips] = next.showTips
            prefs[Keys.tipsResetVersion] = next.tipsResetVersion
            prefs[Keys.pageTransition] = next.pageTransition.name
            prefs[Keys.dockSlidesAway] = next.dockSlidesAway
            prefs[Keys.lyricsEnabled] = next.lyricsEnabled
            prefs[Keys.syncedLyricsEnabled] = next.syncedLyricsEnabled
            prefs[Keys.lyricsTextSizeSp] = next.lyricsTextSizeSp.coerceIn(14f, 28f)
            prefs[Keys.lyricsAlignment] = next.lyricsAlignment.name
            prefs[Keys.lyricsAnimation] = next.lyricsAnimation.name
            prefs[Keys.lyricsGlow] = next.lyricsGlow
            prefs[Keys.lyricsBlurUnfocused] = next.lyricsBlurUnfocused
            prefs[Keys.lyricsTakeScreen] = next.lyricsTakeScreen
            prefs[Keys.lyricsKeepScreenOn] = next.lyricsKeepScreenOn
            prefs[Keys.lyricsHideNavBar] = next.lyricsHideNavBar
            prefs[Keys.lyricsHideStatusBar] = next.lyricsHideStatusBar
            prefs[Keys.autoplayNext] = next.autoplayNext
            prefs[Keys.crossfadeSeconds] = next.crossfadeSeconds.coerceIn(0, 12)
            prefs[Keys.fadeOnPauseAndSkip] = next.fadeOnPauseAndSkip
            prefs[Keys.smartShuffle] = next.smartShuffle
            prefs[Keys.noRepeatInSession] = next.noRepeatInSession
            prefs[Keys.defaultShuffle] = next.defaultShuffle
            prefs[Keys.defaultRepeat] = next.defaultRepeat.name
            prefs[Keys.pauseAtZeroVolume] = next.pauseAtZeroVolume
            prefs[Keys.stopOnTaskRemoved] = next.stopOnTaskRemoved
            prefs[Keys.videoModeEnabled] = next.videoModeEnabled
            prefs[Keys.expandVideoWhilePlaying] = next.expandVideoWhilePlaying
            prefs[Keys.audioQuality] = next.audioQuality.name
            prefs[Keys.loudnessNormalization] = next.loudnessNormalization
            prefs[Keys.volumeLevel] = next.volumeLevel.name
            prefs[Keys.clarityEnabled] = next.clarityEnabled
            prefs[Keys.spatialAudioEnabled] = next.spatialAudioEnabled
            prefs[Keys.systemAudioEffects] = next.systemAudioEffects
            prefs[Keys.equalizerEnabled] = next.equalizerEnabled
            prefs[Keys.equalizerPreset] = next.equalizerPreset
            prefs[Keys.equalizerBandLevelsCsv] = next.equalizerBandLevelsCsv
            prefs[Keys.audiusEnabled] = next.audiusEnabled
            prefs[Keys.indiaRadioEnabled] = next.indiaRadioEnabled
            prefs[Keys.localFilesEnabled] = next.localFilesEnabled
            prefs[Keys.youtubeEnabled] = next.youtubeEnabled
            prefs[Keys.youtubeApiKey] = next.youtubeApiKey.trim()
            prefs[Keys.customApiKeysJson] = encodeStringMap(next.customApiKeys)
            prefs[Keys.defaultSourceId] = next.defaultSourceId
            prefs[Keys.sourceOrderCsv] = next.sourceOrderCsv
        }
    }

    suspend fun resetCustomizationDefaults() {
        update { current ->
            AppSettings(
                audiusEnabled = current.audiusEnabled,
                indiaRadioEnabled = current.indiaRadioEnabled,
                localFilesEnabled = current.localFilesEnabled,
                youtubeEnabled = current.youtubeEnabled,
                youtubeApiKey = current.youtubeApiKey,
                customApiKeys = current.customApiKeys,
                defaultSourceId = current.defaultSourceId,
                sourceOrderCsv = current.sourceOrderCsv,
            )
        }
    }

    private fun encodeStringMap(map: Map<String, String>): String {
        return runCatching {
            val obj = JSONObject()
            map.forEach { (k, v) ->
                if (k.isNotBlank() && v.isNotBlank()) {
                    obj.put(k, v.trim())
                }
            }
            obj.toString()
        }.getOrDefault("{}")
    }

    private fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = obj.optString(key).trim()
                    if (key.isNotBlank() && value.isNotBlank()) {
                        put(key, value)
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeArtists(artists: List<ArtistItem>): String {
        return runCatching {
            artistListAdapter.toJson(artists.distinctBy { it.id }.take(50))
        }.getOrDefault("[]")
    }

    private fun decodeArtists(raw: String?): List<ArtistItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            artistListAdapter.fromJson(raw).orEmpty()
        }.getOrDefault(emptyList())
    }

    private fun encodeTracks(tracks: List<Track>): String {
        return runCatching {
            val array = JSONArray()
            tracks.forEach { t ->
                val obj = JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("artist", t.artist)
                    put("artistHandle", t.artistHandle)
                    put("artworkUrl", t.artworkUrl ?: JSONObject.NULL)
                    put("artworkSmallUrl", t.artworkSmallUrl ?: JSONObject.NULL)
                    put("genre", t.genre ?: JSONObject.NULL)
                    put("durationSeconds", t.durationSeconds)
                    put("releaseDate", t.releaseDate ?: JSONObject.NULL)
                    put("playCount", t.playCount)
                    put("favoriteCount", t.favoriteCount)
                    put("sourceId", t.sourceId)
                    put("sourceName", t.sourceName)
                    put("sourceType", t.sourceType.name)
                    put("streamUrlOverride", t.streamUrlOverride ?: JSONObject.NULL)
                    put("lyricsUrlOverride", t.lyricsUrlOverride ?: JSONObject.NULL)
                    put("isLiveStream", t.isLiveStream)
                }
                array.put(obj)
            }
            array.toString()
        }.getOrDefault("[]")
    }

    private fun decodeTracks(raw: String?): List<Track> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val title = obj.optString("title").takeIf { it.isNotBlank() } ?: continue
                    val sourceType = obj.optString("sourceType").toEnumOrDefault(MusicSourceType.AUDIUS)
                    add(
                        Track(
                            id = id,
                            title = title,
                            artist = obj.optString("artist").ifBlank { "Unknown Artist" },
                            artistHandle = obj.optString("artistHandle"),
                            artworkUrl = obj.optNullableString("artworkUrl"),
                            artworkSmallUrl = obj.optNullableString("artworkSmallUrl"),
                            genre = obj.optNullableString("genre"),
                            durationSeconds = obj.optInt("durationSeconds", 0).coerceAtLeast(0),
                            releaseDate = obj.optNullableString("releaseDate"),
                            playCount = obj.optLong("playCount", 0L),
                            favoriteCount = obj.optLong("favoriteCount", 0L),
                            sourceId = obj.optString("sourceId").ifBlank { AppSettings.BUILTIN_AUDIUS_ID },
                            sourceName = obj.optString("sourceName").ifBlank { "Audius" },
                            sourceType = sourceType,
                            streamUrlOverride = obj.optNullableString("streamUrlOverride"),
                            lyricsUrlOverride = obj.optNullableString("lyricsUrlOverride"),
                            isLiveStream = obj.optBoolean("isLiveStream", false),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (isNull(key)) return null
        return optString(key).takeIf { it.isNotBlank() && it != "null" }
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T {
        if (this.isNullOrBlank()) return default
        return enumValues<T>().firstOrNull { it.name == this } ?: default
    }
}
