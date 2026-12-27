package id.devspec.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import id.devspec.app.ui.components.DataRow
import id.devspec.app.ui.components.SectionHeader
import id.devspec.app.ui.components.TonalGroup
import id.devspec.app.ui.viewmodel.DeviceViewModel
import java.util.Locale

@Composable
fun CameraScreen(viewModel: DeviceViewModel) {
    val cameras by viewModel.cameras.collectAsStateWithLifecycle()

    if (cameras.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No Camera2 sensors reported",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(cameras, key = { it.id }) { cam ->
            SectionHeader(title = "${cam.facing} camera", trailing = "ID ${cam.id}")
            TonalGroup {
                DataRow("Resolution", cam.megapixels?.let { String.format(Locale.US, "%.1f MP", it) } ?: "N/A")
                DataRow("Pixel array", cam.pixelArraySize)
                DataRow("Aperture", if (cam.apertures.isNotEmpty()) cam.apertures.joinToString(", ") { "f/$it" } else "N/A")
                DataRow("Focal length", if (cam.focalLengthsMm.isNotEmpty()) cam.focalLengthsMm.joinToString(", ") { "${it} mm" } else "N/A")
                DataRow("ISO range", cam.isoRange ?: "N/A")
                DataRow(
                    "RAW capture",
                    if (cam.supportsRaw) "Supported" else "No",
                    valueColor = if (cam.supportsRaw) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                )
                DataRow("Flash", if (cam.hasFlash) "Available" else "None")
                DataRow("Hardware level", cam.hardwareLevel, monospace = true, showDivider = false)
            }
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
