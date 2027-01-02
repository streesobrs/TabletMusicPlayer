package com.streesobrs.tabletmusicplayer.util

/** M3U 文件中的一条歌曲记录 */
data class M3uEntry(
    val title: String? = null,
    val artist: String? = null,
    val durationMs: Long = 0L,
    val location: String = "",
)

/** M3U 文件中的一个歌单分组（用 #PLAYLIST: 标记） */
data class M3uPlaylist(
    val name: String,
    val entries: List<M3uEntry>,
)

/**
 * 简易 M3U8 / M3U 歌单解析与生成，支持多歌单分组（#PLAYLIST:名称）。
 * 同时兼容普通单歌单 M3U：没有 #PLAYLIST 时全部归入“导入的歌单”。
 */
object M3uPlaylistParser {

    private const val DEFAULT_PLAYLIST_NAME = "导入的歌单"

    fun parse(raw: String): List<M3uPlaylist> {
        val result = mutableListOf<M3uPlaylist>()
        var currentName = DEFAULT_PLAYLIST_NAME
        var currentEntries = mutableListOf<M3uEntry>()
        var pending: M3uEntry? = null

        fun flush() {
            if (currentEntries.isNotEmpty()) {
                result += M3uPlaylist(currentName, currentEntries)
            }
            currentEntries = mutableListOf()
            pending = null
        }

        raw.replace("\uFEFF", "").replace("\r\n", "\n").replace('\r', '\n')
            .split('\n')
            .forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) return@forEach
                when {
                    trimmed.startsWith("#EXTM3U", ignoreCase = true) -> Unit
                    trimmed.startsWith("#PLAYLIST:", ignoreCase = true) -> {
                        flush()
                        currentName = trimmed.substringAfter(':').trim().ifBlank { DEFAULT_PLAYLIST_NAME }
                    }
                    trimmed.startsWith("#EXTINF:", ignoreCase = true) -> {
                        pending = parseExtInf(trimmed)
                    }
                    trimmed.startsWith("#") -> Unit
                    else -> {
                        val entry = pending?.copy(location = trimmed)
                            ?: M3uEntry(
                                title = trimmed.substringAfterLast('/').substringBeforeLast('.'),
                                location = trimmed,
                            )
                        pending = null
                        currentEntries += entry
                    }
                }
            }
        flush()
        return result
    }

    private fun parseExtInf(line: String): M3uEntry {
        val body = line.substringAfter('#', "").substringAfter(':', "")
        val comma = body.indexOf(',')
        val durationPart = if (comma >= 0) body.substring(0, comma) else body
        val info = if (comma >= 0) body.substring(comma + 1).trim() else ""
        val durationSeconds = durationPart.trim().toDoubleOrNull()?.toLong() ?: 0L

        val (artist, title) = when {
            info.contains(" - ") -> info.substringBefore(" - ").trim() to info.substringAfter(" - ").trim()
            else -> null to info.trim()
        }
        return M3uEntry(
            title = title?.takeIf { it.isNotBlank() },
            artist = artist?.takeIf { it.isNotBlank() },
            durationMs = (durationSeconds.coerceAtLeast(0L)) * 1000L,
            location = "",
        )
    }
}
