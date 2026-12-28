package com.northfield.brinevault.billing

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.android.billingclient.api.Purchase
import com.northfield.brinevault.cloud.FirebaseAiAssistant
import com.northfield.brinevault.domain.AiCheckMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BillingAndAiFallbackTest {
    @Test
    fun pendingPurchaseDoesNotGrantProPrematurely() {
        val (granted, pending) = BillingStateMachine.evaluatePurchases(
            subsPurchases = listOf(Purchase.PurchaseState.PENDING to listOf(ProPlan.YEARLY.productId)),
            inAppPurchases = emptyList(),
        )
        assertFalse(granted)
        assertTrue(pending)
    }

    @Test
    fun purchasedLifetimeGrantsPro() {
        val (granted, pending) = BillingStateMachine.evaluatePurchases(
            subsPurchases = emptyList(),
            inAppPurchases = listOf(Purchase.PurchaseState.PURCHASED to listOf(ProPlan.LIFETIME.productId)),
        )
        assertTrue(granted)
        assertFalse(pending)
    }

    @Test
    fun firebaseAiAssistantFallsBackOfflineWithSafetyDisclaimer() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val assistant = FirebaseAiAssistant(app)
        val result = assistant.analyzeJarPhoto(
            mode = AiCheckMode.SURFACE_FILM,
            bitmap = null,
            fermentLabel = "Kimchi",
        )
        assertFalse(result.usedLiveGemini)
        assertTrue(result.summary.contains("kahm", ignoreCase = true))
        assertTrue(result.guidance.contains("discard", ignoreCase = true))
    }
}
