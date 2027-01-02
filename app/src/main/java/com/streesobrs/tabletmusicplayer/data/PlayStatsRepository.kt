package com.streesobrs.tabletmusicplayer.data

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.Executors

/**
 * 听歌数据仓库：记录每首歌的播放次数、累计收听时长、完成次数以及按天汇总的历史数据。
 * 数据保存在应用内部文件 play_stats.json 中，写入做了节流，避免频繁 IO。
 */
class PlayStatsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val file = File(appContext.filesDir, FILE_NAME)
    private val scope = CoroutineScope(
        SupervisorJob() + Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    )
    private val lock = Any()
    private val store = PlayStatsStore()

    private val _stats = MutableStateFlow(PlayStatsSnapshot())
    val stats: StateFlow<PlayStatsSnapshot> = _stats.asStateFlow()

    private var dirty = false
    private var lastFlushAt = 0L

    init {
        val loaded = runCatching { readFromFile() }.getOrNull()
        if (loaded != null) store.load(loaded)
        _stats.value = store.snapshot()
    }

    /** 一首歌开始播放（每次真正开始播放计一次） */
    fun recordPlayStart(songId: Long, timestamp: Long = System.currentTimeMillis()) {
        if (songId <= 0L) return
        val date = dayKey(timestamp)
        synchronized(lock) {
            store.recordPlay(songId, timestamp, date)
            dirty = true
            publishLocked()
        }
        maybeFlush()
    }

    /** 累加实际收听时长（毫秒） */
    fun addListening(songId: Long, deltaMs: Long, timestamp: Long = System.currentTimeMillis()) {
        if (songId <= 0L || deltaMs <= 0L) return
        val date = dayKey(timestamp)
        synchronized(lock) {
            store.addListening(songId, deltaMs, timestamp, date)
            dirty = true
            publishLocked()
        }
        maybeFlush()
    }

    /** 歌曲播放到接近结尾时记为完成一次 */
    fun recordCompleted(songId: Long, timestamp: Long = System.currentTimeMillis()) {
        if (songId <= 0L) return
        val date = dayKey(timestamp)
        synchronized(lock) {
            store.markCompleted(songId, date)
            dirty = true
            publishLocked()
        }
        maybeFlush()
    }

    /** 立即把待写入的数据落盘（用于暂停、切歌、服务销毁等时机） */
    fun flush() {
        maybeFlush(force = true)
    }

    /** 导出统计数据为 JSON（用于数据备份） */
    fun exportState(): JSONObject = synchronized(lock) { storeToJsonLocked() }

    /** 从备份 JSON 恢复全部听歌数据 */
    fun importState(obj: JSONObject) {
        val snapshot = parseSnapshot(obj)
        synchronized(lock) {
            store.load(snapshot)
            dirty = true
            publishLocked()
        }
        flush()
    }

    private fun publishLocked() {
        _stats.value = store.snapshot()
    }

    private fun maybeFlush(force: Boolean = false) {
        val elapsed = SystemClock.elapsedRealtime()
        synchronized(lock) {
            if (!dirty) return
            if (!force && elapsed - lastFlushAt < FLUSH_INTERVAL_MS) return
            lastFlushAt = elapsed
            dirty = false
        }
        scope.launch {
            val json = synchronized(lock) { serializeLocked() }
            runCatching {
                val tmp = File(file.parentFile, "$FILE_NAME.tmp")
                tmp.writeText(json)
                if (!tmp.renameTo(file)) {
                    file.writeText(json)
                    tmp.delete()
                }
            }
        }
    }

    private fun serializeLocked(): String = storeToJsonLocked().toString()

    private fun storeToJsonLocked(): JSONObject {
        val snapshot = store.snapshot()
        val root = JSONObject()
        root.put("version", 1)
        val songsObj = JSONObject()
        snapshot.songs.values.forEach { stat ->
            songsObj.put(
                stat.songId.toString(),
                JSONObject().apply {
                    put("playCount", stat.playCount)
                    put("listenedMs", stat.listenedMs)
                    put("firstPlayedAt", stat.firstPlayedAt)
                    put("lastPlayedAt", stat.lastPlayedAt)
                    put("completedCount", stat.completedCount)
                },
            )
        }
        root.put("songs", songsObj)

        val daysObj = JSONObject()
        snapshot.days.values.forEach { day ->
            val songMsObj = JSONObject()
            day.songMs.forEach { (id, ms) -> songMsObj.put(id.toString(), ms) }
            val songPlaysObj = JSONObject()
            day.songPlays.forEach { (id, count) -> songPlaysObj.put(id.toString(), count) }
            daysObj.put(
                day.date,
                JSONObject().apply {
                    put("listenedMs", day.listenedMs)
                    put("playCount", day.playCount)
                    put("completedCount", day.completedCount)
                    put("songMs", songMsObj)
                    put("songPlays", songPlaysObj)
                },
            )
        }
        root.put("days", daysObj)
        return root
    }

    private fun readFromFile(): PlayStatsSnapshot? {
        if (!file.exists()) return null
        val raw = file.readText()
        if (raw.isBlank()) return null
        return parseSnapshot(JSONObject(raw))
    }

    private fun parseSnapshot(root: JSONObject): PlayStatsSnapshot {
        val songs = HashMap<Long, SongPlayStats>()
        root.optJSONObject("songs")?.let { obj ->
            obj.keys().forEach { key ->
                val id = key.toLongOrNull() ?: return@forEach
                val o = obj.optJSONObject(key) ?: return@forEach
                songs[id] = SongPlayStats(
                    songId = id,
                    playCount = o.optInt("playCount", 0),
                    listenedMs = o.optLong("listenedMs", 0L),
                    firstPlayedAt = o.optLong("firstPlayedAt", 0L),
                    lastPlayedAt = o.optLong("lastPlayedAt", 0L),
                    completedCount = o.optInt("completedCount", 0),
                )
            }
        }

        val days = HashMap<String, DailyPlayStats>()
        root.optJSONObject("days")?.let { obj ->
            obj.keys().forEach { date ->
                val o = obj.optJSONObject(date) ?: return@forEach
                val songMs = HashMap<Long, Long>()
                o.optJSONObject("songMs")?.let { m ->
                    m.keys().forEach { k ->
                        val id = k.toLongOrNull() ?: return@forEach
                        songMs[id] = m.optLong(k, 0L)
                    }
                }
                val songPlays = HashMap<Long, Int>()
                o.optJSONObject("songPlays")?.let { m ->
                    m.keys().forEach { k ->
                        val id = k.toLongOrNull() ?: return@forEach
                        songPlays[id] = m.optInt(k, 0)
                    }
                }
                days[date] = DailyPlayStats(
                    date = date,
                    listenedMs = o.optLong("listenedMs", 0L),
                    playCount = o.optInt("playCount", 0),
                    completedCount = o.optInt("completedCount", 0),
                    songMs = songMs,
                    songPlays = songPlays,
                )
            }
        }
        return PlayStatsSnapshot(songs, days)
    }

    private fun dayKey(timestamp: Long): String =
        Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate().toString()

    companion object {
        private const val FILE_NAME = "play_stats.json"
        private const val FLUSH_INTERVAL_MS = 8_000L
    }
}
