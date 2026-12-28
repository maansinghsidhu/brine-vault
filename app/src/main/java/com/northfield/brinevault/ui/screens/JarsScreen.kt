package com.northfield.brinevault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.brinevault.R
import com.northfield.brinevault.data.local.FermentJarEntity
import com.northfield.brinevault.domain.BurpScheduleEngine
import com.northfield.brinevault.domain.FermentType
import com.northfield.brinevault.domain.MilestoneFilter
import com.northfield.brinevault.domain.PhSafetyMonitor
import com.northfield.brinevault.domain.PhSafetyStatus
import com.northfield.brinevault.domain.SalinityCalculator
import com.northfield.brinevault.domain.SaltingMethod
import com.northfield.brinevault.ui.ActiveModal
import com.northfield.brinevault.ui.BrineUiEvent
import com.northfield.brinevault.ui.BrineVaultUiState
import com.northfield.brinevault.ui.theme.TabularMetricStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun JarsScreen(
    state: BrineVaultUiState,
    onEvent: (BrineUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            MilestoneRail(
                selected = state.selectedMilestone,
                counts = state.milestoneCounts,
                onSelect = { filter ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onEvent(BrineUiEvent.SelectMilestone(filter))
                },
            )
            when {
                state.jars.isEmpty() -> EmptyJarsState(onEvent = onEvent)
                state.filteredJars.isEmpty() -> FilteredEmptyState {
                    onEvent(BrineUiEvent.SelectMilestone(MilestoneFilter.ALL))
                }
                else -> JarGrid(
                    jars = state.filteredJars,
                    onOpen = { id -> onEvent(BrineUiEvent.OpenModal(ActiveModal.JAR_DETAIL, id)) },
                    onBurp = { id ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEvent(BrineUiEvent.RecordBurp(id))
                    },
                )
            }
        }
        FloatingActionButton(
            onClick = { onEvent(BrineUiEvent.OpenModal(ActiveModal.NEW_JAR)) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("new_jar_fab"),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.cd_new_jar_fab))
        }
    }
}

@Composable
private fun JarGrid(
    jars: List<FermentJarEntity>,
    onOpen: (String) -> Unit,
    onBurp: (String) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 164.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        itemsIndexed(jars, key = { _, jar -> jar.id }) { idx, jar ->
            JarCard(
                jar = jar,
                index = idx,
                onOpen = { onOpen(jar.id) },
                onBurp = { onBurp(jar.id) },
            )
        }
    }
}

@Composable
private fun MilestoneRail(
    selected: MilestoneFilter,
    counts: Map<MilestoneFilter, Int>,
    onSelect: (MilestoneFilter) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MilestoneFilter.entries.forEach { filter ->
            val labelRes = when (filter) {
                MilestoneFilter.ALL -> R.string.milestone_all
                MilestoneFilter.ACTIVE_BURP -> R.string.milestone_active_burp
                MilestoneFilter.TAPERING -> R.string.milestone_tapering
                MilestoneFilter.READY -> R.string.milestone_ready
                MilestoneFilter.ALERT -> R.string.milestone_alert
            }
            val count = counts[filter] ?: 0
            FilterChip(
                selected = selected == filter,
                onClick = { onSelect(filter) },
                label = { Text(text = "${stringResource(labelRes)} ($count)", maxLines = 1) },
                modifier = Modifier.testTag("milestone_${filter.id}"),
            )
        }
    }
}

@Composable
private fun JarCard(
    jar: FermentJarEntity,
    index: Int,
    onOpen: () -> Unit,
    onBurp: () -> Unit,
) {
    val now = System.currentTimeMillis()
    val day = BurpScheduleEngine.dayNumber(jar.startedAtMillis, now)
    val hours = BurpScheduleEngine.hoursUntilDue(jar.nextBurpDueAtMillis, now)
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth().testTag("jar_card_$index").clickable(onClick = onOpen),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            JarCardTopBadges(day = day, salinityPercent = jar.targetSalinityPercent)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = jar.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            JarCardTelemetry(currentPh = jar.currentPh, hoursUntilDue = hours)
            Spacer(modifier = Modifier.height(12.dp))
            FilledTonalButton(
                onClick = onBurp,
                modifier = Modifier.fillMaxWidth().testTag("jar_burp_btn_$index"),
            ) {
                Icon(Icons.Outlined.Air, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.jar_burp_now), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun JarCardTopBadges(day: Int, salinityPercent: Double) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = stringResource(R.string.jar_day_label, day),
                style = TabularMetricStyle.copy(color = MaterialTheme.colorScheme.onPrimaryContainer),
            )
        }
        Text(
            text = stringResource(R.string.jar_salinity_badge, salinityPercent),
            style = MaterialTheme.typography.labelMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

@Composable
private fun JarCardTelemetry(currentPh: Double?, hoursUntilDue: Long) {
    val phStatus = PhSafetyMonitor.evaluate(currentPh)
    val phText = currentPh?.let { stringResource(R.string.jar_ph_badge, it) }
        ?: stringResource(R.string.jar_ph_pending)
    val phTint = when {
        currentPh == null -> MaterialTheme.colorScheme.onSurfaceVariant
        phStatus == PhSafetyStatus.CAUTION_UNACIDIFIED -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Science, contentDescription = null, tint = phTint, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = phText, style = MaterialTheme.typography.labelMedium.copy(color = phTint))
    }
    Spacer(modifier = Modifier.height(6.dp))
    val burpStatus = if (hoursUntilDue <= 0L) {
        stringResource(R.string.jar_burp_due_now)
    } else {
        stringResource(R.string.jar_burp_in_hours, hoursUntilDue.toInt())
    }
    Text(
        text = burpStatus,
        style = MaterialTheme.typography.bodyMedium.copy(
            color = if (hoursUntilDue <= 0L) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        ),
    )
}

