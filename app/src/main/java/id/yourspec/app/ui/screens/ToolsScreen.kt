package id.yourspec.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.yourspec.app.data.util.DeviceFormatters
import id.yourspec.app.service.FloatingMonitorService
import id.yourspec.app.ui.components.DataRow
import id.yourspec.app.ui.components.StateTag
import id.yourspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

private enum class ToolCategory(val label: String) {
    ALL("All"),
    MONITOR("Monitor"),
    CONNECTIVITY("Connectivity"),
    SYSTEM("System"),
    WIDGETS("Widgets")
}

@Composable
fun ToolsScreen(viewModel: DeviceViewModel) {
    val context = LocalContext.current
    val batterySummary by viewModel.batteryMonitorSummary.collectAsStateWithLifecycle()
    val usbDevices by viewModel.usbDevices.collectAsStateWithLifecycle()
    val wifiScans by viewModel.wifiScans.collectAsStateWithLifecycle()
    val integrity by viewModel.integrityReport.collectAsStateWithLifecycle()
    val bluetoothDevices by viewModel.bluetoothDevices.collectAsStateWithLifecycle()
    val gpsStatus by viewModel.gpsStatus.collectAsStateWithLifecycle()
    val lanHosts by viewModel.lanHosts.collectAsStateWithLifecycle()
    val lanScanning by viewModel.lanScanning.collectAsStateWithLifecycle()
    val usageAccessGranted by viewModel.usageAccessGranted.collectAsStateWithLifecycle()
    val usageStats by viewModel.usageStats.collectAsStateWithLifecycle()
    val taskSnapshot by viewModel.taskSnapshot.collectAsStateWithLifecycle()
    val shizukuStatus by viewModel.shizukuStatus.collectAsStateWithLifecycle()

    var category by remember { mutableStateOf(ToolCategory.ALL) }
    var monitorActive by remember { mutableStateOf(FloatingMonitorService.isRunning) }
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var bluetoothGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        if (Settings.canDrawOverlays(context)) {
            FloatingMonitorService.start(context)
            monitorActive = true
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        locationGranted = granted
        if (granted) {
            viewModel.refreshWifiScan()
            viewModel.refreshGpsStatus()
        }
    }

    val bluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        bluetoothGranted = granted
        if (granted) viewModel.refreshBluetoothDevices()
    }

    LaunchedEffect(Unit) {
        viewModel.refreshToolsData(isScreenOn = true)
        viewModel.refreshStage5Tools()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Category filter strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToolCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        // MONITOR
        if (category == ToolCategory.ALL || category == ToolCategory.MONITOR) {
            item {
                ToolCard(
                    icon = Icons.Rounded.PictureInPictureAlt,
                    title = "Floating monitor",
                    trailingTag = if (monitorActive) "Active" else "Off",
                    tagHighlight = monitorActive
                ) {
                    Text(
                        text = "Draggable always-on-top window showing live CPU peak clock, RAM %, battery %, temp, and wattage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (monitorActive) "Overlay running" else "Enable overlay",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Switch(
                            checked = monitorActive,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    if (!Settings.canDrawOverlays(context)) {
                                        val intent = Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                        context.startActivity(intent)
                                        monitorActive = false
                                    } else {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS
                                            ) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            FloatingMonitorService.start(context)
                                            monitorActive = true
                                        }
                                    }
                                } else {
                                    FloatingMonitorService.stop(context)
                                    monitorActive = false
                                }
                            }
                        )
                    }
                }
            }

            item {
                val summary = batterySummary
                ToolCard(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = "Battery history",
                    trailingText = "${summary?.samples?.size ?: 0} samples"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ToolMiniStat(
                            label = "Screen-on",
                            value = DeviceFormatters.formatDuration(summary?.estimatedScreenOnMs ?: 0L),
                            modifier = Modifier.weight(1f)
                        )
                        ToolMiniStat(
                            label = "Screen-off",
                            value = DeviceFormatters.formatDuration(summary?.estimatedScreenOffMs ?: 0L),
                            modifier = Modifier.weight(1f)
                        )
                        ToolMiniStat(
                            label = "Drain/hr",
                            value = summary?.drainPerHourPercent?.let {
                                String.format(Locale.US, "%.1f%%", it)
                            } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { viewModel.refreshToolsData(isScreenOn = true) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Log sample")
                        }
                        OutlinedButton(
                            onClick = { viewModel.clearBatteryHistory() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Clear")
                        }
                    }
                }
            }
        }

        // CONNECTIVITY
        if (category == ToolCategory.ALL || category == ToolCategory.CONNECTIVITY) {
            item {
                ToolCard(
                    icon = Icons.Rounded.WifiFind,
                    title = "Wi-Fi scan",
                    trailingText = "${wifiScans.size} APs"
                ) {
                    if (!locationGranted) {
                        Text(
                            text = "Android requires Location permission to read nearby Wi-Fi scan results.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FilledTonalButton(
                            onClick = { locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Grant location & scan")
                        }
                    } else {
                        FilledTonalButton(
                            onClick = { viewModel.refreshWifiScan() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Refresh Wi-Fi scan")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (wifiScans.isEmpty()) {
                            Text(
                                text = "No scan results available yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            wifiScans.take(10).forEachIndexed { idx, ap ->
                                DataRow(
                                    label = ap.ssid,
                                    value = "${ap.rssiDbm} dBm · ${ap.frequencyMhz} MHz",
                                    showDivider = idx < wifiScans.take(10).lastIndex
                                )
                            }
                        }
                    }
                }
            }

            item {
                ToolCard(
                    icon = Icons.Rounded.Lan,
                    title = "Network mapper (LAN)",
                    trailingText = "${lanHosts.size} hosts"
                ) {
                    FilledTonalButton(
                        onClick = { viewModel.scanLanSubnet() },
                        enabled = !lanScanning,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (lanScanning) "Scanning local subnet…" else "Scan local network")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (lanHosts.isEmpty()) {
                        Text(
                            text = "Probe reachable devices on the current IPv4 subnet (1–64).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        lanHosts.forEachIndexed { idx, host ->
                            val suffix = if (host.openPortHint != null) " · port ${host.openPortHint}" else ""
                            DataRow(
                                label = host.ipAddress,
                                value = "${host.hostname}$suffix",
                                valueColor = if (host.isSelf) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                monospace = true,
                                showDivider = idx < lanHosts.lastIndex
                            )
                        }
                    }
                }
            }

            item {
                ToolCard(
                    icon = Icons.Rounded.Bluetooth,
                    title = "Paired Bluetooth",
                    trailingText = "${bluetoothDevices.size}"
                ) {
                    if (!bluetoothGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Text(
                            text = "Grant Nearby Devices permission to list paired Bluetooth devices.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FilledTonalButton(
                            onClick = { bluetoothLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Grant Bluetooth access")
                        }
                    } else if (bluetoothDevices.isEmpty()) {
                        Text(
                            text = "No paired Bluetooth devices found.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        bluetoothDevices.forEachIndexed { idx, dev ->
                            DataRow(
                                label = dev.name,
                                value = "${dev.deviceType}\n${dev.address}",
                                monospace = true,
                                showDivider = idx < bluetoothDevices.lastIndex
                            )
                        }
                    }
                }
            }

            item {
                val gps = gpsStatus
                ToolCard(
                    icon = Icons.Rounded.GpsFixed,
                    title = "GPS & location",
                    trailingTag = if (gps?.gpsEnabled == true) "Enabled" else "Off",
                    tagHighlight = gps?.gpsEnabled == true
                ) {
                    DataRow("Network location", if (gps?.networkEnabled == true) "Enabled" else "Disabled", showDivider = locationGranted)
                    if (!locationGranted) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FilledTonalButton(
                            onClick = { locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Grant location for GPS")
                        }
                    } else {
                        DataRow("Latitude", gps?.latitude?.let { String.format(Locale.US, "%.6f", it) } ?: "No fix yet")
                        DataRow("Longitude", gps?.longitude?.let { String.format(Locale.US, "%.6f", it) } ?: "No fix yet")
                        DataRow("Accuracy", gps?.accuracyMeters?.let { String.format(Locale.US, "±%.1f m", it) } ?: "N/A", showDivider = false)
                    }
                }
            }

            item {
                ToolCard(
                    icon = Icons.Rounded.Usb,
                    title = "USB accessories",
                    trailingText = "${usbDevices.size} found"
                ) {
                    if (usbDevices.isEmpty()) {
                        Text(
                            text = "No USB host devices currently attached.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        usbDevices.forEachIndexed { idx, dev ->
                            DataRow(
                                label = dev.productName,
                                value = "${dev.manufacturerName}\nVID:${dev.vendorId.toString(16).uppercase()} PID:${dev.productId.toString(16).uppercase()}",
                                monospace = true,
                                showDivider = idx < usbDevices.lastIndex
                            )
                        }
                    }
                }
            }
        }

        // SYSTEM
        if (category == ToolCategory.ALL || category == ToolCategory.SYSTEM) {
            item {
                val rep = integrity
                ToolCard(
                    icon = Icons.Rounded.Shield,
                    title = "Integrity check",
                    trailingTag = when {
                        rep == null -> null
                        rep.isRooted -> "Rooted"
                        else -> "Clean"
                    },
                    tagHighlight = rep != null && !rep.isRooted,
                    tagError = rep?.isRooted == true
                ) {
                    if (rep == null) {
                        Text("Loading…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        DataRow("Emulator", if (rep.isEmulator) "Yes" else "No")
                        DataRow("Debuggable build", if (rep.isDebuggableBuild) "Yes" else "No")
                        DataRow("Verified boot", rep.verifiedBootState)
                        DataRow("Bootloader", rep.bootloaderStatus)
                        DataRow("Build tags", rep.buildTags, monospace = true, showDivider = false)
                    }
                }
            }

            item {
                ToolCard(
                    icon = Icons.Rounded.Schedule,
                    title = "Usage stats (24h)"
                ) {
                    if (!usageAccessGranted) {
                        Text(
                            text = "Usage Access is required to read foreground screen time per app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FilledTonalButton(
                            onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Open Usage Access settings")
                        }
                    } else if (usageStats.isEmpty()) {
                        Text(
                            text = "No usage data recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        usageStats.forEachIndexed { idx, entry ->
                            DataRow(
                                label = entry.appLabel,
                                value = DeviceFormatters.formatDuration(entry.foregroundTimeMs),
                                showDivider = idx < usageStats.lastIndex
                            )
                        }
                    }
                }
            }

            item {
                val tm = taskSnapshot
                ToolCard(
                    icon = Icons.Rounded.Memory,
                    title = "Task manager & memory"
                ) {
                    if (tm != null) {
                        DataRow("App heap", String.format(Locale.US, "%.1f / %.1f MB", tm.appHeapUsedMb, tm.appHeapMaxMb))
                        DataRow(
                            "System RAM free",
                            "${DeviceFormatters.formatBytes(tm.systemAvailableBytes)} / ${DeviceFormatters.formatBytes(tm.systemTotalBytes)}"
                        )
                        DataRow(
                            "Low memory state",
                            if (tm.isLowMemory) "Yes" else "No",
                            valueColor = if (tm.isLowMemory) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                        )
                        DataRow(
                            "Visible processes",
                            "${tm.runningProcesses.size} (Android restricts others)",
                            showDivider = false
                        )
                    }
                }
            }

            item {
                val sz = shizukuStatus
                ToolCard(
                    icon = Icons.Rounded.Shield,
                    title = "Shizuku & Play Integrity",
                    trailingTag = if (sz?.isInstalled == true) "Installed" else "Unavailable",
                    tagHighlight = sz?.isInstalled == true
                ) {
                    Text(
                        text = sz?.note ?: "Checking…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DataRow(
                        label = "Play Integrity API",
                        value = "Backend required",
                        valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        showDivider = false
                    )
                    Text(
                        text = "Official Google Play Integrity attestation requires a linked Google Cloud project and server-side token verification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // WIDGETS
        if (category == ToolCategory.ALL || category == ToolCategory.WIDGETS) {
            item {
                ToolCard(
                    icon = Icons.Rounded.Widgets,
                    title = "Home screen widgets",
                    trailingText = "4 sizes"
                ) {
                    Text(
                        text = "Long-press your home screen → Widgets → Your spec to choose Compact (2×1), Bar (4×1), Card (2×2), or Dashboard (4×2). Tap ↻ to refresh instantly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun ToolCard(
    icon: ImageVector,
    title: String,
    trailingText: String? = null,
    trailingTag: String? = null,
    tagHighlight: Boolean = false,
    tagError: Boolean = false,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (trailingTag != null) {
                    val container = when {
                        tagError -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                        tagHighlight -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val contentCol = when {
                        tagError -> MaterialTheme.colorScheme.error
                        tagHighlight -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    StateTag(text = trailingTag, containerColor = container, contentColor = contentCol)
                } else if (trailingText != null) {
                    Text(
                        text = trailingText,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun ToolMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
