package id.devspec.app.ui.screens

import android.content.Intent
import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.model.SubtestResult
import id.devspec.app.data.model.SuiteCategory
import id.devspec.app.data.model.SuiteLiveState
import id.devspec.app.data.model.SuiteRunResult
import id.devspec.app.data.model.ThermalSnapshot
import id.devspec.app.data.util.BenchmarkRankings
import id.devspec.app.data.util.BrandInfo
import id.devspec.app.data.util.DeviceNameResolver
import id.devspec.app.ui.components.DataRow
import id.devspec.app.ui.components.SectionHeader
import id.devspec.app.ui.components.StateTag
import id.devspec.app.ui.components.TonalGroup
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BenchmarksScreen(viewModel: DeviceViewModel) {
    val live by viewModel.suiteLiveState.collectAsStateWithLifecycle()
    val result by viewModel.suiteResult.collectAsStateWithLifecycle()
    val hardware by viewModel.hardware.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val brandStyle = remember {
        val marketModel = DeviceNameResolver.resolveMarketName(context)
        BrandInfo.resolve(Build.BRAND, Build.MANUFACTURER, marketModel)
    }
    val socName = hardware?.socName ?: Build.HARDWARE

    val expandedCategories = remember {
        mutableStateMapOf(
            SuiteCategory.CPU to true,
            SuiteCategory.MEMORY to false,
            SuiteCategory.DISK to false,
            SuiteCategory.GPU to false
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when {
            live.isRunning -> {
                item(key = "live_cockpit") {
                    LiveRunCockpitCard(
                        live = live,
                        onCancel = { viewModel.cancelSuiteBenchmark() }
                    )
                }
                item(key = "live_thermal") {
                    ThermalTelemetryCard(thermal = live.thermal)
                }
                if (live.completedSubtests.isNotEmpty()) {
                    item(key = "live_results_header") {
                        SectionHeader(
                            title = "Results so far",
                            trailing = "${live.completedSubtests.size} / ${live.totalCount}"
                        )
                    }
                    item(key = "live_results_card") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                live.completedSubtests.asReversed().forEachIndexed { idx, sub ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant
                                        )
                                    }
                                    SubtestRow(sub = sub, accent = categoryAccent(sub.category))
                                }
                            }
                        }
                    }
                }
            }

            result != null -> {
                val r = result!!
                item(key = "result_hero") {
                    ResultCockpitHeroCard(
                        result = r,
                        badgeText = brandStyle.badgeText,
                        badgeBg = Color(brandStyle.badgeBgColor),
                        badgeFg = Color(brandStyle.badgeTextColor),
                        deviceTitle = brandStyle.displayTitle,
                        socName = socName,
                        onRunAgain = { viewModel.startSuiteBenchmark(context) },
                        onShare = {
                            val summary = buildString {
                                appendLine("DevSpec Benchmark — ${brandStyle.displayTitle}")
                                appendLine("SoC: $socName")
                                appendLine("Overall: %,d".format(Locale.US, r.overallScore))
                                appendLine("CPU: %,d | Memory: %,d | Disk: %,d | GPU: %,d".format(
                                    Locale.US, r.cpuScore, r.memoryScore, r.diskScore, r.gpuScore
                                ))
                                appendLine("Thermal: ${r.thermalVerdict} | Stability: ±${String.format(Locale.US, "%.1f", r.stabilityPercent)}%")
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share benchmark result"))
                        }
                    )
                }

                item(key = "result_conditions") {
                    RunConditionsCard(result = r)
                }

                items(SuiteCategory.entries, key = { "cat_${it.name}" }) { cat ->
                    val subs = r.subtests.filter { it.category == cat }
                    if (subs.isNotEmpty()) {
                        val score = when (cat) {
                            SuiteCategory.CPU -> r.cpuScore
                            SuiteCategory.MEMORY -> r.memoryScore
                            SuiteCategory.DISK -> r.diskScore
                            SuiteCategory.GPU -> r.gpuScore
                        }
                        val subtitle = when (cat) {
                            SuiteCategory.CPU -> "General %,d · Crypto %,d".format(Locale.US, r.cpuGeneralScore, r.cpuCryptoScore)
                            SuiteCategory.GPU -> "Graphics %,d · Compute %,d".format(Locale.US, r.gpuGraphicsScore, r.gpuComputeScore)
                            SuiteCategory.MEMORY -> "${subs.size} subtests · Bandwidth & latency"
                            SuiteCategory.DISK -> "${subs.size} subtests · Seq & random I/O"
                        }
                        ExpandableCategoryCard(
                            category = cat,
                            score = score,
                            subtitle = subtitle,
                            subtests = subs,
                            expanded = expandedCategories[cat] == true,
                            onToggle = { expandedCategories[cat] = !(expandedCategories[cat] ?: false) }
                        )
                    }
                }
            }

            else -> {
                item(key = "idle_hero") {
                    IdleLaunchHeroCard(
                        badgeText = brandStyle.badgeText,
                        badgeBg = Color(brandStyle.badgeBgColor),
                        badgeFg = Color(brandStyle.badgeTextColor),
                        deviceTitle = brandStyle.displayTitle,
                        socName = socName,
                        error = live.error,
                        onStart = { viewModel.startSuiteBenchmark(context) }
                    )
                }

                item(key = "reference_tiers") {
                    SectionHeader(title = "Reference tiers", trailing = "Offline")
                    TonalGroup {
                        BenchmarkRankings.referenceTiers.forEachIndexed { idx, tier ->
                            DataRow(
                                label = tier.label,
                                value = "CPU ${tier.cpuMultiRef} · GPU ${tier.gpuRef}",
                                showDivider = idx < BenchmarkRankings.referenceTiers.lastIndex
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun IdleLaunchHeroCard(
    badgeText: String,
    badgeBg: Color,
    badgeFg: Color,
    deviceTitle: String,
    socName: String,
    error: String?,
    onStart: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeBg)
                        .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeFg
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = deviceTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = socName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "26-subtest multi-stage benchmark with 3 iterations per kernel, live thermal headroom, and sparkline stability tracking.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SuitePill("CPU", "11", categoryAccent(SuiteCategory.CPU), Modifier.weight(1f))
                SuitePill("RAM", "8", categoryAccent(SuiteCategory.MEMORY), Modifier.weight(1f))
                SuitePill("Disk", "4", categoryAccent(SuiteCategory.DISK), Modifier.weight(1f))
                SuitePill("GPU", "3", categoryAccent(SuiteCategory.GPU), Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onStart,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Run full benchmark",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (!error.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun SuitePill(label: String, count: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.12f))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = count,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LiveRunCockpitCard(
    live: SuiteLiveState,
    onCancel: () -> Unit
) {
    val overallProgress = (live.completedCount.toFloat() / live.totalCount.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = overallProgress * 240f,
        animationSpec = tween(durationMillis = 380),
        label = "benchArc"
    )
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Running benchmark…",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Distinct 240° Telemetry Arc Gauge
            Box(modifier = Modifier.size(188.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 12.dp.toPx()
                    val inset = strokeW / 2f + 4.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    drawArc(
                        color = track,
                        startAngle = 150f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accent,
                        startAngle = 150f,
                        sweepAngle = animatedSweep.coerceAtLeast(4f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (live.liveScore > 0) String.format(Locale.US, "%,d", live.liveScore) else "—",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFeatureSettings = "tnum",
                            fontSize = 40.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "LIVE SCORE",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.2.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = buildString {
                    live.currentCategory?.let { append("${it.label} · ") }
                    append(live.currentSubtestName)
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${live.completedCount} / ${live.totalCount} subtests",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 4-stage segmented progress strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SuiteCategory.entries.forEach { cat ->
                    val frac = live.categoryProgress[cat] ?: 0f
                    val color = categoryAccent(cat)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cat.label.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (live.currentCategory == cat) FontWeight.Bold else FontWeight.Medium,
                            color = if (live.currentCategory == cat) color else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { frac.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = color,
                            trackColor = track
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text("Cancel")
            }
        }
    }
}

@Composable
private fun ThermalTelemetryCard(thermal: ThermalSnapshot) {
    val isWarn = thermal.statusLabel == "WARM" || thermal.statusLabel == "MODERATE"
    val isHot = thermal.statusLabel == "THROTTLING"
    val badgeBg = when {
        isHot -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
        isWarn -> Color(0xFFD97706).copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    }
    val badgeFg = when {
        isHot -> MaterialTheme.colorScheme.error
        isWarn -> Color(0xFFD97706)
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Thermostat,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Thermals",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    thermal.batteryTempC?.let { temp ->
                        Text(
                            text = String.format(Locale.US, "%.1f°C", temp),
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StateTag(text = thermal.statusLabel, containerColor = badgeBg, contentColor = badgeFg)
                }
            }
            thermal.headroom?.let { hr ->
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Thermal headroom",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f", hr),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (hr / 1.2f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = badgeFg,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ResultCockpitHeroCard(
    result: SuiteRunResult,
    badgeText: String,
    badgeBg: Color,
    badgeFg: Color,
    deviceTitle: String,
    socName: String,
    onRunAgain: () -> Unit,
    onShare: () -> Unit
) {
    val dateStr = remember(result.timestampMs) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(result.timestampMs))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(badgeBg)
                        .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(9.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeFg
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = deviceTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$socName · $dateStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "OVERALL SCORE",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = String.format(Locale.US, "%,d", result.overallScore),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontSize = 46.sp
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 4-category proportional mini cards
            val maxCat = listOf(result.cpuScore, result.memoryScore, result.diskScore, result.gpuScore)
                .maxOrNull()?.coerceAtLeast(1) ?: 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryScoreTile("CPU", result.cpuScore, maxCat, categoryAccent(SuiteCategory.CPU), Modifier.weight(1f))
                CategoryScoreTile("MEM", result.memoryScore, maxCat, categoryAccent(SuiteCategory.MEMORY), Modifier.weight(1f))
                CategoryScoreTile("DISK", result.diskScore, maxCat, categoryAccent(SuiteCategory.DISK), Modifier.weight(1f))
                CategoryScoreTile("GPU", result.gpuScore, maxCat, categoryAccent(SuiteCategory.GPU), Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRunAgain,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Run again")
                }
                Button(
                    onClick = onShare,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }
    }
}

@Composable
private fun CategoryScoreTile(
    label: String,
    score: Int,
    maxScore: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val frac = (score.toFloat() / maxScore).coerceIn(0.08f, 1f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 8.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = String.format(Locale.US, "%,d", score),
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent.copy(alpha = 0.18f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
        }
    }
}

@Composable
private fun RunConditionsCard(result: SuiteRunResult) {
    val durationSec = (result.durationMs / 1000).toInt()
    val durationStr = if (durationSec >= 60) "${durationSec / 60}m ${durationSec % 60}s" else "${durationSec}s"
    val tempStr = if (result.startTempC != null && result.endTempC != null) {
        String.format(Locale.US, "%.0f°C → %.0f°C", result.startTempC, result.endTempC)
    } else "N/A"
    val isSustained = result.thermalVerdict == "SUSTAINED"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Run conditions & thermals",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StateTag(
                    text = result.thermalVerdict,
                    containerColor = if (isSustained) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    } else {
                        Color(0xFFD97706).copy(alpha = 0.16f)
                    },
                    contentColor = if (isSustained) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        Color(0xFFD97706)
                    }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))
            DataRow("Duration", durationStr)
            DataRow("Score stability", String.format(Locale.US, "±%.1f%%", result.stabilityPercent))
            DataRow("Battery temp", tempStr)
            DataRow("Test settings", "${result.iterations} iterations · ${result.subtests.size} subtests", showDivider = false)
        }
    }
}

@Composable
private fun ExpandableCategoryCard(
    category: SuiteCategory,
    score: Int,
    subtitle: String,
    subtests: List<SubtestResult>,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val accent = categoryAccent(category)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = String.format(Locale.US, "%,d", score),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (expanded) {
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    subtests.forEach { sub ->
                        SubtestRow(sub = sub, accent = accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun SubtestRow(sub: SubtestResult, accent: Color) {
    val barFrac = (sub.score.toFloat() / (sub.referenceScore * 1.6f)).coerceIn(0.06f, 1f)
    val track = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = sub.name,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = sub.rawValueLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                ) {
                    val r = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    drawRoundRect(color = track, cornerRadius = r)
                    drawRoundRect(
                        color = accent,
                        size = Size(size.width * barFrac, size.height),
                        cornerRadius = r
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(62.dp)) {
                Text(
                    text = String.format(Locale.US, "%,d", sub.score),
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IterationSparkline(
                    samples = sub.samples,
                    color = accent,
                    modifier = Modifier
                        .width(56.dp)
                        .height(16.dp)
                )
            }
        }
    }
}

@Composable
private fun IterationSparkline(
    samples: List<Float>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (samples.size < 2) {
            drawLine(
                color = color,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            return@Canvas
        }
        val min = samples.minOrNull() ?: 0f
        val max = samples.maxOrNull() ?: 1f
        val span = (max - min).coerceAtLeast(max * 0.05f).coerceAtLeast(0.001f)
        val path = Path()
        samples.forEachIndexed { idx, v ->
            val x = (idx.toFloat() / (samples.size - 1)) * size.width
            val norm = ((v - min) / span).coerceIn(0f, 1f)
            val y = size.height - (norm * (size.height - 4.dp.toPx()) + 2.dp.toPx())
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun categoryAccent(cat: SuiteCategory): Color = when (cat) {
    SuiteCategory.CPU -> Color(0xFF3B82F6)
    SuiteCategory.MEMORY -> Color(0xFF14B8A6)
    SuiteCategory.DISK -> Color(0xFFF59E0B)
    SuiteCategory.GPU -> Color(0xFFA855F7)
}
