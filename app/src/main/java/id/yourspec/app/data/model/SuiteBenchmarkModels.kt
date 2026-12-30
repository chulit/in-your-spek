package id.yourspec.app.data.model

enum class BenchmarkMode(
    val label: String,
    val subtitle: String,
    val iterations: Int,
    val cooldownSec: Int,
    val minSubtestMs: Long
) {
    QUICK(
        label = "Quick run",
        subtitle = "~30–45s · 2 iter · fast check",
        iterations = 2,
        cooldownSec = 0,
        minSubtestMs = 250L
    ),
    SUSTAINED(
        label = "Sustained stress",
        subtitle = "~2–3m · 3 iter · thermal test",
        iterations = 3,
        cooldownSec = 3,
        minSubtestMs = 700L
    )
}

enum class SuiteCategory(val label: String) {
    CPU("CPU"),
    MEMORY("Memory"),
    DISK("Disk"),
    GPU("GPU")
}

data class SubtestResult(
    val id: String,
    val category: SuiteCategory,
    val name: String,
    val rawValueLabel: String,
    val score: Int,
    val samples: List<Float>,
    val referenceScore: Int = 5000
)

data class ThermalSnapshot(
    val statusLabel: String = "NORMAL",
    val headroom: Float? = null,
    val batteryTempC: Float? = null
)

data class TimelinePoint(
    val elapsedSec: Float,
    val batteryTempC: Float?,
    val cpuAvgMhz: Int?,
    val headroom: Float?,
    val liveScore: Int
)

data class SuiteLiveState(
    val isRunning: Boolean = false,
    val mode: BenchmarkMode = BenchmarkMode.QUICK,
    val currentCategory: SuiteCategory? = null,
    val currentSubtestName: String = "",
    val completedCount: Int = 0,
    val totalCount: Int = 26,
    val liveScore: Int = 0,
    val categoryProgress: Map<SuiteCategory, Float> = emptyMap(),
    val completedSubtests: List<SubtestResult> = emptyList(),
    val thermal: ThermalSnapshot = ThermalSnapshot(),
    val timeline: List<TimelinePoint> = emptyList(),
    val error: String? = null
)

data class SuiteRunResult(
    val timestampMs: Long,
    val durationMs: Long,
    val mode: BenchmarkMode = BenchmarkMode.QUICK,
    val overallScore: Int,
    val cpuScore: Int,
    val cpuGeneralScore: Int,
    val cpuCryptoScore: Int,
    val memoryScore: Int,
    val diskScore: Int,
    val gpuScore: Int,
    val gpuGraphicsScore: Int,
    val gpuComputeScore: Int,
    val stabilityPercent: Float,
    val startTempC: Float?,
    val endTempC: Float?,
    val thermalVerdict: String,
    val subtests: List<SubtestResult>,
    val iterations: Int = 3,
    val timeline: List<TimelinePoint> = emptyList()
)

data class BenchmarkHistoryEntry(
    val id: Long,
    val timestampMs: Long,
    val modeName: String,
    val durationMs: Long,
    val overallScore: Int,
    val cpuScore: Int,
    val memoryScore: Int,
    val diskScore: Int,
    val gpuScore: Int,
    val stabilityPercent: Float,
    val startTempC: Float?,
    val endTempC: Float?,
    val thermalVerdict: String
)
