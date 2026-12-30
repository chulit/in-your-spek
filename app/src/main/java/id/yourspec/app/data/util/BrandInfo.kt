package id.yourspec.app.data.util

import androidx.annotation.DrawableRes
import id.yourspec.app.R

data class DeviceBrandStyle(
    val badgeText: String,
    val badgeBgColor: Long,
    val badgeTextColor: Long,
    val displayTitle: String,
    @DrawableRes val logoRes: Int? = null,
    val logoTintable: Boolean = false,
    val logoFullBleed: Boolean = false
)

/**
 * Resolves recognizable brand styling, real bundled logo drawables
 * (Vector Drawable XML / WebP), clean display titles, and Android codenames.
 */
object BrandInfo {

    fun resolve(
        brand: String,
        manufacturer: String,
        model: String
    ): DeviceBrandStyle {
        val combined = "$brand $manufacturer $model".lowercase()
        val match = when {
            combined.contains("poco") ->
                BrandSpec("POCO", 0xFFFFD000L, 0xFF000000L, R.drawable.logo_poco, false, fullBleed = true)
            combined.contains("redmi") ->
                BrandSpec("Redmi", 0xFFFF6700L, 0xFFFFFFFFL, R.drawable.logo_redmi, false)
            combined.contains("xiaomi") || brand.equals("mi", ignoreCase = true) ->
                BrandSpec("MI", 0xFFFF6900L, 0xFFFFFFFFL, R.drawable.logo_xiaomi, true)
            combined.contains("samsung") ->
                BrandSpec("SAMSUNG", 0xFF1428A0L, 0xFFFFFFFFL, R.drawable.logo_samsung, true)
            combined.contains("pixel") || combined.contains("google") ->
                BrandSpec("Google", 0xFF4285F4L, 0xFFFFFFFFL, R.drawable.logo_google, true)
            combined.contains("oneplus") ->
                BrandSpec("1+", 0xFFEB0028L, 0xFFFFFFFFL, R.drawable.logo_oneplus, true)
            combined.contains("realme") ->
                BrandSpec("realme", 0xFFFFC915L, 0xFF000000L, R.drawable.logo_realme, false)
            combined.contains("oppo") ->
                BrandSpec("OPPO", 0xFF00925FL, 0xFFFFFFFFL, R.drawable.logo_oppo, true)
            combined.contains("iqoo") ->
                BrandSpec("iQOO", 0xFFFFC400L, 0xFF000000L, R.drawable.logo_iqoo, false)
            combined.contains("vivo") ->
                BrandSpec("vivo", 0xFF415FFFL, 0xFFFFFFFFL, R.drawable.logo_vivo, true)
            combined.contains("infinix") ->
                BrandSpec("Infinix", 0xFF00C853L, 0xFF000000L, R.drawable.logo_infinix, false)
            combined.contains("tecno") ->
                BrandSpec("TECNO", 0xFF0055FFL, 0xFFFFFFFFL, R.drawable.logo_tecno, false)
            combined.contains("itel") ->
                BrandSpec("itel", 0xFFED1C24L, 0xFFFFFFFFL, R.drawable.logo_itel, false)
            combined.contains("rog") || combined.contains("asus") ->
                BrandSpec("ASUS", 0xFF00539BL, 0xFFFFFFFFL, R.drawable.logo_asus, true)
            combined.contains("nothing") ->
                BrandSpec("NOTHING", 0xFF111827L, 0xFFFFFFFFL, R.drawable.logo_nothing, false)
            combined.contains("motorola") || combined.contains("moto") ->
                BrandSpec("MOTO", 0xFF0080C6L, 0xFFFFFFFFL, R.drawable.logo_motorola, true)
            combined.contains("huawei") ->
                BrandSpec("HUAWEI", 0xFFCF0A2CL, 0xFFFFFFFFL, R.drawable.logo_huawei, true)
            combined.contains("honor") ->
                BrandSpec("HONOR", 0xFF007DFFL, 0xFFFFFFFFL, R.drawable.logo_honor, true)
            combined.contains("sony") ->
                BrandSpec("SONY", 0xFF111111L, 0xFFFFFFFFL, R.drawable.logo_sony, true)
            combined.contains("nokia") ->
                BrandSpec("NOKIA", 0xFF124191L, 0xFFFFFFFFL, R.drawable.logo_nokia, true)
            combined.contains("lenovo") ->
                BrandSpec("Lenovo", 0xFFE2231AL, 0xFFFFFFFFL, R.drawable.logo_lenovo, true)
            combined.contains("nubia") ->
                BrandSpec("nubia", 0xFFDC2626L, 0xFFFFFFFFL, R.drawable.logo_nubia, false)
            combined.contains("zte") ->
                BrandSpec("ZTE", 0xFF0066B3L, 0xFFFFFFFFL, R.drawable.logo_zte, false)
            else -> {
                val fallback = brand.ifBlank { manufacturer }.ifBlank { "ANDROID" }
                    .take(7)
                    .uppercase()
                BrandSpec(fallback, 0xFF0EA5E9L, 0xFFFFFFFFL, null, false)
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
            badgeText = match.badge,
            badgeBgColor = match.bg,
            badgeTextColor = match.fg,
            displayTitle = displayTitle,
            logoRes = match.logoRes,
            logoTintable = match.tintable,
            logoFullBleed = match.fullBleed
        )
    }

    fun resolveSocVendor(manufacturer: String?, socName: String?): DeviceBrandStyle {
        val text = "${manufacturer.orEmpty()} ${socName.orEmpty()}".lowercase()
        val match = when {
            text.contains("mediatek") || text.contains("mt6") || text.contains("dimensity") || text.contains("helio") ->
                BrandSpec("MEDIATEK", 0xFFFF8F00L, 0xFFFFFFFFL, R.drawable.logo_mediatek, true)
            text.contains("snapdragon") ->
                BrandSpec("Qualcomm", 0xFFD62B1FL, 0xFFFFFFFFL, R.drawable.logo_snapdragon, true)
            text.contains("qualcomm") || text.contains("sm8") || text.contains("sm7") || text.contains("sm6") ->
                BrandSpec("Qualcomm", 0xFF3253DCL, 0xFFFFFFFFL, R.drawable.logo_qualcomm, true)
            text.contains("samsung") || text.contains("exynos") || text.contains("s5e") ->
                BrandSpec("Exynos", 0xFF1428A0L, 0xFFFFFFFFL, R.drawable.logo_exynos, false)
            text.contains("google") || text.contains("tensor") || text.contains("gs201") ->
                BrandSpec("Tensor", 0xFF4285F4L, 0xFFFFFFFFL, R.drawable.logo_google, true)
            text.contains("unisoc") || text.contains("spreadtrum") ->
                BrandSpec("UNISOC", 0xFF4F46E5L, 0xFFFFFFFFL, R.drawable.logo_unisoc, false)
            text.contains("hisilicon") || text.contains("kirin") ->
                BrandSpec("Kirin", 0xFFDC2626L, 0xFFFFFFFFL, R.drawable.logo_hisilicon, false)
            else -> {
                val fallback = manufacturer?.takeIf { it.isNotBlank() }?.take(8)?.uppercase() ?: "CPU"
                BrandSpec(fallback, 0xFF0EA5E9L, 0xFFFFFFFFL, null, false)
            }
        }
        return DeviceBrandStyle(
            badgeText = match.badge,
            badgeBgColor = match.bg,
            badgeTextColor = match.fg,
            displayTitle = manufacturer.orEmpty(),
            logoRes = match.logoRes,
            logoTintable = match.tintable,
            logoFullBleed = match.fullBleed
        )
    }

    fun resolveGpuVendor(gpuName: String?, socManufacturer: String?): DeviceBrandStyle {
        val text = "${gpuName.orEmpty()} ${socManufacturer.orEmpty()}".lowercase()
        val match = when {
            text.contains("mali") || text.contains("immortalis") || text.contains("arm") ->
                BrandSpec("arm", 0xFF0091BDL, 0xFFFFFFFFL, R.drawable.logo_arm, true)
            text.contains("adreno") || text.contains("qualcomm") ->
                BrandSpec("Adreno", 0xFFDC2626L, 0xFFFFFFFFL, R.drawable.logo_snapdragon, true)
            text.contains("xclipse") || text.contains("amd") ->
                BrandSpec("Xclipse", 0xFF1D4ED8L, 0xFFFFFFFFL, R.drawable.logo_amd, true)
            text.contains("powervr") || text.contains("imagination") ->
                BrandSpec("PowerVR", 0xFF7C3AEDL, 0xFFFFFFFFL, R.drawable.logo_powervr, false)
            else -> BrandSpec("GPU", 0xFF0284C7L, 0xFFFFFFFFL, null, false)
        }
        return DeviceBrandStyle(
            badgeText = match.badge,
            badgeBgColor = match.bg,
            badgeTextColor = match.fg,
            displayTitle = gpuName.orEmpty(),
            logoRes = match.logoRes,
            logoTintable = match.tintable,
            logoFullBleed = match.fullBleed
        )
    }

    @DrawableRes
    fun androidLogoRes(sdkInt: Int): Int = when {
        sdkInt >= 37 -> R.drawable.logo_android_17
        sdkInt == 36 -> R.drawable.logo_android_16
        sdkInt == 35 -> R.drawable.logo_android_15
        sdkInt == 34 -> R.drawable.logo_android_14
        else -> R.drawable.logo_android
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

    private data class BrandSpec(
        val badge: String,
        val bg: Long,
        val fg: Long,
        @DrawableRes val logoRes: Int?,
        val tintable: Boolean,
        val fullBleed: Boolean = false
    )
}
