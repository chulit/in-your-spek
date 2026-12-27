package id.devspec.app.ui.screens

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.util.ThemePreferences
import id.devspec.app.ui.components.SectionCard
import id.devspec.app.ui.navigation.DevSpecRoute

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
    val themeSettings by themePreferences.settings.collectAsStateWithLifecycle()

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
