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
import com.northfield.brinevault.data.prefs.PreferencesGateway
import com.northfield.brinevault.data.repository.CreateJarRequest
import com.northfield.brinevault.data.repository.FermentRepository
import com.northfield.brinevault.data.repository.VaultBackupExporter
import com.northfield.brinevault.domain.FermentType
import com.northfield.brinevault.domain.SaltingMethod
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

internal class BrineCoreDeps(
    val appContext: Context,
    val scope: CoroutineScope,
    val repository: FermentRepository,
    val backupExporter: VaultBackupExporter,
)

internal class BrineCloudDeps(
    val prefsStore: PreferencesGateway,
    val billingManager: BillingManager,
    val aiAssistant: FirebaseAiAssistant,
    val cloudSync: VaultCloudSyncRepository,
)

internal class BrineActionController(
    core: BrineCoreDeps,
    cloud: BrineCloudDeps,
) {
    val state = BrineControllerState(cloud.cloudSync)
    private val jarHandler = BrineJarActionHandler(core, cloud, state)
    private val cloudHandler = BrineVaultCloudHandler(core, cloud, state)

    fun handle(event: BrineUiEvent, currentSnapshot: BrineVaultUiState) {
        if (!jarHandler.tryHandle(event)) {
            cloudHandler.handle(event, currentSnapshot)
        }
    }
}

