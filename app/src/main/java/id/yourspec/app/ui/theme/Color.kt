package id.yourspec.app.ui.theme

import androidx.compose.ui.graphics.Color

// Restraint-first neutral & accent palette (Material 3 role tokens)
val BrandPrimaryDark = Color(0xFF93C5FD)      // Calm technical blue
val BrandOnPrimaryDark = Color(0xFF0A2540)
val BrandPrimaryContainerDark = Color(0xFF172D4A)
val BrandOnPrimaryContainerDark = Color(0xFFDCEBFF)

val BrandPrimaryLight = Color(0xFF1E4E8C)
val BrandOnPrimaryLight = Color(0xFFFFFFFF)
val BrandPrimaryContainerLight = Color(0xFFDCE8F8)
val BrandOnPrimaryContainerLight = Color(0xFF0D2847)

// Semantic state colors ONLY (never used as decoration)
val StateGoodDark = Color(0xFF6EE7B7)
val StateGoodLight = Color(0xFF047857)
val StateWarnDark = Color(0xFFFCD34D)
val StateWarnLight = Color(0xFFB45309)
val StateBadDark = Color(0xFFFCA5A5)
val StateBadLight = Color(0xFFB91C1C)

// Legacy aliases kept so non-refactored helpers stay compatible
val YourSpecPrimary = BrandPrimaryDark
val YourSpecSecondary = Color(0xFFA8B5C8)
val YourSpecTertiary = StateGoodDark
val YourSpecWarning = StateWarnDark
val YourSpecError = StateBadDark
