package id.yourspec.app.data.model

data class LanHost(
    val ipAddress: String,
    val hostname: String,
    val isSelf: Boolean,
    val openPortHint: Int?
)

data class AppUsageEntry(
    val packageName: String,
    val appLabel: String,
    val foregroundTimeMs: Long
)

data class ProcessMemorySnapshot(
    val appHeapUsedMb: Float,
    val appHeapMaxMb: Float,
    val systemAvailableBytes: Long,
    val systemTotalBytes: Long,
    val isLowMemory: Boolean,
    val runningProcesses: List<String>
)

data class ShizukuStatus(
    val isInstalled: Boolean,
    val versionName: String?,
    val note: String
)
