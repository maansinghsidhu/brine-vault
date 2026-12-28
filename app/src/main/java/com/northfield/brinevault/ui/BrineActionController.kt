package com.northfield.brinevault.ui

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.northfield.brinevault.billing.BillingManager
import com.northfield.brinevault.cloud.FirebaseAiAssistant
import com.northfield.brinevault.cloud.VaultCloudSyncRepository
import com.northfield.brinevault.data.local.BrineFormulaEntity
import com.northfield.brinevault.data.prefs.UserPreferencesStore
import com.northfield.brinevault.data.repository.CreateJarRequest
import com.northfield.brinevault.data.repository.FermentRepository
import com.northfield.brinevault.data.repository.VaultBackupExporter
import com.northfield.brinevault.domain.FermentType
import com.northfield.brinevault.domain.SaltingMethod
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal data class ModalControlsState(
    val activeModal: ActiveModal = ActiveModal.NONE,
    val activeJarDetailId: String? = null,
    val snackbarMessage: String? = null,
    val pendingShareFile: Pair<File, String>? = null,
)

internal class BrineControllerState(cloudSync: VaultCloudSyncRepository) {
    val destinationState = MutableStateFlow(BrineDestination.JARS)
    val calcState = MutableStateFlow(CalculatorDraftState())
    val aiState = MutableStateFlow(AiCheckUiState())
    val cloudState = MutableStateFlow(cloudSync.currentAuthState())
    val modalState = MutableStateFlow(ModalControlsState())
}

internal class BrineServices(
    val appContext: Context,
    val scope: CoroutineScope,
    val repository: FermentRepository,
    val backupExporter: VaultBackupExporter,
    val prefsStore: UserPreferencesStore,
    val billingManager: BillingManager,
    val aiAssistant: FirebaseAiAssistant,
    val cloudSync: VaultCloudSyncRepository,
)

internal class BrineActionController(services: BrineServices) {
    val state = BrineControllerState(services.cloudSync)
    private val jarHandler = BrineJarActionHandler(services, state)
    private val cloudHandler = BrineVaultCloudHandler(services, state)

    fun handle(event: BrineUiEvent, currentSnapshot: BrineVaultUiState) {
        if (!jarHandler.tryHandle(event)) {
            cloudHandler.handle(event, currentSnapshot)
        }
    }
}

