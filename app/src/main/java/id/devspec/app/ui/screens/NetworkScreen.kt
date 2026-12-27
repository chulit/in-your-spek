package id.devspec.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.ui.components.DataRow
import id.devspec.app.ui.components.SectionHeader
import id.devspec.app.ui.components.TonalGroup
import id.devspec.app.ui.viewmodel.DeviceViewModel

@Composable
fun NetworkScreen(viewModel: DeviceViewModel) {
    val info by viewModel.network.collectAsStateWithLifecycle()

    if (info == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val net = info!!
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            SectionHeader(title = "Connection")
            TonalGroup {
                DataRow(
                    "Status",
                    if (net.isConnected) "Connected" else "Offline",
                    valueColor = if (net.isConnected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                )
                DataRow("Transport", net.transportType)
                DataRow("Metered", if (net.isMetered) "Yes" else "No", showDivider = false)
            }
        }

        if (net.transportType == "Wi-Fi") {
            item {
                SectionHeader(title = "Wi-Fi")
                TonalGroup {
                    DataRow("SSID", net.wifiSsid ?: "Location permission required")
                    DataRow("Signal (RSSI)", net.wifiRssiDbm?.let { "$it dBm" } ?: "N/A")
                    DataRow("Link speed", net.wifiLinkSpeedMbps?.let { "$it Mbps" } ?: "N/A")
                    DataRow("Frequency", net.wifiFrequencyMhz?.let { "$it MHz" } ?: "N/A", showDivider = false)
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
            SectionHeader(title = "Cellular")
            TonalGroup {
                DataRow("Operator", net.operatorName ?: "N/A")
                DataRow("Country ISO", net.countryIso ?: "N/A")
                DataRow("Roaming", if (net.isRoaming) "Yes" else "No", showDivider = false)
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
