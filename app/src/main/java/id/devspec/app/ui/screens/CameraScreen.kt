package id.devspec.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.devspec.app.ui.components.SectionCard
import id.devspec.app.ui.components.SpecRow
import id.devspec.app.ui.theme.DevSpecTertiary
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

@Composable
fun CameraScreen(viewModel: DeviceViewModel) {
    val cameras by viewModel.cameras.collectAsStateWithLifecycle()

    if (cameras.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "No Camera2 sensors reported",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(cameras, key = { it.id }) { cam ->
            SectionCard(title = "${cam.facing} Camera", trailing = "ID ${cam.id}") {
                SpecRow(
                    "Megapixels",
                    cam.megapixels?.let { String.format(Locale.US, "%.1f MP", it) } ?: "N/A"
                )
                SpecRow("Pixel Array", cam.pixelArraySize)
                SpecRow(
                    "Aperture",
                    if (cam.apertures.isNotEmpty()) cam.apertures.joinToString(", ") { "f/$it" } else "N/A"
                )
                SpecRow(
                    "Focal Length",
                    if (cam.focalLengthsMm.isNotEmpty()) cam.focalLengthsMm.joinToString(", ") { "${it} mm" } else "N/A"
                )
                SpecRow("ISO Range", cam.isoRange ?: "N/A")
                SpecRow(
                    "RAW Capture",
                    if (cam.supportsRaw) "Supported" else "No",
                    valueColor = if (cam.supportsRaw) DevSpecTertiary else MaterialTheme.colorScheme.onSurface
                )
                SpecRow("Flash", if (cam.hasFlash) "Available" else "No")
                SpecRow("Hardware Level", cam.hardwareLevel, showDivider = false)
            }
        }
    }
}
