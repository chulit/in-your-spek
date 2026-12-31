package id.yourspec.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.yourspec.app.ui.navigation.YourSpecNavHost
import id.yourspec.app.ui.theme.YourSpecTheme
import id.yourspec.app.ui.viewmodel.DeviceViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as YourSpecApp
        setContent {
            val targetTheme by app.themePreferences.settings.collectAsStateWithLifecycle()
            var renderedTheme by remember { mutableStateOf(targetTheme) }
            val view = LocalView.current

            val captureLayer = rememberGraphicsLayer()
            var snapshot by remember { mutableStateOf<ImageBitmap?>(null) }
            val snapshotAlpha = remember { Animatable(0f) }

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !renderedTheme.darkTheme
                controller.isAppearanceLightNavigationBars = !renderedTheme.darkTheme
            }

            LaunchedEffect(targetTheme) {
                if (targetTheme == renderedTheme) return@LaunchedEffect
                val bmp = runCatching { captureLayer.toImageBitmap() }.getOrNull()
                if (bmp != null) {
                    snapshot = bmp
                    snapshotAlpha.snapTo(1f)
                }
                renderedTheme = targetTheme
                // Wait two frames so header, cards, and bottom bar are fully drawn underneath
                withFrameNanos { }
                withFrameNanos { }
                if (bmp != null) {
                    snapshotAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                    )
                    snapshot = null
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            captureLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(captureLayer)
                        }
                ) {
                    YourSpecTheme(
                        darkTheme = renderedTheme.darkTheme,
                        dynamicColor = renderedTheme.dynamicColor
                    ) {
                        val vm: DeviceViewModel = viewModel(factory = DeviceViewModel.Factory(app.repository))
                        YourSpecNavHost(viewModel = vm, themePreferences = app.themePreferences)
                    }
                }
                val currentSnapshot = snapshot
                if (currentSnapshot != null && snapshotAlpha.value > 0f) {
                    Image(
                        bitmap = currentSnapshot,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = snapshotAlpha.value }
                    )
                }
            }
        }
    }
}
