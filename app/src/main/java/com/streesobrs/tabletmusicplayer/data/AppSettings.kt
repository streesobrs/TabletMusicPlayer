package com.streesobrs.tabletmusicplayer.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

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

/** 歌词对齐方式 */
enum class LyricsAlignment(val storageValue: String, val label: String) {
    LEFT("left", "左对齐"),
    CENTER("center", "居中对齐");

    companion object {
        fun fromStorage(value: String?): LyricsAlignment =
            entries.firstOrNull { it.storageValue == value } ?: CENTER
    }
}

/** 歌词行距 */
enum class LyricsSpacing(val storageValue: String, val label: String, val factor: Float) {
    COMPACT("compact", "紧凑", 0.78f),
    NORMAL("normal", "标准", 1.0f),
    LOOSE("loose", "宽松", 1.35f);

    companion object {
        fun fromStorage(value: String?): LyricsSpacing =
            entries.firstOrNull { it.storageValue == value } ?: NORMAL
    }
}

/** 扫描时忽略短于指定秒数的音频（过滤语音备忘录、提示音等） */
enum class ScanMinDuration(val seconds: Int, val label: String, val summary: String) {
    FIVE(5, "5 秒", "默认，过滤提示音与极短片段"),
    FIFTEEN(15, "15 秒", "过滤语音备忘录与短录音"),
    THIRTY(30, "30 秒", "只保留完整歌曲，适合曲库较杂时");

