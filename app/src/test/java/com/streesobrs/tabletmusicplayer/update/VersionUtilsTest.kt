package com.streesobrs.tabletmusicplayer.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionUtilsTest {

    @Test
    fun newerPatchVersionIsGreater() {
        assertTrue(compareVersions("0.0.2", "0.0.1") > 0)
        assertTrue(compareVersions("0.1.0", "0.0.9") > 0)
        assertTrue(compareVersions("1.0.0", "0.9.9") > 0)
    }

    @Test
    fun olderVersionIsLess() {
        assertTrue(compareVersions("0.0.1", "0.0.2") < 0)
        assertTrue(compareVersions("0.9.0", "1.0.0") < 0)
    }

    @Test
    fun equalVersionsCompareZero() {
        assertEquals(0, compareVersions("0.0.1", "0.0.1"))
        assertEquals(0, compareVersions("v0.0.1", "0.0.1"))
        assertEquals(0, compareVersions("1.0", "1.0.0"))
    }

    @Test
    fun tagPrefixIsIgnored() {
        assertTrue(compareVersions("v0.1.1", "0.1.0-beta") > 0)
        assertEquals(0, compareVersions("V0.1.0", "0.1.0"))
    }

    @Test
    fun releaseIsNewerThanItsPreRelease() {
        assertTrue(compareVersions("0.1.0", "0.1.0-beta") > 0)
        assertTrue(compareVersions("0.0.1", "0.0.1-debug.12") > 0)
        assertTrue(compareVersions("0.0.1-debug.12", "0.0.1") < 0)
        assertTrue(compareVersions("0.0.2-debug.1", "0.0.1-debug.12") > 0)
    }

    @Test
    fun debugBuildNumberIsComparedNumerically() {
        assertTrue(compareVersions("0.0.1-debug.10", "0.0.1-debug.9") > 0)
        assertTrue(compareVersions("0.0.1-debug.9", "0.0.1-debug.10") < 0)
        assertEquals(0, compareVersions("0.0.1-debug.12", "v0.0.1-debug.12"))
        assertTrue(compareVersions("0.0.1-debug", "0.0.1-debug.1") < 0)
    }

    @Test
    fun compareMainVersionsIgnoresSuffix() {
        assertEquals(0, compareMainVersions("0.0.1-debug.12", "0.0.1"))
        assertTrue(compareMainVersions("0.0.2-debug.1", "0.0.1-debug.12") > 0)
    }

    @Test
    fun releaseTimelineOrder() {
        val timeline = listOf("0.0.2", "0.0.3-debug.1", "0.0.3-debug.2", "0.0.3", "0.0.4-debug.1")
        for (i in 1 until timeline.size) {
            assertTrue(
                "${timeline[i - 1]} should be older than ${timeline[i]}",
                compareVersions(timeline[i - 1], timeline[i]) < 0,
            )
        }
    }

    @Test
    fun numericNotLexicalComparison() {
        assertTrue(compareVersions("0.0.10", "0.0.9") > 0)
        assertTrue(compareVersions("0.10.0", "0.9.0") > 0)
    }

    @Test
    fun publishedAtParsesIsoTimestamps() {
        val earlier = parsePublishedAt("2027-01-02T08:35:29Z")!!
        val later = parsePublishedAt("2027-01-02T09:10:00Z")!!
        assertTrue(later > earlier)
        assertEquals(null, parsePublishedAt(""))
        assertEquals(null, parsePublishedAt("not a time"))
    }
}
