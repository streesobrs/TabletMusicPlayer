package com.streesobrs.tabletmusicplayer.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.Charset

class EmbeddedLyricsReaderTest {

    @Test
    fun `reads id3v2 utf8 uslt lyrics`() {
        val lyric = "[00:01.00]内嵌歌词\n[00:03.00]第二句"
        val frameBody = byteArrayOf(0x03) + "eng".toByteArray(Charsets.ISO_8859_1) +
            byteArrayOf(0x00) + lyric.toByteArray(Charsets.UTF_8)
        val frame = "USLT".toByteArray(Charsets.ISO_8859_1) +
            be32(frameBody.size) + byteArrayOf(0, 0) + frameBody
        val tag = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 3, 0, 0) +
            synchsafe(10 + frame.size) + frame

        assertEquals(lyric, EmbeddedLyricsReader.read(ByteArrayInputStream(tag)))
    }

    @Test
    fun `reads id3v2 utf16 uslt lyrics with description`() {
        val lyric = "[00:05.00]UTF16 歌词"
        val desc = "desc".toByteArray(Charsets.UTF_16) + byteArrayOf(0, 0)
        val frameBody = byteArrayOf(0x01) + "eng".toByteArray(Charsets.ISO_8859_1) +
            desc + lyric.toByteArray(Charsets.UTF_16)
        val frame = "USLT".toByteArray(Charsets.ISO_8859_1) +
            be32(frameBody.size) + byteArrayOf(0, 0) + frameBody
        val tag = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 3, 0, 0) +
            synchsafe(10 + frame.size) + frame

        assertEquals(lyric, EmbeddedLyricsReader.read(ByteArrayInputStream(tag)))
    }

    @Test
    fun `reads flac vorbis comment lyrics`() {
        val vendor = "reference libFLAC"
        val comment = "LYRICS=[00:02.00]FLAC 内嵌歌词"
        val commentBytes = comment.toByteArray(Charsets.UTF_8)
        val block = le32(vendor.length) + vendor.toByteArray(Charsets.UTF_8) +
            le32(1) + le32(commentBytes.size) + commentBytes
        val flac = "fLaC".toByteArray(Charsets.ISO_8859_1) +
            byteArrayOf(0x84.toByte(), 0, 0, block.size.toByte()) + block

        assertEquals("[00:02.00]FLAC 内嵌歌词", EmbeddedLyricsReader.read(ByteArrayInputStream(flac)))
    }

    @Test
    fun `returns null for non lyric files`() {
        assertNull(EmbeddedLyricsReader.read(ByteArrayInputStream("not an audio file".toByteArray())))
    }

    private fun be32(value: Int): ByteArray = byteArrayOf(
        (value ushr 24).toByte(), (value ushr 16).toByte(), (value ushr 8).toByte(), value.toByte()
    )

    private fun le32(value: Int): ByteArray = byteArrayOf(
        value.toByte(), (value ushr 8).toByte(), (value ushr 16).toByte(), (value ushr 24).toByte()
    )

    private fun synchsafe(value: Int): ByteArray = byteArrayOf(
        ((value ushr 21) and 0x7F).toByte(),
        ((value ushr 14) and 0x7F).toByte(),
        ((value ushr 7) and 0x7F).toByte(),
        (value and 0x7F).toByte(),
    )
}
