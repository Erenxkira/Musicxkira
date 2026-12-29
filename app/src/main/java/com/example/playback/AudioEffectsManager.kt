package com.example.playback

import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import androidx.compose.runtime.Immutable
import androidx.media3.common.C
import com.example.data.model.VolumeLevelOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class EqualizerBandUi(
    val index: Int,
    val centerFreqHz: Int,
    val levelMb: Int,
    val minLevelMb: Int,
    val maxLevelMb: Int,
) {
    val freqLabel: String
        get() = if (centerFreqHz >= 1000) {
            val khz = centerFreqHz / 1000f
            if (khz % 1f == 0f) "${khz.toInt()} kHz" else String.format("%.1f kHz", khz)
        } else {
            "$centerFreqHz Hz"
        }
}

@Immutable
data class AudioEffectsConfig(
    val loudnessNormalization: Boolean = false,
    val volumeLevel: VolumeLevelOption = VolumeLevelOption.NORMAL,
    val clarityEnabled: Boolean = false,
    val spatialAudioEnabled: Boolean = false,
    val systemAudioEffects: Boolean = false,
    val equalizerEnabled: Boolean = false,
    val equalizerPreset: String = "Flat",
    val equalizerBandLevelsCsv: String = "",
)

@Immutable
data class AudioEffectsStatus(
    val isAttached: Boolean = false,
    val eqSupported: Boolean = true,
    val loudnessSupported: Boolean = true,
    val bassBoostSupported: Boolean = true,
    val virtualizerSupported: Boolean = true,
    val bands: List<EqualizerBandUi> = defaultPlaceholderBands(),
    val presets: List<String> = listOf("Flat", "Bass Boost", "Vocal", "Rock", "Electronic", "Pop"),
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
) {
    companion object {
        fun defaultPlaceholderBands(): List<EqualizerBandUi> = listOf(
            EqualizerBandUi(0, 60, 0, -1500, 1500),
            EqualizerBandUi(1, 230, 0, -1500, 1500),
            EqualizerBandUi(2, 910, 0, -1500, 1500),
            EqualizerBandUi(3, 3600, 0, -1500, 1500),
            EqualizerBandUi(4, 14000, 0, -1500, 1500),
        )
    }
}

/**
 * Process-local bridge so KiraPlaybackService (which owns ExoPlayer and its live audioSessionId)
 * receives live audio effect settings and reports real hardware band metadata to the UI.
 */
object AudioEffectsBridge {
    private val _config = MutableStateFlow(AudioEffectsConfig())
    val config: StateFlow<AudioEffectsConfig> = _config.asStateFlow()

    private val _status = MutableStateFlow(AudioEffectsStatus())
    val status: StateFlow<AudioEffectsStatus> = _status.asStateFlow()

    fun updateConfig(config: AudioEffectsConfig) {
        _config.value = config
    }

    internal fun updateStatus(status: AudioEffectsStatus) {
        _status.value = status
    }
}

/**
 * Real Android audio effect engine bound directly to ExoPlayer's live audioSessionId.
 * Uses Equalizer, BassBoost, Virtualizer, LoudnessEnhancer, and optional system effect session broadcasts.
 * Every hardware call is wrapped safely so unsupported emulators/devices fail gracefully.
 */
class AudioEffectsManager(private val context: Context) {
    private var attachedSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var systemSessionOpenedFor: Int = C.AUDIO_SESSION_ID_UNSET
    private var currentConfig: AudioEffectsConfig = AudioEffectsConfig()

