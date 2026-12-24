package com.freeturn.app.domain.warp

import kotlin.random.Random

/**
 * Константы и пресеты, соответствующие генератору https://warp-generation-config.github.io/.
 */
object WarpPresets {
    val ENDPOINTS: List<String> = listOf(
        "https://warp-workers.warp-api.cfd",
        "https://warp-sub.warp-api.cfd",
        "https://warp-vercel-chi.warp-api.cfd",
        "https://warp-vercel-murex.warp-api.cfd",
        "https://warp-netlify.warp-api.cfd"
    )

    const val CLIENT_HEADER_NAME = "X-Client"
    const val CLIENT_HEADER_VALUE = "WARP"
    const val FETCH_TIMEOUT_MS = 5000

    val PORTS: List<Int> = listOf(
        500, 854, 859, 864, 878, 880, 890, 891, 894, 903, 908, 928, 934, 939, 942, 943, 945, 946,
        955, 968, 987, 988, 1002, 1010, 1014, 1018, 1070, 1074, 1180, 1387, 1701, 1843, 2371, 2408,
        2506, 3138, 3476, 3581, 3854, 4177, 4198, 4233, 4500, 5279, 5956, 7103, 7152, 7156, 7281,
        7559, 8319, 8742, 8854, 8886
    )

    val DEFAULT_CF_PREFIXES: List<String> = listOf(
        "162.159.192.",
        "162.159.195.",
        "engage.cloudflareclient.com",
        "8.6.112.",
        "8.34.70.",
        "8.34.146.",
        "8.35.211.",
        "8.39.125.",
        "8.39.204.",
        "8.39.214.",
        "8.47.69.",
        "188.114.96.",
        "188.114.97.",
        "188.114.98.",
        "188.114.99."
    )

    val WIRESOCK_DOMAINS: List<String> = listOf(
        "akbars.ru", "babyblog.ru", "deepseek.com", "dnevnik.ru", "edimdoma.ru", "is74.ru",
        "ivi.ru", "kopilkaurokov.ru", "naked-science.ru", "nplus1.ru", "obrazovaka.ru", "pypi.org",
        "sdamgia.ru", "skyeng.ru", "uchi.ru", "videouroki.net", "cdnjs.cloudflare.com",
        "speed.cloudflare.com", "cloudflare.com", "microsoft.com", "youtube.com", "apple.com",
        "mail.ru", "ozon.ru", "dzen.ru", "wikipedia.org", "yandex.ru", "4pda.to",
        "cloudflare-dns.com", "vimeo.com", "chatgpt.com", "openai.com", "sourceforge.net",
        "hcaptcha.com", "claude.ai", "claude.com", "jquery.com", "grok.com"
    )

    const val EXCLUDE_LAN_ALLOWED_IPS =
        "1.0.0.0/8, 2.0.0.0/7, 4.0.0.0/6, 8.0.0.0/7, 11.0.0.0/8, 12.0.0.0/6, 16.0.0.0/4, " +
            "32.0.0.0/3, 64.0.0.0/3, 96.0.0.0/4, 112.0.0.0/5, 120.0.0.0/6, 124.0.0.0/7, " +
            "126.0.0.0/8, 128.0.0.0/3, 160.0.0.0/5, 168.0.0.0/8, 169.0.0.0/9, 169.128.0.0/10, " +
            "169.192.0.0/11, 169.224.0.0/12, 169.240.0.0/13, 169.248.0.0/14, 169.252.0.0/15, " +
            "169.255.0.0/16, 170.0.0.0/7, 172.0.0.0/12, 172.32.0.0/11, 172.64.0.0/10, " +
            "172.128.0.0/9, 173.0.0.0/8, 174.0.0.0/7, 176.0.0.0/4, 192.0.0.0/9, 192.128.0.0/11, " +
            "192.160.0.0/13, 192.169.0.0/16, 192.170.0.0/15, 192.172.0.0/14, 192.176.0.0/12, " +
            "192.192.0.0/10, 193.0.0.0/8, 194.0.0.0/7, 196.0.0.0/6, 200.0.0.0/5, 208.0.0.0/4, " +
            "224.0.0.0/4, ::/1, 8000::/2, c000::/3, e000::/4, f000::/5, f800::/6, fe00::/9, " +
            "fec0::/10, ff00::/8"

