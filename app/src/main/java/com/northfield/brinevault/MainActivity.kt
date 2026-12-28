package com.northfield.brinevault

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.brinevault.notifications.BurpReminderWorker
import com.northfield.brinevault.ui.ActiveModal
import com.northfield.brinevault.ui.BrineDestination
import com.northfield.brinevault.ui.BrineUiEvent
import com.northfield.brinevault.ui.BrineVaultApp
import com.northfield.brinevault.ui.BrineVaultViewModel
import com.northfield.brinevault.ui.theme.BrineVaultTheme

class MainActivity : AppCompatActivity() {
    private val viewModel: BrineVaultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleLaunchIntent(intent)
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            BrineVaultTheme(useDynamicColor = state.prefs.useDynamicColor) {
                BrineVaultApp(
                    state = state,
                    onEvent = viewModel::onEvent,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        when (intent?.action) {
            "com.northfield.brinevault.SHORTCUT_NEW_JAR" -> {
                viewModel.onEvent(BrineUiEvent.Navigate(BrineDestination.JARS))
                viewModel.onEvent(BrineUiEvent.OpenModal(ActiveModal.NEW_JAR))
            }
            "com.northfield.brinevault.SHORTCUT_CALCULATOR" -> {
                viewModel.onEvent(BrineUiEvent.Navigate(BrineDestination.CALCULATOR))
            }
        }
        val openJarId = intent?.getStringExtra(BurpReminderWorker.EXTRA_OPEN_JAR_ID)
        if (!openJarId.isNullOrBlank()) {
            viewModel.onEvent(BrineUiEvent.Navigate(BrineDestination.JARS))
            viewModel.onEvent(BrineUiEvent.OpenModal(ActiveModal.JAR_DETAIL, openJarId))
        }
    }
}
