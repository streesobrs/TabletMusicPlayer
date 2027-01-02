package com.streesobrs.tabletmusicplayer.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PickUpdateCandidateTest {

    private fun info(version: String, publishedAt: String = "") = UpdateInfo(
        versionName = version,
        releaseNotes = "",
        downloadUrl = "https://github.com/streesobrs/TabletMusicPlayer/releases/download/test.apk",
        releaseUrl = "",
        sizeBytes = 0L,
        publishedAt = publishedAt,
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
    fun debugChannelKeepsNewerDebugBuildOfSameMainVersion() {
        // v0.0.4 正式版先发布，之后又推送了 0.0.4-debug.2：测试版构建更新，不应提示回退到 0.0.4
        val debug = info("0.0.4-debug.2", publishedAt = "2027-01-02T09:10:00Z")
        val release = info("0.0.4", publishedAt = "2027-01-02T08:35:29Z")
        assertEquals(debug, pickUpdateCandidate(UpdateChannel.DEBUG, debug, release))
    }

    @Test
    fun debugChannelPrefersReleasePublishedAfterDebugOfSameMainVersion() {
        // 先有 0.0.3-debug.2，之后发布正式版 0.0.3：应推送正式版
        val debug = info("0.0.3-debug.2", publishedAt = "2027-01-02T07:40:00Z")
        val release = info("0.0.3", publishedAt = "2027-01-02T07:51:08Z")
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
