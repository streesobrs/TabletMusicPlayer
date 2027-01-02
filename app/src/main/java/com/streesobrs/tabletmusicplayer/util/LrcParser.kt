package com.streesobrs.tabletmusicplayer.util

/** 一行带时间戳的歌词，translation 为同一时间戳的第二行（双语歌词翻译） */
data class LyricLine(
    val timeMs: Long,
    val text: String,
    val translation: String? = null,
)

/** 解析后的歌词结果：支持 LRC 时间轴，也兼容无时间戳的纯文本歌词 */
data class Lyrics(
    val lines: List<LyricLine>,
    val metadata: Map<String, String> = emptyMap(),
) {
    val isEmpty: Boolean get() = lines.isEmpty() || lines.all { it.text.isBlank() }

    /**
     * 返回当前播放位置对应的行下标（最后一个 timeMs <= positionMs 的行）。
     * 若尚未到第一行或歌词为空返回 -1。
     */
    fun activeIndex(positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var low = 0
        var high = lines.lastIndex
        var found = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timeMs <= positionMs) {
                found = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return found
    }
}

/**
 * LRC 歌词解析器：
 * - 支持 `[mm:ss.xx]` / `[mm:ss.xxx]` / `[mm:ss]` / `[mm:ss:xx]`
 * - 支持一行多个时间标签与 `[ti:]` / `[ar:]` / `[al:]` / `[offset:]` 等元数据
 * - 无时间标签时退化为整段纯文本，方便显示内嵌的非 LRC 歌词
 */
object LrcParser {

    private val TIME_TAG = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?\]""")
    private val META_TAG = Regex("""^\[([a-zA-Z]+):(.*)\]$""")

    fun parse(raw: String): Lyrics {
        val text = raw.replace("\uFEFF", "").replace("\r\n", "\n").replace('\r', '\n')
        if (text.isBlank()) return Lyrics(emptyList())

        val metadata = mutableMapOf<String, String>()
        val entries = mutableListOf<LyricLine>()
        var hasTimeTag = false

        for (line in text.split('\n')) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            val meta = META_TAG.matchEntire(trimmed)
            if (meta != null && !TIME_TAG.containsMatchIn(trimmed)) {
                metadata[meta.groupValues[1].lowercase()] = meta.groupValues[2].trim()
                continue
            }

            val tags = TIME_TAG.findAll(trimmed).toList()
            if (tags.isEmpty()) {
                entries += LyricLine(0L, stripMetaPrefixes(trimmed))
                continue
            }
            hasTimeTag = true
            val content = trimmed.substring(tags.last().range.last + 1).trim()
            for (tag in tags) {
                val minutes = tag.groupValues[1].toLongOrNull() ?: continue
                val seconds = tag.groupValues[2].toLongOrNull() ?: continue
                val fraction = tag.groupValues[3].orEmpty()
                val millis = when (fraction.length) {
                    0 -> 0L
                    1 -> fraction.toLong() * 100L
                    2 -> fraction.toLong() * 10L
                    else -> fraction.take(3).toLong()
                }
                val timeMs = (minutes * 60L + seconds) * 1000L + millis
                entries += LyricLine(timeMs, stripMetaPrefixes(content))
            }
        }

        val offset = metadata["offset"]?.toLongOrNull() ?: 0L
        val lines = if (hasTimeTag) {
            val sorted = entries
                .map { it.copy(timeMs = (it.timeMs + offset).coerceAtLeast(0L)) }
                .sortedBy { it.timeMs }
            // 同一时间戳出现两行时，第二行作为翻译（常见于双语 LRC）
            val merged = mutableListOf<LyricLine>()
            sorted.forEach { line ->
                val last = merged.lastOrNull()
                if (last != null && last.timeMs == line.timeMs) {
                    if (last.translation == null && line.text.isNotBlank()) {
                        merged[merged.lastIndex] = last.copy(translation = line.text)
                    }
                } else {
                    merged += line
                }
            }
            merged
        } else {
            listOf(LyricLine(0L, text.trim()))
        }
        return Lyrics(lines = lines, metadata = metadata)
    }

    /** 去掉个别文件里夹在时间标签前的元数据标签，例如 `[ti: xxx][00:12.00]歌词` */
    private fun stripMetaPrefixes(text: String): String {
        var result = text.trim()
        while (true) {
            val match = META_TAG.find(result) ?: break
            if (match.range.first != 0) break
            result = result.substring(match.range.last + 1).trim()
        }
        return result
    }
}
