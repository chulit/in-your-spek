package id.yourspec.app.data.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ThemeSettings(
    val darkTheme: Boolean = true,
    val dynamicColor: Boolean = false
)

class ThemePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(
        ThemeSettings(
            darkTheme = prefs.getBoolean(KEY_DARK_THEME, true),
            dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, false)
        )
    )
    val settings: StateFlow<ThemeSettings> = _settings.asStateFlow()

    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
        _settings.value = _settings.value.copy(darkTheme = enabled)
    }

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
        _settings.value = _settings.value.copy(dynamicColor = enabled)
    }

    companion object {
        private const val PREFS_NAME = "yourspec_theme_prefs"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
    }
}
