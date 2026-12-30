package id.yourspec.app.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.yourspec.app.data.datasource.AppBatteryDetailStats
import id.yourspec.app.data.datasource.UsageStatsDataSource
import id.yourspec.app.data.model.AppUsageEntry
import id.yourspec.app.data.model.BatteryInfo
import id.yourspec.app.data.model.BatteryMonitorSummary
import id.yourspec.app.data.model.BatterySample
import id.yourspec.app.data.util.DeviceFormatters
import id.yourspec.app.service.BatteryMonitorService
import id.yourspec.app.ui.components.AppIcon
import id.yourspec.app.ui.components.SectionHeader
import id.yourspec.app.ui.components.StateTag
import id.yourspec.app.ui.viewmodel.DeviceViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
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
    var monitorRunning by remember {
        mutableStateOf(BatteryMonitorService.isRunning)
    }
    var optIgnored by remember {
        mutableStateOf(BatteryMonitorService.isBatteryOptimizationIgnored(context))
    }

    LaunchedEffect(Unit) {
        hasUsageAccess = UsageStatsDataSource(context).hasUsageAccess()
        monitorRunning = BatteryMonitorService.isRunning
        optIgnored = BatteryMonitorService.isBatteryOptimizationIgnored(context)
        viewModel.refreshToolsData()
        viewModel.refreshStage5Tools()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsageAccess = UsageStatsDataSource(context).hasUsageAccess()
                monitorRunning = BatteryMonitorService.isRunning
                optIgnored = BatteryMonitorService.isBatteryOptimizationIgnored(context)
                viewModel.refreshToolsData()
                viewModel.refreshStage5Tools()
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

        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "monitor_tab"
        ) { targetTab ->
            when (targetTab) {
                MonitorTab.OVERVIEW -> MonitorOverviewTab(
                    info = info,
                    summary = summary,
                    deepSleepMs = dashboard?.deepSleepMs ?: 0L,
                    uptimeMs = dashboard?.uptimeMs ?: 0L,
                    monitorRunning = monitorRunning,
                    optIgnored = optIgnored,
                    onStartMonitor = {
                        runCatching { BatteryMonitorService.start(context) }
                        monitorRunning = true
                    },
                    onFixOptimization = {
                        runCatching {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        }.onFailure {
                            runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                        }
                    }
                )
                MonitorTab.CHARGING -> MonitorChargingTab(
                    info = info,
                    summary = summary,
                    onEnsureMonitorStarted = {
                        if (!BatteryMonitorService.isRunning) {
                            runCatching { BatteryMonitorService.start(context) }
                            monitorRunning = true
                        }
                    }
                )
                MonitorTab.APPS -> MonitorAppsTab(
                    info = info,
                    usage = appUsage,
                    hasUsageAccess = hasUsageAccess,
                    lastChargeEndMs = summary?.lastChargeSession?.endTimeMs,
                    onRefresh = {
                        hasUsageAccess = UsageStatsDataSource(context).hasUsageAccess()
                        viewModel.refreshToolsData()
                        viewModel.refreshStage5Tools()
                    }
                )
                MonitorTab.HEALTH -> MonitorHealthTab(info = info, summary = summary)
            }
        }
    }
}

private enum class StatsFilterMode(val label: String, val chipLabel: String) {
    CONTINUOUS("Continuous", "Continuous"),
    SINCE_LAST_FULL("Since last full charge", "Since full"),
    SINCE_UNPLUGGED("Since unplugged", "Unplugged"),
    TODAY("Today", "Today"),
    LAST_24H("Last 24 hours", "Last 24h"),
    LAST_7D("Last 7 days", "Last 7d"),
    SINCE_NOW("Since now", "Since now"),
    CUSTOM("Since a date and time…", "Custom")
}

