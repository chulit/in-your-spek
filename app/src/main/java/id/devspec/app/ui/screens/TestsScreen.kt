package id.devspec.app.ui.screens

import android.app.Activity
import android.content.Context
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import id.devspec.app.ui.components.SectionCard
import id.devspec.app.ui.theme.DevSpecPrimary
import id.devspec.app.ui.theme.DevSpecTertiary

@Composable
fun TestsScreen() {
    val context = LocalContext.current
    var torchOn by remember { mutableStateOf(false) }
    var torchError by remember { mutableStateOf<String?>(null) }
    var displayTestOpen by remember { mutableStateOf(false) }
    var multitouchOpen by remember { mutableStateOf(false) }
    var lastKeyEvent by remember { mutableStateOf("Press a volume / hardware button") }
    var brightness by remember { mutableFloatStateOf(0.5f) }

    val activity = context as? Activity
    DisposableEffect(Unit) {
        onDispose {
            if (torchOn) setTorch(context, false)
            activity?.window?.attributes = activity?.window?.attributes?.apply {
                screenBrightness = -1f
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .focusable()
            .onKeyEvent { event ->
                lastKeyEvent = "KeyCode ${event.nativeKeyEvent.keyCode} (action ${event.nativeKeyEvent.action})"
                false
            },
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard(title = "1. Flashlight") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (torchOn) "Torch is ON" else "Torch is OFF")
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
            SectionCard(title = "2. Vibrator") {
                Button(
                    onClick = { vibrateOnce(context) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Pulse Vibration (300 ms)")
                }
            }
        }

        item {
            SectionCard(title = "3. Display Dead-Pixel Test") {
                Button(
                    onClick = { displayTestOpen = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Start Fullscreen Color Test")
                }
            }
        }

        item {
            SectionCard(title = "4. Multitouch Test") {
                Button(
                    onClick = { multitouchOpen = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Touch Canvas")
                }
            }
        }

        item {
            SectionCard(title = "5. Hardware Buttons") {
                Text(
                    text = lastKeyEvent,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SectionCard(title = "6. Backlight Slider", trailing = "${(brightness * 100).toInt()}%") {
                Slider(
                    value = brightness,
                    onValueChange = { value ->
                        brightness = value
                        activity?.window?.attributes = activity?.window?.attributes?.apply {
                            screenBrightness = value.coerceIn(0.05f, 1f)
                        }
                    }
                )
                Text(
                    text = "Resets to system brightness when leaving this screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                Canvas(modifier = Modifier.fillMaxSize()) {
                    pointers.values.forEach { pos ->
                        drawCircle(color = DevSpecPrimary, radius = 64f, center = pos)
                        drawCircle(color = DevSpecTertiary, radius = 20f, center = pos)
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Active Touches: ${pointers.size}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FontFamily.Monospace,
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
