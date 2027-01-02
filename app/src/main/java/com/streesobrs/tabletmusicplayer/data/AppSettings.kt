package com.streesobrs.tabletmusicplayer.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 应用主题模式：跟随系统 / 始终浅色 / 始终深色 */
enum class ThemeMode(
    val storageValue: String,
    val label: String,
    val summary: String,
) {
    SYSTEM("system", "跟随系统", "跟随设备深浅色自动切换"),
    LIGHT("light", "浅色", "始终使用浅色界面"),
    DARK("dark", "深色", "始终使用深色界面");

    companion object {
        fun fromStorage(value: String?): ThemeMode =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}

/** 歌曲列表排序方式（持久化到本地设置） */
enum class SongSortOrder(
    val storageValue: String,
    val label: String,
) {
    TITLE("title", "按标题"),
    ARTIST("artist", "按歌手"),
    ALBUM("album", "按专辑"),
    DURATION("duration", "按时长"),
    DATE_ADDED("date_added", "按添加时间");

    companion object {
        fun fromStorage(value: String?): SongSortOrder =
            entries.firstOrNull { it.storageValue == value } ?: TITLE
    }
}

/** 歌词字号档位 */
enum class LyricsTextSize(
    val storageValue: String,
    val label: String,
    val scale: Float,
) {
    SMALL("small", "小", 0.88f),
    MEDIUM("medium", "标准", 1.0f),
    LARGE("large", "大", 1.18f);

    companion object {
        fun fromStorage(value: String?): LyricsTextSize =
            entries.firstOrNull { it.storageValue == value } ?: MEDIUM
    }
}

/**
 * 全局界面偏好设置：主题模式、动态取色、歌词字号。
 * 使用 SharedPreferences 持久化，并通过 StateFlow 通知界面即时刷新。
 */
class AppSettings(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(ThemeMode.fromStorage(prefs.getString(KEY_THEME_MODE, null)))
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _dynamicColor = MutableStateFlow(prefs.getBoolean(KEY_DYNAMIC_COLOR, false))
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    private val _lyricsTextSize =
        MutableStateFlow(LyricsTextSize.fromStorage(prefs.getString(KEY_LYRICS_SIZE, null)))
    val lyricsTextSize: StateFlow<LyricsTextSize> = _lyricsTextSize.asStateFlow()

    private val _songSortOrder =
        MutableStateFlow(SongSortOrder.fromStorage(prefs.getString(KEY_SONG_SORT, null)))
    val songSortOrder: StateFlow<SongSortOrder> = _songSortOrder.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        if (_themeMode.value == mode) return
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME_MODE, mode.storageValue).apply()
    }

    fun setDynamicColor(enabled: Boolean) {
        if (_dynamicColor.value == enabled) return
        _dynamicColor.value = enabled
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
    }

    fun setLyricsTextSize(size: LyricsTextSize) {
        if (_lyricsTextSize.value == size) return
        _lyricsTextSize.value = size
        prefs.edit().putString(KEY_LYRICS_SIZE, size.storageValue).apply()
    }

    fun setSongSortOrder(order: SongSortOrder) {
        if (_songSortOrder.value == order) return
        _songSortOrder.value = order
        prefs.edit().putString(KEY_SONG_SORT, order.storageValue).apply()
    }

    companion object {
        private const val PREFS_NAME = "app_settings"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_LYRICS_SIZE = "lyrics_text_size"
        private const val KEY_SONG_SORT = "song_sort_order"
    }
}
