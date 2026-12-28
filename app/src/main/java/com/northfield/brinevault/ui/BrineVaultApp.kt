package com.northfield.brinevault.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.northfield.brinevault.R
import com.northfield.brinevault.ui.screens.AiCheckScreen
import com.northfield.brinevault.ui.screens.CalculatorScreen
import com.northfield.brinevault.ui.screens.JarDetailBottomSheet
import com.northfield.brinevault.ui.screens.JarsScreen
import com.northfield.brinevault.ui.screens.NewJarBottomSheet
import com.northfield.brinevault.ui.screens.PaywallBottomSheet
import com.northfield.brinevault.ui.screens.VaultScreen
import com.northfield.brinevault.ui.theme.TabularMetricStyle
import java.io.File

@Composable
fun BrineVaultApp(
    state: BrineVaultUiState,
    onEvent: (BrineUiEvent) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    BrineFeedbackEffects(state, snackbarHostState, onEvent)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            BrineTopHeader(
                activeCount = state.jars.count { !it.isArchived },
                isProActive = state.billing.isProActive,
                onOpenPaywall = { onEvent(BrineUiEvent.OpenModal(ActiveModal.PAYWALL)) },
            )
        },
        bottomBar = {
            BrineBottomNav(
                selected = state.destination,
                onSelect = { onEvent(BrineUiEvent.Navigate(it)) },
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (state.destination) {
                BrineDestination.JARS -> JarsScreen(state = state, onEvent = onEvent)
                BrineDestination.CALCULATOR -> CalculatorScreen(draft = state.calculator, onEvent = onEvent)
                BrineDestination.AI_CHECK -> AiCheckScreen(
                    aiState = state.aiCheck,
                    isProActive = state.billing.isProActive,
                    onEvent = onEvent,
                )
                BrineDestination.VAULT -> VaultScreen(state = state, onEvent = onEvent)
            }
        }
    }

    BrineModalHost(state = state, onEvent = onEvent)
}

@Composable
private fun BrineFeedbackEffects(
    state: BrineVaultUiState,
    snackbarHostState: SnackbarHostState,
    onEvent: (BrineUiEvent) -> Unit,
) {
    val context = LocalContext.current
    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onEvent(BrineUiEvent.ClearSnackbar)
        }
    }
    LaunchedEffect(state.pendingShareFile) {
        val pending: Pair<File, String>? = state.pendingShareFile
        if (pending != null) {
            val (file, mime) = pending
            runCatching {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(share, file.name))
            }
            onEvent(BrineUiEvent.ClearPendingShare)
        }
    }
}

@Composable
private fun BrineModalHost(
    state: BrineVaultUiState,
    onEvent: (BrineUiEvent) -> Unit,
) {
    when (state.activeModal) {
        ActiveModal.NEW_JAR -> NewJarBottomSheet(
            defaultAmbientTempC = state.prefs.ambientTempDefaultC,
            onDismiss = { onEvent(BrineUiEvent.DismissModal) },
            onSave = { onEvent(it) },
        )
        ActiveModal.PAYWALL -> PaywallBottomSheet(
            billing = state.billing,
            onEvent = onEvent,
            onDismiss = { onEvent(BrineUiEvent.DismissModal) },
        )
        ActiveModal.JAR_DETAIL -> {
            val jar = state.jars.firstOrNull { it.id == state.activeJarDetailId }
            if (jar != null) {
                JarDetailBottomSheet(
                    jar = jar,
                    phLogs = state.allPhLogs.filter { it.jarId == jar.id },
                    onEvent = onEvent,
                    onDismiss = { onEvent(BrineUiEvent.DismissModal) },
                )
            }
        }
        ActiveModal.NONE -> Unit
    }
}

@Composable
private fun BrineTopHeader(
    activeCount: Int,
    isProActive: Boolean,
    onOpenPaywall: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Text(
                text = stringResource(R.string.top_active_jars_badge, activeCount),
                style = TabularMetricStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isProActive) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                    )
                    .clickable(onClick = onOpenPaywall)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("top_pro_chip"),
            ) {
                Text(
                    text = stringResource(if (isProActive) R.string.top_pro_active else R.string.top_upgrade_pro),
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = if (isProActive) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                    ),
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
    }
}

@Composable
private fun BrineBottomNav(
    selected: BrineDestination,
    onSelect: (BrineDestination) -> Unit,
) {
    NavigationBar {
        val items = listOf(
            Triple(BrineDestination.JARS, R.string.nav_jars, Icons.Outlined.Kitchen to "nav_jars"),
            Triple(BrineDestination.CALCULATOR, R.string.nav_calculator, Icons.Outlined.Calculate to "nav_calculator"),
            Triple(BrineDestination.AI_CHECK, R.string.nav_ai_check, Icons.Outlined.AutoAwesome to "nav_ai_check"),
            Triple(BrineDestination.VAULT, R.string.nav_vault, Icons.Outlined.Inventory2 to "nav_vault"),
        )
        items.forEach { (dest, labelRes, iconAndTag) ->
            NavigationBarItem(
                selected = selected == dest,
                onClick = { onSelect(dest) },
                icon = { Icon(imageVector = iconAndTag.first, contentDescription = null) },
                label = { Text(text = stringResource(labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(iconAndTag.second),
            )
        }
    }
}
