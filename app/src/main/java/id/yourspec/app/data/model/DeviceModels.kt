package id.yourspec.app.data.model

data class CpuCoreInfo(
    val index: Int,
    val currentMhz: Int?,
    val minMhz: Int?,
    val maxMhz: Int?
)

data class DashboardSnapshot(
    val deviceName: String,
    val socName: String,
    val androidVersion: String,
    val cpuCores: List<CpuCoreInfo>,
    val ramUsedBytes: Long,
    val ramTotalBytes: Long,
    val storageUsedBytes: Long,
    val storageTotalBytes: Long,
    val batteryLevel: Int,
    val batteryTempC: Float,
    val batteryStatus: String,
    val batteryPowerWatts: Float?,
    val uptimeMs: Long,
    val deepSleepMs: Long,
    val deepSleepPercent: Float
)

data class HardwareInfo(
    val socName: String,
    val socManufacturer: String,
    val hardwareBoard: String,
    val cpuAbis: List<String>,
    val cpuCoreCount: Int,
    val cpuArchitecture: String,
    val cpuFrequencyRange: String,
    val ramTotalBytes: Long,
    val ramAvailableBytes: Long,
    val storageTotalBytes: Long,
    val storageAvailableBytes: Long,
    val displayResolution: String,
    val displayDensityDpi: Int,
    val displayRefreshRateHz: Float,
    val displaySizeInches: Float,
    val glInfo: String,
    val hasNfc: Boolean,
    val hasBluetooth: Boolean,
    val hasFingerprint: Boolean,
    val hasIrBlaster: Boolean
)

data class DrmSchemeInfo(
    val name: String,
    val vendor: String,
    val version: String,
    val algorithm: String? = null,
    val systemId: String? = null,
    val securityLevel: String? = null,
    val maxHdcpLevel: String? = null
)

data class SystemInfo(
    val brand: String,
    val manufacturer: String,
    val model: String,
    val deviceCodename: String,
    val product: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val buildId: String,
    val buildType: String,
    val fingerprint: String,
    val bootloader: String,
    val radioVersion: String,
    val kernelVersion: String,
    val javaVmVersion: String,
    val rootDetected: Boolean,
    val rootReason: String,
    val isEmulator: Boolean,
    val locale: String,
    val timeZone: String,
    val uptimeMs: Long,
    val deepSleepMs: Long,
    val board: String = "",
    val hardware: String = "",
    val osSkinName: String? = null,
    val buildDate: String = "",
    val architecture: String = "",
    val instructionSets: String = "",
    val firstApiLevel: Int? = null,
    val playSystemUpdate: String? = null,
    val projectTreble: Boolean = false,
    val projectMainline: Boolean = false,
    val dynamicPartitions: Boolean = false,
    val seamlessUpdates: Boolean = false,
    val activeSlot: String? = null,
    val verifiedBootState: String = "Unknown",
    val bootloaderLocked: String = "Unknown",
    val seLinuxMode: String = "Unknown",
    val encryptionStatus: String = "Unknown",
    val sslVersion: String = "Unknown",
    val usbDebugging: Boolean = false,
    val developerOptions: Boolean = false,
    val hasStrongBox: Boolean = false,
    val drmSchemes: List<DrmSchemeInfo> = emptyList()
)

data class BatteryInfo(
    val level: Int,
    val status: String,
    val health: String,
    val plugged: String,
    val technology: String,
    val temperatureC: Float,
    val voltageMv: Int,
    val currentMa: Float?,
    val powerWatts: Float?,
    val chargeCounterMah: Float?,
    val cycleCount: Int?,
    val capacityEstimateMah: Int?
)

data class SimCardInfo(
    val slotIndex: Int,
    val state: String,
    val carrier: String,
    val operatorCode: String,
    val countryIso: String,
    val isRoaming: Boolean,
    val networkType: String
)

data class SimProfileInfo(
    val displayName: String,
    val stateLabel: String,
    val isActive: Boolean,
    val isEmbedded: Boolean
)