@Composable
private fun EmptyJarsState(onEvent: (BrineUiEvent) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Spa,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(text = stringResource(R.string.jars_empty_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.jars_empty_body),
            style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = { onEvent(BrineUiEvent.OpenModal(ActiveModal.NEW_JAR)) },
            modifier = Modifier.fillMaxWidth().testTag("empty_create_jar_btn"),
        ) {
            Text(text = stringResource(R.string.jars_cta_create))
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = { onEvent(BrineUiEvent.CreateSampleKimchi) },
            modifier = Modifier.fillMaxWidth().testTag("empty_sample_jar_btn"),
        ) {
            Text(text = stringResource(R.string.jars_cta_sample))
        }
    }
}

@Composable
private fun FilteredEmptyState(onReset: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = stringResource(R.string.jars_filtered_empty_title), style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.jars_filtered_empty_body),
            style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
        )
        Spacer(modifier = Modifier.height(16.dp))
        FilledTonalButton(onClick = onReset) { Text(text = stringResource(R.string.milestone_all)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewJarBottomSheet(
    defaultAmbientTempC: Double,
    onDismiss: () -> Unit,
    onSave: (BrineUiEvent.CreateJar) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var selectedTypeName by rememberSaveable { mutableStateOf(FermentType.KIMCHI.name) }
    var methodName by rememberSaveable { mutableStateOf(SaltingMethod.DRY_MASH.name) }
    val selectedType = FermentType.entries.firstOrNull { it.name == selectedTypeName } ?: FermentType.KIMCHI
    val method = SaltingMethod.entries.firstOrNull { it.name == methodName } ?: SaltingMethod.DRY_MASH
    var vegWeight by rememberSaveable { mutableStateOf("1000") }
    var waterWeight by rememberSaveable { mutableStateOf("500") }
    var salinity by rememberSaveable { mutableStateOf(2.5) }
    var ambientTemp by rememberSaveable { mutableStateOf(defaultAmbientTempC.roundToInt().toString()) }
    var targetDays by rememberSaveable { mutableStateOf("7") }

    val calc = SalinityCalculator.calculate(
        method = method,
        vegWeightGrams = vegWeight.toDoubleOrNull() ?: 0.0,
        waterWeightGrams = waterWeight.toDoubleOrNull() ?: 0.0,
        targetSalinityPercent = salinity,
    )

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        NewJarSheetBody(
            name = name,
            selectedType = selectedType,
            method = method,
            vegWeight = vegWeight,
            waterWeight = waterWeight,
            salinity = salinity,
            ambientTemp = ambientTemp,
            targetDays = targetDays,
            computedSaltGrams = calc.saltGrams,
            onNameChange = { name = it },
            onSelectType = { type ->
                selectedTypeName = type.name
                methodName = type.defaultMethod.name
                salinity = type.defaultSalinityPercent
                targetDays = type.defaultTargetDays.toString()
            },
            onSelectMethod = { methodName = it.name },
            onVegChange = { vegWeight = it },
            onWaterChange = { waterWeight = it },
            onSalinityChange = { salinity = it },
            onTempChange = { ambientTemp = it },
            onDaysChange = { targetDays = it },
            onSaveClick = {
                onSave(
                    BrineUiEvent.CreateJar(
                        name = name.ifBlank { selectedType.displayName },
                        fermentType = selectedType,
                        method = method,
                        vegWeightGrams = vegWeight.toDoubleOrNull() ?: 1000.0,
                        waterWeightGrams = waterWeight.toDoubleOrNull() ?: 0.0,
                        targetSalinityPercent = salinity,
                        ambientTempC = ambientTemp.toDoubleOrNull() ?: defaultAmbientTempC,
                        targetDays = targetDays.toIntOrNull() ?: 7,
                    ),
                )
            },
        )
    }
}

@Composable
private fun NewJarSheetBody(
    name: String,
    selectedType: FermentType,
    method: SaltingMethod,
    vegWeight: String,
    waterWeight: String,
    salinity: Double,
    ambientTemp: String,
    targetDays: String,
    computedSaltGrams: Double,
    onNameChange: (String) -> Unit,
    onSelectType: (FermentType) -> Unit,
    onSelectMethod: (SaltingMethod) -> Unit,
    onVegChange: (String) -> Unit,
    onWaterChange: (String) -> Unit,
    onSalinityChange: (Double) -> Unit,
    onTempChange: (String) -> Unit,
    onDaysChange: (String) -> Unit,
    onSaveClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { testTagsAsResourceId = true }
            .testTag("new_jar_sheet_root")
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = stringResource(R.string.new_jar_title), style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.new_jar_name_label)) },
            placeholder = { Text(stringResource(R.string.new_jar_name_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("new_jar_name_input"),
        )
        NewJarTypeMethodSection(
            selectedType = selectedType,
            method = method,
            onSelectType = onSelectType,
            onSelectMethod = onSelectMethod,
        )
        NewJarMeasurementSection(
            method = method,
            vegWeight = vegWeight,
            waterWeight = waterWeight,
            salinity = salinity,
            ambientTemp = ambientTemp,
            targetDays = targetDays,
            onVegChange = onVegChange,
            onWaterChange = onWaterChange,
            onSalinityChange = onSalinityChange,
            onTempChange = onTempChange,
            onDaysChange = onDaysChange,
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.new_jar_computed_salt, computedSaltGrams),
                style = TabularMetricStyle.copy(color = MaterialTheme.colorScheme.onPrimaryContainer),
                modifier = Modifier.padding(14.dp),
            )
        }
        Button(
            onClick = onSaveClick,
            modifier = Modifier.fillMaxWidth().testTag("new_jar_save_btn"),
        ) { Text(text = stringResource(R.string.new_jar_save)) }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewJarTypeMethodSection(
    selectedType: FermentType,
    method: SaltingMethod,
    onSelectType: (FermentType) -> Unit,
    onSelectMethod: (SaltingMethod) -> Unit,
) {
    Text(text = stringResource(R.string.new_jar_type_label), style = MaterialTheme.typography.labelLarge)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FermentType.entries.forEach { type ->
            FilterChip(
                selected = selectedType == type,
                onClick = { onSelectType(type) },
                label = { Text(type.displayName) },
            )
        }
    }
    Text(text = stringResource(R.string.new_jar_method_label), style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SaltingMethod.entries.forEach { m ->
            val labelRes = if (m == SaltingMethod.SUBMERSION_BRINE) {
                R.string.calc_method_submersion
            } else {
                R.string.calc_method_dry
            }
            FilterChip(
                selected = method == m,
                onClick = { onSelectMethod(m) },
                label = { Text(stringResource(labelRes)) },
            )
        }
    }
}

