package com.freeturn.app.domain.warp

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import kotlin.random.Random

class WarpConfigGeneratorTest {
    private val sampleJson = """
        {
          "privKey": "cHJpdmF0ZS1rZXktdGVzdC0xMjM0NTY3ODkwMTIzNDU=",
          "peer_pub": "Ym1YOCtGMFdyT0dNZzA9cGVlci1wdWItdGVzdDEyMzQ=",
          "client_ipv4": "172.16.0.2/32",
          "client_ipv6": "2606:4700:110:8a36::2/128"
        }
    """.trimIndent()

    @Test
    fun fallsBackToNextEndpointAndCaches() = runTest {
        val calls = mutableListOf<String>()
        val gen = WarpConfigGenerator(
            fetcher = { url ->
                calls += url
                if (calls.size < 3) throw IOException("boom")
                sampleJson
            },
            random = Random(123)
        )

        val first = gen.generate(WarpGenerationOptions(mode = WarpAwgMode.M1, server = WarpServer.PL))
        val second = gen.generate(WarpGenerationOptions(mode = WarpAwgMode.M3, server = WarpServer.DE))

        assertEquals(3, calls.size)
        assertEquals(2, first.sourceEndpointIndex)
        assertEquals(2, second.sourceEndpointIndex)
        assertTrue(first.name.startsWith("plWARPv1_"))
        assertTrue(second.name.startsWith("deWARPv3_"))
        assertTrue(first.configText.contains("I1 = <b 0x"))
        assertTrue(second.configText.contains("I2 = <b 0x"))
        assertTrue(first.configText.contains("Endpoint = pl.llimonix.pw:"))
        assertTrue(second.configText.contains("Endpoint = de.llimonix.pw:"))
    }

    @Test
    fun respectsIpv6OffAndAwg3OptionsAndExcludeLan() {
        val data = WarpApiResponse(
            privKey = "priv==",
            peerPub = "pub==",
            clientIpv4 = "172.16.0.2/32",
            clientIpv6 = "2606:4700::2/128"
        )
        val res = WarpConfigGenerator.buildConfig(
            data = data,
            sourceIndex = 0,
            options = WarpGenerationOptions(
                mode = WarpAwgMode.M2,
                server = WarpServer.DEFAULT,
                dns = WarpDns.MALW,
                mtu = 1320,
                enableIpv6 = false,
                enableKeepalive = true,
                keepaliveSeconds = 25,
                excludeLan = true,
                customSni = "example.com",
                awg3 = WarpAwg3Options(enabled = true),
                awg31 = WarpAwg31Options(enabled = true, randomTrailers = true, disableCookies = true)
            ),
            random = Random(7)
        )

        assertTrue(res.name.startsWith("mlwWARPv2_"))
        assertFalse(res.configText.contains("2606:4700::2/128"))
        assertFalse(res.configText.contains("2a12:bec4"))
        assertTrue(res.configText.contains("MTU = 1320"))
        assertTrue(res.configText.contains("ContentPaddingAddition = 27-97"))
        assertTrue(res.configText.contains("RandomTrailers = on"))
        assertTrue(res.configText.contains("DisableCookies = on"))
        assertTrue(res.configText.contains("PersistentKeepalive = 25"))
        assertTrue(res.configText.contains(WarpPresets.EXCLUDE_LAN_ALLOWED_IPS))
    }
}
