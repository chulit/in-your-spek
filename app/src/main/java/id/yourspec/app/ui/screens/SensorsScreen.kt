package id.yourspec.app.ui.screens

import android.hardware.Sensor
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.yourspec.app.data.model.SensorItem
import id.yourspec.app.data.model.SensorLiveReading
import id.yourspec.app.ui.components.DataRow
import id.yourspec.app.ui.components.SectionHeader
import id.yourspec.app.ui.components.StateTag
import id.yourspec.app.ui.components.TonalGroup
import id.yourspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private sealed interface SensorDetailTarget {
    data object Temperatures : SensorDetailTarget
    data class HardwareSensor(val item: SensorItem) : SensorDetailTarget
}

private enum class SensorFilter(val label: String) {
    ALL("All"),
    MOTION("Motion"),
    POSITION("Position"),
    ENVIRONMENT("Environment"),
    ACTIVITY("Activity")
}

@Composable
fun SensorsScreen(
    viewModel: DeviceViewModel,
    onDetailVisibleChange: ((Boolean) -> Unit)? = null
) {
    val sensors by viewModel.sensors.collectAsStateWithLifecycle()
    val history by viewModel.sensorHistory.collectAsStateWithLifecycle()
    val battery by viewModel.battery.collectAsStateWithLifecycle()

    var activeDetail by remember { mutableStateOf<SensorDetailTarget?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(SensorFilter.ALL) }
    val listState = rememberLazyListState()

    LaunchedEffect(activeDetail) {
        onDetailVisibleChange?.invoke(activeDetail != null)
    }

    DisposableEffect(Unit) {
        onDispose { onDetailVisibleChange?.invoke(false) }
    }

    val tempHistory = remember { mutableStateListOf<Float>() }
    LaunchedEffect(battery?.temperatureC) {
        val t = battery?.temperatureC ?: return@LaunchedEffect
        tempHistory.add(t)
        while (tempHistory.size > 36) {
            tempHistory.removeAt(0)
        }
    }

    BackHandler(enabled = activeDetail != null) {
        activeDetail = null
    }

    AnimatedContent(
        targetState = activeDetail,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "sensor_nav"
    ) { target ->
        when (target) {
            null -> SensorsListView(
                sensors = sensors,
                batteryTempC = battery?.temperatureC,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                filter = filter,
                onFilterChange = { filter = it },
                listState = listState,
                onOpenTemperatures = { activeDetail = SensorDetailTarget.Temperatures },
                onOpenSensor = { item ->
                    viewModel.selectSensor(item.type)
                    activeDetail = SensorDetailTarget.HardwareSensor(item)
                }
            )
            is SensorDetailTarget.Temperatures -> TemperaturesDetailView(
                tempC = battery?.temperatureC ?: 0f,
                tempHistory = tempHistory,
                onBack = { activeDetail = null }
            )
            is SensorDetailTarget.HardwareSensor -> SensorDetailView(
                sensor = target.item,
                readings = history.filter { it.type == target.item.type },
                onBack = { activeDetail = null }
            )
        }
    }
}

