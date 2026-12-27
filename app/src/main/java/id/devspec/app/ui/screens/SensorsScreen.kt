package id.devspec.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.model.SensorLiveReading
import id.devspec.app.ui.components.AccentPill
import id.devspec.app.ui.components.BentoCard
import id.devspec.app.ui.components.DevSpecPalette
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

@Composable
fun SensorsScreen(viewModel: DeviceViewModel) {
    val sensors by viewModel.sensors.collectAsStateWithLifecycle()
    val history by viewModel.sensorHistory.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedSensorType.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val latest = history.lastOrNull()
            BentoCard(
                title = latest?.sensorName ?: "Live Sensor Graph",
                icon = Icons.Default.Sensors,
                accent = DevSpecPalette.Emerald,
                trailing = if (latest != null) "LIVE" else "SELECT"
            ) {
                SensorWaveformChart(
                    readings = history,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.7f))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                        .padding(10.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                val axisColors = listOf(DevSpecPalette.Cyan, DevSpecPalette.Emerald, DevSpecPalette.Indigo)
                val labels = listOf("X", "Y", "Z")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    latest?.values?.take(3)?.forEachIndexed { idx, v ->
                        AccentPill(
                            text = "${labels.getOrElse(idx) { "V$idx" }}: ${String.format(Locale.US, "%.2f", v)}",
                            color = axisColors[idx % axisColors.size]
                        )
                    } ?: Text(
                        text = "Tap any sensor below to stream real-time telemetry.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(sensors, key = { "${it.type}-${it.name}" }) { sensor ->
            val isSelected = sensor.type == selectedType
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) DevSpecPalette.Cyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { viewModel.selectSensor(sensor.type) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) {
                        DevSpecPalette.Cyan.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sensor.typeName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) DevSpecPalette.Cyan else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${sensor.name} • ${sensor.vendor}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AccentPill(
                        text = String.format(Locale.US, "%.2f mA", sensor.powerMa),
                        color = if (isSelected) DevSpecPalette.Emerald else DevSpecPalette.Sky
                    )
                }
            }
        }
    }
}

@Composable
private fun SensorWaveformChart(
    readings: List<SensorLiveReading>,
    modifier: Modifier = Modifier
) {
    val axisColors = listOf(DevSpecPalette.Cyan, DevSpecPalette.Emerald, DevSpecPalette.Indigo)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        drawLine(gridColor, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1f)
        drawLine(gridColor, Offset(0f, size.height * 0.25f), Offset(size.width, size.height * 0.25f), strokeWidth = 0.7f)
        drawLine(gridColor, Offset(0f, size.height * 0.75f), Offset(size.width, size.height * 0.75f), strokeWidth = 0.7f)

        if (readings.size < 2) return@Canvas
        val channelCount = readings.maxOfOrNull { it.values.size }?.coerceAtMost(3) ?: 1
        val allValues = readings.flatMap { it.values.take(channelCount) }
        val minVal = allValues.minOrNull() ?: -1f
        val maxVal = allValues.maxOrNull() ?: 1f
        val range = (maxVal - minVal).coerceAtLeast(1f)
        val stepX = size.width / (readings.size - 1).coerceAtLeast(1)

        for (c in 0 until channelCount) {
            val path = Path()
            readings.forEachIndexed { i, reading ->
                val value = reading.values.getOrNull(c) ?: 0f
                val x = i * stepX
                val y = size.height - ((value - minVal) / range * size.height)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = axisColors[c % axisColors.size],
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )
        }
    }
}
