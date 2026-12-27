package id.devspec.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.devspec.app.ui.navigation.DevSpecNavHost
import id.devspec.app.ui.theme.DevSpecTheme
import id.devspec.app.ui.viewmodel.DeviceViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as DevSpecApp
        setContent {
            val themeSettings by app.themePreferences.settings.collectAsStateWithLifecycle()
            DevSpecTheme(
                darkTheme = themeSettings.darkTheme,
                dynamicColor = themeSettings.dynamicColor
            ) {
                val vm: DeviceViewModel = viewModel(factory = DeviceViewModel.Factory(app.repository))
                DevSpecNavHost(viewModel = vm, themePreferences = app.themePreferences)
            }
        }
    }
}
