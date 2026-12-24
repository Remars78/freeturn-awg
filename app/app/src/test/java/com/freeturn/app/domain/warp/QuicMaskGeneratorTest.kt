package com.freeturn.app.domain.warp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuicMaskGeneratorTest {
    @Test
    fun generatesValidAmneziaI1Format() {
        val fixedRandom = ByteArray(32) { it.toByte() }
        val fixedDcid = byteArrayOf(0x42)

        val i1 = QuicMaskGenerator.generateI1("cloudflare.com", fixedRandom, fixedDcid)

        assertTrue("Expected I1 = <b 0x...>, got: $i1", i1.startsWith("I1 = <b 0x"))
        assertTrue("Expected trailing >, got: $i1", i1.endsWith(">"))
        val hex = i1.removePrefix("I1 = <b 0x").removeSuffix(">")
        assertTrue("Hex must be even length", hex.length % 2 == 0)
        assertTrue("Packet hex should be non-trivial", hex.length >= 100)
        assertTrue("Hex must contain only lowercase hex chars", hex.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun outputIsDeterministicForSameInputs() {
        val r = ByteArray(32) { 0x11 }
        val d = byteArrayOf(0x7F)
        assertEquals(
            QuicMaskGenerator.generatePacketHex("youtube.com", r, d),
            QuicMaskGenerator.generatePacketHex("youtube.com", r, d)
        )
    }
}
