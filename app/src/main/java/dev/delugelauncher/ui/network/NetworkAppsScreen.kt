// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.network

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.delugelauncher.R
import dev.delugelauncher.data.AppInfo
import dev.delugelauncher.data.NetworkMode
import dev.delugelauncher.data.NetworkStatus
import dev.delugelauncher.ui.common.AppIcon

/**
 * The per-app firewall: one switch for the whole feature, two policy switches, then every
 * installed app with its own switch.
 *
 * The list is not the truth. A row that was written but not read back says "pending", and a
 * row whose answer could not be parsed says "unconfirmed", because a clean exit code from the
 * shell is not the same as a package being offline.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkAppsScreen(
    allApps: List<AppInfo>,
    blocked: Set<String>,
    applied: Set<String>,
    pending: Set<String>,
    unknown: Set<String>,
    protectedPackages: Set<String>,
    status: NetworkStatus,
    mode: NetworkMode,
    blockNewApps: Boolean,
    blockFreeze: Boolean,
    iconSizeDp: Int,
    onBack: () -> Unit,
    onSetMode: (NetworkMode) -> Unit,
    onSetBlocked: (AppInfo, Boolean) -> Unit,
    onSetBlockNewApps: (Boolean) -> Unit,
    onSetBlockFreeze: (Boolean) -> Unit,
    onSync: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showSystem by rememberSaveable { mutableStateOf(true) }
    val rows = NetworkUi.rows(
        apps = allApps,
        blocked = blocked,
        applied = applied,
        pending = pending,
        unknown = unknown,
        protectedPackages = protectedPackages,
        query = query,
        showSystem = showSystem,
    )
    val on = mode.enabled
    val usable = status.available && on

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.network_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
        ) {
            item {
                Card(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.network_firewall),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    stringResource(R.string.network_firewall_detail),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = on,
                                enabled = status.available,
                                onCheckedChange = { checked ->
                                    onSetMode(if (checked) NetworkMode.BLACKLIST else NetworkMode.OFF)
                                },
                            )
                        }
                        when {
                            !status.supported -> Note(stringResource(R.string.network_unsupported))
                            !status.available -> Note(stringResource(R.string.network_needs_access))
                            on -> {
                                Text(
                                    statusLine(status),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                SwitchRow(
                                    label = stringResource(R.string.network_block_new_apps),
                                    detail = stringResource(R.string.network_block_new_apps_detail),
                                    checked = blockNewApps,
                                    onCheckedChange = onSetBlockNewApps,
                                )
                                SwitchRow(
                                    label = stringResource(R.string.network_block_freeze),
                                    detail = stringResource(R.string.network_block_freeze_detail),
                                    checked = blockFreeze,
                                    onCheckedChange = onSetBlockFreeze,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        stringResource(R.string.network_reboot_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = onSync) {
                                        Text(stringResource(R.string.network_sync))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    singleLine = true,
                    label = { Text(stringResource(R.string.network_search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                )
            }
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { showSystem = !showSystem }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.network_show_system),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = showSystem, onCheckedChange = { showSystem = it })
                }
                HorizontalDivider()
            }
            if (rows.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.network_empty),
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(rows, key = { it.packageName }) { row ->
                NetworkAppRow(
                    row = row,
                    iconSizeDp = iconSizeDp,
                    enabled = usable,
                    onSetBlocked = { onSetBlocked(row.app, it) },
                )
            }
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun statusLine(status: NetworkStatus): String {
    val context = androidx.compose.ui.platform.LocalContext.current
    val parts = buildList {
        if (status.applied.isNotEmpty()) {
            add(context.getString(R.string.network_status_applied, status.applied.size))
        }
        if (status.pending.isNotEmpty()) {
            add(context.getString(R.string.network_status_pending, status.pending.size))
        }
        if (status.unknown.isNotEmpty()) {
            add(context.getString(R.string.network_status_unknown, status.unknown.size))
        }
        if (isEmpty()) add(context.getString(R.string.network_status_none))
    }
    return parts.joinToString(" · ")
}

@Composable
private fun SwitchRow(
    label: String,
    detail: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun NetworkAppRow(
    row: NetworkRow,
    iconSizeDp: Int,
    enabled: Boolean,
    onSetBlocked: (Boolean) -> Unit,
) {
    val state = row.state
    val protected = state == NetworkRowState.PROTECTED
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppIcon(row.app, iconSizeDp)
        Column(Modifier.weight(1f)) {
            Text(
                row.app.label,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                when (state) {
                    NetworkRowState.PROTECTED -> stringResource(R.string.network_state_protected)
                    NetworkRowState.BLOCKED -> stringResource(R.string.network_state_blocked)
                    NetworkRowState.PENDING -> stringResource(R.string.network_state_pending)
                    NetworkRowState.UNKNOWN -> stringResource(R.string.network_state_unknown)
                    NetworkRowState.ALLOWED -> stringResource(R.string.network_state_allowed)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (state == NetworkRowState.BLOCKED) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        Switch(
            checked = row.blocked,
            enabled = enabled && !protected,
            onCheckedChange = onSetBlocked,
        )
    }
}
