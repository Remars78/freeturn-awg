package com.freeturn.app.domain.awg

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class EndpointResolverTest {
    @Test
    fun resolvesHostnameEndpointAndPreservesComments() {
        val conf = """
            [Interface]
            PrivateKey = abc
            MTU = 1320

            [Peer]
            PublicKey = def
            Endpoint = engage.cloudflareclient.com:2408 # warp
        """.trimIndent()

        val resolved = EndpointResolver.resolveEndpoints(conf) {
            arrayOf(InetAddress.getByAddress(byteArrayOf(162.toByte(), 159.toByte(), 192.toByte(), 1)))
        }

        assertTrue(resolved.contains("Endpoint = 162.159.192.1:2408 # warp"))
        assertEquals("engage.cloudflareclient.com:2408", EndpointResolver.extractEndpoint(conf))
        assertEquals(1320, EndpointResolver.extractMtu(conf))
    }

    @Test
    fun leavesIpLiteralEndpointsUntouched() {
        val conf = "[Peer]\nEndpoint = 162.159.195.4:500"
        var called = false
        val resolved = EndpointResolver.resolveEndpoints(conf) {
            called = true
            emptyArray()
        }
        assertEquals(conf, resolved)
        assertEquals(false, called)
    }
}
