package id.devspec.app

import android.app.Application
import id.devspec.app.data.repository.DeviceRepository
import id.devspec.app.data.util.ThemePreferences

class DevSpecApp : Application() {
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
