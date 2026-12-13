package io.github.alissonjr98.mklist.ui.updater

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.updater.AppUpdater
import io.github.alissonjr98.mklist.domain.updater.UpdateChannel
import io.github.alissonjr98.mklist.domain.updater.UpdateError
import io.github.alissonjr98.mklist.domain.updater.UpdateUiState

@Composable
fun UpdateDialogHost(
    updater: AppUpdater,
    activity: Activity
) {
    val state by updater.state.collectAsStateWithLifecycle()

    // Dispara a instalacao nativa automaticamente assim que a atualizacao fica pronta (fluxo em 1 toque!)
    LaunchedEffect(state) {
        if (state is UpdateUiState.ReadyToInstall && updater.channel == UpdateChannel.GITHUB_RELEASES) {
            updater.triggerInstall(activity)
        }
    }

    // Quando o usuario volta das configuracoes apos liberar "Permitir desta fonte", ja continua automaticamente
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (state is UpdateUiState.NeedsInstallPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            activity.packageManager.canRequestPackageInstalls()
        ) {
            updater.triggerInstall(activity)
        }
    }

    when (val current = state) {
        is UpdateUiState.Available -> {
            AlertDialog(
                onDismissRequest = { updater.dismissUpdate() },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = {
                    Text(stringResource(R.string.updater_available_title, current.versionTag))
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = current.changelog.ifBlank {
                                stringResource(R.string.updater_default_changelog)
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = { updater.startDownload() }) {
                        Text(stringResource(R.string.updater_action_update))
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { updater.ignoreCurrentVersion() }) {
                            Text(stringResource(R.string.updater_action_ignore))
                        }
                        TextButton(onClick = { updater.dismissUpdate() }) {
                            Text(stringResource(R.string.updater_action_later))
                        }
                    }
                }
            )
        }
        is UpdateUiState.Downloading -> {
            AlertDialog(
                onDismissRequest = {},
                title = {
                    Text(stringResource(R.string.updater_downloading_title, current.versionTag))
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { current.progressPercent / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${current.progressPercent}%",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { updater.cancelDownload() }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            )
        }
        is UpdateUiState.VerifyingChecksum -> {
            AlertDialog(
                onDismissRequest = {},
                title = { Text(stringResource(R.string.updater_verifying_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = stringResource(R.string.updater_verifying_desc),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                confirmButton = {}
            )
        }
        is UpdateUiState.NeedsInstallPermission -> {
            AlertDialog(
                onDismissRequest = { updater.dismissUpdate() },
                title = { Text(stringResource(R.string.updater_permission_title)) },
                text = {
                    Text(
                        text = stringResource(R.string.updater_permission_message),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(onClick = { updater.triggerInstall(activity) }) {
                        Text(stringResource(R.string.updater_permission_action))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { updater.dismissUpdate() }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            )
        }
        is UpdateUiState.ReadyToInstall -> {
            // Para o flavor Google Play (modo flexivel), pede confirmacao para reiniciar o app
            if (updater.channel == UpdateChannel.GOOGLE_PLAY) {
                AlertDialog(
                    onDismissRequest = { updater.dismissUpdate() },
                    title = { Text(stringResource(R.string.updater_ready_title, current.versionTag)) },
                    text = {
                        Text(
                            text = stringResource(R.string.updater_ready_message),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    confirmButton = {
                        Button(onClick = { updater.triggerInstall(activity) }) {
                            Text(stringResource(R.string.updater_action_install))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { updater.dismissUpdate() }) {
                            Text(stringResource(R.string.updater_action_later))
                        }
                    }
                )
            }
        }
        else -> Unit
    }
}

@Composable
fun SettingsUpdateSection(
    updater: AppUpdater
) {
    val state by updater.state.collectAsStateWithLifecycle()
    val wifiOnly by updater.wifiOnly.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (updater.supportsWifiOnlySetting) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(
                        value = wifiOnly,
                        role = Role.Switch,
                        onValueChange = { updater.setWifiOnly(it) }
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.updater_wifi_only_title),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(R.string.updater_wifi_only_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = wifiOnly, onCheckedChange = null)
            }
        }

        if (updater.supportsManualCheck) {
            OutlinedButton(
                onClick = { updater.checkManually() },
                enabled = state !is UpdateUiState.Checking && state !is UpdateUiState.Downloading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(
                    text = stringResource(
                        if (state is UpdateUiState.Checking) R.string.updater_checking
                        else R.string.updater_check_button
                    )
                )
            }
        }

        when (val current = state) {
            UpdateUiState.UpToDate -> {
                Text(
                    text = stringResource(R.string.updater_up_to_date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            is UpdateUiState.Error -> {
                Text(
                    text = stringResource(current.error.toStringRes()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            else -> Unit
        }
    }
}

private fun UpdateError.toStringRes(): Int = when (this) {
    UpdateError.NO_INTERNET -> R.string.updater_error_no_internet
    UpdateError.RATE_LIMITED -> R.string.updater_error_rate_limited
    UpdateError.NO_RELEASE_FOUND -> R.string.updater_error_no_release
    UpdateError.MISSING_ASSETS -> R.string.updater_error_missing_assets
    UpdateError.INSUFFICIENT_STORAGE -> R.string.updater_error_storage
    UpdateError.WIFI_REQUIRED -> R.string.updater_error_wifi_required
    UpdateError.CHECKSUM_MISMATCH -> R.string.updater_error_checksum
    UpdateError.CANCELLED -> R.string.updater_error_cancelled
    UpdateError.UNKNOWN -> R.string.updater_error_unknown
}
