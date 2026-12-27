package id.devspec.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.model.FeatureFlag
import id.devspec.app.data.util.BrandInfo
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.data.util.SocDatabase
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

private enum class HardwareFilter(val label: String) {
    ALL("All"),
    COMPUTE("Compute"),
    DISPLAY("Display"),
    MEMORY("Memory"),
    CONNECTIVITY("Bluetooth"),
    AUDIO("Audio"),
    OTHER("Other")
}

private val AccentCyan = Color(0xFF06B6D4)
private val AccentSky = Color(0xFF38BDF8)
private val AccentIndigo = Color(0xFF818CF8)
private val AccentEmerald = Color(0xFF10B981)
private val AccentAmber = Color(0xFFF59E0B)

@OptIn(ExperimentalLayoutApi::class)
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

    var selectedFilter by remember { mutableStateOf(HardwareFilter.ALL) }
    var audioCodecsExpanded by remember { mutableStateOf(true) }
    var videoCodecsExpanded by remember { mutableStateOf(true) }

    val showCompute = selectedFilter == HardwareFilter.ALL || selectedFilter == HardwareFilter.COMPUTE
    val showDisplay = selectedFilter == HardwareFilter.ALL || selectedFilter == HardwareFilter.DISPLAY
    val showMemory = selectedFilter == HardwareFilter.ALL || selectedFilter == HardwareFilter.MEMORY
    val showConnectivity = selectedFilter == HardwareFilter.ALL || selectedFilter == HardwareFilter.CONNECTIVITY
    val showAudio = selectedFilter == HardwareFilter.ALL || selectedFilter == HardwareFilter.AUDIO
    val showOther = selectedFilter == HardwareFilter.ALL || selectedFilter == HardwareFilter.OTHER

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // HERO TELEMETRY SUMMARY STRIP (unique DevSpec signature)
        item {
            val ramTotalStr = DeviceFormatters.formatBytes(hw.ramTotalBytes).replace(".00 ", " ")
            val stoTotalStr = DeviceFormatters.formatBytes(hw.storageTotalBytes).replace(".00 ", " ")
            val nodeStr = socSpec?.processNode?.substringBefore(" (") ?: "${hw.cpuCoreCount}C"

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                AccentCyan.copy(alpha = 0.20f),
                                AccentIndigo.copy(alpha = 0.16f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(AccentCyan.copy(alpha = 0.45f), AccentIndigo.copy(alpha = 0.25f))
                        ),
                        RoundedCornerShape(22.dp)
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "HARDWARE PROFILE",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = AccentCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (socSpec != null) "${socSpec.manufacturer} ${socSpec.commercialName}" else hw.socName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(AccentCyan.copy(alpha = 0.16f))
                                .border(1.dp, AccentCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = nodeStr,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = AccentCyan
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniStatTile("CORES", "${hw.cpuCoreCount}", AccentSky, Modifier.weight(1f))
                        MiniStatTile("DISPLAY", "${hw.displayRefreshRateHz.toInt()} Hz", AccentIndigo, Modifier.weight(1f))
                        MiniStatTile("RAM", ramTotalStr.substringBefore(" ") + "G", AccentEmerald, Modifier.weight(1f))
                        MiniStatTile("ROM", stoTotalStr.substringBefore(" ") + "G", AccentAmber, Modifier.weight(1f))
                    }
                }
            }
        }

        // INTERACTIVE SECTION FILTER CHIPS
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HardwareFilter.entries.forEach { filter ->
                    val selected = selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = filter.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentCyan.copy(alpha = 0.2f),
                            selectedLabelColor = AccentCyan
                        )
                    )
                }
            }
        }

        // 1. PROCESSOR & GPU (COMPUTE)
        if (showCompute) {
            item {
                BentoCard(
                    title = "Processor",
                    icon = Icons.Default.Memory,
                    accent = AccentCyan
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DynamicVendorBadge(
                            text = socVendorBadge.badgeText,
                            bgColor = Color(socVendorBadge.badgeBgColor),
                            fgColor = Color(socVendorBadge.badgeTextColor),
                            italic = socVendorBadge.badgeText == "MEDIATEK"
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (socSpec != null) "${socSpec.manufacturer} ${socSpec.commercialName}" else hw.socName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = hw.socName,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val node = socSpec?.processNode?.substringBefore(" (") ?: "SoC"
                        val bitness = if (hw.cpuAbis.any { it.contains("64") }) "64-bit" else "32-bit"
                        AccentPill(node, AccentCyan)
                        AccentPill("${hw.cpuCoreCount} Cores", AccentSky)
                        AccentPill(bitness, AccentIndigo)
                        AccentPill(hw.cpuArchitecture, AccentEmerald)
                    }

                    if (ext != null && ext.cpuClusters.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        val clusterColors = listOf(AccentEmerald, AccentSky, AccentIndigo, AccentAmber)
                        val totalCores = ext.cpuClusters.sumOf { it.coreCount }.coerceAtLeast(1)

                        Text(
                            text = "CORE TOPOLOGY",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // Proportional segmented bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            ext.cpuClusters.forEachIndexed { idx, cluster ->
                                val weight = cluster.coreCount.toFloat() / totalCores.toFloat()
                                Box(
                                    modifier = Modifier
                                        .weight(weight.coerceAtLeast(0.08f))
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(clusterColors[idx % clusterColors.size])
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ext.cpuClusters.forEachIndexed { idx, cluster ->
                                val color = clusterColors[idx % clusterColors.size]
                                val freqStr = if (cluster.minMhz != null && cluster.maxMhz != null) {
                                    "${cluster.minMhz}–${cluster.maxMhz} MHz"
                                } else {
                                    "Dynamic"
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(color.copy(alpha = 0.09f))
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(color)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${cluster.coreCount}× Cluster ${idx + 1}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = freqStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = color
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    BentoInfoPair("Layout", socSpec?.cpuLayout ?: "${hw.cpuCoreCount} cores", "ABIs", hw.cpuAbis.joinToString(", "))
                }
            }

            item {
                BentoCard(
                    title = "Graphics (GPU)",
                    icon = Icons.Default.Speed,
                    accent = AccentIndigo
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DynamicVendorBadge(
                            text = gpuVendorBadge.badgeText,
                            bgColor = Color(gpuVendorBadge.badgeBgColor).copy(alpha = 0.16f),
                            fgColor = Color(gpuVendorBadge.badgeBgColor)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = gpuName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = hw.glInfo,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniStatTile("VULKAN", ext?.vulkanVersion ?: "N/A", AccentIndigo, Modifier.weight(1f))
                        MiniStatTile("OPENGL", hw.glInfo.removePrefix("OpenGL "), AccentSky, Modifier.weight(1f))
                    }
                }
            }
        }

        // 2. DISPLAY
        if (showDisplay) {
            item {
                BentoCard(
                    title = "Display",
                    icon = Icons.Default.PhoneAndroid,
                    accent = AccentSky
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(AccentSky.copy(alpha = 0.25f), AccentIndigo.copy(alpha = 0.15f))
                                    )
                                )
                                .border(1.dp, AccentSky.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = null,
                                tint = AccentSky,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = hw.displayResolution.removeSuffix(" px"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${hw.displayRefreshRateHz.toInt()} Hz  •  ${ext?.ppi ?: hw.displayDensityDpi} ppi  •  ${ext?.aspectRatio ?: ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (hw.displaySizeInches > 0f) {
                            AccentPill(String.format(Locale.US, "%.2f\"", hw.displaySizeInches), AccentSky)
                        }
                        ext?.let { AccentPill(it.densityBucket, AccentIndigo) }
                        if (ext?.wideColorGamut == true) AccentPill("Wide Color", AccentCyan)
                        ext?.hdrFormats?.forEach { hdr ->
                            AccentPill(hdr, AccentEmerald)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    BentoInfoPair(
                        "Density",
                        "${hw.displayDensityDpi} dpi (${ext?.dpDimensions ?: ""})".trim(),
                        "Refresh Rates",
                        ext?.supportedRefreshRatesHz?.takeIf { it.isNotEmpty() }
                            ?.joinToString(" / ") { "${it}Hz" } ?: "${hw.displayRefreshRateHz.toInt()} Hz"
                    )
                }
            }
        }

        // 3. MEMORY & STORAGE (RING GAUGES!)
        if (showMemory) {
            item {
                val ramUsed = (hw.ramTotalBytes - hw.ramAvailableBytes).coerceAtLeast(0L)
                val ramPct = if (hw.ramTotalBytes > 0L) ramUsed.toFloat() / hw.ramTotalBytes else 0f
                val stoUsed = (hw.storageTotalBytes - hw.storageAvailableBytes).coerceAtLeast(0L)
                val stoPct = if (hw.storageTotalBytes > 0L) stoUsed.toFloat() / hw.storageTotalBytes else 0f

                BentoCard(
                    title = "Memory & Storage",
                    icon = Icons.Default.SdStorage,
                    accent = AccentEmerald
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RingGaugeCard(
                            title = "RAM",
                            progress = ramPct,
                            color = AccentCyan,
                            subtitle = "${DeviceFormatters.formatBytes(ramUsed)}\nof ${DeviceFormatters.formatBytes(hw.ramTotalBytes)}",
                            modifier = Modifier.weight(1f)
                        )
                        RingGaugeCard(
                            title = "STORAGE",
                            progress = stoPct,
                            color = AccentIndigo,
                            subtitle = "${DeviceFormatters.formatBytes(stoUsed)}\nof ${DeviceFormatters.formatBytes(hw.storageTotalBytes)}",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (ext != null && ext.zramTotalBytes > 0L) {
                        Spacer(modifier = Modifier.height(14.dp))
                        val zramPct = (ext.zramUsedBytes.toFloat() / ext.zramTotalBytes).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "ZRAM / SWAP",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${DeviceFormatters.formatBytes(ext.zramUsedBytes)} / ${DeviceFormatters.formatBytes(ext.zramTotalBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = AccentEmerald
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        LinearProgressIndicator(
                            progress = { zramPct },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = AccentEmerald,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    BentoInfoPair(
                        "RAM Free",
                        DeviceFormatters.formatBytes(hw.ramAvailableBytes),
                        "Filesystem (/data)",
                        ext?.storageFilesystem ?: "Unknown"
                    )
                }
            }
        }

        // 4. BLUETOOTH (BENTO 2-COLUMN FEATURE GRID)
        if (showConnectivity && ext != null) {
            item {
                BentoCard(
                    title = "Bluetooth Capabilities",
                    icon = Icons.Default.Bluetooth,
                    accent = AccentSky
                ) {
                    Text(
                        text = "BLUETOOTH 4",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FeatureBentoGrid(ext.bt4Features)

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "BLUETOOTH 5 & LE AUDIO",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FeatureBentoGrid(ext.bt5Features)
                }
            }
        }

        // 5. AUDIO & CODECS
        if (showAudio && ext != null) {
            item {
                BentoCard(
                    title = "Audio & Codecs",
                    icon = Icons.Default.GraphicEq,
                    accent = AccentAmber
                ) {
                    FeatureBentoGrid(ext.audioFeatures)

                    if (ext.audioSampleRateHz != null || ext.audioBufferFrames != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniStatTile(
                                "SAMPLE RATE",
                                ext.audioSampleRateHz?.let { "${it / 1000.0} kHz" } ?: "N/A",
                                AccentAmber,
                                Modifier.weight(1f)
                            )
                            MiniStatTile(
                                "BUFFER",
                                ext.audioBufferFrames?.let { "$it fr" } ?: "N/A",
                                AccentSky,
                                Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    ExpandableHeader(
                        title = "Audio Codecs (${ext.codecs.audioCodecs.size})",
                        expanded = audioCodecsExpanded,
                        onToggle = { audioCodecsExpanded = !audioCodecsExpanded }
                    )
                    if (audioCodecsExpanded) {
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ext.codecs.audioCodecs.forEach { codec ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = codec,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    ExpandableHeader(
                        title = "Video Codecs (${ext.codecs.videoCodecs.size})",
                        expanded = videoCodecsExpanded,
                        onToggle = { videoCodecsExpanded = !videoCodecsExpanded }
                    )
                    if (videoCodecsExpanded) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ext.codecs.videoCodecs.forEach { line ->
                                val name = line.substringBefore(":")
                                val meta = line.substringAfter(":", "").trim()
                                val hasHw = meta.contains("HW")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (hasHw) AccentEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. OTHER HARDWARE FEATURES
        if (showOther && ext != null) {
            item {
                BentoCard(
                    title = "Sensors & Extras",
                    icon = Icons.Default.Widgets,
                    accent = AccentCyan
                ) {
                    FeatureBentoGrid(ext.otherFeatures)
                }
            }
        }
    }
}

@Composable
private fun BentoCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun MiniStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RingGaugeCard(
    title: String,
    progress: Float,
    color: Color,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val pct = (progress.coerceIn(0f, 1f) * 100f).toInt()
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.45f))
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 10.dp.toPx()
                val pad = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                drawArc(
                    color = trackColor,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = color,
                    startAngle = 135f,
                    sweepAngle = 270f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = MaterialTheme.typography.labelSmall.lineHeight
        )
    }
}

@Composable
private fun DynamicVendorBadge(
    text: String,
    bgColor: Color,
    fgColor: Color,
    italic: Boolean = false
) {
    Box(
        modifier = Modifier
            .widthIn(min = 76.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fgColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun AccentPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.13f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun BentoInfoPair(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                .padding(10.dp)
        ) {
            Text(text = leftLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = leftValue, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                .padding(10.dp)
        ) {
            Text(text = rightLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = rightValue, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun FeatureBentoGrid(flags: List<FeatureFlag>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        flags.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pair.forEach { flag ->
                    val tint = if (flag.supported) AccentEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (flag.supported) AccentEmerald.copy(alpha = 0.10f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
                            )
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (flag.supported) Icons.Default.CheckCircle else Icons.Default.Cancel,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = flag.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (flag.supported) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ExpandableHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Icon(
            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
