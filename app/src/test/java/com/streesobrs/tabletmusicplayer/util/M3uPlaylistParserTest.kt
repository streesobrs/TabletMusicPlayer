package com.streesobrs.tabletmusicplayer.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uPlaylistParserTest {

    @Test
    fun `parses multiple playlists with extinf metadata`() {
        val raw = """
            #EXTM3U
            #PLAYLIST:夜晚
            #EXTINF:245,周杰伦 - 夜曲
            /storage/emulated/0/Music/夜曲.mp3
            #EXTINF:180,Artist - Song B
            Music/SongB.flac
            #PLAYLIST:通勤
            #EXTINF:200,歌手 - 出发
            Download/出发.mp3
        """.trimIndent()
        val playlists = M3uPlaylistParser.parse(raw)
        assertEquals(2, playlists.size)

        assertEquals("夜晚", playlists[0].name)
        assertEquals(2, playlists[0].entries.size)
        assertEquals("夜曲", playlists[0].entries[0].title)
        assertEquals("周杰伦", playlists[0].entries[0].artist)
        assertEquals(245_000L, playlists[0].entries[0].durationMs)
        assertEquals("/storage/emulated/0/Music/夜曲.mp3", playlists[0].entries[0].location)
        assertEquals("Artist", playlists[0].entries[1].artist)
        assertEquals("Song B", playlists[0].entries[1].title)

        assertEquals("通勤", playlists[1].name)
        assertEquals(1, playlists[1].entries.size)
        assertEquals("出发", playlists[1].entries[0].title)
    }

    @Test
    fun `playlist without extinf uses file name as title`() {
        val raw = "#EXTM3U\n#PLAYLIST:纯路径\nMusic/晴天.mp3\nDownload/Rain.flac"
        val playlists = M3uPlaylistParser.parse(raw)
        assertEquals(1, playlists.size)
        assertEquals(2, playlists[0].entries.size)
        assertEquals("晴天", playlists[0].entries[0].title)
        assertNull(playlists[0].entries[0].artist)
        assertEquals("Music/晴天.mp3", playlists[0].entries[0].location)
        assertEquals("Rain", playlists[0].entries[1].title)
    }

    @Test
    fun `single unnamed playlist falls back to default name`() {
        val raw = "#EXTM3U\n#EXTINF:120,歌手 - 歌名\n/a/b.mp3"
        val playlists = M3uPlaylistParser.parse(raw)
        assertEquals(1, playlists.size)
        assertEquals("导入的歌单", playlists[0].name)
        assertEquals("歌名", playlists[0].entries[0].title)
        assertEquals("歌手", playlists[0].entries[0].artist)
    }

    @Test
    fun `extinf without hyphen keeps whole info as title`() {
        val raw = "#PLAYLIST:测试\n#EXTINF:90,只有标题\nx.mp3"
        val playlists = M3uPlaylistParser.parse(raw)
        assertEquals("只有标题", playlists[0].entries[0].title)
        assertNull(playlists[0].entries[0].artist)
        assertEquals(90_000L, playlists[0].entries[0].durationMs)
    }

    @Test
    fun `ignores comments and empty playlists`() {
        val raw = "#EXTM3U\n# a comment\n#PLAYLIST:空歌单\n#PLAYLIST:有效\n#EXTINF:60,A - B\nb.mp3"
        val playlists = M3uPlaylistParser.parse(raw)
        assertEquals(1, playlists.size)
        assertEquals("有效", playlists[0].name)
        assertTrue(M3uPlaylistParser.parse("").isEmpty())
    }

    @Test
    fun `handles crlf bom and other comments`() {
        val raw = "\uFEFF#EXTM3U\r\n#PLAYLIST:混合\r\n#EXTINF:-1,未知 - 未知歌曲\r\n#EXTNAME:extra\r\nsong.mp3\r\n"
        val playlists = M3uPlaylistParser.parse(raw)
        assertEquals(1, playlists.size)
        assertEquals("混合", playlists[0].name)
        assertEquals("未知歌曲", playlists[0].entries[0].title)
        assertEquals(0L, playlists[0].entries[0].durationMs)
        assertEquals("song.mp3", playlists[0].entries[0].location)
    }
}
