package com.streesobrs.tabletmusicplayer.playback

/**
 * 定时关闭的纯状态模型（不依赖 Android 时钟，便于单元测试）。
 * @param durationMs 定时总时长；「播完当前歌曲」模式为 0
 * @param endAtRealtimeMs 到期时的 SystemClock.elapsedRealtime() 时间戳
 * @param untilEndOfSong 为 true 时在当前歌曲播完自动切歌前暂停
 */
data class SleepTimer(
    val durationMs: Long,
    val endAtRealtimeMs: Long,
    val untilEndOfSong: Boolean = false,
) {
    fun remainingMs(nowRealtimeMs: Long): Long =
        if (untilEndOfSong) Long.MAX_VALUE else (endAtRealtimeMs - nowRealtimeMs).coerceAtLeast(0L)

    fun isExpired(nowRealtimeMs: Long): Boolean =
        !untilEndOfSong && nowRealtimeMs >= endAtRealtimeMs

    /** 供界面显示的剩余时间（整秒向上取整，避免刚启动就显示 14:59） */
    fun displayRemainingMs(nowRealtimeMs: Long): Long =
        if (untilEndOfSong) Long.MAX_VALUE else ((remainingMs(nowRealtimeMs) + 999L) / 1000L) * 1000L

    companion object {
        fun forDuration(minutes: Long, nowRealtimeMs: Long): SleepTimer =
            SleepTimer(durationMs = minutes * 60_000L, endAtRealtimeMs = nowRealtimeMs + minutes * 60_000L)

        fun untilEndOfSong(): SleepTimer =
            SleepTimer(durationMs = 0L, endAtRealtimeMs = 0L, untilEndOfSong = true)
    }
}
