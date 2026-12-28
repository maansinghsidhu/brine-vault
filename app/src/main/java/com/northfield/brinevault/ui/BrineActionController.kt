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

internal class BrineActionController(
    appContext: Context,
    scope: CoroutineScope,
    repository: FermentRepository,
    backupExporter: VaultBackupExporter,
    prefsStore: UserPreferencesStore,
    billingManager: BillingManager,
    aiAssistant: FirebaseAiAssistant,
    cloudSync: VaultCloudSyncRepository,
) {
    val state = BrineControllerState(cloudSync)
    private val jarHandler = BrineJarActionHandler(scope, repository, prefsStore, state)
    private val cloudHandler = BrineVaultCloudHandler(
        appContext = appContext,
        scope = scope,
        repository = repository,
        backupExporter = backupExporter,
        prefsStore = prefsStore,
        billingManager = billingManager,
        aiAssistant = aiAssistant,
        cloudSync = cloudSync,
        state = state,
    )

    fun handle(event: BrineUiEvent, currentSnapshot: BrineVaultUiState) {
        if (!jarHandler.tryHandle(event)) {
            cloudHandler.handle(event, currentSnapshot)
        }
    }
}

private class BrineJarActionHandler(
    private val scope: CoroutineScope,
    private val repository: FermentRepository,
    private val prefsStore: UserPreferencesStore,
    private val state: BrineControllerState,
) {
    fun tryHandle(event: BrineUiEvent): Boolean = when (event) {
        is BrineUiEvent.Navigate -> {
            state.destinationState.value = event.destination
            true
        }
        is BrineUiEvent.SelectMilestone -> {
            scope.launch { prefsStore.setSelectedMilestoneId(event.filter.id) }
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
        BrineUiEvent.CreateSampleKimchi -> {
            scope.launch {
                val jar = repository.createSampleKimchiJar()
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
            scope.launch {
                repository.toggleArchive(event.jarId)
                state.modalState.update { it.copy(activeModal = ActiveModal.NONE, activeJarDetailId = null) }
            }
            true
        }
        is BrineUiEvent.DeleteJar -> {
            scope.launch {
                repository.deleteJar(event.jarId)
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
        scope.launch {
            val created = repository.createJar(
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
        scope.launch {
            repository.recordBurp(jarId)?.let { updated ->
                val msg = "Burped ${updated.name} (total ${updated.burpCount})"
                state.modalState.update { it.copy(snackbarMessage = msg) }
            }
        }
    }

    private fun logPh(event: BrineUiEvent.LogPh) {
        scope.launch {
            repository.logPhReading(event.jarId, event.phValue, event.notes)?.let { updated ->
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
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val repository: FermentRepository,
    private val backupExporter: VaultBackupExporter,
    private val prefsStore: UserPreferencesStore,
    private val billingManager: BillingManager,
    private val aiAssistant: FirebaseAiAssistant,
    private val cloudSync: VaultCloudSyncRepository,
    private val state: BrineControllerState,
) {
    fun handle(event: BrineUiEvent, currentSnapshot: BrineVaultUiState) {
        when (event) {
            is BrineUiEvent.SetAiMode -> state.aiState.update { it.copy(mode = event.mode) }
            is BrineUiEvent.SetAiFermentLabel -> state.aiState.update { it.copy(fermentLabel = event.label) }
            is BrineUiEvent.AnalyzePhotoUri -> runAiAnalysis(event.uri, currentSnapshot.billing.isProActive)
            BrineUiEvent.RunSampleAiCheck -> runAiAnalysis(null, currentSnapshot.billing.isProActive)
            is BrineUiEvent.SetDynamicColor -> scope.launch { prefsStore.setUseDynamicColor(event.enabled) }
            is BrineUiEvent.SetDebugProPreview -> setDebugPro(event.enabled)
            is BrineUiEvent.SelectProPlan -> billingManager.selectPlan(event.plan)
            is BrineUiEvent.PurchaseSelectedPlan -> billingManager.launchPurchase(
                event.activity,
                currentSnapshot.billing.selectedPlan,
            )
            BrineUiEvent.RestorePurchases -> billingManager.restorePurchases()
            BrineUiEvent.ExportCsv -> launchExport { backupExporter.buildCsvExportFile() to "text/csv" }
            BrineUiEvent.ExportJson -> launchExport { backupExporter.buildJsonBackupFile() to "application/json" }
            is BrineUiEvent.ExportSafetyPdf -> exportPdf(event.jarId, currentSnapshot.billing.isProActive)
            is BrineUiEvent.ImportBackupUri -> handleImportBackup(event.uri)
            is BrineUiEvent.SignInCloud -> handleCloudSignIn(event.activity)
            BrineUiEvent.SignOutCloud -> state.cloudState.value = cloudSync.signOut()
            BrineUiEvent.SyncCloudVault -> handleCloudSync(currentSnapshot)
            else -> Unit
        }
    }

    private fun setDebugPro(enabled: Boolean) {
        scope.launch {
            prefsStore.setDebugProPreview(enabled)
            billingManager.setDebugPreviewPro(enabled)
            if (enabled) {
                state.modalState.update {
                    it.copy(activeModal = ActiveModal.NONE, snackbarMessage = "Pro Preview enabled")
                }
            }
        }
    }

    private fun launchExport(block: suspend () -> Pair<File, String>) {
        scope.launch {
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
            val file = backupExporter.buildSafetyPdf(jarId) ?: error("Jar not found")
            file to "application/pdf"
        }
    }

    private fun runAiAnalysis(uri: Uri?, isProActive: Boolean) {
        if (!isProActive) {
            state.modalState.update { it.copy(activeModal = ActiveModal.PAYWALL) }
            return
        }
        scope.launch {
            state.aiState.update { it.copy(isAnalyzing = true) }
            val bitmap = if (uri != null) {
                withContext(Dispatchers.IO) { appContext.decodeBitmapSafely(uri) }
            } else {
                state.aiState.value.selectedPreviewBitmap
            }
            val current = state.aiState.value
            val result = aiAssistant.analyzeJarPhoto(current.mode, bitmap, current.fermentLabel)
            state.aiState.update { it.copy(selectedPreviewBitmap = bitmap, isAnalyzing = false, result = result) }
        }
    }

    private fun handleImportBackup(uri: Uri) {
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                state.modalState.update { it.copy(snackbarMessage = "Could not read selected backup file") }
                return@launch
            }
            val result = withContext(Dispatchers.IO) { backupExporter.importBackupBytes(bytes) }
            result.onSuccess { count ->
                state.modalState.update { it.copy(snackbarMessage = "Imported $count ferment jars") }
            }.onFailure { err ->
                state.modalState.update { it.copy(snackbarMessage = err.message ?: "Import failed") }
            }
        }
    }

    private fun handleCloudSignIn(activity: Activity) {
        scope.launch {
            state.cloudState.update { it.copy(isSyncing = true) }
            cloudSync.signInWithGoogle(activity).onSuccess { nextState ->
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
        scope.launch {
            state.cloudState.update { it.copy(isSyncing = true, syncStatusMessage = null) }
            val result = cloudSync.syncVault(
                jars = snap.jars,
                formulas = snap.formulas,
                phLogs = snap.allPhLogs,
                ambientTempDefaultC = snap.prefs.ambientTempDefaultC,
            )
            result.onSuccess { remoteNewer ->
                repository.upsertFromCloud(remoteNewer)
                prefsStore.setLastCloudSyncMillis(System.currentTimeMillis())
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