    const val AWG_M1_I1 =
        "I1 = <b 0xc5000000010826d86f66ad7ce163000044d0281711d7710685a10bafa4d241fe2c9bf06b04d7" +
            "0fe08bf8179abba90d0b6a9669fe8afae5600934c2da89bcbd3c5546914323abe59e17963d18214487" +
            "c24351a70f9e249d46481879825301cd0e271277d7461827f2237b6ddfda7becd1402ab7520c61bf00" +
            "089f5539dea5080f287906faa23ca79ed139baa90ca7362038477e9947194c2e7285e649bd4072f5ca" +
            "ad7a09e18ccac98a8e5d128ceb389274ec4ec83ad2df56c7bcf6f31ac46915a7d793983af1a09e7c14" +
            "857efcd67f66b7c6c7caec9bfb94ce69eda984acf7d03418ffde28dfc83564b0fbd9c87da81a7c3a7d" +
            "92aefb99ce6b839fb034c68f35b5c9a1c65d14e1db5d8431224f4fc46f2ff65805c69d4e6fd63b7980" +
            "a938f6338ab4f5716b17730e718128fd03023cbe67e8a2333a65b9136a1a546070f62e202cd65b000f" +
            "a46d8c78161fc13d231c336116bc13bcc6af8b1bce505cb47541b0b4e92ba9bc6fc1e33be808d39c97" +
            "d21722cb6d13a24ab2438c6527495bded7173337a96db10e7c7cb0dff3855dba80665ff5a8f371d4d4" +
            "dcb8bfbc5d51c9c882b21381c0c18b95e5372138a4c21d52255528ce197fbeb16e2d582a47cc9e19bd" +
            "b50ac8df0c8984a0b302bb6e3076c26532d264a73bd3fb169d16b0ce290ed1ccb0b7b8f9030e6631dd" +
            "eb5f26c69a115c89535bdacb2ce8b452d1ced9f9a89c36592bfabf4d7d037f7ed1acc846e42a7649d2" +
            "abe188b10a8f3bd5b85b22b0509cb4f5ce0d43895ce52b4ca13828210ef6cf71f6cd3b6372a54ee2a4" +
            "9c7eee576b79f9dec4547fe91fc156d57ab0ccbfd727ebe0a825e22ce4c1a002b148481e9654db6cd5" +
            "3b1c24a690772e23dcf5a4c5a4fb955adfc0532d7ca36ab577929db56865b1ecb89667f5289ff0a982" +
            "4d4c28045b95c06edae09429d80d2d2badc30a19acbe7e82a56ba99fb3e3238ee1e72a2445910be5d2" +
            "8b59337194b29256288c3ad2808f435dd46bebd9b0ccd1e7c4d0f8df811c80baa0d2f6b351e7933084" +
            "98bc30e5dbcab406e23776e22d97ce4ab5e963d0676e376baa13ae43d25c0d3bea1b4798afabadd787" +
            "09768b9de5deba8217d744f5958d44cacf42d7ea3733375df16cded5701c6c8e8db8416c440aa1cb5d" +
            "b684a1a4f39e24038b90ddd35b1e5fa2c10a79180023c81b4e6bdcce0ed63357005e180b1312e5d4b3" +
            "3d292ca2e9bdbbae747ba15b4fc17e79d01b0c9329d201d5a64f7967832b67a8c673ca8f125c12be31" +
            "d4fc22104f3e0621fa50ccc228d6bb688c3d2deb56ce547a700100b010d84d90878dc51fe67247e732" +
            "ec6db944c6cec4b1608d71b0f8d471772bde6a153768fe53c9d2bf5a33630e8bdddffe8ae90ce852fb" +
            "5263bd6a61df140b0fe114cca39a292e82ef0a7e4f4638b999e465e22c875bbd0310e275bb70e4f66d" +
            "8da235d93011208d7dec3ead4e826d53518b53b600d30fc40ba74ebff0f6e5b99756f594827b4c18fa" +
            "54d7840156b485d1c4246a78fea594fad626fb6fb7a40ecb6e3a4957a051a43bdd34ffb576dea0c55b" +
            "7227df74bdd71ad9f2e28b24bee3aaafe8123f1794e7b9d67093fc1bea931f54453d9e8ceec8d56805" +
            "2d99a1cb2ab051ff496eaa4122156a8dd261a9da2db64c0e9555ac657794c9ff46e6c3eb7ea57dfd76" +
            "2033fc094e2449baf2ae5772829d0cadd95565c74015ced5bc1d559c99ec28e2799e47f0a53589cc93" +
            "6ce094f5e18fccd7c97ad8cff05346cf5588cbb7afa1e3>"

    const val AWG_M3_I1_I2 =
        "I1 = <b 0x494e56495445207369703a626f624062696c6f78692e636f6d205349502f322e300d0a5669613" +
            "a205349502f322e302f55445020706333332e61746c616e74612e636f6d3b6272616e63683d7a39684" +
            "734624b3737366173646864730d0a4d61782d466f7277617264733a2037300d0a546f3a20426f62203" +
            "c7369703a626f624062696c6f78692e636f6d3e0d0a46726f6d3a20416c696365203c7369703a616c6" +
            "963654061746c616e74612e636f6d3e3b7461673d313932383330313737340d0a43616c6c2d49443a2" +
            "0613834623463373665363637313040706333332e61746c616e74612e636f6d0d0a435365713a20333" +
            "13431353920494e564954450d0a436f6e746163743a203c7369703a616c69636540706333332e61746" +
            "c616e74612e636f6d3e0d0a436f6e74656e742d547970653a206170706c69636174696f6e2f7364700" +
            "d0a436f6e74656e742d4c656e6774683a20300d0a0d0a>\n" +
            "I2 = <b 0x5349502f322e302031303020547279696e670d0a5669613a205349502f322e302f554450207" +
            "06333332e61746c616e74612e636f6d3b6272616e63683d7a39684734624b3737366173646864730d0" +
            "a4d61782d466f7277617264733a2037300d0a546f3a20426f62203c7369703a626f624062696c6f786" +
            "92e636f6d3e0d0a46726f6d3a20416c696365203c7369703a616c6963654061746c616e74612e636f6" +
            "d3e3b7461673d313932383330313737340d0a43616c6c2d49443a20613834623463373665363637313" +
            "040706333332e61746c616e74612e636f6d0d0a435365713a2033313431353920494e564954450d0a4" +
            "36f6e746163743a203c7369703a616c69636540706333332e61746c616e74612e636f6d3e0d0a436f6" +
            "e74656e742d547970653a206170706c69636174696f6e2f7364700d0a436f6e74656e742d4c656e677" +
            "4683a20300d0a0d0a>"

