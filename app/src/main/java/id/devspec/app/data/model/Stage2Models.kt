package id.devspec.app.data.model

data class BatterySample(
    val id: Long = 0L,
    val timestampMs: Long,
    val level: Int,
    val tempC: Float,
    val isCharging: Boolean,
    val isScreenOn: Boolean
)

data class BatteryMonitorSummary(
    val samples: List<BatterySample>,
    val estimatedScreenOnMs: Long,
    val estimatedScreenOffMs: Long,
    val drainPerHourPercent: Float?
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
