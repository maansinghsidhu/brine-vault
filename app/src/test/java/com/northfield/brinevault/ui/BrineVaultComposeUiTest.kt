package com.northfield.brinevault.ui

import android.app.Application
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.northfield.brinevault.data.local.BrineVaultDatabase
import com.northfield.brinevault.data.prefs.PreferencesGateway
import com.northfield.brinevault.data.prefs.UserPrefsSnapshot
import com.northfield.brinevault.ui.theme.BrineVaultTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private class InMemoryPreferencesGateway : PreferencesGateway {
    private val state = MutableStateFlow(UserPrefsSnapshot())
    override val prefsFlow: Flow<UserPrefsSnapshot> = state

    override suspend fun getSnapshot(): UserPrefsSnapshot = state.value

    override suspend fun setUseDynamicColor(enabled: Boolean) {
        state.update { it.copy(useDynamicColor = enabled) }
    }

    override suspend fun setDebugProPreview(enabled: Boolean) {
        state.update { it.copy(debugProPreview = enabled) }
    }

    override suspend fun setAmbientTempDefaultC(tempC: Double) {
        state.update { it.copy(ambientTempDefaultC = tempC) }
    }

    override suspend fun setLastCloudSyncMillis(timestampMillis: Long) {
        state.update { it.copy(lastCloudSyncMillis = timestampMillis) }
    }

    override suspend fun setSelectedMilestoneId(milestoneId: String) {
        state.update { it.copy(selectedMilestoneId = milestoneId) }
    }
}

@RunWith(RobolectricTestRunner::class)
class BrineVaultComposeUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: BrineVaultDatabase
    private lateinit var viewModel: BrineVaultViewModel

    @Before
    fun setup() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(app, BrineVaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        viewModel = BrineVaultViewModel(
            application = app,
            database = db,
            prefsStore = InMemoryPreferencesGateway(),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun coldStartEmptyStateCreatesSampleJarAndNavigatesCalculator() {
        composeRule.setContent {
            val state by viewModel.uiState.collectAsState()
            BrineVaultTheme {
                BrineVaultApp(
                    state = state,
                    onEvent = viewModel::onEvent,
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("empty_sample_jar_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("empty_sample_jar_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("jar_card_0").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_calculator").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("calc_veg_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("calc_veg_input").performTextReplacement("2000")
        composeRule.onNodeWithTag("calc_salt_result")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextEquals("50.0 g")
    }

    @Test
    fun proPreviewUnlocksAiSampleInspection() {
        composeRule.setContent {
            val state by viewModel.uiState.collectAsState()
            BrineVaultTheme {
                BrineVaultApp(
                    state = state,
                    onEvent = viewModel::onEvent,
                )
            }
        }

        composeRule.onNodeWithTag("nav_ai_check").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("ai_unlock_pro_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("ai_unlock_pro_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("paywall_sheet_root").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("paywall_test_preview_btn").fetchSemanticsNodes().isNotEmpty()
        }
        viewModel.onEvent(BrineUiEvent.DismissModal)

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("paywall_sheet_root").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("nav_vault").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("vault_pro_preview_switch").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("vault_pro_preview_switch").performScrollTo().performClick()

        composeRule.onNodeWithTag("nav_ai_check").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("ai_sample_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("ai_sample_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("ai_result_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("ai_result_card").performScrollTo().assertIsDisplayed()
    }
}