private class BrineJarActionHandler(
    private val services: BrineServices,
    private val state: BrineControllerState,
) {
    fun tryHandle(event: BrineUiEvent): Boolean =
        tryHandleNavOrModal(event) || tryHandleJarOrCalc(event)

    private fun tryHandleNavOrModal(event: BrineUiEvent): Boolean = when (event) {
        is BrineUiEvent.Navigate -> {
            state.destinationState.value = event.destination
            true
        }
        is BrineUiEvent.SelectMilestone -> {
            services.scope.launch { services.prefsStore.setSelectedMilestoneId(event.filter.id) }
            true
        }
        is BrineUiEvent.OpenModal -> {
            state.modalState.update { it.copy(activeModal = event.modal, activeJarDetailId = event.jarId) }
            true
        }
        BrineUiEvent.DismissModal -> {
            state.modalState.update { it.copy(activeModal = ActiveModal.NONE, activeJarDetailId = null) }
            true
        }
        BrineUiEvent.ClearSnackbar -> {
            state.modalState.update { it.copy(snackbarMessage = null) }
            true
        }
        BrineUiEvent.ClearPendingShare -> {
            state.modalState.update { it.copy(pendingShareFile = null) }
            true
        }
        else -> false
    }

    private fun tryHandleJarOrCalc(event: BrineUiEvent): Boolean = when (event) {
        BrineUiEvent.CreateSampleKimchi -> {
            services.scope.launch {
                val jar = services.repository.createSampleKimchiJar()
                state.modalState.update { it.copy(snackbarMessage = "${jar.name} added") }
            }
            true
        }
        is BrineUiEvent.CreateJar -> {
            createJar(event)
            true
        }
        is BrineUiEvent.RecordBurp -> {
            recordBurp(event.jarId)
            true
        }
        is BrineUiEvent.LogPh -> {
            logPh(event)
            true
        }
        is BrineUiEvent.ToggleArchive -> {
            services.scope.launch {
                services.repository.toggleArchive(event.jarId)
                state.modalState.update { it.copy(activeModal = ActiveModal.NONE, activeJarDetailId = null) }
            }
            true
        }
        is BrineUiEvent.DeleteJar -> {
            services.scope.launch {
                services.repository.deleteJar(event.jarId)
                state.modalState.update {
                    it.copy(activeModal = ActiveModal.NONE, activeJarDetailId = null, snackbarMessage = "Jar removed")
                }
            }
            true
        }
        is BrineUiEvent.UpdateCalculator -> {
            state.calcState.update(event.transform)
            true
        }
        is BrineUiEvent.ApplyPreset -> {
            applyPreset(event.preset)
            true
        }
        BrineUiEvent.StartJarFromCalculator -> {
            startJarFromCalculator()
            true
        }
        else -> false
    }

    private fun createJar(event: BrineUiEvent.CreateJar) {
        services.scope.launch {
            val created = services.repository.createJar(
                CreateJarRequest(
                    name = event.name,
                    fermentType = event.fermentType,
                    method = event.method,
                    vegWeightGrams = event.vegWeightGrams,
                    waterWeightGrams = event.waterWeightGrams,
                    targetSalinityPercent = event.targetSalinityPercent,
                    ambientTempC = event.ambientTempC,
                    targetDays = event.targetDays,
                ),
            )
            state.modalState.update {
                it.copy(
                    activeModal = ActiveModal.JAR_DETAIL,
                    activeJarDetailId = created.id,
                    snackbarMessage = "${created.name} scheduled",
                )
            }
        }
    }

    private fun recordBurp(jarId: String) {
        services.scope.launch {
            services.repository.recordBurp(jarId)?.let { updated ->
                val msg = "Burped ${updated.name} (total ${updated.burpCount})"
                state.modalState.update { it.copy(snackbarMessage = msg) }
            }
        }
    }

    private fun logPh(event: BrineUiEvent.LogPh) {
        services.scope.launch {
            services.repository.logPhReading(event.jarId, event.phValue, event.notes)?.let { updated ->
                state.modalState.update { it.copy(snackbarMessage = "Logged pH ${updated.currentPh}") }
            }
        }
    }

    private fun applyPreset(preset: BrineFormulaEntity) {
        val type = FermentType.entries.firstOrNull { it.name == preset.fermentType } ?: FermentType.KIMCHI
        val method = SaltingMethod.entries.firstOrNull { it.name == preset.method } ?: SaltingMethod.DRY_MASH
        state.calcState.update {
            it.copy(
                fermentType = type,
                method = method,
                targetSalinityPercent = preset.defaultSalinityPercent,
                targetDays = preset.defaultDays.toString(),
            )
        }
        state.destinationState.value = BrineDestination.CALCULATOR
    }

    private fun startJarFromCalculator() {
        val draft = state.calcState.value
        state.destinationState.value = BrineDestination.JARS
        createJar(
            BrineUiEvent.CreateJar(
                name = "${draft.fermentType.displayName} Batch",
                fermentType = draft.fermentType,
                method = draft.method,
                vegWeightGrams = draft.vegWeightGrams.toDoubleOrNull() ?: 1000.0,
                waterWeightGrams = draft.waterWeightGrams.toDoubleOrNull() ?: 0.0,
                targetSalinityPercent = draft.targetSalinityPercent,
                ambientTempC = draft.ambientTempC.toDoubleOrNull() ?: 21.0,
                targetDays = draft.targetDays.toIntOrNull() ?: 7,
            ),
        )
    }
}

