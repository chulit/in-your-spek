package id.devspec.app.data.datasource

import id.devspec.app.data.model.BatterySample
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
    }
}
