package id.yourspec.app.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceFormattersTest {

    @Test
    fun formatBytes_scalesCorrectly() {
        assertEquals("0 B", DeviceFormatters.formatBytes(0))
        assertEquals("512 B", DeviceFormatters.formatBytes(512))
        assertEquals("1.00 MB", DeviceFormatters.formatBytes(1024L * 1024L))
        assertEquals("2.50 GB", DeviceFormatters.formatBytes((2.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun formatDuration_formatsDaysHoursMinutesSeconds() {
        assertEquals("0m", DeviceFormatters.formatDuration(0))
        assertEquals("45s", DeviceFormatters.formatDuration(45_000))
        assertEquals("2h 15m", DeviceFormatters.formatDuration((2 * 3600 + 15 * 60) * 1000L))
        assertEquals("1d 3h 5m", DeviceFormatters.formatDuration((86400 + 3 * 3600 + 5 * 60) * 1000L))
    }

    @Test
    fun normalizeCurrentToMa_handlesMicroAndMilliAmps() {
        assertNull(DeviceFormatters.normalizeCurrentToMa(null))
        assertNull(DeviceFormatters.normalizeCurrentToMa(0))
        assertEquals(-450f, DeviceFormatters.normalizeCurrentToMa(-450))
        assertEquals(-1250f, DeviceFormatters.normalizeCurrentToMa(-1_250_000))
        assertEquals(2000f, DeviceFormatters.normalizeCurrentToMa(2_000_000))
    }

    @Test
    fun computePowerWatts_calculatesExpectedMagnitude() {
        assertNull(DeviceFormatters.computePowerWatts(0, -1000f))
        assertNull(DeviceFormatters.computePowerWatts(4000, null))
        val watts = DeviceFormatters.computePowerWatts(4000, -1500f)
        assertNotNull(watts)
        assertEquals(6.0f, watts!!, 0.001f)
    }

    @Test
    fun computeDeepSleep_clampsAndComputesPercentage() {
        val (sleepMs, pct) = DeviceFormatters.computeDeepSleep(100_000L, 40_000L)
        assertEquals(60_000L, sleepMs)
        assertEquals(60.0f, pct, 0.01f)

        val (zeroSleep, zeroPct) = DeviceFormatters.computeDeepSleep(10_000L, 20_000L)
        assertEquals(0L, zeroSleep)
        assertEquals(0f, zeroPct, 0.01f)
    }

    @Test
    fun parseCpuFreqKhzToMhz_parsesValidAndRejectsInvalid() {
        assertEquals(2400, DeviceFormatters.parseCpuFreqKhzToMhz("2400000\n"))
        assertNull(DeviceFormatters.parseCpuFreqKhzToMhz(""))
        assertNull(DeviceFormatters.parseCpuFreqKhzToMhz("N/A"))
        assertNull(DeviceFormatters.parseCpuFreqKhzToMhz("0"))
    }
}
