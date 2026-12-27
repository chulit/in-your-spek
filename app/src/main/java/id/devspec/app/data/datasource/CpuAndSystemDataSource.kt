package id.devspec.app.data.datasource

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.Display
import id.devspec.app.data.model.CpuCoreInfo
import id.devspec.app.data.model.HardwareInfo
import id.devspec.app.data.model.SystemInfo
import id.devspec.app.data.util.DeviceFormatters
import java.util.Locale
import java.util.TimeZone
import kotlin.math.pow
import kotlin.math.sqrt

class CpuAndSystemDataSource(private val context: Context) {

    fun getCpuCoreCount(): Int = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

    fun readCpuCores(): List<CpuCoreInfo> {
        val count = getCpuCoreCount()
        return (0 until count).map { index ->
            val base = "/sys/devices/system/cpu/cpu$index/cpufreq"
            val cur = DeviceFormatters.parseCpuFreqKhzToMhz(SafeSysReader.readFirstLine("$base/scaling_cur_freq"))
            val min = DeviceFormatters.parseCpuFreqKhzToMhz(SafeSysReader.readFirstLine("$base/cpuinfo_min_freq"))
            val max = DeviceFormatters.parseCpuFreqKhzToMhz(SafeSysReader.readFirstLine("$base/cpuinfo_max_freq"))
            CpuCoreInfo(
                index = index,
                currentMhz = cur,
                minMhz = min,
                maxMhz = max
            )
        }
    }

