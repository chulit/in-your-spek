package id.devspec.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.HealthAndSafety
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
import id.devspec.app.ui.components.AccentPill
import id.devspec.app.ui.components.BentoCard
import id.devspec.app.ui.components.BentoInfoPair
import id.devspec.app.ui.components.DevSpecPalette
import id.devspec.app.ui.components.HeroGradientCard
import id.devspec.app.ui.components.MiniStatTile
import id.devspec.app.ui.components.RingGauge
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

@Composable
fun BatteryScreen(viewModel: DeviceViewModel) {
    val info by viewModel.battery.collectAsStateWithLifecycle()

    if (info == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = DevSpecPalette.Emerald)
        }
        return
    }

    val bat = info!!
    val accent = when {
        bat.temperatureC >= 42f -> DevSpecPalette.Rose
        bat.level <= 20 || bat.temperatureC >= 38f -> DevSpecPalette.Amber
        else -> DevSpecPalette.Emerald
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroGradientCard(accentStart = accent, accentEnd = DevSpecPalette.Cyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RingGauge(
                        progress = bat.level / 100f,
                        color = accent,
                        centerText = "${bat.level}%",
                        size = 104.dp,
                        strokeWidth = 11.dp
                    )
                    Spacer(modifier = Modifier.width(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LIVE BATTERY",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = bat.status,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AccentPill(bat.plugged, DevSpecPalette.Sky)
                            AccentPill(bat.health, accent)
                        }
                    }
                }
            }
        }

        item {
            BentoCard(title = "Electrical Telemetry", icon = Icons.Default.Bolt, accent = DevSpecPalette.Cyan) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStatTile("VOLTAGE", "${bat.voltageMv} mV", DevSpecPalette.Sky, Modifier.weight(1f))
                    MiniStatTile(
                        "CURRENT",
                        bat.currentMa?.let { String.format(Locale.US, "%.0f mA", it) } ?: "N/A",
                        DevSpecPalette.Cyan,
                        Modifier.weight(1f)
                    )
                    MiniStatTile(
                        "POWER",
                        bat.powerWatts?.let { String.format(Locale.US, "%.2f W", it) } ?: "N/A",
                        DevSpecPalette.Emerald,
                        Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            BentoCard(title = "Cell & Health Details", icon = Icons.Default.HealthAndSafety, accent = accent) {
                BentoInfoPair("Temperature", String.format(Locale.US, "%.1f °C", bat.temperatureC), "Technology", bat.technology)
                Spacer(modifier = Modifier.height(8.dp))
                BentoInfoPair(
                    "Charge Counter",
                    bat.chargeCounterMah?.let { String.format(Locale.US, "%.0f mAh", it) } ?: "N/A",
                    "Est. Capacity",
                    bat.capacityEstimateMah?.let { "$it mAh" } ?: "N/A"
                )
                Spacer(modifier = Modifier.height(8.dp))
                BentoInfoPair(
                    "Health Status",
                    bat.health,
                    "Cycle Count",
                    bat.cycleCount?.toString() ?: "Restricted / API 34+",
                    leftColor = accent
                )
            }
        }

        item {
            BentoCard(title = "Power Source", icon = Icons.Default.BatteryChargingFull, accent = DevSpecPalette.Indigo) {
                BentoInfoPair("Connection", bat.plugged, "Charging State", bat.status)
            }
        }
    }
}
