package id.yourspec.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Build
import android.os.CancellationSignal
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Display
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.yourspec.app.ui.components.SpecRow
import id.yourspec.app.ui.viewmodel.DeviceViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val PREFS_TESTS = "yourspec_tests"

private enum class TestStatus { NOT_RUN, PASSED, FAILED }

private enum class TestCategory(val label: String) {
    ALL("All"),
    POWER("Power"),
    DISPLAY("Display"),
    SENSORS("Sensors"),
    INPUT("Input"),
    AUDIO("Audio")
}

private enum class HardwareTestId(
    val title: String,
    val subtitle: String,
    val category: TestCategory,
    val icon: ImageVector
) {
    FLASHLIGHT("Flashlight", "Rear camera LED torch", TestCategory.POWER, Icons.Rounded.FlashlightOn),
    VIBRATION("Vibration", "Haptic motor pulse", TestCategory.POWER, Icons.Rounded.Vibration),
    BUTTONS("Buttons", "Volume & hardware keys", TestCategory.INPUT, Icons.Rounded.Keyboard),
    MULTITOUCH("Multitouch", "Simultaneous finger tracking", TestCategory.INPUT, Icons.Rounded.TouchApp),
    DISPLAY("Display", "RGBWB dead-pixel check", TestCategory.DISPLAY, Icons.Rounded.Monitor),
    HDR("HDR", "Supported HDR display modes", TestCategory.DISPLAY, Icons.Rounded.HdrOn),
    BACKLIGHT("Backlight", "Window brightness slider", TestCategory.DISPLAY, Icons.Rounded.Brightness6),
    LIGHT_SENSOR("Light sensor", "Live ambient illuminance", TestCategory.SENSORS, Icons.Rounded.LightMode),
    PROXIMITY("Proximity", "Near / far distance detector", TestCategory.SENSORS, Icons.Rounded.Sensors),
    ACCELEROMETER("Accelerometer", "Live 3-axis acceleration", TestCategory.SENSORS, Icons.Rounded.ScreenRotation),
    CHARGING("Charging", "Live current, power & source", TestCategory.POWER, Icons.Rounded.BatteryChargingFull),
    SPEAKERS("Speakers", "880 Hz loudspeaker tone", TestCategory.AUDIO, Icons.AutoMirrored.Rounded.VolumeUp),
    HEADSET("Headset", "Wired / USB / BT detection", TestCategory.AUDIO, Icons.Rounded.Headphones),
    EARPIECE("Earpiece", "520 Hz call earpiece tone", TestCategory.AUDIO, Icons.Rounded.PhoneInTalk),
    MICROPHONE("Microphone", "Live amplitude meter", TestCategory.AUDIO, Icons.Rounded.Mic),
    FINGERPRINT("Fingerprint", "Biometric scanner prompt", TestCategory.INPUT, Icons.Rounded.Fingerprint),
    FACE_DETECTION("Face detection", "Face unlock hardware check", TestCategory.INPUT, Icons.Rounded.Face)
}

