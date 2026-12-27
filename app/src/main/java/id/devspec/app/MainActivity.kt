package id.devspec.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import id.devspec.app.ui.navigation.DevSpecNavHost
import id.devspec.app.ui.theme.DevSpecTheme
import id.devspec.app.ui.viewmodel.DeviceViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as DevSpecApp).repository
        setContent {
            DevSpecTheme(darkTheme = true) {
                val vm: DeviceViewModel = viewModel(factory = DeviceViewModel.Factory(repository))
                DevSpecNavHost(viewModel = vm)
            }
        }
    }
}
