package id.devspec.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.ui.components.SectionCard
import id.devspec.app.ui.components.SpecRow
import id.devspec.app.ui.theme.DevSpecError
import id.devspec.app.ui.theme.DevSpecTertiary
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
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "Connection Status") {
                SpecRow(
                    "Status",
                    if (net.isConnected) "Connected" else "Disconnected",
                    valueColor = if (net.isConnected) DevSpecTertiary else DevSpecError
                )
                SpecRow("Transport", net.transportType)
                SpecRow("Metered", if (net.isMetered) "Yes" else "No", showDivider = false)
            }
        }
        item {
            SectionCard(title = "IP Addresses") {
                SpecRow("IPv4", net.ipv4Addresses.ifEmpty { listOf("None") }.joinToString("\n"))
                SpecRow("IPv6", net.ipv6Addresses.ifEmpty { listOf("None") }.joinToString("\n"), showDivider = false)
            }
        }
        if (net.transportType == "Wi-Fi") {
            item {
                SectionCard(title = "Wi-Fi Details") {
                    SpecRow("SSID", net.wifiSsid ?: "Location permission required")
                    SpecRow("Signal (RSSI)", net.wifiRssiDbm?.let { "$it dBm" } ?: "N/A")
                    SpecRow("Link Speed", net.wifiLinkSpeedMbps?.let { "$it Mbps" } ?: "N/A")
                    SpecRow("Frequency", net.wifiFrequencyMhz?.let { "$it MHz" } ?: "N/A", showDivider = false)
                }
            }
        }
        item {
            SectionCard(title = "Cellular / Operator") {
                SpecRow("Operator", net.operatorName ?: "N/A")
                SpecRow("Country ISO", net.countryIso ?: "N/A")
                SpecRow("Roaming", if (net.isRoaming) "Yes" else "No", showDivider = false)
            }
        }
    }
}
