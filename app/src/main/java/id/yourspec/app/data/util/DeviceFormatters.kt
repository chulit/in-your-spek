package id.yourspec.app.data.util

import java.util.Locale
import kotlin.math.abs

/**
 * Pure JVM helper functions for formatting and normalizing hardware metrics.
 * Kept Android-free so they can be unit-tested directly.
 */
object DeviceFormatters {

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var index = 0
        while (value >= 1024.0 && index < units.lastIndex) {
            value /= 1024.0
            index++
        }
        return if (index <= 1) {
            String.format(Locale.US, "%.0f %s", value, units[index])
        } else {
            String.format(Locale.US, "%.2f %s", value, units[index])
        }
    }

    fun formatDuration(millis: Long): String {
        if (millis <= 0L) return "0m"
        val totalSeconds = millis / 1000L
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return buildString {
            if (days > 0) append("${days}d ")
            if (hours > 0 || days > 0) append("${hours}h ")
            if (minutes > 0 || hours > 0 || days > 0) append("${minutes}m")
            if (days == 0L && hours == 0L && minutes == 0L) append("${seconds}s")
        }.trim()
    }

    fun formatDurationWithSeconds(millis: Long): String {
        if (millis <= 0L) return "0s"
        val totalSeconds = millis / 1000L
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return buildString {
            if (days > 0) append("${days}d ")
            if (hours > 0 || days > 0) append("${hours}h ")
            if (minutes > 0 || hours > 0 || days > 0) append("${minutes}m ")
            append("${seconds}s")
        }.trim()
    }

    fun formatMhz(mhz: Int?): String {
        if (mhz == null || mhz <= 0) return "Restricted"
        return if (mhz >= 1000) {
            String.format(Locale.US, "%.2f GHz", mhz / 1000.0)
        } else {
            "$mhz MHz"
        }
    }

    /**
     * Normalizes Android's BATTERY_PROPERTY_CURRENT_NOW across vendors.
     * Some devices report microamperes (µA), others report milliamperes (mA).
     */
    fun normalizeCurrentToMa(rawCurrent: Int?): Float? {
        if (rawCurrent == null || rawCurrent == 0 || rawCurrent == Int.MIN_VALUE) return null
        return if (abs(rawCurrent) > 10_000) {
            rawCurrent / 1000f
        } else {
            rawCurrent.toFloat()
        }
    }

    fun computePowerWatts(voltageMv: Int, currentMa: Float?): Float? {
        if (voltageMv <= 0 || currentMa == null) return null
        val voltageV = voltageMv / 1000f
        val currentA = abs(currentMa) / 1000f
        return voltageV * currentA
    }

    fun computeDeepSleep(elapsedRealtimeMs: Long, uptimeMs: Long): Pair<Long, Float> {
        if (elapsedRealtimeMs <= 0L) return 0L to 0f
        val deepSleepMs = (elapsedRealtimeMs - uptimeMs).coerceAtLeast(0L)
        val percent = (deepSleepMs.toFloat() / elapsedRealtimeMs.toFloat() * 100f)
            .coerceIn(0f, 100f)
        return deepSleepMs to percent
    }

    fun parseCpuFreqKhzToMhz(raw: String?): Int? {
        val khz = raw?.trim()?.toLongOrNull() ?: return null
        if (khz <= 0L) return null
        return (khz / 1000L).toInt()
    }
}
