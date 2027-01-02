package com.streesobrs.tabletmusicplayer.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioFilterTest {

    @Test
    fun `call recording in Recordings folder is filtered`() {
        assertTrue(
            AudioFilter.isRecording(
                relativePath = "Recordings/Call Recordings/",
                album = "Call Recordings",
                displayName = "02131084435-2606170844.m4a",
                mimeType = "audio/mp4",
            )
        )
    }

    @Test
    fun `miui sound recorder path is filtered`() {
        assertTrue(
            AudioFilter.isRecording(
                relativePath = "MIUI/sound_recorder/",
                album = "MIUI Sound Recorder",
                displayName = "recording_2026_01_02.m4a",
                mimeType = "audio/mp4",
            )
        )
    }

    @Test
    fun `voice memo path is filtered`() {
        assertTrue(
            AudioFilter.isRecording(
                relativePath = "Recordings/Voice Memos/",
                album = "Voice Memos",
                displayName = "memo01.m4a",
                mimeType = "audio/mp4",
            )
        )
    }

    @Test
    fun `chinese recording folder and album are filtered`() {
        assertTrue(
            AudioFilter.isRecording(
                relativePath = "录音/",
                album = "通话录音",
                displayName = "20260102.m4a",
                mimeType = "audio/mp4",
            )
        )
        assertTrue(
            AudioFilter.isRecording(
                relativePath = "Music/",
                album = "录音",
                displayName = "a.m4a",
                mimeType = "audio/mp4",
            )
        )
    }

    @Test
    fun `amr and 3gpp recording formats are filtered`() {
        assertTrue(AudioFilter.isRecording(null, null, "x.amr", "audio/amr"))
        assertTrue(AudioFilter.isRecording(null, null, "y.3gp", "audio/3gpp"))
    }

    @Test
    fun `phone number timestamp file name is filtered`() {
        assertTrue(AudioFilter.isRecording("Download/", "未知专辑", "02131084435-260617.m4a", "audio/mp4"))
        assertTrue(AudioFilter.isRecording("Download/", "未知专辑", "13800138000_20260102.aac", "audio/mp4"))
    }

    @Test
    fun `normal music is kept`() {
        assertFalse(
            AudioFilter.isRecording(
                relativePath = "Music/周杰伦/范特西/",
                album = "范特西",
                displayName = "爱在西元前.flac",
                mimeType = "audio/flac",
            )
        )
        assertFalse(
            AudioFilter.isRecording(
                relativePath = "Music/",
                album = "Records",
                displayName = "01 Track.mp3",
                mimeType = "audio/mpeg",
            )
        )
        assertFalse(
            AudioFilter.isRecording(
                relativePath = "Music/",
                album = "Voice",
                displayName = "Track.m4a",
                mimeType = "audio/mp4",
            )
        )
        assertFalse(
            AudioFilter.isRecording(null, null, "song.mp3", null)
        )
    }
}
