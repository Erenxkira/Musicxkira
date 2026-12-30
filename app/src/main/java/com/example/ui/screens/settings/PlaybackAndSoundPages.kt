package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeMute
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.AudioFormatInfo
import com.example.data.model.AudioQualityPreference
import com.example.data.model.RepeatModeOption
import com.example.data.model.VolumeLevelOption
import com.example.playback.AudioEffectsManager
import com.example.playback.AudioEffectsStatus
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassPanel
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.TabularTimestampStyle
import com.example.ui.theme.rememberKiraHaptics
import kotlin.math.roundToInt

@Composable
fun PlaybackSettingsPage(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetSessionHistory: () -> Unit,
) {
    SettingsSubPageScaffold(
        title = "Playback",
        onBack = onBack,
    ) {
        item(key = "pb_between_label") { SettingsGroupLabel("Between songs") }
        item(key = "pb_between_card") {
            SettingsGroupCard {
                SettingsSliderRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Crossfade",
                    valueText = if (settings.crossfadeSeconds == 0) "Off" else "${settings.crossfadeSeconds}s fade between songs",
                    value = settings.crossfadeSeconds.toFloat(),
                    valueRange = 0f..12f,
                    steps = 11,
                    onValueChange = { v -> onUpdateSettings { it.copy(crossfadeSeconds = v.roundToInt()) } },
                    testTag = "slider_crossfade",
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Tune,
                    title = "Fade on pause and skip",
                    subtitle = "Smoothly ramp volume down and back up instead of cutting abruptly",
                    checked = settings.fadeOnPauseAndSkip,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(fadeOnPauseAndSkip = enabled) } },
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.PlayArrow,
                    title = "Autoplay",
                    subtitle = "Automatically continue to the next track in your queue",
                    checked = settings.autoplayNext,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(autoplayNext = enabled) } },
                    testTag = "switch_autoplay",
                )
            }
        }

        item(key = "pb_shuffle_label") { SettingsGroupLabel("Shuffle & suggestions") }
        item(key = "pb_shuffle_card") {
            SettingsGroupCard {
                SettingsToggleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Smart shuffle",
                    subtitle = "Interleave artists evenly so back-to-back songs stay fresh",
                    checked = settings.smartShuffle,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(smartShuffle = enabled) } },
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.DoNotDisturbOn,
                    title = "Don't repeat songs in this session",
                    subtitle = "Skip songs you've already played until you reset or finish the queue",
                    checked = settings.noRepeatInSession,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(noRepeatInSession = enabled) }
                        if (!enabled) onResetSessionHistory()
                    },
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Shuffle,
                    title = "Default shuffle",
                    subtitle = "Turn shuffle on when starting a new playlist or list",
                    checked = settings.defaultShuffle,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(defaultShuffle = enabled) } },
                    testTag = "switch_default_shuffle",
                )
                SettingsRowDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconLead(Icons.Rounded.Repeat)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Default repeat",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    SettingsSegmentedBar(
                        options = listOf("Off", "All", "One"),
                        selectedIndex = RepeatModeOption.entries.indexOf(settings.defaultRepeat).coerceAtLeast(0),
                        onSelect = { idx ->
                            val opt = RepeatModeOption.entries.getOrElse(idx) { RepeatModeOption.OFF }
                            onUpdateSettings { it.copy(defaultRepeat = opt) }
                        },
                    )
                }
            }
        }

        item(key = "pb_bg_label") { SettingsGroupLabel("Headphones & background") }
        item(key = "pb_bg_card") {
            SettingsGroupCard {
                SettingsToggleRow(
                    icon = Icons.Rounded.VolumeMute,
                    title = "Pause at zero volume",
                    subtitle = "Automatically pause playback when media volume hits zero",
                    checked = settings.pauseAtZeroVolume,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(pauseAtZeroVolume = enabled) } },
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = "Stop music on close from recents",
                    subtitle = "Stop playback and close the notification when you swipe KiraTune away",
                    checked = settings.stopOnTaskRemoved,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(stopOnTaskRemoved = enabled) } },
                )
                SettingsRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SettingsIconLead(Icons.Rounded.Headphones)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Music always pauses automatically when headphones or Bluetooth disconnect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item(key = "pb_video_label") { SettingsGroupLabel("Music videos") }
        item(key = "pb_video_card") {
            SettingsGroupCard {
                SettingsToggleRow(
                    icon = Icons.Rounded.SmartDisplay,
                    title = "Video mode",
                    subtitle = "Show the Song / Video switch in Now Playing",
                    checked = settings.videoModeEnabled,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(videoModeEnabled = enabled) } },
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.OpenInFull,
                    title = "Expand video while playing",
                    subtitle = "Widen the YouTube player frame smoothly while video is playing",
                    checked = settings.expandVideoWhilePlaying,
                    enabled = settings.videoModeEnabled,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(expandVideoWhilePlaying = enabled) } },
                )
            }
        }
    }
}

