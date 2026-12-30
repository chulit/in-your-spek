package id.yourspec.app.data.util

import id.yourspec.app.data.model.BatteryInfo
import id.yourspec.app.data.model.HardwareInfo
import id.yourspec.app.data.model.SystemInfo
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
        appendLine("=== Your spec Device Report ===")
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

    fun buildJsonReport(
        hw: HardwareInfo?,
        sys: SystemInfo?,
        bat: BatteryInfo?
    ): String = buildString {
        appendLine("{")
        val sections = mutableListOf<String>()

        if (sys != null) {
            sections.add(
                """
  "system": {
    "brand": ${q(sys.brand)},
    "manufacturer": ${q(sys.manufacturer)},
    "model": ${q(sys.model)},
    "codename": ${q(sys.deviceCodename)},
    "androidVersion": ${q(sys.androidVersion)},
    "sdkInt": ${sys.sdkInt},
    "securityPatch": ${q(sys.securityPatch)},
    "buildId": ${q(sys.buildId)},
    "bootloader": ${q(sys.bootloader)},
    "kernel": ${q(sys.kernelVersion)},
    "rootDetected": ${sys.rootDetected},
    "isEmulator": ${sys.isEmulator}
  }""".trimIndent()
            )
        }

        if (hw != null) {
            val abisJson = hw.cpuAbis.joinToString(", ") { q(it) }
            sections.add(
                """
  "hardware": {
    "soc": ${q(hw.socName)},
    "socManufacturer": ${q(hw.socManufacturer)},
    "cpuCores": ${hw.cpuCoreCount},
    "cpuArchitecture": ${q(hw.cpuArchitecture)},
    "abis": [$abisJson],
    "frequencyRange": ${q(hw.cpuFrequencyRange)},
    "ramTotalBytes": ${hw.ramTotalBytes},
    "storageTotalBytes": ${hw.storageTotalBytes},
    "displayResolution": ${q(hw.displayResolution)},
    "displayDensityDpi": ${hw.displayDensityDpi},
    "displayRefreshRateHz": ${String.format(Locale.US, "%.1f", hw.displayRefreshRateHz)},
    "graphics": ${q(hw.glInfo)}
  }""".trimIndent()
            )
        }

        if (bat != null) {
            sections.add(
                """
  "battery": {
    "level": ${bat.level},
    "status": ${q(bat.status)},
    "health": ${q(bat.health)},
    "technology": ${q(bat.technology)},
    "temperatureC": ${String.format(Locale.US, "%.1f", bat.temperatureC)},
    "voltageMv": ${bat.voltageMv},
    "currentMa": ${bat.currentMa?.let { String.format(Locale.US, "%.1f", it) } ?: "null"},
    "powerWatts": ${bat.powerWatts?.let { String.format(Locale.US, "%.2f", it) } ?: "null"},
    "capacityEstimateMah": ${bat.capacityEstimateMah ?: "null"}
  }""".trimIndent()
            )
        }

        appendLine(sections.joinToString(",\n"))
        append("}")
    }

    private fun q(value: String): String {
        val escaped = value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
        return "\"$escaped\""
    }
}
