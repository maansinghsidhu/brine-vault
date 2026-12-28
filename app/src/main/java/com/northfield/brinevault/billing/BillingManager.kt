package com.northfield.brinevault.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class BillingManager(context: Context) : PurchasesUpdatedListener {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private val productDetailsMap = mutableMapOf<String, ProductDetails>()
    private var lastSubsPairs: List<Pair<Int, List<String>>> = emptyList()
    private var lastInAppPairs: List<Pair<Int, List<String>>> = emptyList()

    private val billingClient: BillingClient by lazy {
        val pendingParams = PendingPurchasesParams.newBuilder()
            .enableOneTimeProducts()
            .enablePrepaidPlans()
            .build()
        BillingClient.newBuilder(appContext)
            .setListener(this)
            .enableAutoServiceReconnection()
            .enablePendingPurchases(pendingParams)
            .build()
    }

    fun startConnection() {
        if (billingClient.isReady) {
            queryCatalog()
            reconcilePurchases()
            return
        }
        runCatching {
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        val ready = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                        _state.update { it.copy(isBillingConnected = ready) }
                        if (ready) {
                            queryCatalog()
                            reconcilePurchases()
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        _state.update { it.copy(isBillingConnected = false) }
                    }
                },
            )
        }
    }

    fun selectPlan(plan: ProPlan) {
        _state.update { it.copy(selectedPlan = plan) }
    }

    fun setDebugPreviewPro(enabled: Boolean) {
        _state.update { it.copy(isDebugPreviewPro = enabled) }
    }

    fun reconcileOnResume() {
        if (billingClient.isReady) {
            reconcilePurchases()
        } else {
            startConnection()
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            _state.update {
                it.copy(statusMessage = "Play Store billing unavailable offline; retry when online.")
            }
            startConnection()
            return
        }
        reconcilePurchases(userInitiated = true)
    }

    fun launchPurchase(activity: Activity, plan: ProPlan) {
        val details = productDetailsMap[plan.productId]
        if (!billingClient.isReady || details == null) {
            _state.update {
                it.copy(
                    statusMessage = "Play Store products unavailable offline. Enable Pro Preview for testing.",
                )
            }
            startConnection()
            return
        }
        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (plan.isSubscription) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken.isNullOrBlank()) {
                _state.update { it.copy(statusMessage = "Subscription offer unavailable right now.") }
                return
            }
            productParamsBuilder.setOfferToken(offerToken)
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK &&
            result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED
        ) {
            _state.update {
                it.copy(statusMessage = "Unable to launch checkout: ${result.debugMessage.ifBlank { "error" }}")
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.let { acknowledgePendingPurchases(billingClient, it) }
                reconcilePurchases()
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update { it.copy(statusMessage = "Purchase canceled.") }
            }
            else -> {
                _state.update {
                    it.copy(statusMessage = "Billing status: ${billingResult.debugMessage.ifBlank { "error" }}")
                }
            }
        }
    }

    private fun queryCatalog() {
        listOf(
            BillingClient.ProductType.SUBS to ProPlan.entries.filter { it.isSubscription },
            BillingClient.ProductType.INAPP to ProPlan.entries.filter { !it.isSubscription },
        ).forEach { (productType, plans) ->
            val products = plans.map {
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(it.productId)
                    .setProductType(productType)
                    .build()
            }
            val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
            billingClient.queryProductDetailsAsync(params) { result, detailsResult ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    val updatedPrices = _state.value.formattedPrices.toMutableMap()
                    detailsResult.productDetailsList.forEach { details ->
                        productDetailsMap[details.productId] = details
                        val plan = ProPlan.entries.firstOrNull { it.productId == details.productId }
                        val price = plan?.let { BillingStateMachine.extractFormattedPrice(it, details) }
                        if (plan != null && !price.isNullOrBlank()) {
                            updatedPrices[plan] = price
                        }
                    }
                    _state.update { it.copy(formattedPrices = updatedPrices) }
                }
            }
        }
    }

    private fun reconcilePurchases(userInitiated: Boolean = false) {
        val remaining = AtomicInteger(2)
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(subsParams) { res, list ->
            if (res.responseCode == BillingClient.BillingResponseCode.OK) {
                acknowledgePendingPurchases(billingClient, list)
                lastSubsPairs = list.map { it.purchaseState to it.products }
            }
            refreshEntitlementFlag(userInitiated && remaining.decrementAndGet() == 0)
        }
        val inAppParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(inAppParams) { res, list ->
            if (res.responseCode == BillingClient.BillingResponseCode.OK) {
                acknowledgePendingPurchases(billingClient, list)
                lastInAppPairs = list.map { it.purchaseState to it.products }
            }
            refreshEntitlementFlag(userInitiated && remaining.decrementAndGet() == 0)
        }
    }

    private fun refreshEntitlementFlag(userInitiated: Boolean) {
        val (granted, pending) = BillingStateMachine.evaluatePurchases(lastSubsPairs, lastInAppPairs)
        val msg = when {
            pending -> "Purchase pending store confirmation."
            userInitiated && granted -> "Pro purchases restored."
            userInitiated && !granted -> "No active Play purchases found for this account."
            else -> _state.value.statusMessage
        }
        _state.update {
            it.copy(
                hasStoreProEntitlement = granted,
                hasPendingPurchase = pending,
                statusMessage = msg,
            )
        }
    }
}

private fun acknowledgePendingPurchases(client: BillingClient, purchases: List<Purchase>) {
    purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged }
        .forEach { purchase ->
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            client.acknowledgePurchase(ackParams) { }
        }
}
