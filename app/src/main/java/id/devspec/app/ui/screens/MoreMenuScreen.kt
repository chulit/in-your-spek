package id.devspec.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.BuildConfig
import id.devspec.app.data.util.AppUpdateInfo
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.data.util.DownloadProgress
import id.devspec.app.data.util.OtaUpdater
import id.devspec.app.data.util.ThemePreferences
import id.devspec.app.data.util.UpdateChecker
import id.devspec.app.ui.components.AccentPill
import id.devspec.app.ui.components.BentoCard
import id.devspec.app.ui.components.BentoInfoPair
import id.devspec.app.ui.components.DevSpecPalette
import id.devspec.app.ui.navigation.DevSpecRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private data class HubMenuEntry(
    val route: DevSpecRoute,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

private val hubEntries = listOf(
    HubMenuEntry(DevSpecRoute.TOOLS, "Pro Tools", "Floating monitor, Battery 2, LAN, USB, GPS & Integrity", Icons.Default.Tune, DevSpecPalette.Cyan),
    HubMenuEntry(DevSpecRoute.NETWORK, "Network", "Wi-Fi, cellular, IPv4 & IPv6 telemetry", Icons.Default.Wifi, DevSpecPalette.Sky),
    HubMenuEntry(DevSpecRoute.CAMERA, "Camera", "Camera2 sensors, aperture, ISO & RAW", Icons.Default.CameraAlt, DevSpecPalette.Indigo),
    HubMenuEntry(DevSpecRoute.SENSORS, "Sensors", "All device sensors & live waveform graph", Icons.Default.Sensors, DevSpecPalette.Emerald),
    HubMenuEntry(DevSpecRoute.APPS, "Apps & Permissions", "Inspect installed packages and permissions", Icons.Default.Apps, DevSpecPalette.Amber),
    HubMenuEntry(DevSpecRoute.BENCHMARKS, "Benchmarks & Labs", "CPU, RAM, storage & GPU shader tests", Icons.Default.Speed, DevSpecPalette.Rose),
    HubMenuEntry(DevSpecRoute.TESTS, "Hardware Tests", "12 interactive diagnostics & biometric check", Icons.Default.Build, DevSpecPalette.Cyan)
)

@Composable
fun MoreMenuScreen(
    themePreferences: ThemePreferences,
    onNavigate: (DevSpecRoute) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeSettings by themePreferences.settings.collectAsStateWithLifecycle()

    var checkingUpdate by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var updateError by remember { mutableStateOf<String?>(null) }

    var downloadingOta by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf<DownloadProgress?>(null) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var otaStatusMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "DIAGNOSTIC HUB",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = DevSpecPalette.Cyan
            )
        }

        items(hubEntries) { entry ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                        RoundedCornerShape(18.dp)
                    )
                    .clickable { onNavigate(entry.route) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(entry.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = entry.title,
                            tint = entry.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = entry.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            BentoCard(
                title = "OTA App Updates",
                icon = Icons.Default.SystemUpdate,
                accent = DevSpecPalette.Emerald,
                trailing = "v${BuildConfig.VERSION_NAME}"
            ) {
                val info = updateInfo
                if (checkingUpdate) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = DevSpecPalette.Emerald
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Checking GitHub Releases...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (info != null) {
                    BentoInfoPair(
                        "Current",
                        "v${info.currentVersion}",
                        "Latest",
                        "v${info.latestVersion}",
                        rightColor = if (info.isUpdateAvailable) DevSpecPalette.Emerald else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccentPill(
                            text = if (info.isUpdateAvailable) "UPDATE AVAILABLE" else "UP TO DATE",
                            color = if (info.isUpdateAvailable) DevSpecPalette.Emerald else DevSpecPalette.Sky
                        )
                        if (info.matchedAbi != null) {
                            AccentPill(info.matchedAbi, DevSpecPalette.Cyan)
                        }
                    }

                    if (info.isUpdateAvailable) {
                        if (info.releaseNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = info.releaseNotes.take(220),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (downloadingOta) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val prog = downloadProgress
                            if (prog != null && prog.fraction >= 0f) {
                                LinearProgressIndicator(
                                    progress = { prog.fraction },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = DevSpecPalette.Emerald
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "Downloading... %d%% (%s / %s)",
                                        (prog.fraction * 100f).toInt(),
                                        DeviceFormatters.formatBytes(prog.downloadedBytes),
                                        DeviceFormatters.formatBytes(prog.totalBytes)
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = DevSpecPalette.Emerald
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = DevSpecPalette.Emerald
                                )
                            }
                        }

                        otaStatusMessage?.let { msg ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = msg, style = MaterialTheme.typography.bodySmall, color = DevSpecPalette.Emerald)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        val apkUrl = info.apkDownloadUrl
                        val readyApk = downloadedApk
                        if (readyApk != null && readyApk.exists()) {
                            Button(
                                onClick = {
                                    if (!OtaUpdater.canInstallUnknownApps(context)) {
                                        otaStatusMessage = "Enable 'Install unknown apps' for DevSpec, then tap Install again."
                                        context.startActivity(OtaUpdater.buildInstallPermissionIntent(context))
                                    } else {
                                        OtaUpdater.launchInstaller(context, readyApk)
                                            .onFailure { updateError = it.message ?: "Failed to launch installer" }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DevSpecPalette.Emerald, contentColor = Color(0xFF042117)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Install Downloaded Update", fontWeight = FontWeight.Bold)
                            }
                        } else if (apkUrl != null) {
                            Button(
                                onClick = {
                                    if (!OtaUpdater.canInstallUnknownApps(context)) {
                                        otaStatusMessage = "Allow 'Install unknown apps' for DevSpec first, then tap OTA Update again."
                                        context.startActivity(OtaUpdater.buildInstallPermissionIntent(context))
                                        return@Button
                                    }
                                    downloadingOta = true
                                    updateError = null
                                    otaStatusMessage = null
                                    val fileName = "DevSpec-v${info.latestVersion}-${info.matchedAbi ?: "update"}.apk"
                                    scope.launch {
                                        val res = OtaUpdater.downloadApk(
                                            context = context,
                                            urlString = apkUrl,
                                            fileName = fileName,
                                            onProgress = { p ->
                                                withContext(Dispatchers.Main) { downloadProgress = p }
                                            }
                                        )
                                        downloadingOta = false
                                        res.onSuccess { file ->
                                            downloadedApk = file
                                            otaStatusMessage = "Download complete — launching installer..."
                                            OtaUpdater.launchInstaller(context, file)
                                                .onFailure { updateError = it.message ?: "Failed to launch installer" }
                                        }.onFailure { err ->
                                            updateError = err.message ?: "OTA download failed"
                                        }
                                    }
                                },
                                enabled = !downloadingOta,
                                colors = ButtonDefaults.buttonColors(containerColor = DevSpecPalette.Emerald, contentColor = Color(0xFF042117)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (downloadingOta) "Downloading OTA..." else "Download & Install (OTA)", fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.releasePageUrl)))
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open GitHub Releases Page")
                        }
                    }
                } else {
                    Text(
                        text = "Check chulit/in-your-spek for newer releases and install the matching per-ABI APK inside the app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                updateError?.let { err ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = err, style = MaterialTheme.typography.bodySmall, color = DevSpecPalette.Rose)
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        checkingUpdate = true
                        updateError = null
                        otaStatusMessage = null
                        downloadedApk = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                UpdateChecker.checkLatestRelease(
                                    currentVersion = BuildConfig.VERSION_NAME,
                                    supportedAbis = Build.SUPPORTED_ABIS.toList()
                                )
                            }
                            checkingUpdate = false
                            result.onSuccess { updateInfo = it }
                                .onFailure { updateError = it.message ?: "Failed to check updates" }
                        }
                    },
                    enabled = !checkingUpdate && !downloadingOta,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (info == null) "Check for Updates" else "Check Again")
                }
            }
        }

        item {
            BentoCard(title = "Appearance", icon = Icons.Default.Palette, accent = DevSpecPalette.Indigo) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = themeSettings.darkTheme,
                        onCheckedChange = { themePreferences.setDarkTheme(it) }
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dynamic Color", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                "Use Material You wallpaper palette",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = themeSettings.dynamicColor,
                            onCheckedChange = { themePreferences.setDynamicColor(it) }
                        )
                    }
                }
            }
        }
    }
}
