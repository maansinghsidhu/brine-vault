package com.northfield.brinevault.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ExperimentalComposeUiApi
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.brinevault.R
import com.northfield.brinevault.data.local.FermentJarEntity
import com.northfield.brinevault.data.local.PhLogEntity
import com.northfield.brinevault.domain.BurpScheduleEngine
import com.northfield.brinevault.domain.FermentType
import com.northfield.brinevault.domain.PhSafetyMonitor
import com.northfield.brinevault.domain.PhSafetyStatus
import com.northfield.brinevault.ui.BrineUiEvent
import com.northfield.brinevault.ui.components.JarAcidificationCanvas
import com.northfield.brinevault.ui.theme.TabularMetricStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
fun JarDetailBottomSheet(
    jar: FermentJarEntity,
    phLogs: List<PhLogEntity>,
    onEvent: (BrineUiEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var showPhDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val currentDay = BurpScheduleEngine.dayNumber(jar.startedAtMillis, now)
    val fermentType = FermentType.entries.firstOrNull { it.name == jar.fermentType } ?: FermentType.KIMCHI
    val measuredByDay = phLogs.associate { it.dayNumber to it.phValue }
    val curve = remember(jar.id, phLogs.size, jar.ambientTempC) {
        PhSafetyMonitor.buildAcidificationCurve(
            fermentType = fermentType,
            ambientTempC = jar.ambientTempC,
            targetDays = jar.targetDays,
            measuredPhByDay = measuredByDay,
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .testTag("jar_detail_sheet_root")
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = jar.name,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = String.format(
                    Locale.US,
                    "%s · Day %d/%d · %.1f%% · %.1f g salt",
                    fermentType.displayName,
                    currentDay,
                    jar.targetDays,
                    jar.targetSalinityPercent,
                    jar.saltGrams,
                ),
                style = TabularMetricStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            )

            PhSafetyStatusBanner(currentPh = jar.currentPh)

            Text(
                text = stringResource(R.string.jar_detail_canvas_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.jar_detail_canvas_hint),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )

            JarAcidificationCanvas(
                curvePoints = curve,
                currentDay = currentDay,
                salinityPercent = jar.targetSalinityPercent,
                measuredDays = measuredByDay.keys,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onEvent(BrineUiEvent.RecordBurp(jar.id)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("jar_detail_burp_btn"),
                ) {
                    Icon(Icons.Outlined.Air, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.jar_burp_now))
                }
                FilledTonalButton(
                    onClick = { showPhDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("jar_detail_log_ph_btn"),
                ) {
                    Icon(Icons.Outlined.Science, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.jar_detail_log_ph))
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val label = buildShareLabel(jar, currentDay)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, label)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, jar.name))
                    },
                    modifier = Modifier.testTag("jar_detail_share_btn"),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.jar_detail_share_label))
                }

                OutlinedButton(
                    onClick = { onEvent(BrineUiEvent.ExportSafetyPdf(jar.id)) },
                    modifier = Modifier.testTag("jar_detail_pdf_btn"),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.jar_detail_export_pdf))
                }

                OutlinedButton(
                    onClick = { onEvent(BrineUiEvent.ToggleArchive(jar.id)) },
                ) {
                    Icon(Icons.Outlined.Archive, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.jar_detail_archive))
                }

                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("jar_detail_delete_btn"),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.jar_detail_delete))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showPhDialog) {
        LogPhDialog(
            onDismiss = { showPhDialog = false },
            onSave = { value, notes ->
                onEvent(BrineUiEvent.LogPh(jar.id, value, notes))
                showPhDialog = false
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.jar_detail_delete_confirm_title)) },
            text = {
                Column(modifier = Modifier.semantics { testTagsAsResourceId = true }) {
                    Text(stringResource(R.string.jar_detail_delete_confirm_body, jar.name))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onEvent(BrineUiEvent.DeleteJar(jar.id))
                    },
                ) {
                    Text(stringResource(R.string.common_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun PhSafetyStatusBanner(currentPh: Double?) {
    val status = PhSafetyMonitor.evaluate(currentPh)
    val labelRes = when (status) {
        PhSafetyStatus.SHELF_STABLE -> R.string.jar_ph_safe_shelf
        PhSafetyStatus.SAFE_ACIDIFIED -> R.string.jar_ph_safe_acid
        PhSafetyStatus.CAUTION_UNACIDIFIED -> R.string.jar_ph_caution
    }
    val containerColor = if (status == PhSafetyStatus.CAUTION_UNACIDIFIED) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val textColor = if (status == PhSafetyStatus.CAUTION_UNACIDIFIED) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelLarge.copy(color = textColor),
            modifier = Modifier.padding(12.dp),
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LogPhDialog(
    onDismiss: () -> Unit,
    onSave: (Double, String) -> Unit,
) {
    var phInput by remember { mutableStateOf("4.15") }
    var notesInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ph_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .semantics { testTagsAsResourceId = true }
                    .testTag("ph_dialog_root"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = phInput,
                    onValueChange = { phInput = it },
                    label = { Text(stringResource(R.string.ph_dialog_value_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ph_value_input"),
                )
                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it },
                    label = { Text(stringResource(R.string.ph_dialog_notes_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ph_notes_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = phInput.toDoubleOrNull()?.coerceIn(2.0, 8.0) ?: 4.2
                    onSave(value, notesInput)
                },
                modifier = Modifier.testTag("ph_save_btn"),
            ) {
                Text(stringResource(R.string.ph_dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

private fun buildShareLabel(jar: FermentJarEntity, day: Int): String = String.format(
    Locale.US,
    "BrineVault Batch: %s\nStyle: %s (%s)\nDay %d/%d · %.1f%% salt (%.1f g)\nLatest pH: %s",
    jar.name,
    jar.fermentType,
    jar.method,
    day,
    jar.targetDays,
    jar.targetSalinityPercent,
    jar.saltGrams,
    jar.currentPh?.let { String.format(Locale.US, "%.2f", it) } ?: "Pending",
)
