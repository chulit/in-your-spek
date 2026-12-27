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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.util.BrandInfo
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.ui.components.AccentPill
import id.devspec.app.ui.components.BentoCard
import id.devspec.app.ui.components.BentoInfoPair
import id.devspec.app.ui.components.BentoInfoTile
import id.devspec.app.ui.components.DevSpecPalette
import id.devspec.app.ui.components.HeroGradientCard
import id.devspec.app.ui.components.MiniStatTile
import id.devspec.app.ui.viewmodel.DeviceViewModel

@Composable
fun SystemScreen(viewModel: DeviceViewModel) {
    val info by viewModel.system.collectAsStateWithLifecycle()

    if (info == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = DevSpecPalette.Indigo)
        }
        return
    }

    val sys = info!!
    val codename = remember(sys.sdkInt) { BrandInfo.androidCodename(sys.sdkInt) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroGradientCard(accentStart = DevSpecPalette.Indigo, accentEnd = DevSpecPalette.Cyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "OPERATING SYSTEM",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = DevSpecPalette.Indigo
                    )
                    AccentPill(
                        text = if (sys.rootDetected) "ROOTED" else "UNROOTED",
                        color = if (sys.rootDetected) DevSpecPalette.Rose else DevSpecPalette.Emerald
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Android ${sys.androidVersion} ($codename)",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStatTile("API", "SDK ${sys.sdkInt}", DevSpecPalette.Cyan, Modifier.weight(1f))
                    MiniStatTile("PATCH", sys.securityPatch, DevSpecPalette.Emerald, Modifier.weight(1f))
                    MiniStatTile("TYPE", sys.buildType.uppercase(), DevSpecPalette.Indigo, Modifier.weight(1f))
                }
            }
        }

        item {
            BentoCard(title = "Device Identity", icon = Icons.Default.PhoneAndroid, accent = DevSpecPalette.Sky) {
                BentoInfoPair("Brand", sys.brand, "Manufacturer", sys.manufacturer)
                Spacer(modifier = Modifier.height(8.dp))
                BentoInfoPair("Model Code", sys.model, "Codename", sys.deviceCodename)
                Spacer(modifier = Modifier.height(8.dp))
                BentoInfoTile("Product", sys.product, modifier = Modifier.fillMaxWidth())
            }
        }

        item {
            BentoCard(title = "Build & Firmware", icon = Icons.Default.Build, accent = DevSpecPalette.Indigo) {
                BentoInfoTile("Build ID", sys.buildId, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                BentoInfoPair("Bootloader", sys.bootloader, "Baseband / Radio", sys.radioVersion)
                Spacer(modifier = Modifier.height(8.dp))
                BentoInfoTile("Runtime", sys.javaVmVersion, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                BentoInfoTile("Kernel", sys.kernelVersion, modifier = Modifier.fillMaxWidth())
            }
        }

        item {
            BentoCard(title = "Security & Environment", icon = Icons.Default.Security, accent = DevSpecPalette.Emerald) {
                BentoInfoPair(
                    "Root Access",
                    if (sys.rootDetected) "Detected" else "Clean",
                    "Emulator",
                    if (sys.isEmulator) "Yes" else "No",
                    leftColor = if (sys.rootDetected) DevSpecPalette.Rose else DevSpecPalette.Emerald
                )
                Spacer(modifier = Modifier.height(8.dp))
                BentoInfoTile("Root Check Note", sys.rootReason, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                BentoInfoPair("Locale", sys.locale, "Time Zone", sys.timeZone)
                Spacer(modifier = Modifier.height(8.dp))
                BentoInfoPair(
                    "Uptime",
                    DeviceFormatters.formatDuration(sys.uptimeMs),
                    "Deep Sleep",
                    DeviceFormatters.formatDuration(sys.deepSleepMs)
                )
            }
        }
    }
}
