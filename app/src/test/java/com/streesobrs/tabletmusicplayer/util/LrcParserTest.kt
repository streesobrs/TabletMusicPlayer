package com.streesobrs.tabletmusicplayer.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {

    @Test
    fun `parses standard lrc with metadata and offset`() {
        val raw = """
            [ti:夜曲]
            [ar:Artist]
            [offset:100]
            [00:00.00]第一行
            [00:01.25]第二行
            [00:02]第三行
        """.trimIndent()
        val lyrics = LrcParser.parse(raw)
        assertEquals("夜曲", lyrics.metadata["ti"])
        assertEquals("Artist", lyrics.metadata["ar"])
        assertEquals(3, lyrics.lines.size)
        assertEquals(100L, lyrics.lines[0].timeMs)
        assertEquals("第一行", lyrics.lines[0].text)
        assertEquals(1_350L, lyrics.lines[1].timeMs)
        assertEquals("第二行", lyrics.lines[1].text)
        assertEquals(2_100L, lyrics.lines[2].timeMs)
    }

    @Test
    fun `supports multiple timestamps on one line`() {
        val lyrics = LrcParser.parse("[00:10.00][00:30.500]重复歌词")
        assertEquals(2, lyrics.lines.size)
        assertEquals(10_000L, lyrics.lines[0].timeMs)
        assertEquals(30_500L, lyrics.lines[1].timeMs)
        assertEquals("重复歌词", lyrics.lines[1].text)
    }

    @Test
    fun `active index finds last line at or before position`() {
        val lyrics = LrcParser.parse("[00:01.00]A\n[00:05.00]B\n[00:10.00]C")
        assertEquals(-1, lyrics.activeIndex(0L))
        assertEquals(0, lyrics.activeIndex(1_000L))
        assertEquals(0, lyrics.activeIndex(4_999L))
        assertEquals(1, lyrics.activeIndex(5_000L))
        assertEquals(2, lyrics.activeIndex(99_000L))
    }

    @Test
    fun `plain text lyrics degrade to single line`() {
        val lyrics = LrcParser.parse("内嵌纯文本歌词\n第二行")
        assertEquals(1, lyrics.lines.size)
        assertEquals(0L, lyrics.lines[0].timeMs)
        assertTrue(lyrics.lines[0].text.contains("第二行"))
        assertFalse(lyrics.isEmpty)
    }

    @Test
    fun `empty input returns empty lyrics`() {
        assertTrue(LrcParser.parse("  \n ").isEmpty)
        assertEquals(-1, LrcParser.parse("").activeIndex(0L))
    }

    @Test
    fun `merges same timestamp second line as translation`() {
        val raw = """
            [00:01.00]Hello world
            [00:01.00]你好世界
            [00:05.00]Second line
            [00:09.00]Third line
            [00:09.00]第三句
        """.trimIndent()
        val lyrics = LrcParser.parse(raw)
        assertEquals(3, lyrics.lines.size)
        assertEquals("Hello world", lyrics.lines[0].text)
        assertEquals("你好世界", lyrics.lines[0].translation)
        assertEquals("Second line", lyrics.lines[1].text)
        assertEquals(null, lyrics.lines[1].translation)
        assertEquals("Third line", lyrics.lines[2].text)
        assertEquals("第三句", lyrics.lines[2].translation)
    }

    @Test
    fun `three lines at same timestamp keep first two only`() {
        val lyrics = LrcParser.parse("[00:02.00]A\n[00:02.00]B\n[00:02.00]C")
        assertEquals(1, lyrics.lines.size)
        assertEquals("A", lyrics.lines[0].text)
        assertEquals("B", lyrics.lines[0].translation)
    }
}
