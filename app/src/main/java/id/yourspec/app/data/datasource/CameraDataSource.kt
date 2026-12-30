package id.yourspec.app.data.datasource

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.params.DynamicRangeProfiles
import android.media.MediaRecorder
import android.os.Build
import id.yourspec.app.data.model.CameraDeviceInfo
import id.yourspec.app.data.model.VideoProfile
import java.util.Locale
import kotlin.math.atan
import kotlin.math.sqrt

class CameraDataSource(private val context: Context) {

    fun readCameras(): List<CameraDeviceInfo> = runCatching {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val discoveredIds = linkedSetOf<String>()
        cm.cameraIdList.forEach { discoveredIds.add(it) }

        // Check physicalCameraIds attached to logical cameras (Android 9+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            cm.cameraIdList.forEach { logicalId ->
                runCatching {
                    val logicalChars = cm.getCameraCharacteristics(logicalId)
                    logicalChars.physicalCameraIds.forEach { physId ->
                        discoveredIds.add(physId)
                    }
                }
            }
        }

        // Probe common hidden auxiliary lens IDs (Xiaomi/POCO/MTK often hide ultra-wide/macro/tele at 2..5)
        for (probeId in listOf("2", "3", "4", "5")) {
            if (probeId !in discoveredIds) {
                val exists = runCatching {
                    cm.getCameraCharacteristics(probeId)
                    true
                }.getOrDefault(false)
                if (exists) {
                    discoveredIds.add(probeId)
                }
            }
        }

        var rearIndex = 0
        val seenSignatures = mutableSetOf<String>()

        discoveredIds.mapNotNull { id ->
            val chars = runCatching { cm.getCameraCharacteristics(id) }.getOrNull() ?: return@mapNotNull null
            val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
            val facing = when (lensFacing) {
                CameraCharacteristics.LENS_FACING_BACK -> "Rear"
                CameraCharacteristics.LENS_FACING_FRONT -> "Front"
                CameraCharacteristics.LENS_FACING_EXTERNAL -> "External"
                else -> "Unknown"
            }

            val pixelArray = chars.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
            val maxResArray = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                chars.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE_MAXIMUM_RESOLUTION)
            } else {
                null
            }
            val displayResArray = maxResArray ?: pixelArray
            val mp = displayResArray?.let { (it.width.toFloat() * it.height.toFloat()) / 1_000_000f }
            val pixelSizeStr = pixelArray?.let { "${it.width} × ${it.height}" } ?: "Unknown"

            // Skip exact duplicate logical/physical wrappers with identical facing, focal, and pixel array
            val primaryFocalForKey = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull()
            val sig = "$facing|${primaryFocalForKey?.let { String.format(Locale.US, "%.2f", it) }}|${pixelArray?.width}x${pixelArray?.height}"
            if (!seenSignatures.add(sig)) {
                return@mapNotNull null
            }

            val physicalSize = chars.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
            val sensorDiagMm = physicalSize?.let {
                sqrt(it.width * it.width + it.height * it.height)
            }
            val sensorSizeMm = physicalSize?.let {
                String.format(Locale.US, "%.2f × %.2f mm", it.width, it.height)
            }
            val sensorSizeInches = sensorDiagMm?.takeIf { it > 0f }?.let { diag ->
                // Standard optical sensor format approximation (1" type ≈ 16 mm diagonal)
                val denom = 16f / diag
                String.format(Locale.US, "1/%.2f\"", denom)
            }
            val pixelSizeUm = if (physicalSize != null && pixelArray != null && pixelArray.width > 0) {
                String.format(Locale.US, "%.2f µm", (physicalSize.width * 1000f) / pixelArray.width)
            } else {
                null
            }

            val filterArrangement = when (chars.get(CameraCharacteristics.SENSOR_INFO_COLOR_FILTER_ARRANGEMENT)) {
                CameraCharacteristics.SENSOR_INFO_COLOR_FILTER_ARRANGEMENT_RGGB -> "RGGB"
                CameraCharacteristics.SENSOR_INFO_COLOR_FILTER_ARRANGEMENT_GRBG -> "GRBG"
                CameraCharacteristics.SENSOR_INFO_COLOR_FILTER_ARRANGEMENT_GBRG -> "GBRG"
                CameraCharacteristics.SENSOR_INFO_COLOR_FILTER_ARRANGEMENT_BGGR -> "BGGR"
                CameraCharacteristics.SENSOR_INFO_COLOR_FILTER_ARRANGEMENT_RGB -> "RGB"
                else -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                        chars.get(CameraCharacteristics.SENSOR_INFO_COLOR_FILTER_ARRANGEMENT) ==
                        CameraCharacteristics.SENSOR_INFO_COLOR_FILTER_ARRANGEMENT_MONO
                    ) "MONO" else null
                }
            }

            val apertures = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)?.toList() ?: emptyList()
            val focals = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.toList() ?: emptyList()
            val primaryFocal = focals.firstOrNull()

            // 35mm full frame diagonal = 43.2666 mm
            val cropFactorFloat = sensorDiagMm?.takeIf { it > 0f }?.let { 43.2666f / it }
            val cropFactorStr = cropFactorFloat?.let { String.format(Locale.US, "%.1fx", it) }
            val focal35mmFloat = if (primaryFocal != null && cropFactorFloat != null) primaryFocal * cropFactorFloat else null
            val focal35mmStr = focal35mmFloat?.let { String.format(Locale.US, "%.0f mm", it) }
            val fovHorizontal = if (primaryFocal != null && primaryFocal > 0f && physicalSize != null) {
                val deg = 2.0 * atan((physicalSize.width / 2.0) / primaryFocal) * (180.0 / Math.PI)
                String.format(Locale.US, "%.1f° Horizontal", deg)
            } else null

            val displayLabel = when {
                lensFacing == CameraCharacteristics.LENS_FACING_FRONT -> "Front camera"
                lensFacing == CameraCharacteristics.LENS_FACING_EXTERNAL -> "External camera"
                lensFacing == CameraCharacteristics.LENS_FACING_BACK -> {
                    val idx = rearIndex++
                    when {
                        idx == 0 -> "Main camera"
                        focal35mmFloat != null && focal35mmFloat < 21f -> "Ultra wide lens"
                        focal35mmFloat != null && focal35mmFloat > 45f -> "Telephoto lens"
                        else -> "Rear camera ${idx + 1}"
                    }
                }
                else -> "Camera $id"
            }

            val exposureRange = chars.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
            val shutterSpeedRange = exposureRange?.let {
                "${formatExposure(it.lower)} – ${formatExposure(it.upper)}"
            }

            val iso = chars.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
                ?.let { "${it.lower} – ${it.upper}" }

            val caps = chars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES) ?: IntArray(0)
            val supportsRaw = caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW)
            val capabilityNames = caps.toList().mapNotNull { mapCapability(it) }.distinct()

            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val oisModes = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION) ?: IntArray(0)
            val hasOis = oisModes.any { it == CameraCharacteristics.LENS_OPTICAL_STABILIZATION_MODE_ON }
            val eisModes = chars.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES) ?: IntArray(0)
            val hasEis = eisModes.any { it == CameraCharacteristics.CONTROL_VIDEO_STABILIZATION_MODE_ON }
            val hasAeLock = chars.get(CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE) == true
            val hasAwbLock = chars.get(CameraCharacteristics.CONTROL_AWB_LOCK_AVAILABLE) == true

            val aeModes = (chars.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_MODES) ?: IntArray(0))
                .toList().mapNotNull { mapAeMode(it) }.distinct()
            val afModes = (chars.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES) ?: IntArray(0))
                .toList().mapNotNull { mapAfMode(it) }.distinct()
            val awbModes = (chars.get(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES) ?: IntArray(0))
                .toList().mapNotNull { mapAwbMode(it) }.distinct()
            val sceneModes = (chars.get(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES) ?: IntArray(0))
                .toList().mapNotNull { mapSceneMode(it) }.distinct()
            val colorEffects = (chars.get(CameraCharacteristics.CONTROL_AVAILABLE_EFFECTS) ?: IntArray(0))
                .toList().mapNotNull { mapEffect(it) }.distinct()
            val maxFaces = chars.get(CameraCharacteristics.STATISTICS_INFO_MAX_FACE_COUNT) ?: 0

            val level = when (chars.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)) {
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "Full"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "Level 3"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "Limited"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "Legacy"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "External"
                else -> "Unknown"
            }

            val (videoProfiles, maxVideoFps, supportsHighSpeed) = extractVideoProfiles(chars)
            val hdrVideoFormats = extractHdrVideoFormats(chars)

            CameraDeviceInfo(
                id = id,
                facing = facing,
                megapixels = mp,
                pixelArraySize = pixelSizeStr,
                apertures = apertures,
                focalLengthsMm = focals,
                isoRange = iso,
                supportsRaw = supportsRaw,
                hasFlash = hasFlash,
                hardwareLevel = level,
                displayLabel = displayLabel,
                sensorSizeInches = sensorSizeInches,
                sensorSizeMm = sensorSizeMm,
                pixelSizeUm = pixelSizeUm,
                filterArrangement = filterArrangement,
                focal35mmEq = focal35mmStr,
                cropFactor = cropFactorStr,
                fovHorizontalDeg = fovHorizontal,
                shutterSpeedRange = shutterSpeedRange,
                hasOis = hasOis,
                hasEis = hasEis,
                hasAeLock = hasAeLock,
                hasAwbLock = hasAwbLock,
                capabilities = capabilityNames,
                exposureModes = aeModes,
                autofocusModes = afModes,
                whiteBalanceModes = awbModes,
                sceneModes = sceneModes,
                colorEffects = colorEffects,
                maxFaceCount = maxFaces,
                videoProfiles = videoProfiles,
                maxVideoFps = maxVideoFps,
                hdrVideoFormats = hdrVideoFormats,
                supportsHighSpeedVideo = supportsHighSpeed
            )
        }
    }.getOrDefault(emptyList())

    private fun extractVideoProfiles(chars: CameraCharacteristics): Triple<List<VideoProfile>, Int, Boolean> {
        val streamMap = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            ?: return Triple(emptyList(), 0, false)

        val buckets = linkedMapOf<String, MutableSet<Int>>()
        val targetFps = (chars.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES) ?: emptyArray())
            .map { it.upper }
            .filter { it in 20..240 }
            .toSortedSet()

        val videoSizes = runCatching { streamMap.getOutputSizes(MediaRecorder::class.java) }.getOrNull() ?: emptyArray()
        for (size in videoSizes) {
            val label = videoBucketLabel(size.width, size.height) ?: continue
            val set = buckets.getOrPut(label) { sortedSetOf() }
            if (targetFps.isNotEmpty()) {
                val minFrameNs = runCatching { streamMap.getOutputMinFrameDuration(MediaRecorder::class.java, size) }
                    .getOrDefault(0L)
                val maxCapFps = if (minFrameNs > 0L) (1_000_000_000.0 / minFrameNs).toInt() else 60
                targetFps.filter { it <= maxCapFps + 1 }.forEach { set.add(it) }
            }
            if (set.isEmpty()) set.add(30)
        }

        val hsSizes = runCatching { streamMap.highSpeedVideoSizes }.getOrNull() ?: emptyArray()
        val hasHighSpeed = hsSizes.isNotEmpty()
        for (size in hsSizes) {
            val label = videoBucketLabel(size.width, size.height) ?: continue
            val set = buckets.getOrPut(label) { sortedSetOf() }
            val ranges = runCatching { streamMap.getHighSpeedVideoFpsRangesFor(size) }.getOrNull() ?: emptyArray()
            ranges.forEach { r ->
                if (r.upper >= 60) set.add(r.upper)
            }
        }

        val order = listOf("8K", "4K", "2K", "1080p", "720p")
        val profiles = order.mapNotNull { label ->
            val fps = buckets[label]?.filter { it in listOf(24, 25, 30, 50, 60, 120, 240, 480) || it >= 24 }
                ?.distinct()?.sorted()
            if (fps.isNullOrEmpty()) null else VideoProfile(label, fps)
        }
        val maxFps = profiles.flatMap { it.fpsList }.maxOrNull() ?: 0
        return Triple(profiles, maxFps, hasHighSpeed)
    }

    private fun videoBucketLabel(w: Int, h: Int): String? {
        val longEdge = maxOf(w, h)
        val shortEdge = minOf(w, h)
        return when {
            longEdge >= 7680 && shortEdge >= 4320 -> "8K"
            longEdge >= 3840 && shortEdge >= 2160 -> "4K"
            longEdge >= 2560 && shortEdge >= 1440 -> "2K"
            longEdge >= 1920 && shortEdge >= 1080 -> "1080p"
            longEdge >= 1280 && shortEdge >= 720 -> "720p"
            else -> null
        }
    }

    private fun extractHdrVideoFormats(chars: CameraCharacteristics): List<String> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val drp = runCatching {
                chars.get(CameraCharacteristics.REQUEST_AVAILABLE_DYNAMIC_RANGE_PROFILES)
            }.getOrNull()
            val supported = drp?.supportedProfiles ?: emptySet()
            val out = mutableListOf<String>()
            if (DynamicRangeProfiles.DOLBY_VISION_10B_HDR_REF in supported ||
                DynamicRangeProfiles.DOLBY_VISION_10B_HDR_REF_PO in supported ||
                DynamicRangeProfiles.DOLBY_VISION_10B_HDR_OEM in supported ||
                DynamicRangeProfiles.DOLBY_VISION_8B_HDR_REF in supported
            ) out.add("Dolby Vision")
            if (DynamicRangeProfiles.HDR10 in supported) out.add("HDR10")
            if (DynamicRangeProfiles.HDR10_PLUS in supported) out.add("HDR10+")
            if (DynamicRangeProfiles.HLG10 in supported) out.add("HLG")
            if (out.isNotEmpty()) return out
        }
        val caps = chars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES) ?: IntArray(0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            caps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_DYNAMIC_RANGE_TEN_BIT)
        ) {
            return listOf("10-bit HDR")
        }
        return emptyList()
    }

    private fun formatExposure(ns: Long): String {
        if (ns <= 0L) return "—"
        val sec = ns / 1_000_000_000.0
        return if (sec >= 0.5) {
            if (sec == sec.toInt().toDouble()) "${sec.toInt()} s"
            else String.format(Locale.US, "%.1f s", sec)
        } else {
            val denom = (1.0 / sec).toInt().coerceAtLeast(1)
            "1/$denom"
        }
    }

    private fun mapCapability(code: Int): String? = when (code) {
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR -> "Manual sensor"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_POST_PROCESSING -> "Manual post-processing"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW -> "RAW mode"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BURST_CAPTURE -> "Burst"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_CONSTRAINED_HIGH_SPEED_VIDEO -> "High speed video"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_READ_SENSOR_SETTINGS -> "Read sensor settings"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_DEPTH_OUTPUT -> "Depth output"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA -> "Multi-camera"
        else -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                code == CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_DYNAMIC_RANGE_TEN_BIT
            ) "HDR10 / 10-bit" else null
        }
    }

    private fun mapAeMode(code: Int): String? = when (code) {
        CameraCharacteristics.CONTROL_AE_MODE_OFF -> "Manual"
        CameraCharacteristics.CONTROL_AE_MODE_ON -> "Auto"
        CameraCharacteristics.CONTROL_AE_MODE_ON_AUTO_FLASH -> "Auto flash"
        CameraCharacteristics.CONTROL_AE_MODE_ON_ALWAYS_FLASH -> "Flash"
        CameraCharacteristics.CONTROL_AE_MODE_ON_AUTO_FLASH_REDEYE -> "Red-eye flash"
        CameraCharacteristics.CONTROL_AE_MODE_ON_EXTERNAL_FLASH -> "External flash"
        else -> null
    }

    private fun mapAfMode(code: Int): String? = when (code) {
        CameraCharacteristics.CONTROL_AF_MODE_OFF -> "Manual"
        CameraCharacteristics.CONTROL_AF_MODE_AUTO -> "Auto"
        CameraCharacteristics.CONTROL_AF_MODE_MACRO -> "Macro"
        CameraCharacteristics.CONTROL_AF_MODE_CONTINUOUS_VIDEO -> "Continuous video"
        CameraCharacteristics.CONTROL_AF_MODE_CONTINUOUS_PICTURE -> "Continuous picture"
        CameraCharacteristics.CONTROL_AF_MODE_EDOF -> "EDOF"
        else -> null
    }

    private fun mapAwbMode(code: Int): String? = when (code) {
        CameraCharacteristics.CONTROL_AWB_MODE_OFF -> "Off"
        CameraCharacteristics.CONTROL_AWB_MODE_AUTO -> "Auto"
        CameraCharacteristics.CONTROL_AWB_MODE_INCANDESCENT -> "Incandescent"
        CameraCharacteristics.CONTROL_AWB_MODE_FLUORESCENT -> "Fluorescent"
        CameraCharacteristics.CONTROL_AWB_MODE_WARM_FLUORESCENT -> "Warm fluorescent"
        CameraCharacteristics.CONTROL_AWB_MODE_DAYLIGHT -> "Daylight"
        CameraCharacteristics.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT -> "Cloudy"
        CameraCharacteristics.CONTROL_AWB_MODE_TWILIGHT -> "Twilight"
        CameraCharacteristics.CONTROL_AWB_MODE_SHADE -> "Shade"
        else -> null
    }

    private fun mapSceneMode(code: Int): String? = when (code) {
        CameraCharacteristics.CONTROL_SCENE_MODE_FACE_PRIORITY -> "Face priority"
        CameraCharacteristics.CONTROL_SCENE_MODE_ACTION -> "Action"
        CameraCharacteristics.CONTROL_SCENE_MODE_PORTRAIT -> "Portrait"
        CameraCharacteristics.CONTROL_SCENE_MODE_LANDSCAPE -> "Landscape"
        CameraCharacteristics.CONTROL_SCENE_MODE_NIGHT -> "Night"
        CameraCharacteristics.CONTROL_SCENE_MODE_NIGHT_PORTRAIT -> "Night portrait"
        CameraCharacteristics.CONTROL_SCENE_MODE_THEATRE -> "Theatre"
        CameraCharacteristics.CONTROL_SCENE_MODE_BEACH -> "Beach"
        CameraCharacteristics.CONTROL_SCENE_MODE_SNOW -> "Snow"
        CameraCharacteristics.CONTROL_SCENE_MODE_SUNSET -> "Sunset"
        CameraCharacteristics.CONTROL_SCENE_MODE_STEADYPHOTO -> "Steady"
        CameraCharacteristics.CONTROL_SCENE_MODE_FIREWORKS -> "Fireworks"
        CameraCharacteristics.CONTROL_SCENE_MODE_SPORTS -> "Sports"
        CameraCharacteristics.CONTROL_SCENE_MODE_PARTY -> "Party"
        CameraCharacteristics.CONTROL_SCENE_MODE_CANDLELIGHT -> "Candlelight"
        CameraCharacteristics.CONTROL_SCENE_MODE_BARCODE -> "Barcode"
        CameraCharacteristics.CONTROL_SCENE_MODE_HDR -> "HDR"
        else -> null
    }

    private fun mapEffect(code: Int): String? = when (code) {
        CameraCharacteristics.CONTROL_EFFECT_MODE_OFF -> "Off"
        CameraCharacteristics.CONTROL_EFFECT_MODE_MONO -> "Mono"
        CameraCharacteristics.CONTROL_EFFECT_MODE_NEGATIVE -> "Negative"
        CameraCharacteristics.CONTROL_EFFECT_MODE_SOLARIZE -> "Solarize"
        CameraCharacteristics.CONTROL_EFFECT_MODE_SEPIA -> "Sepia"
        CameraCharacteristics.CONTROL_EFFECT_MODE_POSTERIZE -> "Posterize"
        CameraCharacteristics.CONTROL_EFFECT_MODE_WHITEBOARD -> "Whiteboard"
        CameraCharacteristics.CONTROL_EFFECT_MODE_BLACKBOARD -> "Blackboard"
        CameraCharacteristics.CONTROL_EFFECT_MODE_AQUA -> "Aqua"
        else -> null
    }
}
