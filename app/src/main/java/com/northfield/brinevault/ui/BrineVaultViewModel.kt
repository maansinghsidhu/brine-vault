package com.northfield.brinevault.ui

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.northfield.brinevault.billing.BillingManager
import com.northfield.brinevault.billing.BillingUiState
import com.northfield.brinevault.billing.ProPlan
import com.northfield.brinevault.cloud.AiInspectionResult
import com.northfield.brinevault.cloud.CloudAuthState
import com.northfield.brinevault.cloud.FirebaseAiAssistant
import com.northfield.brinevault.cloud.VaultCloudSyncRepository
import com.northfield.brinevault.data.local.BrineFormulaEntity
import com.northfield.brinevault.data.local.BrineVaultDatabase
import com.northfield.brinevault.data.local.FermentJarEntity
import com.northfield.brinevault.data.local.PhLogEntity
import com.northfield.brinevault.data.prefs.UserPreferencesStore
import com.northfield.brinevault.data.prefs.UserPrefsSnapshot
import com.northfield.brinevault.data.repository.FermentRepository
import com.northfield.brinevault.domain.AiCheckMode
import com.northfield.brinevault.domain.BrineCalculationResult
import com.northfield.brinevault.domain.BurpScheduleEngine
import com.northfield.brinevault.domain.DilutionCorrectionResult
import com.northfield.brinevault.domain.FermentType
import com.northfield.brinevault.domain.KombuchaBatchResult
import com.northfield.brinevault.domain.MilestoneFilter
import com.northfield.brinevault.domain.SalinityCalculator
import com.northfield.brinevault.domain.SaltingMethod
import com.northfield.brinevault.notifications.BurpScheduler
import com.northfield.brinevault.widget.BrineVaultGlanceWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class BrineDestination {
    JARS,
    CALCULATOR,
    AI_CHECK,
    VAULT,
}

enum class ActiveModal {
    NONE,
    NEW_JAR,
    PAYWALL,
    JAR_DETAIL,
}

data class CalculatorDraftState(
    val fermentType: FermentType = FermentType.KIMCHI,
    val method: SaltingMethod = SaltingMethod.DRY_MASH,
    val vegWeightGrams: String = "1000",
    val waterWeightGrams: String = "500",
    val targetSalinityPercent: Double = 2.5,
    val ambientTempC: String = "21",
    val targetDays: String = "7",
    val kombuchaVolumeMl: String = "2000",
    val kombuchaStarterPct: Double = 15.0,
    val kombuchaSugarPerL: String = "70",
    val kombuchaTeaPerL: String = "8",
    val dilutionCurrentVegG: String = "800",
    val dilutionCurrentWaterG: String = "400",
    val dilutionCurrentSaltG: String = "30",
    val dilutionAddedWaterG: String = "200",
    val dilutionAddedVegG: String = "0",
) {
    val brineResult: BrineCalculationResult
        get() = SalinityCalculator.calculate(
            method = method,
            vegWeightGrams = vegWeightGrams.toDoubleOrNull() ?: 0.0,
            waterWeightGrams = waterWeightGrams.toDoubleOrNull() ?: 0.0,
            targetSalinityPercent = targetSalinityPercent,
        )

    val kombuchaResult: KombuchaBatchResult
        get() = SalinityCalculator.calculateKombucha(
            teaVolumeMl = kombuchaVolumeMl.toDoubleOrNull() ?: 1000.0,
            starterRatioPercent = kombuchaStarterPct,
            sugarGramsPerLiter = kombuchaSugarPerL.toDoubleOrNull() ?: 70.0,
            teaGramsPerLiter = kombuchaTeaPerL.toDoubleOrNull() ?: 8.0,
        )

    val dilutionResult: DilutionCorrectionResult
        get() = SalinityCalculator.calculateEquilibriumDilution(
            currentVegGrams = dilutionCurrentVegG.toDoubleOrNull() ?: 0.0,
            currentWaterGrams = dilutionCurrentWaterG.toDoubleOrNull() ?: 0.0,
            currentSaltGrams = dilutionCurrentSaltG.toDoubleOrNull() ?: 0.0,
            addedWaterGrams = dilutionAddedWaterG.toDoubleOrNull() ?: 0.0,
            addedVegGrams = dilutionAddedVegG.toDoubleOrNull() ?: 0.0,
            targetSalinityPercent = targetSalinityPercent,
        )
}

data class AiCheckUiState(
    val mode: AiCheckMode = AiCheckMode.SURFACE_FILM,
    val fermentLabel: String = "Kimchi",
    val selectedPreviewBitmap: Bitmap? = null,
    val isAnalyzing: Boolean = false,
    val result: AiInspectionResult? = null,
)

