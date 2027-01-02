package com.streesobrs.tabletmusicplayer.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PickUpdateCandidateTest {

    private fun info(version: String) = UpdateInfo(
        versionName = version,
        releaseNotes = "",
        downloadUrl = "https://github.com/streesobrs/TabletMusicPlayer/releases/download/test.apk",
        releaseUrl = "",
        sizeBytes = 0L,
        publishedAt = "",
    )

    @Test
    fun releaseChannelOnlyUsesRelease() {
        val debug = info("0.0.9-debug.1")
        val release = info("0.0.3")
        assertEquals(release, pickUpdateCandidate(UpdateChannel.RELEASE, debug, release))
        assertNull(pickUpdateCandidate(UpdateChannel.RELEASE, debug, null))
    }

    @Test
    fun debugChannelPrefersReleaseWhenItsMainVersionIsHigher() {
        val debug = info("0.0.2-debug.3")
        val release = info("0.0.3")
        assertEquals(release, pickUpdateCandidate(UpdateChannel.DEBUG, debug, release))
    }

    @Test
    fun debugChannelPrefersReleaseForSameMainVersion() {
        val debug = info("0.0.2-debug.3")
        val release = info("0.0.2")
        assertEquals(release, pickUpdateCandidate(UpdateChannel.DEBUG, debug, release))
    }

    @Test
    fun debugChannelKeepsDebugWhenItsMainVersionIsHigher() {
        val debug = info("0.0.3-debug.1")
        val release = info("0.0.2")
        assertEquals(debug, pickUpdateCandidate(UpdateChannel.DEBUG, debug, release))
    }

    @Test
    fun debugChannelFallsBackToAvailableCandidate() {
        val debug = info("0.0.2-debug.3")
        val release = info("0.0.3")
        assertEquals(debug, pickUpdateCandidate(UpdateChannel.DEBUG, debug, null))
        assertEquals(release, pickUpdateCandidate(UpdateChannel.DEBUG, null, release))
        assertNull(pickUpdateCandidate(UpdateChannel.DEBUG, null, null))
    }
}
