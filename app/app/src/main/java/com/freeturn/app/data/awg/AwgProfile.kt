package com.freeturn.app.data.awg

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
enum class AwgProfileSource { MANUAL, IMPORT, WARP }

@Serializable
data class AwgProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val configText: String,
    val source: AwgProfileSource = AwgProfileSource.MANUAL,
    val mtu: Int = 1280,
    val endpointHint: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

object AwgProfilesJson {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(profiles: List<AwgProfile>): String = json.encodeToString(profiles)

    fun decode(raw: String?): List<AwgProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<AwgProfile>>(raw) }
            .getOrDefault(emptyList())
    }
}
