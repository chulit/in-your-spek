package id.devspec.app.ui.screens

import android.content.Intent
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.data.model.AppItem
import id.devspec.app.data.model.BatteryInfo
import id.devspec.app.data.model.CpuCoreInfo
import id.devspec.app.data.model.DashboardSnapshot
import id.devspec.app.data.model.HardwareInfo
import id.devspec.app.data.model.NetworkInfo
import id.devspec.app.data.model.SystemInfo
import id.devspec.app.data.util.BrandInfo
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.data.util.DeviceNameResolver
import id.devspec.app.data.util.DeviceReportBuilder
import id.devspec.app.data.util.SocDatabase
import id.devspec.app.ui.components.AndroidVersionLogoBadge
import id.devspec.app.ui.components.BrandLogoBadge
import id.devspec.app.ui.components.DataRow
import id.devspec.app.ui.components.StateTag
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DeviceViewModel,
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null
) {
    val snapshot by viewModel.dashboard.collectAsStateWithLifecycle()
    val hw by viewModel.hardware.collectAsStateWithLifecycle()
    val sys by viewModel.system.collectAsStateWithLifecycle()
    val bat by viewModel.battery.collectAsStateWithLifecycle()
    val net by viewModel.network.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.loadAppsIfNeeded()
    }

    if (snapshot == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(strokeWidth = 2.5.dp)
        }
        return
    }

    val data = snapshot!!
    val brandStyle = remember(context) {
        val marketModel = DeviceNameResolver.resolveMarketName(context)
        BrandInfo.resolve(
            brand = Build.BRAND.orEmpty(),
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = marketModel
        )
    }
    val socCommercialName = remember(data.socName, hw?.hardwareBoard) {
        SocDatabase.lookup(data.socName, hw?.hardwareBoard)
            ?.let { "${it.manufacturer} ${it.commercialName}" }
            ?: data.socName
    }
    val androidCodename = remember { BrandInfo.androidCodename(Build.VERSION.SDK_INT) }

    val ramPct = if (data.ramTotalBytes > 0) data.ramUsedBytes.toFloat() / data.ramTotalBytes else 0f
    val storagePct = if (data.storageTotalBytes > 0) data.storageUsedBytes.toFloat() / data.storageTotalBytes else 0f
    val batteryPct = (data.batteryLevel / 100f).coerceIn(0f, 1f)

    val animatedRam by animateFloatAsState(
        targetValue = ramPct.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "ram_progress"
    )
    val animatedStorage by animateFloatAsState(
        targetValue = storagePct.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "storage_progress"
    )
    val animatedBattery by animateFloatAsState(
        targetValue = batteryPct,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "battery_progress"
    )

    val isHot = data.batteryTempC >= 40f
    val isCharging = data.batteryStatus.equals("Charging", ignoreCase = true) ||
        data.batteryStatus.equals("Full", ignoreCase = true)
    val batteryAccent = when {
        isHot -> MaterialTheme.colorScheme.error
        isCharging -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    val peakCoreMhz = remember(data.cpuCores) {
        data.cpuCores.mapNotNull { it.currentMhz }.maxOrNull()
    }
    val avgCoreRatio = remember(data.cpuCores) {
        val ratios = data.cpuCores.mapNotNull { core ->
            val cur = core.currentMhz
            val max = core.maxMhz
            if (cur != null && max != null && max > 0) {
                (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
            } else {
                null
            }
        }
        if (ratios.isEmpty()) 0f else ratios.average().toFloat()
    }
    val avgCoreMhz = remember(data.cpuCores) {
        val values = data.cpuCores.mapNotNull { it.currentMhz }
        if (values.isEmpty()) null else values.average().toInt()
    }
    val cpuHistory = remember { mutableStateListOf<Float>() }
    LaunchedEffect(data.cpuCores) {
        cpuHistory.add(avgCoreRatio)
        while (cpuHistory.size > 32) {
            cpuHistory.removeAt(0)
        }
    }

    var showOsDialog by remember { mutableStateOf(false) }
    var activeCardDetail by remember { mutableStateOf<DashboardCardDetail?>(null) }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { onRefresh?.invoke() },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // 1. Hero Device Identity Card (clickable for OS details)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button) { showOsDialog = true },
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrandLogoBadge(
                            style = brandStyle,
                            height = 48.dp,
                            minWidth = 68.dp,
                            cornerRadius = 12.dp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = brandStyle.displayTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = socCommercialName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Android ${Build.VERSION.RELEASE} · $androidCodename",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "View OS details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Uptime",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = DeviceFormatters.formatDurationWithSeconds(data.uptimeMs + data.deepSleepMs),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Deep sleep",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${DeviceFormatters.formatDurationWithSeconds(data.deepSleepMs)} (${String.format(Locale.US, "%.0f%%", data.deepSleepPercent)})",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. Live 3x2 Summary Grid (Battery, Network, Apps, Display, RAM, Storage)
        item {
            val isCharging = data.batteryStatus.equals("Charging", ignoreCase = true)
            val estMinutes = remember(bat, data.batteryStatus) {
                val b = bat ?: return@remember null
                val cur = kotlin.math.abs(b.currentMa ?: return@remember null)
                val nowMah = b.chargeCounterMah ?: return@remember null
                if (cur < 10f) return@remember null
                val mins = if (isCharging) {
                    val design = b.capacityEstimateMah?.toFloat() ?: return@remember null
                    (((design - nowMah).coerceAtLeast(0f) / cur) * 60f).toInt()
                } else {
                    ((nowMah / cur) * 60f).toInt()
                }
                mins.takeIf { it in 1..(72 * 60) }
            }
            val batRemText = when {
                data.batteryStatus.equals("Full", ignoreCase = true) -> "Full"
                estMinutes != null -> {
                    val h = estMinutes / 60
                    val m = estMinutes % 60
                    val t = if (h > 0) "${h}h ${m}m" else "${m}m"
                    if (isCharging) "Full in $t" else "Rem. $t"
                }
                data.batteryPowerWatts != null -> String.format(Locale.US, "%.1f W", data.batteryPowerWatts)
                else -> bat?.plugged ?: "—"
            }

            val wifiSignalPct = net?.wifiRssiDbm?.let { rssi ->
                ((rssi + 100) * 2).coerceIn(0, 100)
            }
            val activeNetBars = when {
                net?.isConnected != true -> 0
                wifiSignalPct == null -> 4
                wifiSignalPct >= 80 -> 5
                wifiSignalPct >= 60 -> 4
                wifiSignalPct >= 40 -> 3
                wifiSignalPct >= 20 -> 2
                else -> 1
            }

            val userApps = remember(apps) { apps.count { !it.isSystemApp } }
            val sysApps = remember(apps, userApps) { (apps.size - userApps).coerceAtLeast(0) }

            val socSpec = remember(data.socName, hw?.hardwareBoard) {
                SocDatabase.lookup(data.socName, hw?.hardwareBoard)
            }
            val gpuLabel = socSpec?.gpu ?: hw?.glInfo ?: "—"
            val displayLabel = hw?.let {
                "${it.displayResolution.removeSuffix(" px")}  ${it.displayRefreshRateHz.toInt()}Hz"
            } ?: "—"

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Row 1: Battery & Network
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashBatteryTile(
                        level = data.batteryLevel,
                        tempC = data.batteryTempC,
                        status = data.batteryStatus,
                        subtitle = batRemText,
                        accent = batteryAccent,
                        modifier = Modifier.weight(1f),
                        onClick = { activeCardDetail = DashboardCardDetail.BATTERY }
                    )
                    DashNetworkTile(
                        transport = net?.transportType ?: "Offline",
                        speedText = net?.wifiLinkSpeedMbps?.let { "$it Mbps" }
                            ?: if (net?.isConnected == true) "Connected" else "No link",
                        detailText = if (net?.wifiRssiDbm != null && wifiSignalPct != null) {
                            "$wifiSignalPct%  ${net?.wifiRssiDbm} dBm"
                        } else {
                            net?.operatorName ?: "—"
                        },
                        activeBars = activeNetBars,
                        accent = if (net?.isConnected == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                        onClick = { activeCardDetail = DashboardCardDetail.NETWORK }
                    )
                }

                // Row 2: Apps & Display
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashAppsTile(
                        total = apps.size,
                        userCount = userApps,
                        systemCount = sysApps,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { activeCardDetail = DashboardCardDetail.APPS }
                    )
                    DashDisplayTile(
                        gpuName = gpuLabel,
                        resolutionText = displayLabel,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { activeCardDetail = DashboardCardDetail.DISPLAY }
                    )
                }

                // Row 3: RAM & Storage Ring Gauges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashRingTile(
                        title = "RAM",
                        percent = (ramPct * 100).toInt().coerceIn(0, 100),
                        progress = animatedRam,
                        primaryLine = "${DeviceFormatters.formatBytes(data.ramUsedBytes)} used",
                        secondaryLine = "${DeviceFormatters.formatBytes(data.ramTotalBytes)} total",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { activeCardDetail = DashboardCardDetail.RAM }
                    )
                    DashRingTile(
                        title = "Storage",
                        percent = (storagePct * 100).toInt().coerceIn(0, 100),
                        progress = animatedStorage,
                        primaryLine = "${DeviceFormatters.formatBytes(data.storageUsedBytes)} used",
                        secondaryLine = "${DeviceFormatters.formatBytes(data.storageTotalBytes)} total",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { activeCardDetail = DashboardCardDetail.STORAGE }
                    )
                }
            }
        }

        // 4. Live CPU Frequency Graph Card (rolling area chart + per-core bar chart)
        item {
            CpuFrequencyGraphCard(
                cores = data.cpuCores,
                history = cpuHistory,
                peakMhz = peakCoreMhz,
                avgMhz = avgCoreMhz
            )
        }

        // 5. Primary Actions in the thumb zone (52dp touch targets >= 44dp)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        val report = DeviceReportBuilder.buildTextReport(hw, sys, bat)
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "DevSpec Report - ${data.deviceName}")
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Device Report"))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share report", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                FilledTonalButton(
                    onClick = {
                        val json = DeviceReportBuilder.buildJsonReport(hw, sys, bat)
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "DevSpec Report JSON - ${data.deviceName}")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share JSON Report"))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    }

    if (showOsDialog) {
        DashboardOsDetailDialog(
            sys = sys,
            androidCodename = androidCodename,
            deviceTitle = brandStyle.displayTitle,
            onDismiss = { showOsDialog = false }
        )
    }

    val selectedCard = activeCardDetail
    if (selectedCard != null) {
        DashboardQuickDetailDialog(
            card = selectedCard,
            data = data,
            bat = bat,
            net = net,
            hw = hw,
            apps = apps,
            onDismiss = { activeCardDetail = null }
        )
    }
}

