package com.streesobrs.tabletmusicplayer.util

import java.io.InputStream
import java.nio.charset.Charset
import kotlin.math.min

/**
 * 读取音频容器内嵌歌词（不依赖 DATA 路径，直接读 content Uri 的输入流）：
 * - MP3：ID3v2.2 / v2.3 / v2.4 的 USLT 帧
 * - FLAC：VORBIS_COMMENT 中的 LYRICS / LYRIC / UNSYNCEDLYRICS 字段
 */
object EmbeddedLyricsReader {

    private const val MAX_TAG_BYTES = 512 * 1024
    private const val MAX_FLAC_HEADER_BYTES = 1024 * 1024
    private val ID3_HEADER = "ID3".toByteArray(Charsets.ISO_8859_1)
    private val FLAC_HEADER = "fLaC".toByteArray(Charsets.ISO_8859_1)

    fun read(input: InputStream): String? {
        val prefix = readExact(input, 4) ?: return null
        return when {
            prefix.copyOfRange(0, 3).contentEquals(ID3_HEADER) -> {
                val rest = readExact(input, 6) ?: return null
                readId3(input, prefix + rest)
            }
            prefix.contentEquals(FLAC_HEADER) -> readFlac(input)
            else -> null
        }
    }

    // ---------------------------------------------------------------------
    // ID3v2 USLT
    // ---------------------------------------------------------------------

    private fun readId3(input: InputStream, head: ByteArray): String? {
        val version = head[3].toInt() and 0xFF
        if (version !in 2..4) return null
        val unsynchronisation = (head[5].toInt() and 0x80) != 0
        val tagSize = synchsafe(head[6], head[7], head[8], head[9])
        if (tagSize <= 0) return null
        val limit = min(tagSize, MAX_TAG_BYTES)
        var consumed = 0

        // 扩展头（ID3v2.3/2.4 flags bit 6）
        if (version >= 3 && (head[5].toInt() and 0x40) != 0) {
            val sizeBytes = readExact(input, 4) ?: return null
            consumed += 4
            val extSize = if (version == 4) synchsafe(sizeBytes[0], sizeBytes[1], sizeBytes[2], sizeBytes[3])
            else bigEndian32(sizeBytes)
            val skip = (extSize - if (version == 4) 0 else 4).coerceAtLeast(0)
            if (skip > 0 && skipTo(input, skip)) consumed += skip
        }

        while (consumed + 6 <= limit) {
            val frameHeader = readExact(input, if (version == 2) 6 else 10) ?: break
            consumed += frameHeader.size
            val id = String(frameHeader, 0, if (version == 2) 3 else 4, Charsets.ISO_8859_1)
            if (id.isEmpty() || id.all { it == '\u0000' }) break

            val frameSize = if (version == 2) {
                bigEndian24(frameHeader, 3)
            } else if (version == 4) {
                synchsafe(frameHeader[4], frameHeader[5], frameHeader[6], frameHeader[7])
            } else {
                bigEndian32(frameHeader, 4)
            }
            if (frameSize <= 0 || consumed + frameSize > limit) break

            val frameFlags = if (version >= 3) {
                ((frameHeader[8].toInt() and 0xFF) shl 8) or (frameHeader[9].toInt() and 0xFF)
            } else 0
            val frameData = readExact(input, frameSize) ?: break
            consumed += frameSize

            if (id == "USLT" || id == "ULT") {
                val payload = if (unsynchronisation || (frameFlags and 0x0080) != 0) {
                    deunsynchronise(frameData)
                } else frameData
                val lyric = parseUslt(payload)
                if (!lyric.isNullOrBlank()) return lyric.trim()
            }
        }
        return null
    }

    private fun parseUslt(data: ByteArray): String? {
        if (data.size < 5) return null
        val encoding = data[0].toInt() and 0xFF
        val charset = when (encoding) {
            0 -> Charsets.ISO_8859_1
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            3 -> Charsets.UTF_8
            else -> return null
        }
        val wide = encoding == 1 || encoding == 2
        val step = if (wide) 2 else 1
        var pos = 4 // encoding(1) + language(3)
        // 跳过内容描述（以 encoding 对应的 NUL 结束）
        while (pos + step <= data.size) {
            val isTerminator = if (wide) {
                data[pos] == 0.toByte() && data[pos + 1] == 0.toByte()
            } else {
                data[pos] == 0.toByte()
            }
            if (isTerminator) {
                pos += step
                break
            }
            pos += step
        }
        if (pos >= data.size) return null
        return String(data, pos, data.size - pos, charset).trim('\u0000')
    }

