package com.northfield.brinevault.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.northfield.brinevault.R
import com.northfield.brinevault.domain.FermentType
import com.northfield.brinevault.domain.SaltingMethod
import com.northfield.brinevault.ui.BrineUiEvent
import com.northfield.brinevault.ui.CalculatorDraftState
import com.northfield.brinevault.ui.theme.TabularMetricStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CalculatorScreen(
    draft: CalculatorDraftState,
    onEvent: (BrineUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var modeIndex by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.calc_title),
            style = MaterialTheme.typography.headlineSmall,
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val labels = listOf(
                R.string.calc_tab_brine to "calc_tab_brine",
                R.string.calc_tab_kombucha to "calc_tab_kombucha",
                R.string.calc_tab_dilution to "calc_tab_dilution",
            )
            labels.forEachIndexed { idx, (strRes, tag) ->
                SegmentedButton(
                    selected = modeIndex == idx,
                    onClick = { modeIndex = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = labels.size),
                    modifier = Modifier.testTag(tag),
                ) {
                    Text(text = stringResource(strRes), maxLines = 1)
                }
            }
        }

        when (modeIndex) {
            0 -> BrineMashCalculatorCard(draft = draft, onEvent = onEvent)
            1 -> KombuchaCalculatorCard(draft = draft, onEvent = onEvent)
            else -> DilutionCalculatorCard(draft = draft, onEvent = onEvent)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrineMashCalculatorCard(
    draft: CalculatorDraftState,
    onEvent: (BrineUiEvent) -> Unit,
) {
    val result = draft.brineResult

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FermentType.entries.filter { !it.isKombucha }.forEach { preset ->
            FilterChip(
                selected = draft.fermentType == preset,
                onClick = {
                    onEvent(
                        BrineUiEvent.UpdateCalculator {
                            it.copy(
                                fermentType = preset,
                                method = preset.defaultMethod,
                                targetSalinityPercent = preset.defaultSalinityPercent,
                                targetDays = preset.defaultTargetDays.toString(),
                            )
                        },
                    )
                },
                label = { Text("${preset.displayName} ${preset.defaultSalinityPercent}%") },
            )
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SaltingMethod.entries.forEach { method ->
            FilterChip(
                selected = draft.method == method,
                onClick = {
                    onEvent(BrineUiEvent.UpdateCalculator { it.copy(method = method) })
                },
                label = {
                    Text(
                        stringResource(
                            if (method == SaltingMethod.SUBMERSION_BRINE) {
                                R.string.calc_method_submersion
                            } else {
                                R.string.calc_method_dry
                            },
                        ),
                    )
                },
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = draft.vegWeightGrams,
            onValueChange = { v -> onEvent(BrineUiEvent.UpdateCalculator { it.copy(vegWeightGrams = v) }) },
            label = { Text(stringResource(R.string.new_jar_veg_weight)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .testTag("calc_veg_input"),
        )
        if (draft.method == SaltingMethod.SUBMERSION_BRINE) {
            OutlinedTextField(
                value = draft.waterWeightGrams,
                onValueChange = { w -> onEvent(BrineUiEvent.UpdateCalculator { it.copy(waterWeightGrams = w) }) },
                label = { Text(stringResource(R.string.new_jar_water_weight)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("calc_water_input"),
            )
        }
    }

    Column {
        Text(
            text = String.format(
                Locale.US,
                "%s: %.1f%%",
                stringResource(R.string.new_jar_salinity_target),
                draft.targetSalinityPercent,
            ),
            style = MaterialTheme.typography.labelLarge,
        )
        Slider(
            value = draft.targetSalinityPercent.toFloat(),
            onValueChange = { v ->
                val rounded = ((v * 10f).roundToInt()) / 10.0
                onEvent(BrineUiEvent.UpdateCalculator { it.copy(targetSalinityPercent = rounded) })
            },
            valueRange = 1f..6f,
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.calc_result_salt),
                style = MaterialTheme.typography.labelLarge.copy(
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
            Text(
                text = String.format(Locale.US, "%.1f g", result.saltGrams),
                style = MaterialTheme.typography.displaySmall.copy(
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.testTag("calc_salt_result"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${stringResource(R.string.calc_result_mass)}: ${String.format(Locale.US, "%.1f g", result.totalMassGrams)}",
                    style = TabularMetricStyle.copy(color = MaterialTheme.colorScheme.onPrimaryContainer),
                )
                Text(
                    text = "${String.format(Locale.US, "%.2f%%", result.effectiveSalinityPercent)}",
                    style = TabularMetricStyle.copy(color = MaterialTheme.colorScheme.onPrimaryContainer),
                )
            }
        }
    }

    Button(
        onClick = { onEvent(BrineUiEvent.StartJarFromCalculator) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calc_start_jar_btn"),
    ) {
        Text(text = stringResource(R.string.calc_start_jar))
    }
}

@Composable
private fun KombuchaCalculatorCard(
    draft: CalculatorDraftState,
    onEvent: (BrineUiEvent) -> Unit,
) {
    val result = draft.kombuchaResult

    OutlinedTextField(
        value = draft.kombuchaVolumeMl,
        onValueChange = { v -> onEvent(BrineUiEvent.UpdateCalculator { it.copy(kombuchaVolumeMl = v) }) },
        label = { Text(stringResource(R.string.calc_kombucha_volume)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )

    Column {
        Text(
            text = String.format(
                Locale.US,
                "%s: %.0f%%",
                stringResource(R.string.calc_kombucha_starter_pct),
                draft.kombuchaStarterPct,
            ),
            style = MaterialTheme.typography.labelLarge,
        )
        Slider(
            value = draft.kombuchaStarterPct.toFloat(),
            onValueChange = { v ->
                onEvent(BrineUiEvent.UpdateCalculator { it.copy(kombuchaStarterPct = v.roundToInt().toDouble()) })
            },
            valueRange = 10f..25f,
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = draft.kombuchaSugarPerL,
            onValueChange = { s -> onEvent(BrineUiEvent.UpdateCalculator { it.copy(kombuchaSugarPerL = s) }) },
            label = { Text(stringResource(R.string.calc_kombucha_sugar_rate)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = draft.kombuchaTeaPerL,
            onValueChange = { t -> onEvent(BrineUiEvent.UpdateCalculator { it.copy(kombuchaTeaPerL = t) }) },
            label = { Text(stringResource(R.string.calc_kombucha_tea_rate)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }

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
                text = stringResource(R.string.calc_kombucha_starter_ml, result.starterTeaMl),
                style = TabularMetricStyle,
            )
            Text(
                text = stringResource(R.string.calc_kombucha_sugar_g, result.sugarGrams),
                style = TabularMetricStyle,
            )
            Text(
                text = stringResource(R.string.calc_kombucha_tea_g, result.looseTeaGrams),
                style = TabularMetricStyle,
            )
            Text(
                text = stringResource(R.string.calc_kombucha_priming, result.primingSugarPer500MlGrams),
                style = TabularMetricStyle,
            )
            Text(
                text = result.starterSafetyNote,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}

@Composable
private fun DilutionCalculatorCard(
    draft: CalculatorDraftState,
    onEvent: (BrineUiEvent) -> Unit,
) {
    val result = draft.dilutionResult

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = draft.dilutionCurrentVegG,
            onValueChange = { v -> onEvent(BrineUiEvent.UpdateCalculator { it.copy(dilutionCurrentVegG = v) }) },
            label = { Text(stringResource(R.string.new_jar_veg_weight)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = draft.dilutionCurrentWaterG,
            onValueChange = { w -> onEvent(BrineUiEvent.UpdateCalculator { it.copy(dilutionCurrentWaterG = w) }) },
            label = { Text(stringResource(R.string.new_jar_water_weight)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = draft.dilutionAddedWaterG,
            onValueChange = { w -> onEvent(BrineUiEvent.UpdateCalculator { it.copy(dilutionAddedWaterG = w) }) },
            label = { Text(stringResource(R.string.calc_dilution_added_water)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = draft.dilutionAddedVegG,
            onValueChange = { v -> onEvent(BrineUiEvent.UpdateCalculator { it.copy(dilutionAddedVegG = v) }) },
            label = { Text(stringResource(R.string.calc_dilution_added_veg)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = String.format(
                    Locale.US,
                    "%s: %.2f%%",
                    stringResource(R.string.calc_result_equilibrium),
                    result.dilutedSalinityPercent,
                ),
                style = TabularMetricStyle.copy(color = MaterialTheme.colorScheme.onSecondaryContainer),
            )
            Text(
                text = stringResource(R.string.calc_dilution_extra_salt, result.additionalSaltGrams),
                style = MaterialTheme.typography.titleLarge.copy(
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            )
        }
    }
}
