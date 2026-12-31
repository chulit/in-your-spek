package id.yourspec.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import android.view.animation.PathInterpolator
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.yourspec.app.ui.navigation.YourSpecNavHost
import id.yourspec.app.ui.theme.YourSpecTheme
import id.yourspec.app.ui.viewmodel.DeviceViewModel

class MainActivity : ComponentActivity() {
    private var themeOverlay: ImageView? = null
    private var themeOverlayBitmap: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as YourSpecApp
        setContent {
            val targetTheme by app.themePreferences.settings.collectAsStateWithLifecycle()
            var renderedTheme by remember { mutableStateOf(targetTheme) }
            val view = LocalView.current

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !renderedTheme.darkTheme
                controller.isAppearanceLightNavigationBars = !renderedTheme.darkTheme
            }

            LaunchedEffect(targetTheme) {
                if (targetTheme == renderedTheme) return@LaunchedEffect
                crossfadeToTheme { renderedTheme = targetTheme }
            }

            YourSpecTheme(
                darkTheme = renderedTheme.darkTheme,
                dynamicColor = renderedTheme.dynamicColor
            ) {
                val vm: DeviceViewModel = viewModel(factory = DeviceViewModel.Factory(app.repository))
                YourSpecNavHost(viewModel = vm, themePreferences = app.themePreferences)
            }
        }
    }

    private fun clearThemeOverlay() {
        val prev = themeOverlay
        if (prev != null) {
            prev.animate().cancel()
            (prev.parent as? ViewGroup)?.removeView(prev)
            prev.setImageDrawable(null)
            themeOverlay = null
        }
        themeOverlayBitmap?.takeIf { !it.isRecycled }?.recycle()
        themeOverlayBitmap = null
    }

    private fun crossfadeToTheme(applyTheme: () -> Unit) {
        val root = window.decorView as? ViewGroup
        if (root == null || root.width <= 0 || root.height <= 0) {
            applyTheme()
            return
        }
        clearThemeOverlay()

        val bitmap = try {
            Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        } catch (_: OutOfMemoryError) {
            applyTheme()
            return
        }

        val showOverlayAndSwitch = { captured: Bitmap? ->
            if (captured != null && !isFinishing && !isDestroyed) {
                val overlay = ImageView(this).apply {
                    setImageBitmap(captured)
                    scaleType = ImageView.ScaleType.FIT_XY
                    isClickable = false
                    isFocusable = false
                    importantForAccessibility = ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO
                }
                themeOverlay = overlay
                themeOverlayBitmap = captured
                root.addView(overlay, ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT))
                applyTheme()
                overlay.postOnAnimation {
                    overlay.animate()
                        .alpha(0f)
                        .setDuration(260L)
                        .setInterpolator(PathInterpolator(0.4f, 0f, 0.2f, 1f))
                        .withEndAction { clearThemeOverlay() }
                        .start()
                }
            } else {
                captured?.takeIf { !it.isRecycled }?.recycle()
                applyTheme()
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                PixelCopy.request(
                    window,
                    bitmap,
                    { result ->
                        if (result == PixelCopy.SUCCESS) {
                            showOverlayAndSwitch(bitmap)
                        } else {
                            bitmap.recycle()
                            applyTheme()
                        }
                    },
                    Handler(Looper.getMainLooper())
                )
            } catch (_: IllegalArgumentException) {
                bitmap.recycle()
                applyTheme()
            }
        } else {
            runCatching {
                val canvas = Canvas(bitmap)
                root.draw(canvas)
                showOverlayAndSwitch(bitmap)
            }.onFailure {
                bitmap.recycle()
                applyTheme()
            }
        }
    }

    override fun onDestroy() {
        clearThemeOverlay()
        super.onDestroy()
    }
}
