package com.northfield.brinevault.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SalinityCalculatorTest {
    @Test
    fun submersionBrineComputesTotalVegPlusWaterSalt() {
        val result = SalinityCalculator.calculate(
            method = SaltingMethod.SUBMERSION_BRINE,
            vegWeightGrams = 600.0,
            waterWeightGrams = 400.0,
            targetSalinityPercent = 3.0,
        )
        assertEquals(30.0, result.saltGrams, 0.05)
        assertEquals(1030.0, result.totalMassGrams, 0.05)
        assertEquals(3.0, result.effectiveSalinityPercent, 0.05)
    }

    @Test
    fun dryMashIgnoresWaterWeight() {
        val result = SalinityCalculator.calculate(
            method = SaltingMethod.DRY_MASH,
            vegWeightGrams = 1200.0,
            waterWeightGrams = 500.0,
            targetSalinityPercent = 2.5,
        )
        assertEquals(0.0, result.waterWeightGrams, 0.001)
        assertEquals(30.0, result.saltGrams, 0.05)
        assertEquals(1230.0, result.totalMassGrams, 0.05)
    }

    @Test
    fun equilibriumDilutionCalculatesExactTopUpSalt() {
        val result = SalinityCalculator.calculateEquilibriumDilution(
            DilutionInput(
                currentVegGrams = 800.0,
                currentWaterGrams = 400.0,
                currentSaltGrams = 30.0,
                addedWaterGrams = 300.0,
                addedVegGrams = 0.0,
                targetSalinityPercent = 2.5,
            ),
        )
        assertEquals(1200.0, result.initialTotalMassGrams, 0.1)
        assertEquals(1500.0, result.newTotalMassGrams, 0.1)
        assertEquals(2.0, result.dilutedSalinityPercent, 0.02)
        assertEquals(7.5, result.additionalSaltGrams, 0.1)
        assertEquals(2.5, result.restoredSalinityPercent, 0.02)
    }

    @Test
    fun kombuchaScalerComputesStarterSweetTeaSugarAndLeaf() {
        val result = SalinityCalculator.calculateKombucha(
            teaVolumeMl = 2000.0,
            starterRatioPercent = 15.0,
            sugarGramsPerLiter = 70.0,
            teaGramsPerLiter = 8.0,
        )
        assertEquals(300.0, result.starterTeaMl, 0.1)
        assertEquals(1700.0, result.freshSweetTeaMl, 0.1)
        assertEquals(119.0, result.sugarGrams, 0.1)
        assertEquals(13.6, result.looseTeaGrams, 0.1)
        assertTrue(result.starterSafetyNote.contains("15%"))
    }
}