private class BrineVaultCloudHandler(
    private val services: BrineServices,
    private val state: BrineControllerState,
) {
    fun handle(event: BrineUiEvent, currentSnapshot: BrineVaultUiState) {
        if (!tryHandleAiOrBilling(event, currentSnapshot)) {
            handleExportOrCloud(event, currentSnapshot)
        }
    }

    private fun tryHandleAiOrBilling(event: BrineUiEvent, snap: BrineVaultUiState): Boolean = when (event) {
        is BrineUiEvent.SetAiMode -> {
            state.aiState.update { it.copy(mode = event.mode) }
            true
        }
        is BrineUiEvent.SetAiFermentLabel -> {
            state.aiState.update { it.copy(fermentLabel = event.label) }
            true
        }
        is BrineUiEvent.AnalyzePhotoUri -> {
            runAiAnalysis(event.uri, snap.billing.isProActive)
            true
        }
        BrineUiEvent.RunSampleAiCheck -> {
            runAiAnalysis(null, snap.billing.isProActive)
            true
        }
        is BrineUiEvent.SetDynamicColor -> {
            services.scope.launch { services.prefsStore.setUseDynamicColor(event.enabled) }
            true
        }
        is BrineUiEvent.SetDebugProPreview -> {
            setDebugPro(event.enabled)
            true
        }
        is BrineUiEvent.SelectProPlan -> {
            services.billingManager.selectPlan(event.plan)
            true
        }
        is BrineUiEvent.PurchaseSelectedPlan -> {
            services.billingManager.launchPurchase(event.activity, snap.billing.selectedPlan)
            true
        }
        BrineUiEvent.RestorePurchases -> {
            services.billingManager.restorePurchases()
            true
        }
        else -> false
    }

    private fun handleExportOrCloud(event: BrineUiEvent, snap: BrineVaultUiState) {
        when (event) {
            BrineUiEvent.ExportCsv -> launchExport { services.backupExporter.buildCsvExportFile() to "text/csv" }
            BrineUiEvent.ExportJson -> launchExport {
                services.backupExporter.buildJsonBackupFile() to "application/json"
            }
            is BrineUiEvent.ExportSafetyPdf -> exportPdf(event.jarId, snap.billing.isProActive)
            is BrineUiEvent.ImportBackupUri -> handleImportBackup(event.uri)
            is BrineUiEvent.SignInCloud -> handleCloudSignIn(event.activity)
            BrineUiEvent.SignOutCloud -> state.cloudState.value = services.cloudSync.signOut()
            BrineUiEvent.SyncCloudVault -> handleCloudSync(snap)
            else -> Unit
        }
    }

    private fun setDebugPro(enabled: Boolean) {
        services.scope.launch {
            services.prefsStore.setDebugProPreview(enabled)
            services.billingManager.setDebugPreviewPro(enabled)
            if (enabled) {
                state.modalState.update {
                    it.copy(activeModal = ActiveModal.NONE, snackbarMessage = "Pro Preview enabled")
                }
            }
        }
    }

    private fun launchExport(block: suspend () -> Pair<File, String>) {
        services.scope.launch {
            val pair = withContext(Dispatchers.IO) { block() }
            state.modalState.update { it.copy(pendingShareFile = pair) }
        }
    }

    private fun exportPdf(jarId: String, isProActive: Boolean) {
        if (!isProActive) {
            state.modalState.update { it.copy(activeModal = ActiveModal.PAYWALL) }
            return
        }
        launchExport {
            val file = services.backupExporter.buildSafetyPdf(jarId) ?: error("Jar not found")
            file to "application/pdf"
        }
    }

    private fun runAiAnalysis(uri: Uri?, isProActive: Boolean) {
        if (!isProActive) {
            state.modalState.update { it.copy(activeModal = ActiveModal.PAYWALL) }
            return
        }
        services.scope.launch {
            state.aiState.update { it.copy(isAnalyzing = true) }
            val bitmap = if (uri != null) {
                withContext(Dispatchers.IO) { services.appContext.decodeBitmapSafely(uri) }
            } else {
                state.aiState.value.selectedPreviewBitmap
            }
            val current = state.aiState.value
            val result = services.aiAssistant.analyzeJarPhoto(current.mode, bitmap, current.fermentLabel)
            state.aiState.update { it.copy(selectedPreviewBitmap = bitmap, isAnalyzing = false, result = result) }
        }
    }

    private fun handleImportBackup(uri: Uri) {
        services.scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                services.appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                state.modalState.update { it.copy(snackbarMessage = "Could not read selected backup file") }
                return@launch
            }
            val result = withContext(Dispatchers.IO) { services.backupExporter.importBackupBytes(bytes) }
            result.onSuccess { count ->
                state.modalState.update { it.copy(snackbarMessage = "Imported $count ferment jars") }
            }.onFailure { err ->
                state.modalState.update { it.copy(snackbarMessage = err.message ?: "Import failed") }
            }
        }
    }

    private fun handleCloudSignIn(activity: Activity) {
        services.scope.launch {
            state.cloudState.update { it.copy(isSyncing = true) }
            services.cloudSync.signInWithGoogle(activity).onSuccess { nextState ->
                state.cloudState.value = nextState
            }.onFailure { err ->
                state.cloudState.update {
                    it.copy(isSyncing = false, syncStatusMessage = err.message ?: "Sign-in unavailable")
                }
            }
        }
    }

    private fun handleCloudSync(snap: BrineVaultUiState) {
        if (!snap.billing.isProActive) {
            state.modalState.update { it.copy(activeModal = ActiveModal.PAYWALL) }
            return
        }
        services.scope.launch {
            state.cloudState.update { it.copy(isSyncing = true, syncStatusMessage = null) }
            val result = services.cloudSync.syncVault(
                jars = snap.jars,
                formulas = snap.formulas,
                phLogs = snap.allPhLogs,
                ambientTempDefaultC = snap.prefs.ambientTempDefaultC,
            )
            result.onSuccess { remoteNewer ->
                services.repository.upsertFromCloud(remoteNewer)
                services.prefsStore.setLastCloudSyncMillis(System.currentTimeMillis())
                state.cloudState.update {
                    it.copy(isSyncing = false, syncStatusMessage = "Synced ${snap.jars.size} jars cleanly")
                }
            }.onFailure { err ->
                state.cloudState.update {
                    it.copy(isSyncing = false, syncStatusMessage = err.message ?: "Sync failed")
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun Context.decodeBitmapSafely(uri: Uri): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        MediaStore.Images.Media.getBitmap(contentResolver, uri)
    }
}.getOrNull()
