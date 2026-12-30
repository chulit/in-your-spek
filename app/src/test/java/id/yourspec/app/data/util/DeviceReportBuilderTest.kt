package id.yourspec.app.data.util

import id.yourspec.app.data.model.BatteryInfo
import id.yourspec.app.data.model.HardwareInfo
import id.yourspec.app.data.model.SystemInfo
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceReportBuilderTest {

    @Test
    fun buildTextReport_containsKeySections() {
        val hw = HardwareInfo(
            socName = "Snapdragon Test",
            socManufacturer = "Qualcomm",
            hardwareBoard = "board",
            cpuAbis = listOf("arm64-v8a"),
            cpuCoreCount = 8,
            cpuArchitecture = "aarch64",
            cpuFrequencyRange = "300 MHz – 3.00 GHz",
            ramTotalBytes = 8L * 1024 * 1024 * 1024,
            ramAvailableBytes = 4L * 1024 * 1024 * 1024,
            storageTotalBytes = 128L * 1024 * 1024 * 1024,
            storageAvailableBytes = 64L * 1024 * 1024 * 1024,
            displayResolution = "1080 × 2400 px",
            displayDensityDpi = 420,
            displayRefreshRateHz = 120f,
            displaySizeInches = 6.5f,
            glInfo = "OpenGL ES 3.2",
            hasNfc = true,
            hasBluetooth = true,
            hasFingerprint = true,
            hasIrBlaster = false
        )
        val sys = SystemInfo(
            brand = "Google",
            manufacturer = "Google",
            model = "Pixel Test",
            deviceCodename = "test",
            product = "test",
            androidVersion = "15",
            sdkInt = 35,
            securityPatch = "2026-12-01",
            buildId = "BUILD.1",
            buildType = "user",
            fingerprint = "fp",
            bootloader = "bl",
            radioVersion = "radio",
            kernelVersion = "6.1",
            javaVmVersion = "ART 2.1.0",
            rootDetected = false,
            rootReason = "None",
            isEmulator = false,
            locale = "en-US",
            timeZone = "Asia/Jakarta",
            uptimeMs = 60_000L,
            deepSleepMs = 30_000L
        )
        val bat = BatteryInfo(
            level = 82,
            status = "Discharging",
            health = "Good",
            plugged = "Unplugged",
            technology = "Li-ion",
            temperatureC = 32.5f,
            voltageMv = 4100,
            currentMa = -450f,
            powerWatts = 1.85f,
            chargeCounterMah = 3900f,
            cycleCount = 120,
            capacityEstimateMah = 5000
        )

        val report = DeviceReportBuilder.buildTextReport(hw, sys, bat)
        assertTrue(report.contains("Your spec Device Report"))
        assertTrue(report.contains("Snapdragon Test"))
        assertTrue(report.contains("Pixel Test"))
        assertTrue(report.contains("82%"))
        assertTrue(report.contains("5000 mAh"))

        val json = DeviceReportBuilder.buildJsonReport(hw, sys, bat)
        assertTrue(json.startsWith("{"))
        assertTrue(json.endsWith("}"))
        assertTrue(json.contains("\"soc\": \"Snapdragon Test\""))
        assertTrue(json.contains("\"model\": \"Pixel Test\""))
        assertTrue(json.contains("\"level\": 82"))
        assertTrue(json.contains("\"capacityEstimateMah\": 5000"))
    }
}