@Composable
fun TestsScreen(viewModel: DeviceViewModel? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val batteryState = viewModel?.battery?.collectAsStateWithLifecycle()?.value
    val prefs = remember(context) { context.getSharedPreferences(PREFS_TESTS, Context.MODE_PRIVATE) }

    // Persisted Pass / Fail / Not run status map for all 17 tests
    val statuses = remember {
        mutableStateMapOf<HardwareTestId, TestStatus>().apply {
            HardwareTestId.entries.forEach { id ->
                val raw = prefs.getString(id.name, TestStatus.NOT_RUN.name)
                put(id, runCatching { TestStatus.valueOf(raw ?: "NOT_RUN") }.getOrDefault(TestStatus.NOT_RUN))
            }
        }
    }

    fun setStatus(id: HardwareTestId, status: TestStatus) {
        statuses[id] = status
        prefs.edit().putString(id.name, status.name).apply()
    }

    fun resetAll() {
        val editor = prefs.edit()
        HardwareTestId.entries.forEach { id ->
            statuses[id] = TestStatus.NOT_RUN
            editor.remove(id.name)
        }
        editor.apply()
    }

    var category by remember { mutableStateOf(TestCategory.ALL) }
    var expandedId by remember { mutableStateOf<HardwareTestId?>(null) }

    // Interactive states
    var torchOn by remember { mutableStateOf(false) }
    var torchError by remember { mutableStateOf<String?>(null) }
    var displayTestOpen by remember { mutableStateOf(false) }
    var multitouchOpen by remember { mutableStateOf(false) }
    var lastKeyEvent by remember { mutableStateOf("Press a volume / hardware button") }
    var brightness by remember { mutableFloatStateOf(0.5f) }
    var speakerStatus by remember { mutableStateOf("Tap to play 880 Hz tone") }
    var earpieceStatus by remember { mutableStateOf("Tap to play 520 Hz earpiece tone") }
    var micTesting by remember { mutableStateOf(false) }
    var micLevel by remember { mutableFloatStateOf(0f) }
    var micStatus by remember { mutableStateOf("Tap to measure microphone input") }
    var fingerprintStatus by remember { mutableStateOf("Tap to verify fingerprint sensor") }
    var faceStatus by remember { mutableStateOf("Tap to check face authentication") }

    // Live sensor states (registered only while the matching row is expanded)
    var lightLux by remember { mutableStateOf<Float?>(null) }
    var proximityCm by remember { mutableStateOf<Float?>(null) }
    var proximityMaxRange by remember { mutableFloatStateOf(5f) }
    var accelXyz by remember { mutableStateOf(Triple(0f, 0f, 0f)) }

    val hdrCapabilitiesText = remember(context) { readHdrCapabilities(context) }
    val headsetState = remember(expandedId, context) { isHeadsetConnected(context) }
    val faceHardwareSupported = remember(context) { hasFaceFeature(context) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micTesting = true
        } else {
            micStatus = "Microphone permission denied"
        }
    }

    val activity = context as? Activity
    DisposableEffect(Unit) {
        onDispose {
            if (torchOn) setTorch(context, false)
            micTesting = false
            activity?.window?.attributes = activity?.window?.attributes?.apply {
                screenBrightness = -1f
            }
        }
    }

    DisposableEffect(micTesting) {
        if (!micTesting) return@DisposableEffect onDispose {}
        val job = scope.launch(Dispatchers.IO) {
            runMicMeter(
                onLevel = { lvl ->
                    micLevel = lvl
                    micStatus = String.format(Locale.US, "Amplitude: %.0f%%", lvl * 100f)
                },
                onError = { msg ->
                    micStatus = msg
                    micTesting = false
                }
            )
        }
        onDispose { job.cancel() }
    }

    // Bind live sensor listener only when that sensor card is expanded
    DisposableEffect(expandedId) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val targetSensor = when (expandedId) {
            HardwareTestId.LIGHT_SENSOR -> sm.getDefaultSensor(Sensor.TYPE_LIGHT)
            HardwareTestId.PROXIMITY -> sm.getDefaultSensor(Sensor.TYPE_PROXIMITY)
            HardwareTestId.ACCELEROMETER -> sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            else -> null
        }
        if (targetSensor == null) return@DisposableEffect onDispose {}
        if (targetSensor.type == Sensor.TYPE_PROXIMITY) {
            proximityMaxRange = targetSensor.maximumRange.coerceAtLeast(1f)
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_LIGHT -> lightLux = event.values.firstOrNull()
                    Sensor.TYPE_PROXIMITY -> proximityCm = event.values.firstOrNull()
                    Sensor.TYPE_ACCELEROMETER -> {
                        if (event.values.size >= 3) {
                            accelXyz = Triple(event.values[0], event.values[1], event.values[2])
                        }
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm.registerListener(listener, targetSensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }

    val totalCount = HardwareTestId.entries.size
    val passedCount = statuses.values.count { it == TestStatus.PASSED }
    val failedCount = statuses.values.count { it == TestStatus.FAILED }
    val notRunCount = (totalCount - passedCount - failedCount).coerceAtLeast(0)

    val visibleTests = remember(category) {
        if (category == TestCategory.ALL) HardwareTestId.entries
        else HardwareTestId.entries.filter { it.category == category }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .focusable()
            .onKeyEvent { event ->
                lastKeyEvent = "KeyCode ${event.nativeKeyEvent.keyCode} (action ${event.nativeKeyEvent.action})"
                false
            },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero Diagnostics Summary Card (17-cell interactive matrix)
        item(key = "tests_hero", contentType = "hero") {
            DiagnosticsSummaryHero(
                total = totalCount,
                passed = passedCount,
                failed = failedCount,
                notRun = notRunCount,
                statuses = statuses,
                expandedId = expandedId,
                onSelectTest = { id ->
                    category = TestCategory.ALL
                    expandedId = if (expandedId == id) null else id
                },
                onReset = { resetAll() }
            )
        }

        // Category Filter Chips
        item(key = "tests_chips", contentType = "chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TestCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        // 17 Interactive Hardware Test Cards
        items(
            items = visibleTests,
            key = { it.name },
            contentType = { "test_row" }
        ) { testId ->
            val currentStatus = statuses[testId] ?: TestStatus.NOT_RUN
            val isExpanded = expandedId == testId

            val liveHint = when (testId) {
                HardwareTestId.FLASHLIGHT -> if (torchOn) "ON" else "OFF"
                HardwareTestId.HDR -> hdrCapabilitiesText.substringBefore(",").take(14)
                HardwareTestId.BACKLIGHT -> "${(brightness * 100).toInt()}%"
                HardwareTestId.LIGHT_SENSOR -> lightLux?.let { String.format(Locale.US, "%.0f lux", it) }
                HardwareTestId.PROXIMITY -> proximityCm?.let { if (it < proximityMaxRange) "Near" else "Far" }
                HardwareTestId.CHARGING -> batteryState?.status
                HardwareTestId.HEADSET -> if (headsetState) "Connected" else "None"
                HardwareTestId.MICROPHONE -> if (micTesting) "LIVE" else null
                else -> null
            }

            DiagnosticTestItemCard(
                icon = testId.icon,
                title = testId.title,
                subtitle = testId.subtitle,
                liveHint = liveHint,
                status = currentStatus,
                expanded = isExpanded,
                onToggleExpand = {
                    expandedId = if (isExpanded) null else testId
                },
                onMarkStatus = { newStatus ->
                    setStatus(testId, if (currentStatus == newStatus) TestStatus.NOT_RUN else newStatus)
                }
            ) {
                when (testId) {
                    HardwareTestId.FLASHLIGHT -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (torchOn) "Torch is ON" else "Torch is OFF",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Switch(
                                checked = torchOn,
                                onCheckedChange = { enable ->
                                    val ok = setTorch(context, enable)
                                    if (ok) {
                                        torchOn = enable
                                        torchError = null
                                    } else {
                                        torchError = "Flash unavailable on this device"
                                    }
                                }
                            )
                        }
                        torchError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    HardwareTestId.VIBRATION -> {
                        FilledTonalButton(
                            onClick = { vibrateOnce(context) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text("Pulse vibration (300 ms)")
                        }
                    }

                    HardwareTestId.BUTTONS -> {
                        Text(
                            text = lastKeyEvent,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HardwareTestId.MULTITOUCH -> {
                        FilledTonalButton(
                            onClick = { multitouchOpen = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text("Open touch canvas")
                        }
                    }

                    HardwareTestId.DISPLAY -> {
                        FilledTonalButton(
                            onClick = { displayTestOpen = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text("Start fullscreen color test")
                        }
                    }

                    HardwareTestId.HDR -> {
                        SpecRow("HDR support", hdrCapabilitiesText, showDivider = false)
                    }

                    HardwareTestId.BACKLIGHT -> {
                        Text(
                            text = "Brightness: ${(brightness * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = brightness,
                            onValueChange = { value ->
                                brightness = value
                                activity?.window?.attributes = activity?.window?.attributes?.apply {
                                    screenBrightness = value.coerceIn(0.05f, 1f)
                                }
                            }
                        )
                    }

                    HardwareTestId.LIGHT_SENSOR -> {
                        val lux = lightLux
                        SpecRow(
                            "Illuminance",
                            if (lux != null) String.format(Locale.US, "%.1f lux", lux) else "Waiting for reading…",
                            showDivider = false
                        )
                    }

                    HardwareTestId.PROXIMITY -> {
                        val cm = proximityCm
                        val stateLabel = when {
                            cm == null -> "Cover the top sensor to test…"
                            cm < proximityMaxRange -> String.format(Locale.US, "NEAR (%.1f cm)", cm)
                            else -> String.format(Locale.US, "FAR (%.1f cm)", cm)
                        }
                        SpecRow("State", stateLabel, showDivider = false)
                    }

                    HardwareTestId.ACCELEROMETER -> {
                        SpecRow("X axis", String.format(Locale.US, "%.2f m/s²", accelXyz.first))
                        SpecRow("Y axis", String.format(Locale.US, "%.2f m/s²", accelXyz.second))
                        SpecRow("Z axis", String.format(Locale.US, "%.2f m/s²", accelXyz.third), showDivider = false)
                    }

                    HardwareTestId.CHARGING -> {
                        SpecRow("Status", batteryState?.status ?: "N/A")
                        SpecRow("Source", batteryState?.plugged ?: "N/A")
                        SpecRow("Current", batteryState?.currentMa?.let { String.format(Locale.US, "%.0f mA", it) } ?: "N/A")
                        SpecRow("Power", batteryState?.powerWatts?.let { String.format(Locale.US, "%.2f W", it) } ?: "N/A", showDivider = false)
                    }

                    HardwareTestId.SPEAKERS -> {
                        Text(
                            text = speakerStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = {
                                speakerStatus = "Playing 880 Hz on speaker…"
                                scope.launch(Dispatchers.IO) {
                                    playTone(context, earpiece = false)
                                    speakerStatus = "Speaker tone complete"
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text("Play speaker tone")
                        }
                    }

                    HardwareTestId.HEADSET -> {
                        SpecRow(
                            "Detected",
                            if (headsetState) "Connected" else "No headset detected",
                            valueColor = if (headsetState) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            showDivider = false
                        )
                    }

                    HardwareTestId.EARPIECE -> {
                        Text(
                            text = earpieceStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = {
                                earpieceStatus = "Playing 520 Hz on earpiece…"
                                scope.launch(Dispatchers.IO) {
                                    playTone(context, earpiece = true)
                                    earpieceStatus = "Earpiece tone complete"
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text("Play earpiece tone")
                        }
                    }

                    HardwareTestId.MICROPHONE -> {
                        Text(
                            text = micStatus,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { micLevel.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (micTesting) {
                                    micTesting = false
                                    micLevel = 0f
                                    micStatus = "Stopped"
                                } else if (ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                ) {
                                    micTesting = true
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text(if (micTesting) "Stop mic test" else "Start mic test")
                        }
                    }

                    HardwareTestId.FINGERPRINT -> {
                        Text(
                            text = fingerprintStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = {
                                triggerBiometricTest(context, "Fingerprint Test", "Touch sensor to verify") { status ->
                                    fingerprintStatus = status
                                    if (status.startsWith("PASS")) setStatus(HardwareTestId.FINGERPRINT, TestStatus.PASSED)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text("Verify fingerprint")
                        }
                    }

                    HardwareTestId.FACE_DETECTION -> {
                        SpecRow(
                            "Face hardware",
                            if (faceHardwareSupported) "Supported" else "Not reported",
                            showDivider = false
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = faceStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = {
                                triggerBiometricTest(context, "Face Detection Test", "Look at camera to verify") { status ->
                                    faceStatus = status
                                    if (status.startsWith("PASS")) setStatus(HardwareTestId.FACE_DETECTION, TestStatus.PASSED)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text("Verify face unlock")
                        }
                    }
                }
            }
        }

        item(key = "tests_bottom_pad", contentType = "spacer") {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (displayTestOpen) {
        val colors = listOf(Color.Red, Color.Green, Color.Blue, Color.White, Color.Black)
        var colorIndex by remember { mutableIntStateOf(0) }
        Dialog(
            onDismissRequest = { displayTestOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors[colorIndex])
                    .clickable {
                        if (colorIndex < colors.lastIndex) colorIndex++ else displayTestOpen = false
                    },
                contentAlignment = Alignment.BottomCenter
            ) {
                Text(
                    text = "Tap to cycle color (${colorIndex + 1}/${colors.size})",
                    color = if (colors[colorIndex] == Color.White) Color.Black else Color.White,
                    modifier = Modifier
                        .padding(24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.4f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }

    if (multitouchOpen) {
        val pointers = remember { mutableStateMapOf<Long, Offset>() }
        Dialog(
            onDismissRequest = { multitouchOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0D1117))
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { change ->
                                    if (change.pressed) {
                                        pointers[change.id.value] = change.position
                                    } else {
                                        pointers.remove(change.id.value)
                                    }
                                    change.consume()
                                }
                            }
                        }
                    }
            ) {
                val touchOuter = MaterialTheme.colorScheme.primary
                val touchInner = MaterialTheme.colorScheme.tertiary
                Canvas(modifier = Modifier.fillMaxSize()) {
                    pointers.values.forEach { pos ->
                        drawCircle(color = touchOuter, radius = 28.dp.toPx(), center = pos)
                        drawCircle(color = touchInner, radius = 9.dp.toPx(), center = pos)
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Active touches: ${pointers.size}",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { multitouchOpen = false }) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsSummaryHero(
    total: Int,
    passed: Int,
    failed: Int,
    notRun: Int,
    statuses: Map<HardwareTestId, TestStatus>,
    expandedId: HardwareTestId?,
    onSelectTest: (HardwareTestId) -> Unit,
    onReset: () -> Unit
) {
    val checked = passed + failed
    val pct = if (total > 0) ((checked * 100f) / total).toInt() else 0
    val accent = MaterialTheme.colorScheme.primary
    val passColor = MaterialTheme.colorScheme.tertiary
    val failColor = MaterialTheme.colorScheme.error
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val badgeLabel = when {
        checked == 0 -> "Ready"
        failed > 0 -> "$failed issue${if (failed == 1) "" else "s"}"
        checked == total -> "All clear"
        else -> "$pct% done"
    }
    val badgeBg = when {
        failed > 0 -> failColor.copy(alpha = 0.14f)
        checked == total && checked > 0 -> passColor.copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    }
    val badgeFg = when {
        failed > 0 -> failColor
        checked == total && checked > 0 -> passColor
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Top header: Score readout + Status badge + optional Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "HARDWARE CHECK",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$checked",
                            style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "/ $total tests",
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 7.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                if (checked > 0) {
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(onClick = onReset, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset tests",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 17-Slot Interactive Hardware Status Matrix (1 capsule per real test)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                HardwareTestId.entries.forEach { id ->
                    val st = statuses[id] ?: TestStatus.NOT_RUN
                    val isSelected = expandedId == id
                    val targetHeight = when {
                        st == TestStatus.PASSED -> 32.dp
                        st == TestStatus.FAILED -> 22.dp
                        isSelected -> 20.dp
                        else -> 12.dp
                    }
                    val targetColor = when {
                        st == TestStatus.PASSED -> passColor
                        st == TestStatus.FAILED -> failColor
                        isSelected -> accent
                        else -> trackColor
                    }
                    val animHeight by animateDpAsState(
                        targetValue = targetHeight,
                        animationSpec = tween(220),
                        label = "matrix_h_${id.name}"
                    )
                    val animColor by animateColorAsState(
                        targetValue = targetColor,
                        animationSpec = tween(200),
                        label = "matrix_c_${id.name}"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(role = Role.Button) { onSelectTest(id) },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(animHeight)
                                .clip(RoundedCornerShape(6.dp))
                                .background(animColor)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom 3-column equal-height KPI tiles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiagnosticsKpiTile(
                    dotColor = passColor,
                    count = "$passed",
                    label = "Passed",
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                DiagnosticsKpiTile(
                    dotColor = failColor,
                    count = "$failed",
                    label = "Failed",
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                DiagnosticsKpiTile(
                    dotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    count = "$notRun",
                    label = "Remaining",
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun DiagnosticsKpiTile(
    dotColor: Color,
    count: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = count,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DiagnosticTestItemCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    liveHint: String?,
    status: TestStatus,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onMarkStatus: (TestStatus) -> Unit,
    content: @Composable () -> Unit
) {
    val passColor = MaterialTheme.colorScheme.tertiary
    val failColor = MaterialTheme.colorScheme.error
    val neutralTint = MaterialTheme.colorScheme.onSurfaceVariant
    val statusIcon = when (status) {
        TestStatus.PASSED -> Icons.Rounded.CheckCircle
        TestStatus.FAILED -> Icons.Rounded.Cancel
        TestStatus.NOT_RUN -> Icons.Rounded.HelpOutline
    }
    val statusTint = when (status) {
        TestStatus.PASSED -> passColor
        TestStatus.FAILED -> failColor
        TestStatus.NOT_RUN -> neutralTint
    }
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(180),
        label = "test_chevron"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(19.dp)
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
                    Text(
                        text = liveHint ?: subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (liveHint != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = statusIcon,
                    contentDescription = status.name,
                    tint = statusTint,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = chevronRot }
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                ) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    content()
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isPassed = status == TestStatus.PASSED
                        val isFailed = status == TestStatus.FAILED
                        OutlinedButton(
                            onClick = { onMarkStatus(TestStatus.FAILED) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(42.dp),
                            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isFailed) failColor.copy(alpha = 0.14f) else Color.Transparent,
                                contentColor = if (isFailed) failColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Fail", fontWeight = if (isFailed) FontWeight.SemiBold else FontWeight.Medium)
                        }
                        FilledTonalButton(
                            onClick = { onMarkStatus(TestStatus.PASSED) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(42.dp),
                            colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isPassed) passColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                contentColor = if (isPassed) passColor else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pass", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

private fun setTorch(context: Context, enable: Boolean): Boolean = runCatching {
    val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    val cameraId = cm.cameraIdList.firstOrNull() ?: return false
    cm.setTorchMode(cameraId, enable)
    true
}.getOrDefault(false)

@Suppress("DEPRECATION")
private fun vibrateOnce(context: Context) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(300L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrator.vibrate(300L)
        }
    }
}

private fun readHdrCapabilities(context: Context): String = runCatching {
    val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    @Suppress("DEPRECATION")
    val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        context.display ?: wm.defaultDisplay
    } else {
        wm.defaultDisplay
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && display != null) {
        val types = display.hdrCapabilities?.supportedHdrTypes ?: return "Not supported"
        if (types.isEmpty()) return "Not supported"
        val labels = types.toList().mapNotNull {
            when (it) {
                Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> "Dolby Vision"
                Display.HdrCapabilities.HDR_TYPE_HDR10 -> "HDR10"
                Display.HdrCapabilities.HDR_TYPE_HLG -> "HLG"
                Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> "HDR10+"
                else -> null
            }
        }
        if (labels.isNotEmpty()) labels.joinToString(", ") else "HDR supported"
    } else {
        "Not supported"
    }
}.getOrDefault("Unavailable")

private fun hasFaceFeature(context: Context): Boolean = runCatching {
    context.packageManager.hasSystemFeature("android.hardware.biometrics.face")
}.getOrDefault(false)

private fun isHeadsetConnected(context: Context): Boolean = runCatching {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { dev ->
        dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
            dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            dev.type == AudioDeviceInfo.TYPE_USB_HEADSET
    }
}.getOrDefault(false)

@Suppress("DEPRECATION")
private fun playTone(context: Context, earpiece: Boolean) {
    runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val oldMode = am.mode
        val oldSpeaker = am.isSpeakerphoneOn
        if (earpiece) {
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            am.isSpeakerphoneOn = false
        }

        val sampleRate = 44100
        val durationSec = 0.6
        val numSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(numSamples)
        val freqHz = if (earpiece) 520.0 else 880.0
        for (i in 0 until numSamples) {
            buffer[i] = (sin(2.0 * PI * i * freqHz / sampleRate) * Short.MAX_VALUE * 0.4).toInt().toShort()
        }

        val usage = if (earpiece) AudioAttributes.USAGE_VOICE_COMMUNICATION else AudioAttributes.USAGE_MEDIA
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(buffer.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(buffer, 0, buffer.size)
        track.play()
        Thread.sleep((durationSec * 1000).toLong() + 100L)
        track.stop()
        track.release()

        if (earpiece) {
            am.mode = oldMode
            am.isSpeakerphoneOn = oldSpeaker
        }
    }
}

@SuppressLint("MissingPermission")
private suspend fun runMicMeter(
    onLevel: (Float) -> Unit,
    onError: (String) -> Unit
) = withContext(Dispatchers.IO) {
    val sampleRate = 16000
    val minBuf = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    )
    if (minBuf <= 0) {
        onError("AudioRecord unavailable on this device")
        return@withContext
    }

    val recorder = runCatching {
        AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf
        )
    }.getOrNull()

    if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
        onError("Failed to initialize microphone")
        return@withContext
    }

    val buf = ShortArray(minBuf)
    try {
        recorder.startRecording()
        while (isActive) {
            val read = recorder.read(buf, 0, buf.size)
            if (read > 0) {
                var peak = 0
                for (i in 0 until read) {
                    val v = abs(buf[i].toInt())
                    if (v > peak) peak = v
                }
                val normalized = (peak / 20_000f).coerceIn(0f, 1f)
                withContext(Dispatchers.Main) { onLevel(normalized) }
            }
            delay(80L)
        }
    } catch (e: Exception) {
        onError(e.message ?: "Mic read error")
    } finally {
        runCatching { recorder.stop() }
        runCatching { recorder.release() }
    }
}

private fun triggerBiometricTest(
    context: Context,
    title: String,
    subtitle: String,
    onResult: (String) -> Unit
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        onResult("BiometricPrompt requires Android 9+ (API 28)")
        return
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val bm = context.getSystemService(BiometricManager::class.java)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        val status = bm?.canAuthenticate(authenticators)
        if (status != BiometricManager.BIOMETRIC_SUCCESS) {
            onResult("Biometrics unavailable or not enrolled (code $status)")
            return
        }
    } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
        val bm = context.getSystemService(BiometricManager::class.java)
        @Suppress("DEPRECATION")
        val status = bm?.canAuthenticate()
        if (status != BiometricManager.BIOMETRIC_SUCCESS) {
            onResult("Biometrics unavailable or not enrolled (code $status)")
            return
        }
    }
    val prompt = BiometricPrompt.Builder(context)
        .setTitle(title)
        .setSubtitle(subtitle)
        .setNegativeButton("Cancel", context.mainExecutor) { _, _ ->
            onResult("Test cancelled")
        }
        .build()

    prompt.authenticate(
        CancellationSignal(),
        context.mainExecutor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                onResult("PASS — Biometric authentication succeeded")
            }

            override fun onAuthenticationFailed() {
                onResult("Unrecognized biometric — try again")
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                onResult("Error ($errorCode): $errString")
            }
        }
    )
}