    private fun deunsynchronise(data: ByteArray): ByteArray {
        val out = ByteArray(data.size)
        var length = 0
        var i = 0
        while (i < data.size) {
            out[length++] = data[i]
            if (data[i] == 0xFF.toByte() && i + 1 < data.size && data[i + 1] == 0x00.toByte()) i++
            i++
        }
        return out.copyOf(length)
    }

    // ---------------------------------------------------------------------
    // FLAC VORBIS_COMMENT
    // ---------------------------------------------------------------------

    private fun readFlac(input: InputStream): String? {
        var consumed = 0
        while (consumed < MAX_FLAC_HEADER_BYTES) {
            val header = readExact(input, 4) ?: return null
            consumed += 4
            val last = (header[0].toInt() and 0x80) != 0
            val type = header[0].toInt() and 0x7F
            val size = bigEndian24(header, 1)
            if (type == 4 && size > 0 && size <= MAX_FLAC_HEADER_BYTES) {
                val block = readExact(input, size) ?: return null
                val lyric = parseVorbisComment(block)
                if (!lyric.isNullOrBlank()) return lyric.trim()
            } else {
                if (!skipTo(input, size)) return null
            }
            consumed += size
            if (last) break
        }
        return null
    }

    private fun parseVorbisComment(block: ByteArray): String? {
        if (block.size < 8) return null
        val vendorLen = littleEndian32(block, 0)
        var pos = 4L + vendorLen
        if (pos + 4 > block.size) return null
        val count = littleEndian32(block, pos.toInt())
        pos += 4
        repeat(min(count, 4096)) {
            if (pos + 4 > block.size) return null
            val len = littleEndian32(block, pos.toInt())
            pos += 4
            if (len <= 0 || pos + len > block.size) return null
            val comment = String(block, pos.toInt(), len, Charsets.UTF_8)
            pos += len
            val eq = comment.indexOf('=')
            if (eq > 0) {
                val key = comment.substring(0, eq).uppercase()
                if (key == "LYRICS" || key == "LYRIC" || key == "UNSYNCEDLYRICS") {
                    val value = comment.substring(eq + 1).trim()
                    if (value.isNotEmpty()) return value
                }
            }
        }
        return null
    }

    // ---------------------------------------------------------------------
    // 字节工具
    // ---------------------------------------------------------------------

    private fun readExact(input: InputStream, size: Int): ByteArray? {
        val out = ByteArray(size)
        var offset = 0
        while (offset < size) {
            val read = input.read(out, offset, size - offset)
            if (read < 0) return null
            offset += read
        }
        return out
    }

    private fun skipTo(input: InputStream, count: Int): Boolean {
        var remaining = count
        while (remaining > 0) {
            val skipped = input.skip(remaining.toLong())
            if (skipped > 0) {
                remaining -= skipped.toInt()
            } else if (input.read() < 0) {
                return false
            }
        }
        return true
    }

    private fun synchsafe(b0: Byte, b1: Byte, b2: Byte, b3: Byte): Int =
        ((b0.toInt() and 0x7F) shl 21) or
            ((b1.toInt() and 0x7F) shl 14) or
            ((b2.toInt() and 0x7F) shl 7) or
            (b3.toInt() and 0x7F)

    private fun bigEndian32(data: ByteArray, offset: Int = 0): Int =
        ((data[offset].toInt() and 0xFF) shl 24) or
            ((data[offset + 1].toInt() and 0xFF) shl 16) or
            ((data[offset + 2].toInt() and 0xFF) shl 8) or
            (data[offset + 3].toInt() and 0xFF)

    private fun bigEndian24(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 16) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            (data[offset + 2].toInt() and 0xFF)

    private fun littleEndian32(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            ((data[offset + 2].toInt() and 0xFF) shl 16) or
            ((data[offset + 3].toInt() and 0xFF) shl 24)
}
