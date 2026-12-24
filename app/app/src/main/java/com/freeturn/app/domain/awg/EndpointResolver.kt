package com.freeturn.app.domain.awg

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

/**
 * Подготавливает текст WG/AWG-конфига для `mobile.StartDirectTunnelWithRouting`:
 * заменяет доменный `Endpoint = host:port` на `ip:port` (go-ядро принимает только IP-литералы).
 */
object EndpointResolver {
    private val endpointLine = Regex("""^(\s*Endpoint\s*=\s*)(.+?)\s*$""", RegexOption.IGNORE_CASE)
    private val ipv4Literal = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    fun extractEndpoint(wgConfig: String): String {
        for (line in wgConfig.lineSequence()) {
            val trimmed = line.substringBefore('#').trim()
            val match = endpointLine.matchEntire(trimmed) ?: continue
            return match.groupValues[2].trim()
        }
        return ""
    }

    fun extractMtu(wgConfig: String, defaultMtu: Int = 1280): Int {
        val mtuRegex = Regex("""^\s*MTU\s*=\s*(\d+)\s*$""", RegexOption.IGNORE_CASE)
        for (line in wgConfig.lineSequence()) {
            val trimmed = line.substringBefore('#').trim()
            val match = mtuRegex.matchEntire(trimmed) ?: continue
            return match.groupValues[1].toIntOrNull()?.takeIf { it in 576..1500 } ?: defaultMtu
        }
        return defaultMtu
    }

    fun resolveEndpoints(
        wgConfig: String,
        lookup: (String) -> Array<InetAddress> = { host -> InetAddress.getAllByName(host) }
    ): String = wgConfig.lineSequence().joinToString("\n") { rawLine ->
        val commentIdx = rawLine.indexOf('#')
        val codePart = if (commentIdx >= 0) rawLine.substring(0, commentIdx) else rawLine
        val commentPart = if (commentIdx >= 0) rawLine.substring(commentIdx) else ""
        val trailingWs = codePart.takeLastWhile { it.isWhitespace() }
        val match = endpointLine.matchEntire(codePart) ?: return@joinToString rawLine

        val prefix = match.groupValues[1]
        val value = match.groupValues[2].trim()
        val (host, port) = splitHostPort(value) ?: return@joinToString rawLine

        if (isIpLiteral(host)) return@joinToString rawLine

        val addrs = lookup(host)
        val picked = addrs.firstOrNull { it is Inet4Address }
            ?: addrs.firstOrNull { it is Inet6Address }
            ?: return@joinToString rawLine
        val ipText = picked.hostAddress ?: return@joinToString rawLine
        val formattedHost = if (':' in ipText) "[$ipText]" else ipText
        "$prefix$formattedHost:$port$trailingWs$commentPart"
    }

    internal fun splitHostPort(endpoint: String): Pair<String, String>? {
        val trimmed = endpoint.trim()
        return if (trimmed.startsWith("[")) {
            val close = trimmed.indexOf(']')
            if (close < 0 || close + 1 >= trimmed.length || trimmed[close + 1] != ':') return null
            val host = trimmed.substring(1, close)
            val port = trimmed.substring(close + 2)
            if (host.isBlank() || port.isBlank()) null else host to port
        } else {
            val colon = trimmed.lastIndexOf(':')
            if (colon <= 0 || colon + 1 >= trimmed.length) return null
            val host = trimmed.substring(0, colon)
            val port = trimmed.substring(colon + 1)
            if (':' in host || port.isBlank()) null else host to port
        }
    }

    internal fun isIpLiteral(host: String): Boolean {
        if (':' in host) return true
        if (!ipv4Literal.matches(host)) return false
        return host.split('.').all { it.toIntOrNull() in 0..255 }
    }
}