@Composable
fun SoundAndQualitySettingsPage(
    settings: AppSettings,
    audioFormat: AudioFormatInfo,
    effectsStatus: AudioEffectsStatus,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenEqualizer: () -> Unit,
) {
    SettingsSubPageScaffold(
        title = "Sound and quality",
        onBack = onBack,
    ) {
        item(key = "sq_quality_label") { SettingsGroupLabel("Streaming & audio quality") }
        item(key = "sq_quality_card") {
            SettingsGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconLead(Icons.Rounded.HighQuality)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Preferred quality",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = settings.audioQuality.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AudioQualityPreference.entries.forEach { pref ->
                            GlassChip(
                                label = pref.label,
                                selected = settings.audioQuality == pref,
                                onClick = { onUpdateSettings { it.copy(audioQuality = pref) } },
                            )
                        }
                    }
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.settings_audio_quality_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item(key = "sq_loudness_label") { SettingsGroupLabel("Loudness") }
        item(key = "sq_loudness_card") {
            SettingsGroupCard {
                SettingsToggleRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = "Loudness normalization",
                    subtitle = if (effectsStatus.loudnessSupported) {
                        "Uses Android LoudnessEnhancer to balance perceived volume"
                    } else {
                        "Not supported on this device's audio hardware"
                    },
                    checked = settings.loudnessNormalization,
                    enabled = effectsStatus.loudnessSupported,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(loudnessNormalization = enabled) } },
                )
                SettingsRowDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Volume level",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    SettingsSegmentedBar(
                        options = VolumeLevelOption.entries.map { it.label },
                        selectedIndex = VolumeLevelOption.entries.indexOf(settings.volumeLevel).coerceAtLeast(1),
                        onSelect = { idx ->
                            val opt = VolumeLevelOption.entries.getOrElse(idx) { VolumeLevelOption.NORMAL }
                            onUpdateSettings { it.copy(volumeLevel = opt, loudnessNormalization = true) }
                        },
                    )
                }
            }
        }

        item(key = "sq_effects_label") { SettingsGroupLabel("Effects") }
        item(key = "sq_effects_card") {
            SettingsGroupCard {
                SettingsNavRow(
                    leading = { SettingsIconLead(Icons.Rounded.Equalizer) },
                    title = "Equalizer",
                    subtitle = when {
                        !effectsStatus.eqSupported -> "Unavailable on this device"
                        settings.equalizerEnabled -> "On · ${settings.equalizerPreset}"
                        else -> "Off · Tap to tune frequency bands"
                    },
                    trailingText = if (settings.equalizerEnabled) "On" else "Off",
                    onClick = onOpenEqualizer,
                    testTag = "open_equalizer_row",
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Clarity & bass punch",
                    subtitle = if (effectsStatus.bassBoostSupported) {
                        "Subtle Android BassBoost enhancement"
                    } else {
                        "Not supported on this device"
                    },
                    checked = settings.clarityEnabled,
                    enabled = effectsStatus.bassBoostSupported,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(clarityEnabled = enabled) } },
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.SurroundSound,
                    title = "Spatial audio",
                    subtitle = if (effectsStatus.virtualizerSupported) {
                        "Android Virtualizer for a wider soundstage"
                    } else {
                        "Not supported on this device"
                    },
                    checked = settings.spatialAudioEnabled,
                    enabled = effectsStatus.virtualizerSupported,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(spatialAudioEnabled = enabled) } },
                )
                SettingsRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Tune,
                    title = "System audio effects",
                    subtitle = "Allow your phone's Dolby Atmos or OEM equalizer to process KiraTune audio",
                    checked = settings.systemAudioEffects,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(systemAudioEffects = enabled) } },
                )
            }
        }

        item(key = "sq_output_label") { SettingsGroupLabel("Current decoded output") }
        item(key = "sq_output_card") {
            SettingsGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutputMetricRow("Audio engine", "Media3 ExoPlayer")
                    OutputMetricRow("Preferred quality", settings.audioQuality.label)
                    OutputMetricRow(
                        "Codec",
                        if (audioFormat.isLossless) "${audioFormat.codecDisplay} (Lossless)" else audioFormat.codecDisplay,
                    )
                    OutputMetricRow("Bitrate", audioFormat.bitrateDisplay)
                    OutputMetricRow("Sample rate", audioFormat.sampleRateDisplay)
                    OutputMetricRow(
                        "Effects session",
                        if (effectsStatus.isAttached) "Active (attached)" else "Idle — play a track to attach",
                    )
                }
            }
        }
    }
}

