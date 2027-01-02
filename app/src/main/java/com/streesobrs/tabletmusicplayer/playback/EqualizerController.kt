package com.streesobrs.tabletmusicplayer.playback

import android.content.Context
import android.media.audiofx.Equalizer
import android.os.Bundle

/**
 * 基于系统 android.media.audiofx.Equalizer 的均衡器控制器，
 * 运行在 PlaybackService 内并绑定到 ExoPlayer 的 audio session。
 * 设备不支持音效时自动降级为 supported=false，不影响正常播放。
 */
class EqualizerController(
    private val context: Context,
    private val onStateChanged: (Bundle) -> Unit,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private var equalizer: Equalizer? = null
    private var boundSessionId = NO_SESSION_ID

    private var supported = false
    private var enabled = prefs.getBoolean(KEY_ENABLED, false)
    private var preset = prefs.getInt(KEY_PRESET, -1)
    private var minLevel = -1_500
    private var maxLevel = 1_500
    private var presetNames: List<String> = emptyList()
    private var centerFreqs: List<Int> = emptyList()
    private var bandLevels: List<Int> = emptyList()

    fun bind(audioSessionId: Int) {
        if (audioSessionId == NO_SESSION_ID || audioSessionId == boundSessionId) return
        boundSessionId = audioSessionId
        equalizer?.release()
        equalizer = null

        val eq = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        if (eq == null) {
            supported = false
            emitState()
            return
        }
        supported = true
        equalizer = eq

        val range = eq.bandLevelRange
        minLevel = range[0].toInt()
        maxLevel = range[1].toInt()
        val bandCount = eq.numberOfBands.toInt()
        presetNames = (0 until eq.numberOfPresets.toInt()).map { eq.getPresetName(it.toShort()) }
        centerFreqs = (0 until bandCount).map { (eq.getCenterFreq(it.toShort()) / 1000).toInt() }

        val savedLevels = prefs.getString(KEY_BAND_LEVELS, null)
            ?.split(',')?.mapNotNull { it.trim().toIntOrNull() } ?: emptyList()
        if (preset in presetNames.indices) {
            runCatching { eq.usePreset(preset.toShort()) }
        } else if (savedLevels.size == bandCount) {
            savedLevels.forEachIndexed { band, level ->
                runCatching { eq.setBandLevel(band.toShort(), level.coerceIn(minLevel, maxLevel).toShort()) }
            }
        }
        runCatching { eq.enabled = enabled }
        bandLevels = (0 until bandCount).map { runCatching { eq.getBandLevel(it.toShort()).toInt() }.getOrDefault(0) }
        emitState()
    }

    fun applyPreset(newPreset: Int) {
        val eq = equalizer ?: return
        if (newPreset !in presetNames.indices) return
        if (runCatching { eq.usePreset(newPreset.toShort()) }.isFailure) return
        preset = newPreset
        bandLevels = centerFreqs.indices.map { runCatching { eq.getBandLevel(it.toShort()).toInt() }.getOrDefault(0) }
        persist()
        emitState()
    }

    fun setBandLevel(band: Int, level: Int) {
        val eq = equalizer ?: return
        if (band !in centerFreqs.indices) return
        val clamped = level.coerceIn(minLevel, maxLevel)
        if (runCatching { eq.setBandLevel(band.toShort(), clamped.toShort()) }.isFailure) return
        preset = -1 // 手动调整后为自定义预设
        bandLevels = bandLevels.toMutableList().also { it[band] = clamped }
        persist()
        emitState()
    }

    fun setEnabled(newEnabled: Boolean) {
        val eq = equalizer ?: return
        if (runCatching { eq.enabled = newEnabled }.isFailure) return
        enabled = newEnabled
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        emitState()
    }

    fun extras(): Bundle = Bundle().apply {
        putBoolean(EqualizerState.EXTRA_SUPPORTED, supported)
        putBoolean(EqualizerState.EXTRA_ENABLED, enabled)
        putInt(EqualizerState.EXTRA_PRESET, preset)
        putStringArray(EqualizerState.EXTRA_PRESET_NAMES, presetNames.toTypedArray())
        putIntArray(EqualizerState.EXTRA_BAND_LEVELS, bandLevels.toIntArray())
        putInt(EqualizerState.EXTRA_MIN_LEVEL, minLevel)
        putInt(EqualizerState.EXTRA_MAX_LEVEL, maxLevel)
        putIntArray(EqualizerState.EXTRA_CENTER_FREQS, centerFreqs.toIntArray())
    }

    fun release() {
        equalizer?.release()
        equalizer = null
        boundSessionId = NO_SESSION_ID
    }

    private fun persist() {
        prefs.edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putInt(KEY_PRESET, preset)
            .putString(KEY_BAND_LEVELS, bandLevels.joinToString(","))
            .apply()
    }

    private fun emitState() = onStateChanged(extras())

    companion object {
        private const val NO_SESSION_ID = -1
        private const val PREFS_NAME = "equalizer_prefs"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_PRESET = "preset"
        private const val KEY_BAND_LEVELS = "band_levels"
    }
}
