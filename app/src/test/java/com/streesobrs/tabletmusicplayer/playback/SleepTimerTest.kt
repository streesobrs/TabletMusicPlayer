package com.streesobrs.tabletmusicplayer.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerTest {

    @Test
    fun `countdown tracks remaining time and expiry`() {
        val timer = SleepTimer.forDuration(minutes = 15L, nowRealtimeMs = 10_000L)
        assertEquals(15 * 60_000L, timer.durationMs)
        assertEquals(15 * 60_000L, timer.remainingMs(10_000L))
        assertEquals(900_000L, timer.displayRemainingMs(10_000L))
        assertFalse(timer.isExpired(10_000L))
        assertFalse(timer.isExpired(10_000L + 899_999L))
        assertEquals(1L, timer.remainingMs(10_000L + 899_999L))
        assertEquals(1_000L, timer.displayRemainingMs(10_000L + 899_999L))
        assertTrue(timer.isExpired(10_000L + 900_000L))
        assertEquals(0L, timer.remainingMs(10_000L + 901_000L))
    }

    @Test
    fun `display remaining rounds up to whole seconds`() {
        val timer = SleepTimer.forDuration(minutes = 30L, nowRealtimeMs = 0L)
        assertEquals(30 * 60_000L, timer.displayRemainingMs(0L))
        assertEquals(1_000L, timer.displayRemainingMs(30 * 60_000L - 1L))
        assertEquals(0L, timer.displayRemainingMs(30 * 60_000L))
    }

    @Test
    fun `until end of song never expires by clock`() {
        val timer = SleepTimer.untilEndOfSong()
        assertTrue(timer.untilEndOfSong)
        assertFalse(timer.isExpired(Long.MAX_VALUE))
        assertEquals(Long.MAX_VALUE, timer.remainingMs(0L))
    }
}
