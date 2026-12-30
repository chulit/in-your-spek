package id.yourspec.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.yourspec.app.data.model.BatteryInfo
import id.yourspec.app.ui.components.StateTag
import id.yourspec.app.ui.viewmodel.DeviceViewModel
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun BatteryScreen(
    viewModel: DeviceViewModel,
    onOpenMonitor: (() -> Unit)? = null
) {
    val info by viewModel.battery.collectAsStateWithLifecycle()

    if (info == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(strokeWidth = 2.5.dp)
        }
        return
    }

    val bat = info!!
    val isCharging = bat.status.equals("Charging", ignoreCase = true)

    // Store true signed current readings so charge/discharge transitions stay accurate
    val currentHistory = remember { mutableStateListOf<Float>() }
    LaunchedEffect(bat.currentMa, bat.status, bat.voltageMv, bat.level) {
        val raw = bat.currentMa ?: return@LaunchedEffect
        val signed = if (isCharging) abs(raw) else -abs(raw)
        currentHistory.add(signed)
        while (currentHistory.size > 36) {
            currentHistory.removeAt(0)
        }
    }

    // Match the app's active accent (supports Dynamic Color too); reserve error only for real alerts
    val isAlert = bat.temperatureC >= 40f || bat.level <= 15
    val accent = if (isAlert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val onAccent = if (isAlert) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
    val accentContainer = if (isAlert) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    }
    val onAccentContainer = if (isAlert) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    val designMah = bat.capacityEstimateMah
    val nowMah = bat.chargeCounterMah
    val estimatedFullMah = remember(nowMah, bat.level, designMah) {
        when {
            nowMah != null && bat.level in 5..100 -> {
                val est = (nowMah / (bat.level / 100f)).toInt()
                if (designMah != null) {
                    est.coerceIn((designMah * 0.4f).toInt(), designMah)
                } else {
                    est.takeIf { it > 500 }
                }
            }
            else -> designMah
        }
    }
    val healthPercent = remember(estimatedFullMah, designMah) {
        if (estimatedFullMah != null && designMah != null && designMah > 0) {
            ((estimatedFullMah.toFloat() / designMah.toFloat()) * 100f).toInt().coerceIn(0, 100)
        } else {
            null
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Animated Liquid Cell Hero Card
        item {
            BatteryHeroCard(
                bat = bat,
                isCharging = isCharging,
                accent = accent,
                onAccent = onAccent,
                accentContainer = accentContainer,
                onAccentContainer = onAccentContainer,
                estimatedFullMah = estimatedFullMah ?: designMah
            )
        }

        // 2. Smooth Live Current Sparkline Card with Min / Avg / Max summary
        item {
            BatteryCurrentGraphCard(
                bat = bat,
                isCharging = isCharging,
                accent = accent,
                history = currentHistory
            )
        }

        // 3. Capacity & Health Blueprint Card (accent-matched hatched wear bar)
        item {
            BatteryCapacityCard(
                bat = bat,
                accent = accent,
                accentContainer = accentContainer,
                onAccentContainer = onAccentContainer,
                designMah = designMah,
                estimatedFullMah = estimatedFullMah,
                nowMah = nowMah,
                healthPercent = healthPercent
            )
        }

        // 4. Battery Monitor Navigation Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .then(
                        if (onOpenMonitor != null) {
                            Modifier.clickable(
                                role = Role.Button,
                                onClickLabel = "Open Battery Monitor",
                                onClick = onOpenMonitor
                            )
                        } else {
                            Modifier
                        }
                    ),
                shape = RoundedCornerShape(20.dp),
                color = accentContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                            contentDescription = null,
                            tint = onAccentContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Battery Monitor",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = onAccentContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Current, voltage and level history",
                            style = MaterialTheme.typography.bodySmall,
                            color = onAccentContainer.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = onAccentContainer.copy(alpha = 0.8f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BatteryHeroCard(
    bat: BatteryInfo,
    isCharging: Boolean,
    accent: Color,
    onAccent: Color,
    accentContainer: Color,
    onAccentContainer: Color,
    estimatedFullMah: Int?
) {
    val isFull = bat.status.equals("Full", ignoreCase = true)
    val absCurrent = bat.currentMa?.let { abs(it) } ?: 0f

    val estimateMinutes = remember(bat.chargeCounterMah, estimatedFullMah, absCurrent, isCharging) {
        if (absCurrent < 10f) return@remember null
        val targetMah = if (isCharging) {
            val full = estimatedFullMah?.toFloat() ?: return@remember null
            val now = bat.chargeCounterMah ?: return@remember null
            (full - now).coerceAtLeast(0f)
        } else {
            bat.chargeCounterMah ?: return@remember null
        }
        val minutes = ((targetMah / absCurrent) * 60f).toInt()
        minutes.takeIf { it in 1..(72 * 60) }
    }

    val ratePercentPerMin = remember(bat.currentMa, estimatedFullMah, isCharging) {
        val current = bat.currentMa ?: return@remember null
        val cap = estimatedFullMah?.toFloat()?.takeIf { it > 0f } ?: return@remember null
        val signedMa = if (isCharging) abs(current) else -abs(current)
        val pctPerMin = (signedMa / cap) * 100f / 60f
        if (abs(pctPerMin) < 0.005f) null else pctPerMin
    }

    val statusSubtitle = when {
        isFull -> "Fully charged"
        estimateMinutes != null -> {
            val h = estimateMinutes / 60
            val m = estimateMinutes % 60
            val timeStr = if (h > 0) "${h}h ${m}m" else "${m}m"
            if (isCharging) "$timeStr until full" else "$timeStr remaining"
        }
        else -> bat.plugged
    }

    val voltageText = if (bat.voltageMv > 0) {
        String.format(Locale.US, "%.2f V", bat.voltageMv / 1000f)
    } else {
        "—"
    }
    val powerText = bat.powerWatts?.let { watts ->
        val signed = if (isCharging) abs(watts) else -abs(watts)
        String.format(Locale.US, "%.2f W", signed)
    } ?: "—"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Battery status",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StateTag(
                    text = bat.status,
                    containerColor = accentContainer,
                    contentColor = onAccentContainer
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Animated Liquid Battery Capsule + Oversized Readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                LiquidBatteryCell(
                    level = bat.level,
                    status = bat.status,
                    isCharging = isCharging,
                    accent = accent,
                    onAccent = onAccent
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${bat.level}%",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 52.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1
                    )
                    Text(
                        text = statusSubtitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ratePercentPerMin?.let {
                            String.format(Locale.US, "%+.2f%%/min · %s", it, bat.plugged)
                        } ?: "${bat.technology} · Health ${bat.health}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3-up Telemetry Mini-Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryChip(
                    icon = Icons.Rounded.DeviceThermostat,
                    label = "Temp",
                    value = String.format(Locale.US, "%.1f°C", bat.temperatureC),
                    accent = accent,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    icon = Icons.Rounded.Bolt,
                    label = "Voltage",
                    value = voltageText,
                    accent = accent,
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    icon = Icons.Rounded.Speed,
                    label = "Power",
                    value = powerText,
                    accent = accent,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LiquidBatteryCell(
    level: Int,
    status: String,
    isCharging: Boolean,
    accent: Color,
    onAccent: Color
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val outlineColor = accent.copy(alpha = 0.45f)

    val animatedLevel by animateFloatAsState(
        targetValue = (level / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "liquid_level"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "battery_wave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isCharging) 1600 else 3200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val waveAmpDp by animateFloatAsState(
        targetValue = if (level in 3..97) {
            if (isCharging) 2.5f else 1.25f
        } else 0f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "wave_amp"
    )

    Box(
        modifier = Modifier
            .width(68.dp)
            .height(104.dp)
            .semantics {
                contentDescription = "Battery level $level percent, $status"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val capW = 24.dp.toPx()
            val capH = 7.dp.toPx()
            val bodyTop = capH + 3.dp.toPx()
            val bodyH = h - bodyTop
            val corner = CornerRadius(16.dp.toPx(), 16.dp.toPx())
            val waveAmpPx = waveAmpDp.dp.toPx()

            // Battery terminal nub at top
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset((w - capW) / 2f, 0f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            // Inner cell shape
            val innerPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = 2.dp.toPx(),
                        top = bodyTop + 2.dp.toPx(),
                        right = w - 2.dp.toPx(),
                        bottom = h - 2.dp.toPx(),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    )
                )
            }

            clipPath(innerPath) {
                drawRect(
                    color = trackColor,
                    topLeft = Offset(0f, bodyTop),
                    size = Size(w, bodyH)
                )

                val fillTopY = bodyTop + bodyH * (1f - animatedLevel)

                // Back secondary wave for liquid depth
                val backWave = Path().apply {
                    moveTo(0f, h)
                    var x = 0f
                    while (x <= w) {
                        val y = fillTopY + sin((x / w) * 2f * PI.toFloat() + wavePhase + 1.4f) * waveAmpPx
                        lineTo(x, y)
                        x += 4f
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(path = backWave, color = accent.copy(alpha = 0.35f))

                // Front primary wave with gentle vertical tonal gradient
                val frontWave = Path().apply {
                    moveTo(0f, h)
                    var x = 0f
                    while (x <= w) {
                        val y = fillTopY + sin((x / w) * 2f * PI.toFloat() + wavePhase) * waveAmpPx
                        lineTo(x, y)
                        x += 4f
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = frontWave,
                    brush = Brush.verticalGradient(
                        colors = listOf(accent, accent.copy(alpha = 0.78f)),
                        startY = fillTopY,
                        endY = h
                    )
                )
            }

            // Crisp outer frame
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(1.dp.toPx(), bodyTop + 1.dp.toPx()),
                size = Size(w - 2.dp.toPx(), bodyH - 2.dp.toPx()),
                cornerRadius = corner,
                style = Stroke(width = 1.75.dp.toPx())
            )
        }

        if (isCharging) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = if (level >= 48) onAccent else accent,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .size(28.dp)
            )
        }
    }
}

@Composable
private fun TelemetryChip(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BatteryCurrentGraphCard(
    bat: BatteryInfo,
    isCharging: Boolean,
    accent: Color,
    history: List<Float>
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val hasData = history.isNotEmpty()
    val currentVal = history.lastOrNull()
    val minVal = history.minOrNull()
    val maxVal = history.maxOrNull()
    val avgVal = if (hasData) history.average().toFloat() else null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = "Live current",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (currentVal != null) {
                            String.format(Locale.US, "%+.0f mA", currentVal)
                        } else if (bat.currentMa == null) {
                            "N/A"
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                }
                Text(
                    text = if (isCharging) "Input" else "Drain",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .semantics {
                        contentDescription = if (currentVal != null) {
                            "Live battery current graph, latest ${String.format(Locale.US, "%.0f", currentVal)} milliamps"
                        } else {
                            "Live battery current unavailable"
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val padY = 8.dp.toPx()
                val usableH = h - padY * 2

                // Subtle dashed guide lines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = padY + usableH * frac
                    drawLine(
                        color = gridColor.copy(alpha = 0.7f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                }

                if (!hasData) return@Canvas

                val samples = if (history.size < 2) listOf(history.first(), history.first()) else history
                val lo = samples.minOrNull() ?: 0f
                val hi = samples.maxOrNull() ?: 0f
                val span = (hi - lo).coerceAtLeast(100f)
                val maxPoints = 36
                val stepX = w / (maxPoints - 1)
                val startIdx = (maxPoints - samples.size).coerceAtLeast(0)

                val pts = samples.mapIndexed { i, v ->
                    val norm = ((v - lo) / span).coerceIn(0f, 1f)
                    val x = (startIdx + i) * stepX
                    val y = padY + usableH * (1f - norm)
                    Offset(x, y)
                }

                val linePath = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 1 until pts.size) {
                        val prev = pts[i - 1]
                        val curr = pts[i]
                        val cx = (prev.x + curr.x) / 2f
                        cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(pts.last().x, padY + usableH)
                    lineTo(pts.first().x, padY + usableH)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.22f),
                            accent.copy(alpha = 0.0f)
                        ),
                        startY = padY,
                        endY = padY + usableH
                    )
                )
                drawPath(
                    path = linePath,
                    color = accent,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                val latest = pts.last()
                drawCircle(
                    color = accent.copy(alpha = 0.22f),
                    radius = 7.dp.toPx(),
                    center = latest
                )
                drawCircle(
                    color = accent,
                    radius = 3.5.dp.toPx(),
                    center = latest
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniStat(
                    label = "Min",
                    value = minVal?.let { String.format(Locale.US, "%.0f mA", it) } ?: "—"
                )
                MiniStat(
                    label = "Avg",
                    value = avgVal?.let { String.format(Locale.US, "%.0f mA", it) } ?: "—",
                    alignment = Alignment.CenterHorizontally
                )
                MiniStat(
                    label = "Max",
                    value = maxVal?.let { String.format(Locale.US, "%.0f mA", it) } ?: "—",
                    alignment = Alignment.End
                )
            }
        }
    }
}

@Composable
private fun MiniStat(
    label: String,
    value: String,
    alignment: Alignment.Horizontal = Alignment.Start
) {
    Column(horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun BatteryCapacityCard(
    bat: BatteryInfo,
    accent: Color,
    accentContainer: Color,
    onAccentContainer: Color,
    designMah: Int?,
    estimatedFullMah: Int?,
    nowMah: Float?,
    healthPercent: Int?
) {
    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val borderColor = MaterialTheme.colorScheme.outline

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Capacity & health",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (healthPercent != null) {
                    StateTag(
                        text = "$healthPercent% health",
                        containerColor = accentContainer,
                        contentColor = onAccentContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Accent-matched segmented capacity blueprint bar
            val barTotal = (designMah ?: estimatedFullMah ?: 5000).toFloat().coerceAtLeast(1f)
            val fullFrac = ((estimatedFullMah?.toFloat() ?: barTotal) / barTotal).coerceIn(0f, 1f)
            val nowFrac = if (nowMah != null) {
                (nowMah / barTotal).coerceIn(0f, fullFrac)
            } else {
                (bat.level / 100f * fullFrac).coerceIn(0f, fullFrac)
            }

            val animatedNow by animateFloatAsState(
                targetValue = nowFrac,
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "cap_now"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = nowMah?.let { "${numFmt.format(it.toInt())} mAh now" } ?: "${bat.level}% now",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (estimatedFullMah != null) {
                    Text(
                        text = "${numFmt.format(estimatedFullMah)} mAh full",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            ) {
                val w = size.width
                val h = size.height
                val radius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                val barPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = 0f,
                            top = 0f,
                            right = w,
                            bottom = h,
                            cornerRadius = radius
                        )
                    )
                }

                clipPath(barPath) {
                    drawRect(color = trackColor, size = Size(w, h))

                    // Current stored charge (accent)
                    val nowW = w * animatedNow
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(accent.copy(alpha = 0.85f), accent),
                            startX = 0f,
                            endX = nowW.coerceAtLeast(1f)
                        ),
                        size = Size(nowW, h)
                    )

                    // Wear zone (diagonal accent-tinted hatch)
                    val fullX = w * fullFrac
                    if (fullFrac < 0.995f) {
                        drawRect(
                            color = accent.copy(alpha = 0.08f),
                            topLeft = Offset(fullX, 0f),
                            size = Size(w - fullX, h)
                        )
                        val stripeStep = 8.dp.toPx()
                        var x = fullX - h
                        while (x < w + h) {
                            drawLine(
                                color = accent.copy(alpha = 0.42f),
                                start = Offset(x, h),
                                end = Offset(x + h, 0f),
                                strokeWidth = 1.75.dp.toPx()
                            )
                            x += stripeStep
                        }

                        drawLine(
                            color = accent.copy(alpha = 0.85f),
                            start = Offset(fullX, 0f),
                            end = Offset(fullX, h),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                        )
                    }
                }

                drawRoundRect(
                    color = borderColor.copy(alpha = 0.6f),
                    cornerRadius = radius,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            if (designMah != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "${numFmt.format(designMah)} mAh design",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                InfoMetric(
                    label = "Design capacity",
                    value = designMah?.let { "${numFmt.format(it)} mAh" } ?: "N/A",
                    modifier = Modifier.weight(1f)
                )
                InfoMetric(
                    label = "Estimated full",
                    value = estimatedFullMah?.let { "${numFmt.format(it)} mAh" } ?: "N/A",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                InfoMetric(
                    label = "Technology",
                    value = bat.technology,
                    modifier = Modifier.weight(1f)
                )
                InfoMetric(
                    label = "Charge cycles",
                    value = bat.cycleCount?.toString() ?: "Restricted",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun InfoMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
