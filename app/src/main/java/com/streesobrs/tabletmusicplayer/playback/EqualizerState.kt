package com.streesobrs.tabletmusicplayer.playback

import android.os.Bundle

/** 均衡器的界面状态，由播放服务通过 MediaSession extras 推送 */
data class EqualizerState(
    val supported: Boolean = false,
    val enabled: Boolean = false,
    val preset: Int = -1,
    val presetNames: List<String> = emptyList(),
    val bandLevels: List<Int> = emptyList(),
    val minLevel: Int = -1_500,
    val maxLevel: Int = 1_500,
    val centerFreqs: List<Int> = emptyList(),
) {
    companion object {
        const val EXTRA_SUPPORTED = "eq_supported"
        const val EXTRA_ENABLED = "eq_enabled"
        const val EXTRA_PRESET = "eq_preset"
        const val EXTRA_PRESET_NAMES = "eq_preset_names"
        const val EXTRA_BAND_LEVELS = "eq_band_levels"
        const val EXTRA_MIN_LEVEL = "eq_min_level"
        const val EXTRA_MAX_LEVEL = "eq_max_level"
        const val EXTRA_CENTER_FREQS = "eq_center_freqs"

        const val CMD_SET_PRESET = "eq_set_preset"
        const val CMD_SET_BAND = "eq_set_band"
        const val CMD_SET_ENABLED = "eq_set_enabled"

        const val ARG_PRESET = "preset"
        const val ARG_BAND = "band"
        const val ARG_LEVEL = "level"
        const val ARG_ENABLED = "enabled"

        fun fromBundle(extras: Bundle?): EqualizerState {
            if (extras == null || !extras.containsKey(EXTRA_SUPPORTED)) return EqualizerState()
            return EqualizerState(
                supported = extras.getBoolean(EXTRA_SUPPORTED, false),
                enabled = extras.getBoolean(EXTRA_ENABLED, false),
                preset = extras.getInt(EXTRA_PRESET, -1),
                presetNames = extras.getStringArray(EXTRA_PRESET_NAMES)?.toList() ?: emptyList(),
                bandLevels = extras.getIntArray(EXTRA_BAND_LEVELS)?.toList() ?: emptyList(),
                minLevel = extras.getInt(EXTRA_MIN_LEVEL, -1_500),
                maxLevel = extras.getInt(EXTRA_MAX_LEVEL, 1_500),
                centerFreqs = extras.getIntArray(EXTRA_CENTER_FREQS)?.toList() ?: emptyList(),
            )
        }
    }
}
