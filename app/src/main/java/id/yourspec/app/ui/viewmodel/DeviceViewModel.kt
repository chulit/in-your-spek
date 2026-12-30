package id.yourspec.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.yourspec.app.data.model.AppItem
import id.yourspec.app.data.model.AppUsageEntry
import id.yourspec.app.data.model.BatteryInfo
import id.yourspec.app.data.model.BatteryMonitorSummary
import id.yourspec.app.data.datasource.BenchmarkHistoryDb
import id.yourspec.app.data.datasource.SuiteBenchmarkEngine
import id.yourspec.app.data.model.BenchmarkHistoryEntry
import id.yourspec.app.data.model.BenchmarkMode
import id.yourspec.app.data.model.BenchmarkResult
import id.yourspec.app.data.model.BenchmarkStage
import id.yourspec.app.data.model.SuiteLiveState
import id.yourspec.app.data.model.SuiteRunResult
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
import id.yourspec.app.data.repository.DeviceRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DeviceViewModel(private val repository: DeviceRepository) : ViewModel() {

    val dashboard: StateFlow<DashboardSnapshot?> = repository.observeDashboard()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val battery: StateFlow<BatteryInfo?> = repository.observeBattery()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val network: StateFlow<NetworkInfo?> = repository.observeNetwork()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _hardware = MutableStateFlow<HardwareInfo?>(null)
    val hardware: StateFlow<HardwareInfo?> = _hardware.asStateFlow()

    private val _hardwareDetails = MutableStateFlow<HardwareExtendedDetails?>(null)
    val hardwareDetails: StateFlow<HardwareExtendedDetails?> = _hardwareDetails.asStateFlow()

    private val _system = MutableStateFlow<SystemInfo?>(null)
    val system: StateFlow<SystemInfo?> = _system.asStateFlow()

    private val _cameras = MutableStateFlow<List<CameraDeviceInfo>>(emptyList())
    val cameras: StateFlow<List<CameraDeviceInfo>> = _cameras.asStateFlow()

    private val _sensors = MutableStateFlow<List<SensorItem>>(emptyList())
    val sensors: StateFlow<List<SensorItem>> = _sensors.asStateFlow()

    private val _sensorHistory = MutableStateFlow<List<SensorLiveReading>>(emptyList())
    val sensorHistory: StateFlow<List<SensorLiveReading>> = _sensorHistory.asStateFlow()

    private val _selectedSensorType = MutableStateFlow<Int?>(null)
    val selectedSensorType: StateFlow<Int?> = _selectedSensorType.asStateFlow()

    private val _apps = MutableStateFlow<List<AppItem>>(emptyList())
    val apps: StateFlow<List<AppItem>> = _apps.asStateFlow()

    private val _appsLoading = MutableStateFlow(false)
    val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

    private val _benchmarkStage = MutableStateFlow(BenchmarkStage.IDLE)
    val benchmarkStage: StateFlow<BenchmarkStage> = _benchmarkStage.asStateFlow()

    private val _benchmarkResult = MutableStateFlow<BenchmarkResult?>(null)
    val benchmarkResult: StateFlow<BenchmarkResult?> = _benchmarkResult.asStateFlow()

    private val _benchmarkError = MutableStateFlow<String?>(null)
    val benchmarkError: StateFlow<String?> = _benchmarkError.asStateFlow()

    private val _suiteLiveState = MutableStateFlow(SuiteLiveState())
    val suiteLiveState: StateFlow<SuiteLiveState> = _suiteLiveState.asStateFlow()

    private val _suiteResult = MutableStateFlow<SuiteRunResult?>(null)
    val suiteResult: StateFlow<SuiteRunResult?> = _suiteResult.asStateFlow()

    private val _benchmarkHistory = MutableStateFlow<List<BenchmarkHistoryEntry>>(emptyList())
    val benchmarkHistory: StateFlow<List<BenchmarkHistoryEntry>> = _benchmarkHistory.asStateFlow()

    private var sensorJob: Job? = null
    private var benchmarkJob: Job? = null
    private var suiteJob: Job? = null

    init {
        refreshStaticInfo()
    }

    fun loadBenchmarkHistory(context: android.content.Context) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                BenchmarkHistoryDb(context.applicationContext).use { db ->
                    db.getRecentRuns()
                }
            }.onSuccess { _benchmarkHistory.value = it }
        }
    }

    fun deleteBenchmarkHistory(context: android.content.Context, id: Long) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                BenchmarkHistoryDb(context.applicationContext).use { db ->
                    db.deleteRun(id)
                    db.getRecentRuns()
                }
            }.onSuccess { _benchmarkHistory.value = it }
        }
    }

    fun startSuiteBenchmark(
        context: android.content.Context,
        mode: BenchmarkMode = BenchmarkMode.QUICK
    ) {
        if (suiteJob?.isActive == true) return
        val appCtx = context.applicationContext
        val suiteEngine = SuiteBenchmarkEngine(appCtx)
        _suiteResult.value = null
        _suiteLiveState.value = SuiteLiveState(
            isRunning = true,
            mode = mode,
            currentSubtestName = "Initializing…"
        )
        suiteJob = viewModelScope.launch {
            try {
                val res = suiteEngine.runFullSuite(mode = mode) { live ->
                    _suiteLiveState.value = live
                }
                _suiteResult.value = res
                _suiteLiveState.value = _suiteLiveState.value.copy(isRunning = false)
                runCatching {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        BenchmarkHistoryDb(appCtx).use { db ->
                            db.saveRun(res)
                            db.getRecentRuns()
                        }
                    }
                }.onSuccess { _benchmarkHistory.value = it }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                _suiteLiveState.value = SuiteLiveState(isRunning = false)
                throw cancelled
            } catch (err: Throwable) {
                _suiteLiveState.value = SuiteLiveState(
                    isRunning = false,
                    error = err.message ?: "Benchmark failed"
                )
            }
        }
    }

    fun cancelSuiteBenchmark() {
        suiteJob?.cancel()
        suiteJob = null
        _suiteLiveState.value = SuiteLiveState(isRunning = false)
    }

    fun refreshStaticInfo() {
        viewModelScope.launch {
            runCatching { repository.getHardwareInfo() }.onSuccess { _hardware.value = it }
            runCatching { repository.getHardwareExtendedDetails() }.onSuccess { _hardwareDetails.value = it }
            runCatching { repository.getSystemInfo() }.onSuccess { _system.value = it }
            runCatching { repository.getCameras() }.onSuccess { _cameras.value = it }
            runCatching { repository.getSensors() }.onSuccess { list ->
                _sensors.value = list
                if (_selectedSensorType.value == null && list.isNotEmpty()) {
                    selectSensor(list.first().type)
                }
            }
        }
    }

    fun loadAppsIfNeeded() {
        if (_apps.value.isNotEmpty() || _appsLoading.value) return
        viewModelScope.launch {
            _appsLoading.value = true
            _apps.value = repository.getInstalledApps()
            _appsLoading.value = false
        }
    }

    fun selectSensor(sensorType: Int) {
        if (_selectedSensorType.value == sensorType && sensorJob?.isActive == true) return
        _selectedSensorType.value = sensorType
        _sensorHistory.value = emptyList()
        sensorJob?.cancel()
        sensorJob = viewModelScope.launch {
            repository.observeSensor(sensorType).collect { reading ->
                val updated = (_sensorHistory.value + reading).takeLast(40)
                _sensorHistory.value = updated
            }
        }
    }

    fun startBenchmark() {
        if (benchmarkJob?.isActive == true) return
        _benchmarkError.value = null
        benchmarkJob = viewModelScope.launch {
            runCatching {
                repository.runBenchmarks { stage ->
                    _benchmarkStage.value = stage
                }
            }.onSuccess { result ->
                _benchmarkResult.value = result
            }.onFailure { err ->
                _benchmarkStage.value = BenchmarkStage.ERROR
                _benchmarkError.value = err.message ?: "Benchmark failed"
            }
        }
    }

    fun runSingleBenchmark(stage: BenchmarkStage) {
        if (benchmarkJob?.isActive == true) return
        _benchmarkError.value = null
        benchmarkJob = viewModelScope.launch {
            val start = System.nanoTime()
            _benchmarkStage.value = stage
            val prev = _benchmarkResult.value ?: BenchmarkResult(0, 0, 0, 0f, 0f, 0L)
            runCatching {
                when (stage) {
                    BenchmarkStage.CPU_SINGLE -> prev.copy(
                        cpuSingleScore = repository.runCpuSingleBenchmark(),
                        totalDurationMs = (System.nanoTime() - start) / 1_000_000L
                    )
                    BenchmarkStage.CPU_MULTI -> prev.copy(
                        cpuMultiScore = repository.runCpuMultiBenchmark(),
                        totalDurationMs = (System.nanoTime() - start) / 1_000_000L
                    )
                    BenchmarkStage.MEMORY -> prev.copy(
                        memoryScoreMbPerSec = repository.runMemoryBenchmarkOnly(),
                        totalDurationMs = (System.nanoTime() - start) / 1_000_000L
                    )
                    BenchmarkStage.STORAGE -> {
                        val (w, r) = repository.runStorageBenchmarkOnly()
                        prev.copy(
                            storageWriteMbPerSec = w,
                            storageReadMbPerSec = r,
                            totalDurationMs = (System.nanoTime() - start) / 1_000_000L
                        )
                    }
                    BenchmarkStage.GPU -> prev.copy(
                        gpuScore = repository.runGpuBenchmarkOnly(),
                        totalDurationMs = (System.nanoTime() - start) / 1_000_000L
                    )
                    else -> prev
                }
            }.onSuccess { updated ->
                _benchmarkResult.value = updated
                _benchmarkStage.value = BenchmarkStage.DONE
            }.onFailure { err ->
                _benchmarkStage.value = BenchmarkStage.ERROR
                _benchmarkError.value = err.message ?: "Benchmark failed"
            }
        }
    }

    private val _batteryMonitorSummary = MutableStateFlow<BatteryMonitorSummary?>(null)
    val batteryMonitorSummary: StateFlow<BatteryMonitorSummary?> = _batteryMonitorSummary.asStateFlow()

    private val _usbDevices = MutableStateFlow<List<UsbDeviceEntry>>(emptyList())
    val usbDevices: StateFlow<List<UsbDeviceEntry>> = _usbDevices.asStateFlow()

    private val _wifiScans = MutableStateFlow<List<WifiScanEntry>>(emptyList())
    val wifiScans: StateFlow<List<WifiScanEntry>> = _wifiScans.asStateFlow()

    private val _integrityReport = MutableStateFlow<IntegrityReport?>(null)
    val integrityReport: StateFlow<IntegrityReport?> = _integrityReport.asStateFlow()

    private val _bluetoothDevices = MutableStateFlow<List<BluetoothDeviceEntry>>(emptyList())
    val bluetoothDevices: StateFlow<List<BluetoothDeviceEntry>> = _bluetoothDevices.asStateFlow()

    private val _gpsStatus = MutableStateFlow<GpsStatusInfo?>(null)
    val gpsStatus: StateFlow<GpsStatusInfo?> = _gpsStatus.asStateFlow()

    fun refreshToolsData(isScreenOn: Boolean = true) {
        viewModelScope.launch {
            repository.recordBatterySampleNow(isScreenOn)
            _batteryMonitorSummary.value = repository.getBatteryMonitorSummary()
            _usbDevices.value = repository.getUsbDevices()
            _wifiScans.value = repository.getWifiScanResults()
            _integrityReport.value = repository.getIntegrityReport()
            _bluetoothDevices.value = repository.getPairedBluetoothDevices()
            _gpsStatus.value = repository.getGpsStatus()
        }
    }

    fun refreshBluetoothDevices() {
        viewModelScope.launch {
            _bluetoothDevices.value = repository.getPairedBluetoothDevices()
        }
    }

    fun refreshGpsStatus() {
        viewModelScope.launch {
            _gpsStatus.value = repository.getGpsStatus()
        }
    }

    fun refreshWifiScan() {
        viewModelScope.launch {
            _wifiScans.value = repository.getWifiScanResults()
        }
    }

    fun clearBatteryHistory() {
        viewModelScope.launch {
            repository.clearBatteryHistory()
            _batteryMonitorSummary.value = repository.getBatteryMonitorSummary()
        }
    }

    private val _lanHosts = MutableStateFlow<List<LanHost>>(emptyList())
    val lanHosts: StateFlow<List<LanHost>> = _lanHosts.asStateFlow()

    private val _lanScanning = MutableStateFlow(false)
    val lanScanning: StateFlow<Boolean> = _lanScanning.asStateFlow()

    private val _usageAccessGranted = MutableStateFlow(false)
    val usageAccessGranted: StateFlow<Boolean> = _usageAccessGranted.asStateFlow()

    private val _usageStats = MutableStateFlow<List<AppUsageEntry>>(emptyList())
    val usageStats: StateFlow<List<AppUsageEntry>> = _usageStats.asStateFlow()

    private val _taskSnapshot = MutableStateFlow<ProcessMemorySnapshot?>(null)
    val taskSnapshot: StateFlow<ProcessMemorySnapshot?> = _taskSnapshot.asStateFlow()

    private val _shizukuStatus = MutableStateFlow<ShizukuStatus?>(null)
    val shizukuStatus: StateFlow<ShizukuStatus?> = _shizukuStatus.asStateFlow()

    fun refreshStage5Tools() {
        viewModelScope.launch {
            val granted = repository.hasUsageAccess()
            _usageAccessGranted.value = granted
            if (granted) {
                _usageStats.value = repository.getTopUsageLast24h()
            }
            _taskSnapshot.value = repository.getTaskManagerSnapshot()
            _shizukuStatus.value = repository.getShizukuStatus()
        }
    }

    fun scanLanSubnet() {
        if (_lanScanning.value) return
        viewModelScope.launch {
            _lanScanning.value = true
            _lanHosts.value = repository.scanLanHosts()
            _lanScanning.value = false
        }
    }

    class Factory(private val repository: DeviceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DeviceViewModel(repository) as T
        }
    }
}