data class NetworkInfo(
    val isConnected: Boolean,
    val transportType: String,
    val ipv4Addresses: List<String>,
    val ipv6Addresses: List<String>,
    val wifiSsid: String?,
    val wifiRssiDbm: Int?,
    val wifiLinkSpeedMbps: Int?,
    val wifiFrequencyMhz: Int?,
    val operatorName: String?,
    val countryIso: String?,
    val isRoaming: Boolean,
    val isMetered: Boolean,
    // Wi-Fi extended
    val wifiConnected: Boolean = false,
    val wifiBssid: String? = null,
    val wifiChannel: Int? = null,
    val wifiStandard: String? = null,
    val wifiSignalPercent: Int? = null,
    val wifiDhcpServer: String? = null,
    val wifiGateway: String? = null,
    val wifiSubnetMask: String? = null,
    val wifiDnsList: List<String> = emptyList(),
    val wifiIpv4: String? = null,
    val wifiIpv6: String? = null,
    val wifiSupportedStandards: String? = null,
    val wifiDirectSupported: Boolean = false,
    val wifiAwareSupported: Boolean = false,
    val wifiPasspointSupported: Boolean = false,
    val wifi5GhzSupported: Boolean = false,
    val wifi6GhzSupported: Boolean = false,
    // Mobile extended
    val isDualSim: Boolean = false,
    val phoneType: String = "Unknown",
    val esimSupported: Boolean = false,
    val mobileConnected: Boolean = false,
    val mobileLinkSpeedMbps: Float? = null,
    val mobileInterface: String? = null,
    val mobileDnsList: List<String> = emptyList(),
    val mobileSubnetMask: String? = null,
    val mobileIpv4: String? = null,
    val mobileIpv6: String? = null,
    val mobileSignalDbm: Int? = null,
    val mobileSignalAsu: Int? = null,
    val defaultDataSim: String? = null,
    val defaultVoiceSim: String? = null,
    val defaultSmsSim: String? = null,
    val simCards: List<SimCardInfo> = emptyList(),
    val hasPhonePermission: Boolean = false,
    val simProfiles: List<SimProfileInfo> = emptyList()
)

data class CameraDeviceInfo(
    val id: String,
    val facing: String,
    val megapixels: Float?,
    val pixelArraySize: String,
    val apertures: List<Float>,
    val focalLengthsMm: List<Float>,
    val isoRange: String?,
    val supportsRaw: Boolean,
    val hasFlash: Boolean,
    val hardwareLevel: String,
    val displayLabel: String = "",
    val sensorSizeInches: String? = null,
    val sensorSizeMm: String? = null,
    val pixelSizeUm: String? = null,
    val filterArrangement: String? = null,
    val focal35mmEq: String? = null,
    val cropFactor: String? = null,
    val fovHorizontalDeg: String? = null,
    val shutterSpeedRange: String? = null,
    val hasOis: Boolean = false,
    val hasEis: Boolean = false,
    val hasAeLock: Boolean = false,
    val hasAwbLock: Boolean = false,
    val capabilities: List<String> = emptyList(),
    val exposureModes: List<String> = emptyList(),
    val autofocusModes: List<String> = emptyList(),
    val whiteBalanceModes: List<String> = emptyList(),
    val sceneModes: List<String> = emptyList(),
    val colorEffects: List<String> = emptyList(),
    val maxFaceCount: Int = 0,
    val videoProfiles: List<VideoProfile> = emptyList(),
    val maxVideoFps: Int = 0,
    val hdrVideoFormats: List<String> = emptyList(),
    val supportsHighSpeedVideo: Boolean = false
)

data class VideoProfile(
    val resolutionLabel: String,
    val fpsList: List<Int>
)

data class SensorItem(
    val name: String,
    val vendor: String,
    val type: Int,
    val typeName: String,
    val powerMa: Float,
    val resolution: Float,
    val maxRange: Float,
    val isWakeUp: Boolean = false,
    val minDelayUs: Int = 0,
    val version: Int = 1,
    val reportingMode: String = "Continuous"
)

data class SensorLiveReading(
    val sensorName: String,
    val type: Int,
    val values: List<Float>,
    val timestampMs: Long
)

data class AppItem(
    val label: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val targetSdk: Int,
    val isSystemApp: Boolean,
    val requestedPermissions: List<String>
)

data class BenchmarkResult(
    val cpuSingleScore: Int,
    val cpuMultiScore: Int,
    val memoryScoreMbPerSec: Int,
    val storageWriteMbPerSec: Float,
    val storageReadMbPerSec: Float,
    val totalDurationMs: Long,
    val gpuScore: Int = 0
)

enum class BenchmarkStage {
    IDLE,
    CPU_SINGLE,
    CPU_MULTI,
    MEMORY,
    STORAGE,
    GPU,
    DONE,
    ERROR
}
