package com.streesobrs.tabletmusicplayer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayStatsStoreTest {

    @Test
    fun recordPlayCountsLifetimeAndDailyData() {
        val store = PlayStatsStore()
        store.recordPlay(100L, timestamp = 1_000L, date = "2027-01-02")
        store.recordPlay(100L, timestamp = 2_000L, date = "2027-01-02")
        store.recordPlay(100L, timestamp = 3_000L, date = "2027-01-03")
        store.recordPlay(200L, timestamp = 4_000L, date = "2027-01-03")

        val snapshot = store.snapshot()
        val song = snapshot.songs.getValue(100L)
        assertEquals(3, song.playCount)
        assertEquals(1_000L, song.firstPlayedAt)
        assertEquals(3_000L, song.lastPlayedAt)

        val day1 = snapshot.days.getValue("2027-01-02")
        assertEquals(2, day1.playCount)
        assertEquals(2, day1.songPlays[100L])

        val day2 = snapshot.days.getValue("2027-01-03")
        assertEquals(2, day2.playCount)
        assertEquals(1, day2.songPlays[100L])
        assertEquals(1, day2.songPlays[200L])
    }

    @Test
    fun addListeningAccumulatesSongAndDailyDuration() {
        val store = PlayStatsStore()
        store.addListening(100L, 500L, timestamp = 1_000L, date = "2027-01-02")
        store.addListening(100L, 750L, timestamp = 2_000L, date = "2027-01-02")
        store.addListening(100L, 0L, timestamp = 3_000L, date = "2027-01-02")

        val snapshot = store.snapshot()
        assertEquals(1_250L, snapshot.songs.getValue(100L).listenedMs)
        assertEquals(1_250L, snapshot.days.getValue("2027-01-02").listenedMs)
        assertEquals(1_250L, snapshot.days.getValue("2027-01-02").songMs[100L])
    }

    @Test
    fun markCompletedIncrementsLifetimeAndDailyCount() {
        val store = PlayStatsStore()
        store.markCompleted(100L, "2027-01-02")

        val snapshot = store.snapshot()
        assertEquals(1, snapshot.songs.getValue(100L).completedCount)
        assertEquals(1, snapshot.days.getValue("2027-01-02").completedCount)
    }

    @Test
    fun summarizeYearAggregatesOnlyThatYear() {
        val store = PlayStatsStore()
        store.recordPlay(1L, timestamp = 100L, date = "2026-12-31")
        store.addListening(1L, 60_000L, timestamp = 100L, date = "2026-12-31")
        store.recordPlay(2L, timestamp = 200L, date = "2027-01-01")
        store.addListening(2L, 120_000L, timestamp = 200L, date = "2027-01-01")
        store.recordPlay(1L, timestamp = 300L, date = "2027-01-02")
        store.addListening(1L, 30_000L, timestamp = 300L, date = "2027-01-02")
        store.addListening(1L, 30_000L, timestamp = 400L, date = "2027-01-02")
        store.markCompleted(1L, "2027-01-02")

        val snapshot = store.snapshot()
        val year2027 = snapshot.summarize(2027)
        assertEquals(180_000L, year2027.listenedMs)
        assertEquals(2, year2027.playCount)
        assertEquals(1, year2027.completedCount)
        assertEquals(2, year2027.activeDays)
        assertEquals(2, year2027.songCount)
        assertEquals(listOf(2L, 1L), year2027.topSongs.map { it.songId })
        assertEquals(120_000L, year2027.topSongs.first().listenedMs)

        val all = snapshot.summarize(null)
        assertEquals(240_000L, all.listenedMs)
        assertEquals(3, all.playCount)
        assertEquals(3, all.activeDays)
        assertEquals(2, all.songCount)
        assertEquals(1L, all.topSongs.first().songId)
        assertEquals(120_000L, all.topSongs.first().listenedMs)
    }

    @Test
    fun availableYearsAreSortedNewestFirst() {
        val snapshot = PlayStatsSnapshot(
            days = mapOf(
                "2026-05-01" to DailyPlayStats("2026-05-01"),
                "2027-01-02" to DailyPlayStats("2027-01-02"),
                "2025-12-31" to DailyPlayStats("2025-12-31"),
            ),
        )
        assertEquals(listOf(2027, 2026, 2025), snapshot.availableYears())
    }

    @Test
    fun dayStatsReturnsEmptyForUnknownDate() {
        val empty = PlayStatsSnapshot().dayStats("2027-01-02")
        assertEquals(0L, empty.listenedMs)
        assertEquals(0, empty.playCount)
        assertTrue(empty.songMs.isEmpty())
    }

    @Test
    fun listeningDurationFormatsSecondsMinutesAndHours() {
        assertEquals("0 分钟", formatListeningDuration(0L))
        assertEquals("45 秒", formatListeningDuration(45_000L))
        assertEquals("5 分钟", formatListeningDuration(5 * 60_000L))
        assertEquals("1 小时 5 分钟", formatListeningDuration(65 * 60_000L))
        assertEquals("2 小时", formatListeningDuration(120 * 60_000L))
    }
}
