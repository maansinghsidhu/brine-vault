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
import com.northfield.brinevault.cloud.CloudAuthState
import com.northfield.brinevault.cloud.FirebaseAiAssistant
import com.northfield.brinevault.cloud.VaultCloudSyncRepository
import com.northfield.brinevault.data.local.BrineFormulaEntity
import com.northfield.brinevault.data.local.BrineVaultDatabase
import com.northfield.brinevault.data.local.FermentJarEntity
import com.northfield.brinevault.data.local.PhLogEntity
import com.northfield.brinevault.data.prefs.UserPreferencesStore
import com.northfield.brinevault.data.prefs.UserPrefsSnapshot
import com.northfield.brinevault.data.repository.CreateJarRequest
import com.northfield.brinevault.data.repository.FermentRepository
import com.northfield.brinevault.data.repository.VaultBackupExporter
import com.northfield.brinevault.domain.BurpScheduleEngine
import com.northfield.brinevault.domain.FermentType
import com.northfield.brinevault.domain.JarMilestoneSnapshot
import com.northfield.brinevault.domain.MilestoneFilter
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
        database = database,
        onScheduleBurp = { jarId, nextDue -> BurpScheduler.scheduleJarBurp(appContext, jarId, nextDue) },
        onCancelBurp = { jarId -> BurpScheduler.cancelJarBurp(appContext, jarId) },
        onWidgetRefresh = { BrineVaultGlanceWidget.refreshAll(appContext) },
    )
    private val backupExporter = VaultBackupExporter(
        context = appContext,
        database = database,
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
        assembleUiState(data, feat)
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
        if (dispatchNavigationOrModal(event)) return
        if (dispatchJarOrCalc(event)) return
        dispatchProCloudOrExport(event)
    }

    private fun dispatchNavigationOrModal(event: BrineUiEvent): Boolean = when (event) {
        is BrineUiEvent.Navigate -> {
            destinationState.value = event.destination
            true
        }
        is BrineUiEvent.SelectMilestone -> {
            viewModelScope.launch { prefsStore.setSelectedMilestoneId(event.filter.id) }
            true
        }
        is BrineUiEvent.OpenModal -> {
            modalState.update { it.copy(activeModal = event.modal, activeJarDetailId = event.jarId) }
            true
        }
        BrineUiEvent.DismissModal -> {
            modalState.update { it.copy(activeModal = ActiveModal.NONE, activeJarDetailId = null) }
            true
        }
        BrineUiEvent.ClearSnackbar -> {
            modalState.update { it.copy(snackbarMessage = null) }
            true
        }
        BrineUiEvent.ClearPendingShare -> {
            modalState.update { it.copy(pendingShareFile = null) }
            true
        }
        else -> false
    }

    private fun dispatchJarOrCalc(event: BrineUiEvent): Boolean = when (event) {
        BrineUiEvent.CreateSampleKimchi -> {
            viewModelScope.launch {
                val jar = repository.createSampleKimchiJar()
                modalState.update { it.copy(snackbarMessage = "${jar.name} added") }
            }
            true
        }
        is BrineUiEvent.CreateJar -> {
            createJarFromRequest(event)
            true
        }
        is BrineUiEvent.RecordBurp -> {
            viewModelScope.launch {
                repository.recordBurp(event.jarId)?.let { updated ->
                    modalState.update { it.copy(snackbarMessage = "Burped ${updated.name} (total ${updated.burpCount})") }
                }
            }
            true
        }
        is BrineUiEvent.LogPh -> {
            viewModelScope.launch {
                repository.logPhReading(event.jarId, event.phValue, event.notes)?.let { updated ->
                    modalState.update { it.copy(snackbarMessage = "Logged pH ${updated.currentPh}") }
                }
            }
            true
        }
        is BrineUiEvent.ToggleArchive -> {
            viewModelScope.launch {
                repository.toggleArchive(event.jarId)
                modalState.update { it.copy(activeModal = ActiveModal.NONE, activeJarDetailId = null) }
            }
            true
        }
        is BrineUiEvent.DeleteJar -> {
            viewModelScope.launch {
                repository.deleteJar(event.jarId)
                modalState.update {
                    it.copy(activeModal = ActiveModal.NONE, activeJarDetailId = null, snackbarMessage = "Jar removed")
                }
            }
            true
        }
        is BrineUiEvent.UpdateCalculator -> {
            calcState.update(event.transform)
            true
        }
        is BrineUiEvent.ApplyPreset -> {
            val type = FermentType.entries.firstOrNull { it.name == event.preset.fermentType } ?: FermentType.KIMCHI
            val method = SaltingMethod.entries.firstOrNull { it.name == event.preset.method } ?: SaltingMethod.DRY_MASH
            calcState.update {
                it.copy(
                    fermentType = type,
                    method = method,
                    targetSalinityPercent = event.preset.defaultSalinityPercent,
                    targetDays = event.preset.defaultDays.toString(),
                )
            }
            destinationState.value = BrineDestination.CALCULATOR
            true
        }
        BrineUiEvent.StartJarFromCalculator -> {
            val draft = calcState.value
            destinationState.value = BrineDestination.JARS
            createJarFromRequest(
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
            true
        }
        else -> false
    }

    private fun dispatchProCloudOrExport(event: BrineUiEvent) {
        when (event) {
            is BrineUiEvent.SetAiMode -> aiState.update { it.copy(mode = event.mode) }
            is BrineUiEvent.SetAiFermentLabel -> aiState.update { it.copy(fermentLabel = event.label) }
            is BrineUiEvent.AnalyzePhotoUri -> runAiAnalysis(event.uri)
            BrineUiEvent.RunSampleAiCheck -> runAiAnalysis(null)
            is BrineUiEvent.SetDynamicColor -> viewModelScope.launch { prefsStore.setUseDynamicColor(event.enabled) }
            is BrineUiEvent.SetDebugProPreview -> viewModelScope.launch {
                prefsStore.setDebugProPreview(event.enabled)
                billingManager.setDebugPreviewPro(event.enabled)
                if (event.enabled) {
                    modalState.update { it.copy(activeModal = ActiveModal.NONE, snackbarMessage = "Pro Preview enabled") }
                }
            }
            is BrineUiEvent.SelectProPlan -> billingManager.selectPlan(event.plan)
            is BrineUiEvent.PurchaseSelectedPlan -> billingManager.launchPurchase(
                event.activity,
                uiState.value.billing.selectedPlan,
            )
            BrineUiEvent.RestorePurchases -> billingManager.restorePurchases()
            BrineUiEvent.ExportCsv -> viewModelScope.launch {
                val file = withContext(Dispatchers.IO) { backupExporter.buildCsvExportFile() }
                modalState.update { it.copy(pendingShareFile = file to "text/csv") }
            }
            BrineUiEvent.ExportJson -> viewModelScope.launch {
                val file = withContext(Dispatchers.IO) { backupExporter.buildJsonBackupFile() }
                modalState.update { it.copy(pendingShareFile = file to "application/json") }
            }
            is BrineUiEvent.ExportSafetyPdf -> if (!uiState.value.billing.isProActive) {
                modalState.update { it.copy(activeModal = ActiveModal.PAYWALL) }
            } else {
                viewModelScope.launch {
                    val file = withContext(Dispatchers.IO) { backupExporter.buildSafetyPdf(event.jarId) }
                    file?.let { f -> modalState.update { it.copy(pendingShareFile = f to "application/pdf") } }
                }
            }
            is BrineUiEvent.ImportBackupUri -> handleImportBackup(event.uri)
            is BrineUiEvent.SignInCloud -> handleCloudSignIn(event.activity)
            BrineUiEvent.SignOutCloud -> cloudState.value = cloudSync.signOut()
            BrineUiEvent.SyncCloudVault -> handleCloudSync()
            else -> Unit
        }
    }

    private fun createJarFromRequest(event: BrineUiEvent.CreateJar) {
        viewModelScope.launch {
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
            modalState.update {
                it.copy(
                    activeModal = ActiveModal.JAR_DETAIL,
                    activeJarDetailId = created.id,
                    snackbarMessage = "${created.name} scheduled",
                )
            }
        }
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
            aiState.update { it.copy(selectedPreviewBitmap = bitmap, isAnalyzing = false, result = result) }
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
            val result = withContext(Dispatchers.IO) { backupExporter.importBackupBytes(bytes) }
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
            cloudSync.signInWithGoogle(activity).onSuccess { state ->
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

    private fun assembleUiState(data: DataSlice, feat: FeatureSlice): BrineVaultUiState {
        val now = System.currentTimeMillis()
        val milestone = MilestoneFilter.entries.firstOrNull { it.id == data.prefs.selectedMilestoneId }
            ?: MilestoneFilter.ALL
        val activeOnly = data.jars.filter { !it.isArchived }
        val counts = MilestoneFilter.entries.associateWith { filter ->
            activeOnly.count { jar ->
                BurpScheduleEngine.matchesFilter(filter, jar.toMilestoneSnapshot(), now)
            }
        }
        val filtered = if (milestone == MilestoneFilter.ALL) {
            data.jars
        } else {
            activeOnly.filter { jar ->
                BurpScheduleEngine.matchesFilter(milestone, jar.toMilestoneSnapshot(), now)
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
}

private fun FermentJarEntity.toMilestoneSnapshot(): JarMilestoneSnapshot = JarMilestoneSnapshot(
    startedAtMillis = startedAtMillis,
    nextBurpDueAtMillis = nextBurpDueAtMillis,
    currentPh = currentPh,
    targetDays = targetDays,
)
