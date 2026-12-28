package com.northfield.brinevault.domain

import kotlin.math.max
import kotlin.math.roundToLong

data class JarMilestoneSnapshot(
    val startedAtMillis: Long,
    val nextBurpDueAtMillis: Long,
    val currentPh: Double?,
    val targetDays: Int,
)

object BurpScheduleEngine {
    private const val MILLIS_PER_HOUR = 3_600_000L
    private const val MILLIS_PER_DAY = 86_400_000L

    fun dayNumber(startedAtMillis: Long, nowMillis: Long): Int {
        if (nowMillis <= startedAtMillis) return 1
        return ((nowMillis - startedAtMillis) / MILLIS_PER_DAY).toInt() + 1
    }

    fun stageForDay(dayNumber: Int): BurpStage = when {
        dayNumber <= 5 -> BurpStage.ACTIVE_CO2
        dayNumber <= 14 -> BurpStage.TAPERING
        else -> BurpStage.AGING
    }

    fun nextBurpIntervalHours(dayNumber: Int, ambientTempC: Double): Int {
        val baseHours = when {
            dayNumber <= 5 -> 12
            dayNumber <= 10 -> 24
            dayNumber <= 21 -> 48
            else -> 72
        }
        return when {
            ambientTempC >= 25.0 -> max(8, (baseHours * 0.75).toInt())
            ambientTempC <= 17.0 -> (baseHours * 1.35).toInt()
            else -> baseHours
        }
    }

    fun computeNextBurpDueAtMillis(
        startedAtMillis: Long,
        burpAtMillis: Long,
        ambientTempC: Double,
    ): Long {
        val day = dayNumber(startedAtMillis, burpAtMillis)
        val hours = nextBurpIntervalHours(day, ambientTempC)
        return burpAtMillis + hours * MILLIS_PER_HOUR
    }

    fun co2ActivityForDay(day: Int, ambientTempC: Double): Float {
        if (day == 0) return 0.15f
        val peakDay = if (ambientTempC >= 24.0) 2.2f else 3.2f
        val normalized = when {
            day <= peakDay -> 0.35f + 0.65f * (day / peakDay)
            day <= 7 -> 1.0f - ((day - peakDay) / 6.0f) * 0.45f
            day <= 21 -> max(0.12f, 0.55f - ((day - 7) / 14.0f) * 0.43f)
            else -> 0.10f
        }
        return normalized.coerceIn(0.08f, 1.0f)
    }

    fun hoursUntilDue(nextBurpDueAtMillis: Long, nowMillis: Long): Long {
        val diff = nextBurpDueAtMillis - nowMillis
        if (diff <= 0L) return 0L
        return (diff.toDouble() / MILLIS_PER_HOUR).roundToLong()
    }

    fun matchesFilter(
        filter: MilestoneFilter,
        jar: JarMilestoneSnapshot,
        nowMillis: Long,
    ): Boolean {
        val day = dayNumber(jar.startedAtMillis, nowMillis)
        val stage = stageForDay(day)
        val phSafe = jar.currentPh != null && jar.currentPh < PhSafetyMonitor.SAFE_ACIDIFIED_PH
        val burpOverdue = jar.nextBurpDueAtMillis <= nowMillis && day <= jar.targetDays
        val phAlert = day >= 5 && (jar.currentPh == null || jar.currentPh >= PhSafetyMonitor.SAFE_ACIDIFIED_PH)
        return when (filter) {
            MilestoneFilter.ALL -> true
            MilestoneFilter.ACTIVE_BURP -> stage == BurpStage.ACTIVE_CO2
            MilestoneFilter.TAPERING -> stage == BurpStage.TAPERING
            MilestoneFilter.READY -> day >= jar.targetDays || (stage == BurpStage.AGING && phSafe)
            MilestoneFilter.ALERT -> burpOverdue || phAlert
        }
    }
}
