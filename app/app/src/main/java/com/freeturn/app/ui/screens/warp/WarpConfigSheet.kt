@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package com.freeturn.app.ui.screens.warp

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.freeturn.app.R
import com.freeturn.app.domain.warp.GeneratedWarpConfig
import com.freeturn.app.domain.warp.WarpAwg31Options
import com.freeturn.app.domain.warp.WarpAwg3Options
import com.freeturn.app.domain.warp.WarpAwgMode
import com.freeturn.app.domain.warp.WarpConfigGenerator
import com.freeturn.app.domain.warp.WarpDns
import com.freeturn.app.domain.warp.WarpGenerationOptions
import com.freeturn.app.domain.warp.WarpServer
import com.freeturn.app.ui.theme.Spacing
import kotlinx.coroutines.launch

/**
 * Общий лист автогенерации WARP-конфига (https://warp-generation-config.github.io/).
 * Переиспользуется во вкладке AmneziaWG и в карточке WG-туннеля внутри FreeTurn.
 */
@Composable
fun WarpConfigSheet(
    generator: WarpConfigGenerator = remember { WarpConfigGenerator() },
    onGenerated: (GeneratedWarpConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(WarpAwgMode.M2) }
    var server by remember { mutableStateOf(WarpServer.DEFAULT) }
    var dns by remember { mutableStateOf(WarpDns.CF) }
    var mtuText by rememberSaveable { mutableStateOf("1280") }
    var enableIpv6 by rememberSaveable { mutableStateOf(true) }
    var enableKeepalive by rememberSaveable { mutableStateOf(false) }
    var keepaliveText by rememberSaveable { mutableStateOf("25") }
    var excludeLan by rememberSaveable { mutableStateOf(false) }
    var customSni by rememberSaveable { mutableStateOf("") }
    var forceRefresh by rememberSaveable { mutableStateOf(false) }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }

    var awg3Enabled by rememberSaveable { mutableStateOf(false) }
    var cpa by rememberSaveable { mutableStateOf("27-97") }
    var rkat by rememberSaveable { mutableStateOf("116-131") }
    var rt by rememberSaveable { mutableStateOf("6-9") }
    var rat by rememberSaveable { mutableStateOf("171-196") }
    var kt by rememberSaveable { mutableStateOf("9-16") }
    var mha by rememberSaveable { mutableStateOf("18-26") }

    var awg31Enabled by rememberSaveable { mutableStateOf(false) }
    var randomTrailers by rememberSaveable { mutableStateOf(false) }
    var disableCookies by rememberSaveable { mutableStateOf(false) }

    var loading by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = { if (!loading) onDismiss() },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Text(
                text = stringResource(R.string.warp_sheet_title),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = stringResource(R.string.warp_sheet_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Пресет маскировки AWGm1 / AWGm2 / AWGm3
            Text(stringResource(R.string.warp_mode_label), style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                WarpAwgMode.entries.forEach { item ->
                    FilterChip(
                        selected = mode == item,
                        onClick = { mode = item },
                        enabled = !loading,
                        label = { Text(item.label) }
                    )
                }
            }

            // Сервер / локация
            Text(stringResource(R.string.warp_server_label), style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                WarpServer.entries.forEach { item ->
                    FilterChip(
                        selected = server == item,
                        onClick = { server = item },
                        enabled = !loading,
                        label = { Text(item.label) }
                    )
                }
            }

            // DNS
            Text(stringResource(R.string.warp_dns_label), style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                WarpDns.entries.forEach { item ->
                    FilterChip(
                        selected = dns == item,
                        onClick = { dns = item },
                        enabled = !loading,
                        label = { Text(item.label) }
                    )
                }
            }

            if (mode == WarpAwgMode.M2) {
                OutlinedTextField(
                    value = customSni,
                    onValueChange = { customSni = it },
                    label = { Text(stringResource(R.string.warp_sni_label)) },
                    placeholder = { Text("cloudflare.com") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !loading
                )
            }

            // Основные переключатели
            SwitchOptionRow(
                title = stringResource(R.string.warp_ipv6_label),
                checked = enableIpv6,
                enabled = !loading,
                onCheckedChange = { enableIpv6 = it }
            )
            SwitchOptionRow(
                title = stringResource(R.string.warp_exclude_lan_label),
                checked = excludeLan,
                enabled = !loading,
                onCheckedChange = { excludeLan = it }
            )
            SwitchOptionRow(
                title = stringResource(R.string.warp_keepalive_label),
                checked = enableKeepalive,
                enabled = !loading,
                onCheckedChange = { enableKeepalive = it }
            )
            if (enableKeepalive) {
                OutlinedTextField(
                    value = keepaliveText,
                    onValueChange = { keepaliveText = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.warp_keepalive_seconds)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !loading
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = mtuText,
                    onValueChange = { mtuText = it.filter(Char::isDigit) },
                    label = { Text("MTU") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    enabled = !loading
                )
                TextButton(
                    onClick = { showAdvanced = !showAdvanced },
                    enabled = !loading
                ) {
                    Text(
                        stringResource(
                            if (showAdvanced) R.string.warp_hide_advanced
                            else R.string.warp_show_advanced
                        )
                    )
                }
            }

            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SwitchOptionRow(
                        title = stringResource(R.string.warp_refresh_keys_label),
                        checked = forceRefresh,
                        enabled = !loading,
                        onCheckedChange = { forceRefresh = it }
                    )
                    SwitchOptionRow(
                        title = "AWG 3.0",
                        checked = awg3Enabled,
                        enabled = !loading,
                        onCheckedChange = { awg3Enabled = it }
                    )
                    if (awg3Enabled) {
                        RangePairRow("ContentPaddingAddition", cpa, { cpa = it }, "RekeyAfterTime", rkat, { rkat = it }, !loading)
                        RangePairRow("RekeyTimeout", rt, { rt = it }, "RejectAfterTime", rat, { rat = it }, !loading)
                        RangePairRow("KeepaliveTimeout", kt, { kt = it }, "MaxHandshakeAttempts", mha, { mha = it }, !loading)
                    }
                    SwitchOptionRow(
                        title = "AWG 3.1",
                        checked = awg31Enabled,
                        enabled = !loading,
                        onCheckedChange = { awg31Enabled = it }
                    )
                    if (awg31Enabled) {
                        SwitchOptionRow(
                            title = "RandomTrailers",
                            checked = randomTrailers,
                            enabled = !loading,
                            onCheckedChange = { randomTrailers = it }
                        )
                        SwitchOptionRow(
                            title = "DisableCookies",
                            checked = disableCookies,
                            enabled = !loading,
                            onCheckedChange = { disableCookies = it }
                        )
                    }
                }
            }

            statusText?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            errorText?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    loading = true
                    errorText = null
                    statusText = null
                    val opts = WarpGenerationOptions(
                        mode = mode,
                        server = server,
                        dns = dns,
                        mtu = mtuText.toIntOrNull()?.coerceIn(576, 1500) ?: 1280,
                        enableIpv6 = enableIpv6,
                        enableKeepalive = enableKeepalive,
                        keepaliveSeconds = keepaliveText.toIntOrNull()?.takeIf { it > 0 } ?: 25,
                        excludeLan = excludeLan,
                        customSni = customSni,
                        awg3 = WarpAwg3Options(
                            enabled = awg3Enabled,
                            contentPaddingAddition = cpa,
                            rekeyAfterTime = rkat,
                            rekeyTimeout = rt,
                            rejectAfterTime = rat,
                            keepaliveTimeout = kt,
                            maxHandshakeAttempts = mha
                        ),
                        awg31 = WarpAwg31Options(
                            enabled = awg31Enabled,
                            randomTrailers = randomTrailers,
                            disableCookies = disableCookies
                        ),
                        forceRefreshKeys = forceRefresh
                    )
                    scope.launch {
                        try {
                            val result = generator.generate(opts) { index, total, _ ->
                                statusText = "Endpoint $index / $total..."
                            }
                            onGenerated(result)
                            onDismiss()
                        } catch (e: Exception) {
                            errorText = e.message ?: "Failed to generate WARP config"
                        } finally {
                            loading = false
                        }
                    }
                },
                enabled = !loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(stringResource(R.string.warp_generating))
                } else {
                    Icon(painterResource(R.drawable.bolt_24px), contentDescription = null)
                    Spacer(Modifier.width(Spacing.sm))
                    Text(stringResource(R.string.warp_generate_btn))
                }
            }

            Spacer(Modifier.height(Spacing.sm))
        }
    }
}

@Composable
private fun SwitchOptionRow(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
private fun RangePairRow(
    label1: String,
    value1: String,
    onValue1: (String) -> Unit,
    label2: String,
    value2: String,
    onValue2: (String) -> Unit,
    enabled: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        OutlinedTextField(
            value = value1,
            onValueChange = onValue1,
            label = { Text(label1, maxLines = 1) },
            modifier = Modifier.weight(1f),
            singleLine = true,
            enabled = enabled
        )
        OutlinedTextField(
            value = value2,
            onValueChange = onValue2,
            label = { Text(label2, maxLines = 1) },
            modifier = Modifier.weight(1f),
            singleLine = true,
            enabled = enabled
        )
    }
}