    fun attachToSession(sessionId: Int) {
        if (sessionId <= 0 || sessionId == C.AUDIO_SESSION_ID_UNSET) return
        if (sessionId == attachedSessionId) {
            applyConfig(currentConfig)
            return
        }
        releaseEffects()
        attachedSessionId = sessionId

        var eqOk = false
        var loudOk = false
        var bassOk = false
        var virtOk = false

        runCatching {
            equalizer = Equalizer(0, sessionId).apply {
                enabled = currentConfig.equalizerEnabled
            }
            eqOk = equalizer != null
        }

        runCatching {
            loudnessEnhancer = LoudnessEnhancer(sessionId).apply {
                enabled = currentConfig.loudnessNormalization
            }
            loudOk = loudnessEnhancer != null
        }

        runCatching {
            bassBoost = BassBoost(0, sessionId).apply {
                enabled = currentConfig.clarityEnabled
                if (strengthSupported) setStrength(350.toShort())
            }
            bassOk = bassBoost != null
        }

        runCatching {
            virtualizer = Virtualizer(0, sessionId).apply {
                enabled = currentConfig.spatialAudioEnabled
                if (strengthSupported) setStrength(550.toShort())
            }
            virtOk = virtualizer != null
        }

        publishStatus(
            isAttached = true,
            eqSupported = eqOk,
            loudSupported = loudOk,
            bassSupported = bassOk,
            virtSupported = virtOk,
        )
        applyConfig(currentConfig)
    }

