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
    fun tagPrefixAndSuffixAreIgnored() {
        assertEquals(0, compareVersions("v0.1.0", "0.1.0-beta"))
        assertTrue(compareVersions("v0.1.1", "0.1.0-beta") > 0)
    }

    @Test
    fun numericNotLexicalComparison() {
        assertTrue(compareVersions("0.0.10", "0.0.9") > 0)
        assertTrue(compareVersions("0.10.0", "0.9.0") > 0)
    }
}
