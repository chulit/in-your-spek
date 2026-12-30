package id.yourspec.app.data.datasource

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.hardware.usb.UsbManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build
import id.yourspec.app.data.model.BluetoothDeviceEntry
import id.yourspec.app.data.model.GpsStatusInfo
import id.yourspec.app.data.model.IntegrityReport
import id.yourspec.app.data.model.UsbDeviceEntry
import id.yourspec.app.data.model.WifiScanEntry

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

    @SuppressLint("MissingPermission")
    fun listPairedBluetoothDevices(): List<BluetoothDeviceEntry> = runCatching {
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = bm?.adapter ?: return emptyList()
        adapter.bondedDevices.orEmpty().map { dev ->
            val type = when (dev.type) {
                BluetoothDevice.DEVICE_TYPE_CLASSIC -> "Classic"
                BluetoothDevice.DEVICE_TYPE_LE -> "BLE"
                BluetoothDevice.DEVICE_TYPE_DUAL -> "Dual"
                else -> "Unknown"
            }
            BluetoothDeviceEntry(
                name = dev.name ?: "Unnamed Device",
                address = dev.address ?: "N/A",
                deviceType = type
            )
        }
    }.getOrDefault(emptyList())

    @SuppressLint("MissingPermission")
    fun readGpsStatus(): GpsStatusInfo {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val gpsEnabled = runCatching { lm?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true }.getOrDefault(false)
        val networkEnabled = runCatching { lm?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true }.getOrDefault(false)
        val loc = runCatching {
            lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        }.getOrNull()

        return GpsStatusInfo(
            gpsEnabled = gpsEnabled,
            networkEnabled = networkEnabled,
            latitude = loc?.latitude,
            longitude = loc?.longitude,
            altitudeMeters = loc?.takeIf { it.hasAltitude() }?.altitude,
            accuracyMeters = loc?.takeIf { it.hasAccuracy() }?.accuracy,
            provider = loc?.provider
        )
    }

    @SuppressLint("PrivateApi")
    private fun readSystemProperty(key: String): String? = runCatching {
        val sp = Class.forName("android.os.SystemProperties")
        val get = sp.getMethod("get", String::class.java)
        (get.invoke(null, key) as? String)?.takeIf { it.isNotBlank() }
    }.getOrNull()
}
