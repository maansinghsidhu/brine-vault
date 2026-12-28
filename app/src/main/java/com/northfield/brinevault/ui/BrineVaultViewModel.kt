package com.northfield.brinevault.ui

import android.app.Application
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
import com.northfield.brinevault.data.prefs.PreferencesGateway
import com.northfield.brinevault.data.prefs.UserPreferencesStore
import com.northfield.brinevault.data.prefs.UserPrefsSnapshot
import com.northfield.brinevault.data.repository.FermentRepository
import com.northfield.brinevault.data.repository.VaultBackupExporter
import com.northfield.brinevault.domain.BurpScheduleEngine
import com.northfield.brinevault.domain.JarMilestoneSnapshot
import com.northfield.brinevault.domain.MilestoneFilter
import com.northfield.brinevault.notifications.BurpScheduler
import com.northfield.brinevault.widget.BrineVaultGlanceWidget
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BrineVaultViewModel @JvmOverloads constructor(
    application: Application,
    private val database: BrineVaultDatabase = BrineVaultDatabase.getInstance(application),
    private val prefsStore: PreferencesGateway = UserPreferencesStore(application),
    private val billingManager: BillingManager = BillingManager(application),
    aiAssistant: FirebaseAiAssistant = FirebaseAiAssistant(application),
    private val cloudSync: VaultCloudSyncRepository = VaultCloudSyncRepository(application),
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = FermentRepository(
        database = database,
        onScheduleBurp = { jarId, nextDue -> BurpScheduler.scheduleJarBurp(appContext, jarId, nextDue) },
        onCancelBurp = { jarId -> BurpScheduler.cancelJarBurp(appContext, jarId) },
        onWidgetRefresh = { BrineVaultGlanceWidget.refreshAll(appContext) },
    )
    private val controller = BrineActionController(
        core = BrineCoreDeps(
            appContext = appContext,
            scope = viewModelScope,
            repository = repository,
            backupExporter = VaultBackupExporter(
                context = appContext,
                database = database,
                onWidgetRefresh = { BrineVaultGlanceWidget.refreshAll(appContext) },
            ),
        ),
        cloud = BrineCloudDeps(
            prefsStore = prefsStore,
            billingManager = billingManager,
            aiAssistant = aiAssistant,
            cloudSync = cloudSync,
        ),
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
        controller.state.destinationState,
        billingManager.state,
        controller.state.cloudState,
    ) { dest, billing, cloud -> Triple(dest, billing, cloud) }

    private val featureFlow = combine(
        coreFeatureFlow,
        controller.state.calcState,
        controller.state.aiState,
        controller.state.modalState,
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
        controller.state.cloudState.value = cloudSync.currentAuthState()
    }

    fun onEvent(event: BrineUiEvent) {
        controller.handle(event, uiState.value)
    }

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
