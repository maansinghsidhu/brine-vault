package com.northfield.brinevault.ui

import android.app.Application
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.northfield.brinevault.data.local.BrineVaultDatabase
import com.northfield.brinevault.ui.theme.BrineVaultTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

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
        viewModel = BrineVaultViewModel(application = app, database = db)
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

        composeRule.onNodeWithTag("empty_create_jar_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("empty_sample_jar_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_calculator").performClick()
        composeRule.onNodeWithTag("calc_veg_input").performTextReplacement("2000")
        composeRule.onNodeWithText("50.0 g").assertIsDisplayed()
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
        composeRule.onNodeWithTag("ai_unlock_pro_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_unlock_pro_btn").performClick()
        composeRule.onNodeWithTag("paywall_test_preview_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ai_sample_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_result_card").assertIsDisplayed()
    }
}