data class BrineVaultUiState(
    val destination: BrineDestination = BrineDestination.JARS,
    val jars: List<FermentJarEntity> = emptyList(),
    val filteredJars: List<FermentJarEntity> = emptyList(),
    val milestoneCounts: Map<MilestoneFilter, Int> = emptyMap(),
    val selectedMilestone: MilestoneFilter = MilestoneFilter.ALL,
    val allPhLogs: List<PhLogEntity> = emptyList(),
    val formulas: List<BrineFormulaEntity> = emptyList(),
    val prefs: UserPrefsSnapshot = UserPrefsSnapshot(),
    val billing: BillingUiState = BillingUiState(),
    val cloudAuth: CloudAuthState = CloudAuthState(),
    val calculator: CalculatorDraftState = CalculatorDraftState(),
    val aiCheck: AiCheckUiState = AiCheckUiState(),
    val activeModal: ActiveModal = ActiveModal.NONE,
    val activeJarDetailId: String? = null,
    val snackbarMessage: String? = null,
    val pendingShareFile: Pair<File, String>? = null,
)

sealed interface BrineUiEvent {
    data class Navigate(val destination: BrineDestination) : BrineUiEvent
    data class SelectMilestone(val filter: MilestoneFilter) : BrineUiEvent
    data class OpenModal(val modal: ActiveModal, val jarId: String? = null) : BrineUiEvent
    data object DismissModal : BrineUiEvent
    data object ClearSnackbar : BrineUiEvent
    data object ClearPendingShare : BrineUiEvent
    data object CreateSampleKimchi : BrineUiEvent
    data class CreateJar(
        val name: String,
        val fermentType: FermentType,
        val method: SaltingMethod,
        val vegWeightGrams: Double,
        val waterWeightGrams: Double,
        val targetSalinityPercent: Double,
        val ambientTempC: Double,
        val targetDays: Int,
    ) : BrineUiEvent

    data class RecordBurp(val jarId: String) : BrineUiEvent
    data class LogPh(val jarId: String, val phValue: Double, val notes: String) : BrineUiEvent
    data class ToggleArchive(val jarId: String) : BrineUiEvent
    data class DeleteJar(val jarId: String) : BrineUiEvent
    data class UpdateCalculator(val transform: (CalculatorDraftState) -> CalculatorDraftState) : BrineUiEvent
    data class ApplyPreset(val preset: BrineFormulaEntity) : BrineUiEvent
    data object StartJarFromCalculator : BrineUiEvent
    data class SetAiMode(val mode: AiCheckMode) : BrineUiEvent
    data class SetAiFermentLabel(val label: String) : BrineUiEvent
    data class AnalyzePhotoUri(val uri: Uri) : BrineUiEvent
    data object RunSampleAiCheck : BrineUiEvent
    data class SetDynamicColor(val enabled: Boolean) : BrineUiEvent
    data class SetDebugProPreview(val enabled: Boolean) : BrineUiEvent
    data class SelectProPlan(val plan: ProPlan) : BrineUiEvent
    data class PurchaseSelectedPlan(val activity: Activity) : BrineUiEvent
    data object RestorePurchases : BrineUiEvent
    data object ExportCsv : BrineUiEvent
    data object ExportJson : BrineUiEvent
    data class ExportSafetyPdf(val jarId: String) : BrineUiEvent
    data class ImportBackupUri(val uri: Uri) : BrineUiEvent
    data class SignInCloud(val activity: Activity) : BrineUiEvent
    data object SignOutCloud : BrineUiEvent
    data object SyncCloudVault : BrineUiEvent
}

