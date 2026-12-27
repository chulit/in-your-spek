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
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.data.util.SocDatabase
import id.devspec.app.ui.components.SectionCard
import id.devspec.app.ui.components.SpecRow
import id.devspec.app.ui.theme.DevSpecTertiary
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

@Composable
fun HardwareScreen(viewModel: DeviceViewModel) {
    val info by viewModel.hardware.collectAsStateWithLifecycle()

    if (info == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val hw = info!!
    val socSpec = SocDatabase.lookup(hw.socName, hw.hardwareBoard)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "Processor / SoC") {
                SpecRow("SoC", socSpec?.commercialName ?: hw.socName, if (socSpec != null) DevSpecTertiary else androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                if (socSpec != null) {
                    SpecRow("Raw Platform", hw.socName)
                    SpecRow("Process Node", socSpec.processNode)
                    SpecRow("GPU (Database)", socSpec.gpu)
                    SpecRow("Core Layout", socSpec.cpuLayout)
                }
                SpecRow("Manufacturer", socSpec?.manufacturer ?: hw.socManufacturer)
                SpecRow("Board / Hardware", hw.hardwareBoard)
                SpecRow("Cores", "${hw.cpuCoreCount}")
                SpecRow("Architecture", hw.cpuArchitecture)
                SpecRow("Supported ABIs", hw.cpuAbis.joinToString(", "))
                SpecRow("Frequency Range", hw.cpuFrequencyRange, showDivider = false)
            }
        }
        item {
            SectionCard(title = "Graphics & Display") {
                SpecRow("Graphics API", hw.glInfo)
                SpecRow("Resolution", hw.displayResolution)
                SpecRow("Density", "${hw.displayDensityDpi} dpi")
                SpecRow("Refresh Rate", String.format(Locale.US, "%.1f Hz", hw.displayRefreshRateHz))
                SpecRow(
                    "Est. Size",
                    if (hw.displaySizeInches > 0f) String.format(Locale.US, "%.2f in", hw.displaySizeInches) else "N/A",
                    showDivider = false
                )
            }
        }
        item {
            SectionCard(title = "Memory & Storage") {
                SpecRow("Total RAM", DeviceFormatters.formatBytes(hw.ramTotalBytes))
                SpecRow("Available RAM", DeviceFormatters.formatBytes(hw.ramAvailableBytes))
                SpecRow("Total Storage", DeviceFormatters.formatBytes(hw.storageTotalBytes))
                SpecRow("Available Storage", DeviceFormatters.formatBytes(hw.storageAvailableBytes), showDivider = false)
            }
        }
        item {
            SectionCard(title = "Hardware Features") {
                SpecRow("Bluetooth", if (hw.hasBluetooth) "Supported" else "No")
                SpecRow("NFC", if (hw.hasNfc) "Supported" else "No")
                SpecRow("Fingerprint", if (hw.hasFingerprint) "Supported" else "No")
                SpecRow("IR Blaster", if (hw.hasIrBlaster) "Supported" else "No", showDivider = false)
            }
        }
    }
}