    fun readMemoryInfo(): Pair<Long, Long> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return mi.availMem to mi.totalMem
    }

    fun readStorageInfo(): Pair<Long, Long> = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val avail = stat.availableBlocksLong * stat.blockSizeLong
        val total = stat.blockCountLong * stat.blockSizeLong
        avail to total
    }.getOrDefault(0L to 0L)

    fun readUptimeAndDeepSleep(): Triple<Long, Long, Float> {
        val elapsed = SystemClock.elapsedRealtime()
        val uptime = SystemClock.uptimeMillis()
        val (deepSleep, percent) = DeviceFormatters.computeDeepSleep(elapsed, uptime)
        return Triple(uptime, deepSleep, percent)
    }

    fun getSocName(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val model = Build.SOC_MODEL
            if (!model.isNullOrBlank() && model != Build.UNKNOWN) {
                return model
            }
        }
        val cpuInfoLines = SafeSysReader.readLines("/proc/cpuinfo")
        val hardwareLine = cpuInfoLines.firstOrNull {
            it.startsWith("Hardware", ignoreCase = true) ||
                it.startsWith("model name", ignoreCase = true)
        }
        return hardwareLine?.substringAfter(":")?.trim()?.takeIf { it.isNotEmpty() }
            ?: Build.HARDWARE
    }

    fun getSocManufacturer(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manufacturer = Build.SOC_MANUFACTURER
            if (!manufacturer.isNullOrBlank() && manufacturer != Build.UNKNOWN) {
                return manufacturer
            }
        }
        return Build.MANUFACTURER
    }

    @Suppress("DEPRECATION")
    fun getHardwareInfo(): HardwareInfo {
        val cores = readCpuCores()
        val (ramAvail, ramTotal) = readMemoryInfo()
        val (storageAvail, storageTotal) = readStorageInfo()

        val minFreq = cores.mapNotNull { it.minMhz }.minOrNull()
        val maxFreq = cores.mapNotNull { it.maxMhz }.maxOrNull()
        val freqRange = if (minFreq != null && maxFreq != null) {
            "${DeviceFormatters.formatMhz(minFreq)} – ${DeviceFormatters.formatMhz(maxFreq)}"
        } else {
            "Restricted by OS"
        }

        val dm = DisplayMetrics()
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val defaultDisplay = runCatching {
            displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        }.getOrNull()

        val (widthPx, heightPx, refreshHz) = if (defaultDisplay != null) {
            runCatching { defaultDisplay.getRealMetrics(dm) }
                .onFailure { dm.setTo(context.resources.displayMetrics) }
            Triple(dm.widthPixels, dm.heightPixels, defaultDisplay.refreshRate)
        } else {
            dm.setTo(context.resources.displayMetrics)
            Triple(dm.widthPixels, dm.heightPixels, 60f)
        }

        val xInches = if (dm.xdpi > 0f) widthPx / dm.xdpi else 0f
        val yInches = if (dm.ydpi > 0f) heightPx / dm.ydpi else 0f
        val diagInches = sqrt(xInches.pow(2) + yInches.pow(2))

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val glEs = am.deviceConfigurationInfo.glEsVersion

        val pm = context.packageManager
        val arch = System.getProperty("os.arch") ?: Build.SUPPORTED_ABIS.firstOrNull().orEmpty()

        return HardwareInfo(
            socName = getSocName(),
            socManufacturer = getSocManufacturer(),
            hardwareBoard = "${Build.BOARD} / ${Build.HARDWARE}",
            cpuAbis = Build.SUPPORTED_ABIS.toList(),
            cpuCoreCount = cores.size,
            cpuArchitecture = arch,
            cpuFrequencyRange = freqRange,
            ramTotalBytes = ramTotal,
            ramAvailableBytes = ramAvail,
            storageTotalBytes = storageTotal,
            storageAvailableBytes = storageAvail,
            displayResolution = "$widthPx × $heightPx px",
            displayDensityDpi = dm.densityDpi,
            displayRefreshRateHz = refreshHz,
            displaySizeInches = diagInches,
            glInfo = "OpenGL ES $glEs",
            hasNfc = pm.hasSystemFeature(PackageManager.FEATURE_NFC),
            hasBluetooth = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH),
            hasFingerprint = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT),
            hasIrBlaster = pm.hasSystemFeature(PackageManager.FEATURE_CONSUMER_IR)
        )
    }

    fun getSystemInfo(): SystemInfo {
        val (uptime, deepSleep, _) = readUptimeAndDeepSleep()
        val rootCheck = detectRoot()
        val radio = runCatching { Build.getRadioVersion() }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: "Unknown"

        val patch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH
        } else {
            "N/A"
        }

        val kernel = SafeSysReader.readFirstLine("/proc/version")
            ?: System.getProperty("os.version")
            ?: "Unknown"

        return SystemInfo(
            brand = Build.BRAND,
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            deviceCodename = Build.DEVICE,
            product = Build.PRODUCT,
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = patch,
            buildId = Build.DISPLAY,
            buildType = Build.TYPE,
            fingerprint = Build.FINGERPRINT,
            bootloader = Build.BOOTLOADER,
            radioVersion = radio,
            kernelVersion = kernel,
            javaVmVersion = "ART ${System.getProperty("java.vm.version") ?: "Unknown"}",
            rootDetected = rootCheck.first,
            rootReason = rootCheck.second,
            isEmulator = detectEmulator(),
            locale = Locale.getDefault().toLanguageTag(),
            timeZone = TimeZone.getDefault().id,
            uptimeMs = uptime,
            deepSleepMs = deepSleep
        )
    }

    private fun detectRoot(): Pair<Boolean, String> {
        val suPaths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su",
            "/data/local/bin/su",
            "/data/local/xbin/su"
        )
        val foundSu = suPaths.firstOrNull { SafeSysReader.fileExists(it) }
        if (foundSu != null) {
            return true to "su binary found ($foundSu)"
        }
        val buildTags = Build.TAGS
        if (buildTags != null && buildTags.contains("test-keys")) {
            return true to "Build signed with test-keys"
        }
        return false to "Not rooted (no su binary or test-keys detected)"
    }

    private fun detectEmulator(): Boolean {
        return Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.startsWith("unknown") ||
            Build.MODEL.contains("google_sdk") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for x86") ||
            Build.MANUFACTURER.contains("Genymotion") ||
            (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
    }
}
