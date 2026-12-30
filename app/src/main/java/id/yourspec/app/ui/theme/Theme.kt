package id.yourspec.app.ui.theme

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
    primary = BrandPrimaryDark,
    onPrimary = BrandOnPrimaryDark,
    primaryContainer = BrandPrimaryContainerDark,
    onPrimaryContainer = BrandOnPrimaryContainerDark,
    secondary = Color(0xFFB8C4D4),
    onSecondary = Color(0xFF1F2937),
    secondaryContainer = Color(0xFF232B36),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = StateGoodDark,
    background = Color(0xFF111316),
    onBackground = Color(0xFFE6E9EE),
    surface = Color(0xFF171A1F),
    onSurface = Color(0xFFE6E9EE),
    surfaceVariant = Color(0xFF22272E),
    onSurfaceVariant = Color(0xFF9AA4B2),
    outline = Color(0xFF343B45),
    outlineVariant = Color(0xFF262C34),
    surfaceTint = Color.Transparent,
    error = StateBadDark,
    onError = Color(0xFF3B0A0A)
)

private val LightColors = lightColorScheme(
    primary = BrandPrimaryLight,
    onPrimary = BrandOnPrimaryLight,
    primaryContainer = BrandPrimaryContainerLight,
    onPrimaryContainer = BrandOnPrimaryContainerLight,
    secondary = Color(0xFF4B5563),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8EDF3),
    onSecondaryContainer = Color(0xFF1F2937),
    tertiary = StateGoodLight,
    background = Color(0xFFE4E9F0),
    onBackground = Color(0xFF14171A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14171A),
    surfaceVariant = Color(0xFFDCE2EB),
    onSurfaceVariant = Color(0xFF4B5563),
    outline = Color(0xFFBAC3CF),
    outlineVariant = Color(0xFFCFD6E0),
    surfaceTint = Color.Transparent,
    error = StateBadLight,
    onError = Color.White
)

@Composable
fun YourSpecTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context).copy(
                    background = Color(0xFFE4E9F0),
                    surface = Color(0xFFFFFFFF),
                    surfaceVariant = Color(0xFFDCE2EB),
                    outlineVariant = Color(0xFFCFD6E0),
                    surfaceTint = Color.Transparent
                )
            }
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
