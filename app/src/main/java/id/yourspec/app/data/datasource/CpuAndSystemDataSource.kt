package id.yourspec.app.data.datasource

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.media.MediaDrm
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import id.yourspec.app.data.model.CpuCoreInfo
import id.yourspec.app.data.model.DrmSchemeInfo
import id.yourspec.app.data.model.HardwareInfo
import id.yourspec.app.data.model.SystemInfo
import id.yourspec.app.data.util.DeviceFormatters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import javax.net.ssl.SSLContext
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

        val buildDateStr = runCatching {
            SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault()).format(Date(Build.TIME))
        }.getOrDefault("Unknown")

        val arch = System.getProperty("os.arch") ?: Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        val abis = Build.SUPPORTED_ABIS.joinToString(", ")

        val firstApi = (readSystemProperty("ro.product.first_api_level")
            ?: readSystemProperty("ro.board.first_api_level"))
            ?.toIntOrNull()

        val playSystemUpdate = runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo("com.google.android.modulemetadata", 0)?.versionName
        }.getOrNull()?.takeIf { it.isNotBlank() }

        val projectTreble = readSystemProperty("ro.treble.enabled").equals("true", ignoreCase = true)
        val projectMainline = playSystemUpdate != null
        val dynamicPartitions = readSystemProperty("ro.boot.dynamic_partitions").equals("true", ignoreCase = true)
        val seamlessUpdates = readSystemProperty("ro.build.ab_update").equals("true", ignoreCase = true)
        val activeSlot = readSystemProperty("ro.boot.slot_suffix")
            ?.removePrefix("_")
            ?.takeIf { it.isNotBlank() }
            ?.uppercase(Locale.US)

        val verifiedBoot = readSystemProperty("ro.boot.verifiedbootstate")
            ?.replaceFirstChar { it.uppercaseChar() }
            ?: "Restricted"
        val flashLocked = when (readSystemProperty("ro.boot.flash.locked")) {
            "1" -> "Locked"
            "0" -> "Unlocked"
            else -> "Restricted"
        }

        val seLinuxMode = readSeLinuxMode()
        val encryptionStatus = readEncryptionStatus()
        val sslVersion = readSslVersion()

        val usbDebugging = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)
        val developerOptions = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        }.getOrDefault(false)

        val hasStrongBox = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE)
            }.getOrDefault(false)
        } else {
            false
        }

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
            locale = Locale.getDefault().displayName.ifBlank { Locale.getDefault().toLanguageTag() },
            timeZone = TimeZone.getDefault().id,
            uptimeMs = uptime,
            deepSleepMs = deepSleep,
            board = Build.BOARD,
            hardware = Build.HARDWARE,
            osSkinName = detectOsSkin(),
            buildDate = buildDateStr,
            architecture = arch,
            instructionSets = abis,
            firstApiLevel = firstApi,
            playSystemUpdate = playSystemUpdate,
            projectTreble = projectTreble,
            projectMainline = projectMainline,
            dynamicPartitions = dynamicPartitions,
            seamlessUpdates = seamlessUpdates,
            activeSlot = activeSlot,
            verifiedBootState = verifiedBoot,
            bootloaderLocked = flashLocked,
            seLinuxMode = seLinuxMode,
            encryptionStatus = encryptionStatus,
            sslVersion = sslVersion,
            usbDebugging = usbDebugging,
            developerOptions = developerOptions,
            hasStrongBox = hasStrongBox,
            drmSchemes = readDrmSchemes()
        )
    }

    private fun detectOsSkin(): String? {
        val candidates = listOf(
            "ro.mi.os.version.name" to "HyperOS",
            "ro.miui.ui.version.name" to "MIUI",
            "ro.build.version.oneui" to "One UI",
            "ro.build.version.oplusrom" to "ColorOS",
            "ro.oxygen.version" to "OxygenOS",
            "ro.build.version.realmeui" to "Realme UI",
            "ro.vivo.os.version" to "FuntouchOS",
            "ro.os_version" to "XOS",
            "ro.build.version.magic" to "MagicOS",
            "ro.build.version.emui" to "EMUI",
            "ro.build.version.harmony" to "HarmonyOS"
        )
        for ((prop, label) in candidates) {
            val value = readSystemProperty(prop)
            if (!value.isNullOrBlank()) {
                return if (value.contains(label, ignoreCase = true)) value else "$label $value"
            }
        }
        return null
    }

    private fun readSeLinuxMode(): String {
        val enforce = SafeSysReader.readFirstLine("/sys/fs/selinux/enforce")
        return when (enforce?.trim()) {
            "1" -> "Enforcing"
            "0" -> "Permissive"
            else -> when (readSystemProperty("ro.boot.selinux")?.lowercase(Locale.US)) {
                "enforcing" -> "Enforcing"
                "permissive" -> "Permissive"
                else -> "Enforcing (Restricted)"
            }
        }
    }

    private fun readEncryptionStatus(): String {
        return runCatching {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            @Suppress("DEPRECATION")
            when (dpm?.storageEncryptionStatus) {
                DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER -> "Encrypted (File-based)"
                DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE,
                DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_DEFAULT_KEY -> "Encrypted"
                DevicePolicyManager.ENCRYPTION_STATUS_ACTIVATING -> "Activating"
                DevicePolicyManager.ENCRYPTION_STATUS_INACTIVE -> "Unencrypted"
                else -> {
                    val state = readSystemProperty("ro.crypto.state")
                    val type = readSystemProperty("ro.crypto.type")
                    when {
                        state.equals("encrypted", true) && !type.isNullOrBlank() -> "Encrypted ($type)"
                        state.equals("encrypted", true) -> "Encrypted"
                        else -> "Unknown"
                    }
                }
            }
        }.getOrDefault("Unknown")
    }

    private fun readSslVersion(): String = runCatching {
        val ctx = SSLContext.getDefault()
        "${ctx.provider.name} · ${ctx.protocol}"
    }.getOrDefault("Unknown")

    private fun readDrmSchemes(): List<DrmSchemeInfo> {
        val list = mutableListOf<DrmSchemeInfo>()
        val schemes = listOf(
            "ClearKey CDM" to UUID(0x1077efec_c0b2_4d02L, -0x531c_c3e1_ad1d_04b5L),
            "Widevine" to UUID(-0x1210_7456_8629_b532L, -0x5c37_d823_2ae2_de13L)
        )
        for ((label, uuid) in schemes) {
            if (!runCatching { MediaDrm.isCryptoSchemeSupported(uuid) }.getOrDefault(false)) continue
            var drm: MediaDrm? = null
            try {
                drm = MediaDrm(uuid)
                val vendor = runCatching { drm.getPropertyString(MediaDrm.PROPERTY_VENDOR) }
                    .getOrNull()?.takeIf { it.isNotBlank() } ?: "Unknown"
                val version = runCatching { drm.getPropertyString(MediaDrm.PROPERTY_VERSION) }
                    .getOrNull()?.takeIf { it.isNotBlank() } ?: "Unknown"
                val algorithms = runCatching { drm.getPropertyString(MediaDrm.PROPERTY_ALGORITHMS) }
                    .getOrNull()?.takeIf { it.isNotBlank() }
                val systemId = if (label == "Widevine") {
                    runCatching { drm.getPropertyString("systemId") }
                        .getOrNull()?.takeIf { it.isNotBlank() }
                } else null
                val securityLevel = if (label == "Widevine") {
                    runCatching { drm.getPropertyString("securityLevel") }
                        .getOrNull()?.takeIf { it.isNotBlank() }
                } else null
                val maxHdcp = if (label == "Widevine") {
                    runCatching { drm.getPropertyString("maxHdcpLevel") }
                        .getOrNull()?.takeIf { it.isNotBlank() }
                } else null

                list.add(
                    DrmSchemeInfo(
                        name = label,
                        vendor = vendor,
                        version = version,
                        algorithm = algorithms,
                        systemId = systemId,
                        securityLevel = securityLevel,
                        maxHdcpLevel = maxHdcp
                    )
                )
            } catch (_: Throwable) {
                // Ignore restricted/unsupported DRM properties cleanly
            } finally {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        drm?.close()
                    } else {
                        @Suppress("DEPRECATION")
                        drm?.release()
                    }
                }
            }
        }
        return list
    }

    @SuppressLint("PrivateApi")
    private fun readSystemProperty(key: String): String? = runCatching {
        val sp = Class.forName("android.os.SystemProperties")
        val get = sp.getMethod("get", String::class.java)
        (get.invoke(null, key) as? String)?.takeIf { it.isNotBlank() }
    }.getOrNull()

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