@Composable
private fun VitalTile(
    title: String,
    percent: Int,
    progress: Float,
    detail: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier.size(84.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 7.dp.toPx()
                    val inset = strokeW / 2f
                    val arcSize = androidx.compose.ui.geometry.Size(
                        size.width - strokeW,
                        size.height - strokeW
                    )
                    val topLeft = Offset(inset, inset)
                    val startAngle = 150f
                    val totalSweep = 240f
                    drawArc(
                        color = trackColor,
                        startAngle = startAngle,
                        sweepAngle = totalSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accentColor,
                        startAngle = startAngle,
                        sweepAngle = totalSweep * progress.coerceIn(0f, 1f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CpuFrequencyGraphCard(
    cores: List<CpuCoreInfo>,
    history: List<Float>,
    peakMhz: Int?,
    avgMhz: Int?
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = "CPU frequency",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = DeviceFormatters.formatMhz(peakMhz),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${cores.size} cores",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (avgMhz != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Avg ${DeviceFormatters.formatMhz(avgMhz)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Rolling average frequency area/line graph
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                val w = size.width
                val h = size.height
                val topPad = 6.dp.toPx()
                val bottomPad = 4.dp.toPx()
                val usableH = h - topPad - bottomPad

                // Subtle horizontal reference grid lines (0%, 50%, 100%)
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = topPad + usableH * (1f - frac)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val maxSamples = 32
                val samples = if (history.isEmpty()) listOf(0f, 0f) else history
                val stepX = if (maxSamples > 1) w / (maxSamples - 1) else w
                val startIndex = (maxSamples - samples.size).coerceAtLeast(0)

                val points = samples.mapIndexed { idx, value ->
                    val x = (startIndex + idx) * stepX
                    val y = topPad + usableH * (1f - value.coerceIn(0f, 1f))
                    Offset(x, y)
                }

                if (points.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            val prev = points[i - 1]
                            val curr = points[i]
                            val cx = (prev.x + curr.x) / 2f
                            cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(points.last().x, topPad + usableH)
                        lineTo(points.first().x, topPad + usableH)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.20f),
                                primaryColor.copy(alpha = 0.0f)
                            ),
                            startY = topPad,
                            endY = topPad + usableH
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = primaryColor,
                        style = Stroke(
                            width = 2.25.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                val latest = points.last()
                drawCircle(
                    color = primaryColor.copy(alpha = 0.22f),
                    radius = 6.dp.toPx(),
                    center = latest
                )
                drawCircle(
                    color = primaryColor,
                    radius = 3.dp.toPx(),
                    center = latest
                )
            }

            if (cores.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Compact per-core vertical frequency bar chart
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    cores.forEach { core ->
                        CpuCoreBar(
                            core = core,
                            barColor = primaryColor,
                            trackColor = trackColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CpuCoreBar(
    core: CpuCoreInfo,
    barColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val ratio = if (core.currentMhz != null && core.maxMhz != null && core.maxMhz > 0) {
        (core.currentMhz.toFloat() / core.maxMhz.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "core_bar_${core.index}"
    )
    val compactFreq = remember(core.currentMhz) {
        val mhz = core.currentMhz ?: return@remember "—"
        if (mhz >= 1000) {
            String.format(Locale.US, "%.1fG", mhz / 1000f)
        } else {
            "${mhz}M"
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = compactFreq,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(trackColor),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((48f * animatedRatio.coerceAtLeast(0.06f)).dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "C${core.index}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun DashBatteryTile(
    level: Int,
    tempC: Float,
    status: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Battery",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Canvas(modifier = Modifier.size(width = 28.dp, height = 46.dp)) {
                    val w = size.width
                    val h = size.height
                    val capW = w * 0.44f
                    val capH = 4.dp.toPx()
                    val bodyTop = capH + 2.dp.toPx()
                    val bodyH = h - bodyTop

                    drawRoundRect(
                        color = accent,
                        topLeft = Offset((w - capW) / 2f, 0f),
                        size = androidx.compose.ui.geometry.Size(capW, capH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(1.dp.toPx(), bodyTop),
                        size = androidx.compose.ui.geometry.Size(w - 2.dp.toPx(), bodyH - 1.dp.toPx()),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    val segCount = 4
                    val filledSegs = ((level / 100f) * segCount).toInt().coerceIn(if (level > 0) 1 else 0, segCount)
                    val innerPad = 4.dp.toPx()
                    val gap = 2.5.dp.toPx()
                    val totalInnerH = bodyH - innerPad * 2
                    val segH = (totalInnerH - gap * (segCount - 1)) / segCount
                    for (i in 0 until filledSegs) {
                        val y = h - 1.dp.toPx() - innerPad - segH - i * (segH + gap)
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(innerPad, y),
                            size = androidx.compose.ui.geometry.Size(w - innerPad * 2, segH),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$level%  ${String.format(Locale.US, "%.0f°C", tempC)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1
                    )
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DashNetworkTile(
    transport: String,
    speedText: String,
    detailText: String,
    activeBars: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Network",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Canvas(modifier = Modifier.size(width = 36.dp, height = 34.dp)) {
                    val count = 5
                    val gap = 2.5.dp.toPx()
                    val barW = (size.width - gap * (count - 1)) / count
                    for (i in 0 until count) {
                        val hFrac = (i + 1) / count.toFloat()
                        val barH = size.height * (0.24f + 0.76f * hFrac)
                        val x = i * (barW + gap)
                        val y = size.height - barH
                        drawRoundRect(
                            color = if (i < activeBars) accent else track,
                            topLeft = Offset(x, y),
                            size = androidx.compose.ui.geometry.Size(barW, barH),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = transport,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = speedText,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = detailText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DashAppsTile(
    total: Int,
    userCount: Int,
    systemCount: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Apps",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = if (total > 0) total.toString() else "—",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 32.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1
                    )
                    Text(
                        text = "Total",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (total > 0) "$userCount User" else "Loading…",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = if (total > 0) "$systemCount System" else "—",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun DashDisplayTile(
    gpuName: String,
    resolutionText: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Display",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Canvas(modifier = Modifier.size(width = 24.dp, height = 40.dp)) {
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                        size = androidx.compose.ui.geometry.Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = accent,
                        radius = 1.75.dp.toPx(),
                        center = Offset(size.width / 2f, size.height - 5.dp.toPx())
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = gpuName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = resolutionText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DashRingTile(
    title: String,
    percent: Int,
    progress: Float,
    primaryLine: String,
    secondaryLine: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier.size(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sw = 6.dp.toPx()
                        val inset = sw / 2f
                        val arcSize = androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw)
                        drawArc(
                            color = track,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = sw)
                        )
                        drawArc(
                            color = accent,
                            startAngle = -90f,
                            sweepAngle = 360f * progress.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = sw, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = primaryLine,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = secondaryLine,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardOsDetailDialog(
    sys: SystemInfo?,
    androidCodename: String,
    deviceTitle: String,
    onDismiss: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val androidVer = sys?.androidVersion ?: Build.VERSION.RELEASE.orEmpty()
    val sdkInt = sys?.sdkInt ?: Build.VERSION.SDK_INT

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AndroidVersionLogoBadge(
                    sdkInt = sdkInt,
                    size = 84.dp
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Android $androidVer",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$androidCodename · API $sdkInt",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(4.dp))

                DataRow("Device", deviceTitle)
                if (!sys?.osSkinName.isNullOrBlank()) {
                    DataRow("OS", sys!!.osSkinName!!)
                }
                DataRow("Security patch", sys?.securityPatch ?: Build.VERSION.SECURITY_PATCH)
                DataRow("Build", sys?.buildId ?: Build.DISPLAY, monospace = true, showDivider = false)

                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Close", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private enum class DashboardCardDetail(val title: String) {
    BATTERY("Battery"),
    NETWORK("Network"),
    APPS("Apps"),
    DISPLAY("Display"),
    RAM("RAM"),
    STORAGE("Storage")
}

@Composable
private fun DashboardQuickDetailDialog(
    card: DashboardCardDetail,
    data: DashboardSnapshot,
    bat: BatteryInfo?,
    net: NetworkInfo?,
    hw: HardwareInfo?,
    apps: List<AppItem>,
    onDismiss: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val containerTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val tileColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)

    val headerIcon = when (card) {
        DashboardCardDetail.BATTERY -> Icons.Rounded.BatteryChargingFull
        DashboardCardDetail.NETWORK -> Icons.Rounded.Wifi
        DashboardCardDetail.APPS -> Icons.Rounded.Apps
        DashboardCardDetail.DISPLAY -> Icons.Rounded.PhoneAndroid
        DashboardCardDetail.RAM -> Icons.Rounded.Memory
        DashboardCardDetail.STORAGE -> Icons.Rounded.Storage
    }
    val statusBadge = when (card) {
        DashboardCardDetail.BATTERY -> data.batteryStatus
        DashboardCardDetail.NETWORK -> if (net?.isConnected == true) "Connected" else "Offline"
        DashboardCardDetail.APPS -> "${apps.size} total"
        DashboardCardDetail.DISPLAY -> hw?.let { "${it.displayRefreshRateHz.toInt()} Hz" } ?: "—"
        DashboardCardDetail.RAM -> {
            val pct = if (data.ramTotalBytes > 0L) ((data.ramUsedBytes * 100) / data.ramTotalBytes) else 0L
            "$pct% used"
        }
        DashboardCardDetail.STORAGE -> {
            val pct = if (data.storageTotalBytes > 0L) ((data.storageUsedBytes * 100) / data.storageTotalBytes) else 0L
            "$pct% used"
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                // Header: Icon chip + Title + Status pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(containerTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = headerIcon,
                            contentDescription = null,
                            tint = onContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = containerTint
                    ) {
                        Text(
                            text = statusBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = onContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bespoke visual centerpiece per card
                when (card) {
                    DashboardCardDetail.BATTERY -> {
                        val levelFrac = (data.batteryLevel / 100f).coerceIn(0f, 1f)
                        val animFill by animateFloatAsState(targetValue = levelFrac, label = "dlg_bat_fill")
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = tileColor
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${data.batteryLevel}%",
                                        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Canvas(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(28.dp)
                                    ) {
                                        val capW = 6.dp.toPx()
                                        val bodyW = size.width - capW - 4.dp.toPx()
                                        drawRoundRect(
                                            color = accent.copy(alpha = 0.2f),
                                            topLeft = Offset.Zero,
                                            size = androidx.compose.ui.geometry.Size(bodyW, size.height),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(9.dp.toPx())
                                        )
                                        drawRoundRect(
                                            color = accent,
                                            topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                                            size = androidx.compose.ui.geometry.Size(
                                                ((bodyW - 6.dp.toPx()) * animFill).coerceAtLeast(8.dp.toPx()),
                                                size.height - 6.dp.toPx()
                                            ),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
                                        )
                                        drawRoundRect(
                                            color = accent.copy(alpha = 0.55f),
                                            topLeft = Offset(bodyW + 3.dp.toPx(), size.height * 0.28f),
                                            size = androidx.compose.ui.geometry.Size(capW * 0.7f, size.height * 0.44f),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PopupMiniTile("Temp", String.format(Locale.US, "%.1f°C", data.batteryTempC), Modifier.weight(1f))
                                    PopupMiniTile("Voltage", bat?.let { "${it.voltageMv} mV" } ?: "—", Modifier.weight(1f))
                                    PopupMiniTile("Power", bat?.powerWatts?.let { String.format(Locale.US, "%.1f W", it) } ?: "—", Modifier.weight(1f))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        DataRow("Health", bat?.health ?: "—")
                        DataRow("Source", bat?.plugged ?: "—")
                        if (bat?.cycleCount != null) DataRow("Cycles", "${bat.cycleCount}")
                        bat?.capacityEstimateMah?.let { DataRow("Capacity", "$it mAh", showDivider = false) }
                    }

                    DashboardCardDetail.NETWORK -> {
                        val rssi = net?.wifiRssiDbm
                        val signalPct = rssi?.let { ((it + 100) * 2).coerceIn(0, 100) }
                        val activeBars = when {
                            net?.isConnected != true -> 0
                            signalPct == null -> 4
                            signalPct >= 80 -> 5
                            signalPct >= 60 -> 4
                            signalPct >= 40 -> 3
                            signalPct >= 20 -> 2
                            else -> 1
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = tileColor
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Canvas(modifier = Modifier.size(width = 48.dp, height = 38.dp)) {
                                    val bars = 5
                                    val gap = 4.dp.toPx()
                                    val barW = (size.width - gap * (bars - 1)) / bars
                                    for (i in 0 until bars) {
                                        val hFrac = 0.28f + (i / (bars - 1f)) * 0.72f
                                        val bh = size.height * hFrac
                                        drawRoundRect(
                                            color = if (i < activeBars) accent else trackColor,
                                            topLeft = Offset(i * (barW + gap), size.height - bh),
                                            size = androidx.compose.ui.geometry.Size(barW, bh),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = net?.wifiLinkSpeedMbps?.let { "$it Mbps" }
                                            ?: net?.transportType ?: "Offline",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = net?.wifiSsid?.takeIf { it.isNotBlank() }
                                            ?: net?.operatorName?.takeIf { it.isNotBlank() }
                                            ?: (net?.transportType ?: "No connection"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PopupMiniTile(
                                "Signal",
                                if (signalPct != null && rssi != null) "$signalPct% · $rssi dBm" else "—",
                                Modifier.weight(1f)
                            )
                            PopupMiniTile(
                                "Band",
                                net?.wifiFrequencyMhz?.let { "$it MHz" } ?: "—",
                                Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        net?.wifiChannel?.let { DataRow("Channel", "$it") }
                        net?.ipv4Addresses?.firstOrNull()?.let { DataRow("IPv4", it, monospace = true, showDivider = false) }
                    }

                    DashboardCardDetail.APPS -> {
                        val userCount = apps.count { !it.isSystemApp }
                        val sysCount = (apps.size - userCount).coerceAtLeast(0)
                        val userFrac = if (apps.isNotEmpty()) userCount.toFloat() / apps.size else 0f
                        val userPct = (userFrac * 100).toInt()
                        val sysPct = if (apps.isNotEmpty()) 100 - userPct else 0

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = tileColor
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${apps.size}",
                                        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent
                                    )
                                    Text(
                                        text = "installed packages",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                ) {
                                    val userW = size.width * userFrac
                                    drawRect(color = accent.copy(alpha = 0.25f))
                                    if (userW > 0f) {
                                        drawRoundRect(
                                            color = accent,
                                            size = androidx.compose.ui.geometry.Size(userW, size.height),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PopupMiniTile("User apps", "$userCount  ($userPct%)", Modifier.weight(1f))
                            PopupMiniTile("System apps", "$sysCount  ($sysPct%)", Modifier.weight(1f))
                        }
                    }

                    DashboardCardDetail.DISPLAY -> {
                        val socSpec = SocDatabase.lookup(data.socName, hw?.hardwareBoard)
                        val gpu = socSpec?.gpu ?: hw?.glInfo ?: "—"
                        val res = hw?.displayResolution?.removeSuffix(" px") ?: "—"
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = tileColor
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Mini phone bezel silhouette
                                Box(
                                    modifier = Modifier
                                        .size(width = 38.dp, height = 66.dp)
                                        .border(2.5.dp, accent, RoundedCornerShape(9.dp))
                                        .background(accent.copy(alpha = 0.1f), RoundedCornerShape(9.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = hw?.let { "${it.displayRefreshRateHz.toInt()}" } ?: "—",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = gpu,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = res,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PopupMiniTile("Density", hw?.let { "${it.displayDensityDpi} dpi" } ?: "—", Modifier.weight(1f))
                            PopupMiniTile(
                                "Size",
                                hw?.displaySizeInches?.takeIf { it > 0f }?.let { String.format(Locale.US, "%.2f in", it) } ?: "—",
                                Modifier.weight(1f)
                            )
                        }
                    }

                    DashboardCardDetail.RAM, DashboardCardDetail.STORAGE -> {
                        val isRam = card == DashboardCardDetail.RAM
                        val used = if (isRam) data.ramUsedBytes else data.storageUsedBytes
                        val total = if (isRam) data.ramTotalBytes else data.storageTotalBytes
                        val free = (total - used).coerceAtLeast(0L)
                        val frac = if (total > 0L) (used.toFloat() / total).coerceIn(0f, 1f) else 0f
                        val pct = (frac * 100).toInt()
                        val animSweep by animateFloatAsState(targetValue = frac * 360f, label = "dlg_ring_sweep")

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = tileColor
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(72.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val stroke = 8.dp.toPx()
                                        drawArc(
                                            color = trackColor,
                                            startAngle = 0f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                                        )
                                        drawArc(
                                            color = accent,
                                            startAngle = -90f,
                                            sweepAngle = animSweep,
                                            useCenter = false,
                                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                                        )
                                    }
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = DeviceFormatters.formatBytes(used),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "used of ${DeviceFormatters.formatBytes(total)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PopupMiniTile("Available", DeviceFormatters.formatBytes(free), Modifier.weight(1f))
                            PopupMiniTile("Total", DeviceFormatters.formatBytes(total), Modifier.weight(1f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    FilledTonalButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Close", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PopupMiniTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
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
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
