package id.yourspec.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.yourspec.app.BuildConfig
import id.yourspec.app.data.util.AppUpdateInfo
import id.yourspec.app.data.util.DeviceFormatters
import id.yourspec.app.data.util.DownloadProgress
import id.yourspec.app.data.util.OtaUpdater
import id.yourspec.app.data.util.ThemePreferences
import id.yourspec.app.data.util.UpdateChecker
import id.yourspec.app.ui.components.DataRow
import id.yourspec.app.ui.components.SectionHeader
import id.yourspec.app.ui.components.TonalGroup
import id.yourspec.app.ui.navigation.YourSpecRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private data class MenuLink(
    val route: YourSpecRoute,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

private val menuLinks = listOf(
    MenuLink(YourSpecRoute.TOOLS, "Tools", "Floating monitor, battery history, LAN, USB, GPS & integrity", Icons.Default.Tune),
    MenuLink(YourSpecRoute.NETWORK, "Network", "Wi-Fi, cellular, IPv4 & IPv6 addresses", Icons.Default.Wifi),
    MenuLink(YourSpecRoute.CAMERA, "Camera", "Camera2 sensors, aperture, ISO & RAW", Icons.Default.CameraAlt),
    MenuLink(YourSpecRoute.SENSORS, "Sensors", "Device sensors & live waveform", Icons.Default.Sensors),
    MenuLink(YourSpecRoute.APPS, "Apps", "Installed packages & permissions", Icons.Default.Apps),
    MenuLink(YourSpecRoute.BENCHMARKS, "Benchmarks", "CPU, RAM, storage & GPU shader tests", Icons.Default.Speed),
    MenuLink(YourSpecRoute.TESTS, "Hardware tests", "17 interactive checks including mic & biometrics", Icons.Default.Build)
)

@Composable
fun MoreMenuScreen(
    themePreferences: ThemePreferences,
    onNavigate: (YourSpecRoute) -> Unit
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            SectionHeader(title = "Diagnostics")
            TonalGroup {
                menuLinks.forEachIndexed { idx, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                role = androidx.compose.ui.semantics.Role.Button,
                                onClick = { onNavigate(entry.route) }
                            )
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .size(40.dp)
                                .then(
                                    Modifier.background(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = entry.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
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
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                        )
                    }
                    if (idx < menuLinks.lastIndex) {
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        item {
            SectionHeader(title = "App updates", trailing = "v${BuildConfig.VERSION_NAME}")
            TonalGroup {
                Column(modifier = Modifier.padding(vertical = 10.dp)) {
                    val info = updateInfo
                    if (checkingUpdate) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Checking GitHub Releases…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (info != null) {
                        DataRow("Current version", "v${info.currentVersion}")
                        DataRow(
                            "Latest release",
                            "v${info.latestVersion}",
                            valueColor = if (info.isUpdateAvailable) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                        )
                        DataRow(
                            "Status",
                            if (info.isUpdateAvailable) "Update available" else "Up to date",
                            showDivider = info.isUpdateAvailable && info.matchedAbi != null
                        )
                        if (info.isUpdateAvailable && info.matchedAbi != null) {
                            DataRow("Target ABI", info.matchedAbi, monospace = true, showDivider = false)
                        }
                        if (info.isUpdateAvailable && info.releaseNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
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
                                        "Downloading %d%% (%s / %s)",
                                        (prog.fraction * 100f).toInt(),
                                        DeviceFormatters.formatBytes(prog.downloadedBytes),
                                        DeviceFormatters.formatBytes(prog.totalBytes)
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                        }

                        otaStatusMessage?.let { msg ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                        }

                        if (info.isUpdateAvailable) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val apkUrl = info.apkDownloadUrl
                            val readyApk = downloadedApk
                            if (readyApk != null && readyApk.exists()) {
                                Button(
                                    onClick = {
                                        if (!OtaUpdater.canInstallUnknownApps(context)) {
                                            otaStatusMessage = "Allow 'Install unknown apps' for Your spec, then tap Install again."
                                            context.startActivity(OtaUpdater.buildInstallPermissionIntent(context))
                                        } else {
                                            OtaUpdater.launchInstaller(context, readyApk)
                                                .onFailure { updateError = it.message ?: "Failed to launch installer" }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Install downloaded update")
                                }
                            } else if (apkUrl != null) {
                                Button(
                                    onClick = {
                                        if (!OtaUpdater.canInstallUnknownApps(context)) {
                                            otaStatusMessage = "Allow 'Install unknown apps' for Your spec first, then try again."
                                            context.startActivity(OtaUpdater.buildInstallPermissionIntent(context))
                                            return@Button
                                        }
                                        downloadingOta = true
                                        updateError = null
                                        otaStatusMessage = null
                                        val fileName = "YourSpec-v${info.latestVersion}-${info.matchedAbi ?: "update"}.apk"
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
                                                otaStatusMessage = "Download complete. Launching installer…"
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
                                    Text(if (downloadingOta) "Downloading…" else "Download & install update")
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
                                Text("Open GitHub Releases")
                            }
                        }
                    } else {
                        Text(
                            text = "Check chulit/in-your-spek for a newer release and install the matching ABI APK directly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    updateError?.let { err ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    androidx.compose.material3.FilledTonalButton(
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
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(if (info == null) "Check for updates" else "Check again")
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Appearance")
            TonalGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Dark theme", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                    Switch(
                        checked = themeSettings.darkTheme,
                        onCheckedChange = { themePreferences.setDarkTheme(it) }
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Dynamic color", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "Match system wallpaper palette",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = themeSettings.dynamicColor,
                            onCheckedChange = { themePreferences.setDynamicColor(it) }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
