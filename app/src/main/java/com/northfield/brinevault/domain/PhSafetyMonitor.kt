package com.northfield.brinevault.domain

import kotlin.math.exp
import kotlin.math.max

object PhSafetyMonitor {
    const val SAFE_ACIDIFIED_PH = 4.6
    const val SHELF_STABLE_PH = 4.2

    fun evaluate(phValue: Double?): PhSafetyStatus {
        if (phValue == null) return PhSafetyStatus.CAUTION_UNACIDIFIED
        return when {
            phValue < SHELF_STABLE_PH -> PhSafetyStatus.SHELF_STABLE
            phValue < SAFE_ACIDIFIED_PH -> PhSafetyStatus.SAFE_ACIDIFIED
            else -> PhSafetyStatus.CAUTION_UNACIDIFIED
        }
    }

    fun isSafeForShelfStorage(phValue: Double?): Boolean = phValue != null && phValue < SHELF_STABLE_PH

    fun buildAcidificationCurve(
        fermentType: FermentType,
        ambientTempC: Double,
        targetDays: Int,
        measuredPhByDay: Map<Int, Double> = emptyMap(),
    ): List<CurvePoint> {
        val days = max(7, targetDays.coerceIn(7, 35))
        val tempFactor = when {
            ambientTempC >= 25.0 -> 1.25
            ambientTempC <= 17.0 -> 0.72
            else -> 1.0
        }
        val (startPh, floorPh) = phBoundsFor(fermentType)
        val rate = 0.28 * tempFactor
        return (0..days).map { day ->
            val modelPh = floorPh + (startPh - floorPh) * exp(-rate * day)
            val ph = measuredPhByDay[day] ?: modelPh
            val co2 = BurpScheduleEngine.co2ActivityForDay(day, ambientTempC)
            CurvePoint(
                day = day,
                expectedPh = ph.coerceIn(2.4, 7.5),
                co2Activity = co2,
            )
        }
    }

    private fun phBoundsFor(fermentType: FermentType): Pair<Double, Double> {
        val startPh = when (fermentType) {
            FermentType.KOMBUCHA -> 4.45
            FermentType.TEPACHE -> 5.1
            FermentType.HOT_SAUCE -> 5.4
            else -> 5.8
        }
        val floorPh = when (fermentType) {
            FermentType.KOMBUCHA -> 3.05
            FermentType.SAUERKRAUT -> 3.45
            FermentType.KIMCHI -> 3.65
            FermentType.PICKLES -> 3.75
            FermentType.HOT_SAUCE -> 3.55
            FermentType.TEPACHE -> 3.85
        }
        return startPh to floorPh
    }

    fun strainComparisonMatrix(): List<StrainComparisonRow> = listOf(
        StrainComparisonRow(FermentType.KIMCHI, "18–22 °C", "2.0–2.8%", "Days 1–4", "< 4.2 pH"),
        StrainComparisonRow(FermentType.SAUERKRAUT, "18–21 °C", "2.0–2.5%", "Days 2–6", "< 3.8 pH"),
        StrainComparisonRow(FermentType.HOT_SAUCE, "20–25 °C", "2.5–3.5%", "Days 1–5", "< 4.0 pH"),
        StrainComparisonRow(FermentType.PICKLES, "19–23 °C", "3.0–4.0%", "Days 1–4", "< 4.2 pH"),
        StrainComparisonRow(FermentType.TEPACHE, "22–27 °C", "1.0–1.5%", "Days 1–3", "< 4.3 pH"),
        StrainComparisonRow(FermentType.KOMBUCHA, "23–27 °C", "0% (15% starter)", "2F Days 1–3", "< 3.5 pH"),
    )
}
