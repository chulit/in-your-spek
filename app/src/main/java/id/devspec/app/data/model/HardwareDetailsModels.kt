package id.devspec.app.data.model

data class CpuCluster(
    val coreCount: Int,
    val minMhz: Int?,
    val maxMhz: Int?,
    val currentMhzList: List<Int?>
)

data class FeatureFlag(
    val label: String,
    val supported: Boolean
)

data class CodecSummary(
    val audioCodecs: List<String>,
    val videoCodecs: List<String>
)

data class HardwareExtendedDetails(
    val cpuClusters: List<CpuCluster>,
    val vulkanVersion: String?,
    val supportedRefreshRatesHz: List<Int>,
    val hdrFormats: List<String>,
    val wideColorGamut: Boolean,
    val densityBucket: String,
    val dpDimensions: String,
    val aspectRatio: String,
    val ppi: Int,
    val zramUsedBytes: Long,
    val zramTotalBytes: Long,
    val storageFilesystem: String,
    val bt4Features: List<FeatureFlag>,
    val bt5Features: List<FeatureFlag>,
    val audioFeatures: List<FeatureFlag>,
    val audioSampleRateHz: Int?,
    val audioBufferFrames: Int?,
    val codecs: CodecSummary,
    val otherFeatures: List<FeatureFlag>
)
