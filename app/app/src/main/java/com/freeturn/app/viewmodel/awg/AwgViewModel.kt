package com.freeturn.app.viewmodel.awg

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freeturn.app.data.AppPreferences
import com.freeturn.app.data.awg.AwgProfile
import com.freeturn.app.data.awg.AwgProfileSource
import com.freeturn.app.domain.awg.EndpointResolver
import com.freeturn.app.domain.proxy.ProxyServiceLauncher
import com.freeturn.app.domain.proxy.ProxyStatus
import com.freeturn.app.domain.proxy.ProxyStore
import com.freeturn.app.domain.warp.GeneratedWarpConfig
import com.freeturn.app.domain.warp.WarpConfigGenerator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AwgUiState(
    val profiles: List<AwgProfile> = emptyList(),
    val activeProfileId: String? = null,
    val status: ProxyStatus = ProxyStatus(),
    val domainFilterEnabled: Boolean = false,
    val bypassZones: String = "",
    val bypassDomains: String = ""
) {
    val activeProfile: AwgProfile?
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()

    val isDirectAwgActive: Boolean
        get() = status.directAwg && status.busy
}

class AwgViewModel(
    private val prefs: AppPreferences,
    private val store: ProxyStore,
    private val launcher: ProxyServiceLauncher
) : ViewModel() {

    val warpGenerator = WarpConfigGenerator()

    val uiState: StateFlow<AwgUiState> = combine(
        prefs.awgProfilesFlow,
        prefs.activeAwgProfileIdFlow,
        store.status,
        prefs.clientConfigFlow
    ) { profiles, activeId, status, client ->
        AwgUiState(
            profiles = profiles,
            activeProfileId = activeId ?: profiles.firstOrNull()?.id,
            status = status,
            domainFilterEnabled = client.domainFilterEnabled,
            bypassZones = client.bypassZones,
            bypassDomains = client.bypassDomains
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AwgUiState())

    fun selectProfile(id: String) {
        viewModelScope.launch {
            prefs.setActiveAwgProfileId(id)
        }
    }

    fun addWarpProfile(generated: GeneratedWarpConfig) {
        val profile = AwgProfile(
            name = generated.name,
            configText = generated.configText,
            source = AwgProfileSource.WARP,
            mtu = EndpointResolver.extractMtu(generated.configText),
            endpointHint = generated.endpoint
        )
        viewModelScope.launch {
            prefs.upsertAwgProfile(profile, setActive = true)
        }
    }

    fun saveProfile(
        existingId: String?,
        name: String,
        configText: String,
        source: AwgProfileSource = AwgProfileSource.MANUAL
    ) {
        val trimmedConfig = configText.trim()
        if (trimmedConfig.isBlank()) return
        val existing = existingId?.let { id -> uiState.value.profiles.firstOrNull { it.id == id } }
        val endpoint = EndpointResolver.extractEndpoint(trimmedConfig)
        val mtu = EndpointResolver.extractMtu(trimmedConfig)
        val finalName = name.trim().ifBlank { endpoint.ifBlank { "AmneziaWG" } }
        val profile = if (existing != null) {
            existing.copy(
                name = finalName,
                configText = trimmedConfig,
                mtu = mtu,
                endpointHint = endpoint
            )
        } else {
            AwgProfile(
                name = finalName,
                configText = trimmedConfig,
                source = source,
                mtu = mtu,
                endpointHint = endpoint
            )
        }
        viewModelScope.launch {
            prefs.upsertAwgProfile(profile, setActive = true)
        }
    }

    fun deleteProfile(id: String) {
        viewModelScope.launch {
            if (uiState.value.isDirectAwgActive && uiState.value.activeProfile?.id == id) {
                launcher.stop()
            }
            prefs.deleteAwgProfile(id)
        }
    }

    fun connect(profileId: String) {
        launcher.startDirectAwg(profileId)
    }

    fun disconnect() {
        launcher.stop()
    }
}