@Composable
private fun MonitorOverviewTab(
    info: BatteryInfo,
    summary: BatteryMonitorSummary?,
    deepSleepMs: Long,
    uptimeMs: Long,
    monitorRunning: Boolean,
    optIgnored: Boolean,
    onStartMonitor: () -> Unit,
    onFixOptimization: () -> Unit
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    val prefs = remember { context.getSharedPreferences("yourspec_battery_monitor", Context.MODE_PRIVATE) }
    var bannerDismissed by remember { mutableStateOf(false) }
    var showStatsDialog by remember { mutableStateOf(false) }

    var filterMode by remember {
        val saved = prefs.getString("stats_filter_mode", StatsFilterMode.CONTINUOUS.name)
        mutableStateOf(runCatching { StatsFilterMode.valueOf(saved ?: "") }.getOrDefault(StatsFilterMode.CONTINUOUS))
    }
    var customAnchorMs by remember {
        mutableLongStateOf(prefs.getLong("stats_custom_anchor_ms", 0L))
    }

    val allSamples = summary?.samples.orEmpty()
    val lastChargeEndMs = summary?.lastChargeSession?.endTimeMs
    val lastFullChargeEndMs = remember(summary, allSamples) {
        summary?.chargingSessions?.firstOrNull { it.endLevel >= 95 }?.endTimeMs
            ?: allSamples.lastOrNull { it.isCharging && it.level >= 95 }?.timestampMs
            ?: lastChargeEndMs
    }
    val lastUnpluggedMs = remember(allSamples, lastChargeEndMs) {
        allSamples.lastOrNull { it.isCharging }?.timestampMs ?: lastChargeEndMs
    }

    val filterStartMs = remember(filterMode, customAnchorMs, lastFullChargeEndMs, lastUnpluggedMs) {
        val now = System.currentTimeMillis()
        when (filterMode) {
            StatsFilterMode.CONTINUOUS -> 0L
            StatsFilterMode.SINCE_LAST_FULL -> lastFullChargeEndMs ?: 0L
            StatsFilterMode.SINCE_UNPLUGGED -> lastUnpluggedMs ?: 0L
            StatsFilterMode.TODAY -> Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            StatsFilterMode.LAST_24H -> now - 24L * 60L * 60L * 1000L
            StatsFilterMode.LAST_7D -> now - 7L * 24L * 60L * 60L * 1000L
            StatsFilterMode.SINCE_NOW, StatsFilterMode.CUSTOM -> customAnchorMs
        }
    }

    val scopedSamples = remember(allSamples, filterMode, filterStartMs) {
        if (filterMode == StatsFilterMode.CONTINUOUS || filterStartMs <= 0L) {
            allSamples
        } else {
            allSamples.filter { it.timestampMs >= filterStartMs }
        }
    }
    val scopedSummary = remember(scopedSamples, filterMode) {
        if (filterMode != StatsFilterMode.CONTINUOUS) {
            id.yourspec.app.data.datasource.BatteryHistoryDb.computeSummary(scopedSamples)
        } else {
            summary
        }
    }

    if (showStatsDialog) {
        ShowStatsDialog(
            selectedMode = filterMode,
            onDismiss = { showStatsDialog = false },
            onSelect = { mode ->
                if (mode == StatsFilterMode.SINCE_NOW) {
                    val now = System.currentTimeMillis()
                    filterMode = mode
                    customAnchorMs = now
                    prefs.edit()
                        .putString("stats_filter_mode", mode.name)
                        .putLong("stats_custom_anchor_ms", now)
                        .apply()
                    showStatsDialog = false
                } else if (mode == StatsFilterMode.CUSTOM) {
                    showStatsDialog = false
                    val cal = Calendar.getInstance().apply {
                        if (customAnchorMs > 0L) timeInMillis = customAnchorMs
                    }
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            cal.set(Calendar.YEAR, year)
                            cal.set(Calendar.MONTH, month)
                            cal.set(Calendar.DAY_OF_MONTH, day)
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    cal.set(Calendar.HOUR_OF_DAY, hour)
                                    cal.set(Calendar.MINUTE, minute)
                                    cal.set(Calendar.SECOND, 0)
                                    cal.set(Calendar.MILLISECOND, 0)
                                    val picked = cal.timeInMillis
                                    filterMode = StatsFilterMode.CUSTOM
                                    customAnchorMs = picked
                                    prefs.edit()
                                        .putString("stats_filter_mode", StatsFilterMode.CUSTOM.name)
                                        .putLong("stats_custom_anchor_ms", picked)
                                        .apply()
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                true
                            ).show()
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                } else {
                    filterMode = mode
                    prefs.edit().putString("stats_filter_mode", mode.name).apply()
                    showStatsDialog = false
                }
            }
        )
    }

    val drainRate = scopedSummary?.drainPerHourPercent
    val onDrain = scopedSummary?.screenOnDrainPerHr
    val offDrain = scopedSummary?.screenOffDrainPerHr
    val designMah = info.capacityEstimateMah ?: 4500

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
    val samples = remember(allSamples, rangeIdx) {
        val windowMs = when (rangeIdx) {
            0 -> 24L * 60L * 60L * 1000L
            1 -> 7L * 24L * 60L * 60L * 1000L
            else -> 30L * 24L * 60L * 60L * 1000L
        }
        val cutoff = System.currentTimeMillis() - windowMs
        allSamples.filter { it.timestampMs >= cutoff }
    }
    val sotMs = scopedSummary?.estimatedScreenOnMs ?: 0L
    val offMs = scopedSummary?.estimatedScreenOffMs ?: 0L
    val totalTracked = (sotMs + offMs).coerceAtLeast(1L)
    val onTemp = scopedSummary?.screenOnAvgTempC ?: info.temperatureC
    val offTemp = scopedSummary?.screenOffAvgTempC ?: info.temperatureC
    val pluggedInMs = scopedSummary?.totalPluggedInMs ?: 0L
    val heldAwakeMs = (uptimeMs - sotMs).coerceAtLeast(0L)
    val dailyStats = summary?.dailyChargingStats.orEmpty()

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
                                text = if (drainRate != null) "Estimate from recorded drain" else "Start monitor for live tracking",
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

        // Background monitoring status / Fix this banner with Dismiss
        if ((!monitorRunning || !optIgnored) && !bannerDismissed) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (!monitorRunning) "Monitoring was off" else "Battery optimization active",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (!monitorRunning) {
                                        "Turn on to record drain, charge curves & alarms automatically."
                                    } else {
                                        "Allow unrestricted background use so logging never pauses."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.TextButton(
                                onClick = { bannerDismissed = true }
                            ) {
                                Text("Dismiss")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { if (!monitorRunning) onStartMonitor() else onFixOptimization() },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(if (!monitorRunning) "Start" else "Fix this")
                            }
                        }
                    }
                }
            }
        }

        // Stats while on battery with Continuous / Since last charge selector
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
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showStatsDialog = true }
                        ) {
                            Text(
                                text = "${filterMode.chipLabel} ▾",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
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
                                    text = onDrain?.let { String.format(Locale.US, "%.1f%%/h", it) } ?: "Active",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            MonitorStatRow("Time", if (sotMs > 0) DeviceFormatters.formatDuration(sotMs) else DeviceFormatters.formatDuration(uptimeMs))
                            val onDrop = scopedSummary?.screenOnPercentDrop ?: 0
                            MonitorStatRow(
                                "Usage",
                                if (onDrop > 0) "$onDrop% · ${(onDrop / 100f * designMah).roundToInt()} mAh"
                                else "${((sotMs.toFloat() / totalTracked) * 100).roundToInt()}% share"
                            )
                            MonitorStatRow("Avg. temperature", String.format(Locale.US, "%.1f°C", onTemp))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Screen off card (with Held awake)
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
                                    text = offDrain?.let { String.format(Locale.US, "%.1f%%/h", it) } ?: "Idle drain",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            MonitorStatRow("Time", if (offMs > 0) DeviceFormatters.formatDuration(offMs) else DeviceFormatters.formatDuration(deepSleepMs))
                            val offDrop = scopedSummary?.screenOffPercentDrop ?: 0
                            MonitorStatRow(
                                "Usage",
                                if (offDrop > 0) "$offDrop% · ${(offDrop / 100f * designMah).roundToInt()} mAh"
                                else "—"
                            )
                            MonitorStatRow("Avg. temperature", String.format(Locale.US, "%.1f°C", offTemp))
                            MonitorStatRow("Deep sleep", DeviceFormatters.formatDuration(deepSleepMs))
                            val awakePct = ((heldAwakeMs.toFloat() / (heldAwakeMs + deepSleepMs).coerceAtLeast(1L)) * 100f)
                            MonitorStatRow(
                                "Held awake",
                                String.format(Locale.US, "%s (%.1f%%)", DeviceFormatters.formatDuration(heldAwakeMs), awakePct)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Time plugged in: ${if (pluggedInMs > 0L) DeviceFormatters.formatDuration(pluggedInMs) else "0m"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                        text = "Battery life from ${info.level}%",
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
                                formatHoursMinutes(info.level / drainRate)
                            } else "Collecting…",
                            modifier = Modifier.weight(1f)
                        )
                        MonitorMiniTile(
                            label = "Screen on only",
                            value = if (onDrain != null && onDrain > 0.2f) {
                                formatHoursMinutes(info.level / onDrain)
                            } else if (drainRate != null && drainRate > 0.2f) {
                                formatHoursMinutes(info.level / (drainRate * 1.4f))
                            } else "After 20m",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonitorMiniTile(
                            label = "Standby",
                            value = if (offDrain != null && offDrain > 0.1f) {
                                formatHoursMinutes(info.level / offDrain)
                            } else if (drainRate != null && drainRate > 0.2f) {
                                formatHoursMinutes(info.level / (drainRate * 0.25f).coerceAtLeast(0.4f))
                            } else "After 1h off",
                            modifier = Modifier.weight(1f)
                        )
                        MonitorMiniTile(
                            label = "Screen on share",
                            value = if (sotMs + offMs > 0L) {
                                "${((sotMs.toFloat() / totalTracked) * 100).roundToInt()}% of time"
                            } else "—",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Battery use 7-day bar chart card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Battery use",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val drains = dailyStats.mapNotNull { it.drainPercentPerHr }
                    val avgDrain = if (drains.isNotEmpty()) drains.average().toFloat() else (drainRate ?: 0f)
                    val maxDrain = (drains.maxOrNull() ?: avgDrain).coerceAtLeast(5f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(86.dp)
                    ) {
                        // Dashed average line
                        if (avgDrain > 0.1f) {
                            val lineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            Canvas(modifier = Modifier.fillMaxSize().padding(bottom = 22.dp)) {
                                val frac = (avgDrain / (maxDrain * 1.15f)).coerceIn(0.1f, 0.9f)
                                val y = size.height * (1f - frac)
                                drawLine(
                                    color = lineColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            dailyStats.forEach { stat ->
                                val d = stat.drainPercentPerHr ?: 0f
                                val barH = if (d > 0.1f) {
                                    (d / (maxDrain * 1.15f) * 52f).coerceIn(8f, 52f).dp
                                } else 4.dp
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (d > 0.1f) {
                                        Text(
                                            text = String.format(Locale.US, "%.1f", d),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFeatureSettings = "tnum",
                                                fontSize = 8.5.sp
                                            ),
                                            color = if (stat.isToday) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(24.dp)
                                            .height(barH)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (d > 0.1f) accent
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            )
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = stat.dayInitial,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (stat.isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (stat.isToday) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (avgDrain > 0.1f) {
                            String.format(Locale.US, "Average on battery: %.1f%%/h", avgDrain)
                        } else {
                            "Average on battery: Collecting…"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Battery level chart + 5-track timeline swimlanes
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
                    if (samples.size >= 2) {
                        Spacer(modifier = Modifier.height(12.dp))
                        ActivitySwimlaneStrip(samples = samples, accent = accent)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun ShowStatsDialog(
    selectedMode: StatsFilterMode,
    onDismiss: () -> Unit,
    onSelect: (StatsFilterMode) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Text(
                    text = "Show stats",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                StatsFilterMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(mode) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == selectedMode,
                            onClick = { onSelect(mode) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
private fun MonitorChargingTab(
    info: BatteryInfo,
    summary: BatteryMonitorSummary?,
    onEnsureMonitorStarted: () -> Unit
) {
    val context = LocalContext.current
    val initialPrefs = remember { BatteryMonitorService.getAlarmPrefs(context) }
    var alarmEnabled by remember { mutableStateOf(initialPrefs.first) }
    var alarmThreshold by remember { mutableIntStateOf(initialPrefs.second) }

    val accent = MaterialTheme.colorScheme.primary
    val powerColor = Color(0xFFF59E0B)
    val samples = summary?.samples.orEmpty()
    val chargingSamples = samples.filter { it.isCharging }
    val sessions = summary?.chargingSessions.orEmpty()
    val lastSession = summary?.lastChargeSession
    val dailyStats = summary?.dailyChargingStats.orEmpty()
    val isCharging = info.status.equals("Charging", true)
    val designMah = info.capacityEstimateMah ?: 4500

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero card: Last charge or live charging delta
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
                            text = if (lastSession != null && !isCharging) {
                                "+${lastSession.chargedPercent}%"
                            } else {
                                "${info.level}%"
                            },
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFeatureSettings = "tnum",
                                fontSize = 48.sp
                            ),
                            fontWeight = FontWeight.Light,
                            color = accent
                        )
                        Spacer(modifier = Modifier.width(18.dp))
                        Column {
                            Text(
                                text = if (isCharging) info.status else if (lastSession != null) "Last charge" else info.status,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                            Text(
                                text = when {
                                    isCharging -> info.plugged
                                    lastSession != null -> DeviceFormatters.formatDuration(lastSession.durationMs)
                                    else -> "Your next charge will show here"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!isCharging && lastSession != null) {
                                Text(
                                    text = formatRelativeAgo(lastSession.endTimeMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = buildString {
                            append("Now: ")
                            info.currentMa?.let { append(String.format(Locale.US, "%+.0f mA", it)) }
                            if (info.voltageMv > 0) {
                                append(" · ")
                                append(String.format(Locale.US, "%.2f V", info.voltageMv / 1000f))
                            }
                            append(" · ")
                            append(String.format(Locale.US, "%.1f°C", info.temperatureC))
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Real Charge alarm card wired to BatteryMonitorService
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
                                BatteryMonitorService.setAlarmPrefs(context, checked, alarmThreshold)
                                if (checked) onEnsureMonitorStarted()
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
                                BatteryMonitorService.setAlarmPrefs(context, alarmEnabled, snapped)
                            },
                            valueRange = 50f..100f
                        )
                    }
                }
            }
        }

        // Last charge session Details grid
        if (lastSession != null) {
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
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MonitorMiniTile(
                                label = "Charged",
                                value = "+${lastSession.chargedPercent}% · ${lastSession.estimatedMah(designMah)} mAh",
                                modifier = Modifier.weight(1f)
                            )
                            MonitorMiniTile(
                                label = "Duration",
                                value = DeviceFormatters.formatDuration(lastSession.durationMs),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MonitorMiniTile(
                                label = "Average power",
                                value = if (lastSession.avgPowerW > 0.1f) String.format(Locale.US, "%.1f W", lastSession.avgPowerW) else "—",
                                modifier = Modifier.weight(1f)
                            )
                            MonitorMiniTile(
                                label = "Peak power",
                                value = if (lastSession.peakPowerW > 0.1f) String.format(Locale.US, "%.1f W", lastSession.peakPowerW) else "—",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        MonitorMiniTile(
                            label = "Max temperature",
                            value = String.format(Locale.US, "%.1f°C", lastSession.maxTempC),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Charge curve (dual-series: Level % + Power W)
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
                            text = "Charge curve",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                        if (chargingSamples.size >= 2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Level", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(powerColor))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Power", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (chargingSamples.size >= 2) {
                        ChargeCurveDualChart(
                            samples = chargingSamples,
                            levelColor = accent,
                            powerColor = powerColor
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

        // Real Last 7 days bar chart & metrics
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
                    val maxPct = (dailyStats.maxOfOrNull { it.chargedPercent } ?: 0).coerceAtLeast(10)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        dailyStats.forEach { stat ->
                            val barH = if (stat.chargedPercent > 0) {
                                (stat.chargedPercent.toFloat() / maxPct * 52f).coerceIn(10f, 52f).dp
                            } else 4.dp
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (stat.chargedPercent > 0) {
                                    Text(
                                        text = "+${stat.chargedPercent}%",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum",
                                            fontSize = 8.5.sp
                                        ),
                                        color = accent
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height(barH)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            if (stat.chargedPercent > 0) accent
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stat.dayInitial,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (stat.isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (stat.isToday) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    val totalCharges = dailyStats.sumOf { it.chargesCount }
                    val totalTimeMs = dailyStats.sumOf { it.chargingTimeMs }
                    val totalChargedPct = dailyStats.sumOf { it.chargedPercent }
                    val avgWValues = dailyStats.map { it.avgPowerW }.filter { it > 0.1f }
                    val avgPower7d = if (avgWValues.isNotEmpty()) avgWValues.average().toFloat() else 0f

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonitorMiniTile("Charges", "$totalCharges", Modifier.weight(1f))
                        MonitorMiniTile("Time charging", if (totalTimeMs > 0L) DeviceFormatters.formatDuration(totalTimeMs) else "—", Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonitorMiniTile(
                            "Charged",
                            if (totalChargedPct > 0) "+$totalChargedPct% · ${(totalChargedPct / 100f * designMah).roundToInt()} mAh" else "—",
                            Modifier.weight(1f)
                        )
                        MonitorMiniTile(
                            "Average power",
                            if (avgPower7d > 0.1f) String.format(Locale.US, "%.1f W", avgPower7d) else info.powerWatts?.let { String.format(Locale.US, "%.1f W", kotlin.math.abs(it)) } ?: "—",
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Charging session history
        if (sessions.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "History",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
                        sessions.take(10).forEachIndexed { idx, s ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dateFmt.format(Date(s.startTimeMs)),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${s.startLevel}% → ${s.endLevel}% · ${DeviceFormatters.formatDuration(s.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (s.avgPowerW > 0.1f) String.format(Locale.US, "%.1f W", s.avgPowerW) else "+${s.chargedPercent}%",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%d mAh · %.1f°C", s.estimatedMah(designMah), s.maxTempC),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (idx < sessions.take(10).lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

private fun formatHoursMinutes(hours: Float): String {
    val totalMin = (hours * 60f).roundToInt().coerceAtLeast(0)
    val h = totalMin / 60
    val m = totalMin % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}

private fun formatRelativeAgo(timeMs: Long): String {
    val diffMin = ((System.currentTimeMillis() - timeMs) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMin < 1L -> "Just now"
        diffMin < 60L -> "$diffMin min ago"
        diffMin < 24 * 60L -> "${diffMin / 60L}h ago"
        else -> "${diffMin / (24 * 60L)}d ago"
    }
}

@Composable
private fun ActivitySwimlaneStrip(
    samples: List<BatterySample>,
    accent: Color
) {
    val screenOffColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val deepSleepColor = Color(0xFF10B981)
    val heldAwakeColor = Color(0xFFFB923C)
    val chargingColor = Color(0xFFF59E0B)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        SwimlaneRow("Screen on", samples, accent, trackColor) { it.isScreenOn && !it.isCharging }
        SwimlaneRow("Screen off", samples, screenOffColor, trackColor) { !it.isScreenOn && !it.isCharging }
        SwimlaneRow("Deep sleep", samples, deepSleepColor, trackColor) { !it.isScreenOn && !it.isCharging && kotlin.math.abs(it.currentMa) < 180 }
        SwimlaneRow("Held awake", samples, heldAwakeColor, trackColor) { !it.isScreenOn && !it.isCharging && kotlin.math.abs(it.currentMa) >= 180 }
        SwimlaneRow("Charging", samples, chargingColor, trackColor) { it.isCharging }
    }
}

@Composable
private fun SwimlaneRow(
    label: String,
    samples: List<BatterySample>,
    activeColor: Color,
    trackColor: Color,
    predicate: (BatterySample) -> Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(64.dp)
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        ) {
            drawRect(color = trackColor)
            val n = samples.size.coerceAtLeast(1)
            val segW = size.width / n
            samples.forEachIndexed { idx, s ->
                if (predicate(s)) {
                    drawRect(
                        color = activeColor,
                        topLeft = Offset(idx * segW, 0f),
                        size = Size(segW.coerceAtLeast(2f), size.height)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChargeCurveDualChart(
    samples: List<BatterySample>,
    levelColor: Color,
    powerColor: Color
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val maxPower = (samples.maxOfOrNull { kotlin.math.abs(it.powerWatts) } ?: 10f).coerceAtLeast(5f)
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Y-axis: Level %
            Column(
                modifier = Modifier.width(34.dp).fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text("100%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = labelColor)
                Text("50%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = labelColor)
                Text("0%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = labelColor)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
            ) {
                val w = size.width
                val h = size.height
                val step = (w / (samples.size - 1).coerceAtLeast(1))

                // Subtle horizontal grid lines
                listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                    val y = h * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 0.75.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                }

                // Level % area + line
                val levelPath = Path()
                val fillPath = Path()
                samples.forEachIndexed { i, s ->
                    val x = i * step
                    val y = h - (s.level.coerceIn(0, 100) / 100f) * h
                    if (i == 0) {
                        levelPath.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        levelPath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo((samples.size - 1) * step, h)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(levelColor.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
                drawPath(
                    path = levelPath,
                    color = levelColor,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Power (W) curve overlay
                if (samples.any { kotlin.math.abs(it.powerWatts) > 0.2f }) {
                    val powerPath = Path()
                    samples.forEachIndexed { i, s ->
                        val x = i * step
                        val y = h - (kotlin.math.abs(s.powerWatts) / (maxPower * 1.15f)).coerceIn(0f, 1f) * h
                        if (i == 0) powerPath.moveTo(x, y) else powerPath.lineTo(x, y)
                    }
                    drawPath(
                        path = powerPath,
                        color = powerColor,
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            // Right Y-axis: Power W
            Column(
                modifier = Modifier.width(34.dp).fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start
            ) {
                Text(String.format(Locale.US, "%.0f W", maxPower * 1.15f), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = powerColor)
                Text(String.format(Locale.US, "%.0f W", maxPower * 0.58f), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = powerColor.copy(alpha = 0.8f))
                Text("0 W", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = labelColor)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        // X-axis timestamps
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(timeFmt.format(Date(samples.first().timestampMs)), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = labelColor)
            Text(timeFmt.format(Date(samples[samples.size / 2].timestampMs)), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = labelColor)
            Text(timeFmt.format(Date(samples.last().timestampMs)), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = labelColor)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonitorAppsTab(
    info: BatteryInfo,
    usage: List<AppUsageEntry>,
    hasUsageAccess: Boolean,
    lastChargeEndMs: Long?,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    var rangeIdx by remember { mutableIntStateOf(0) }
    var selectedApp by remember { mutableStateOf<AppUsageEntry?>(null) }
    var rangedUsage by remember { mutableStateOf(usage) }
    val ranges = listOf("Unplugged", "24 hours", "7 days", "30 days")

    LaunchedEffect(rangeIdx, hasUsageAccess, lastChargeEndMs, usage) {
        if (!hasUsageAccess) {
            rangedUsage = emptyList()
            return@LaunchedEffect
        }
        val now = System.currentTimeMillis()
        val startMs = when (rangeIdx) {
            0 -> lastChargeEndMs ?: (now - 24L * 60L * 60L * 1000L)
            1 -> now - 24L * 60L * 60L * 1000L
            2 -> now - 7L * 24L * 60L * 60L * 1000L
            else -> now - 30L * 24L * 60L * 60L * 1000L
        }
        rangedUsage = withContext(Dispatchers.IO) {
            UsageStatsDataSource(context).readTopAppsForRange(startMs, now, limit = 15)
        }.ifEmpty { if (rangeIdx <= 1) usage else emptyList() }
    }

    val activeUsage = rangedUsage
    val totalForegroundMs = activeUsage.sumOf { it.foregroundTimeMs }.coerceAtLeast(1L)
    val designMah = info.capacityEstimateMah ?: 4500
    val estTotalMah = (designMah * (100 - info.level).coerceAtLeast(1) / 100f)

    selectedApp?.let { app ->
        val share = (app.foregroundTimeMs.toFloat() / totalForegroundMs).coerceIn(0.01f, 1f)
        val estAppMah = estTotalMah * share
        AppBatteryDetailSheet(
            entry = app,
            rangeLabel = ranges[rangeIdx],
            estMah = estAppMah,
            designMah = designMah,
            shareOfAllUse = share,
            accent = accent,
            onDismiss = { selectedApp = null }
        )
    }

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
                    SegmentedRangeBar(
                        options = ranges,
                        selectedIndex = rangeIdx,
                        onSelect = { rangeIdx = it }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Estimated from foreground screen-on time via Usage Access. Tap an app for details.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonitorMiniTile(
                            "Est. used",
                            if (hasUsageAccess && activeUsage.isNotEmpty()) {
                                String.format(Locale.US, "%.1f mAh", estTotalMah)
                            } else "—",
                            Modifier.weight(1f)
                        )
                        MonitorMiniTile(
                            "Active apps",
                            "${activeUsage.size}",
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
                    } else if (activeUsage.isEmpty()) {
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
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            activeUsage.take(15).forEach { entry ->
                                val share = (entry.foregroundTimeMs.toFloat() / totalForegroundMs).coerceIn(0.02f, 1f)
                                val mah = estTotalMah * share
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedApp = entry }
                                        .padding(vertical = 4.dp, horizontal = 2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AppIcon(
                                            packageName = entry.packageName,
                                            appLabel = entry.appLabel,
                                            size = 36.dp,
                                            shape = CircleShape
                                        )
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
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppBatteryDetailSheet(
    entry: AppUsageEntry,
    rangeLabel: String,
    estMah: Float,
    designMah: Int,
    shareOfAllUse: Float,
    accent: Color,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var detailStats by remember(entry.packageName) { mutableStateOf<AppBatteryDetailStats?>(null) }

    LaunchedEffect(entry.packageName) {
        detailStats = withContext(Dispatchers.IO) {
            UsageStatsDataSource(context).readAppDetail7Days(entry.packageName)
        }
    }

    val openAppSettings = {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${entry.packageName}")
            }
            context.startActivity(intent)
        }
    }
    val launchApp = {
        runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(entry.packageName)
            if (intent != null) context.startActivity(intent)
        }
    }

    val batteryPct = ((estMah / designMah.coerceAtLeast(1)) * 100f)
    val screenHours = (entry.foregroundTimeMs / 3_600_000f).coerceAtLeast(0.01f)
    val drainPerHour = batteryPct / screenHours

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            // Header: AppIcon + Label + Package + Settings Gear
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon(
                    packageName = entry.packageName,
                    appLabel = entry.appLabel,
                    size = 42.dp,
                    shape = CircleShape
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.appLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        launchApp()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Open", style = MaterialTheme.typography.labelMedium)
                }
                Spacer(modifier = Modifier.width(2.dp))
                IconButton(onClick = { openAppSettings() }) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = "App info",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            // Battery use hero
            Text(
                text = "Battery use",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
            Text(
                text = "$rangeLabel · estimated from its time on screen",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = String.format(Locale.US, "%.0f mAh", estMah),
                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = String.format(
                    Locale.US,
                    "%.0f%% of battery · %.0f%% of all use",
                    batteryPct.coerceAtLeast(0f),
                    shareOfAllUse * 100f
                ),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Last 7 days bar chart
            Text(
                text = "Last 7 days",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            val points = detailStats?.dailyPoints.orEmpty()
            val maxMs = (points.maxOfOrNull { it.foregroundMs } ?: 0L).coerceAtLeast(60_000L)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                if (points.isEmpty()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    points.forEach { pt ->
                        val barH = if (pt.foregroundMs > 0L) {
                            (pt.foregroundMs.toFloat() / maxMs * 54f).coerceIn(10f, 54f).dp
                        } else 4.dp
                        val dayMah = if (pt.foregroundMs > 0L && entry.foregroundTimeMs > 0L) {
                            (estMah * (pt.foregroundMs.toFloat() / entry.foregroundTimeMs)).roundToInt()
                        } else 0
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (pt.foregroundMs > 0L) {
                                Text(
                                    text = if (dayMah > 0) "${dayMah}m" else DeviceFormatters.formatDuration(pt.foregroundMs),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum",
                                        fontSize = 8.5.sp
                                    ),
                                    color = if (pt.isToday) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(barH)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (pt.foregroundMs > 0L) accent
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = pt.dayInitial,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (pt.isToday) accent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // While on screen
            Text(
                text = "While on screen",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Drain", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f%%/h", drainPerHour.coerceAtMost(99.9f)),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = String.format(Locale.US, "%.0f mAh", estMah),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Screen time", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = DeviceFormatters.formatDuration(entry.foregroundTimeMs),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Last 24 hours",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Activity
            Text(
                text = "Activity",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
            Spacer(modifier = Modifier.height(8.dp))
            val launches = detailStats?.launchCount24h ?: 0
            val avg7dMs = if (points.isNotEmpty()) {
                val activeDays = points.count { it.foregroundMs > 0L }.coerceAtLeast(1)
                points.sumOf { it.foregroundMs } / activeDays
            } else entry.foregroundTimeMs
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Opens (24h)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (detailStats != null) "$launches opens" else "—",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "From usage events",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Daily avg", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = DeviceFormatters.formatDuration(avg7dMs),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Over active days",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonitorHealthTab(info: BatteryInfo, summary: BatteryMonitorSummary?) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val designMah = info.capacityEstimateMah?.takeIf { it > 0 }
    val nowMah = info.chargeCounterMah?.roundToInt()?.takeIf { it > 0 }
    val estFullMah = if (designMah != null && info.chargeCounterMah != null && info.level >= 10) {
        ((info.chargeCounterMah / (info.level / 100f))).roundToInt().coerceIn(designMah / 2, designMah)
    } else {
        null
    }
    val healthPct = if (designMah != null && estFullMah != null) {
        ((estFullMah.toFloat() / designMah) * 100).roundToInt().coerceIn(1, 100)
    } else {
        null
    }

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
                            text = healthPct?.let { "$it%" } ?: "—",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val nowFrac = if (designMah != null && nowMah != null) {
                        (nowMah.toFloat() / designMah).coerceIn(0.05f, 1f)
                    } else {
                        (info.level / 100f).coerceIn(0.05f, 1f)
                    }
                    val fullFrac = if (designMah != null && estFullMah != null) {
                        (estFullMah.toFloat() / designMah).coerceIn(nowFrac, 1f)
                    } else {
                        1f
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                    ) {
                        val r = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        drawRoundRect(color = track, cornerRadius = r)

                        // Hatched wear zone (fullFrac..1f) only when real estimated capacity exists
                        val wearStart = size.width * fullFrac
                        if (estFullMah != null && wearStart < size.width - 2.dp.toPx()) {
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
                        if (estFullMah != null) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.9f),
                                start = Offset(wearStart, 0f),
                                end = Offset(wearStart, size.height),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = nowMah?.let { String.format(Locale.US, "%,d mAh now", it) } ?: "${info.level}% charge",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = designMah?.let { String.format(Locale.US, "%,d mAh design", it) } ?: "Design unavailable",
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
                        MonitorMiniTile(
                            "Estimated capacity",
                            estFullMah?.let { String.format(Locale.US, "%,d mAh", it) } ?: "—",
                            Modifier.weight(1f)
                        )
                        MonitorMiniTile(
                            "Design capacity",
                            designMah?.let { String.format(Locale.US, "%,d mAh", it) } ?: "—",
                            Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonitorMiniTile("Charge cycles", info.cycleCount?.toString() ?: "—", Modifier.weight(1f))
                        MonitorMiniTile("Technology", info.technology.ifBlank { "—" }, Modifier.weight(1f))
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
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val pts = remember(samples, currentLevel) {
        if (samples.size >= 2) samples.map { it.level.toFloat() }
        else listOf((currentLevel + 2).coerceAtMost(100).toFloat(), currentLevel.toFloat())
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(34.dp).fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text("100%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = labelColor)
                Text("50%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = labelColor)
                Text("0%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = labelColor)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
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
        if (samples.size >= 2) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 40.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(timeFmt.format(Date(samples.first().timestampMs)), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = labelColor)
                Text(timeFmt.format(Date(samples[samples.size / 2].timestampMs)), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = labelColor)
                Text(timeFmt.format(Date(samples.last().timestampMs)), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontFeatureSettings = "tnum"), color = labelColor)
            }
        }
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
