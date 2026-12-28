package id.devspec.app.data.model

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

data class SuiteLiveState(
    val isRunning: Boolean = false,
    val currentCategory: SuiteCategory? = null,
    val currentSubtestName: String = "",
    val completedCount: Int = 0,
    val totalCount: Int = 26,
    val liveScore: Int = 0,
    val categoryProgress: Map<SuiteCategory, Float> = emptyMap(),
    val completedSubtests: List<SubtestResult> = emptyList(),
    val thermal: ThermalSnapshot = ThermalSnapshot(),
    val error: String? = null
)

data class SuiteRunResult(
    val timestampMs: Long,
    val durationMs: Long,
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
    val iterations: Int = 3
)
