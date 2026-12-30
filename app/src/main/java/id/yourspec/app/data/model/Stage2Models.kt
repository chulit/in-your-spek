package id.yourspec.app.data.model

data class BatterySample(
    val id: Long = 0L,
    val timestampMs: Long,
    val level: Int,
    val tempC: Float,
    val isCharging: Boolean,
    val isScreenOn: Boolean,
    val currentMa: Int = 0,
    val voltageMv: Int = 0,
    val powerWatts: Float = 0f
)

data class ChargingSession(
    val startTimeMs: Long,
    val endTimeMs: Long,
    val startLevel: Int,
    val endLevel: Int,
    val avgPowerW: Float,
    val peakPowerW: Float,
    val maxTempC: Float,
    val sampleCount: Int
) {
    val durationMs: Long get() = (endTimeMs - startTimeMs).coerceAtLeast(0L)
    val chargedPercent: Int get() = (endLevel - startLevel).coerceAtLeast(0)
    fun estimatedMah(designMah: Int): Int = ((chargedPercent / 100f) * designMah).toInt()
}

data class DailyBatteryStat(
    val dayInitial: String,
    val dayKey: String,
    val isToday: Boolean,
    val chargesCount: Int,
    val chargingTimeMs: Long,
    val chargedPercent: Int,
    val avgPowerW: Float,
    val drainPercentPerHr: Float? = null
)

data class BatteryMonitorSummary(
    val samples: List<BatterySample>,
    val estimatedScreenOnMs: Long,
    val estimatedScreenOffMs: Long,
    val drainPerHourPercent: Float?,
    val screenOnDrainPerHr: Float? = null,
    val screenOffDrainPerHr: Float? = null,
    val screenOnAvgTempC: Float? = null,
    val screenOffAvgTempC: Float? = null,
    val screenOnPercentDrop: Int = 0,
    val screenOffPercentDrop: Int = 0,
    val totalPluggedInMs: Long = 0L,
    val lastChargeSession: ChargingSession? = null,
    val chargingSessions: List<ChargingSession> = emptyList(),
    val dailyChargingStats: List<DailyBatteryStat> = emptyList()
)

data class UsbDeviceEntry(
    val deviceName: String,
    val productName: String,
    val manufacturerName: String,
    val vendorId: Int,
    val productId: Int,
    val deviceClass: Int
)

data class WifiScanEntry(
    val ssid: String,
    val bssid: String,
    val rssiDbm: Int,
    val frequencyMhz: Int,
    val capabilities: String
)

data class IntegrityReport(
    val isRooted: Boolean,
    val isEmulator: Boolean,
    val isDebuggableBuild: Boolean,
    val verifiedBootState: String,
    val bootloaderStatus: String,
    val buildTags: String
)
