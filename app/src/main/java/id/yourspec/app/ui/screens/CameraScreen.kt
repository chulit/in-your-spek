package id.yourspec.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.yourspec.app.data.model.CameraDeviceInfo
import id.yourspec.app.ui.components.DataRow
import id.yourspec.app.ui.components.SectionHeader
import id.yourspec.app.ui.components.StateTag
import id.yourspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

@Composable
fun CameraScreen(viewModel: DeviceViewModel) {
    val cameras by viewModel.cameras.collectAsStateWithLifecycle()
    var selectedCamera by remember { mutableStateOf<CameraDeviceInfo?>(null) }

    if (cameras.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No Camera2 sensors reported",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val videoCameras = remember(cameras) {
        cameras.filter { it.videoProfiles.isNotEmpty() || it.maxVideoFps > 0 }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Subtle Camera2 API info banner (matching reference screenshot 1)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "The list may not cover every lens due to Android Camera2 API restrictions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        items(
            items = cameras,
            key = { it.id },
            contentType = { "camera_card" }
        ) { cam ->
            CameraSummaryCard(
                cam = cam,
                onOpenDetails = { selectedCamera = cam }
            )
        }

        if (videoCameras.isNotEmpty()) {
            item(key = "video_capture_header", contentType = "section_header") {
                SectionHeader(
                    title = "Video capture",
                    trailing = "${videoCameras.size} ${if (videoCameras.size == 1) "lens" else "lenses"}"
                )
            }
            items(
                items = videoCameras,
                key = { "video_${it.id}" },
                contentType = { "video_camera_card" }
            ) { cam ->
                VideoCaptureCard(cam = cam)
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    selectedCamera?.let { cam ->
        CameraDetailDialog(
            cam = cam,
            onDismiss = { selectedCamera = null }
        )
    }
}

@Composable
private fun CameraSummaryCard(
    cam: CameraDeviceInfo,
    onOpenDetails: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val ringMuted = MaterialTheme.colorScheme.outlineVariant
    val title = cam.displayLabel.ifBlank { "${cam.facing} camera" }
    val subtitle = listOfNotNull(
        cam.apertures.firstOrNull()?.let { "f/$it" },
        cam.focalLengthsMm.firstOrNull()?.let { String.format(Locale.US, "%.2f mm", it) }
    ).joinToString(" · ")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Hero Row: concentric lens ring + MP + aperture/focal
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = ringMuted,
                            radius = size.minDimension / 2f - 1.dp.toPx(),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        drawCircle(
                            color = accent.copy(alpha = 0.5f),
                            radius = size.minDimension / 3f,
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(color = accent, radius = 5.dp.toPx())
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cam.megapixels?.let { String.format(Locale.US, "%.0f MP", it) } ?: "Sensor",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "ID ${cam.id}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Feature tags row
            val tags = buildList {
                if (cam.supportsRaw) add("RAW")
                if (cam.hasOis) add("OIS")
                if (cam.hasEis) add("EIS")
                if (cam.hasFlash) add("Flash")
            }
            if (tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tags.forEach { label ->
                        StateTag(
                            text = label,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2-column quick spec grid (matching reference screenshot 1)
            CameraGridPair(
                leftLabel = "Resolution",
                leftValue = cam.pixelArraySize,
                rightLabel = "Sensor size",
                rightValue = cam.sensorSizeInches ?: "N/A"
            )
            Spacer(modifier = Modifier.height(10.dp))
            CameraGridPair(
                leftLabel = "Pixel size",
                leftValue = cam.pixelSizeUm ?: "N/A",
                rightLabel = "35mm equiv.",
                rightValue = cam.focal35mmEq ?: "N/A"
            )
            Spacer(modifier = Modifier.height(10.dp))
            CameraGridPair(
                leftLabel = "Shutter speed",
                leftValue = cam.shutterSpeedRange ?: "N/A",
                rightLabel = "ISO range",
                rightValue = cam.isoRange ?: "N/A"
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

            // Clickable "More >" row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onOpenDetails),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "More",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open camera details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun CameraGridPair(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = leftLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = leftValue,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = rightLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = rightValue,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CameraDetailDialog(
    cam: CameraDeviceInfo,
    onDismiss: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val title = cam.displayLabel.ifBlank { "${cam.facing} camera" }

    val maxDialogHeight = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.82f).dp
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxDialogHeight)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Dialog Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    DataRow("Type", title)
                    DataRow("Megapixels", cam.megapixels?.let { String.format(Locale.US, "%.1f MP", it) } ?: "N/A")
                    DataRow("Resolution", cam.pixelArraySize)
                    DataRow(
                        "Sensor size",
                        listOfNotNull(cam.sensorSizeInches, cam.sensorSizeMm).joinToString("\n").ifBlank { "N/A" }
                    )
                    DataRow("Pixel size", cam.pixelSizeUm ?: "N/A")
                    DataRow("Filter arrangement", cam.filterArrangement ?: "N/A", monospace = true)
                    DataRow(
                        "Aperture",
                        if (cam.apertures.isNotEmpty()) cam.apertures.joinToString(", ") { "f/$it" } else "N/A"
                    )
                    DataRow(
                        "Focal length",
                        if (cam.focalLengthsMm.isNotEmpty()) cam.focalLengthsMm.joinToString(", ") { String.format(Locale.US, "%.2f mm", it) } else "N/A"
                    )
                    DataRow("35mm equivalent", cam.focal35mmEq ?: "N/A")
                    DataRow("Crop factor", cam.cropFactor ?: "N/A")
                    DataRow("Field of view", cam.fovHorizontalDeg ?: "N/A")
                    DataRow("Shutter speed", cam.shutterSpeedRange ?: "N/A")
                    DataRow("ISO sensitivity", cam.isoRange ?: "N/A", showDivider = false)

                    Spacer(modifier = Modifier.height(14.dp))

                    // Checkmark Feature Flags
                    CameraCheckRow("Flash", cam.hasFlash)
                    CameraCheckRow("Electronic video stabilization", cam.hasEis)
                    CameraCheckRow("Optical image stabilization", cam.hasOis)
                    CameraCheckRow("AE lock", cam.hasAeLock)
                    CameraCheckRow("WB lock", cam.hasAwbLock)

                    if (cam.capabilities.isNotEmpty()) {
                        CameraModeBox("Capabilities", cam.capabilities.joinToString(", "))
                    }
                    if (cam.exposureModes.isNotEmpty()) {
                        CameraModeBox("Exposure modes", cam.exposureModes.joinToString(", "))
                    }
                    if (cam.autofocusModes.isNotEmpty()) {
                        CameraModeBox("Autofocus modes", cam.autofocusModes.joinToString(", "))
                    }
                    if (cam.whiteBalanceModes.isNotEmpty()) {
                        CameraModeBox("White balance modes", cam.whiteBalanceModes.joinToString(", "))
                    }
                    if (cam.sceneModes.isNotEmpty()) {
                        CameraModeBox("Scene modes", cam.sceneModes.joinToString(", "))
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    DataRow(
                        "Color effects",
                        if (cam.colorEffects.isNotEmpty()) cam.colorEffects.joinToString(", ") else "Off"
                    )
                    DataRow("Max face count", cam.maxFaceCount.toString())
                    DataRow("Camera2 API support", cam.hardwareLevel, showDivider = false)
                }

                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("OK", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraCheckRow(label: String, supported: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (supported) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
            contentDescription = if (supported) "Supported" else "Not supported",
            tint = if (supported) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (supported) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CameraModeBox(title: String, body: String) {
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(modifier = Modifier.height(6.dp))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VideoCaptureCard(cam: CameraDeviceInfo) {
    val accent = MaterialTheme.colorScheme.primary
    val title = cam.displayLabel.ifBlank { "${cam.facing} camera" }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header: Videocam squircle + lens title + Max FPS badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Max frame rate",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (cam.maxVideoFps > 0) {
                    StateTag(
                        text = "${cam.maxVideoFps} fps",
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Creative Resolution x FPS Matrix
            if (cam.videoProfiles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    cam.videoProfiles.forEachIndexed { idx, profile ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = profile.resolutionLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                modifier = Modifier.width(58.dp)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                profile.fpsList.forEach { fps ->
                                    val isHighSpeed = fps >= 120
                                    StateTag(
                                        text = "$fps fps",
                                        containerColor = if (isHighSpeed) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        contentColor = if (isHighSpeed) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                        if (idx < cam.videoProfiles.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }

            // HDR Video Support chips
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "HDR video support",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (cam.hdrVideoFormats.isNotEmpty()) {
                    cam.hdrVideoFormats.forEach { format ->
                        StateTag(
                            text = format,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                } else {
                    StateTag(
                        text = "SDR only",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            // Compact 2-up capability check strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VideoCapabilityBadge(
                    label = "High speed video",
                    supported = cam.supportsHighSpeedVideo,
                    modifier = Modifier.weight(1f)
                )
                VideoCapabilityBadge(
                    label = "EIS stabilization",
                    supported = cam.hasEis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun VideoCapabilityBadge(
    label: String,
    supported: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (supported) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
            contentDescription = if (supported) "Supported" else "Not supported",
            tint = if (supported) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (supported) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
