package id.devspec.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.model.FeatureFlag
import id.devspec.app.data.util.BrandInfo
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.data.util.SocDatabase
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

@Composable
fun HardwareScreen(viewModel: DeviceViewModel) {
    val info by viewModel.hardware.collectAsStateWithLifecycle()
    val details by viewModel.hardwareDetails.collectAsStateWithLifecycle()

    if (info == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val hw = info!!
    val ext = details
    val socSpec = remember(hw.socName, hw.hardwareBoard) { SocDatabase.lookup(hw.socName, hw.hardwareBoard) }
    val socVendorBadge = remember(socSpec, hw.socManufacturer, hw.socName) {
        BrandInfo.resolveSocVendor(socSpec?.manufacturer ?: hw.socManufacturer, socSpec?.commercialName ?: hw.socName)
    }
    val gpuName = socSpec?.gpu ?: hw.glInfo
    val gpuVendorBadge = remember(gpuName, socSpec?.manufacturer) {
        BrandInfo.resolveGpuVendor(gpuName, socSpec?.manufacturer ?: hw.socManufacturer)
    }

    var audioCodecsExpanded by remember { mutableStateOf(true) }
    var videoCodecsExpanded by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. PROCESSOR CARD
        item {
            HardwareCard(title = "Processor") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VendorBadge(
                        text = socVendorBadge.badgeText,
                        bgColor = Color(socVendorBadge.badgeBgColor),
                        fgColor = Color(socVendorBadge.badgeTextColor),
                        italic = socVendorBadge.badgeText == "MEDIATEK"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = if (socSpec != null) "${socSpec.manufacturer} ${socSpec.commercialName}" else hw.socName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val node = socSpec?.processNode?.substringBefore(" (") ?: "SoC"
                    val bitness = if (hw.cpuAbis.any { it.contains("64") }) "64-bit" else "32-bit"
                    SpecChip(node)
                    SpecChip("${hw.cpuCoreCount} cores")
                    SpecChip(bitness)
                }

                if (ext != null && ext.cpuClusters.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "CPU Configuration",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val clusterColors = listOf(Color(0xFF4ADE80), Color(0xFF38BDF8), Color(0xFF94A3B8), Color(0xFFFBBF24))
                        ext.cpuClusters.forEachIndexed { idx, cluster ->
                            val dotColor = clusterColors[idx % clusterColors.size]
                            val rangeText = if (cluster.minMhz != null && cluster.maxMhz != null) {
                                "${cluster.minMhz}-${cluster.maxMhz} MHz"
                            } else {
                                "Dynamic MHz"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    repeat(cluster.coreCount.coerceAtMost(8)) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(dotColor)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${cluster.coreCount}× Cluster ${idx + 1}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = rangeText,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                TwoColGrid(
                    leftLabel = "Vendor",
                    leftValue = socSpec?.manufacturer ?: hw.socManufacturer,
                    rightLabel = "Hardware",
                    rightValue = hw.socName
                )
                Spacer(modifier = Modifier.height(10.dp))
                TwoColGrid(
                    leftLabel = "Architecture",
                    leftValue = hw.cpuArchitecture,
                    rightLabel = "ABI",
                    rightValue = hw.cpuAbis.firstOrNull() ?: "Unknown"
                )
                Spacer(modifier = Modifier.height(10.dp))
                TwoColGrid(
                    leftLabel = "Core Layout",
                    leftValue = socSpec?.cpuLayout ?: "${hw.cpuCoreCount} cores",
                    rightLabel = "Supported ABIs",
                    rightValue = hw.cpuAbis.joinToString(", ")
                )
            }
        }

        // 2. GPU CARD
        item {
            HardwareCard(title = "GPU") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VendorBadge(
                        text = gpuVendorBadge.badgeText,
                        bgColor = Color(gpuVendorBadge.badgeBgColor).copy(alpha = 0.16f),
                        fgColor = Color(gpuVendorBadge.badgeBgColor)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = gpuName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = hw.glInfo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                TwoColGrid(
                    leftLabel = "Vendor",
                    leftValue = gpuVendorBadge.badgeText.uppercase(),
                    rightLabel = "Vulkan API",
                    rightValue = ext?.vulkanVersion ?: "Not reported"
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "OpenGL ES",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Text(
                    text = hw.glInfo,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 3. DISPLAY CARD
        item {
            HardwareCard(title = "Display") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(2.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = hw.displayResolution.removeSuffix(" px"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "${hw.displayRefreshRateHz.toInt()} Hz • ${ext?.ppi ?: hw.displayDensityDpi} ppi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hw.displaySizeInches > 0f) {
                        SpecChip(String.format(Locale.US, "%.2f\"", hw.displaySizeInches))
                    }
                    ext?.let { SpecChip(it.densityBucket) }
                    if (ext?.hdrFormats?.isNotEmpty() == true) SpecChip("HDR")
                }
                Spacer(modifier = Modifier.height(12.dp))
                TwoColGrid(
                    leftLabel = "Current resolution",
                    leftValue = "${hw.displayResolution.removeSuffix(" px")} @ ${hw.displayRefreshRateHz.toInt()} Hz",
                    rightLabel = "Screen size",
                    rightValue = if (hw.displaySizeInches > 0f) {
                        String.format(Locale.US, "%.2f in / %.0f mm", hw.displaySizeInches, hw.displaySizeInches * 25.4f)
                    } else "N/A"
                )
                Spacer(modifier = Modifier.height(10.dp))
                TwoColGrid(
                    leftLabel = "Aspect ratio",
                    leftValue = ext?.aspectRatio ?: "N/A",
                    rightLabel = "Refresh rates",
                    rightValue = ext?.supportedRefreshRatesHz?.takeIf { it.isNotEmpty() }
                        ?.joinToString(", ") { "$it Hz" } ?: "${hw.displayRefreshRateHz.toInt()} Hz"
                )
                Spacer(modifier = Modifier.height(10.dp))
                TwoColGrid(
                    leftLabel = "Density (dpi)",
                    leftValue = "${hw.displayDensityDpi} dpi (${ext?.densityBucket ?: ""})\n${ext?.dpDimensions ?: ""}".trim(),
                    rightLabel = "HDR support",
                    rightValue = ext?.hdrFormats?.takeIf { it.isNotEmpty() }?.joinToString("\n") ?: "Standard SDR"
                )
                Spacer(modifier = Modifier.height(8.dp))
                TwoColGrid(
                    leftLabel = "Wide color gamut",
                    leftValue = if (ext?.wideColorGamut == true) "Yes" else "No",
                    rightLabel = "",
                    rightValue = ""
                )
            }
        }

        // 4. MEMORY CARD
        item {
            val ramUsed = (hw.ramTotalBytes - hw.ramAvailableBytes).coerceAtLeast(0L)
            val ramPct = if (hw.ramTotalBytes > 0L) ramUsed.toFloat() / hw.ramTotalBytes else 0f
            HardwareCard(title = "Memory") {
                ProgressMetricBlock(
                    label = "RAM",
                    totalText = "${DeviceFormatters.formatBytes(hw.ramTotalBytes)} total",
                    usedText = "${DeviceFormatters.formatBytes(ramUsed)} used",
                    freeText = "${DeviceFormatters.formatBytes(hw.ramAvailableBytes)} free",
                    progress = ramPct,
                    barColor = MaterialTheme.colorScheme.tertiary
                )
                if (ext != null && ext.zramTotalBytes > 0L) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val zramFree = (ext.zramTotalBytes - ext.zramUsedBytes).coerceAtLeast(0L)
                    val zramPct = ext.zramUsedBytes.toFloat() / ext.zramTotalBytes
                    ProgressMetricBlock(
                        label = "ZRAM (Swap)",
                        totalText = "${DeviceFormatters.formatBytes(ext.zramTotalBytes)} total",
                        usedText = "${DeviceFormatters.formatBytes(ext.zramUsedBytes)} used",
                        freeText = "${DeviceFormatters.formatBytes(zramFree)} free",
                        progress = zramPct,
                        barColor = Color(0xFF4ADE80)
                    )
                }
            }
        }

        // 5. STORAGE CARD
        item {
            val stoUsed = (hw.storageTotalBytes - hw.storageAvailableBytes).coerceAtLeast(0L)
            val stoPct = if (hw.storageTotalBytes > 0L) stoUsed.toFloat() / hw.storageTotalBytes else 0f
            HardwareCard(title = "Storage") {
                TwoColGrid(
                    leftLabel = "Filesystem (/data)",
                    leftValue = ext?.storageFilesystem ?: "Unknown",
                    rightLabel = "Capacity",
                    rightValue = DeviceFormatters.formatBytes(hw.storageTotalBytes)
                )
                Spacer(modifier = Modifier.height(12.dp))
                ProgressMetricBlock(
                    label = "Internal storage",
                    totalText = "${DeviceFormatters.formatBytes(hw.storageTotalBytes)} total",
                    usedText = "${DeviceFormatters.formatBytes(stoUsed)} used",
                    freeText = "${DeviceFormatters.formatBytes(hw.storageAvailableBytes)} free",
                    progress = stoPct,
                    barColor = MaterialTheme.colorScheme.tertiary
                )
            }
        }

        // 6. BLUETOOTH FEATURES CARD
        if (ext != null) {
            item {
                HardwareCard(title = "Bluetooth") {
                    Text(
                        text = "Bluetooth 4 features",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ext.bt4Features.forEach { FeatureCheckRow(it) }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Bluetooth 5 features",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ext.bt5Features.forEach { FeatureCheckRow(it) }
                }
            }

            // 7. AUDIO & CODECS CARD
            item {
                HardwareCard(title = "Audio & Codecs") {
                    ext.audioFeatures.forEach { FeatureCheckRow(it) }
                    if (ext.audioSampleRateHz != null || ext.audioBufferFrames != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TwoColGrid(
                            leftLabel = "Output sample rate",
                            leftValue = ext.audioSampleRateHz?.let { "${it / 1000.0} kHz" } ?: "N/A",
                            rightLabel = "Buffer size",
                            rightValue = ext.audioBufferFrames?.let { "$it Frames" } ?: "N/A"
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    ExpandableCodecBox(
                        title = "Audio codecs (${ext.codecs.audioCodecs.size})",
                        expanded = audioCodecsExpanded,
                        onToggle = { audioCodecsExpanded = !audioCodecsExpanded },
                        body = ext.codecs.audioCodecs.joinToString(", ").ifBlank { "None reported" }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    ExpandableCodecBox(
                        title = "Video codecs (${ext.codecs.videoCodecs.size})",
                        expanded = videoCodecsExpanded,
                        onToggle = { videoCodecsExpanded = !videoCodecsExpanded },
                        body = ext.codecs.videoCodecs.joinToString("\n").ifBlank { "None reported" }
                    )
                }
            }

            // 8. OTHER FEATURES CARD
            item {
                HardwareCard(title = "Other") {
                    ext.otherFeatures.forEach { FeatureCheckRow(it) }
                }
            }
        }
    }
}

@Composable
private fun HardwareCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.tertiary
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun VendorBadge(
    text: String,
    bgColor: Color,
    fgColor: Color,
    italic: Boolean = false
) {
    Box(
        modifier = Modifier
            .widthIn(min = 78.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fgColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun SpecChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.tertiary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun TwoColGrid(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            if (leftLabel.isNotEmpty()) {
                Text(
                    text = leftLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = leftValue,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            if (rightLabel.isNotEmpty()) {
                Text(
                    text = rightLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = rightValue,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun ProgressMetricBlock(
    label: String,
    totalText: String,
    usedText: String,
    freeText: String,
    progress: Float,
    barColor: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Text(text = totalText, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = usedText, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = freeText, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun FeatureCheckRow(flag: FeatureFlag) {
    val bgColor = if (flag.supported) Color(0xFF4CAF50) else Color(0xFF6B7280)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (flag.supported) Icons.Default.Check else Icons.Default.Close,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(13.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = flag.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ExpandableCodecBox(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    body: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (expanded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(10.dp)
            ) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
