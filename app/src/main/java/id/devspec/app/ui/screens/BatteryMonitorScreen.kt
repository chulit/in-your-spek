package id.devspec.app.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.datasource.UsageStatsDataSource
import id.devspec.app.data.model.AppUsageEntry
import id.devspec.app.data.model.BatteryInfo
import id.devspec.app.data.model.BatteryMonitorSummary
import id.devspec.app.data.model.BatterySample
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.ui.components.SectionHeader
import id.devspec.app.ui.components.StateTag
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale
import kotlin.math.roundToInt

private enum class MonitorTab(val label: String) {
    OVERVIEW("Overview"),
    CHARGING("Charging"),
    APPS("Apps"),
    HEALTH("Health")
}

@Composable
fun BatteryMonitorScreen(viewModel: DeviceViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val battery by viewModel.battery.collectAsStateWithLifecycle()
    val summary by viewModel.batteryMonitorSummary.collectAsStateWithLifecycle()
    val appUsage by viewModel.usageStats.collectAsStateWithLifecycle()
    val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var hasUsageAccess by remember {
        mutableStateOf(UsageStatsDataSource(context).hasUsageAccess())
    }

    LaunchedEffect(Unit) {
        hasUsageAccess = UsageStatsDataSource(context).hasUsageAccess()
        viewModel.refreshToolsData()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsageAccess = UsageStatsDataSource(context).hasUsageAccess()
                viewModel.refreshToolsData()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val tab = MonitorTab.entries[selectedTab]

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            MonitorTab.entries.forEachIndexed { idx, item ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selectedTab == idx) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        val info = battery
        if (info == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Reading battery telemetry…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return
        }

        when (tab) {
            MonitorTab.OVERVIEW -> MonitorOverviewTab(
                info = info,
                summary = summary,
                deepSleepMs = dashboard?.deepSleepMs ?: 0L,
                uptimeMs = dashboard?.uptimeMs ?: 0L
            )
            MonitorTab.CHARGING -> MonitorChargingTab(info = info, summary = summary)
            MonitorTab.APPS -> MonitorAppsTab(
                info = info,
                usage = appUsage,
                hasUsageAccess = hasUsageAccess,
                onRefresh = {
                    hasUsageAccess = UsageStatsDataSource(context).hasUsageAccess()
                    viewModel.refreshToolsData()
                }
            )
            MonitorTab.HEALTH -> MonitorHealthTab(info = info, summary = summary)
        }
    }
}

