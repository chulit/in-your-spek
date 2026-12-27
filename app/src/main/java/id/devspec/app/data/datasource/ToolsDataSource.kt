package id.devspec.app.data.datasource

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.usb.UsbManager
import android.net.wifi.WifiManager
import android.os.Build
import id.devspec.app.data.model.IntegrityReport
import id.devspec.app.data.model.UsbDeviceEntry
import id.devspec.app.data.model.WifiScanEntry

class ToolsDataSource(
    private val context: Context,
    private val cpuAndSystem: CpuAndSystemDataSource
) {

    fun listUsbDevices(): List<UsbDeviceEntry> = runCatching {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        usbManager.deviceList.values.map { dev ->
            UsbDeviceEntry(
                deviceName = dev.deviceName,
                productName = dev.productName ?: "Unknown USB Device",
                manufacturerName = dev.manufacturerName ?: "Unknown",
                vendorId = dev.vendorId,
                productId = dev.productId,
                deviceClass = dev.deviceClass
            )
        }
    }.getOrDefault(emptyList())

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun readWifiScanResults(): List<WifiScanEntry> = runCatching {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        wm.scanResults
            .sortedByDescending { it.level }
            .map { result ->
                val ssid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    result.wifiSsid?.toString()?.trim('"') ?: result.SSID
                } else {
                    result.SSID
                }
                WifiScanEntry(
                    ssid = ssid.ifBlank { "<Hidden SSID>" },
                    bssid = result.BSSID ?: "",
                    rssiDbm = result.level,
                    frequencyMhz = result.frequency,
                    capabilities = result.capabilities ?: ""
                )
            }
    }.getOrDefault(emptyList())

    fun getIntegrityReport(): IntegrityReport {
        val sys = cpuAndSystem.getSystemInfo()
        val verifiedBoot = readSystemProperty("ro.boot.verifiedbootstate") ?: "Restricted / N/A"
        val flashLocked = readSystemProperty("ro.boot.flash.locked")
        val bootloaderStatus = when (flashLocked) {
            "1" -> "Locked"
            "0" -> "Unlocked"
            else -> "Restricted / N/A"
        }
        return IntegrityReport(
            isRooted = sys.rootDetected,
            isEmulator = sys.isEmulator,
            isDebuggableBuild = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0,
            verifiedBootState = verifiedBoot,
            bootloaderStatus = bootloaderStatus,
            buildTags = Build.TAGS ?: "Unknown"
        )
    }

    @SuppressLint("PrivateApi")
    private fun readSystemProperty(key: String): String? = runCatching {
        val sp = Class.forName("android.os.SystemProperties")
        val get = sp.getMethod("get", String::class.java)
        (get.invoke(null, key) as? String)?.takeIf { it.isNotBlank() }
    }.getOrNull()
}