    companion object {
        fun fromSeconds(seconds: Int): ScanMinDuration =
            entries.firstOrNull { it.seconds == seconds } ?: FIVE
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

    private val _restoreLastSession = MutableStateFlow(prefs.getBoolean(KEY_RESTORE_SESSION, true))
    val restoreLastSession: StateFlow<Boolean> = _restoreLastSession.asStateFlow()

    private val _fadeInOut = MutableStateFlow(prefs.getBoolean(KEY_FADE_IN_OUT, true))
    val fadeInOut: StateFlow<Boolean> = _fadeInOut.asStateFlow()

    private val _pureBlackDark = MutableStateFlow(prefs.getBoolean(KEY_PURE_BLACK, false))
    val pureBlackDark: StateFlow<Boolean> = _pureBlackDark.asStateFlow()

    private val _lyricsOffsetMs = MutableStateFlow(prefs.getInt(KEY_LYRICS_OFFSET, 0))
    val lyricsOffsetMs: StateFlow<Int> = _lyricsOffsetMs.asStateFlow()

    private val _lyricsAlignment =
        MutableStateFlow(LyricsAlignment.fromStorage(prefs.getString(KEY_LYRICS_ALIGN, null)))
    val lyricsAlignment: StateFlow<LyricsAlignment> = _lyricsAlignment.asStateFlow()

    private val _lyricsSpacing =
        MutableStateFlow(LyricsSpacing.fromStorage(prefs.getString(KEY_LYRICS_SPACING, null)))
    val lyricsSpacing: StateFlow<LyricsSpacing> = _lyricsSpacing.asStateFlow()

    private val _scanMinDuration =
        MutableStateFlow(ScanMinDuration.fromSeconds(prefs.getInt(KEY_SCAN_MIN_DURATION, 5)))
    val scanMinDuration: StateFlow<ScanMinDuration> = _scanMinDuration.asStateFlow()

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

    fun setRestoreLastSession(enabled: Boolean) {
        if (_restoreLastSession.value == enabled) return
        _restoreLastSession.value = enabled
        prefs.edit().putBoolean(KEY_RESTORE_SESSION, enabled).apply()
    }

    fun setFadeInOut(enabled: Boolean) {
        if (_fadeInOut.value == enabled) return
        _fadeInOut.value = enabled
        prefs.edit().putBoolean(KEY_FADE_IN_OUT, enabled).apply()
    }

    fun setPureBlackDark(enabled: Boolean) {
        if (_pureBlackDark.value == enabled) return
        _pureBlackDark.value = enabled
        prefs.edit().putBoolean(KEY_PURE_BLACK, enabled).apply()
    }

    fun setLyricsOffsetMs(offsetMs: Int) {
        val clamped = offsetMs.coerceIn(-10_000, 10_000)
        if (_lyricsOffsetMs.value == clamped) return
        _lyricsOffsetMs.value = clamped
        prefs.edit().putInt(KEY_LYRICS_OFFSET, clamped).apply()
    }

    fun setLyricsAlignment(alignment: LyricsAlignment) {
        if (_lyricsAlignment.value == alignment) return
        _lyricsAlignment.value = alignment
        prefs.edit().putString(KEY_LYRICS_ALIGN, alignment.storageValue).apply()
    }

    fun setLyricsSpacing(spacing: LyricsSpacing) {
        if (_lyricsSpacing.value == spacing) return
        _lyricsSpacing.value = spacing
        prefs.edit().putString(KEY_LYRICS_SPACING, spacing.storageValue).apply()
    }

    fun setScanMinDuration(duration: ScanMinDuration) {
        if (_scanMinDuration.value == duration) return
        _scanMinDuration.value = duration
        prefs.edit().putInt(KEY_SCAN_MIN_DURATION, duration.seconds).apply()
    }

    /** 导出设置为 JSON，用于数据备份 */
    fun exportSettings(): JSONObject = JSONObject().apply {
        put("themeMode", _themeMode.value.storageValue)
        put("dynamicColor", _dynamicColor.value)
        put("lyricsTextSize", _lyricsTextSize.value.storageValue)
        put("songSortOrder", _songSortOrder.value.storageValue)
        put("restoreLastSession", _restoreLastSession.value)
        put("fadeInOut", _fadeInOut.value)
        put("pureBlackDark", _pureBlackDark.value)
        put("lyricsOffsetMs", _lyricsOffsetMs.value)
        put("lyricsAlignment", _lyricsAlignment.value.storageValue)
        put("lyricsSpacing", _lyricsSpacing.value.storageValue)
        put("scanMinDurationSeconds", _scanMinDuration.value.seconds)
    }

    /** 从备份 JSON 恢复设置（缺失的字段保持当前值） */
    fun importSettings(obj: JSONObject) {
        val editor = prefs.edit()
        if (obj.has("themeMode")) editor.putString(KEY_THEME_MODE, obj.optString("themeMode", _themeMode.value.storageValue))
        if (obj.has("dynamicColor")) editor.putBoolean(KEY_DYNAMIC_COLOR, obj.optBoolean("dynamicColor", _dynamicColor.value))
        if (obj.has("lyricsTextSize")) editor.putString(KEY_LYRICS_SIZE, obj.optString("lyricsTextSize", _lyricsTextSize.value.storageValue))
        if (obj.has("songSortOrder")) editor.putString(KEY_SONG_SORT, obj.optString("songSortOrder", _songSortOrder.value.storageValue))
        if (obj.has("restoreLastSession")) editor.putBoolean(KEY_RESTORE_SESSION, obj.optBoolean("restoreLastSession", _restoreLastSession.value))
        if (obj.has("fadeInOut")) editor.putBoolean(KEY_FADE_IN_OUT, obj.optBoolean("fadeInOut", _fadeInOut.value))
        if (obj.has("pureBlackDark")) editor.putBoolean(KEY_PURE_BLACK, obj.optBoolean("pureBlackDark", _pureBlackDark.value))
        if (obj.has("lyricsOffsetMs")) editor.putInt(KEY_LYRICS_OFFSET, obj.optInt("lyricsOffsetMs", _lyricsOffsetMs.value))
        if (obj.has("lyricsAlignment")) editor.putString(KEY_LYRICS_ALIGN, obj.optString("lyricsAlignment", _lyricsAlignment.value.storageValue))
        if (obj.has("lyricsSpacing")) editor.putString(KEY_LYRICS_SPACING, obj.optString("lyricsSpacing", _lyricsSpacing.value.storageValue))
        if (obj.has("scanMinDurationSeconds")) editor.putInt(KEY_SCAN_MIN_DURATION, obj.optInt("scanMinDurationSeconds", _scanMinDuration.value.seconds))
        editor.apply()
        reload()
    }

    /** 从 SharedPreferences 重新加载全部设置（数据恢复后调用） */
    fun reload() {
        _themeMode.value = ThemeMode.fromStorage(prefs.getString(KEY_THEME_MODE, null))
        _dynamicColor.value = prefs.getBoolean(KEY_DYNAMIC_COLOR, false)
        _lyricsTextSize.value = LyricsTextSize.fromStorage(prefs.getString(KEY_LYRICS_SIZE, null))
        _songSortOrder.value = SongSortOrder.fromStorage(prefs.getString(KEY_SONG_SORT, null))
        _restoreLastSession.value = prefs.getBoolean(KEY_RESTORE_SESSION, true)
        _fadeInOut.value = prefs.getBoolean(KEY_FADE_IN_OUT, true)
        _pureBlackDark.value = prefs.getBoolean(KEY_PURE_BLACK, false)
        _lyricsOffsetMs.value = prefs.getInt(KEY_LYRICS_OFFSET, 0)
        _lyricsAlignment.value = LyricsAlignment.fromStorage(prefs.getString(KEY_LYRICS_ALIGN, null))
        _lyricsSpacing.value = LyricsSpacing.fromStorage(prefs.getString(KEY_LYRICS_SPACING, null))
        _scanMinDuration.value = ScanMinDuration.fromSeconds(prefs.getInt(KEY_SCAN_MIN_DURATION, 5))
    }

    companion object {
        private const val PREFS_NAME = "app_settings"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_LYRICS_SIZE = "lyrics_text_size"
        private const val KEY_SONG_SORT = "song_sort_order"
        private const val KEY_RESTORE_SESSION = "restore_last_session"
        private const val KEY_FADE_IN_OUT = "fade_in_out"
        private const val KEY_PURE_BLACK = "pure_black_dark"
        private const val KEY_LYRICS_OFFSET = "lyrics_offset_ms"
        private const val KEY_LYRICS_ALIGN = "lyrics_alignment"
        private const val KEY_LYRICS_SPACING = "lyrics_spacing"
        private const val KEY_SCAN_MIN_DURATION = "scan_min_duration_seconds"
    }
}
