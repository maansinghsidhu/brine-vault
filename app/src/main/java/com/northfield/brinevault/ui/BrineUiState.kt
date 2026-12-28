package com.northfield.brinevault.ui

import android.app.Activity
import android.graphics.Bitmap
import android.net.Uri
import com.northfield.brinevault.billing.BillingUiState
import com.northfield.brinevault.billing.ProPlan
import com.northfield.brinevault.cloud.AiInspectionResult
import com.northfield.brinevault.cloud.CloudAuthState
import com.northfield.brinevault.data.local.BrineFormulaEntity
import com.northfield.brinevault.data.local.FermentJarEntity
import com.northfield.brinevault.data.local.PhLogEntity
import com.northfield.brinevault.data.prefs.UserPrefsSnapshot
import com.northfield.brinevault.domain.AiCheckMode
import com.northfield.brinevault.domain.BrineCalculationResult
import com.northfield.brinevault.domain.DilutionCorrectionResult
import com.northfield.brinevault.domain.DilutionInput
import com.northfield.brinevault.domain.FermentType
import com.northfield.brinevault.domain.KombuchaBatchResult
import com.northfield.brinevault.domain.MilestoneFilter
import com.northfield.brinevault.domain.SalinityCalculator
import com.northfield.brinevault.domain.SaltingMethod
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
            DilutionInput(
                currentVegGrams = dilutionCurrentVegG.toDoubleOrNull() ?: 0.0,
                currentWaterGrams = dilutionCurrentWaterG.toDoubleOrNull() ?: 0.0,
                currentSaltGrams = dilutionCurrentSaltG.toDoubleOrNull() ?: 0.0,
                addedWaterGrams = dilutionAddedWaterG.toDoubleOrNull() ?: 0.0,
                addedVegGrams = dilutionAddedVegG.toDoubleOrNull() ?: 0.0,
                targetSalinityPercent = targetSalinityPercent,
            ),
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