@Composable
private fun SensorsListView(
    sensors: List<SensorItem>,
    batteryTempC: Float?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    filter: SensorFilter,
    onFilterChange: (SensorFilter) -> Unit,
    listState: LazyListState,
    onOpenTemperatures: () -> Unit,
    onOpenSensor: (SensorItem) -> Unit
) {
    val filtered = remember(sensors, searchQuery, filter) {
        sensors.filter { s ->
            val matchesCat = filter == SensorFilter.ALL || sensorCategoryOf(s.type) == filter
            val matchesQuery = searchQuery.isBlank() ||
                s.typeName.contains(searchQuery, ignoreCase = true) ||
                s.name.contains(searchQuery, ignoreCase = true) ||
                s.vendor.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    val interactiveSensors = remember(filtered) {
        filtered.filter { sensorHasDetailScreen(it) }
    }
    val infoOnlySensors = remember(filtered) {
        filtered.filterNot { sensorHasDetailScreen(it) }
    }

    val tempStatus = when {
        batteryTempC == null -> "Reading…"
        batteryTempC >= 42f -> "Hot"
        batteryTempC >= 37f -> "Warm"
        else -> "Normal"
    }
    val tempAccent = when {
        batteryTempC != null && batteryTempC >= 42f -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search sensors or vendor") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SensorFilter.entries.forEach { cat ->
                    FilterChip(
                        selected = filter == cat,
                        onClick = { onFilterChange(cat) },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        // Compact overview strip (Total / Live / Info-only)
        if (searchQuery.isBlank() && filter == SensorFilter.ALL && sensors.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SensorSummaryPill(label = "Total", value = "${sensors.size + 1}", modifier = Modifier.weight(1f))
                    SensorSummaryPill(label = "Live", value = "${interactiveSensors.size + 1}", modifier = Modifier.weight(1f))
                    SensorSummaryPill(label = "Info only", value = "${infoOnlySensors.size}", modifier = Modifier.weight(1f))
                }
            }
        }

        // Pinned Temperatures card (always interactive)
        if ((filter == SensorFilter.ALL || filter == SensorFilter.ENVIRONMENT) &&
            (searchQuery.isBlank() || "temperatures thermal battery".contains(searchQuery, ignoreCase = true))
        ) {
            item {
                SectionHeader(title = "Live sensors", trailing = "${interactiveSensors.size + 1}")
                Spacer(modifier = Modifier.height(4.dp))
                SensorListCard(
                    icon = Icons.Rounded.DeviceThermostat,
                    title = "Temperatures",
                    subtitle = "Battery & thermal status · $tempStatus",
                    trailingText = batteryTempC?.let { String.format(Locale.US, "%.1f°C", it) } ?: "—",
                    accentColor = tempAccent,
                    onClick = onOpenTemperatures
                )
            }
        } else if (interactiveSensors.isNotEmpty()) {
            item {
                SectionHeader(title = "Live sensors", trailing = "${interactiveSensors.size}")
            }
        }

        items(
            items = interactiveSensors,
            key = { "live_${it.type}_${it.name}_${it.vendor}" },
            contentType = { "live_sensor" }
        ) { sensor ->
            SensorListCard(
                icon = sensorIconFor(sensor.type),
                title = sensor.typeName,
                subtitle = "${sensor.vendor} · ${sensor.name}",
                trailingText = String.format(Locale.US, "%.2f mA", sensor.powerMa),
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = { onOpenSensor(sensor) }
            )
        }

        // Non-clickable inline spec cards for passive / OEM / wake-up duplicate sensors
        if (infoOnlySensors.isNotEmpty()) {
            item {
                SectionHeader(title = "Other sensors", trailing = "${infoOnlySensors.size} · Info only")
            }

            items(
                items = infoOnlySensors,
                key = { "info_${it.type}_${it.name}_${it.vendor}_${it.isWakeUp}" },
                contentType = { "info_sensor" }
            ) { sensor ->
                InlineSensorSpecCard(sensor = sensor)
            }
        }

        if (filtered.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching sensors found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun SensorSummaryPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InlineSensorSpecCard(sensor: SensorItem) {
    val accent = MaterialTheme.colorScheme.primary
    val unit = sensorUnitFor(sensor.type)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header: Icon badge + Name + Vendor + Wakeup pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = sensorIconFor(sensor.type),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sensor.name.ifBlank { sensor.typeName },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${sensor.vendor} · ${sensor.typeName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StateTag(
                    text = if (sensor.isWakeUp) "Wakeup" else "Passive",
                    containerColor = if (sensor.isWakeUp) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (sensor.isWakeUp) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3-up compact spec chips (Resolution, Max Range, Power)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InlineSpecChip(
                    label = "Resolution",
                    value = formatSensorFloat(sensor.resolution, unit),
                    modifier = Modifier.weight(1f)
                )
                InlineSpecChip(
                    label = "Max range",
                    value = formatSensorFloat(sensor.maxRange, unit),
                    modifier = Modifier.weight(1f)
                )
                InlineSpecChip(
                    label = "Power",
                    value = String.format(Locale.US, "%.3f mA", sensor.powerMa).replace(".000 ", " "),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Compact reporting mode footer
            Text(
                text = buildString {
                    append(sensor.reportingMode)
                    if (sensor.minDelayUs > 0) {
                        append(String.format(Locale.US, " · %.0f Hz max", 1_000_000f / sensor.minDelayUs))
                    }
                },
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InlineSpecChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Suppress("DEPRECATION")
private fun sensorHasDetailScreen(sensor: SensorItem): Boolean {
    // Keep interactive detail pages strictly for primary live sensors (matching user's reference)
    return when (sensor.type) {
        Sensor.TYPE_ACCELEROMETER,
        Sensor.TYPE_MAGNETIC_FIELD,
        Sensor.TYPE_ORIENTATION,
        Sensor.TYPE_GYROSCOPE,
        Sensor.TYPE_LIGHT,
        Sensor.TYPE_GRAVITY,
        Sensor.TYPE_LINEAR_ACCELERATION,
        Sensor.TYPE_ROTATION_VECTOR,
        Sensor.TYPE_GAME_ROTATION_VECTOR,
        Sensor.TYPE_STEP_COUNTER,
        Sensor.TYPE_PROXIMITY,
        Sensor.TYPE_PRESSURE,
        Sensor.TYPE_RELATIVE_HUMIDITY,
        Sensor.TYPE_AMBIENT_TEMPERATURE,
        27 -> true
        // Only the primary non-wakeup Step Detector gets a detail screen
        Sensor.TYPE_STEP_DETECTOR -> !sensor.isWakeUp
        else -> false
    }
}

@Composable
private fun SensorListCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingText: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "View details",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun DetailHeaderRow(
    title: String,
    badgeText: String? = null,
    badgeIsAlert: Boolean = false,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to sensors",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (badgeText != null) {
            StateTag(
                text = badgeText,
                containerColor = if (badgeIsAlert) {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                },
                contentColor = if (badgeIsAlert) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
        }
    }
}

@Composable
private fun TemperaturesDetailView(
    tempC: Float,
    tempHistory: List<Float>,
    onBack: () -> Unit
) {
    val isHot = tempC >= 42f
    val isWarm = tempC >= 37f
    val accent = if (isHot) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val statusLabel = when {
        isHot -> "Thermal warning"
        isWarm -> "Warm"
        else -> "No thermal limits"
    }
    // Estimate headroom (0.0..1.0 based on typical 20°C..48°C comfort window)
    val headroom = ((tempC - 20f) / 28f).coerceIn(0f, 1f)
    val minT = tempHistory.minOrNull() ?: tempC
    val maxT = tempHistory.maxOrNull() ?: tempC
    val avgT = if (tempHistory.isNotEmpty()) tempHistory.average().toFloat() else tempC

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DetailHeaderRow(
                title = "Temperatures",
                badgeText = if (isHot) "Hot" else if (isWarm) "Warm" else "Normal",
                badgeIsAlert = isHot,
                onBack = onBack
            )
        }

        // Thermal Status Hero
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeviceThermostat,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = String.format(Locale.US, "Battery %.1f°C", tempC),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = accent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Thermal load (est.)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = String.format(Locale.US, "%.0f%%", headroom * 100f),
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { headroom },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }

        // Live Battery Temperature Graph
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Battery",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f°C", tempC),
                        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SingleSeriesChart(
                        values = if (tempHistory.size < 2) listOf(tempC, tempC) else tempHistory,
                        accent = accent,
                        unit = "°C"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SensorMiniStat("Min", String.format(Locale.US, "%.1f°C", minT))
                        SensorMiniStat("Avg", String.format(Locale.US, "%.1f°C", avgT), Alignment.CenterHorizontally)
                        SensorMiniStat("Max", String.format(Locale.US, "%.1f°C", maxT), Alignment.End)
                    }
                }
            }
        }
    }
}

@Composable
private fun SensorDetailView(
    sensor: SensorItem,
    readings: List<SensorLiveReading>,
    onBack: () -> Unit
) {
    val latest = readings.lastOrNull()
    val unit = sensorUnitFor(sensor.type)

    // Step detector pulse tracking
    var stepSessionCount by remember(sensor.type) { mutableIntStateOf(0) }
    var lastStepTs by remember(sensor.type) { mutableStateOf(0L) }
    LaunchedEffect(latest?.timestampMs) {
        if (sensor.type == Sensor.TYPE_STEP_DETECTOR && latest != null && latest.timestampMs != lastStepTs) {
            lastStepTs = latest.timestampMs
            stepSessionCount += 1
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DetailHeaderRow(
                title = sensor.typeName,
                badgeText = if (sensor.isWakeUp) "Wakeup" else sensor.reportingMode,
                onBack = onBack
            )
        }

        // Custom Live Visualizer Card per Sensor Category
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = sensor.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    when (sensor.type) {
                        Sensor.TYPE_PROXIMITY -> ProximityVisualizer(
                            distanceCm = latest?.values?.firstOrNull() ?: sensor.maxRange,
                            maxRange = sensor.maxRange
                        )
                        Sensor.TYPE_ORIENTATION -> OrientationCompassVisualizer(
                            readings = readings,
                            latest = latest
                        )
                        27 -> DeviceRotationVisualizer(
                            rotationValue = latest?.values?.firstOrNull()?.toInt()
                        )
                        Sensor.TYPE_STEP_DETECTOR -> StepDetectorVisualizer(
                            totalSteps = stepSessionCount,
                            latestTimestamp = lastStepTs
                        )
                        Sensor.TYPE_STEP_COUNTER -> StepCounterVisualizer(
                            totalSteps = latest?.values?.firstOrNull()?.toInt()
                        )
                        Sensor.TYPE_LIGHT,
                        Sensor.TYPE_PRESSURE,
                        Sensor.TYPE_RELATIVE_HUMIDITY,
                        Sensor.TYPE_AMBIENT_TEMPERATURE -> ScalarSensorVisualizer(
                            readings = readings,
                            unit = unit
                        )
                        Sensor.TYPE_ROTATION_VECTOR,
                        Sensor.TYPE_GAME_ROTATION_VECTOR,
                        Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> QuaternionVisualizer(
                            readings = readings,
                            latest = latest
                        )
                        else -> MultiAxisVisualizer(
                            readings = readings,
                            latest = latest,
                            unit = unit,
                            showMagnitude = sensor.type == Sensor.TYPE_MAGNETIC_FIELD ||
                                sensor.type == Sensor.TYPE_ACCELEROMETER
                        )
                    }
                }
            }
        }

        // Info Spec Card (matching all reference screenshots)
        item {
            SectionHeader(title = "Info")
            TonalGroup {
                DataRow("Manufacturer", sensor.vendor)
                DataRow("Model", sensor.name, monospace = true)
                DataRow("Resolution", formatSensorFloat(sensor.resolution, unit))
                DataRow("Maximum range", formatSensorFloat(sensor.maxRange, unit))
                DataRow("Power", String.format(Locale.US, "%.3f mA", sensor.powerMa))
                DataRow("Wakeup sensor", if (sensor.isWakeUp) "Yes" else "No")
                DataRow("Reporting mode", sensor.reportingMode)
                val maxRate = if (sensor.minDelayUs > 0) {
                    String.format(Locale.US, "%d µs (%.0f Hz)", sensor.minDelayUs, 1_000_000f / sensor.minDelayUs)
                } else {
                    "On-change / event"
                }
                DataRow("Min delay", maxRate, showDivider = false)
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun MultiAxisVisualizer(
    readings: List<SensorLiveReading>,
    latest: SensorLiveReading?,
    unit: String,
    showMagnitude: Boolean
) {
    val colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.error,
        MaterialTheme.colorScheme.tertiary
    )
    val vals = latest?.values?.take(3) ?: emptyList()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (vals.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("X", "Y", "Z").forEachIndexed { idx, axis ->
                    val v = vals.getOrNull(idx)
                    AxisLegendChip(
                        label = axis,
                        value = v?.let { String.format(Locale.US, "%+.2f", it) } ?: "—",
                        unit = unit,
                        color = colors[idx],
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (showMagnitude && vals.size >= 3) {
                val mag = sqrt(vals[0] * vals[0] + vals[1] * vals[1] + vals[2] * vals[2])
                Text(
                    text = String.format(Locale.US, "Total magnitude: %.2f %s", mag, unit).trim(),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            Text(
                text = "Waiting for live sensor events…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        MultiSeriesChart(readings = readings, channelCount = 3, colors = colors)
    }
}

@Composable
private fun QuaternionVisualizer(
    readings: List<SensorLiveReading>,
    latest: SensorLiveReading?
) {
    val colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.error,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary
    )
    val labels = listOf("X sin(θ/2)", "Y sin(θ/2)", "Z sin(θ/2)", "cos(θ/2)")
    val vals = latest?.values ?: emptyList()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { idx, label ->
            val v = vals.getOrNull(idx)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(colors[idx])
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = v?.let { String.format(Locale.US, "%+.4f", it) } ?: "—",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        MultiSeriesChart(readings = readings, channelCount = 4, colors = colors)
    }
}

@Composable
private fun ScalarSensorVisualizer(
    readings: List<SensorLiveReading>,
    unit: String
) {
    val accent = MaterialTheme.colorScheme.primary
    val series = readings.mapNotNull { it.values.firstOrNull() }
    val latestVal = series.lastOrNull()
    val minV = series.minOrNull()
    val maxV = series.maxOrNull()
    val avgV = if (series.isNotEmpty()) series.average().toFloat() else null

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = latestVal?.let { String.format(Locale.US, "%.1f %s", it, unit).trim() } ?: "—",
            style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Light,
            color = accent
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = "Min ${minV?.let { String.format(Locale.US, "%.1f", it) } ?: "—"}",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Avg ${avgV?.let { String.format(Locale.US, "%.1f", it) } ?: "—"}",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Max ${maxV?.let { String.format(Locale.US, "%.1f", it) } ?: "—"}",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        SingleSeriesChart(
            values = if (series.size < 2) listOf(latestVal ?: 0f, latestVal ?: 0f) else series,
            accent = accent,
            unit = unit
        )
    }
}

@Composable
private fun OrientationCompassVisualizer(
    readings: List<SensorLiveReading>,
    latest: SensorLiveReading?
) {
    val azimuth = latest?.values?.getOrNull(0) ?: 0f
    val pitch = latest?.values?.getOrNull(1) ?: 0f
    val roll = latest?.values?.getOrNull(2) ?: 0f
    val accent = MaterialTheme.colorScheme.primary
    val ringColor = MaterialTheme.colorScheme.outlineVariant
    val needleAngle by animateFloatAsState(
        targetValue = azimuth,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "compass_angle"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(152.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f - 8.dp.toPx()

                drawCircle(color = ringColor, radius = r, style = Stroke(width = 2.dp.toPx()))
                for (deg in 0 until 360 step 30) {
                    val rad = (deg - 90) * PI / 180.0
                    val inner = if (deg % 90 == 0) r - 12.dp.toPx() else r - 6.dp.toPx()
                    drawLine(
                        color = if (deg == 0) accent else ringColor,
                        start = Offset(
                            center.x + (cos(rad) * inner).toFloat(),
                            center.y + (sin(rad) * inner).toFloat()
                        ),
                        end = Offset(
                            center.x + (cos(rad) * r).toFloat(),
                            center.y + (sin(rad) * r).toFloat()
                        ),
                        strokeWidth = if (deg % 90 == 0) 2.5.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Compass pointer rotated by live azimuth
                val pointerRad = (needleAngle - 90f) * PI / 180.0
                val tip = Offset(
                    center.x + (cos(pointerRad) * (r - 18.dp.toPx())).toFloat(),
                    center.y + (sin(pointerRad) * (r - 18.dp.toPx())).toFloat()
                )
                drawLine(
                    color = accent,
                    start = center,
                    end = tip,
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(color = accent, radius = 5.dp.toPx(), center = center)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = String.format(Locale.US, "%.1f°", azimuth),
            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = accent
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AxisLegendChip("Azimuth", String.format(Locale.US, "%.0f°", azimuth), "", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            AxisLegendChip("Pitch", String.format(Locale.US, "%.1f°", pitch), "", MaterialTheme.colorScheme.error, Modifier.weight(1f))
            AxisLegendChip("Roll", String.format(Locale.US, "%.1f°", roll), "", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(12.dp))
        MultiSeriesChart(
            readings = readings,
            channelCount = 3,
            colors = listOf(
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.error,
                MaterialTheme.colorScheme.tertiary
            )
        )
    }
}

@Composable
private fun ProximityVisualizer(
    distanceCm: Float,
    maxRange: Float
) {
    val isNear = distanceCm < (maxRange * 0.5f).coerceAtLeast(1f)
    val accent = if (isNear) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    val pulseFrac by animateFloatAsState(
        targetValue = if (isNear) 0.42f else 0.92f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "proximity_ring"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(144.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f - 4.dp.toPx()
                drawCircle(color = accent.copy(alpha = 0.12f), radius = maxR * pulseFrac, center = center)
                drawCircle(color = accent.copy(alpha = 0.35f), radius = maxR * 0.68f, center = center, style = Stroke(1.5.dp.toPx()))
                drawCircle(color = accent, radius = maxR * pulseFrac, center = center, style = Stroke(2.5.dp.toPx()))
                drawCircle(color = accent, radius = 8.dp.toPx(), center = center)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = String.format(Locale.US, "%.1f cm", distanceCm),
            style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Light,
            color = accent
        )
        Spacer(modifier = Modifier.height(6.dp))
        StateTag(
            text = if (isNear) "Status: Near" else "Status: Far",
            containerColor = accent.copy(alpha = 0.14f),
            contentColor = accent
        )
    }
}

@Composable
private fun DeviceRotationVisualizer(rotationValue: Int?) {
    val label = when (rotationValue) {
        0 -> "Portrait (0°)"
        1 -> "Landscape (90°)"
        2 -> "Upside down (180°)"
        3 -> "Landscape (270°)"
        else -> "Rotation ${rotationValue ?: 0}"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.ScreenRotation,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun StepDetectorVisualizer(
    totalSteps: Int,
    latestTimestamp: Long
) {
    val scale by animateFloatAsState(
        targetValue = if (totalSteps > 0 && System.currentTimeMillis() - latestTimestamp < 500L) 1.14f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "step_bounce"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "STEP",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.SemiBold,
            color = if (totalSteps > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.scale(scale)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Session total: $totalSteps",
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun StepCounterVisualizer(totalSteps: Int?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = totalSteps?.toString() ?: "—",
            style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Light,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (totalSteps != null) "Steps since last reboot" else "Walk to update step count",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AxisLegendChip(
    label: String,
    value: String,
    unit: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (unit.isNotBlank()) {
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MultiSeriesChart(
    readings: List<SensorLiveReading>,
    channelCount: Int,
    colors: List<Color>
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val allVals = readings.flatMap { it.values.take(channelCount) }
    val minV = allVals.minOrNull() ?: -1f
    val maxV = allVals.maxOrNull() ?: 1f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Y-axis min/mid/max labels
        Column(
            modifier = Modifier
                .height(128.dp)
                .padding(end = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            Text(String.format(Locale.US, "%.1f", maxV), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(String.format(Locale.US, "%.1f", (minV + maxV) / 2f), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(String.format(Locale.US, "%.1f", minV), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(128.dp)
        ) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = size.height * frac
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx(), pathEffect = dash)
            }
            if (readings.size < 2) return@Canvas

            val range = (maxV - minV).coerceAtLeast(0.5f)
            val stepX = size.width / (readings.size - 1).coerceAtLeast(1)
            for (c in 0 until channelCount) {
                val pts = readings.mapIndexed { i, r ->
                    val v = r.values.getOrNull(c) ?: 0f
                    Offset(i * stepX, size.height - ((v - minV) / range * size.height))
                }
                val path = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 1 until pts.size) {
                        val prev = pts[i - 1]
                        val curr = pts[i]
                        val cx = (prev.x + curr.x) / 2f
                        cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                    }
                }
                drawPath(path, colors[c % colors.size], style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
private fun SingleSeriesChart(
    values: List<Float>,
    accent: Color,
    unit: String
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val minV = (values.minOrNull() ?: 0f) - 1f
    val maxV = (values.maxOrNull() ?: 1f) + 1f
    val range = (maxV - minV).coerceAtLeast(1f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(128.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .height(108.dp)
                .padding(end = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            Text(String.format(Locale.US, "%.0f", maxV), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(String.format(Locale.US, "%.0f", (minV + maxV) / 2f), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(String.format(Locale.US, "%.0f", minV), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(108.dp)
        ) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = size.height * frac
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx(), pathEffect = dash)
            }
            if (values.size < 2) return@Canvas
            val stepX = size.width / (values.size - 1).coerceAtLeast(1)
            val pts = values.mapIndexed { i, v ->
                Offset(i * stepX, size.height - ((v - minV) / range * size.height))
            }
            val linePath = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val curr = pts[i]
                    val cx = (prev.x + curr.x) / 2f
                    cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                }
            }
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(pts.last().x, size.height)
                lineTo(pts.first().x, size.height)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accent.copy(alpha = 0.2f), accent.copy(alpha = 0f))
                )
            )
            drawPath(linePath, accent, style = Stroke(2.25.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun SensorMiniStat(
    label: String,
    value: String,
    alignment: Alignment.Horizontal = Alignment.Start
) {
    Column(horizontalAlignment = alignment) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Suppress("DEPRECATION")
private fun sensorCategoryOf(type: Int): SensorFilter = when (type) {
    Sensor.TYPE_ACCELEROMETER,
    Sensor.TYPE_ACCELEROMETER_UNCALIBRATED,
    Sensor.TYPE_GYROSCOPE,
    Sensor.TYPE_GYROSCOPE_UNCALIBRATED,
    Sensor.TYPE_GRAVITY,
    Sensor.TYPE_LINEAR_ACCELERATION -> SensorFilter.MOTION
    Sensor.TYPE_MAGNETIC_FIELD,
    Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED,
    Sensor.TYPE_ORIENTATION,
    Sensor.TYPE_ROTATION_VECTOR,
    Sensor.TYPE_GAME_ROTATION_VECTOR,
    Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR,
    27,
    Sensor.TYPE_POSE_6DOF -> SensorFilter.POSITION
    Sensor.TYPE_LIGHT,
    Sensor.TYPE_PRESSURE,
    Sensor.TYPE_AMBIENT_TEMPERATURE,
    Sensor.TYPE_RELATIVE_HUMIDITY,
    Sensor.TYPE_PROXIMITY -> SensorFilter.ENVIRONMENT
    Sensor.TYPE_STEP_COUNTER,
    Sensor.TYPE_STEP_DETECTOR,
    Sensor.TYPE_SIGNIFICANT_MOTION,
    Sensor.TYPE_STATIONARY_DETECT,
    Sensor.TYPE_MOTION_DETECT,
    Sensor.TYPE_HEART_RATE -> SensorFilter.ACTIVITY
    else -> SensorFilter.ALL
}

@Suppress("DEPRECATION")
private fun sensorIconFor(type: Int): ImageVector = when (type) {
    Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_ACCELEROMETER_UNCALIBRATED, Sensor.TYPE_LINEAR_ACCELERATION -> Icons.Rounded.Speed
    Sensor.TYPE_GYROSCOPE, Sensor.TYPE_GYROSCOPE_UNCALIBRATED -> Icons.Rounded.ScreenRotation
    Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED, Sensor.TYPE_ORIENTATION -> Icons.Rounded.Explore
    Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR, 27 -> Icons.Rounded.ScreenRotation
    Sensor.TYPE_LIGHT -> Icons.Rounded.LightMode
    Sensor.TYPE_PROXIMITY -> Icons.Rounded.NearMe
    Sensor.TYPE_STEP_COUNTER, Sensor.TYPE_STEP_DETECTOR -> Icons.AutoMirrored.Rounded.DirectionsWalk
    Sensor.TYPE_AMBIENT_TEMPERATURE -> Icons.Rounded.DeviceThermostat
    else -> Icons.Rounded.TouchApp.takeIf { type >= 33171000 } ?: Icons.Rounded.Sensors
}

@Suppress("DEPRECATION")
private fun sensorUnitFor(type: Int): String = when (type) {
    Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_ACCELEROMETER_UNCALIBRATED, Sensor.TYPE_GRAVITY, Sensor.TYPE_LINEAR_ACCELERATION -> "m/s²"
    Sensor.TYPE_GYROSCOPE, Sensor.TYPE_GYROSCOPE_UNCALIBRATED -> "rad/s"
    Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> "µT"
    Sensor.TYPE_LIGHT -> "lx"
    Sensor.TYPE_PROXIMITY -> "cm"
    Sensor.TYPE_PRESSURE -> "hPa"
    Sensor.TYPE_AMBIENT_TEMPERATURE -> "°C"
    Sensor.TYPE_RELATIVE_HUMIDITY -> "%"
    Sensor.TYPE_ORIENTATION -> "°"
    else -> ""
}

private fun formatSensorFloat(value: Float, unit: String): String {
    val num = when {
        value == 0f -> "0"
        abs(value) < 0.01f -> String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
        abs(value) < 10f -> String.format(Locale.US, "%.3f", value).trimEnd('0').trimEnd('.')
        else -> String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
    return if (unit.isBlank()) num else "$num $unit"
}
