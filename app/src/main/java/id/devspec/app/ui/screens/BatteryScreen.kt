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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.ui.components.MetricBar
import id.devspec.app.ui.components.SectionCard
import id.devspec.app.ui.components.SpecRow
import id.devspec.app.ui.theme.DevSpecTertiary
import id.devspec.app.ui.theme.DevSpecWarning
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

@Composable
fun BatteryScreen(viewModel: DeviceViewModel) {
    val info by viewModel.battery.collectAsStateWithLifecycle()

    if (info == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val bat = info!!
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "Live Charge", trailing = bat.status.uppercase()) {
                Text(
                    text = "${bat.level}%",
                    style = MaterialTheme.typography.displaySmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = if (bat.level <= 20) DevSpecWarning else DevSpecTertiary
                )
                Spacer(modifier = Modifier.height(8.dp))
                MetricBar(
                    label = "Power Source: ${bat.plugged}",
                    valueText = String.format(Locale.US, "%.1f °C", bat.temperatureC),
                    progress = bat.level / 100f,
                    color = if (bat.level <= 20) DevSpecWarning else DevSpecTertiary
                )
            }
        }
        item {
            SectionCard(title = "Electrical Readings") {
                SpecRow("Voltage", "${bat.voltageMv} mV")
                SpecRow(
                    "Current",
                    bat.currentMa?.let { String.format(Locale.US, "%.0f mA", it) } ?: "N/A"
                )
                SpecRow(
                    "Power",
                    bat.powerWatts?.let { String.format(Locale.US, "%.2f W", it) } ?: "N/A",
                    showDivider = false
                )
            }
        }
        item {
            SectionCard(title = "Battery Details") {
                SpecRow("Health", bat.health)
                SpecRow("Technology", bat.technology)
                SpecRow("Charge Counter", bat.chargeCounterMah?.let { String.format(Locale.US, "%.0f mAh", it) } ?: "N/A")
                SpecRow("Est. Capacity", bat.capacityEstimateMah?.let { "$it mAh" } ?: "N/A")
                SpecRow("Cycle Count", bat.cycleCount?.toString() ?: "Restricted / Android 14+", showDivider = false)
            }
        }
    }
}
