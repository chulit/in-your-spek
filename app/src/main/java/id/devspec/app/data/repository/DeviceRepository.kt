package id.devspec.app.data.repository

import android.content.Context
import android.os.Build
import id.devspec.app.data.datasource.AppsDataSource
import id.devspec.app.data.datasource.BatteryDataSource
import id.devspec.app.data.datasource.BenchmarkEngine
import id.devspec.app.data.datasource.CameraDataSource
import id.devspec.app.data.datasource.CpuAndSystemDataSource
import id.devspec.app.data.datasource.NetworkDataSource
import id.devspec.app.data.datasource.SensorDataSource
import id.devspec.app.data.model.AppItem
import id.devspec.app.data.model.BatteryInfo
import id.devspec.app.data.model.BenchmarkResult
import id.devspec.app.data.model.BenchmarkStage
import id.devspec.app.data.model.CameraDeviceInfo
import id.devspec.app.data.model.DashboardSnapshot
import id.devspec.app.data.model.HardwareInfo
import id.devspec.app.data.model.NetworkInfo
import id.devspec.app.data.model.SensorItem
import id.devspec.app.data.model.SensorLiveReading
import id.devspec.app.data.model.SystemInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

class DeviceRepository(context: Context) {

    private val appContext = context.applicationContext
    private val cpuAndSystem = CpuAndSystemDataSource(appContext)
    private val battery = BatteryDataSource(appContext)
    private val network = NetworkDataSource(appContext)
    private val camera = CameraDataSource(appContext)
    private val sensors = SensorDataSource(appContext)
    private val apps = AppsDataSource(appContext)
    private val benchmarkEngine = BenchmarkEngine(appContext)

    fun observeDashboard(intervalMs: Long = 1500L): Flow<DashboardSnapshot> = flow {
        while (currentCoroutineContext().isActive) {
            val cores = cpuAndSystem.readCpuCores()
            val (ramAvail, ramTotal) = cpuAndSystem.readMemoryInfo()
            val (storageAvail, storageTotal) = cpuAndSystem.readStorageInfo()
            val (uptime, deepSleep, deepSleepPct) = cpuAndSystem.readUptimeAndDeepSleep()
            val bat = battery.readBatteryInfo()
            emit(
                DashboardSnapshot(
                    deviceName = "${Build.MANUFACTURER} ${Build.MODEL}",
                    socName = cpuAndSystem.getSocName(),
                    androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                    cpuCores = cores,
                    ramUsedBytes = (ramTotal - ramAvail).coerceAtLeast(0L),
                    ramTotalBytes = ramTotal,
                    storageUsedBytes = (storageTotal - storageAvail).coerceAtLeast(0L),
                    storageTotalBytes = storageTotal,
                    batteryLevel = bat.level,
                    batteryTempC = bat.temperatureC,
                    batteryStatus = bat.status,
                    batteryPowerWatts = bat.powerWatts,
                    uptimeMs = uptime,
                    deepSleepMs = deepSleep,
                    deepSleepPercent = deepSleepPct
                )
            )
            delay(intervalMs)
        }
    }.flowOn(Dispatchers.IO)

    fun observeBattery(intervalMs: Long = 1500L): Flow<BatteryInfo> = flow {
        while (currentCoroutineContext().isActive) {
            emit(battery.readBatteryInfo())
            delay(intervalMs)
        }
    }.flowOn(Dispatchers.IO)

    fun observeNetwork(intervalMs: Long = 2000L): Flow<NetworkInfo> = flow {
        while (currentCoroutineContext().isActive) {
            emit(network.readNetworkInfo())
            delay(intervalMs)
        }
    }.flowOn(Dispatchers.IO)

    suspend fun getHardwareInfo(): HardwareInfo = withContext(Dispatchers.IO) {
        cpuAndSystem.getHardwareInfo()
    }

    suspend fun getSystemInfo(): SystemInfo = withContext(Dispatchers.IO) {
        cpuAndSystem.getSystemInfo()
    }

    suspend fun getCameras(): List<CameraDeviceInfo> = withContext(Dispatchers.IO) {
        camera.readCameras()
    }

    suspend fun getSensors(): List<SensorItem> = withContext(Dispatchers.IO) {
        sensors.listSensors()
    }

    fun observeSensor(sensorType: Int): Flow<SensorLiveReading> = sensors.observeSensor(sensorType)

    suspend fun getInstalledApps(): List<AppItem> = withContext(Dispatchers.IO) {
        apps.listInstalledApps()
    }

    suspend fun runBenchmarks(onStage: (BenchmarkStage) -> Unit): BenchmarkResult =
        benchmarkEngine.runAll(onStage)
}
