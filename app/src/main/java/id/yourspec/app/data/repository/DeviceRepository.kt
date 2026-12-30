package id.yourspec.app.data.repository

import android.content.Context
import android.os.Build
import id.yourspec.app.data.datasource.AppsDataSource
import id.yourspec.app.data.datasource.BatteryDataSource
import id.yourspec.app.data.datasource.BatteryHistoryDb
import id.yourspec.app.data.datasource.BenchmarkEngine
import id.yourspec.app.data.datasource.CameraDataSource
import id.yourspec.app.data.datasource.CpuAndSystemDataSource
import id.yourspec.app.data.datasource.HardwareDetailsDataSource
import id.yourspec.app.data.datasource.NetworkDataSource
import id.yourspec.app.data.datasource.NetworkMapperDataSource
import id.yourspec.app.data.datasource.SensorDataSource
import id.yourspec.app.data.datasource.ShizukuHelper
import id.yourspec.app.data.datasource.TaskManagerDataSource
import id.yourspec.app.data.datasource.ToolsDataSource
import id.yourspec.app.data.datasource.UsageStatsDataSource
import id.yourspec.app.data.model.AppItem
import id.yourspec.app.data.model.AppUsageEntry
import id.yourspec.app.data.model.BatteryInfo
import id.yourspec.app.data.model.BatteryMonitorSummary
import id.yourspec.app.data.model.BenchmarkResult
import id.yourspec.app.data.model.BenchmarkStage
import id.yourspec.app.data.model.BluetoothDeviceEntry
import id.yourspec.app.data.model.CameraDeviceInfo
import id.yourspec.app.data.model.DashboardSnapshot
import id.yourspec.app.data.model.GpsStatusInfo
import id.yourspec.app.data.model.HardwareExtendedDetails
import id.yourspec.app.data.model.HardwareInfo
import id.yourspec.app.data.model.IntegrityReport
import id.yourspec.app.data.model.LanHost
import id.yourspec.app.data.model.NetworkInfo
import id.yourspec.app.data.model.ProcessMemorySnapshot
import id.yourspec.app.data.model.SensorItem
import id.yourspec.app.data.model.SensorLiveReading
import id.yourspec.app.data.model.ShizukuStatus
import id.yourspec.app.data.model.SystemInfo
import id.yourspec.app.data.model.UsbDeviceEntry
import id.yourspec.app.data.model.WifiScanEntry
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
    private val hardwareDetails = HardwareDetailsDataSource(appContext, cpuAndSystem)
    private val battery = BatteryDataSource(appContext)
    private val network = NetworkDataSource(appContext)
    private val camera = CameraDataSource(appContext)
    private val sensors = SensorDataSource(appContext)
    private val apps = AppsDataSource(appContext)
    private val benchmarkEngine = BenchmarkEngine(appContext)
    private val batteryDb = BatteryHistoryDb(appContext)
    private val tools = ToolsDataSource(appContext, cpuAndSystem)
    private val networkMapper = NetworkMapperDataSource(appContext)
    private val usageStats = UsageStatsDataSource(appContext)
    private val taskManager = TaskManagerDataSource(appContext)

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

    suspend fun getHardwareExtendedDetails(): HardwareExtendedDetails = withContext(Dispatchers.IO) {
        hardwareDetails.loadDetails()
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

    suspend fun runCpuSingleBenchmark(): Int = benchmarkEngine.runCpuSingleOnly()

    suspend fun runCpuMultiBenchmark(): Int = benchmarkEngine.runCpuMultiOnly()

    suspend fun runMemoryBenchmarkOnly(): Int = benchmarkEngine.runMemoryOnly()

    suspend fun runStorageBenchmarkOnly(): Pair<Float, Float> = benchmarkEngine.runStorageOnly()

    suspend fun recordBatterySampleNow(isScreenOn: Boolean) = withContext(Dispatchers.IO) {
        val bat = battery.readBatteryInfo()
        batteryDb.recordSample(
            level = bat.level,
            tempC = bat.temperatureC,
            isCharging = bat.status == "Charging" || bat.status == "Full",
            isScreenOn = isScreenOn,
            currentMa = bat.currentMa?.toInt() ?: 0,
            voltageMv = bat.voltageMv,
            powerWatts = bat.powerWatts ?: 0f
        )
    }

    suspend fun getBatteryMonitorSummary(): BatteryMonitorSummary = withContext(Dispatchers.IO) {
        batteryDb.getSummary()
    }

    suspend fun clearBatteryHistory() = withContext(Dispatchers.IO) {
        batteryDb.clearAll()
    }

    suspend fun getUsbDevices(): List<UsbDeviceEntry> = withContext(Dispatchers.IO) {
        tools.listUsbDevices()
    }

    suspend fun getWifiScanResults(): List<WifiScanEntry> = withContext(Dispatchers.IO) {
        tools.readWifiScanResults()
    }

    suspend fun getIntegrityReport(): IntegrityReport = withContext(Dispatchers.IO) {
        tools.getIntegrityReport()
    }

    suspend fun getPairedBluetoothDevices(): List<BluetoothDeviceEntry> = withContext(Dispatchers.IO) {
        tools.listPairedBluetoothDevices()
    }

    suspend fun getGpsStatus(): GpsStatusInfo = withContext(Dispatchers.IO) {
        tools.readGpsStatus()
    }

    suspend fun runGpuBenchmarkOnly(): Int = benchmarkEngine.runGpuOnly()

    suspend fun scanLanHosts(): List<LanHost> = networkMapper.scanLocalSubnet()

    fun hasUsageAccess(): Boolean = usageStats.hasUsageAccess()

    suspend fun getTopUsageLast24h(): List<AppUsageEntry> = withContext(Dispatchers.IO) {
        usageStats.readTopAppsLast24h()
    }

    suspend fun getTaskManagerSnapshot(): ProcessMemorySnapshot = withContext(Dispatchers.IO) {
        taskManager.readSnapshot()
    }

    suspend fun getShizukuStatus(): ShizukuStatus = withContext(Dispatchers.IO) {
        ShizukuHelper.checkStatus(appContext)
    }
}
