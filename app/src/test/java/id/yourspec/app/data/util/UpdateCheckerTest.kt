package id.yourspec.app.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun isNewerVersion_comparesSemVerCorrectly() {
        assertTrue(UpdateChecker.isNewerVersion("1.2.0", "1.2.1"))
        assertTrue(UpdateChecker.isNewerVersion("v1.2.1", "v1.3.0"))
        assertTrue(UpdateChecker.isNewerVersion("1.2.9", "2.0.0"))
        assertFalse(UpdateChecker.isNewerVersion("1.2.1", "1.2.1"))
        assertFalse(UpdateChecker.isNewerVersion("1.3.0", "1.2.9"))
    }

    @Test
    fun selectBestApkAsset_matchesDeviceAbi() {
        val assets = listOf(
            "YourSpec-v1.2.2-armeabi-v7a-release.apk" to "https://example.com/v7a.apk",
            "YourSpec-v1.2.2-arm64-v8a-release.apk" to "https://example.com/arm64.apk",
            "YourSpec-v1.2.2-x86_64-release.apk" to "https://example.com/x86_64.apk"
        )
        val (abi, url) = UpdateChecker.selectBestApkAsset(assets, listOf("arm64-v8a", "armeabi-v7a"))
        assertEquals("arm64-v8a", abi)
        assertEquals("https://example.com/arm64.apk", url)
    }
}
