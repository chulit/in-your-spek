package id.devspec.app.data.util

import id.devspec.app.data.model.BatteryInfo
import id.devspec.app.data.model.HardwareInfo
import id.devspec.app.data.model.SystemInfo
import java.util.Locale

/**
 * Generates clean shareable device specification reports (plain text or JSON).
 * Kept Android-free so it can be unit-tested directly.
 */
object DeviceReportBuilder {

    fun buildTextReport(
        hw: HardwareInfo?,
        sys: SystemInfo?,
        bat: BatteryInfo?
    ): String = buildString {
        appendLine("=== DevSpec Device Report ===")
        if (sys != null) {
            appendLine()
            appendLine("[System]")
            appendLine("Device: ${sys.brand} ${sys.model} (${sys.deviceCodename})")
            appendLine("Manufacturer: ${sys.manufacturer}")
            appendLine("Android: ${sys.androidVersion} (API ${sys.sdkInt})")
            appendLine("Security Patch: ${sys.securityPatch}")
            appendLine("Build ID: ${sys.buildId}")
            appendLine("Bootloader: ${sys.bootloader}")
            appendLine("Kernel: ${sys.kernelVersion}")
            appendLine("Root Detected: ${if (sys.rootDetected) "Yes" else "No"}")
            appendLine("Emulator: ${if (sys.isEmulator) "Yes" else "No"}")
        }
        if (hw != null) {
            appendLine()
            appendLine("[Hardware]")
            appendLine("SoC: ${hw.socName} (${hw.socManufacturer})")
            appendLine("CPU Cores: ${hw.cpuCoreCount} (${hw.cpuArchitecture})")
            appendLine("ABIs: ${hw.cpuAbis.joinToString(", ")}")
            appendLine("Frequency Range: ${hw.cpuFrequencyRange}")
            appendLine("RAM: ${DeviceFormatters.formatBytes(hw.ramTotalBytes)}")
            appendLine("Storage: ${DeviceFormatters.formatBytes(hw.storageTotalBytes)}")
            appendLine("Display: ${hw.displayResolution} @ ${hw.displayDensityDpi} dpi (${String.format(Locale.US, "%.1f Hz", hw.displayRefreshRateHz)})")
            appendLine("Graphics: ${hw.glInfo}")
        }
        if (bat != null) {
            appendLine()
            appendLine("[Battery]")
            appendLine("Level: ${bat.level}% (${bat.status})")
            appendLine("Health: ${bat.health} | Tech: ${bat.technology}")
            appendLine("Temp: ${String.format(Locale.US, "%.1f °C", bat.temperatureC)} | Voltage: ${bat.voltageMv} mV")
            bat.capacityEstimateMah?.let { appendLine("Est. Capacity: $it mAh") }
        }
    }.trim()
}
