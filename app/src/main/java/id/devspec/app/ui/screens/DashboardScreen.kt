package id.devspec.app.ui.screens

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.util.BrandInfo
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.data.util.DeviceNameResolver
import id.devspec.app.data.util.DeviceReportBuilder
import id.devspec.app.data.util.SocDatabase
import id.devspec.app.ui.components.AccentPill
import id.devspec.app.ui.components.BentoCard
import id.devspec.app.ui.components.DevSpecPalette
import id.devspec.app.ui.components.HeroGradientCard
import id.devspec.app.ui.components.MiniStatTile
import id.devspec.app.ui.components.RingGaugeCard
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
            CircularProgressIndicator(color = DevSpecPalette.Cyan)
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
        SocDatabase.lookup(data.socName, hw?.hardwareBoard)?.let { "${it.manufacturer} ${it.commercialName}" }
            ?: data.socName
    }
    val androidCodename = remember { BrandInfo.androidCodename(Build.VERSION.SDK_INT) }
    val ramPct = if (data.ramTotalBytes > 0) data.ramUsedBytes.toFloat() / data.ramTotalBytes else 0f
    val storagePct = if (data.storageTotalBytes > 0) data.storageUsedBytes.toFloat() / data.storageTotalBytes else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Signature Hero Device Card
        item {
            HeroGradientCard(accentStart = DevSpecPalette.Cyan, accentEnd = DevSpecPalette.Indigo) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(min = 74.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(brandStyle.badgeBgColor))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = socCommercialName,
                            style = MaterialTheme.typography.bodySmall,
                            color = DevSpecPalette.Sky,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AccentPill("Android ${Build.VERSION.RELEASE}", DevSpecPalette.Emerald)
                            AccentPill(androidCodename, DevSpecPalette.Indigo)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatTile("UPTIME", DeviceFormatters.formatDuration(data.uptimeMs), DevSpecPalette.Sky, Modifier.weight(1f))
                    MiniStatTile("DEEP SLEEP", "${String.format(Locale.US, "%.0f%%", data.deepSleepPercent)}", DevSpecPalette.Emerald, Modifier.weight(1f))
                    MiniStatTile("BATTERY", "${data.batteryLevel}%", if (data.batteryTempC >= 40f) DevSpecPalette.Amber else DevSpecPalette.Cyan, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Awake ${DeviceFormatters.formatDurationWithSeconds(data.uptimeMs)}  •  Sleep ${DeviceFormatters.formatDurationWithSeconds(data.deepSleepMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Live CPU Core Grid
        item {
            BentoCard(
                title = "CPU Live Clocks",
                icon = Icons.Default.Memory,
                accent = DevSpecPalette.Cyan,
                trailing = "${data.cpuCores.size} CORES"
            ) {
                data.cpuCores.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { core ->
                            val coreColor = if (core.index == 0) DevSpecPalette.Sky else DevSpecPalette.Cyan
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f))
                                    .border(1.dp, coreColor.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "C${core.index}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = DeviceFormatters.formatMhz(core.currentMhz),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = coreColor
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Dual Ring Gauges (RAM & Storage)
        item {
            BentoCard(
                title = "Memory & Storage",
                icon = Icons.Default.SdStorage,
                accent = DevSpecPalette.Indigo
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RingGaugeCard(
                        title = "RAM",
                        progress = ramPct,
                        color = DevSpecPalette.Cyan,
                        subtitle = "${DeviceFormatters.formatBytes(data.ramUsedBytes)}\nof ${DeviceFormatters.formatBytes(data.ramTotalBytes)}",
                        modifier = Modifier.weight(1f)
                    )
                    RingGaugeCard(
                        title = "STORAGE",
                        progress = storagePct,
                        color = DevSpecPalette.Indigo,
                        subtitle = "${DeviceFormatters.formatBytes(data.storageUsedBytes)}\nof ${DeviceFormatters.formatBytes(data.storageTotalBytes)}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Live Battery Strip
        item {
            val tempColor = if (data.batteryTempC >= 40f) DevSpecPalette.Amber else DevSpecPalette.Emerald
            BentoCard(
                title = "Battery Telemetry",
                icon = Icons.Default.BatteryChargingFull,
                accent = tempColor,
                trailing = data.batteryStatus.uppercase()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatTile("LEVEL", "${data.batteryLevel}%", tempColor, Modifier.weight(1f))
                    MiniStatTile("TEMP", String.format(Locale.US, "%.1f°C", data.batteryTempC), tempColor, Modifier.weight(1f))
                    MiniStatTile("POWER", data.batteryPowerWatts?.let { String.format(Locale.US, "%.1fW", it) } ?: "N/A", DevSpecPalette.Sky, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { data.batteryLevel / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = tempColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        // Export Actions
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
                    colors = ButtonDefaults.buttonColors(containerColor = DevSpecPalette.Cyan, contentColor = Color(0xFF041C2B)),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.width(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Text", fontWeight = FontWeight.Bold)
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
                    Text("Share JSON", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
