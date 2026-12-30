package id.yourspec.app.data.datasource

import id.yourspec.app.data.model.BatterySample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryHistoryDbTest {

    @Test
    fun computeSummary_singleSampleReturnsZeroDurations() {
        val summary = BatteryHistoryDb.computeSummary(
            listOf(BatterySample(1, 0L, 80, 30f, isCharging = false, isScreenOn = true))
        )
        assertEquals(0L, summary.estimatedScreenOnMs)
        assertEquals(0L, summary.estimatedScreenOffMs)
        assertNull(summary.drainPerHourPercent)
    }

    @Test
    fun computeSummary_estimatesSotOffAndDrainRate() {
        val t0 = 0L
        val t1 = 15 * 60 * 1000L // 15 min screen-on, dropped 5%
        val t2 = 30 * 60 * 1000L // 15 min screen-off, dropped 1%
        val samples = listOf(
            BatterySample(1, t0, 80, 31f, isCharging = false, isScreenOn = true),
            BatterySample(2, t1, 75, 34f, isCharging = false, isScreenOn = false),
            BatterySample(3, t2, 74, 29f, isCharging = false, isScreenOn = false)
        )
        val summary = BatteryHistoryDb.computeSummary(samples)
        assertEquals(15 * 60 * 1000L, summary.estimatedScreenOnMs)
        assertEquals(15 * 60 * 1000L, summary.estimatedScreenOffMs)
        assertNotNull(summary.drainPerHourPercent)
        // 6% over 0.5 hr = 12%/hr
        assertEquals(12.0f, summary.drainPerHourPercent!!, 0.01f)
        assertEquals(20.0f, summary.screenOnDrainPerHr!!, 0.01f)
        assertEquals(4.0f, summary.screenOffDrainPerHr!!, 0.01f)
    }

    @Test
    fun extractChargingSessions_groupsContiguousChargingSamples() {
        val base = 1_700_000_000_000L
        val samples = listOf(
            BatterySample(1, base, 33, 35f, isCharging = true, isScreenOn = false, currentMa = 4000, voltageMv = 4200, powerWatts = 16.8f),
            BatterySample(2, base + 20 * 60_000L, 68, 41.2f, isCharging = true, isScreenOn = false, currentMa = 5000, voltageMv = 4300, powerWatts = 29.9f),
            BatterySample(3, base + 40 * 60_000L, 88, 39.0f, isCharging = true, isScreenOn = false, currentMa = 3000, voltageMv = 4350, powerWatts = 21.0f),
            BatterySample(4, base + 58 * 60_000L, 100, 36f, isCharging = true, isScreenOn = false, currentMa = 1000, voltageMv = 4400, powerWatts = 16.0f),
            BatterySample(5, base + 70 * 60_000L, 98, 32f, isCharging = false, isScreenOn = true)
        )
        val sessions = BatteryHistoryDb.extractChargingSessions(samples)
        assertEquals(1, sessions.size)
        val s = sessions.first()
        assertEquals(33, s.startLevel)
        assertEquals(100, s.endLevel)
        assertEquals(67, s.chargedPercent)
        assertEquals(58 * 60_000L, s.durationMs)
        assertEquals(29.9f, s.peakPowerW, 0.01f)
        assertEquals(41.2f, s.maxTempC, 0.01f)
    }
}
