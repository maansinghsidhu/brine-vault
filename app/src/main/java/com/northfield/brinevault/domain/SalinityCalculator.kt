package com.northfield.brinevault.domain

import kotlin.math.max
import kotlin.math.round

data class DilutionInput(
    val currentVegGrams: Double,
    val currentWaterGrams: Double,
    val currentSaltGrams: Double,
    val addedWaterGrams: Double,
    val addedVegGrams: Double,
    val targetSalinityPercent: Double,
)

object SalinityCalculator {
    private const val MAX_SALINITY_PERCENT = 15.0
    private const val MIN_SALINITY_PERCENT = 0.0

    fun calculate(
        method: SaltingMethod,
        vegWeightGrams: Double,
        waterWeightGrams: Double,
        targetSalinityPercent: Double,
    ): BrineCalculationResult {
        val safeVeg = safeNonNegative(vegWeightGrams)
        val safeWater = if (method == SaltingMethod.DRY_MASH) 0.0 else safeNonNegative(waterWeightGrams)
        val safeSalinity = safeNonNegative(targetSalinityPercent).coerceIn(MIN_SALINITY_PERCENT, MAX_SALINITY_PERCENT)
        val baseMass = when (method) {
            SaltingMethod.SUBMERSION_BRINE -> safeVeg + safeWater
            SaltingMethod.DRY_MASH -> safeVeg
        }
        val saltGrams = roundTo1Decimal(baseMass * (safeSalinity / 100.0))
        val totalMass = roundTo1Decimal(baseMass + saltGrams)
        val effectivePercent = if (baseMass > 0.0) {
            roundTo2Decimals((saltGrams / baseMass) * 100.0)
        } else {
            0.0
        }
        return BrineCalculationResult(
            method = method,
            vegWeightGrams = safeVeg,
            waterWeightGrams = safeWater,
            targetSalinityPercent = safeSalinity,
            saltGrams = saltGrams,
            totalMassGrams = totalMass,
            effectiveSalinityPercent = effectivePercent,
        )
    }

    fun calculateEquilibriumDilution(input: DilutionInput): DilutionCorrectionResult {
        val safeInitialMass = safeNonNegative(input.currentVegGrams) + safeNonNegative(input.currentWaterGrams)
        val safeCurrentSalt = safeNonNegative(input.currentSaltGrams)
        val safeAdded = safeNonNegative(input.addedWaterGrams) + safeNonNegative(input.addedVegGrams)
        val newMass = safeInitialMass + safeAdded
        val safeTarget = safeNonNegative(input.targetSalinityPercent)
            .coerceIn(MIN_SALINITY_PERCENT, MAX_SALINITY_PERCENT)
        val dilutedPct = if (newMass > 0.0) {
            roundTo2Decimals((safeCurrentSalt / newMass) * 100.0)
        } else {
            0.0
        }
        val requiredTotalSalt = newMass * (safeTarget / 100.0)
        val additionalSalt = roundTo1Decimal(max(0.0, requiredTotalSalt - safeCurrentSalt))
        val finalSalt = safeCurrentSalt + additionalSalt
        val restoredPct = if (newMass > 0.0) {
            roundTo2Decimals((finalSalt / newMass) * 100.0)
        } else {
            0.0
        }
        return DilutionCorrectionResult(
            initialTotalMassGrams = roundTo1Decimal(safeInitialMass),
            newTotalMassGrams = roundTo1Decimal(newMass),
            dilutedSalinityPercent = dilutedPct,
            additionalSaltGrams = additionalSalt,
            restoredSalinityPercent = restoredPct,
        )
    }

    fun calculateKombucha(
        teaVolumeMl: Double,
        starterRatioPercent: Double,
        sugarGramsPerLiter: Double,
        teaGramsPerLiter: Double,
        primingGramsPer500Ml: Double = 4.0,
    ): KombuchaBatchResult {
        val safeVol = max(100.0, safeNonNegative(teaVolumeMl))
        val safeStarterPct = safeNonNegative(starterRatioPercent).coerceIn(5.0, 35.0)
        val starterMl = roundTo1Decimal(safeVol * (safeStarterPct / 100.0))
        val freshTeaMl = roundTo1Decimal(max(0.0, safeVol - starterMl))
        val litersForSweetTea = freshTeaMl / 1000.0
        val sugarGrams = roundTo1Decimal(safeNonNegative(sugarGramsPerLiter) * litersForSweetTea)
        val teaGrams = roundTo1Decimal(safeNonNegative(teaGramsPerLiter) * litersForSweetTea)
        val priming = roundTo1Decimal(safeNonNegative(primingGramsPer500Ml))
        val starterNote = if (safeStarterPct >= 15.0) {
            "Strong 15%+ acidic starter lowers initial pH below 4.5 to block mold."
        } else {
            "Use verified mature starter (<4.2 pH) or raise starter ratio to 15%."
        }
        return KombuchaBatchResult(
            teaVolumeMl = roundTo1Decimal(safeVol),
            starterTeaMl = starterMl,
            freshSweetTeaMl = freshTeaMl,
            sugarGrams = sugarGrams,
            looseTeaGrams = teaGrams,
            primingSugarPer500MlGrams = priming,
            starterSafetyNote = starterNote,
        )
    }

    private fun safeNonNegative(value: Double): Double = if (value.isFinite()) max(0.0, value) else 0.0

    private fun roundTo1Decimal(value: Double): Double = round(value * 10.0) / 10.0

    private fun roundTo2Decimals(value: Double): Double = round(value * 100.0) / 100.0
}
