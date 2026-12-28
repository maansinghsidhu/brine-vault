package com.northfield.brinevault.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.brinevault.BuildConfig
import com.northfield.brinevault.R
import com.northfield.brinevault.domain.PhSafetyMonitor
import com.northfield.brinevault.ui.ActiveModal
import com.northfield.brinevault.ui.BrineUiEvent
import com.northfield.brinevault.ui.BrineVaultUiState
import com.northfield.brinevault.ui.theme.TabularMetricStyle

@Composable
fun VaultScreen(
    state: BrineVaultUiState,
    onEvent: (BrineUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onEvent(BrineUiEvent.ImportBackupUri(uri))
    }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.vault_title),
            style = MaterialTheme.typography.headlineSmall,
        )

        ProMembershipCard(state = state, onEvent = onEvent)

        CloudSyncCard(
            state = state,
            activity = activity,
            onEvent = onEvent,
        )

        PresetLibraryCard(state = state, onEvent = onEvent)

        StrainMatrixCard()

        ExportBackupCard(
            onExportCsv = { onEvent(BrineUiEvent.ExportCsv) },
            onExportJson = { onEvent(BrineUiEvent.ExportJson) },
            onImportJson = { importLauncher.launch(arrayOf("application/json", "*/*")) },
        )

        PreferencesCard(
            useDynamicColor = state.prefs.useDynamicColor,
            onToggleDynamic = { onEvent(BrineUiEvent.SetDynamicColor(it)) },
            onRequestNotifs = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onOpenPrivacy = {
                val url = "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#brine-vault"
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            },
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun ProMembershipCard(
    state: BrineVaultUiState,
    onEvent: (BrineUiEvent) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.vault_pro_card_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
            Button(
                onClick = { onEvent(BrineUiEvent.OpenModal(ActiveModal.PAYWALL)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vault_open_paywall_btn"),
            ) {
                Text(stringResource(R.string.ai_unlock_cta))
            }
            if (BuildConfig.DEBUG) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.vault_pro_preview_toggle),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = state.prefs.debugProPreview,
                        onCheckedChange = { onEvent(BrineUiEvent.SetDebugProPreview(it)) },
                        modifier = Modifier.testTag("vault_pro_preview_switch"),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CloudSyncCard(
    state: BrineVaultUiState,
    activity: Activity?,
    onEvent: (BrineUiEvent) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.vault_cloud_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = state.cloudAuth.userEmail ?: stringResource(R.string.vault_cloud_signed_out),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
            state.cloudAuth.syncStatusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.cloudAuth.isSignedIn) {
                    OutlinedButton(onClick = { onEvent(BrineUiEvent.SignOutCloud) }) {
                        Text(stringResource(R.string.vault_cloud_sign_out))
                    }
                } else if (activity != null) {
                    FilledTonalButton(
                        onClick = { onEvent(BrineUiEvent.SignInCloud(activity)) },
                    ) {
                        Text(stringResource(R.string.vault_cloud_sign_in))
                    }
                }
                Button(
                    onClick = { onEvent(BrineUiEvent.SyncCloudVault) },
                    modifier = Modifier.testTag("vault_sync_btn"),
                ) {
                    Text(stringResource(R.string.vault_cloud_sync_now))
                }
            }
        }
    }
}

@Composable
private fun PresetLibraryCard(
    state: BrineVaultUiState,
    onEvent: (BrineUiEvent) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.vault_presets_title),
                style = MaterialTheme.typography.titleMedium,
            )
            state.formulas.forEachIndexed { idx, preset ->
                if (idx > 0) HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = preset.title, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "${preset.defaultSalinityPercent}% · ${preset.defaultDays}d · ${preset.tempRangeC}",
                            style = TabularMetricStyle.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                    FilledTonalButton(onClick = { onEvent(BrineUiEvent.ApplyPreset(preset)) }) {
                        Text(stringResource(R.string.vault_presets_apply))
                    }
                }
            }
        }
    }
}

@Composable
private fun StrainMatrixCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.vault_analytics_title),
                style = MaterialTheme.typography.titleMedium,
            )
            PhSafetyMonitor.strainComparisonMatrix().forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = row.fermentType.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1.2f),
                    )
                    Text(
                        text = row.optimalTempC,
                        style = TabularMetricStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                        modifier = Modifier.weight(0.9f),
                    )
                    Text(
                        text = row.safePhTarget,
                        style = TabularMetricStyle.copy(color = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(0.8f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExportBackupCard(
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.vault_export_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onExportCsv,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vault_export_csv_btn"),
                ) {
                    Text(stringResource(R.string.vault_export_csv))
                }
                OutlinedButton(
                    onClick = onExportJson,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vault_export_json_btn"),
                ) {
                    Text(stringResource(R.string.vault_export_json))
                }
            }
            OutlinedButton(
                onClick = onImportJson,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.vault_import_json))
            }
        }
    }
}

@Composable
private fun PreferencesCard(
    useDynamicColor: Boolean,
    onToggleDynamic: (Boolean) -> Unit,
    onRequestNotifs: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.vault_dynamic_color_toggle),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = useDynamicColor,
                    onCheckedChange = onToggleDynamic,
                    modifier = Modifier.testTag("vault_dynamic_color_switch"),
                )
            }
            OutlinedButton(
                onClick = onRequestNotifs,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.vault_notifications_btn))
            }
            OutlinedButton(
                onClick = onOpenPrivacy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.vault_privacy_link))
            }
        }
    }
}
