package id.devspec.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import id.devspec.app.ui.components.DataRow
import id.devspec.app.ui.components.SectionHeader
import id.devspec.app.ui.components.TonalGroup
import id.devspec.app.ui.components.UsageMeter
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

private enum class HardwareSection(val label: String) {
    ALL("All"),
    COMPUTE("Processor"),
    DISPLAY("Display"),
    MEMORY("Memory"),
    BLUETOOTH("Bluetooth"),
    AUDIO("Audio"),
    OTHER("Other")
}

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
    val socSpec = remember(hw.socName, hw.hardwareBoard) {
        SocDatabase.lookup(hw.socName, hw.hardwareBoard)
    }
    val socVendorBadge = remember(socSpec, hw.socManufacturer, hw.socName) {
        BrandInfo.resolveSocVendor(
            socSpec?.manufacturer ?: hw.socManufacturer,
            socSpec?.commercialName ?: hw.socName
        )
    }
    val gpuName = socSpec?.gpu ?: hw.glInfo
    val gpuVendorBadge = remember(gpuName, socSpec?.manufacturer) {
        BrandInfo.resolveGpuVendor(gpuName, socSpec?.manufacturer ?: hw.socManufacturer)
    }

    var filter by remember { mutableStateOf(HardwareSection.ALL) }
    var audioExpanded by remember { mutableStateOf(false) }
    var videoExpanded by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Section filter strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HardwareSection.entries.forEach { section ->
                    FilterChip(
                        selected = filter == section,
                        onClick = { filter = section },
                        label = { Text(section.label) }
                    )
                }
            }
        }

        // Processor & GPU
        if (filter == HardwareSection.ALL || filter == HardwareSection.COMPUTE) {
            item {
                SectionHeader(title = "Processor")
                TonalGroup {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VendorMark(
                            text = socVendorBadge.badgeText,
                            background = Color(socVendorBadge.badgeBgColor),
                            foreground = Color(socVendorBadge.badgeTextColor),
                            italic = socVendorBadge.badgeText == "MEDIATEK"
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (socSpec != null) "${socSpec.manufacturer} ${socSpec.commercialName}" else hw.socName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = listOfNotNull(
                                    socSpec?.processNode?.substringBefore(" ("),
                                    "${hw.cpuCoreCount} cores",
                                    if (hw.cpuAbis.any { it.contains("64") }) "64-bit" else "32-bit"
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    if (ext != null && ext.cpuClusters.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val totalCores = ext.cpuClusters.sumOf { it.coreCount }.coerceAtLeast(1)
                            val maxOverall = ext.cpuClusters.mapNotNull { it.maxMhz }.maxOrNull()?.toFloat() ?: 1f
                            ext.cpuClusters.forEach { cluster ->
                                val weight = (cluster.coreCount.toFloat() / totalCores).coerceAtLeast(0.18f)
                                val intensity = ((cluster.maxMhz?.toFloat() ?: 0f) / maxOverall).coerceIn(0.25f, 1f)
                                Column(
                                    modifier = Modifier
                                        .weight(weight)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f + 0.16f * intensity)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "${cluster.coreCount}×",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = cluster.maxMhz?.let { String.format(Locale.US, "%.2f GHz", it / 1000f) } ?: "Dyn",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        ext.cpuClusters.forEach { cluster ->
                            val range = if (cluster.minMhz != null && cluster.maxMhz != null) {
                                "${cluster.minMhz}–${cluster.maxMhz} MHz"
                            } else {
                                "Dynamic"
                            }
                            DataRow(
                                label = "${cluster.coreCount}× core cluster",
                                value = range
                            )
                        }
                    }
                    DataRow(label = "Hardware", value = hw.socName, monospace = true)
                    DataRow(label = "Architecture", value = hw.cpuArchitecture)
                    DataRow(label = "Core layout", value = socSpec?.cpuLayout ?: "${hw.cpuCoreCount} cores")
                    DataRow(
                        label = "Supported ABIs",
                        value = hw.cpuAbis.joinToString(", "),
                        monospace = true,
                        showDivider = false
                    )
                }
            }

            item {
                SectionHeader(title = "Graphics")
                TonalGroup {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VendorMark(
                            text = gpuVendorBadge.badgeText,
                            background = Color(gpuVendorBadge.badgeBgColor),
                            foreground = Color(gpuVendorBadge.badgeTextColor)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = gpuName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = hw.glInfo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    DataRow(label = "Vulkan API", value = ext?.vulkanVersion ?: "Not reported")
                    DataRow(label = "OpenGL ES", value = hw.glInfo, monospace = true, showDivider = false)
                }
            }
        }

        // Display
        if (filter == HardwareSection.ALL || filter == HardwareSection.DISPLAY) {
            item {
                SectionHeader(title = "Display")
                TonalGroup {
                    DataRow(
                        label = "Resolution",
                        value = "${hw.displayResolution.removeSuffix(" px")} @ ${hw.displayRefreshRateHz.toInt()} Hz"
                    )
                    DataRow(
                        label = "Screen size",
                        value = if (hw.displaySizeInches > 0f) {
                            String.format(Locale.US, "%.2f in (%.0f mm)", hw.displaySizeInches, hw.displaySizeInches * 25.4f)
                        } else "N/A"
                    )
                    DataRow(
                        label = "Pixel density",
                        value = "${ext?.ppi ?: hw.displayDensityDpi} ppi · ${hw.displayDensityDpi} dpi (${ext?.densityBucket ?: ""})".trim()
                    )
                    DataRow(label = "Logical size", value = ext?.dpDimensions ?: "N/A")
                    DataRow(label = "Aspect ratio", value = ext?.aspectRatio ?: "N/A")
                    DataRow(
                        label = "Refresh rates",
                        value = ext?.supportedRefreshRatesHz?.takeIf { it.isNotEmpty() }
                            ?.joinToString(", ") { "$it Hz" } ?: "${hw.displayRefreshRateHz.toInt()} Hz"
                    )
                    DataRow(
                        label = "Wide color gamut",
                        value = if (ext?.wideColorGamut == true) "Supported" else "No"
                    )
                    DataRow(
                        label = "HDR formats",
                        value = ext?.hdrFormats?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "SDR only",
                        showDivider = false
                    )
                }
            }
        }

        // Memory & Storage
        if (filter == HardwareSection.ALL || filter == HardwareSection.MEMORY) {
            item {
                val ramUsed = (hw.ramTotalBytes - hw.ramAvailableBytes).coerceAtLeast(0L)
                val ramPct = if (hw.ramTotalBytes > 0L) ramUsed.toFloat() / hw.ramTotalBytes else 0f
                val stoUsed = (hw.storageTotalBytes - hw.storageAvailableBytes).coerceAtLeast(0L)
                val stoPct = if (hw.storageTotalBytes > 0L) stoUsed.toFloat() / hw.storageTotalBytes else 0f

                SectionHeader(title = "Memory")
                TonalGroup {
                    UsageMeter(
                        label = "RAM",
                        primaryValue = "${DeviceFormatters.formatBytes(ramUsed)} / ${DeviceFormatters.formatBytes(hw.ramTotalBytes)}",
                        secondaryValue = "${DeviceFormatters.formatBytes(hw.ramAvailableBytes)} free",
                        progress = ramPct,
                        color = MaterialTheme.colorScheme.primary,
                        showDivider = ext != null && ext.zramTotalBytes > 0L
                    )
                    if (ext != null && ext.zramTotalBytes > 0L) {
                        val zramFree = (ext.zramTotalBytes - ext.zramUsedBytes).coerceAtLeast(0L)
                        UsageMeter(
                            label = "ZRAM (swap)",
                            primaryValue = "${DeviceFormatters.formatBytes(ext.zramUsedBytes)} / ${DeviceFormatters.formatBytes(ext.zramTotalBytes)}",
                            secondaryValue = "${DeviceFormatters.formatBytes(zramFree)} free",
                            progress = ext.zramUsedBytes.toFloat() / ext.zramTotalBytes,
                            color = MaterialTheme.colorScheme.secondary,
                            showDivider = false
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                SectionHeader(title = "Storage")
                TonalGroup {
                    UsageMeter(
                        label = "Internal storage",
                        primaryValue = "${DeviceFormatters.formatBytes(stoUsed)} / ${DeviceFormatters.formatBytes(hw.storageTotalBytes)}",
                        secondaryValue = "${DeviceFormatters.formatBytes(hw.storageAvailableBytes)} free",
                        progress = stoPct,
                        color = MaterialTheme.colorScheme.primary,
                        showDivider = true
                    )
                    DataRow(
                        label = "Filesystem (/data)",
                        value = ext?.storageFilesystem ?: "Unknown",
                        monospace = true,
                        showDivider = false
                    )
                }
            }
        }

        // Bluetooth
        if ((filter == HardwareSection.ALL || filter == HardwareSection.BLUETOOTH) && ext != null) {
            item {
                SectionHeader(title = "Bluetooth")
                TonalGroup {
                    ext.bt4Features.forEachIndexed { idx, flag ->
                        FeatureRow(flag, showDivider = idx < ext.bt4Features.lastIndex || ext.bt5Features.isNotEmpty())
                    }
                    ext.bt5Features.forEachIndexed { idx, flag ->
                        FeatureRow(flag, showDivider = idx < ext.bt5Features.lastIndex)
                    }
                }
            }
        }

        // Audio & Codecs
        if ((filter == HardwareSection.ALL || filter == HardwareSection.AUDIO) && ext != null) {
            item {
                SectionHeader(title = "Audio")
                TonalGroup {
                    ext.audioFeatures.forEach { flag ->
                        FeatureRow(flag, showDivider = true)
                    }
                    DataRow(
                        label = "Output sample rate",
                        value = ext.audioSampleRateHz?.let { "${it / 1000.0} kHz" } ?: "N/A"
                    )
                    DataRow(
                        label = "Output buffer",
                        value = ext.audioBufferFrames?.let { "$it frames" } ?: "N/A",
                        showDivider = false
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                SectionHeader(title = "Codecs")
                TonalGroup {
                    ExpandableListSection(
                        title = "Audio codecs (${ext.codecs.audioCodecs.size})",
                        expanded = audioExpanded,
                        onToggle = { audioExpanded = !audioExpanded },
                        body = ext.codecs.audioCodecs.joinToString(", ").ifBlank { "None reported" },
                        showDivider = true
                    )
                    ExpandableListSection(
                        title = "Video codecs (${ext.codecs.videoCodecs.size})",
                        expanded = videoExpanded,
                        onToggle = { videoExpanded = !videoExpanded },
                        body = ext.codecs.videoCodecs.joinToString("\n").ifBlank { "None reported" },
                        showDivider = false
                    )
                }
            }
        }

        // Other features
        if ((filter == HardwareSection.ALL || filter == HardwareSection.OTHER) && ext != null) {
            item {
                SectionHeader(title = "Other hardware")
                TonalGroup {
                    ext.otherFeatures.forEachIndexed { idx, flag ->
                        FeatureRow(flag, showDivider = idx < ext.otherFeatures.lastIndex)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun VendorMark(
    text: String,
    background: Color,
    foreground: Color,
    italic: Boolean = false
) {
    Box(
        modifier = Modifier
            .widthIn(min = 72.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = foreground,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun FeatureRow(flag: FeatureFlag, showDivider: Boolean) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = flag.label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (flag.supported) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (flag.supported) Icons.Default.Check else Icons.Default.Close,
                contentDescription = if (flag.supported) "Supported" else "Not supported",
                tint = if (flag.supported) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(18.dp)
            )
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun ExpandableListSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    body: String,
    showDivider: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable(
                    role = androidx.compose.ui.semantics.Role.Button,
                    onClick = onToggle
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (expanded) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
