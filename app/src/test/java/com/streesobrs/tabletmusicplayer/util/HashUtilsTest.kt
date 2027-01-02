package com.streesobrs.tabletmusicplayer.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream

class HashUtilsTest {

    @Test
    fun `computes lowercase sha256 hex`() {
        val expected = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertEquals(expected, HashUtils.sha256Hex(ByteArrayInputStream("abc".toByteArray())))
    }
}
