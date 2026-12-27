package id.devspec.app.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColors = darkColorScheme(
    primary = DevSpecPrimary,
    onPrimary = Color(0xFF041C2B),
    secondary = DevSpecSecondary,
    tertiary = DevSpecTertiary,
    background = DevSpecBg,
    onBackground = DevSpecTextPrimary,
    surface = DevSpecSurface,
    onSurface = DevSpecTextPrimary,
    surfaceVariant = DevSpecSurfaceVariant,
    onSurfaceVariant = DevSpecTextSecondary,
    outline = DevSpecOutline,
    error = DevSpecError
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0284C7),
    secondary = Color(0xFF0891B2),
    tertiary = Color(0xFF059669)
)

@Composable
fun DevSpecTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
