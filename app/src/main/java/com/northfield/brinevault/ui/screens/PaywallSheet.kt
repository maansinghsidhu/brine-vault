package com.northfield.brinevault.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ExperimentalComposeUiApi
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.brinevault.R
import com.northfield.brinevault.billing.BillingUiState
import com.northfield.brinevault.billing.ProPlan
import com.northfield.brinevault.ui.BrineUiEvent

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun PaywallBottomSheet(
    billing: BillingUiState,
    onEvent: (BrineUiEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    val activity = LocalContext.current as? Activity

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .testTag("paywall_sheet_root")
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.paywall_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = stringResource(R.string.paywall_subtitle),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )

            PlanOptionCard(
                plan = ProPlan.YEARLY,
                label = stringResource(R.string.paywall_plan_yearly),
                price = billing.formattedPrices[ProPlan.YEARLY] ?: ProPlan.YEARLY.fallbackPrice,
                badgeText = stringResource(R.string.paywall_plan_yearly_badge),
                selected = billing.selectedPlan == ProPlan.YEARLY,
                onClick = { onEvent(BrineUiEvent.SelectProPlan(ProPlan.YEARLY)) },
                tag = "paywall_plan_yearly",
            )

            PlanOptionCard(
                plan = ProPlan.MONTHLY,
                label = stringResource(R.string.paywall_plan_monthly),
                price = billing.formattedPrices[ProPlan.MONTHLY] ?: ProPlan.MONTHLY.fallbackPrice,
                badgeText = null,
                selected = billing.selectedPlan == ProPlan.MONTHLY,
                onClick = { onEvent(BrineUiEvent.SelectProPlan(ProPlan.MONTHLY)) },
                tag = "paywall_plan_monthly",
            )

            PlanOptionCard(
                plan = ProPlan.LIFETIME,
                label = stringResource(R.string.paywall_plan_lifetime),
                price = billing.formattedPrices[ProPlan.LIFETIME] ?: ProPlan.LIFETIME.fallbackPrice,
                badgeText = null,
                selected = billing.selectedPlan == ProPlan.LIFETIME,
                onClick = { onEvent(BrineUiEvent.SelectProPlan(ProPlan.LIFETIME)) },
                tag = "paywall_plan_lifetime",
            )

            billing.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.secondary,
                    ),
                )
            }

            Button(
                onClick = {
                    if (activity != null) {
                        onEvent(BrineUiEvent.PurchaseSelectedPlan(activity))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.paywall_subscribe_cta))
            }

            OutlinedButton(
                onClick = { onEvent(BrineUiEvent.SetDebugProPreview(true)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("paywall_test_preview_btn"),
            ) {
                Text(stringResource(R.string.paywall_test_preview_cta))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    onClick = { onEvent(BrineUiEvent.RestorePurchases) },
                    modifier = Modifier.testTag("paywall_restore_btn"),
                ) {
                    Text(stringResource(R.string.paywall_restore_cta))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.common_close))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PlanOptionCard(
    plan: ProPlan,
    label: String,
    price: String,
    badgeText: String?,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = label, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = price,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
            if (badgeText != null) {
                Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                    Text(text = badgeText, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
        }
    }
}
