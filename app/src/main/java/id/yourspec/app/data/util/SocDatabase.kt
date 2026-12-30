package id.yourspec.app.data.util

data class SocSpec(
    val matchKeys: List<String>,
    val commercialName: String,
    val manufacturer: String,
    val processNode: String,
    val gpu: String,
    val cpuLayout: String
)

/**
 * Curated offline SoC database providing commercial names, process nodes,
 * and GPU details that Android's Build APIs do not expose directly.
 */
object SocDatabase {

    private val entries = listOf(
        // Qualcomm Snapdragon
        SocSpec(
            matchKeys = listOf("sm8750", "sun"),
            commercialName = "Snapdragon 8 Elite",
            manufacturer = "Qualcomm",
            processNode = "3 nm (TSMC N3E)",
            gpu = "Adreno 830",
            cpuLayout = "2+6 Oryon"
        ),
        SocSpec(
            matchKeys = listOf("sm8650", "pineapple"),
            commercialName = "Snapdragon 8 Gen 3",
            manufacturer = "Qualcomm",
            processNode = "4 nm (TSMC N4P)",
            gpu = "Adreno 750",
            cpuLayout = "1+3+2+2 Cortex-X4/A720/A520"
        ),
        SocSpec(
            matchKeys = listOf("sm8550", "kalama"),
            commercialName = "Snapdragon 8 Gen 2",
            manufacturer = "Qualcomm",
            processNode = "4 nm (TSMC N4)",
            gpu = "Adreno 740",
            cpuLayout = "1+2+2+3 Cortex-X3/A715/A710/A510"
        ),
        SocSpec(
            matchKeys = listOf("sm8475", "cape"),
            commercialName = "Snapdragon 8+ Gen 1",
            manufacturer = "Qualcomm",
            processNode = "4 nm (TSMC N4)",
            gpu = "Adreno 730",
            cpuLayout = "1+3+4 Cortex-X2/A710/A510"
        ),
        SocSpec(
            matchKeys = listOf("sm8450", "taro"),
            commercialName = "Snapdragon 8 Gen 1",
            manufacturer = "Qualcomm",
            processNode = "4 nm (Samsung 4LPX)",
            gpu = "Adreno 730",
            cpuLayout = "1+3+4 Cortex-X2/A710/A510"
        ),
        SocSpec(
            matchKeys = listOf("sm8635", "cliffs"),
            commercialName = "Snapdragon 8s Gen 3",
            manufacturer = "Qualcomm",
            processNode = "4 nm (TSMC N4)",
            gpu = "Adreno 735",
            cpuLayout = "1+4+3 Cortex-X4/A720/A520"
        ),
        SocSpec(
            matchKeys = listOf("sm7550", "crow"),
            commercialName = "Snapdragon 7 Gen 3",
            manufacturer = "Qualcomm",
            processNode = "4 nm (TSMC N4)",
            gpu = "Adreno 720",
            cpuLayout = "1+3+4 Cortex-A715/A510"
        ),
        SocSpec(
            matchKeys = listOf("sm7475", "ukee"),
            commercialName = "Snapdragon 7+ Gen 2",
            manufacturer = "Qualcomm",
            processNode = "4 nm (TSMC N4)",
            gpu = "Adreno 725",
            cpuLayout = "1+3+4 Cortex-X2/A710/A510"
        ),
        SocSpec(
            matchKeys = listOf("sm6450", "parrot"),
            commercialName = "Snapdragon 6 Gen 1",
            manufacturer = "Qualcomm",
            processNode = "4 nm",
            gpu = "Adreno 710",
            cpuLayout = "4+4 Cortex-A78/A55"
        ),
        // MediaTek
        SocSpec(
            matchKeys = listOf("mt6991z", "dimensity 9500s"),
            commercialName = "Dimensity 9500s",
            manufacturer = "MediaTek",
            processNode = "3 nm",
            gpu = "Mali-G925-Immortalis MC11",
            cpuLayout = "1+3+4 Cortex-X925/X4/A720"
        ),
        SocSpec(
            matchKeys = listOf("mt6991", "dimensity 9400"),
            commercialName = "Dimensity 9400",
            manufacturer = "MediaTek",
            processNode = "3 nm (TSMC N3E)",
            gpu = "Immortalis-G925",
            cpuLayout = "1+3+4 Cortex-X925/X4/A720"
        ),
        SocSpec(
            matchKeys = listOf("mt6989", "dimensity 9300"),
            commercialName = "Dimensity 9300",
            manufacturer = "MediaTek",
            processNode = "4 nm (TSMC N4P)",
            gpu = "Immortalis-G720",
            cpuLayout = "4+4 Cortex-X4/A720"
        ),
        SocSpec(
            matchKeys = listOf("mt6985", "dimensity 9200"),
            commercialName = "Dimensity 9200",
            manufacturer = "MediaTek",
            processNode = "4 nm (TSMC N4)",
            gpu = "Immortalis-G715",
            cpuLayout = "1+3+4 Cortex-X3/A715/A510"
        ),
        SocSpec(
            matchKeys = listOf("mt6897", "dimensity 8300"),
            commercialName = "Dimensity 8300",
            manufacturer = "MediaTek",
            processNode = "4 nm (TSMC N4)",
            gpu = "Mali-G615 MC6",
            cpuLayout = "4+4 Cortex-A715/A510"
        ),
        SocSpec(
            matchKeys = listOf("mt6895", "dimensity 8100"),
            commercialName = "Dimensity 8100",
            manufacturer = "MediaTek",
            processNode = "5 nm (TSMC N5)",
            gpu = "Mali-G610 MC6",
            cpuLayout = "4+4 Cortex-A78/A55"
        ),
        SocSpec(
            matchKeys = listOf("mt6789", "helio g99"),
            commercialName = "Helio G99",
            manufacturer = "MediaTek",
            processNode = "6 nm (TSMC N6)",
            gpu = "Mali-G57 MC2",
            cpuLayout = "2+6 Cortex-A76/A55"
        ),
        // Google Tensor
        SocSpec(
            matchKeys = listOf("tensor g4", "zumapro"),
            commercialName = "Google Tensor G4",
            manufacturer = "Google",
            processNode = "4 nm (Samsung 4LPP+)",
            gpu = "Mali-G715 MC7",
            cpuLayout = "1+3+4 Cortex-X4/A720/A520"
        ),
        SocSpec(
            matchKeys = listOf("tensor g3", "zuma"),
            commercialName = "Google Tensor G3",
            manufacturer = "Google",
            processNode = "4 nm (Samsung 4LPP)",
            gpu = "Immortalis-G715 MC10",
            cpuLayout = "1+4+4 Cortex-X3/A715/A510"
        ),
        SocSpec(
            matchKeys = listOf("tensor g2", "gs201"),
            commercialName = "Google Tensor G2",
            manufacturer = "Google",
            processNode = "5 nm",
            gpu = "Mali-G710 MP7",
            cpuLayout = "2+2+4 Cortex-X1/A78/A55"
        ),
        // Samsung Exynos
        SocSpec(
            matchKeys = listOf("s5e9945", "exynos 2400"),
            commercialName = "Exynos 2400",
            manufacturer = "Samsung",
            processNode = "4 nm (Samsung 4LPP+)",
            gpu = "Xclipse 940",
            cpuLayout = "1+2+3+4 Cortex-X4/A720/A520"
        ),
        SocSpec(
            matchKeys = listOf("s5e9925", "exynos 2200"),
            commercialName = "Exynos 2200",
            manufacturer = "Samsung",
            processNode = "4 nm (Samsung 4LPE)",
            gpu = "Xclipse 920",
            cpuLayout = "1+3+4 Cortex-X2/A710/A510"
        ),
        SocSpec(
            matchKeys = listOf("s5e8835", "exynos 1380"),
            commercialName = "Exynos 1380",
            manufacturer = "Samsung",
            processNode = "5 nm",
            gpu = "Mali-G68 MP5",
            cpuLayout = "4+4 Cortex-A78/A55"
        )
    )

    fun lookup(rawSocName: String?, board: String? = null): SocSpec? {
        val candidates = listOfNotNull(rawSocName, board)
            .map { it.lowercase() }
            .filter { it.isNotBlank() }
        if (candidates.isEmpty()) return null
        return entries.firstOrNull { spec ->
            candidates.any { candidate ->
                spec.matchKeys.any { key -> candidate.contains(key) }
            }
        }
    }
}
