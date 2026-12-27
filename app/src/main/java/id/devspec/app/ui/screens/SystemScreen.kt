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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.util.BrandInfo
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.ui.components.DataRow
import id.devspec.app.ui.components.SectionHeader
import id.devspec.app.ui.components.TonalGroup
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
    val codename = remember(sys.sdkInt) { BrandInfo.androidCodename(sys.sdkInt) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            SectionHeader(title = "Operating system")
            TonalGroup {
                DataRow("Android version", "${sys.androidVersion} ($codename)")
                DataRow("API level", "SDK ${sys.sdkInt}")
                DataRow("Security patch", sys.securityPatch)
                DataRow("Build ID", sys.buildId, monospace = true)
                DataRow("Build type", sys.buildType)
                DataRow("Bootloader", sys.bootloader, monospace = true)
                DataRow("Baseband / radio", sys.radioVersion, monospace = true)
                DataRow("Runtime", sys.javaVmVersion)
                DataRow("Kernel", sys.kernelVersion, monospace = true, showDivider = false)
            }
        }

        item {
            SectionHeader(title = "Device identity")
            TonalGroup {
                DataRow("Brand", sys.brand)
                DataRow("Manufacturer", sys.manufacturer)
                DataRow("Model code", sys.model, monospace = true)
                DataRow("Codename", sys.deviceCodename, monospace = true)
                DataRow("Product", sys.product, monospace = true, showDivider = false)
            }
        }

        item {
            SectionHeader(title = "Security & environment")
            TonalGroup {
                DataRow(
                    "Root access",
                    if (sys.rootDetected) "Detected" else "Not detected",
                    valueColor = if (sys.rootDetected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                )
                DataRow("Check detail", sys.rootReason)
                DataRow("Emulator", if (sys.isEmulator) "Yes" else "No")
                DataRow("Locale", sys.locale)
                DataRow("Time zone", sys.timeZone)
                DataRow("Uptime", DeviceFormatters.formatDuration(sys.uptimeMs))
                DataRow("Deep sleep", DeviceFormatters.formatDuration(sys.deepSleepMs), showDivider = false)
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
