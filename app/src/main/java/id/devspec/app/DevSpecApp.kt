package id.devspec.app

import android.app.Application
import id.devspec.app.data.repository.DeviceRepository

class DevSpecApp : Application() {
    lateinit var repository: DeviceRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = DeviceRepository(this)
    }
}