    fun applyConfig(config: AudioEffectsConfig) {
        currentConfig = config
        val sessionId = attachedSessionId

        // System audio effect panel session broadcast
        if (sessionId > 0 && sessionId != C.AUDIO_SESSION_ID_UNSET) {
            if (config.systemAudioEffects && systemSessionOpenedFor != sessionId) {
                broadcastEffectSession(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION, sessionId)
                systemSessionOpenedFor = sessionId
            } else if (!config.systemAudioEffects && systemSessionOpenedFor != C.AUDIO_SESSION_ID_UNSET) {
                broadcastEffectSession(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION, systemSessionOpenedFor)
                systemSessionOpenedFor = C.AUDIO_SESSION_ID_UNSET
            }
        }

        // Loudness normalization + Quiet / Normal / Loud target gain
        runCatching {
            loudnessEnhancer?.let { le ->
                val targetMb = if (config.loudnessNormalization) {
                    config.volumeLevel.targetGainMb
                } else {
                    0
                }
                le.setTargetGain(targetMb)
                le.enabled = config.loudnessNormalization
            }
        }

        // Clarity / subtle BassBoost
        runCatching {
            bassBoost?.let { bb ->
                if (bb.strengthSupported) {
                    bb.setStrength(if (config.clarityEnabled) 380.toShort() else 0.toShort())
                }
                bb.enabled = config.clarityEnabled
            }
        }

        // Spatial / Virtualizer
        runCatching {
            virtualizer?.let { vz ->
                if (vz.strengthSupported) {
                    vz.setStrength(if (config.spatialAudioEnabled) 580.toShort() else 0.toShort())
                }
                vz.enabled = config.spatialAudioEnabled
            }
        }

        // Equalizer bands
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = config.equalizerEnabled
                val bandCount = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minMb = range.getOrNull(0)?.toInt() ?: -1500
                val maxMb = range.getOrNull(1)?.toInt() ?: 1500

                val customLevels = parseBandLevels(config.equalizerBandLevelsCsv)
                if (customLevels.isNotEmpty()) {
                    for (i in 0 until bandCount) {
                        val level = customLevels.getOrNull(i)?.coerceIn(minMb, maxMb) ?: 0
                        eq.setBandLevel(i.toShort(), level.toShort())
                    }
                } else {
                    val presetIdx = findDevicePresetIndex(eq, config.equalizerPreset)
                    if (presetIdx >= 0) {
                        eq.usePreset(presetIdx.toShort())
                    } else {
                        val fallback = presetFallbackLevels(config.equalizerPreset, bandCount, minMb, maxMb)
                        for (i in 0 until bandCount) {
                            eq.setBandLevel(i.toShort(), fallback[i].toShort())
                        }
                    }
                }
            }
        }

        if (attachedSessionId > 0 && attachedSessionId != C.AUDIO_SESSION_ID_UNSET) {
            publishStatus(
                isAttached = true,
                eqSupported = equalizer != null,
                loudSupported = loudnessEnhancer != null,
                bassSupported = bassBoost != null,
                virtSupported = virtualizer != null,
            )
        }
    }

    private fun publishStatus(
        isAttached: Boolean,
        eqSupported: Boolean,
        loudSupported: Boolean,
        bassSupported: Boolean,
        virtSupported: Boolean,
    ) {
        val eq = equalizer
        val bands = if (eq != null) {
            runCatching {
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                val count = eq.numberOfBands.toInt()
                (0 until count).map { i ->
                    EqualizerBandUi(
                        index = i,
                        centerFreqHz = (eq.getCenterFreq(i.toShort()) / 1000),
                        levelMb = eq.getBandLevel(i.toShort()).toInt(),
                        minLevelMb = minMb,
                        maxLevelMb = maxMb,
                    )
                }
            }.getOrDefault(AudioEffectsStatus.defaultPlaceholderBands())
        } else {
            AudioEffectsStatus.defaultPlaceholderBands()
        }

        val presets = if (eq != null) {
            runCatching {
                val count = eq.numberOfPresets.toInt()
                val list = (0 until count).mapNotNull { i ->
                    eq.getPresetName(i.toShort())?.takeIf { it.isNotBlank() }
                }
                if (list.isNotEmpty()) list else listOf("Flat", "Bass Boost", "Vocal", "Rock", "Electronic", "Pop")
            }.getOrDefault(listOf("Flat", "Bass Boost", "Vocal", "Rock", "Electronic", "Pop"))
        } else {
            listOf("Flat", "Bass Boost", "Vocal", "Rock", "Electronic", "Pop")
        }

        AudioEffectsBridge.updateStatus(
            AudioEffectsStatus(
                isAttached = isAttached,
                eqSupported = eqSupported,
                loudnessSupported = loudSupported,
                bassBoostSupported = bassSupported,
                virtualizerSupported = virtSupported,
                bands = bands,
                presets = presets,
                minLevelMb = bands.firstOrNull()?.minLevelMb ?: -1500,
                maxLevelMb = bands.firstOrNull()?.maxLevelMb ?: 1500,
            )
        )
    }

    private fun broadcastEffectSession(action: String, sessionId: Int) {
        runCatching {
            val intent = Intent(action).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            }
            context.sendBroadcast(intent)
        }
    }

    private fun findDevicePresetIndex(eq: Equalizer, name: String): Int {
        return runCatching {
            val count = eq.numberOfPresets.toInt()
            for (i in 0 until count) {
                if (eq.getPresetName(i.toShort()).equals(name, ignoreCase = true)) {
                    return@runCatching i
                }
            }
            -1
        }.getOrDefault(-1)
    }

    fun release() {
        releaseEffects()
        AudioEffectsBridge.updateStatus(AudioEffectsStatus(isAttached = false))
    }

    private fun releaseEffects() {
        if (systemSessionOpenedFor != C.AUDIO_SESSION_ID_UNSET) {
            broadcastEffectSession(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION, systemSessionOpenedFor)
            systemSessionOpenedFor = C.AUDIO_SESSION_ID_UNSET
        }
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        attachedSessionId = C.AUDIO_SESSION_ID_UNSET
    }

    companion object {
        fun parseBandLevels(csv: String): List<Int> {
            if (csv.isBlank()) return emptyList()
            return csv.split(",").mapNotNull { it.trim().toIntOrNull() }
        }

        fun encodeBandLevels(levels: List<Int>): String = levels.joinToString(",")

        fun presetFallbackLevels(presetName: String, bandCount: Int, minMb: Int, maxMb: Int): List<Int> {
            val ratios = when (presetName.lowercase()) {
                "bass boost", "bass" -> listOf(0.60f, 0.35f, 0.0f, 0.05f, 0.12f)
                "vocal" -> listOf(-0.15f, 0.10f, 0.45f, 0.35f, -0.05f)
                "rock" -> listOf(0.38f, 0.18f, -0.08f, 0.25f, 0.42f)
                "electronic", "dance" -> listOf(0.45f, 0.25f, -0.10f, 0.22f, 0.38f)
                "pop" -> listOf(-0.08f, 0.22f, 0.32f, 0.18f, -0.05f)
                else -> listOf(0f, 0f, 0f, 0f, 0f)
            }
            return (0 until bandCount).map { i ->
                val ratio = ratios.getOrElse(
                    (i.toFloat() / (bandCount.coerceAtLeast(2) - 1) * (ratios.lastIndex)).toInt()
                        .coerceIn(ratios.indices)
                ) { 0f }
                (ratio * maxMb).toInt().coerceIn(minMb, maxMb)
            }
        }
    }
}
