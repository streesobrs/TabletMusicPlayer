package com.streesobrs.tabletmusicplayer.data

/** 单首歌曲的累计播放数据（用于歌曲详情与未来的年度/月度总结） */
data class SongPlayStats(
    val songId: Long,
    val playCount: Int = 0,
    val listenedMs: Long = 0L,
    val firstPlayedAt: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val completedCount: Int = 0,
)

/** 单日收听数据：保留按歌曲细分的时长与次数，便于年度总结按任意时间段聚合 */
data class DailyPlayStats(
    val date: String,
    val listenedMs: Long = 0L,
    val playCount: Int = 0,
    val completedCount: Int = 0,
    val songMs: Map<Long, Long> = emptyMap(),
    val songPlays: Map<Long, Int> = emptyMap(),
)

/** 对外发布的只读快照 */
data class PlayStatsSnapshot(
    val songs: Map<Long, SongPlayStats> = emptyMap(),
    val days: Map<String, DailyPlayStats> = emptyMap(),
)

/** 某个时间段内单曲的统计 */
data class PeriodSongStats(
    val songId: Long,
    val listenedMs: Long,
    val playCount: Int,
)

/** 某个时间段（某一年或全部时间）的听歌总结 */
data class PeriodSummary(
    val listenedMs: Long = 0L,
    val playCount: Int = 0,
    val completedCount: Int = 0,
    val activeDays: Int = 0,
    val songCount: Int = 0,
    val topSongs: List<PeriodSongStats> = emptyList(),
)

/**
 * 听歌数据的内存聚合状态，纯 Kotlin 实现便于单元测试。
 * 所有写操作由 PlayStatsRepository 在锁内调用。
 */
class PlayStatsStore {

    private val songs = HashMap<Long, SongPlayStats>()
    private val days = HashMap<String, DailyPlayStats>()

    fun load(snapshot: PlayStatsSnapshot) {
        songs.clear()
        songs.putAll(snapshot.songs)
        days.clear()
        days.putAll(snapshot.days)
    }

    fun snapshot(): PlayStatsSnapshot = PlayStatsSnapshot(
        songs = HashMap(songs),
        days = HashMap(days),
    )

    fun recordPlay(songId: Long, timestamp: Long, date: String) {
        val prev = songs[songId] ?: SongPlayStats(songId)
        songs[songId] = prev.copy(
            playCount = prev.playCount + 1,
            firstPlayedAt = if (prev.firstPlayedAt == 0L) timestamp else prev.firstPlayedAt,
            lastPlayedAt = maxOf(prev.lastPlayedAt, timestamp),
        )
        val day = days[date] ?: DailyPlayStats(date)
        days[date] = day.copy(
            playCount = day.playCount + 1,
            songPlays = day.songPlays + (songId to ((day.songPlays[songId] ?: 0) + 1)),
        )
    }

    fun addListening(songId: Long, deltaMs: Long, timestamp: Long, date: String) {
        if (deltaMs <= 0L) return
        val prev = songs[songId] ?: SongPlayStats(songId)
        songs[songId] = prev.copy(
            listenedMs = prev.listenedMs + deltaMs,
            firstPlayedAt = if (prev.firstPlayedAt == 0L) timestamp else prev.firstPlayedAt,
            lastPlayedAt = maxOf(prev.lastPlayedAt, timestamp),
        )
        val day = days[date] ?: DailyPlayStats(date)
        days[date] = day.copy(
            listenedMs = day.listenedMs + deltaMs,
            songMs = day.songMs + (songId to ((day.songMs[songId] ?: 0L) + deltaMs)),
        )
    }

    fun markCompleted(songId: Long, date: String) {
        val prev = songs[songId] ?: SongPlayStats(songId)
        songs[songId] = prev.copy(completedCount = prev.completedCount + 1)
        val day = days[date] ?: DailyPlayStats(date)
        days[date] = day.copy(completedCount = day.completedCount + 1)
    }
}

/** 汇总某一年（year 为 null 时汇总全部时间）的听歌数据 */
fun PlayStatsSnapshot.summarize(year: Int?): PeriodSummary {
    if (year == null) {
        val songValues = songs.values
        val top = songValues
            .map { PeriodSongStats(it.songId, it.listenedMs, it.playCount) }
            .sortedWith(
                compareByDescending<PeriodSongStats> { it.listenedMs }
                    .thenByDescending { it.playCount }
                    .thenBy { it.songId }
            )
        return PeriodSummary(
            listenedMs = songValues.sumOf { it.listenedMs },
            playCount = songValues.sumOf { it.playCount },
            completedCount = songValues.sumOf { it.completedCount },
            activeDays = days.values.count { it.listenedMs > 0L || it.playCount > 0 },
            songCount = songValues.count { it.playCount > 0 || it.listenedMs > 0L },
            topSongs = top,
        )
    }

    val prefix = "$year-"
    val yearDays = days.values.filter { it.date.startsWith(prefix) }
    val songMs = HashMap<Long, Long>()
    val songPlays = HashMap<Long, Int>()
    var totalMs = 0L
    var totalPlays = 0
    var completed = 0
    yearDays.forEach { day ->
        totalMs += day.listenedMs
        totalPlays += day.playCount
        completed += day.completedCount
        day.songMs.forEach { (id, ms) -> songMs[id] = (songMs[id] ?: 0L) + ms }
        day.songPlays.forEach { (id, count) -> songPlays[id] = (songPlays[id] ?: 0) + count }
    }
    val ids = songMs.keys + songPlays.keys
    val top = ids.map { id ->
        PeriodSongStats(id, songMs[id] ?: 0L, songPlays[id] ?: 0)
    }.sortedWith(
        compareByDescending<PeriodSongStats> { it.listenedMs }
            .thenByDescending { it.playCount }
            .thenBy { it.songId }
    )
    return PeriodSummary(
        listenedMs = totalMs,
        playCount = totalPlays,
        completedCount = completed,
        activeDays = yearDays.count { it.listenedMs > 0L || it.playCount > 0 },
        songCount = ids.size,
        topSongs = top,
    )
}

/** 某一天的收听数据，没有记录时返回空数据 */
fun PlayStatsSnapshot.dayStats(date: String): DailyPlayStats = days[date] ?: DailyPlayStats(date)

/** 已有记录的年份，按从新到旧排序 */
fun PlayStatsSnapshot.availableYears(): List<Int> =
    days.keys.mapNotNull { it.substringBefore('-').toIntOrNull() }.distinct().sortedDescending()

/** 把毫秒时长格式化为“X 小时 Y 分钟”这类易读文本 */
fun formatListeningDuration(ms: Long): String {
    if (ms <= 0L) return "0 分钟"
    val totalSeconds = ms / 1000
    if (totalSeconds < 60L) return "${totalSeconds} 秒"
    val totalMinutes = totalSeconds / 60
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0L && minutes > 0L -> "${hours} 小时 ${minutes} 分钟"
        hours > 0L -> "${hours} 小时"
        else -> "${minutes} 分钟"
    }
}
