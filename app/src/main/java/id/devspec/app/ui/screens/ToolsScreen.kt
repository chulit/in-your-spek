package id.devspec.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.service.FloatingMonitorService
import id.devspec.app.ui.components.SectionCard
import id.devspec.app.ui.components.SpecRow
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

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
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(
                title = "Floating monitor",
                trailing = if (monitorActive) "ACTIVE" else "OFF"
            ) {
                Text(
                    text = "Draggable always-on-top window showing live CPU peak clock, RAM %, battery %, temp, and wattage over other apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (monitorActive) "Stop Overlay" else "Start Overlay")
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
            SectionCard(
                title = "Battery Monitor 2 (History & SOT)",
                trailing = "${batterySummary?.samples?.size ?: 0} samples"
            ) {
                val summary = batterySummary
                SpecRow(
                    "Est. Screen-On",
                    DeviceFormatters.formatDuration(summary?.estimatedScreenOnMs ?: 0L)
                )
                SpecRow(
                    "Est. Screen-Off",
                    DeviceFormatters.formatDuration(summary?.estimatedScreenOffMs ?: 0L)
                )
                SpecRow(
                    "Drain Rate",
                    summary?.drainPerHourPercent?.let { String.format(Locale.US, "%.1f %%/hr", it) }
                        ?: "Collecting...",
                    showDivider = false
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.refreshToolsData(isScreenOn = true) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Log Sample")
                    }
                    OutlinedButton(
                        onClick = { viewModel.clearBatteryHistory() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Clear")
                    }
                }
            }
        }

        item {
            SectionCard(title = "Integrity check") {
                val rep = integrity
                if (rep == null) {
                    Text("Loading...", style = MaterialTheme.typography.bodySmall)
                } else {
                    SpecRow(
                        "Root Binary",
                        if (rep.isRooted) "Detected" else "Clean",
                        valueColor = if (rep.isRooted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                    )
                    SpecRow("Emulator", if (rep.isEmulator) "Yes" else "No")
                    SpecRow("Debuggable Build", if (rep.isDebuggableBuild) "Yes" else "No")
                    SpecRow("Verified Boot", rep.verifiedBootState)
                    SpecRow("Bootloader", rep.bootloaderStatus)
                    SpecRow("Build Tags", rep.buildTags, showDivider = false)
                }
            }
        }

        item {
            SectionCard(title = "USB accessories", trailing = "${usbDevices.size} found") {
                if (usbDevices.isEmpty()) {
                    Text(
                        text = "No USB host devices currently attached.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    usbDevices.forEachIndexed { idx, dev ->
                        SpecRow(
                            label = dev.productName,
                            value = "${dev.manufacturerName}\nVID:${dev.vendorId.toString(16).uppercase()} PID:${dev.productId.toString(16).uppercase()}",
                            showDivider = idx < usbDevices.lastIndex
                        )
                    }
                }
            }
        }

        item {
            SectionCard(title = "Wi-Fi Scan", trailing = "${wifiScans.size} APs") {
                if (!locationGranted) {
                    Text(
                        text = "Android requires Location permission to read nearby Wi-Fi scan results.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Grant Location & Scan")
                    }
                } else {
                    Button(
                        onClick = { viewModel.refreshWifiScan() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Refresh Wi-Fi Scan")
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
                            SpecRow(
                                label = ap.ssid,
                                value = "${ap.rssiDbm} dBm • ${ap.frequencyMhz} MHz",
                                showDivider = idx < wifiScans.take(10).lastIndex
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionCard(title = "Paired Bluetooth devices", trailing = "${bluetoothDevices.size} devices") {
                if (!bluetoothGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Text(
                        text = "Grant Nearby Devices permission to list paired Bluetooth devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { bluetoothLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Grant Bluetooth Access")
                    }
                } else {
                    if (bluetoothDevices.isEmpty()) {
                        Text(
                            text = "No paired Bluetooth devices found.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        bluetoothDevices.forEachIndexed { idx, dev ->
                            SpecRow(
                                label = dev.name,
                                value = "${dev.deviceType}\n${dev.address}",
                                showDivider = idx < bluetoothDevices.lastIndex
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionCard(title = "GPS & location") {
                val gps = gpsStatus
                SpecRow(
                    "GPS Provider",
                    if (gps?.gpsEnabled == true) "Enabled" else "Disabled",
                    valueColor = if (gps?.gpsEnabled == true) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                SpecRow("Network Location", if (gps?.networkEnabled == true) "Enabled" else "Disabled")
                if (!locationGranted) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Grant Location for GPS Readout")
                    }
                } else {
                    SpecRow(
                        "Latitude",
                        gps?.latitude?.let { String.format(Locale.US, "%.6f", it) } ?: "No fix yet"
                    )
                    SpecRow(
                        "Longitude",
                        gps?.longitude?.let { String.format(Locale.US, "%.6f", it) } ?: "No fix yet"
                    )
                    SpecRow(
                        "Accuracy",
                        gps?.accuracyMeters?.let { String.format(Locale.US, "±%.1f m", it) } ?: "N/A",
                        showDivider = false
                    )
                }
            }
        }

        item {
            SectionCard(title = "Network mapper (LAN)", trailing = "${lanHosts.size} hosts") {
                Button(
                    onClick = { viewModel.scanLanSubnet() },
                    enabled = !lanScanning,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (lanScanning) "Scanning local subnet..." else "Scan Local Network")
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (lanHosts.isEmpty()) {
                    Text(
                        text = "Tap to probe reachable devices on the current IPv4 subnet (1–64).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    lanHosts.forEachIndexed { idx, host ->
                        val suffix = if (host.openPortHint != null) " • port ${host.openPortHint}" else ""
                        SpecRow(
                            label = host.ipAddress,
                            value = "${host.hostname}$suffix",
                            valueColor = if (host.isSelf) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                            showDivider = idx < lanHosts.lastIndex
                        )
                    }
                }
            }
        }

        item {
            SectionCard(title = "Usage stats (24h)") {
                if (!usageAccessGranted) {
                    Text(
                        text = "Usage Access is required to read foreground screen time per app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Usage Access Settings")
                    }
                } else if (usageStats.isEmpty()) {
                    Text(
                        text = "No usage data recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    usageStats.forEachIndexed { idx, entry ->
                        SpecRow(
                            label = entry.appLabel,
                            value = DeviceFormatters.formatDuration(entry.foregroundTimeMs),
                            showDivider = idx < usageStats.lastIndex
                        )
                    }
                }
            }
        }

        item {
            SectionCard(title = "Task manager & memory") {
                val tm = taskSnapshot
                if (tm != null) {
                    SpecRow(
                        "App Heap",
                        String.format(Locale.US, "%.1f / %.1f MB", tm.appHeapUsedMb, tm.appHeapMaxMb)
                    )
                    SpecRow(
                        "System RAM Free",
                        "${DeviceFormatters.formatBytes(tm.systemAvailableBytes)} / ${DeviceFormatters.formatBytes(tm.systemTotalBytes)}"
                    )
                    SpecRow(
                        "Low Memory State",
                        if (tm.isLowMemory) "Yes" else "No",
                        valueColor = if (tm.isLowMemory) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                    )
                    SpecRow(
                        "Visible Processes",
                        "${tm.runningProcesses.size} (Android restricts others without root/Shizuku)",
                        showDivider = false
                    )
                }
            }
        }

        item {
            SectionCard(title = "Shizuku & Play Integrity") {
                val sz = shizukuStatus
                SpecRow(
                    "Shizuku",
                    if (sz?.isInstalled == true) "Installed (${sz.versionName ?: "?"})" else "Not Installed",
                    valueColor = if (sz?.isInstalled == true) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = sz?.note ?: "Checking...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                SpecRow(
                    "Play Integrity API",
                    "Backend Required",
                    valueColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    showDivider = false
                )
                Text(
                    text = "Local integrity checks are active above. Official Google Play Integrity attestation requires a linked Google Cloud project and server-side token verification.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SectionCard(title = "Home screen widgets") {
                Text(
                    text = "Long-press your home screen → Widgets → DevSpec to choose from 4 dark-glass widgets: Compact (2×1), Bar (4×1), Card (2×2), and Dashboard (4×2). Tap ↻ on the widget to refresh instantly.",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Default,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
