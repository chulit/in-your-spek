package id.yourspec.app

import android.app.Application
import id.yourspec.app.data.repository.DeviceRepository
import id.yourspec.app.data.util.ThemePreferences

class YourSpecApp : Application() {
    lateinit var repository: DeviceRepository
        private set

    lateinit var themePreferences: ThemePreferences
        private set

    override fun onCreate() {
        super.onCreate()
        repository = DeviceRepository(this)
        themePreferences = ThemePreferences(this)
    }
}
