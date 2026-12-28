package com.northfield.brinevault.billing

import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase

enum class ProPlan(
    val productId: String,
    val fallbackPrice: String,
    val isSubscription: Boolean,
) {
    MONTHLY("brinevault_pro_monthly", "$3.99/mo", true),
    YEARLY("brinevault_pro_yearly", "$24.99/yr", true),
    LIFETIME("brinevault_pro_lifetime", "$49.99", false),
}

data class BillingUiState(
    val isBillingConnected: Boolean = false,
    val hasStoreProEntitlement: Boolean = false,
    val hasPendingPurchase: Boolean = false,
    val isDebugPreviewPro: Boolean = false,
    val selectedPlan: ProPlan = ProPlan.YEARLY,
    val formattedPrices: Map<ProPlan, String> = ProPlan.entries.associateWith { it.fallbackPrice },
    val statusMessage: String? = null,
) {
    val isProActive: Boolean
        get() = hasStoreProEntitlement || isDebugPreviewPro
}

object BillingStateMachine {
    fun evaluatePurchases(
        subsPurchases: List<Pair<Int, List<String>>>,
        inAppPurchases: List<Pair<Int, List<String>>>,
    ): Pair<Boolean, Boolean> {
        val validIds = ProPlan.entries.map { it.productId }.toSet()
        var granted = false
        var pending = false
        (subsPurchases + inAppPurchases).forEach { (state, productIds) ->
            if (productIds.any { it in validIds }) {
                when (state) {
                    Purchase.PurchaseState.PURCHASED -> granted = true
                    Purchase.PurchaseState.PENDING -> pending = true
                }
            }
        }
        return granted to pending
    }

    fun extractFormattedPrice(plan: ProPlan, details: ProductDetails): String? =
        if (plan.isSubscription) {
            details.subscriptionOfferDetails
                ?.firstOrNull()
                ?.pricingPhases
                ?.pricingPhaseList
                ?.firstOrNull()
                ?.formattedPrice
        } else {
            details.oneTimePurchaseOfferDetails?.formattedPrice
        }
}