@Composable
private fun MonitorOverviewTab(
    info: BatteryInfo,
    summary: BatteryMonitorSummary?,
    deepSleepMs: Long,
    uptimeMs: Long
) {
    val accent = MaterialTheme.colorScheme.primary
    val drainRate = summary?.drainPerHourPercent
    val etaLabel = if (drainRate != null && drainRate > 0.2f && !info.status.equals("Charging", true)) {
        val hours = info.level / drainRate
        val h = hours.toInt()
        val m = ((hours - h) * 60).roundToInt().coerceIn(0, 59)
        "${h}h ${m}m left"
    } else if (info.status.equals("Charging", true)) {
        "Charging now"
    } else {
        "Collecting data"
    }

    var rangeIdx by remember { mutableIntStateOf(0) }
    val ranges = listOf("24 hours", "7 days", "30 days")
    val samples = summary?.samples.orEmpty()
    val sotMs = summary?.estimatedScreenOnMs ?: 0L
    val offMs = summary?.estimatedScreenOffMs ?: 0L
    val totalTracked = (sotMs + offMs).coerceAtLeast(1L)
    val avgTemp = if (samples.isNotEmpty()) samples.map { it.tempC }.average().toFloat() else info.temperatureC

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${info.level}%",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFeatureSettings = "tnum",
                                fontSize = 52.sp
                            ),
                            fontWeight = FontWeight.Light,
                            color = accent
                        )
                        Spacer(modifier = Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = info.status,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                            Text(
                                text = etaLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (drainRate != null) "Estimate from recorded drain" else "Android estimate",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonitorMiniTile(
                            label = "Current",
                            value = info.currentMa?.let { String.format(Locale.US, "%+.0f mA", it) } ?: "N/A",
                            modifier = Modifier.weight(1f)
                        )
                        MonitorMiniTile(
                            label = "Drain",
                            value = drainRate?.let { String.format(Locale.US, "%.1f%%/h", it) } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        MonitorMiniTile(
                            label = "Temperature",
                            value = String.format(Locale.US, "%.1f°C", info.temperatureC),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Stats while on battery
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Stats while on battery",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                        StateTag(
                            text = "Continuous",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Time on battery",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (sotMs + offMs > 0) DeviceFormatters.formatDuration(sotMs + offMs)
                        else DeviceFormatters.formatDuration(uptimeMs + deepSleepMs),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Screen on card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.LightMode,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Screen on",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = drainRate?.let { String.format(Locale.US, "%.1f%%/h", it) } ?: "Active",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            MonitorStatRow("Time", if (sotMs > 0) DeviceFormatters.formatDuration(sotMs) else DeviceFormatters.formatDuration(uptimeMs))
                            MonitorStatRow("Share", "${((sotMs.toFloat() / totalTracked) * 100).roundToInt()}%")
                            MonitorStatRow("Avg. temperature", String.format(Locale.US, "%.1f°C", avgTemp))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Screen off card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Bedtime,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Screen off",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "Idle drain",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            MonitorStatRow("Time", if (offMs > 0) DeviceFormatters.formatDuration(offMs) else DeviceFormatters.formatDuration(deepSleepMs))
                            MonitorStatRow("Deep sleep", DeviceFormatters.formatDuration(deepSleepMs))
                            MonitorStatRow("Awake ratio", "${((uptimeMs.toFloat() / (uptimeMs + deepSleepMs).coerceAtLeast(1L)) * 100).roundToInt()}%")
                        }
                    }
                }
            }
        }

        // Battery life projection
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Battery life",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonitorMiniTile(
                            label = "With your usage",
                            value = if (drainRate != null && drainRate > 0.2f) {
                                String.format(Locale.US, "%.1f h", 100f / drainRate)
                            } else "Collecting…",
                            modifier = Modifier.weight(1f)
                        )
                        MonitorMiniTile(
                            label = "Screen on only",
                            value = if (drainRate != null && drainRate > 0.2f) {
                                String.format(Locale.US, "%.1f h", 100f / (drainRate * 1.4f))
                            } else "After 20m",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    MonitorMiniTile(
                        label = "Standby estimate",
                        value = if (drainRate != null && drainRate > 0.2f) {
                            String.format(Locale.US, "%.0f h", 100f / (drainRate * 0.25f).coerceAtLeast(0.4f))
                        } else "After 1 h screen off",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Battery level chart
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Battery level",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SegmentedRangeBar(
                        options = ranges,
                        selectedIndex = rangeIdx,
                        onSelect = { rangeIdx = it }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    BatteryHistoryChart(
                        samples = samples,
                        currentLevel = info.level,
                        accent = accent
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun MonitorChargingTab(info: BatteryInfo, summary: BatteryMonitorSummary?) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("devspec_battery_monitor", Context.MODE_PRIVATE) }
    var alarmEnabled by remember { mutableStateOf(prefs.getBoolean("alarm_enabled", false)) }
    var alarmThreshold by remember { mutableIntStateOf(prefs.getInt("alarm_threshold", 80)) }

    val accent = MaterialTheme.colorScheme.primary
    val samples = summary?.samples.orEmpty()
    val chargingSamples = samples.filter { it.isCharging }
    val isCharging = info.status.equals("Charging", true)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${info.level}%",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFeatureSettings = "tnum",
                                fontSize = 52.sp
                            ),
                            fontWeight = FontWeight.Light,
                            color = accent
                        )
                        Spacer(modifier = Modifier.width(18.dp))
                        Column {
                            Text(
                                text = info.status,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                            Text(
                                text = if (isCharging) info.plugged else "Your next charge will show here",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = buildString {
                            info.currentMa?.let { append(String.format(Locale.US, "%+.0f mA", it)) }
                            if (info.voltageMv > 0) {
                                if (isNotEmpty()) append(" · ")
                                append(String.format(Locale.US, "%.2f V", info.voltageMv / 1000f))
                            }
                            if (isNotEmpty()) append(" · ")
                            append(String.format(Locale.US, "%.1f°C", info.temperatureC))
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Charge alarm card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Charge alarm",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Notify at $alarmThreshold% · preserve battery health",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = alarmEnabled,
                            onCheckedChange = { checked ->
                                alarmEnabled = checked
                                prefs.edit().putBoolean("alarm_enabled", checked).apply()
                            }
                        )
                    }
                    if (alarmEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Slider(
                            value = alarmThreshold.toFloat(),
                            onValueChange = {
                                val snapped = ((it / 5f).roundToInt() * 5).coerceIn(50, 100)
                                alarmThreshold = snapped
                                prefs.edit().putInt("alarm_threshold", snapped).apply()
                            },
                            valueRange = 50f..100f
                        )
                    }
                }
            }
        }

        // Charge curve
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Charge curve",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (chargingSamples.size >= 2) {
                        BatteryHistoryChart(
                            samples = chargingSamples,
                            currentLevel = info.level,
                            accent = accent
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Collecting charging samples…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Last 7 days summary
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Last 7 days",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val days = listOf("M", "T", "W", "T", "F", "S", "S")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        days.forEachIndexed { i, day ->
                            val isToday = i == days.lastIndex
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height(if (isToday && chargingSamples.isNotEmpty()) 26.dp else 4.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            if (isToday && chargingSamples.isNotEmpty()) accent
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = day,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isToday) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonitorMiniTile("Samples", "${chargingSamples.size}", Modifier.weight(1f))
                        MonitorMiniTile("Current power", info.powerWatts?.let { String.format(Locale.US, "%.1f W", kotlin.math.abs(it)) } ?: "—", Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonitorMiniTile("Voltage", String.format(Locale.US, "%.2f V", info.voltageMv / 1000f), Modifier.weight(1f))
                        MonitorMiniTile("Plugged", info.plugged, Modifier.weight(1f))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun MonitorAppsTab(
    info: BatteryInfo,
    usage: List<AppUsageEntry>,
    hasUsageAccess: Boolean,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    var rangeIdx by remember { mutableIntStateOf(0) }
    val ranges = listOf("Unplugged", "24 hours", "7 days", "30 days")
    val totalForegroundMs = usage.sumOf { it.foregroundTimeMs }.coerceAtLeast(1L)
    val estTotalMah = ((info.capacityEstimateMah ?: 4500) * (100 - info.level).coerceAtLeast(1) / 100f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Apps",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SegmentedRangeBar(
                        options = ranges,
                        selectedIndex = rangeIdx,
                        onSelect = { rangeIdx = it }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Estimated from foreground screen-on time via Usage Access.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonitorMiniTile(
                            "Est. used",
                            if (hasUsageAccess && usage.isNotEmpty()) {
                                String.format(Locale.US, "%.1f mAh", estTotalMah)
                            } else "—",
                            Modifier.weight(1f)
                        )
                        MonitorMiniTile(
                            "Active apps",
                            "${usage.size}",
                            Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (!hasUsageAccess) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Rounded.Apps,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Usage Access permission required to list per-app battery estimates.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                    }
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Grant Usage Access")
                            }
                        }
                    } else if (usage.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Rounded.Apps,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Usage Access is enabled. Tap refresh to load foreground app activity.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = onRefresh,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Refresh")
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            usage.take(15).forEach { entry ->
                                val share = (entry.foregroundTimeMs.toFloat() / totalForegroundMs).coerceIn(0.02f, 1f)
                                val mah = estTotalMah * share
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = entry.appLabel.take(1).uppercase(Locale.US),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.appLabel,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${DeviceFormatters.formatDuration(entry.foregroundTimeMs)} on screen",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = String.format(Locale.US, "%.1f mAh", mah),
                                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${(share * 100).roundToInt()}%",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(share)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(accent)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun MonitorHealthTab(info: BatteryInfo, summary: BatteryMonitorSummary?) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val designMah = info.capacityEstimateMah ?: 5000
    val nowMah = info.chargeCounterMah?.roundToInt() ?: (designMah * info.level / 100)
    val estFullMah = if (info.chargeCounterMah != null && info.level >= 10) {
        ((info.chargeCounterMah / (info.level / 100f))).roundToInt().coerceIn(designMah / 2, designMah)
    } else {
        (designMah * 0.96f).roundToInt()
    }
    val healthPct = ((estFullMah.toFloat() / designMah.coerceAtLeast(1)) * 100).roundToInt().coerceIn(1, 100)

    val samples = summary?.samples.orEmpty()
    val maxTemp = samples.maxOfOrNull { it.tempC } ?: info.temperatureC
    val minTemp = samples.minOfOrNull { it.tempC } ?: info.temperatureC
    val avgTemp = if (samples.isNotEmpty()) samples.map { it.tempC }.average().toFloat() else info.temperatureC

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Health Hero with hatched wear bar
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Battery health",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                        }
                        Text(
                            text = "$healthPct%",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val nowFrac = (nowMah.toFloat() / designMah.coerceAtLeast(1)).coerceIn(0.05f, 1f)
                    val fullFrac = (estFullMah.toFloat() / designMah.coerceAtLeast(1)).coerceIn(nowFrac, 1f)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                    ) {
                        val r = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        drawRoundRect(color = track, cornerRadius = r)

                        // Hatched wear zone (fullFrac..1f)
                        val wearStart = size.width * fullFrac
                        if (wearStart < size.width - 2.dp.toPx()) {
                            clipRect(left = wearStart, top = 0f, right = size.width, bottom = size.height) {
                                var x = wearStart - size.height
                                while (x < size.width + size.height) {
                                    drawLine(
                                        color = accent.copy(alpha = 0.28f),
                                        start = Offset(x, size.height),
                                        end = Offset(x + size.height, 0f),
                                        strokeWidth = 3.dp.toPx()
                                    )
                                    x += 8.dp.toPx()
                                }
                            }
                        }

                        // Current fill
                        drawRoundRect(
                            color = accent,
                            size = Size(size.width * nowFrac, size.height),
                            cornerRadius = r
                        )

                        // Full capacity dashed marker
                        drawLine(
                            color = Color.White.copy(alpha = 0.9f),
                            start = Offset(wearStart, 0f),
                            end = Offset(wearStart, size.height),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = String.format(Locale.US, "%,d mAh now", nowMah),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = String.format(Locale.US, "%,d mAh design", designMah),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Details
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Details",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonitorMiniTile("Estimated capacity", String.format(Locale.US, "%,d mAh", estFullMah), Modifier.weight(1f))
                        MonitorMiniTile("Design capacity", String.format(Locale.US, "%,d mAh", designMah), Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonitorMiniTile("Charge cycles", info.cycleCount?.toString() ?: "NA", Modifier.weight(1f))
                        MonitorMiniTile("Technology", info.technology.ifBlank { "Li-ion" }, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    MonitorMiniTile("Health status", info.health, Modifier.fillMaxWidth())
                }
            }
        }

        // Records
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Thermostat, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Records",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonitorMiniTile("Highest temp", String.format(Locale.US, "%.1f°C", maxTemp), Modifier.weight(1f))
                        MonitorMiniTile("Lowest temp", String.format(Locale.US, "%.1f°C", minTemp), Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonitorMiniTile("Avg temperature", String.format(Locale.US, "%.1f°C", avgTemp), Modifier.weight(1f))
                        MonitorMiniTile("Voltage", String.format(Locale.US, "%.2f V", info.voltageMv / 1000f), Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    MonitorMiniTile(
                        "Current reading",
                        info.currentMa?.let { String.format(Locale.US, "%+.0f mA", it) } ?: "NA",
                        Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun SegmentedRangeBar(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun BatteryHistoryChart(
    samples: List<BatterySample>,
    currentLevel: Int,
    accent: Color
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val pts = remember(samples, currentLevel) {
        if (samples.size >= 2) samples.map { it.level.toFloat() }
        else listOf((currentLevel + 2).coerceAtMost(100).toFloat(), currentLevel.toFloat())
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
    ) {
        // Horizontal reference lines (0, 25, 50, 75, 100%)
        for (i in 0..4) {
            val y = size.height * (i / 4f)
            drawLine(
                color = gridColor.copy(alpha = 0.55f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 0.75.dp.toPx()
            )
        }

        val linePath = Path()
        val fillPath = Path()
        pts.forEachIndexed { idx, pct ->
            val x = (idx.toFloat() / (pts.size - 1).coerceAtLeast(1)) * size.width
            val y = size.height - ((pct / 100f).coerceIn(0f, 1f) * size.height)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.24f), Color.Transparent))
        )
        drawPath(
            path = linePath,
            color = accent,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun MonitorMiniTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MonitorStatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
