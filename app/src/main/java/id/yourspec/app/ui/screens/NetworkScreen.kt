package id.yourspec.app.ui.screens

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.yourspec.app.data.model.NetworkInfo
import id.yourspec.app.data.model.SimCardInfo
import id.yourspec.app.data.model.SimProfileInfo
import id.yourspec.app.ui.components.SectionHeader
import id.yourspec.app.ui.components.StateTag
import id.yourspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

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
        net.wifiConnected && net.wifiSignalPercent != null -> when {
            net.wifiSignalPercent >= 85 -> 5
            net.wifiSignalPercent >= 65 -> 4
            net.wifiSignalPercent >= 45 -> 3
            net.wifiSignalPercent >= 25 -> 2
            else -> 1
        }
        net.mobileSignalDbm != null -> when {
            net.mobileSignalDbm >= -85 -> 5
            net.mobileSignalDbm >= -95 -> 4
            net.mobileSignalDbm >= -105 -> 3
            net.mobileSignalDbm >= -115 -> 2
            else -> 1
        }
        else -> 3
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(title = "Connection")
            ConnectionHeroCard(net = net, activeBars = activeBars)
        }

        item {
            SectionHeader(title = "Wi-Fi")
            WifiDetailsCard(net = net)
        }

        item {
            SectionHeader(title = "Mobile")
            MobileDetailsCard(net = net)
        }

        if (net.simProfiles.isNotEmpty()) {
            item {
                SectionHeader(title = "SIM")
                SimProfilesCard(profiles = net.simProfiles)
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun ConnectionHeroCard(net: NetworkInfo, activeBars: Int) {
    val accent = if (net.isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    val track = MaterialTheme.colorScheme.surfaceVariant
    val speedLabel = when {
        net.transportType == "Wi-Fi" && net.wifiLinkSpeedMbps != null -> "${net.wifiLinkSpeedMbps} Mbps"
        net.mobileLinkSpeedMbps != null -> String.format(Locale.US, "%.1f Mbps", net.mobileLinkSpeedMbps)
        else -> if (net.isConnected) "Active" else "Disconnected"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 5-Bar Signal Strength Instrument (matching reference)
            Canvas(modifier = Modifier.size(width = 62.dp, height = 46.dp)) {
                val barCount = 5
                val gap = 4.dp.toPx()
                val barW = (size.width - gap * (barCount - 1)) / barCount
                for (i in 0 until barCount) {
                    val hFrac = (i + 1) / barCount.toFloat()
                    val barH = size.height * (0.24f + 0.76f * hFrac)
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

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = net.transportType,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    if (net.isMetered) {
                        StateTag(
                            text = "Metered",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = speedLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val meta = buildList {
                    if (net.transportType == "Wi-Fi" && !net.wifiStandard.isNullOrBlank()) {
                        add(net.wifiStandard)
                    }
                    if (net.transportType == "Wi-Fi" && net.wifiSignalPercent != null && net.wifiRssiDbm != null) {
                        add("${net.wifiSignalPercent}% · ${net.wifiRssiDbm} dBm")
                    } else if (net.mobileSignalDbm != null) {
                        add("${net.mobileSignalDbm} dBm")
                    }
                }
                meta.forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun WifiDetailsCard(net: NetworkInfo) {
    val accent = MaterialTheme.colorScheme.primary

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StateTag(
                    text = if (net.wifiConnected) "Connected" else "Disconnected",
                    containerColor = if (net.wifiConnected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (net.wifiConnected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            if (net.wifiConnected) {
                Spacer(modifier = Modifier.height(14.dp))
                SubHeader("Network")
                NetGridPair("Network", net.wifiSsid ?: "Location restricted", "BSSID", net.wifiBssid ?: "Restricted", monoRight = true)
                Spacer(modifier = Modifier.height(10.dp))
                NetGridPair(
                    "Link speed",
                    net.wifiLinkSpeedMbps?.let { "$it Mbps" } ?: "N/A",
                    "Signal strength",
                    net.wifiRssiDbm?.let { "$it dBm" } ?: "N/A"
                )
                Spacer(modifier = Modifier.height(10.dp))
                NetGridPair(
                    "Frequency",
                    net.wifiFrequencyMhz?.let { "$it MHz" } ?: "N/A",
                    "Channel",
                    net.wifiChannel?.toString() ?: "N/A"
                )
                if (!net.wifiStandard.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SingleNetField("Standard", net.wifiStandard)
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))
                SubHeader("DHCP")
                NetGridPair("DHCP server", net.wifiDhcpServer ?: "—", "Gateway", net.wifiGateway ?: "—", monoLeft = true, monoRight = true)
                Spacer(modifier = Modifier.height(10.dp))
                NetGridPair(
                    "Subnet mask",
                    net.wifiSubnetMask ?: "—",
                    "DNS",
                    net.wifiDnsList.firstOrNull() ?: "—",
                    monoLeft = true,
                    monoRight = true
                )
                if (net.wifiDnsList.size > 1) {
                    Spacer(modifier = Modifier.height(8.dp))
                    SingleNetField("DNS 2+", net.wifiDnsList.drop(1).joinToString(", "), mono = true)
                }
                val ip4 = net.wifiIpv4 ?: net.ipv4Addresses.firstOrNull()
                if (!ip4.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    CopyableIpRow("IP address", ip4)
                }
                val ip6 = net.wifiIpv6 ?: net.ipv6Addresses.firstOrNull()
                if (!ip6.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    NetMonospaceBox("IPv6", ip6)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))
            SubHeader("Hardware")
            if (!net.wifiSupportedStandards.isNullOrBlank()) {
                WifiCheckChip(net.wifiSupportedStandards, true, Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WifiCheckChip("Wi-Fi Direct", net.wifiDirectSupported, Modifier.weight(1f))
                WifiCheckChip("Wi-Fi Aware", net.wifiAwareSupported, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WifiCheckChip("Passpoint", net.wifiPasspointSupported, Modifier.weight(1f))
                WifiCheckChip("5 GHz band", net.wifi5GhzSupported, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            WifiCheckChip("6 GHz band support", net.wifi6GhzSupported, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun MobileDetailsCard(net: NetworkInfo) {
    val accent = MaterialTheme.colorScheme.primary

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // 3-up overview strip: Dual SIM, Phone type, eSIM
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniStatTile("Dual SIM", if (net.isDualSim) "Yes" else "No", Modifier.weight(1f))
                MiniStatTile("Phone type", net.phoneType, Modifier.weight(1f))
                MiniStatTile("eSIM", if (net.esimSupported) "Supported" else "No", Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))
            SubHeader("Connection")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CellTower,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StateTag(
                    text = if (net.mobileConnected) "Connected" else "Standby",
                    containerColor = if (net.mobileConnected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (net.mobileConnected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            if (net.mobileConnected) {
                Spacer(modifier = Modifier.height(10.dp))
                NetGridPair(
                    "Link speed",
                    net.mobileLinkSpeedMbps?.let { String.format(Locale.US, "%.1f Mbps", it) } ?: "—",
                    "Interface",
                    net.mobileInterface ?: "—",
                    monoRight = true
                )
                if (net.mobileDnsList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SingleNetField(
                        "DNS servers",
                        net.mobileDnsList.joinToString("\n"),
                        mono = true
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                SingleNetField("Subnet mask", net.mobileSubnetMask ?: "—", mono = true)
                if (!net.mobileIpv4.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    CopyableIpRow("IP address", net.mobileIpv4)
                }
                if (!net.mobileIpv6.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    NetMonospaceBox("IPv6", net.mobileIpv6)
                }
            }

            if (net.mobileSignalDbm != null) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))
                SubHeader("Signal")
                val asuSuffix = net.mobileSignalAsu?.let { " · $it asu" }.orEmpty()
                SingleNetField("Signal strength", "${net.mobileSignalDbm} dBm$asuSuffix")
            }

            if (net.defaultDataSim != null || net.defaultVoiceSim != null || net.defaultSmsSim != null) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))
                SubHeader("Defaults")
                NetGridPair("Data", net.defaultDataSim ?: "—", "Voice", net.defaultVoiceSim ?: "—")
                Spacer(modifier = Modifier.height(8.dp))
                SingleNetField("SMS", net.defaultSmsSim ?: "—")
            }

            if (!net.hasPhonePermission) {
                val permLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { /* Network observer polls automatically and picks up the new permission */ }
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dual SIM & network type locked",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Allow Phone permission to show SIM 2, defaults, and 4G/5G type.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        TextButton(onClick = { permLauncher.launch(Manifest.permission.READ_PHONE_STATE) }) {
                            Text("Allow", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (net.simCards.isNotEmpty()) {
                net.simCards.forEach { sim ->
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    SimCardBlock(sim = sim)
                }
            }
        }
    }
}

@Composable
private fun SimCardBlock(sim: SimCardInfo) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.SimCard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "SIM ${sim.slotIndex}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            StateTag(
                text = sim.networkType,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        NetGridPair("State", sim.state, "Carrier", sim.carrier)
        Spacer(modifier = Modifier.height(8.dp))
        NetGridPair("Operator code", sim.operatorCode, "Country", sim.countryIso, monoLeft = true)
        Spacer(modifier = Modifier.height(8.dp))
        SingleNetField("Roaming", if (sim.isRoaming) "Yes" else "No")
    }
}

@Composable
private fun SubHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun MiniStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WifiCheckChip(label: String, supported: Boolean, modifier: Modifier = Modifier) {
    val bg = if (supported) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val tint = if (supported) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (supported) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
            contentDescription = if (supported) "Supported" else "Not supported",
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NetGridPair(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String,
    monoLeft: Boolean = false,
    monoRight: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = leftLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = leftValue,
                style = if (monoLeft) {
                    MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                } else {
                    MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                },
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = rightLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = rightValue,
                style = if (monoRight) {
                    MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                } else {
                    MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                },
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SingleNetField(label: String, value: String, mono: Boolean = false) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (mono) {
                MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
            },
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CopyableIpRow(label: String, ip: String) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = ip,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        IconButton(
            onClick = {
                clipboard.setText(AnnotatedString(ip))
                Toast.makeText(context, "Copied $ip", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy IP address",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun NetMonospaceBox(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun SimProfilesCard(profiles: List<SimProfileInfo>) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            profiles.forEachIndexed { idx, profile ->
                if (idx > 0) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        StateTag(
                            text = if (profile.isEmbedded) "eSIM" else "Physical",
                            containerColor = if (profile.isEmbedded) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (profile.isEmbedded) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (profile.isActive) "Active" else "State",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = profile.stateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (profile.isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "eSIM",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (profile.isEmbedded) "Yes" else "No",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
