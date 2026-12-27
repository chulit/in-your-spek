package id.devspec.app.data.util

data class RankingTier(
    val label: String,
    val cpuMultiRef: Int,
    val gpuRef: Int
)

/**
 * Built-in local reference ranking tiers so users can compare their benchmark scores
 * immediately without requiring an external backend server.
 */
object BenchmarkRankings {

    val referenceTiers = listOf(
        RankingTier("Flagship (e.g., SD 8 Elite / D9400)", cpuMultiRef = 6500, gpuRef = 1800),
        RankingTier("Upper Flagship (e.g., SD 8 Gen 3)", cpuMultiRef = 5200, gpuRef = 1400),
        RankingTier("Upper Mid-Range (e.g., SD 7+ Gen 2)", cpuMultiRef = 3800, gpuRef = 1000),
        RankingTier("Mid-Range (e.g., SD 6 Gen 1 / G99)", cpuMultiRef = 2600, gpuRef = 650),
        RankingTier("Entry-Level", cpuMultiRef = 1400, gpuRef = 350)
    )

    fun classifyCpuTier(cpuMultiScore: Int): String = when {
        cpuMultiScore >= 6000 -> "Top 5% — Flagship Tier"
        cpuMultiScore >= 4600 -> "Top 15% — Upper Flagship Tier"
        cpuMultiScore >= 3200 -> "Top 35% — Upper Mid-Range Tier"
        cpuMultiScore >= 2000 -> "Top 65% — Mid-Range Tier"
        else -> "Entry-Level Tier"
    }
}
