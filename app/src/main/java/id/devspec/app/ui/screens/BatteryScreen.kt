package id.devspec.app.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.model.BatteryInfo
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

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
    val currentHistory = remember { mutableStateListOf<Float>() }
    LaunchedEffect(bat.currentMa, bat.voltageMv, bat.level) {
        val sample = bat.currentMa ?: 0f
        currentHistory.add(sample)
        while (currentHistory.size > 36) {
            currentHistory.removeAt(0)
        }
    }

    val isAlert = bat.temperatureC >= 40f || bat.level <= 20
    val accentColor = if (isAlert) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.tertiary
    }
    val warnAmber = Color(0xFFB4690E)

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
        // 1. Status Card with Oversized %, ETA/Rate, inline telemetry & live Current graph
        item {
            BatteryStatusCard(
                bat = bat,
                accentColor = accentColor,
                estimatedFullMah = estimatedFullMah ?: designMah,
                currentHistory = currentHistory
            )
        }

        // 2. Info + Capacity & Health Segmented Bar Card
        item {
            BatteryInfoCard(
                bat = bat,
                accentColor = accentColor,
                wearColor = warnAmber,
                designMah = designMah,
                estimatedFullMah = estimatedFullMah,
                nowMah = nowMah,
                healthPercent = healthPercent
            )
        }

        // 3. System / Battery Monitor Navigation Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .then(
                        if (onOpenMonitor != null) {
                            Modifier.clickable(onClick = onOpenMonitor)
                        } else {
                            Modifier
                        }
                    ),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Battery Monitor",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Current, voltage and level graphs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open Battery Monitor",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BatteryStatusCard(
    bat: BatteryInfo,
    accentColor: Color,
    estimatedFullMah: Int?,
    currentHistory: List<Float>
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val isCharging = bat.status.equals("Charging", ignoreCase = true)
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
        val hours = targetMah / absCurrent
        val minutes = (hours * 60f).toInt()
        minutes.takeIf { it in 1..(72 * 60) }
    }

    val ratePercentPerMin = remember(bat.currentMa, estimatedFullMah, isCharging) {
        val current = bat.currentMa ?: return@remember null
        val cap = estimatedFullMah?.toFloat()?.takeIf { it > 0f } ?: return@remember null
        val signedMa = if (isCharging) abs(current) else -abs(current)
        val pctPerMin = (signedMa / cap) * 100f / 60f
        if (abs(pctPerMin) < 0.005f) null else pctPerMin
    }

    val voltageText = if (bat.voltageMv > 0) {
        String.format(Locale.US, "%.3f V", bat.voltageMv / 1000f)
    } else {
        "— V"
    }
    val powerText = bat.powerWatts?.let { watts ->
        val signed = if (isCharging) abs(watts) else -abs(watts)
        String.format(Locale.US, "%.2f W", signed)
    } ?: "— W"

    val currentText = bat.currentMa?.let { ma ->
        val signed = if (isCharging) abs(ma) else -abs(ma)
        String.format(Locale.US, "%.0f mA", signed)
    } ?: "N/A"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Status",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Hero Row: Oversized % + Discharging/ETA/Rate
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Text(
                    text = "${bat.level}%",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 56.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Light,
                    color = accentColor,
                    maxLines = 1
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = bat.status,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = accentColor
                    )
                    Text(
                        text = estimateMinutes?.let { mins ->
                            val h = mins / 60
                            val m = mins % 60
                            if (h > 0) "${h}h ${m}m" else "${m}m"
                        } ?: bat.plugged,
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isCharging) "Until full" else "Remaining",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (ratePercentPerMin != null) {
                        Text(
                            text = String.format(Locale.US, "%+.2f%%/min", ratePercentPerMin),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Inline compact telemetry strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format(Locale.US, "%.0f°C", bat.temperatureC),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium,
                    color = if (bat.temperatureC >= 40f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = voltageText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = powerText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Embedded live Current graph
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Current",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = currentText,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val padY = 6.dp.toPx()
                    val usableH = h - padY * 2

                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val y = padY + usableH * frac
                        drawLine(
                            color = gridColor.copy(alpha = 0.7f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val samples = if (currentHistory.isEmpty()) listOf(0f, 0f) else currentHistory
                    val minVal = samples.minOrNull() ?: 0f
                    val maxVal = samples.maxOrNull() ?: 0f
                    val span = (maxVal - minVal).coerceAtLeast(100f)
                    val maxPoints = 36
                    val stepX = w / (maxPoints - 1)
                    val startIdx = (maxPoints - samples.size).coerceAtLeast(0)

                    val pts = samples.mapIndexed { i, v ->
                        val norm = ((v - minVal) / span).coerceIn(0f, 1f)
                        val x = (startIdx + i) * stepX
                        val y = padY + usableH * (1f - norm)
                        Offset(x, y)
                    }

                    if (pts.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) {
                                lineTo(pts[i].x, pts[i].y)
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
                                    accentColor.copy(alpha = 0.16f),
                                    accentColor.copy(alpha = 0.0f)
                                ),
                                startY = padY,
                                endY = padY + usableH
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = accentColor,
                            style = Stroke(
                                width = 2.25.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    drawCircle(
                        color = accentColor,
                        radius = 3.dp.toPx(),
                        center = pts.last()
                    )
                }
            }
        }
    }
}

@Composable
private fun BatteryInfoCard(
    bat: BatteryInfo,
    accentColor: Color,
    wearColor: Color,
    designMah: Int?,
    estimatedFullMah: Int?,
    nowMah: Float?,
    healthPercent: Int?
) {
    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    val borderColor = MaterialTheme.colorScheme.outline

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Info",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2-column Technology & Health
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
                    label = "Health",
                    value = bat.health,
                    valueColor = if (bat.health.equals("Good", true)) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Capacity & health",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Signature segmented capacity bar (now / full capacity / design hatched wear)
            val barTotal = (designMah ?: estimatedFullMah ?: 5000).toFloat().coerceAtLeast(1f)
            val fullFrac = ((estimatedFullMah?.toFloat() ?: barTotal) / barTotal).coerceIn(0f, 1f)
            val nowFrac = if (nowMah != null) {
                (nowMah / barTotal).coerceIn(0f, fullFrac)
            } else {
                (bat.level / 100f * fullFrac).coerceIn(0f, fullFrac)
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                // Top labels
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
                        .height(36.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val radius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    val barPath = Path().apply {
                        addRoundRect(
                            androidx.compose.ui.geometry.RoundRect(
                                left = 0f,
                                top = 0f,
                                right = w,
                                bottom = h,
                                cornerRadius = radius
                            )
                        )
                    }

                    clipPath(barPath) {
                        // Base track
                        drawRect(color = trackColor, size = Size(w, h))

                        // Current stored charge (green)
                        val nowWidth = w * nowFrac
                        drawRect(color = accentColor, size = Size(nowWidth, h))

                        // Hatched degraded/wear region (between full capacity and design capacity)
                        val fullX = w * fullFrac
                        if (fullFrac < 0.995f) {
                            drawRect(
                                color = wearColor.copy(alpha = 0.25f),
                                topLeft = Offset(fullX, 0f),
                                size = Size(w - fullX, h)
                            )
                            val stripeStep = 8.dp.toPx()
                            var x = fullX - h
                            while (x < w + h) {
                                drawLine(
                                    color = wearColor.copy(alpha = 0.75f),
                                    start = Offset(x, h),
                                    end = Offset(x + h, 0f),
                                    strokeWidth = 2.dp.toPx()
                                )
                                x += stripeStep
                            }

                            // Dashed divider line at full capacity
                            drawLine(
                                color = Color.White.copy(alpha = 0.85f),
                                start = Offset(fullX, 0f),
                                end = Offset(fullX, h),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                            )
                        }
                    }

                    // Crisp outer border
                    drawRoundRect(
                        color = borderColor,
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
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2x2 Metrics Grid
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
                    label = "Capacity (estimated)",
                    value = estimatedFullMah?.let { "${numFmt.format(it)} mAh" } ?: "N/A",
                    secondary = healthPercent?.let { "$it%" },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                InfoMetric(
                    label = "Charge counter",
                    value = nowMah?.let { "${numFmt.format(it.toInt())} mAh" } ?: "N/A",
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
    secondary: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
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
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (secondary != null) {
            Text(
                text = secondary,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
