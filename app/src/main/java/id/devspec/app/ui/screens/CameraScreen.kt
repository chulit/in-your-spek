package id.devspec.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.ui.components.AccentPill
import id.devspec.app.ui.components.BentoCard
import id.devspec.app.ui.components.BentoInfoPair
import id.devspec.app.ui.components.DevSpecPalette
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

@Composable
fun CameraScreen(viewModel: DeviceViewModel) {
    val cameras by viewModel.cameras.collectAsStateWithLifecycle()

    if (cameras.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = "No Camera2 sensors reported", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(cameras, key = { it.id }) { cam ->
            val accent = if (cam.facing.equals("Rear", true)) DevSpecPalette.Indigo else DevSpecPalette.Cyan
            BentoCard(
                title = "${cam.facing} Camera",
                icon = Icons.Default.CameraAlt,
                accent = accent,
                trailing = "ID ${cam.id}"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = cam.megapixels?.let { String.format(Locale.US, "%.1f MP", it) } ?: "N/A",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AccentPill(cam.hardwareLevel, DevSpecPalette.Sky)
                        if (cam.supportsRaw) AccentPill("RAW", DevSpecPalette.Emerald)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                BentoInfoPair(
                    "Pixel Array",
                    cam.pixelArraySize,
                    "Aperture",
                    if (cam.apertures.isNotEmpty()) cam.apertures.joinToString(", ") { "f/$it" } else "N/A"
                )
                Spacer(modifier = Modifier.height(8.dp))
                BentoInfoPair(
                    "Focal Length",
                    if (cam.focalLengthsMm.isNotEmpty()) cam.focalLengthsMm.joinToString(", ") { "${it} mm" } else "N/A",
                    "ISO Range",
                    cam.isoRange ?: "N/A"
                )
                Spacer(modifier = Modifier.height(8.dp))
                BentoInfoPair(
                    "Flash",
                    if (cam.hasFlash) "Available" else "None",
                    "RAW Capture",
                    if (cam.supportsRaw) "Supported" else "No",
                    rightColor = if (cam.supportsRaw) DevSpecPalette.Emerald else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
