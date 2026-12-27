package id.devspec.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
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
import id.devspec.app.ui.components.SectionCard
import id.devspec.app.ui.components.SpecRow
import id.devspec.app.ui.navigation.DevSpecRoute
import id.devspec.app.ui.theme.DevSpecError
import id.devspec.app.ui.theme.DevSpecTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private data class MenuEntry(
    val route: DevSpecRoute,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

private val menuEntries = listOf(
    MenuEntry(DevSpecRoute.TOOLS, "Pro Tools", "Floating monitor, Battery Monitor 2, USB, Wi-Fi & Integrity", Icons.Default.Tune),
    MenuEntry(DevSpecRoute.NETWORK, "Network", "Wi-Fi, cellular, IPv4 & IPv6 addresses", Icons.Default.Wifi),
    MenuEntry(DevSpecRoute.CAMERA, "Camera", "Camera2 API sensors, aperture, ISO & RAW", Icons.Default.CameraAlt),
    MenuEntry(DevSpecRoute.SENSORS, "Sensors", "All device sensors & live waveform graph", Icons.Default.Sensors),
    MenuEntry(DevSpecRoute.APPS, "Apps & Permissions", "Inspect installed packages and permissions", Icons.Default.Apps),
    MenuEntry(DevSpecRoute.BENCHMARKS, "Benchmarks", "Local CPU, RAM & storage speed tests", Icons.Default.Speed),
    MenuEntry(DevSpecRoute.TESTS, "Hardware Tests", "12 tests: torch, audio, mic, biometrics, touch & more", Icons.Default.Build)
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(menuEntries) { entry ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(entry.route) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = entry.icon,
                        contentDescription = entry.title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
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
            SectionCard(title = "OTA App Updates", trailing = "v${BuildConfig.VERSION_NAME}") {
                val info = updateInfo
                if (checkingUpdate) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Checking GitHub Releases...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (info != null) {
                    SpecRow("Current Version", "v${info.currentVersion}")
                    SpecRow(
                        "Latest Release",
                        "v${info.latestVersion}",
                        valueColor = if (info.isUpdateAvailable) DevSpecTertiary else MaterialTheme.colorScheme.onSurface
                    )
                    SpecRow(
                        "Status",
                        if (info.isUpdateAvailable) "Update Available" else "Up to Date",
                        valueColor = if (info.isUpdateAvailable) DevSpecTertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        showDivider = info.isUpdateAvailable
                    )

                    if (info.isUpdateAvailable) {
                        if (info.matchedAbi != null) {
                            Text(
                                text = "Target ABI: ${info.matchedAbi}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (info.releaseNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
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
                                    modifier = Modifier.fillMaxWidth()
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
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Downloading update...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        otaStatusMessage?.let { msg ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = DevSpecTertiary
                            )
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
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Install Downloaded Update")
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
                                                withContext(Dispatchers.Main) {
                                                    downloadProgress = p
                                                }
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
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (downloadingOta) "Downloading OTA..." else "Download & Install (OTA)")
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
                        text = "Check chulit/in-your-spek for newer releases and download + install the matching per-ABI APK directly inside the app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                updateError?.let { err ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = err, style = MaterialTheme.typography.bodySmall, color = DevSpecError)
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
            Spacer(modifier = Modifier.height(4.dp))
            SectionCard(title = "Appearance") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark Mode", style = MaterialTheme.typography.bodyMedium)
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
                            Text("Dynamic Color", style = MaterialTheme.typography.bodyMedium)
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
