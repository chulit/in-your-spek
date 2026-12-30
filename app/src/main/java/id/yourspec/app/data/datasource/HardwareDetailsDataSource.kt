package id.yourspec.app.data.datasource

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.media.MediaCodecList
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.util.DisplayMetrics
import android.view.Display
import id.yourspec.app.data.model.CodecSummary
import id.yourspec.app.data.model.CpuCluster
import id.yourspec.app.data.model.DiskPartition
import id.yourspec.app.data.model.FeatureFlag
import id.yourspec.app.data.model.HardwareExtendedDetails
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

class HardwareDetailsDataSource(
    private val context: Context,
    private val cpuAndSystem: CpuAndSystemDataSource
) {

    fun loadDetails(): HardwareExtendedDetails {
        val pm = context.packageManager
        val cores = cpuAndSystem.readCpuCores()
        val clusters = cores
            .groupBy { (it.minMhz ?: 0) to (it.maxMhz ?: 0) }
            .entries
            .sortedBy { it.key.second }
            .map { (range, group) ->
                CpuCluster(
                    coreCount = group.size,
                    minMhz = range.first.takeIf { it > 0 },
                    maxMhz = range.second.takeIf { it > 0 },
                    currentMhzList = group.map { it.currentMhz }
                )
            }

        val vulkanVersion = readVulkanVersion(pm)
        val displayMeta = readDisplayMeta()
        val (zramUsed, zramTotal) = readSwapInfo()
        val fsType = readDataFilesystem()

        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val btAdapter = runCatching { btManager?.adapter }.getOrNull()

        val bt4 = listOf(
            FeatureFlag("Bluetooth LE (Low Energy)", pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)),
            FeatureFlag("Multiple advertisement", runCatching { btAdapter?.isMultipleAdvertisementSupported == true }.getOrDefault(false)),
            FeatureFlag("Offloaded filtering", runCatching { btAdapter?.isOffloadedFilteringSupported == true }.getOrDefault(false)),
            FeatureFlag("Offloaded scan batching", runCatching { btAdapter?.isOffloadedScanBatchingSupported == true }.getOrDefault(false))
        )

        val bt5 = listOf(
            FeatureFlag("LE Periodic Advertising", Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && runCatching { btAdapter?.isLePeriodicAdvertisingSupported == true }.getOrDefault(false)),
            FeatureFlag("LE Extended Advertising", Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && runCatching { btAdapter?.isLeExtendedAdvertisingSupported == true }.getOrDefault(false)),
            FeatureFlag("LE 2M PHY (high speed)", Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && runCatching { btAdapter?.isLe2MPhySupported == true }.getOrDefault(false)),
            FeatureFlag("LE Coded PHY (long range)", Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && runCatching { btAdapter?.isLeCodedPhySupported == true }.getOrDefault(false)),
            FeatureFlag("LE Audio support", Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && runCatching { btAdapter?.isLeAudioSupported == 10 }.getOrDefault(false))
        )

        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val sampleRate = runCatching { am?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull() }.getOrNull()
        val framesPerBuf = runCatching { am?.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull() }.getOrNull()
        val spatialSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2) {
            runCatching { am?.spatializer?.isAvailable == true }.getOrDefault(false)
        } else {
            false
        }

        val audioFlags = listOf(
            FeatureFlag("Low latency audio", pm.hasSystemFeature(PackageManager.FEATURE_AUDIO_LOW_LATENCY)),
            FeatureFlag("Pro audio support", pm.hasSystemFeature(PackageManager.FEATURE_AUDIO_PRO)),
            FeatureFlag("MIDI support", pm.hasSystemFeature(PackageManager.FEATURE_MIDI)),
            FeatureFlag("Unprocessed audio source", runCatching { am?.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED)?.equals("true", true) == true }.getOrDefault(false)),
            FeatureFlag("Spatial audio", spatialSupported)
        )

        val codecs = readCodecs()

        val otherFlags = listOf(
            FeatureFlag("USB host support", pm.hasSystemFeature(PackageManager.FEATURE_USB_HOST)),
            FeatureFlag("USB accessory support", pm.hasSystemFeature(PackageManager.FEATURE_USB_ACCESSORY)),
            FeatureFlag("Fingerprint", pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)),
            FeatureFlag("Face detection", Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm.hasSystemFeature(PackageManager.FEATURE_FACE)),
            FeatureFlag("Infrared transmitter", pm.hasSystemFeature(PackageManager.FEATURE_CONSUMER_IR)),
            FeatureFlag("UWB support", Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && pm.hasSystemFeature(PackageManager.FEATURE_UWB)),
            FeatureFlag("NFC support", pm.hasSystemFeature(PackageManager.FEATURE_NFC)),
            FeatureFlag("Secure NFC support", Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm.hasSystemFeature("android.hardware.nfc.ese")),
            FeatureFlag("GPS", pm.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS))
        )

        val partitions = readDiskPartitions()
        val storageType = detectStorageType()
        val blockSize = runCatching { StatFs(Environment.getDataDirectory().path).blockSizeLong }.getOrDefault(4096L)
        val systemMountPrefixes = setOf("/", "/system", "/system_ext", "/vendor", "/product", "/odm", "/vendor_dlkm", "/system_dlkm", "/odm_dlkm", "/apex", "/mnt/vendor")
        val seenDevs = mutableSetOf<String>()
        val systemBytes = partitions
            .filter { p -> p.mountPoint in systemMountPrefixes || p.mountPoint.startsWith("/system/") || p.mountPoint.startsWith("/vendor/") }
            .filter { seenDevs.add(it.device) }
            .sumOf { it.totalBytes }

        return HardwareExtendedDetails(
            cpuClusters = clusters,
            vulkanVersion = vulkanVersion,
            supportedRefreshRatesHz = displayMeta.refreshRates,
            hdrFormats = displayMeta.hdrFormats,
            wideColorGamut = displayMeta.wideColorGamut,
            densityBucket = displayMeta.densityBucket,
            dpDimensions = displayMeta.dpDimensions,
            aspectRatio = displayMeta.aspectRatio,
            ppi = displayMeta.ppi,
            zramUsedBytes = zramUsed,
            zramTotalBytes = zramTotal,
            storageFilesystem = fsType,
            bt4Features = bt4,
            bt5Features = bt5,
            audioFeatures = audioFlags,
            audioSampleRateHz = sampleRate,
            audioBufferFrames = framesPerBuf,
            codecs = codecs,
            otherFeatures = otherFlags,
            storageType = storageType,
            storageBlockSizeBytes = blockSize,
            systemTotalBytes = systemBytes,
            diskPartitions = partitions
        )
    }

    private fun readVulkanVersion(pm: PackageManager): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return null
        val feature = pm.systemAvailableFeatures.firstOrNull {
            it.name == PackageManager.FEATURE_VULKAN_HARDWARE_VERSION
        } ?: return null
        val v = feature.version
        val major = v ushr 22
        val minor = (v ushr 12) and 0x3FF
        val patch = v and 0xFFF
        return "$major.$minor.$patch"
    }

    private data class DisplayMeta(
        val refreshRates: List<Int>,
        val hdrFormats: List<String>,
        val wideColorGamut: Boolean,
        val densityBucket: String,
        val dpDimensions: String,
        val aspectRatio: String,
        val ppi: Int
    )

    @Suppress("DEPRECATION")
    private fun readDisplayMeta(): DisplayMeta {
        val dm = DisplayMetrics()
        val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = runCatching { displayManager?.getDisplay(Display.DEFAULT_DISPLAY) }.getOrNull()
        if (display != null) {
            runCatching { display.getRealMetrics(dm) }.onFailure { dm.setTo(context.resources.displayMetrics) }
        } else {
            dm.setTo(context.resources.displayMetrics)
        }

        val rates = if (display != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                display.supportedModes.map { it.refreshRate.roundToInt() }.distinct().sorted()
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val hdrList: List<String> = if (display != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                display.hdrCapabilities?.supportedHdrTypes?.toList()?.mapNotNull { type ->
                    when (type) {
                        Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> "Dolby Vision"
                        Display.HdrCapabilities.HDR_TYPE_HDR10 -> "HDR10"
                        Display.HdrCapabilities.HDR_TYPE_HLG -> "HLG"
                        Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> "HDR10+"
                        else -> null
                    }
                }?.distinct().orEmpty()
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val wideColor = if (display != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { display.isWideColorGamut }.getOrDefault(false)
        } else {
            false
        }

        val bucket = when {
            dm.densityDpi >= 560 -> "xxxhdpi"
            dm.densityDpi >= 400 -> "xxhdpi"
            dm.densityDpi >= 280 -> "xhdpi"
            dm.densityDpi >= 210 -> "hdpi"
            dm.densityDpi >= 140 -> "mdpi"
            else -> "ldpi"
        }

        val dpW = if (dm.density > 0f) (dm.widthPixels / dm.density).roundToInt() else 0
        val dpH = if (dm.density > 0f) (dm.heightPixels / dm.density).roundToInt() else 0
        val ppi = if (dm.xdpi > 0f && dm.ydpi > 0f) {
            sqrt((dm.xdpi * dm.ydpi).toDouble()).roundToInt()
        } else {
            dm.densityDpi
        }

        val ratio = if (dm.widthPixels > 0 && dm.heightPixels > 0) {
            val longSide = maxOf(dm.widthPixels, dm.heightPixels).toDouble()
            val shortSide = minOf(dm.widthPixels, dm.heightPixels).toDouble()
            val r = (longSide / shortSide) * 9.0
            val rounded = if (abs(r - r.roundToInt()) < 0.15) "${r.roundToInt()}:9" else String.format(java.util.Locale.US, "%.1f:9", r)
            rounded
        } else {
            "N/A"
        }

        return DisplayMeta(
            refreshRates = rates,
            hdrFormats = hdrList,
            wideColorGamut = wideColor,
            densityBucket = bucket,
            dpDimensions = "${dpW}dp × ${dpH}dp",
            aspectRatio = ratio,
            ppi = ppi
        )
    }

    private fun readSwapInfo(): Pair<Long, Long> {
        val lines = SafeSysReader.readLines("/proc/meminfo")
        var totalKb = 0L
        var freeKb = 0L
        for (line in lines) {
            when {
                line.startsWith("SwapTotal:") -> totalKb = line.split(Regex("\\s+")).getOrNull(1)?.toLongOrNull() ?: 0L
                line.startsWith("SwapFree:") -> freeKb = line.split(Regex("\\s+")).getOrNull(1)?.toLongOrNull() ?: 0L
            }
        }
        val totalBytes = totalKb * 1024L
        val usedBytes = (totalKb - freeKb).coerceAtLeast(0L) * 1024L
        return usedBytes to totalBytes
    }

    private fun readDataFilesystem(): String {
        val lines = SafeSysReader.readLines("/proc/mounts")
        val dataMount = lines.firstOrNull { line ->
            val parts = line.split(Regex("\\s+"))
            parts.size >= 3 && parts[1] == "/data"
        } ?: return "f2fs / ext4"
        return dataMount.split(Regex("\\s+")).getOrNull(2) ?: "Unknown"
    }

    private fun detectStorageType(): String {
        val bootDevice = runCatching {
            val sp = Class.forName("android.os.SystemProperties")
            sp.getMethod("get", String::class.java).invoke(null, "ro.boot.bootdevice") as? String
        }.getOrNull().orEmpty().lowercase()
        val hasUfsMount = SafeSysReader.readLines("/proc/mounts").any {
            it.contains("ufs", ignoreCase = true) || it.contains("/dev/block/sd")
        }
        return when {
            bootDevice.contains("ufs") || hasUfsMount -> "UFS"
            bootDevice.contains("emmc") || bootDevice.contains("mmc") -> "eMMC"
            else -> "Flash"
        }
    }

    private fun readDiskPartitions(): List<DiskPartition> {
        val ignoredFs = setOf(
            "tmpfs", "devtmpfs", "proc", "sysfs", "devpts", "cgroup", "cgroup2",
            "bpf", "pstore", "tracefs", "debugfs", "securityfs", "selinuxfs",
            "configfs", "fusectl", "binfmt_misc", "functionfs", "binder",
            "adb", "overlay", "pipefs", "sockfs", "mqueue", "hugetlbfs"
        )
        val lines = SafeSysReader.readLines("/proc/mounts")
        val seenMounts = mutableSetOf<String>()
        val result = mutableListOf<DiskPartition>()

        for (line in lines) {
            val parts = line.split(Regex("\\s+"))
            if (parts.size < 4) continue
            val dev = parts[0]
            val mount = parts[1]
            val fs = parts[2]
            val opts = parts[3]

            if (fs.lowercase() in ignoredFs) continue
            if (!dev.startsWith("/dev/block/")) continue
            if (mount.startsWith("/apex/") || mount.startsWith("/dev/") || mount.startsWith("/mnt/runtime/")) continue
            if (!seenMounts.add(mount)) continue

            val stat = runCatching { StatFs(mount) }.getOrNull() ?: continue
            val total = stat.totalBytes
            if (total <= 0L) continue
            val free = stat.availableBytes.coerceIn(0L, total)
            val isRo = opts.split(",").any { it == "ro" }

            result.add(
                DiskPartition(
                    mountPoint = mount,
                    device = dev,
                    filesystem = fs,
                    totalBytes = total,
                    freeBytes = free,
                    isReadOnly = isRo
                )
            )
        }

        val priority = mapOf(
            "/" to 0,
            "/mnt/rescue" to 1,
            "/system_ext" to 2,
            "/system" to 3,
            "/vendor" to 4,
            "/product" to 5,
            "/odm" to 6,
            "/data" to 7
        )
        return result.sortedWith(compareBy({ priority[it.mountPoint] ?: 99 }, { it.mountPoint }))
    }

    private fun readCodecs(): CodecSummary = runCatching {
        val list = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
        val audioSet = linkedSetOf<String>()
        val videoMap = linkedMapOf<String, Pair<Boolean, Boolean>>() // name to (hwDecode, hwEncode)

        for (info in list) {
            val isEncoder = info.isEncoder
            val isHw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                info.isHardwareAccelerated
            } else {
                !info.name.startsWith("OMX.google.", ignoreCase = true)
            }
            for (mime in info.supportedTypes) {
                val lower = mime.lowercase()
                if (lower.startsWith("audio/")) {
                    audioSet.add(prettyAudioCodec(lower))
                } else if (lower.startsWith("video/")) {
                    val label = prettyVideoCodec(lower)
                    val cur = videoMap[label] ?: (false to false)
                    videoMap[label] = if (isEncoder) cur.first to (cur.second || isHw) else (cur.first || isHw) to cur.second
                }
            }
        }

        val videoLines = videoMap.map { (name, hw) ->
            val dec = if (hw.first) "HW" else "SW"
            val enc = if (hw.second) "HW" else "SW"
            "$name: Decode $dec, Encode $enc"
        }.sorted()

        CodecSummary(
            audioCodecs = audioSet.sorted(),
            videoCodecs = videoLines
        )
    }.getOrDefault(CodecSummary(emptyList(), emptyList()))

    private fun prettyAudioCodec(mime: String): String = when {
        mime.contains("ac4") -> "Dolby AC-4"
        mime.contains("eac3") -> "E-AC3"
        mime.contains("ac3") -> "AC3"
        mime.contains("mp4a") -> "AAC"
        mime.contains("flac") -> "FLAC"
        mime.contains("opus") -> "Opus"
        mime.contains("vorbis") -> "Vorbis"
        mime.contains("mpeg") -> "MP3"
        mime.contains("amr-wb") -> "AMR-WB"
        mime.contains("3gpp") -> "AMR-NB"
        mime.contains("raw") -> "Raw PCM"
        else -> mime.substringAfter('/').uppercase()
    }

    private fun prettyVideoCodec(mime: String): String = when {
        mime.contains("av01") -> "AV1"
        mime.contains("dolby-vision") -> "Dolby Vision"
        mime.contains("hevc") -> "H.265 / HEVC"
        mime.contains("avc") -> "H.264 / AVC"
        mime.contains("vp9") -> "VP9"
        mime.contains("vp8") -> "VP8"
        mime.contains("mp4v") -> "MPEG-4 Visual"
        mime.contains("3gpp") -> "H.263"
        else -> mime.substringAfter('/').uppercase()
    }
}
