package com.northfield.brinevault.domain

import kotlinx.serialization.Serializable

@Serializable
enum class FermentType(
    val displayName: String,
    val defaultSalinityPercent: Double,
    val defaultMethod: SaltingMethod,
    val defaultTargetDays: Int,
    val isKombucha: Boolean = false,
) {
    KIMCHI("Kimchi", 2.5, SaltingMethod.DRY_MASH, 7),
    SAUERKRAUT("Sauerkraut", 2.0, SaltingMethod.DRY_MASH, 14),
    HOT_SAUCE("Lacto Hot Sauce", 3.0, SaltingMethod.SUBMERSION_BRINE, 14),
    PICKLES("Dill Pickles", 3.5, SaltingMethod.SUBMERSION_BRINE, 7),
    TEPACHE("Tepache", 1.5, SaltingMethod.SUBMERSION_BRINE, 4),
    KOMBUCHA("Kombucha 1F/2F", 0.0, SaltingMethod.SUBMERSION_BRINE, 10, isKombucha = true),
}

@Serializable
enum class SaltingMethod(val label: String) {
    SUBMERSION_BRINE("Submersion Brine"),
    DRY_MASH("Dry-Salt / Mash"),
}

enum class MilestoneFilter(val id: String) {
    ALL("all"),
    ACTIVE_BURP("active_burp"),
    TAPERING("tapering"),
    READY("ready"),
    ALERT("alert"),
}

enum class PhSafetyStatus {
    SHELF_STABLE,
    SAFE_ACIDIFIED,
    CAUTION_UNACIDIFIED,
}

enum class BurpStage {
    ACTIVE_CO2,
    TAPERING,
    AGING,
}

enum class AiCheckMode {
    SURFACE_FILM,
    PH_STRIP,
}

data class FermentPreset(
    val id: String,
    val title: String,
    val fermentType: FermentType,
    val method: SaltingMethod,
    val salinityPercent: Double,
    val targetDays: Int,
    val tempRangeC: String,
    val notes: String,
)

data class BrineCalculationResult(
    val method: SaltingMethod,
    val vegWeightGrams: Double,
    val waterWeightGrams: Double,
    val targetSalinityPercent: Double,
    val saltGrams: Double,
    val totalMassGrams: Double,
    val effectiveSalinityPercent: Double,
)

data class DilutionCorrectionResult(
    val initialTotalMassGrams: Double,
    val newTotalMassGrams: Double,
    val dilutedSalinityPercent: Double,
    val additionalSaltGrams: Double,
    val restoredSalinityPercent: Double,
)

data class KombuchaBatchResult(
    val teaVolumeMl: Double,
    val starterTeaMl: Double,
    val freshSweetTeaMl: Double,
    val sugarGrams: Double,
    val looseTeaGrams: Double,
    val primingSugarPer500MlGrams: Double,
    val starterSafetyNote: String,
)

data class CurvePoint(
    val day: Int,
    val expectedPh: Double,
    val co2Activity: Float,
)

data class StrainComparisonRow(
    val fermentType: FermentType,
    val optimalTempC: String,
    val targetSalinityRange: String,
    val peakCo2Window: String,
    val safePhTarget: String,
)

@Serializable
data class ExportJarRecord(
    val id: String,
    val name: String,
    val fermentType: String,
    val method: String,
    val vegWeightGrams: Double,
    val waterWeightGrams: Double,
    val saltGrams: Double,
    val targetSalinityPercent: Double,
    val ambientTempC: Double,
    val startedAtMillis: Long,
    val targetDays: Int,
    val currentPh: Double?,
    val burpCount: Int,
    val isArchived: Boolean,
)

@Serializable
data class ExportBundle(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long,
    val jars: List<ExportJarRecord>,
)