private class BrineJarActionHandler(
    private val core: BrineCoreDeps,
    private val cloud: BrineCloudDeps,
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
            core.scope.launch { cloud.prefsStore.setSelectedMilestoneId(event.filter.id) }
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
            core.scope.launch {
                val jar = core.repository.createSampleKimchiJar()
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
            core.scope.launch {
                core.repository.toggleArchive(event.jarId)
                state.modalState.update { it.copy(activeModal = ActiveModal.NONE, activeJarDetailId = null) }
            }
            true
        }
        is BrineUiEvent.DeleteJar -> {
            core.scope.launch {
                core.repository.deleteJar(event.jarId)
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
        core.scope.launch {
            val created = core.repository.createJar(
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
        core.scope.launch {
            core.repository.recordBurp(jarId)?.let { updated ->
                val msg = "Burped ${updated.name} (total ${updated.burpCount})"
                state.modalState.update { it.copy(snackbarMessage = msg) }
            }
        }
    }

    private fun logPh(event: BrineUiEvent.LogPh) {
        core.scope.launch {
            core.repository.logPhReading(event.jarId, event.phValue, event.notes)?.let { updated ->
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
    private val core: BrineCoreDeps,
    private val cloud: BrineCloudDeps,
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
            core.scope.launch { cloud.prefsStore.setUseDynamicColor(event.enabled) }
            true
        }
        is BrineUiEvent.SetDebugProPreview -> {
            setDebugPro(event.enabled)
            true
        }
        is BrineUiEvent.SelectProPlan -> {
            cloud.billingManager.selectPlan(event.plan)
            true
        }
        is BrineUiEvent.PurchaseSelectedPlan -> {
            cloud.billingManager.launchPurchase(event.activity, snap.billing.selectedPlan)
            true
        }
        BrineUiEvent.RestorePurchases -> {
            cloud.billingManager.restorePurchases()
            true
        }
        else -> false
    }

    private fun handleExportOrCloud(event: BrineUiEvent, snap: BrineVaultUiState) {
        when (event) {
            BrineUiEvent.ExportCsv -> launchExport { core.backupExporter.buildCsvExportFile() to "text/csv" }
            BrineUiEvent.ExportJson -> launchExport {
                core.backupExporter.buildJsonBackupFile() to "application/json"
            }
            is BrineUiEvent.ExportSafetyPdf -> exportPdf(event.jarId, snap.billing.isProActive)
            is BrineUiEvent.ImportBackupUri -> handleImportBackup(event.uri)
            is BrineUiEvent.SignInCloud -> handleCloudSignIn(event.activity)
            BrineUiEvent.SignOutCloud -> state.cloudState.value = cloud.cloudSync.signOut()
            BrineUiEvent.SyncCloudVault -> handleCloudSync(snap)
            else -> Unit
        }
    }

    private fun setDebugPro(enabled: Boolean) {
        core.scope.launch {
            cloud.prefsStore.setDebugProPreview(enabled)
            cloud.billingManager.setDebugPreviewPro(enabled)
            if (enabled) {
                state.modalState.update { it.copy(activeModal = ActiveModal.NONE) }
            }
        }
    }

    private fun launchExport(block: suspend () -> Pair<File, String>) {
        core.scope.launch {
            runCatching {
                withContext(Dispatchers.IO) { block() }
            }.onSuccess { pair ->
                state.modalState.update { it.copy(pendingShareFile = pair) }
            }.onFailure { err ->
                state.modalState.update { it.copy(snackbarMessage = err.message ?: "Export failed") }
            }
        }
    }

    private fun exportPdf(jarId: String, isProActive: Boolean) {
        if (!isProActive) {
            state.modalState.update { it.copy(activeModal = ActiveModal.PAYWALL) }
            return
        }
        launchExport {
            val file = core.backupExporter.buildSafetyPdf(jarId) ?: error("Jar not found")
            file to "application/pdf"
        }
    }

    private fun runAiAnalysis(uri: Uri?, isProActive: Boolean) {
        if (!isProActive) {
            state.modalState.update { it.copy(activeModal = ActiveModal.PAYWALL) }
            return
        }
        core.scope.launch {
            state.aiState.update { it.copy(isAnalyzing = true) }
            val bitmap = if (uri != null) {
                withContext(Dispatchers.IO) { core.appContext.decodeBitmapSafely(uri) }
            } else {
                state.aiState.value.selectedPreviewBitmap
            }
            val current = state.aiState.value
            val result = cloud.aiAssistant.analyzeJarPhoto(current.mode, bitmap, current.fermentLabel)
            state.aiState.update { it.copy(selectedPreviewBitmap = bitmap, isAnalyzing = false, result = result) }
        }
    }

    private fun handleImportBackup(uri: Uri) {
        core.scope.launch {
            val bytes = runCatching {
                withContext(Dispatchers.IO) {
                    core.appContext.contentResolver.openInputStream(uri)?.use { readBoundedBytes(it) }
                }
            }.getOrNull()
            if (bytes == null) {
                state.modalState.update { it.copy(snackbarMessage = "Could not read selected backup file") }
                return@launch
            }
            val result = withContext(Dispatchers.IO) { core.backupExporter.importBackupBytes(bytes) }
            result.onSuccess { count ->
                state.modalState.update { it.copy(snackbarMessage = "Imported $count ferment jars") }
            }.onFailure { err ->
                state.modalState.update { it.copy(snackbarMessage = err.message ?: "Import failed") }
            }
        }
    }

    private fun readBoundedBytes(stream: InputStream): ByteArray? {
        val maxBytes = 2 * 1024 * 1024
        val buffer = ByteArray(8192)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun handleCloudSignIn(activity: Activity) {
        core.scope.launch {
            state.cloudState.update { it.copy(isSyncing = true) }
            cloud.cloudSync.signInWithGoogle(activity).onSuccess { nextState ->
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
        core.scope.launch {
            state.cloudState.update { it.copy(isSyncing = true, syncStatusMessage = null) }
            val result = cloud.cloudSync.syncVault(
                jars = snap.jars,
                formulas = snap.formulas,
                phLogs = snap.allPhLogs,
                ambientTempDefaultC = snap.prefs.ambientTempDefaultC,
            )
            result.onSuccess { remoteNewer ->
                core.repository.upsertFromCloud(remoteNewer)
                cloud.prefsStore.setLastCloudSyncMillis(System.currentTimeMillis())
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
