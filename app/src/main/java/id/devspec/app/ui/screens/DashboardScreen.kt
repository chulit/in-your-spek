package id.devspec.app.ui.screens

import android.content.Intent
import android.os.Build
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.util.BrandInfo
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.data.util.DeviceNameResolver
import id.devspec.app.data.util.DeviceReportBuilder
import id.devspec.app.data.util.SocDatabase
import id.devspec.app.ui.components.DataRow
import id.devspec.app.ui.components.SectionHeader
import id.devspec.app.ui.components.TonalGroup
import id.devspec.app.ui.components.UsageMeter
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
    val brandStyle = remember(context) {
        val marketModel = DeviceNameResolver.resolveMarketName(context)
        BrandInfo.resolve(
            brand = Build.BRAND.orEmpty(),
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = marketModel
        )
    }
    val socCommercialName = remember(data.socName, hw?.hardwareBoard) {
        SocDatabase.lookup(data.socName, hw?.hardwareBoard)
            ?.let { "${it.manufacturer} ${it.commercialName}" }
            ?: data.socName
    }
    val androidCodename = remember { BrandInfo.androidCodename(Build.VERSION.SDK_INT) }
    val ramPct = if (data.ramTotalBytes > 0) data.ramUsedBytes.toFloat() / data.ramTotalBytes else 0f
    val storagePct = if (data.storageTotalBytes > 0) data.storageUsedBytes.toFloat() / data.storageTotalBytes else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Clean Device Summary Card — authentic brand mark, restrained hierarchy
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(min = 68.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(brandStyle.badgeBgColor))
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = brandStyle.badgeText,
                                color = Color(brandStyle.badgeTextColor),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = brandStyle.displayTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = socCommercialName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Android ${Build.VERSION.RELEASE} ($androidCodename)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    DataRow(
                        label = "Uptime",
                        value = DeviceFormatters.formatDurationWithSeconds(data.uptimeMs)
                    )
                    DataRow(
                        label = "Deep sleep",
                        value = "${DeviceFormatters.formatDurationWithSeconds(data.deepSleepMs)} (${String.format(Locale.US, "%.0f%%", data.deepSleepPercent)})",
                        showDivider = false
                    )
                }
            }
        }

        // Live CPU table
        item {
            SectionHeader(title = "CPU frequency", trailing = "${data.cpuCores.size} cores")
            TonalGroup {
                data.cpuCores.forEachIndexed { index, core ->
                    DataRow(
                        label = "Core ${core.index}",
                        value = DeviceFormatters.formatMhz(core.currentMhz),
                        showDivider = index < data.cpuCores.lastIndex
                    )
                }
            }
        }

        // Memory & Storage
        item {
            SectionHeader(title = "Memory & storage")
            TonalGroup {
                UsageMeter(
                    label = "RAM",
                    primaryValue = "${DeviceFormatters.formatBytes(data.ramUsedBytes)} / ${DeviceFormatters.formatBytes(data.ramTotalBytes)}",
                    secondaryValue = "${((1f - ramPct).coerceIn(0f, 1f) * 100).toInt()}% available",
                    progress = ramPct,
                    color = MaterialTheme.colorScheme.primary,
                    showDivider = true
                )
                UsageMeter(
                    label = "Internal storage",
                    primaryValue = "${DeviceFormatters.formatBytes(data.storageUsedBytes)} / ${DeviceFormatters.formatBytes(data.storageTotalBytes)}",
                    secondaryValue = "${((1f - storagePct).coerceIn(0f, 1f) * 100).toInt()}% free",
                    progress = storagePct,
                    color = MaterialTheme.colorScheme.primary,
                    showDivider = false
                )
            }
        }

        // Battery
        item {
            SectionHeader(title = "Battery", trailing = data.batteryStatus)
            TonalGroup {
                UsageMeter(
                    label = "Charge level",
                    primaryValue = "${data.batteryLevel}%",
                    progress = data.batteryLevel / 100f,
                    color = if (data.batteryTempC >= 40f) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    showDivider = true
                )
                DataRow(
                    label = "Temperature",
                    value = String.format(Locale.US, "%.1f °C", data.batteryTempC)
                )
                DataRow(
                    label = "Power draw",
                    value = data.batteryPowerWatts?.let { String.format(Locale.US, "%.2f W", it) } ?: "N/A",
                    showDivider = false
                )
            }
        }

        // Export actions
        item {
            Spacer(modifier = Modifier.height(6.dp))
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
                    Text("Share report")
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
                    Text("Export JSON")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
