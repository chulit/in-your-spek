package id.devspec.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.ui.components.MetricBar
import id.devspec.app.ui.components.SectionCard
import id.devspec.app.ui.components.SpecRow
import id.devspec.app.ui.viewmodel.DeviceViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun TestsScreen(viewModel: DeviceViewModel? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val batteryState = viewModel?.battery?.collectAsStateWithLifecycle()?.value

    var torchOn by remember { mutableStateOf(false) }
    var torchError by remember { mutableStateOf<String?>(null) }
    var displayTestOpen by remember { mutableStateOf(false) }
    var multitouchOpen by remember { mutableStateOf(false) }
    var lastKeyEvent by remember { mutableStateOf("Press a volume / hardware button") }
    var brightness by remember { mutableFloatStateOf(0.5f) }

    var audioStatus by remember { mutableStateOf("Ready") }
    var micTesting by remember { mutableStateOf(false) }
    var micLevel by remember { mutableFloatStateOf(0f) }
    var micStatus by remember { mutableStateOf("Tap to test microphone level") }
    var biometricStatus by remember { mutableStateOf("Tap to test biometric sensor") }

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
                context = context,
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
        onDispose {
            job.cancel()
        }
    }

    var category by remember { mutableStateOf(TestCategory.ALL) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .focusable()
            .onKeyEvent { event ->
                lastKeyEvent = "KeyCode ${event.nativeKeyEvent.keyCode} (action ${event.nativeKeyEvent.action})"
                false
            },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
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

        if (category == TestCategory.ALL || category == TestCategory.POWER) {
            item {
                TestCard(icon = Icons.Rounded.FlashlightOn, title = "Flashlight") {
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
            }

            item {
                TestCard(icon = Icons.Rounded.Vibration, title = "Vibrator") {
                    FilledTonalButton(
                        onClick = { vibrateOnce(context) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Pulse vibration (300 ms)")
                    }
                }
            }

            item {
                TestCard(icon = Icons.Rounded.BatteryChargingFull, title = "Charging readout") {
                    SpecRow("Status", batteryState?.status ?: "N/A")
                    SpecRow("Source", batteryState?.plugged ?: "N/A")
                    SpecRow(
                        "Current",
                        batteryState?.currentMa?.let { String.format(Locale.US, "%.0f mA", it) } ?: "N/A"
                    )
                    SpecRow(
                        "Power",
                        batteryState?.powerWatts?.let { String.format(Locale.US, "%.2f W", it) } ?: "N/A",
                        showDivider = false
                    )
                }
            }
        }

        if (category == TestCategory.ALL || category == TestCategory.DISPLAY) {
            item {
                TestCard(icon = Icons.Rounded.Monitor, title = "Display dead-pixel test") {
                    FilledTonalButton(
                        onClick = { displayTestOpen = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Start fullscreen color test")
                    }
                }
            }

            item {
                TestCard(
                    icon = Icons.Rounded.Brightness6,
                    title = "Backlight slider",
                    trailing = "${(brightness * 100).toInt()}%"
                ) {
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
            }
        }

        if (category == TestCategory.ALL || category == TestCategory.INPUT) {
            item {
                TestCard(icon = Icons.Rounded.TouchApp, title = "Multitouch test") {
                    FilledTonalButton(
                        onClick = { multitouchOpen = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Open touch canvas")
                    }
                }
            }

            item {
                TestCard(icon = Icons.Rounded.Keyboard, title = "Hardware buttons") {
                    Text(
                        text = lastKeyEvent,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                TestCard(icon = Icons.Rounded.Fingerprint, title = "Biometric verification") {
                    Text(
                        text = biometricStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = {
                            triggerBiometricTest(context) { status -> biometricStatus = status }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Test biometrics")
                    }
                }
            }
        }

        if (category == TestCategory.ALL || category == TestCategory.AUDIO) {
            item {
                TestCard(icon = Icons.AutoMirrored.Rounded.VolumeUp, title = "Speakers, earpiece & headset") {
                    val headsetConnected = remember { isHeadsetConnected(context) }
                    SpecRow(
                        "Headset detected",
                        if (headsetConnected) "Connected" else "None",
                        valueColor = if (headsetConnected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        showDivider = false
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                audioStatus = "Playing 880 Hz on speaker…"
                                scope.launch(Dispatchers.IO) {
                                    playTone(context, earpiece = false)
                                    audioStatus = "Speaker test done"
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Speaker")
                        }
                        OutlinedButton(
                            onClick = {
                                audioStatus = "Playing tone on earpiece…"
                                scope.launch(Dispatchers.IO) {
                                    playTone(context, earpiece = true)
                                    audioStatus = "Earpiece test done"
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Earpiece")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = audioStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                TestCard(
                    icon = Icons.Rounded.Mic,
                    title = "Microphone test",
                    trailing = if (micTesting) "LIVE" else "IDLE"
                ) {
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
                    Spacer(modifier = Modifier.height(12.dp))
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
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (micTesting) "Stop mic test" else "Start mic test")
                    }
                }
            }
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
    context: Context,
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

private fun triggerBiometricTest(context: Context, onResult: (String) -> Unit) {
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
        .setTitle("DevSpec Biometric Test")
        .setSubtitle("Verify fingerprint / face scanner")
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

private enum class TestCategory(val label: String) {
    ALL("All"),
    POWER("Power"),
    DISPLAY("Display"),
    INPUT("Input"),
    AUDIO("Audio")
}

@Composable
private fun TestCard(
    icon: ImageVector,
    title: String,
    trailing: String? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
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
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (trailing != null) {
                    Text(
                        text = trailing,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
