package com.freeturn.app.domain.warp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import kotlin.random.Random

@Serializable
data class WarpApiResponse(
    @SerialName("privKey") val privKey: String,
    @SerialName("peer_pub") val peerPub: String,
    @SerialName("client_ipv4") val clientIpv4: String,
    @SerialName("client_ipv6") val clientIpv6: String = ""
)

data class GeneratedWarpConfig(
    val name: String,
    val configText: String,
    val endpoint: String,
    val server: WarpServer,
    val mode: WarpAwgMode,
    val sourceEndpointIndex: Int?
)

/**
 * Автофетчер WARP-конфигов с зеркал https://warp-generation-config.github.io/.
 * Поддерживает кэширование ключей в рамках сессии и выбор всех параметров генератора.
 */
class WarpConfigGenerator(
    private val fetcher: suspend (String) -> String = ::httpGet,
    private val random: Random = Random.Default
) {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cachedData: WarpApiResponse? = null

    @Volatile
    private var cachedSourceIndex: Int? = null

    fun clearCache() {
        cachedData = null
        cachedSourceIndex = null
    }

    suspend fun generate(
        options: WarpGenerationOptions,
        onAttempt: ((index: Int, total: Int, url: String) -> Unit)? = null
    ): GeneratedWarpConfig = withContext(Dispatchers.IO) {
        val (data, sourceIndex) = fetchCredentials(options.forceRefreshKeys, onAttempt)
        buildConfig(data, sourceIndex, options, random)
    }

    private suspend fun fetchCredentials(
        forceRefresh: Boolean,
        onAttempt: ((Int, Int, String) -> Unit)?
    ): Pair<WarpApiResponse, Int?> {
        if (!forceRefresh) {
            val existing = cachedData
            if (existing != null) return existing to cachedSourceIndex
        }

        val endpoints = WarpPresets.ENDPOINTS
        var lastError: Throwable? = null
        for ((idx, url) in endpoints.withIndex()) {
            onAttempt?.invoke(idx + 1, endpoints.size, url)
            try {
                val body = fetcher(url)
                val parsed = json.decodeFromString<WarpApiResponse>(body)
                if (parsed.privKey.isBlank() || parsed.peerPub.isBlank() || parsed.clientIpv4.isBlank()) {
                    throw IOException("Incomplete WARP response from $url")
                }
                cachedData = parsed
                cachedSourceIndex = idx
                return parsed to idx
            } catch (e: Throwable) {
                lastError = e
            }
        }
        throw IOException(
            "All WARP generator endpoints failed: ${lastError?.message ?: "unknown error"}",
            lastError
        )
    }

    companion object {
        fun buildConfig(
            data: WarpApiResponse,
            sourceIndex: Int?,
            options: WarpGenerationOptions,
            random: Random = Random.Default
        ): GeneratedWarpConfig {
            val endpoint = WarpPresets.randomEndpoint(options.server, random)
            val suffix = random.nextInt(10, 100)

            val iBlock = when (options.mode) {
                WarpAwgMode.M1 -> WarpPresets.AWG_M1_I1
                WarpAwgMode.M2 -> {
                    val sni = options.customSni.trim().ifEmpty {
                        WarpPresets.WIRESOCK_DOMAINS[random.nextInt(WarpPresets.WIRESOCK_DOMAINS.size)]
                    }
                    QuicMaskGenerator.generateI1(sni)
                }
                WarpAwgMode.M3 -> WarpPresets.AWG_M3_I1_I2
            }

            val useIpv6 = options.enableIpv6 && data.clientIpv6.isNotBlank()
            val address = if (useIpv6) "${data.clientIpv4}, ${data.clientIpv6}" else data.clientIpv4
            val dns = options.dns.forIpv6(useIpv6)
            val mtu = options.mtu.coerceIn(576, 1500)

            val extraInterface = buildString {
                if (options.awg3.enabled) {
                    appendRange("ContentPaddingAddition", options.awg3.contentPaddingAddition)
                    appendRange("RekeyAfterTime", options.awg3.rekeyAfterTime)
                    appendRange("RekeyTimeout", options.awg3.rekeyTimeout)
                    appendRange("RejectAfterTime", options.awg3.rejectAfterTime)
                    appendRange("KeepaliveTimeout", options.awg3.keepaliveTimeout)
                    appendRange("MaxHandshakeAttempts", options.awg3.maxHandshakeAttempts)
                }
                if (options.awg31.enabled) {
                    if (options.awg31.randomTrailers) append("\nRandomTrailers = on")
                    if (options.awg31.disableCookies) append("\nDisableCookies = on")
                }
            }

            val allowedIps = when {
                options.excludeLan -> WarpPresets.EXCLUDE_LAN_ALLOWED_IPS
                useIpv6 -> "0.0.0.0/0, ::/0"
                else -> "0.0.0.0/0"
            }

            val keepalive = if (options.enableKeepalive && options.keepaliveSeconds > 0) {
                "\nPersistentKeepalive = ${options.keepaliveSeconds}"
            } else {
                ""
            }

            val conf = buildString {
                append("[Interface]\n")
                append("PrivateKey = ").append(data.privKey.trim()).append('\n')
                append("Address = ").append(address).append('\n')
                append("DNS = ").append(dns).append('\n')
                append("MTU = ").append(mtu).append('\n')
                append("S1 = 0\n")
                append("S2 = 0\n")
                append("S3 = 0\n")
                append("S4 = 0\n")
                append("Jc = 6\n")
                append("Jmin = 10\n")
                append("Jmax = 50\n")
                append("H1 = 1\n")
                append("H2 = 2\n")
                append("H3 = 3\n")
                append("H4 = 4\n")
                append(iBlock)
                append(extraInterface)
                append("\n\n[Peer]\n")
                append("PublicKey = ").append(data.peerPub.trim()).append('\n')
                append("AllowedIPs = ").append(allowedIps).append('\n')
                append("Endpoint = ").append(endpoint)
                append(keepalive)
            }

            val namePrefix = buildString {
                append(options.server.prefix)
                append(options.dns.prefix)
            }
            val name = "${namePrefix}WARPv${options.mode.version}_$suffix"

            return GeneratedWarpConfig(
                name = name,
                configText = conf,
                endpoint = endpoint,
                server = options.server,
                mode = options.mode,
                sourceEndpointIndex = sourceIndex
            )
        }

        private fun StringBuilder.appendRange(key: String, raw: String) {
            val v = raw.trim()
            if (v.isNotEmpty() && v != "0") {
                append('\n').append(key).append(" = ").append(v)
            }
        }

        private fun httpGet(url: String): String {
            val conn = URI(url).toURL().openConnection() as HttpURLConnection
            return try {
                conn.requestMethod = "GET"
                conn.connectTimeout = WarpPresets.FETCH_TIMEOUT_MS
                conn.readTimeout = WarpPresets.FETCH_TIMEOUT_MS
                conn.setRequestProperty(WarpPresets.CLIENT_HEADER_NAME, WarpPresets.CLIENT_HEADER_VALUE)
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IOException("HTTP $code from $url")
                }
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
    }
}