@Composable
private fun NewJarMeasurementSection(
    method: SaltingMethod,
    vegWeight: String,
    waterWeight: String,
    salinity: Double,
    ambientTemp: String,
    targetDays: String,
    onVegChange: (String) -> Unit,
    onWaterChange: (String) -> Unit,
    onSalinityChange: (Double) -> Unit,
    onTempChange: (String) -> Unit,
    onDaysChange: (String) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = vegWeight,
            onValueChange = onVegChange,
            label = { Text(stringResource(R.string.new_jar_veg_weight)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("new_jar_veg_input"),
        )
        if (method == SaltingMethod.SUBMERSION_BRINE) {
            OutlinedTextField(
                value = waterWeight,
                onValueChange = onWaterChange,
                label = { Text(stringResource(R.string.new_jar_water_weight)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("new_jar_water_input"),
            )
        }
    }
    Text(
        text = String.format(Locale.US, "%s: %.1f%%", stringResource(R.string.new_jar_salinity_target), salinity),
        style = MaterialTheme.typography.labelLarge,
    )
    Slider(
        value = salinity.toFloat(),
        onValueChange = { onSalinityChange(((it * 10f).roundToInt()) / 10.0) },
        valueRange = 0f..6f,
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = ambientTemp,
            onValueChange = onTempChange,
            label = { Text(stringResource(R.string.new_jar_ambient_temp)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = targetDays,
            onValueChange = onDaysChange,
            label = { Text(stringResource(R.string.new_jar_target_days)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
}
