package id.devspec.app.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.ui.components.DataRow
import id.devspec.app.ui.components.SectionHeader
import id.devspec.app.ui.components.StateTag
import id.devspec.app.ui.components.TonalGroup
import id.devspec.app.ui.viewmodel.DeviceViewModel

@Composable
fun NetworkScreen(viewModel: DeviceViewModel) {
    val info by viewModel.network.collectAsStateWithLifecycle()

    if (info == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(strokeWidth = 2.5.dp)
        }
        return
    }

    val net = info!!
    val activeBars = when {
        !net.isConnected -> 0
        net.wifiRssiDbm == null -> 3
        net.wifiRssiDbm >= -55 -> 4
        net.wifiRssiDbm >= -67 -> 3
        net.wifiRssiDbm >= -78 -> 2
        else -> 1
    }
    val wifiBand = when (net.wifiFrequencyMhz) {
        null -> null
        in 2400..2500 -> "2.4 GHz"
        in 4900..5900 -> "5 GHz"
        in 5925..7125 -> "6 GHz"
        else -> "${net.wifiFrequencyMhz} MHz"
    }
    val accent = if (net.isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    val track = MaterialTheme.colorScheme.surfaceVariant

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Connection Hero Card with Signal Bar Visualizer
        item {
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
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StateTag(
                                    text = if (net.isConnected) "Connected" else "Offline",
                                    containerColor = accent.copy(alpha = 0.14f),
                                    contentColor = accent
                                )
                                if (wifiBand != null) {
                                    StateTag(
                                        text = wifiBand,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = net.transportType,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    net.transportType == "Wi-Fi" -> net.wifiSsid ?: "Location permission required"
                                    !net.operatorName.isNullOrBlank() -> net.operatorName
                                    else -> "Active network interface"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // 4-Bar Signal Strength Instrument
                        Canvas(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(width = 44.dp, height = 36.dp)
                        ) {
                            val barCount = 4
                            val gap = 4.dp.toPx()
                            val barW = (size.width - gap * (barCount - 1)) / barCount
                            for (i in 0 until barCount) {
                                val hFrac = (i + 1) / barCount.toFloat()
                                val barH = size.height * (0.28f + 0.72f * hFrac)
                                val x = i * (barW + gap)
                                val y = size.height - barH
                                drawRoundRect(
                                    color = if (i < activeBars) accent else track,
                                    topLeft = Offset(x, y),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )
                            }
                        }
                    }

                    if (net.transportType == "Wi-Fi") {
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Link speed",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = net.wifiLinkSpeedMbps?.let { "$it Mbps" } ?: "N/A",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Signal (RSSI)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = net.wifiRssiDbm?.let { "$it dBm" } ?: "N/A",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "IP addresses")
            TonalGroup {
                DataRow("IPv4", net.ipv4Addresses.ifEmpty { listOf("None") }.joinToString("\n"), monospace = true)
                DataRow("IPv6", net.ipv6Addresses.ifEmpty { listOf("None") }.joinToString("\n"), monospace = true, showDivider = false)
            }
        }

        item {
            SectionHeader(title = "Interface & cellular")
            TonalGroup {
                DataRow("Metered", if (net.isMetered) "Yes" else "No")
                DataRow("Operator", net.operatorName ?: "N/A")
                DataRow("Country ISO", net.countryIso ?: "N/A")
                DataRow("Roaming", if (net.isRoaming) "Yes" else "No", showDivider = false)
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
