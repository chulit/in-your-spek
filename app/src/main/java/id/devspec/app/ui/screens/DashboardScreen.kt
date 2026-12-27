package id.devspec.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.data.util.DeviceReportBuilder
import id.devspec.app.ui.components.MetricBar
import id.devspec.app.ui.components.SectionCard
import id.devspec.app.ui.components.SpecRow
import id.devspec.app.ui.theme.DevSpecSecondary
import id.devspec.app.ui.theme.DevSpecTertiary
import id.devspec.app.ui.theme.DevSpecWarning
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

@Composable
fun DashboardScreen(viewModel: DeviceViewModel) {
    val snapshot by viewModel.dashboard.collectAsStateWithLifecycle()
    val hw by viewModel.hardware.collectAsStateWithLifecycle()
    val sys by viewModel.system.collectAsStateWithLifecycle()
    val bat by viewModel.battery.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (snapshot == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val data = snapshot!!
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = data.deviceName, trailing = "LIVE") {
                SpecRow("SoC / Platform", data.socName)
                SpecRow("Operating System", data.androidVersion, showDivider = false)
            }
        }

        item {
            SectionCard(title = "CPU Status", trailing = "${data.cpuCores.size} Cores") {
                data.cpuCores.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { core ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "Core ${core.index}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = DeviceFormatters.formatMhz(core.currentMhz),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item {
            val ramPct = if (data.ramTotalBytes > 0) data.ramUsedBytes.toFloat() / data.ramTotalBytes else 0f
            val storagePct = if (data.storageTotalBytes > 0) data.storageUsedBytes.toFloat() / data.storageTotalBytes else 0f
            SectionCard(title = "Memory & Storage") {
                MetricBar(
                    label = "RAM Used",
                    valueText = "${DeviceFormatters.formatBytes(data.ramUsedBytes)} / ${DeviceFormatters.formatBytes(data.ramTotalBytes)}",
                    progress = ramPct,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))
                MetricBar(
                    label = "Internal Storage",
                    valueText = "${DeviceFormatters.formatBytes(data.storageUsedBytes)} / ${DeviceFormatters.formatBytes(data.storageTotalBytes)}",
                    progress = storagePct,
                    color = DevSpecSecondary
                )
            }
        }

        item {
            SectionCard(title = "Battery & Power", trailing = "${data.batteryLevel}%") {
                MetricBar(
                    label = data.batteryStatus,
                    valueText = String.format(Locale.US, "%.1f °C", data.batteryTempC),
                    progress = data.batteryLevel / 100f,
                    color = if (data.batteryTempC >= 40f) DevSpecWarning else DevSpecTertiary
                )
                Spacer(modifier = Modifier.height(8.dp))
                val powerText = data.batteryPowerWatts?.let { String.format(Locale.US, "%.2f W", it) } ?: "N/A"
                SpecRow("Power Draw", powerText, showDivider = false)
            }
        }

        item {
            SectionCard(title = "Uptime & Sleep") {
                SpecRow("Uptime (Awake)", DeviceFormatters.formatDuration(data.uptimeMs))
                SpecRow(
                    "Deep Sleep",
                    "${DeviceFormatters.formatDuration(data.deepSleepMs)} (${String.format(Locale.US, "%.1f%%", data.deepSleepPercent)})",
                    showDivider = false
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val report = DeviceReportBuilder.buildTextReport(hw, sys, bat)
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "DevSpec Report - ${data.deviceName}")
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Device Report"))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Share Text")
                }
                OutlinedButton(
                    onClick = {
                        val json = DeviceReportBuilder.buildJsonReport(hw, sys, bat)
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "DevSpec Report JSON - ${data.deviceName}")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share JSON Report"))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Share JSON")
                }
            }
        }
    }
}
