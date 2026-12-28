package com.northfield.brinevault.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhSafetyMonitorAndBurpTest {
    @Test
    fun phSafetyThresholdsClassifyBotulismAndShelfStability() {
        assertEquals(PhSafetyStatus.SHELF_STABLE, PhSafetyMonitor.evaluate(3.95))
        assertEquals(PhSafetyStatus.SAFE_ACIDIFIED, PhSafetyMonitor.evaluate(4.45))
        assertEquals(PhSafetyStatus.CAUTION_UNACIDIFIED, PhSafetyMonitor.evaluate(4.65))
        assertEquals(PhSafetyStatus.CAUTION_UNACIDIFIED, PhSafetyMonitor.evaluate(null))
        assertTrue(PhSafetyMonitor.isSafeForShelfStorage(4.1))
        assertFalse(PhSafetyMonitor.isSafeForShelfStorage(4.4))
    }

    @Test
    fun acidificationCurveIncorporatesMeasuredReadingsAndTaper() {
        val curve = PhSafetyMonitor.buildAcidificationCurve(
            fermentType = FermentType.KIMCHI,
            ambientTempC = 21.0,
            targetDays = 10,
            measuredPhByDay = mapOf(3 to 4.18),
        )
        assertEquals(11, curve.size)
        assertEquals(4.18, curve[3].expectedPh, 0.001)
        assertTrue(curve[3].co2Activity > curve[10].co2Activity)
    }

    @Test
    fun adaptiveBurpIntervalsTaperFromActiveDaysToAging() {
        val earlyHours = BurpScheduleEngine.nextBurpIntervalHours(dayNumber = 2, ambientTempC = 21.0)
        val midHours = BurpScheduleEngine.nextBurpIntervalHours(dayNumber = 8, ambientTempC = 21.0)
        val lateHours = BurpScheduleEngine.nextBurpIntervalHours(dayNumber = 18, ambientTempC = 21.0)
        val warmEarly = BurpScheduleEngine.nextBurpIntervalHours(dayNumber = 2, ambientTempC = 27.0)

        assertEquals(12, earlyHours)
        assertEquals(24, midHours)
        assertEquals(48, lateHours)
        assertTrue(warmEarly < earlyHours)
    }

    @Test
    fun milestoneFilterClassifiesActiveTaperingAndAlerts() {
        val now = 1_700_000_000_000L
        val twoDaysAgo = now - 2L * 86_400_000L
        assertTrue(
            BurpScheduleEngine.matchesFilter(
                filter = MilestoneFilter.ACTIVE_BURP,
                jar = JarMilestoneSnapshot(
                    startedAtMillis = twoDaysAgo,
                    nextBurpDueAtMillis = now + 3_600_000L,
                    currentPh = 4.4,
                    targetDays = 7,
                ),
                nowMillis = now,
            ),
        )
        assertTrue(
            BurpScheduleEngine.matchesFilter(
                filter = MilestoneFilter.ALERT,
                jar = JarMilestoneSnapshot(
                    startedAtMillis = twoDaysAgo,
                    nextBurpDueAtMillis = now - 60_000L,
                    currentPh = 4.8,
                    targetDays = 7,
                ),
                nowMillis = now,
            ),
        )
    }
}
