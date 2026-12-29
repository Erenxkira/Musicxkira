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
import com.example.data.model.ArtworkStyle
import com.example.data.model.LyricsAlignment
import com.example.data.model.RepeatModeOption
import com.example.data.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "kira_settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val theme = stringPreferencesKey("theme_preference")
        val accentMode = stringPreferencesKey("accent_mode")
        val customAccentArgb = longPreferencesKey("custom_accent_argb")
        val glassBlurDp = floatPreferencesKey("glass_blur_dp")
        val glassTransparency = floatPreferencesKey("glass_transparency")
        val animationMode = stringPreferencesKey("animation_mode")
        val artworkStyle = stringPreferencesKey("artwork_style")
        val lyricsEnabled = booleanPreferencesKey("lyrics_enabled")
        val lyricsTextSizeSp = floatPreferencesKey("lyrics_text_size_sp")
        val lyricsAlignment = stringPreferencesKey("lyrics_alignment")
        val autoplayNext = booleanPreferencesKey("autoplay_next")
        val crossfadeSeconds = intPreferencesKey("crossfade_seconds")
        val defaultShuffle = booleanPreferencesKey("default_shuffle")
        val defaultRepeat = stringPreferencesKey("default_repeat")
        val audiusEnabled = booleanPreferencesKey("audius_enabled")
        val localFilesEnabled = booleanPreferencesKey("local_files_enabled")
        val defaultSourceId = stringPreferencesKey("default_source_id")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            themePreference = prefs[Keys.theme].toEnumOrDefault(ThemePreference.SYSTEM),
            accentMode = prefs[Keys.accentMode].toEnumOrDefault(AccentMode.ALBUM_ART),
            customAccentArgb = prefs[Keys.customAccentArgb] ?: 0xFF67E8F9L,
            glassBlurDp = (prefs[Keys.glassBlurDp] ?: 16f).coerceIn(0f, 28f),
            glassTransparency = (prefs[Keys.glassTransparency] ?: 0.50f).coerceIn(0f, 1f),
            animationMode = prefs[Keys.animationMode].toEnumOrDefault(AnimationMode.FULL),
            artworkStyle = prefs[Keys.artworkStyle].toEnumOrDefault(ArtworkStyle.ROUNDED),
            lyricsEnabled = prefs[Keys.lyricsEnabled] ?: true,
            lyricsTextSizeSp = (prefs[Keys.lyricsTextSizeSp] ?: 19f).coerceIn(14f, 28f),
            lyricsAlignment = prefs[Keys.lyricsAlignment].toEnumOrDefault(LyricsAlignment.CENTER),
            autoplayNext = prefs[Keys.autoplayNext] ?: true,
            crossfadeSeconds = (prefs[Keys.crossfadeSeconds] ?: 0).coerceIn(0, 12),
            defaultShuffle = prefs[Keys.defaultShuffle] ?: false,
            defaultRepeat = prefs[Keys.defaultRepeat].toEnumOrDefault(RepeatModeOption.OFF),
            audiusEnabled = prefs[Keys.audiusEnabled] ?: true,
            localFilesEnabled = prefs[Keys.localFilesEnabled] ?: true,
            defaultSourceId = prefs[Keys.defaultSourceId] ?: AppSettings.BUILTIN_AUDIUS_ID,
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = AppSettings(
                themePreference = prefs[Keys.theme].toEnumOrDefault(ThemePreference.SYSTEM),
                accentMode = prefs[Keys.accentMode].toEnumOrDefault(AccentMode.ALBUM_ART),
                customAccentArgb = prefs[Keys.customAccentArgb] ?: 0xFF67E8F9L,
                glassBlurDp = prefs[Keys.glassBlurDp] ?: 16f,
                glassTransparency = prefs[Keys.glassTransparency] ?: 0.50f,
                animationMode = prefs[Keys.animationMode].toEnumOrDefault(AnimationMode.FULL),
                artworkStyle = prefs[Keys.artworkStyle].toEnumOrDefault(ArtworkStyle.ROUNDED),
                lyricsEnabled = prefs[Keys.lyricsEnabled] ?: true,
                lyricsTextSizeSp = prefs[Keys.lyricsTextSizeSp] ?: 19f,
                lyricsAlignment = prefs[Keys.lyricsAlignment].toEnumOrDefault(LyricsAlignment.CENTER),
                autoplayNext = prefs[Keys.autoplayNext] ?: true,
                crossfadeSeconds = prefs[Keys.crossfadeSeconds] ?: 0,
                defaultShuffle = prefs[Keys.defaultShuffle] ?: false,
                defaultRepeat = prefs[Keys.defaultRepeat].toEnumOrDefault(RepeatModeOption.OFF),
                audiusEnabled = prefs[Keys.audiusEnabled] ?: true,
                localFilesEnabled = prefs[Keys.localFilesEnabled] ?: true,
                defaultSourceId = prefs[Keys.defaultSourceId] ?: AppSettings.BUILTIN_AUDIUS_ID,
            )
            val next = transform(current)
            prefs[Keys.theme] = next.themePreference.name
            prefs[Keys.accentMode] = next.accentMode.name
            prefs[Keys.customAccentArgb] = next.customAccentArgb
            prefs[Keys.glassBlurDp] = next.glassBlurDp.coerceIn(0f, 28f)
            prefs[Keys.glassTransparency] = next.glassTransparency.coerceIn(0f, 1f)
            prefs[Keys.animationMode] = next.animationMode.name
            prefs[Keys.artworkStyle] = next.artworkStyle.name
            prefs[Keys.lyricsEnabled] = next.lyricsEnabled
            prefs[Keys.lyricsTextSizeSp] = next.lyricsTextSizeSp.coerceIn(14f, 28f)
            prefs[Keys.lyricsAlignment] = next.lyricsAlignment.name
            prefs[Keys.autoplayNext] = next.autoplayNext
            prefs[Keys.crossfadeSeconds] = next.crossfadeSeconds.coerceIn(0, 12)
            prefs[Keys.defaultShuffle] = next.defaultShuffle
            prefs[Keys.defaultRepeat] = next.defaultRepeat.name
            prefs[Keys.audiusEnabled] = next.audiusEnabled
            prefs[Keys.localFilesEnabled] = next.localFilesEnabled
            prefs[Keys.defaultSourceId] = next.defaultSourceId
        }
    }

    suspend fun resetCustomizationDefaults() {
        update { current ->
            AppSettings(
                audiusEnabled = current.audiusEnabled,
                localFilesEnabled = current.localFilesEnabled,
                defaultSourceId = current.defaultSourceId,
            )
        }
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T {
        if (this.isNullOrBlank()) return default
        return enumValues<T>().firstOrNull { it.name == this } ?: default
    }
}
