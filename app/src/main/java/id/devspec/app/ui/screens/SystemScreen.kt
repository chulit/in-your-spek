package id.devspec.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.ui.components.SectionCard
import id.devspec.app.ui.components.SpecRow
import id.devspec.app.ui.theme.DevSpecError
import id.devspec.app.ui.theme.DevSpecTertiary
import id.devspec.app.ui.viewmodel.DeviceViewModel

@Composable
fun SystemScreen(viewModel: DeviceViewModel) {
    val info by viewModel.system.collectAsStateWithLifecycle()

    if (info == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val sys = info!!
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "Device Identity") {
                SpecRow("Brand", sys.brand)
                SpecRow("Manufacturer", sys.manufacturer)
                SpecRow("Model", sys.model)
                SpecRow("Device Codename", sys.deviceCodename)
                SpecRow("Product", sys.product, showDivider = false)
            }
        }
        item {
            SectionCard(title = "Android & Build") {
                SpecRow("Android Version", sys.androidVersion)
                SpecRow("API Level", "SDK ${sys.sdkInt}")
                SpecRow("Security Patch", sys.securityPatch)
                SpecRow("Build ID", sys.buildId)
                SpecRow("Build Type", sys.buildType)
                SpecRow("Bootloader", sys.bootloader)
                SpecRow("Radio / Baseband", sys.radioVersion)
                SpecRow("Runtime", sys.javaVmVersion)
                SpecRow("Kernel", sys.kernelVersion, showDivider = false)
            }
        }
        item {
            SectionCard(title = "Security & Environment") {
                SpecRow(
                    "Root Access",
                    if (sys.rootDetected) "Detected" else "Not Detected",
                    valueColor = if (sys.rootDetected) DevSpecError else DevSpecTertiary
                )
                SpecRow("Root Details", sys.rootReason)
                SpecRow("Emulator", if (sys.isEmulator) "Yes" else "No")
                SpecRow("Locale", sys.locale)
                SpecRow("Time Zone", sys.timeZone)
                SpecRow("Uptime", DeviceFormatters.formatDuration(sys.uptimeMs))
                SpecRow(
                    "Deep Sleep",
                    DeviceFormatters.formatDuration(sys.deepSleepMs),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    showDivider = false
                )
            }
        }
    }
}
