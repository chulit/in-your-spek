package id.yourspec.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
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
            val themeSettings by app.themePreferences.settings.collectAsStateWithLifecycle()
            YourSpecTheme(
                darkTheme = themeSettings.darkTheme,
                dynamicColor = themeSettings.dynamicColor
            ) {
                val vm: DeviceViewModel = viewModel(factory = DeviceViewModel.Factory(app.repository))
                YourSpecNavHost(viewModel = vm, themePreferences = app.themePreferences)
            }
        }
    }
}
