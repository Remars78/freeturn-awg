@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package com.freeturn.app.ui.screens.awg

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.VpnService
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.freeturn.app.R
import com.freeturn.app.data.awg.AwgProfile
import com.freeturn.app.data.awg.AwgProfileSource
import com.freeturn.app.data.config.AccessProtocol
import com.freeturn.app.domain.proxy.ProxyPhase
import com.freeturn.app.ui.screens.splittunnel.SplitTunnelModal
import com.freeturn.app.ui.screens.warp.WarpConfigSheet
import com.freeturn.app.ui.theme.Spacing
import com.freeturn.app.ui.theme.extendedColorScheme
import com.freeturn.app.viewmodel.awg.AwgViewModel
import com.freeturn.app.viewmodel.server.ServerConfigViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun AwgScreen(
    awgViewModel: AwgViewModel = koinViewModel(),
    serverConfigViewModel: ServerConfigViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val state by awgViewModel.uiState.collectAsStateWithLifecycle()
    val clientConfig by serverConfigViewModel.clientConfig.collectAsStateWithLifecycle()
    val activeProfile = state.activeProfile

    var showWarpSheet by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<AwgProfile?>(null) }
    var showSplitSheet by remember { mutableStateOf(false) }
    var pendingConnectId by remember { mutableStateOf<String?>(null) }

    val vpnPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingConnectId
        pendingConnectId = null
        if (result.resultCode == Activity.RESULT_OK && id != null) {
            awgViewModel.connect(id)
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                val displayName = uri.lastPathSegment
                    ?.substringAfterLast('/')
                    ?.substringBeforeLast('.')
                    .orEmpty()
                awgViewModel.saveProfile(null, displayName, content, AwgProfileSource.IMPORT)
            }
        }
    }

    fun startProfile(id: String) {
        val intent = VpnService.prepare(context)
        if (intent != null) {
            pendingConnectId = id
            vpnPermission.launch(intent)
        } else {
            awgViewModel.connect(id)
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.awg_tab_title)) },
                actions = {
                    IconButton(onClick = { showSplitSheet = true }) {
                        Icon(
                            painterResource(R.drawable.tune_24px),
                            contentDescription = stringResource(R.string.split_tunnel_title)
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            item {
                val isConnected = state.isDirectAwgActive && state.status.phase == ProxyPhase.Connected
                val isConnecting = state.isDirectAwgActive &&
                    (state.status.phase == ProxyPhase.Starting || state.status.phase == ProxyPhase.Connecting)
                val statusLabel = when {
                    isConnected -> stringResource(R.string.awg_status_connected)
                    isConnecting -> stringResource(R.string.awg_status_connecting)
                    state.status.phase == ProxyPhase.Error && state.status.directAwg ->
                        state.status.error.ifBlank { stringResource(R.string.awg_status_error) }
                    state.status.busy && !state.status.directAwg ->
                        stringResource(R.string.awg_freeturn_running_hint)
                    else -> stringResource(R.string.awg_status_disconnected)
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isConnected)
                            MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        Text(
                            text = activeProfile?.name ?: stringResource(R.string.awg_no_profile),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isConnected) MaterialTheme.extendedColorScheme.success
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.domainFilterEnabled) {
                            Text(
                                text = stringResource(R.string.awg_domain_bypass_active, state.bypassZones),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(Spacing.xs))
                        Button(
                            onClick = {
                                if (state.isDirectAwgActive) {
                                    awgViewModel.disconnect()
                                } else {
                                    activeProfile?.let { startProfile(it.id) }
                                        ?: run { showWarpSheet = true }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = if (state.isDirectAwgActive)
                                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            else ButtonDefaults.buttonColors()
                        ) {
                            Icon(
                                painterResource(
                                    if (state.isDirectAwgActive) R.drawable.stop_24px
                                    else R.drawable.play_arrow_24px
                                ),
                                contentDescription = null
                            )
                            Spacer(Modifier.width(Spacing.sm))
                            Text(
                                stringResource(
                                    when {
                                        state.isDirectAwgActive -> R.string.awg_disconnect
                                        activeProfile == null -> R.string.warp_generate_btn
                                        else -> R.string.awg_connect
                                    }
                                )
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Button(
                        onClick = { showWarpSheet = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(painterResource(R.drawable.bolt_24px), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(Spacing.xs))
                        Text(stringResource(R.string.awg_btn_warp), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { filePicker.launch("*/*") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(painterResource(R.drawable.cloud_download_24px), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(Spacing.xs))
                        Text(stringResource(R.string.awg_btn_import), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            editingProfile = null
                            showEditor = true
                        }
                    ) {
                        Icon(painterResource(R.drawable.add_24px), contentDescription = stringResource(R.string.awg_add_profile_title))
                    }
                }
            }

            if (state.profiles.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.awg_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = Spacing.lg)
                    )
                }
            } else {
                items(state.profiles, key = { it.id }) { profile ->
                    val selected = profile.id == activeProfile?.id
                    val isAwg = remember(profile.configText) {
                        AccessProtocol.of(profile.configText) == AccessProtocol.AWG
                    }
                    val badge = when {
                        profile.source == AwgProfileSource.WARP -> "WARP"
                        isAwg -> "AWG"
                        else -> "WG"
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { awgViewModel.selectProfile(profile.id) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected)
                                MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.md, vertical = Spacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { awgViewModel.selectProfile(profile.id) }
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = Spacing.xs)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                                    ) {
                                        Text(
                                            text = profile.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        SuggestionChip(
                                            onClick = { awgViewModel.selectProfile(profile.id) },
                                            label = { Text(badge, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                    if (profile.endpointHint.isNotBlank()) {
                                        Text(
                                            text = profile.endpointHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText(profile.name, profile.configText))
                                        Toast.makeText(context, R.string.awg_copied, Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(
                                        painterResource(R.drawable.content_copy_24px),
                                        contentDescription = stringResource(R.string.copy)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingProfile = profile
                                        showEditor = true
                                    }
                                ) {
                                    Icon(
                                        painterResource(R.drawable.edit_24px),
                                        contentDescription = stringResource(R.string.awg_edit)
                                    )
                                }
                                IconButton(onClick = { awgViewModel.deleteProfile(profile.id) }) {
                                    Icon(
                                        painterResource(R.drawable.delete_24px),
                                        contentDescription = stringResource(R.string.awg_delete)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(Spacing.xl)) }
        }
    }

    if (showWarpSheet) {
        WarpConfigSheet(
            generator = awgViewModel.warpGenerator,
            onGenerated = { awgViewModel.addWarpProfile(it) },
            onDismiss = { showWarpSheet = false }
        )
    }

    if (showEditor) {
        AwgProfileEditorDialog(
            initial = editingProfile,
            onSave = { name, conf ->
                awgViewModel.saveProfile(editingProfile?.id, name, conf)
                showEditor = false
            },
            onDismiss = { showEditor = false }
        )
    }

    if (showSplitSheet) {
        SplitTunnelModal(
            mode = clientConfig.splitTunnelMode,
            apps = clientConfig.splitTunnelApps,
            locked = false,
            domainFilterEnabled = clientConfig.domainFilterEnabled,
            bypassZones = clientConfig.bypassZones,
            bypassDomains = clientConfig.bypassDomains,
            onModeChange = { serverConfigViewModel.setSplitTunnelMode(it) },
            onAppsChange = { serverConfigViewModel.setSplitTunnelApps(it) },
            onDomainFilterEnabledChange = { serverConfigViewModel.setDomainFilterEnabled(it) },
            onBypassZonesChange = { serverConfigViewModel.setBypassZones(it) },
            onBypassDomainsChange = { serverConfigViewModel.setBypassDomains(it) },
            onDismiss = { showSplitSheet = false }
        )
    }
}
