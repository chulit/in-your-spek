package id.devspec.app.data.util

data class DeviceBrandStyle(
    val badgeText: String,
    val badgeBgColor: Long,
    val badgeTextColor: Long,
    val displayTitle: String
)

/**
 * Resolves recognizable brand badge styling, clean display titles,
 * and Android version codenames without requiring bundled third-party image assets.
 */
object BrandInfo {

    fun resolve(
        brand: String,
        manufacturer: String,
        model: String
    ): DeviceBrandStyle {
        val combined = "$brand $manufacturer $model".lowercase()
        val (badge, bg, fg) = when {
            combined.contains("poco") -> Triple("POCO", 0xFFFFD000L, 0xFF000000L)
            combined.contains("redmi") -> Triple("Redmi", 0xFFFF6700L, 0xFFFFFFFFL)
            combined.contains("xiaomi") || brand.equals("mi", ignoreCase = true) ->
                Triple("MI", 0xFFFF6900L, 0xFFFFFFFFL)
            combined.contains("samsung") -> Triple("SAMSUNG", 0xFF1428A0L, 0xFFFFFFFFL)
            combined.contains("pixel") || combined.contains("google") ->
                Triple("Google", 0xFF4285F4L, 0xFFFFFFFFL)
            combined.contains("oneplus") -> Triple("1+", 0xFFEB0028L, 0xFFFFFFFFL)
            combined.contains("realme") -> Triple("realme", 0xFFFFC915L, 0xFF000000L)
            combined.contains("oppo") -> Triple("OPPO", 0xFF00925FL, 0xFFFFFFFFL)
            combined.contains("iqoo") -> Triple("iQOO", 0xFFFFC400L, 0xFF000000L)
            combined.contains("vivo") -> Triple("vivo", 0xFF415FFFL, 0xFFFFFFFFL)
            combined.contains("infinix") -> Triple("Infinix", 0xFF00C853L, 0xFF000000L)
            combined.contains("tecno") -> Triple("TECNO", 0xFF0055FFL, 0xFFFFFFFFL)
            combined.contains("itel") -> Triple("itel", 0xFFED1C24L, 0xFFFFFFFFL)
            combined.contains("rog") || combined.contains("asus") ->
                Triple("ASUS", 0xFF00539BL, 0xFFFFFFFFL)
            combined.contains("nothing") -> Triple("NOTHING", 0xFF111827L, 0xFFFFFFFFL)
            combined.contains("motorola") || combined.contains("moto") ->
                Triple("MOTO", 0xFF0080C6L, 0xFFFFFFFFL)
            combined.contains("huawei") -> Triple("HUAWEI", 0xFFCF0A2CL, 0xFFFFFFFFL)
            combined.contains("honor") -> Triple("HONOR", 0xFF007DFFL, 0xFFFFFFFFL)
            combined.contains("sony") -> Triple("SONY", 0xFF111111L, 0xFFFFFFFFL)
            combined.contains("nokia") -> Triple("NOKIA", 0xFF124191L, 0xFFFFFFFFL)
            combined.contains("lenovo") -> Triple("Lenovo", 0xFFE2231AL, 0xFFFFFFFFL)
            combined.contains("zte") || combined.contains("nubia") ->
                Triple("nubia", 0xFFDC2626L, 0xFFFFFFFFL)
            else -> {
                val fallback = brand.ifBlank { manufacturer }.ifBlank { "ANDROID" }
                    .take(7)
                    .uppercase()
                Triple(fallback, 0xFF0EA5E9L, 0xFFFFFFFFL)
            }
        }

        val cleanMaker = manufacturer.trim()
        val cleanModel = model.trim()
        val displayTitle = when {
            cleanMaker.isBlank() -> cleanModel.ifBlank { brand }
            cleanModel.startsWith(cleanMaker, ignoreCase = true) -> cleanModel
            combined.contains("poco") && !cleanModel.contains("poco", ignoreCase = true) ->
                "$cleanMaker POCO $cleanModel"
            else -> "$cleanMaker $cleanModel"
        }.trim()

        return DeviceBrandStyle(
            badgeText = badge,
            badgeBgColor = bg,
            badgeTextColor = fg,
            displayTitle = displayTitle
        )
    }

    fun androidCodename(sdkInt: Int): String = when (sdkInt) {
        24, 25 -> "Nougat"
        26, 27 -> "Oreo"
        28 -> "Pie"
        29 -> "Quince Tart"
        30 -> "Red Velvet Cake"
        31, 32 -> "Snow Cone"
        33 -> "Tiramisu"
        34 -> "Upside Down Cake"
        35 -> "Vanilla Ice Cream"
        36 -> "Baklava"
        37 -> "Cinnamon Bun"
        else -> "API $sdkInt"
    }
}