@Composable
private fun OutputMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = TabularTimestampStyle.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerSettingsPage(
    settings: AppSettings,
    effectsStatus: AudioEffectsStatus,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val glass = LocalGlassTokens.current
    val haptic = rememberKiraHaptics()
    val bands = effectsStatus.bands
    val savedLevels = AudioEffectsManager.parseBandLevels(settings.equalizerBandLevelsCsv)

    SettingsSubPageScaffold(
        title = "Equalizer",
        onBack = onBack,
    ) {
        if (!effectsStatus.isAttached) {
            item(key = "eq_idle_notice") {
                GlassPanel(
                    shape = RoundedCornerShape(18.dp),
                    fillColor = glass.pillFill,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Text(
                        text = "Start playing an audio track to hear live EQ adjustments and load your device's exact frequency bands.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item(key = "eq_master_card") {
            SettingsGroupCard {
                SettingsToggleRow(
                    icon = Icons.Rounded.Equalizer,
                    title = "Enable equalizer",
                    subtitle = if (effectsStatus.eqSupported) {
                        "Applies real-time frequency tuning to ExoPlayer playback"
                    } else {
                        "Hardware equalizer is not available on this device"
                    },
                    checked = settings.equalizerEnabled,
                    enabled = effectsStatus.eqSupported,
                    onCheckedChange = { enabled -> onUpdateSettings { it.copy(equalizerEnabled = enabled) } },
                )
            }
        }

        item(key = "eq_presets_label") { SettingsGroupLabel("Presets") }
        item(key = "eq_presets_card") {
            SettingsGroupCard {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    effectsStatus.presets.forEach { preset ->
                        GlassChip(
                            label = preset,
                            selected = settings.equalizerPreset.equals(preset, ignoreCase = true) &&
                                settings.equalizerBandLevelsCsv.isBlank(),
                            onClick = {
                                haptic()
                                onUpdateSettings {
                                    it.copy(
                                        equalizerEnabled = true,
                                        equalizerPreset = preset,
                                        equalizerBandLevelsCsv = "",
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }

        item(key = "eq_bands_label") { SettingsGroupLabel("Frequency bands") }
        item(key = "eq_bands_card") {
            SettingsGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    bands.forEach { band ->
                        val activeLevelMb = savedLevels.getOrNull(band.index) ?: band.levelMb
                        val dbText = String.format("%+.1f dB", activeLevelMb / 100f)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = band.freqLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = dbText,
                                    style = TabularTimestampStyle.copy(fontSize = 12.sp),
                                    color = glass.accentGlow.copy(alpha = 1f),
                                )
                            }
                            Slider(
                                value = activeLevelMb.toFloat().coerceIn(band.minLevelMb.toFloat(), band.maxLevelMb.toFloat()),
                                valueRange = band.minLevelMb.toFloat()..band.maxLevelMb.toFloat(),
                                enabled = effectsStatus.eqSupported,
                                onValueChange = { next ->
                                    val updated = bands.map { b ->
                                        if (b.index == band.index) {
                                            next.roundToInt()
                                        } else {
                                            savedLevels.getOrNull(b.index) ?: b.levelMb
                                        }
                                    }
                                    onUpdateSettings {
                                        it.copy(
                                            equalizerEnabled = true,
                                            equalizerPreset = "Custom",
                                            equalizerBandLevelsCsv = AudioEffectsManager.encodeBandLevels(updated),
                                        )
                                    }
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = glass.accentGlow.copy(alpha = 1f),
                                    activeTrackColor = glass.accentGlow.copy(alpha = 1f),
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            haptic()
                            val zeros = bands.map { 0 }
                            onUpdateSettings {
                                it.copy(
                                    equalizerPreset = "Flat",
                                    equalizerBandLevelsCsv = AudioEffectsManager.encodeBandLevels(zeros),
                                )
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Reset bands to flat")
                    }
                }
            }
        }
    }
}