    fun randomEndpoint(server: WarpServer, random: Random = Random.Default): String {
        val port = PORTS[random.nextInt(PORTS.size)]
        if (server == WarpServer.DEFAULT) {
            val prefix = DEFAULT_CF_PREFIXES[random.nextInt(DEFAULT_CF_PREFIXES.size)]
            return if (prefix == "engage.cloudflareclient.com") {
                "$prefix:$port"
            } else {
                val lastOctet = random.nextInt(1, 11)
                "$prefix$lastOctet:$port"
            }
        }
        return "${server.host}:$port"
    }
}

enum class WarpServer(val id: String, val label: String, val host: String?, val prefix: String) {
    DEFAULT("def", "Cloudflare (Auto)", null, ""),
    PL("PL", "PL (Poland)", "pl.llimonix.pw", "pl"),
    DE("DE", "DE (Germany)", "de.llimonix.pw", "de"),
    NL("NL", "NL (Netherlands)", "nl.llimonix.pw", "nl"),
    FL("FL", "FI (Finland)", "fi.llimonix.pw", "fl"),
    EE("EE", "EE (Estonia)", "ee.llimonix.pw", "ee"),
    LV("LV", "LV (Latvia)", "lv.llimonix.pw", "lv"),
    RU("RU", "RU (Russia)", "ru0.llimonix.pw", "ru"),
    LTE_PL("ltePL", "LTE PL", "tel.pl.llimonix.pw", "LTEp"),
    LTE_FL("lteFL", "LTE FI", "tel.fi.llimonix.pw", "LTEf"),
    LTE_DE("lteDE", "LTE DE", "tel.de.llimonix.pw", "LTEd")
}

enum class WarpDns(val id: String, val label: String, val servers: String, val prefix: String) {
    CF("cf", "1.1.1.1 (Cloudflare)", "1.1.1.1, 1.0.0.1, 2606:4700:4700::1111, 2606:4700:4700::1001", ""),
    GOOGLE("google", "8.8.8.8 (Google)", "8.8.8.8, 8.8.4.4, 2001:4860:4860::8888, 2001:4860:4860::8844", ""),
    MALW("malw", "dns.malw.link", "179.254.166.171, 164.5.224.81, 2a12:bec4:1bb0:27dd::2, 2a13:82c0:0:d::3", "mlw"),
    BEZMEZHAU("bezmezhau", "bezmezhau.com", "143.20.64.55, 31.58.216.201", "bzm"),
    GEOHIDE("geohide", "geohide.ru", "37.221.93.141, 37.221.93.128, 45.13.237.213, 31.25.239.132, 143.20.64.192", "ghd"),
    GEODEMA("geodema", "dns.geodema.love", "2.27.169.10, 2.27.169.11", "gdm");

    fun forIpv6(includeIpv6: Boolean): String = if (includeIpv6) {
        servers
    } else {
        servers.split(",").map { it.trim() }.filterNot { ':' in it }.joinToString(", ")
    }
}

enum class WarpAwgMode(val version: Int, val label: String) {
    M1(1, "AWGm1 (QUIC)"),
    M2(2, "AWGm2 (QUIC SNI)"),
    M3(3, "AWGm3 (SIP)")
}

data class WarpAwg3Options(
    val enabled: Boolean = false,
    val contentPaddingAddition: String = "27-97",
    val rekeyAfterTime: String = "116-131",
    val rekeyTimeout: String = "6-9",
    val rejectAfterTime: String = "171-196",
    val keepaliveTimeout: String = "9-16",
    val maxHandshakeAttempts: String = "18-26"
)

data class WarpAwg31Options(
    val enabled: Boolean = false,
    val randomTrailers: Boolean = false,
    val disableCookies: Boolean = false
)

data class WarpGenerationOptions(
    val mode: WarpAwgMode = WarpAwgMode.M2,
    val server: WarpServer = WarpServer.DEFAULT,
    val dns: WarpDns = WarpDns.CF,
    val mtu: Int = 1280,
    val enableIpv6: Boolean = true,
    val enableKeepalive: Boolean = false,
    val keepaliveSeconds: Int = 25,
    val excludeLan: Boolean = false,
    val customSni: String = "",
    val awg3: WarpAwg3Options = WarpAwg3Options(),
    val awg31: WarpAwg31Options = WarpAwg31Options(),
    val forceRefreshKeys: Boolean = false
)
