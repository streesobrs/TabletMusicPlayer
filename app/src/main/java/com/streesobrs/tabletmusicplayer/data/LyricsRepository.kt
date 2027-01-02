package com.streesobrs.tabletmusicplayer.data

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import com.streesobrs.tabletmusicplayer.data.model.Music
import com.streesobrs.tabletmusicplayer.util.EmbeddedLyricsReader
import com.streesobrs.tabletmusicplayer.util.LrcParser
import com.streesobrs.tabletmusicplayer.util.Lyrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * 歌词仓库：按优先级读取 用户关联的 .lrc → 音频内嵌歌词 → 同目录同名 .lrc。
 * 所有读取都基于 content Uri，不依赖 MediaStore.DATA 路径，兼容 Android 10+ 分区存储。
 */
class LyricsRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val cache = HashMap<Long, Lyrics?>()
    private val lock = Any()
    private val _customLrcVersion = MutableStateFlow(0L)
    val customLrcVersion: StateFlow<Long> = _customLrcVersion.asStateFlow()

    /** 用户通过系统文件选择器为某首歌关联的 .lrc 文件 */
    fun hasCustomLrc(songId: Long): Boolean = customLrcUri(songId) != null

    /** 关联用户选择的 .lrc 文件，并持久化读取权限 */
    fun registerCustomLrc(songId: Long, uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        val map = readCustomMap().apply { put(songId.toString(), uri.toString()) }
        prefs.edit().putString(KEY_CUSTOM_LRC, JSONObject(map).toString()).apply()
        invalidate(songId)
        _customLrcVersion.value += 1L
    }

    fun clearCustomLrc(songId: Long) {
        val map = readCustomMap().apply { remove(songId.toString()) }
        prefs.edit().putString(KEY_CUSTOM_LRC, JSONObject(map).toString()).apply()
        invalidate(songId)
        _customLrcVersion.value += 1L
    }

    fun invalidate(songId: Long) {
        synchronized(lock) { cache.remove(songId) }
    }

    /** 加载歌词；找不到时返回 null。宜在 IO 线程调用。 */
    suspend fun load(song: Music): Lyrics? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            if (cache.containsKey(song.id)) return@withContext cache[song.id]
        }
        val lyrics = customLrcUri(song.id)?.let { readUri(it) }
            ?: readEmbedded(song)
            ?: findSiblingLrc(song)?.let { readUri(it) }
        synchronized(lock) { cache[song.id] = lyrics }
        lyrics
    }

    private fun customLrcUri(songId: Long): Uri? =
        readCustomMap()[songId.toString()]?.let { runCatching { Uri.parse(it) }.getOrNull() }

    private fun readCustomMap(): MutableMap<String, String> {
        val raw = prefs.getString(KEY_CUSTOM_LRC, null) ?: return mutableMapOf()
        return runCatching {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            obj.keys().forEach { key -> map[key] = obj.getString(key) }
            map
        }.getOrDefault(mutableMapOf())
    }

    private fun readUri(uri: Uri): Lyrics? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val raw = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            LrcParser.parse(raw).takeUnless { it.isEmpty }
        }
    }.getOrNull()

    private fun readEmbedded(song: Music): Lyrics? = runCatching {
        context.contentResolver.openInputStream(Uri.parse(song.uri))?.use { input ->
            EmbeddedLyricsReader.read(input)?.let { raw ->
                LrcParser.parse(raw).takeUnless { it.isEmpty }
            }
        }
    }.getOrNull()

    /**
     * 尽力查找与音频同目录、同主名的 .lrc 文件。
     * Android 11+ 对其它应用创建的非媒体文件可见性有限，查不到时静默忽略。
     */
    private fun findSiblingLrc(song: Music): Uri? = runCatching {
        val audioCursor = context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Audio.Media.DISPLAY_NAME, MediaStore.Audio.Media.RELATIVE_PATH),
            "${MediaStore.Audio.Media._ID} = ?",
            arrayOf(song.id.toString()),
            null,
        )
        val (displayName, relativePath) = audioCursor?.use { c ->
            if (c.moveToFirst()) c.getString(0) to c.getString(1) else null
        } ?: return@runCatching null
        val baseName = displayName.substringBeforeLast('.', displayName)
        if (baseName.isBlank()) return@runCatching null

        val selection = buildString {
            append("${MediaStore.Files.FileColumns.DISPLAY_NAME} = ?")
            if (!relativePath.isNullOrBlank()) {
                append(" AND ${MediaStore.Files.FileColumns.RELATIVE_PATH} = ?")
            }
        }
        val args = if (relativePath.isNullOrBlank()) {
            arrayOf("$baseName.lrc")
        } else {
            arrayOf("$baseName.lrc", relativePath)
        }
        val cursor: Cursor? = context.contentResolver.query(
            MediaStore.Files.getContentUri("external"),
            arrayOf(MediaStore.Files.FileColumns._ID),
            selection,
            args,
            null,
        )
        cursor?.use { c ->
            if (c.moveToFirst()) {
                ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), c.getLong(0))
            } else null
        }
    }.getOrNull()

    companion object {
        private const val PREFS_NAME = "lyrics_prefs"
        private const val KEY_CUSTOM_LRC = "custom_lrc"
    }
}