class BrineVaultViewModel @JvmOverloads constructor(
    application: Application,
    private val database: BrineVaultDatabase = BrineVaultDatabase.getInstance(application),
    private val prefsStore: UserPreferencesStore = UserPreferencesStore(application),
    private val billingManager: BillingManager = BillingManager(application),
    private val aiAssistant: FirebaseAiAssistant = FirebaseAiAssistant(application),
    private val cloudSync: VaultCloudSyncRepository = VaultCloudSyncRepository(application),
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = FermentRepository(
        context = appContext,
        database = database,
        onScheduleBurp = { jarId, nextDue -> BurpScheduler.scheduleJarBurp(appContext, jarId, nextDue) },
        onCancelBurp = { jarId -> BurpScheduler.cancelJarBurp(appContext, jarId) },
        onWidgetRefresh = { BrineVaultGlanceWidget.refreshAll(appContext) },
    )

    private val destinationState = MutableStateFlow(BrineDestination.JARS)
    private val calcState = MutableStateFlow(CalculatorDraftState())
    private val aiState = MutableStateFlow(AiCheckUiState())
    private val cloudState = MutableStateFlow(cloudSync.currentAuthState())
    private val modalState = MutableStateFlow(ModalControlsState())

    private data class ModalControlsState(
        val activeModal: ActiveModal = ActiveModal.NONE,
        val activeJarDetailId: String? = null,
        val snackbarMessage: String? = null,
        val pendingShareFile: Pair<File, String>? = null,
    )

    private data class DataSlice(
        val jars: List<FermentJarEntity>,
        val logs: List<PhLogEntity>,
        val formulas: List<BrineFormulaEntity>,
        val prefs: UserPrefsSnapshot,
    )

    private data class FeatureSlice(
        val destination: BrineDestination,
        val billing: BillingUiState,
        val cloud: CloudAuthState,
        val calc: CalculatorDraftState,
        val ai: AiCheckUiState,
        val modal: ModalControlsState,
    )

    private val dataFlow = combine(
        repository.allJars,
        repository.allPhLogs,
        repository.formulas,
        prefsStore.prefsFlow,
    ) { jars, logs, formulas, prefs -> DataSlice(jars, logs, formulas, prefs) }

    private val coreFeatureFlow = combine(
        destinationState,
        billingManager.state,
        cloudState,
    ) { dest, billing, cloud -> Triple(dest, billing, cloud) }

    private val featureFlow = combine(
        coreFeatureFlow,
        calcState,
        aiState,
        modalState,
    ) { core, calc, ai, modal ->
        FeatureSlice(core.first, core.second, core.third, calc, ai, modal)
    }

    val uiState: StateFlow<BrineVaultUiState> = combine(dataFlow, featureFlow) { data, feat ->
        buildUiState(data, feat)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BrineVaultUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultPresets()
            val snap = prefsStore.getSnapshot()
            billingManager.setDebugPreviewPro(snap.debugProPreview)
            billingManager.startConnection()
        }
    }

    fun onResume() {
        billingManager.reconcileOnResume()
        cloudState.value = cloudSync.currentAuthState()
    }

    fun onEvent(event: BrineUiEvent) {
        when (event) {
            is BrineUiEvent.Navigate -> destinationState.value = event.destination
            is BrineUiEvent.SelectMilestone -> viewModelScope.launch {
                prefsStore.setSelectedMilestoneId(event.filter.id)
            }
            is BrineUiEvent.OpenModal -> modalState.update {
                it.copy(activeModal = event.modal, activeJarDetailId = event.jarId)
            }
            BrineUiEvent.DismissModal -> modalState.update {
                it.copy(activeModal = ActiveModal.NONE, activeJarDetailId = null)
            }
            BrineUiEvent.ClearSnackbar -> modalState.update { it.copy(snackbarMessage = null) }
            BrineUiEvent.ClearPendingShare -> modalState.update { it.copy(pendingShareFile = null) }
            BrineUiEvent.CreateSampleKimchi -> handleSampleKimchi()
            is BrineUiEvent.CreateJar -> handleCreateJar(event)
            is BrineUiEvent.RecordBurp -> handleRecordBurp(event.jarId)
            is BrineUiEvent.LogPh -> handleLogPh(event)
            is BrineUiEvent.ToggleArchive -> viewModelScope.launch {
                repository.toggleArchive(event.jarId)
                modalState.update { it.copy(activeModal = ActiveModal.NONE, activeJarDetailId = null) }
            }
            is BrineUiEvent.DeleteJar -> viewModelScope.launch {
                repository.deleteJar(event.jarId)
                modalState.update {
                    it.copy(
                        activeModal = ActiveModal.NONE,
                        activeJarDetailId = null,
                        snackbarMessage = "Jar removed",
                    )
                }
            }
            is BrineUiEvent.UpdateCalculator -> calcState.update(event.transform)
            is BrineUiEvent.ApplyPreset -> applyPreset(event.preset)
            BrineUiEvent.StartJarFromCalculator -> startJarFromCalculator()
            is BrineUiEvent.SetAiMode -> aiState.update { it.copy(mode = event.mode) }
            is BrineUiEvent.SetAiFermentLabel -> aiState.update { it.copy(fermentLabel = event.label) }
            is BrineUiEvent.AnalyzePhotoUri -> runAiAnalysis(event.uri)
            BrineUiEvent.RunSampleAiCheck -> runAiAnalysis(null)
            is BrineUiEvent.SetDynamicColor -> viewModelScope.launch {
                prefsStore.setUseDynamicColor(event.enabled)
            }
            is BrineUiEvent.SetDebugProPreview -> handleDebugProToggle(event.enabled)
            is BrineUiEvent.SelectProPlan -> billingManager.selectPlan(event.plan)
            is BrineUiEvent.PurchaseSelectedPlan -> billingManager.launchPurchase(
                event.activity,
                uiState.value.billing.selectedPlan,
            )
            BrineUiEvent.RestorePurchases -> billingManager.restorePurchases()
            BrineUiEvent.ExportCsv -> launchFileExport { repository.buildCsvExportFile() to "text/csv" }
            BrineUiEvent.ExportJson -> launchFileExport { repository.buildJsonBackupFile() to "application/json" }
            is BrineUiEvent.ExportSafetyPdf -> handleSafetyPdfExport(event.jarId)
            is BrineUiEvent.ImportBackupUri -> handleImportBackup(event.uri)
            is BrineUiEvent.SignInCloud -> handleCloudSignIn(event.activity)
            BrineUiEvent.SignOutCloud -> cloudState.value = cloudSync.signOut()
            BrineUiEvent.SyncCloudVault -> handleCloudSync()
        }
    }

    private fun buildUiState(data: DataSlice, feat: FeatureSlice): BrineVaultUiState {
        val now = System.currentTimeMillis()
        val milestone = MilestoneFilter.entries.firstOrNull { it.id == data.prefs.selectedMilestoneId }
            ?: MilestoneFilter.ALL
        val activeOnly = data.jars.filter { !it.isArchived }
        val counts = MilestoneFilter.entries.associateWith { filter ->
            activeOnly.count { jar ->
                BurpScheduleEngine.matchesFilter(
                    filter = filter,
                    startedAtMillis = jar.startedAtMillis,
                    nextBurpDueAtMillis = jar.nextBurpDueAtMillis,
                    currentPh = jar.currentPh,
                    targetDays = jar.targetDays,
                    nowMillis = now,
                )
            }
        }
        val filtered = if (milestone == MilestoneFilter.ALL) {
            data.jars
        } else {
            activeOnly.filter { jar ->
                BurpScheduleEngine.matchesFilter(
                    filter = milestone,
                    startedAtMillis = jar.startedAtMillis,
                    nextBurpDueAtMillis = jar.nextBurpDueAtMillis,
                    currentPh = jar.currentPh,
                    targetDays = jar.targetDays,
                    nowMillis = now,
                )
            }
        }
        return BrineVaultUiState(
            destination = feat.destination,
            jars = data.jars,
            filteredJars = filtered,
            milestoneCounts = counts,
            selectedMilestone = milestone,
            allPhLogs = data.logs,
            formulas = data.formulas,
            prefs = data.prefs,
            billing = feat.billing.copy(isDebugPreviewPro = data.prefs.debugProPreview),
            cloudAuth = feat.cloud,
            calculator = feat.calc,
            aiCheck = feat.ai,
            activeModal = feat.modal.activeModal,
            activeJarDetailId = feat.modal.activeJarDetailId,
            snackbarMessage = feat.modal.snackbarMessage,
            pendingShareFile = feat.modal.pendingShareFile,
        )
    }

    private fun handleSampleKimchi() {
        viewModelScope.launch {
            val jar = repository.createSampleKimchiJar()
            modalState.update { it.copy(snackbarMessage = "${jar.name} added") }
        }
    }

    private fun handleCreateJar(event: BrineUiEvent.CreateJar) {
        viewModelScope.launch {
            val created = repository.createJar(
                name = event.name,
                fermentType = event.fermentType,
                method = event.method,
                vegWeightGrams = event.vegWeightGrams,
                waterWeightGrams = event.waterWeightGrams,
                targetSalinityPercent = event.targetSalinityPercent,
                ambientTempC = event.ambientTempC,
                targetDays = event.targetDays,
            )
            modalState.update {
                it.copy(
                    activeModal = ActiveModal.JAR_DETAIL,
                    activeJarDetailId = created.id,
                    snackbarMessage = "${created.name} scheduled",
                )
            }
        }
    }

    private fun handleRecordBurp(jarId: String) {
        viewModelScope.launch {
            val updated = repository.recordBurp(jarId)
            if (updated != null) {
                modalState.update {
                    it.copy(snackbarMessage = "Burped ${updated.name} (total ${updated.burpCount})")
                }
            }
        }
    }

    private fun handleLogPh(event: BrineUiEvent.LogPh) {
        viewModelScope.launch {
            val updated = repository.logPhReading(event.jarId, event.phValue, event.notes)
            if (updated != null) {
                modalState.update {
                    it.copy(snackbarMessage = "Logged pH ${updated.currentPh} for ${updated.name}")
                }
            }
        }
    }

    private fun applyPreset(preset: BrineFormulaEntity) {
        val type = FermentType.entries.firstOrNull { it.name == preset.fermentType } ?: FermentType.KIMCHI
        val method = SaltingMethod.entries.firstOrNull { it.name == preset.method } ?: SaltingMethod.DRY_MASH
        calcState.update {
            it.copy(
                fermentType = type,
                method = method,
                targetSalinityPercent = preset.defaultSalinityPercent,
                targetDays = preset.defaultDays.toString(),
            )
        }
        destinationState.value = BrineDestination.CALCULATOR
    }

    private fun startJarFromCalculator() {
        val draft = calcState.value
        destinationState.value = BrineDestination.JARS
        handleCreateJar(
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

    private fun runAiAnalysis(uri: Uri?) {
        if (!uiState.value.billing.isProActive) {
            modalState.update { it.copy(activeModal = ActiveModal.PAYWALL) }
            return
        }
        viewModelScope.launch {
            aiState.update { it.copy(isAnalyzing = true) }
            val bitmap = if (uri != null) {
                withContext(Dispatchers.IO) { decodeUriBitmap(uri) }
            } else {
                aiState.value.selectedPreviewBitmap
            }
            val current = aiState.value
            val result = aiAssistant.analyzeJarPhoto(current.mode, bitmap, current.fermentLabel)
            aiState.update {
                it.copy(selectedPreviewBitmap = bitmap, isAnalyzing = false, result = result)
            }
        }
    }

    private fun handleDebugProToggle(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setDebugProPreview(enabled)
            billingManager.setDebugPreviewPro(enabled)
            if (enabled) {
                modalState.update {
                    it.copy(activeModal = ActiveModal.NONE, snackbarMessage = "Pro Preview enabled")
                }
            }
        }
    }

    private fun launchFileExport(block: suspend () -> Pair<File, String>) {
        viewModelScope.launch {
            val pair = withContext(Dispatchers.IO) { block() }
            modalState.update { it.copy(pendingShareFile = pair) }
        }
    }

    private fun handleSafetyPdfExport(jarId: String) {
        if (!uiState.value.billing.isProActive) {
            modalState.update { it.copy(activeModal = ActiveModal.PAYWALL) }
            return
        }
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) { repository.buildSafetyPdf(jarId) }
            if (file != null) {
                modalState.update { it.copy(pendingShareFile = file to "application/pdf") }
            }
        }
    }

    private fun handleImportBackup(uri: Uri) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                modalState.update { it.copy(snackbarMessage = "Could not read selected backup file") }
                return@launch
            }
            val result = withContext(Dispatchers.IO) { repository.importBackupBytes(bytes) }
            result.onSuccess { count ->
                modalState.update { it.copy(snackbarMessage = "Imported $count ferment jars") }
            }.onFailure { err ->
                modalState.update { it.copy(snackbarMessage = err.message ?: "Import failed") }
            }
        }
    }

    private fun handleCloudSignIn(activity: Activity) {
        viewModelScope.launch {
            cloudState.update { it.copy(isSyncing = true) }
            val result = cloudSync.signInWithGoogle(activity)
            result.onSuccess { state ->
                cloudState.value = state
            }.onFailure { err ->
                cloudState.update {
                    it.copy(isSyncing = false, syncStatusMessage = err.message ?: "Sign-in unavailable")
                }
            }
        }
    }

    private fun handleCloudSync() {
        if (!uiState.value.billing.isProActive) {
            modalState.update { it.copy(activeModal = ActiveModal.PAYWALL) }
            return
        }
        viewModelScope.launch {
            cloudState.update { it.copy(isSyncing = true, syncStatusMessage = null) }
            val snap = uiState.value
            val result = cloudSync.syncVault(
                jars = snap.jars,
                formulas = snap.formulas,
                phLogs = snap.allPhLogs,
                ambientTempDefaultC = snap.prefs.ambientTempDefaultC,
            )
            result.onSuccess { remoteNewer ->
                repository.upsertFromCloud(remoteNewer)
                prefsStore.setLastCloudSyncMillis(System.currentTimeMillis())
                cloudState.update {
                    it.copy(isSyncing = false, syncStatusMessage = "Synced ${snap.jars.size} jars cleanly")
                }
            }.onFailure { err ->
                cloudState.update {
                    it.copy(isSyncing = false, syncStatusMessage = err.message ?: "Sync failed")
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun decodeUriBitmap(uri: Uri): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(appContext.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            MediaStore.Images.Media.getBitmap(appContext.contentResolver, uri)
        }
    }.getOrNull()
}
