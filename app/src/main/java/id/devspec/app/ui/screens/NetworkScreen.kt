package id.devspec.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.ui.components.AccentPill
import id.devspec.app.ui.components.BentoCard
import id.devspec.app.ui.components.BentoInfoPair
import id.devspec.app.ui.components.BentoInfoTile
import id.devspec.app.ui.components.DevSpecPalette
import id.devspec.app.ui.components.HeroGradientCard
import id.devspec.app.ui.components.MiniStatTile
import id.devspec.app.ui.viewmodel.DeviceViewModel

@Composable
fun NetworkScreen(viewModel: DeviceViewModel) {
    val info by viewModel.network.collectAsStateWithLifecycle()

    if (info == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = DevSpecPalette.Sky)
        }
        return
    }

    val net = info!!
    val statusAccent = if (net.isConnected) DevSpecPalette.Emerald else DevSpecPalette.Rose

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroGradientCard(accentStart = DevSpecPalette.Sky, accentEnd = statusAccent) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NETWORK TELEMETRY",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = DevSpecPalette.Sky
                    )
                    AccentPill(
                        text = if (net.isConnected) "ONLINE" else "OFFLINE",
                        color = statusAccent
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = net.transportType,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentPill(if (net.isMetered) "Metered" else "Unmetered", DevSpecPalette.Indigo)
                    if (net.isRoaming) AccentPill("Roaming", DevSpecPalette.Amber)
                }
            }
        }

        if (net.transportType == "Wi-Fi") {
            item {
                BentoCard(title = "Wi-Fi Link", icon = Icons.Default.Wifi, accent = DevSpecPalette.Sky) {
                    BentoInfoTile("SSID", net.wifiSsid ?: "Location permission required", modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniStatTile("RSSI", net.wifiRssiDbm?.let { "$it dBm" } ?: "N/A", DevSpecPalette.Emerald, Modifier.weight(1f))
                        MiniStatTile("SPEED", net.wifiLinkSpeedMbps?.let { "$it Mbps" } ?: "N/A", DevSpecPalette.Cyan, Modifier.weight(1f))
                        MiniStatTile("FREQ", net.wifiFrequencyMhz?.let { "$it MHz" } ?: "N/A", DevSpecPalette.Indigo, Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            BentoCard(title = "IP Addresses", icon = Icons.Default.Language, accent = DevSpecPalette.Cyan) {
                BentoInfoTile(
                    "IPv4",
                    net.ipv4Addresses.ifEmpty { listOf("None") }.joinToString("\n"),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                BentoInfoTile(
                    "IPv6",
                    net.ipv6Addresses.ifEmpty { listOf("None") }.joinToString("\n"),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            BentoCard(title = "Cellular / Operator", icon = Icons.Default.CellTower, accent = DevSpecPalette.Indigo) {
                BentoInfoPair("Operator", net.operatorName ?: "N/A", "Country ISO", net.countryIso ?: "N/A")
                Spacer(modifier = Modifier.height(8.dp))
                BentoInfoPair("Roaming", if (net.isRoaming) "Yes" else "No", "Metered", if (net.isMetered) "Yes" else "No")
            }
        }
    }
}
