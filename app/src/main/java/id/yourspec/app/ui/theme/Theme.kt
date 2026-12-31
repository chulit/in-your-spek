package id.yourspec.app.ui.theme

import android.os.Build
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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

private data class ThemeKey(
    val darkTheme: Boolean,
    val dynamicColor: Boolean
)

private val themeTween = tween<Color>(durationMillis = 320, easing = FastOutSlowInEasing)

@Composable
fun YourSpecTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkDynamic = remember(context, dynamicColor) {
        if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            dynamicDarkColorScheme(context)
        } else {
            DarkColors
        }
    }
    val lightDynamic = remember(context, dynamicColor) {
        if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            dynamicLightColorScheme(context).copy(
                background = Color(0xFFE4E9F0),
                surface = Color(0xFFFFFFFF),
                surfaceVariant = Color(0xFFDCE2EB),
                outlineVariant = Color(0xFFCFD6E0),
                surfaceTint = Color.Transparent
            )
        } else {
            LightColors
        }
    }

    fun schemeFor(key: ThemeKey): ColorScheme = if (key.darkTheme) darkDynamic else lightDynamic

    // Single synchronized updateTransition so header, content, cards, and bottom bar share one clock
    val transition = updateTransition(
        targetState = ThemeKey(darkTheme = darkTheme, dynamicColor = dynamicColor),
        label = "themeTransition"
    )

    val primary by transition.animateColor({ themeTween }, label = "primary") { schemeFor(it).primary }
    val onPrimary by transition.animateColor({ themeTween }, label = "onPrimary") { schemeFor(it).onPrimary }
    val primaryContainer by transition.animateColor({ themeTween }, label = "primaryContainer") { schemeFor(it).primaryContainer }
    val onPrimaryContainer by transition.animateColor({ themeTween }, label = "onPrimaryContainer") { schemeFor(it).onPrimaryContainer }
    val secondary by transition.animateColor({ themeTween }, label = "secondary") { schemeFor(it).secondary }
    val onSecondary by transition.animateColor({ themeTween }, label = "onSecondary") { schemeFor(it).onSecondary }
    val secondaryContainer by transition.animateColor({ themeTween }, label = "secondaryContainer") { schemeFor(it).secondaryContainer }
    val onSecondaryContainer by transition.animateColor({ themeTween }, label = "onSecondaryContainer") { schemeFor(it).onSecondaryContainer }
    val tertiary by transition.animateColor({ themeTween }, label = "tertiary") { schemeFor(it).tertiary }
    val background by transition.animateColor({ themeTween }, label = "background") { schemeFor(it).background }
    val onBackground by transition.animateColor({ themeTween }, label = "onBackground") { schemeFor(it).onBackground }
    val surface by transition.animateColor({ themeTween }, label = "surface") { schemeFor(it).surface }
    val onSurface by transition.animateColor({ themeTween }, label = "onSurface") { schemeFor(it).onSurface }
    val surfaceVariant by transition.animateColor({ themeTween }, label = "surfaceVariant") { schemeFor(it).surfaceVariant }
    val onSurfaceVariant by transition.animateColor({ themeTween }, label = "onSurfaceVariant") { schemeFor(it).onSurfaceVariant }
    val surfaceContainerLowest by transition.animateColor({ themeTween }, label = "surfaceContainerLowest") { schemeFor(it).surfaceContainerLowest }
    val surfaceContainerLow by transition.animateColor({ themeTween }, label = "surfaceContainerLow") { schemeFor(it).surfaceContainerLow }
    val surfaceContainer by transition.animateColor({ themeTween }, label = "surfaceContainer") { schemeFor(it).surfaceContainer }
    val surfaceContainerHigh by transition.animateColor({ themeTween }, label = "surfaceContainerHigh") { schemeFor(it).surfaceContainerHigh }
    val surfaceContainerHighest by transition.animateColor({ themeTween }, label = "surfaceContainerHighest") { schemeFor(it).surfaceContainerHighest }
    val outline by transition.animateColor({ themeTween }, label = "outline") { schemeFor(it).outline }
    val outlineVariant by transition.animateColor({ themeTween }, label = "outlineVariant") { schemeFor(it).outlineVariant }
    val error by transition.animateColor({ themeTween }, label = "error") { schemeFor(it).error }
    val onError by transition.animateColor({ themeTween }, label = "onError") { schemeFor(it).onError }

    val baseScheme = schemeFor(transition.targetState)
    val animatedScheme = remember(
        baseScheme,
        primary, onPrimary, primaryContainer, onPrimaryContainer,
        secondary, onSecondary, secondaryContainer, onSecondaryContainer,
        tertiary, background, onBackground, surface, onSurface,
        surfaceVariant, onSurfaceVariant,
        surfaceContainerLowest, surfaceContainerLow, surfaceContainer,
        surfaceContainerHigh, surfaceContainerHighest,
        outline, outlineVariant, error, onError
    ) {
        baseScheme.copy(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceContainerLowest = surfaceContainerLowest,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceContainerHighest,
            outline = outline,
            outlineVariant = outlineVariant,
            error = error,
            onError = onError
        )
    }

    MaterialTheme(
        colorScheme = animatedScheme,
        content = content
    )
}
