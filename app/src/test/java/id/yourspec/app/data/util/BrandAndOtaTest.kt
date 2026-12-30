package id.yourspec.app.data.util

import org.junit.Assert.assertEquals
import org.junit.Test

class BrandAndOtaTest {

    @Test
    fun brandInfo_resolvesPocoAndSamsungAndPixel() {
        val poco = BrandInfo.resolve(brand = "POCO", manufacturer = "Xiaomi", model = "POCO X8 Pro Max")
        assertEquals("POCO", poco.badgeText)
        assertEquals("Xiaomi POCO X8 Pro Max", poco.displayTitle)

        val samsung = BrandInfo.resolve(brand = "samsung", manufacturer = "samsung", model = "SM-S928B")
        assertEquals("SAMSUNG", samsung.badgeText)
        assertEquals("samsung SM-S928B", samsung.displayTitle)

        val pixel = BrandInfo.resolve(brand = "google", manufacturer = "Google", model = "Pixel 9 Pro")
        assertEquals("Google", pixel.badgeText)
        assertEquals("Google Pixel 9 Pro", pixel.displayTitle)
    }

    @Test
    fun androidCodename_mapsRecentVersions() {
        assertEquals("Vanilla Ice Cream", BrandInfo.androidCodename(35))
        assertEquals("Baklava", BrandInfo.androidCodename(36))
        assertEquals("Cinnamon Bun", BrandInfo.androidCodename(37))
    }

    @Test
    fun otaUpdater_sanitizesApkFileName() {
        assertEquals("YourSpec-v1.4.0-arm64-v8a.apk", OtaUpdater.sanitizeFileName("YourSpec-v1.4.0-arm64-v8a.apk"))
        assertEquals("bad_name_file.apk", OtaUpdater.sanitizeFileName("bad/name file"))
    }

    @Test
    fun deviceNameResolver_filtersPlaceholderValues() {
        org.junit.Assert.assertTrue(DeviceNameResolver.isUsefulName("POCO X8 Pro Max"))
        org.junit.Assert.assertFalse(DeviceNameResolver.isUsefulName(""))
        org.junit.Assert.assertFalse(DeviceNameResolver.isUsefulName("unknown"))
        org.junit.Assert.assertFalse(DeviceNameResolver.isUsefulName("N/A"))
    }
}
