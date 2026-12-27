package id.devspec.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
import id.devspec.app.data.repository.DeviceRepository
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

    private var sensorJob: Job? = null
    private var benchmarkJob: Job? = null

    init {
        refreshStaticInfo()
    }

    fun refreshStaticInfo() {
        viewModelScope.launch {
            _hardware.value = repository.getHardwareInfo()
            _system.value = repository.getSystemInfo()
            _cameras.value = repository.getCameras()
            val list = repository.getSensors()
            _sensors.value = list
            if (_selectedSensorType.value == null && list.isNotEmpty()) {
                selectSensor(list.first().type)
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

    class Factory(private val repository: DeviceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DeviceViewModel(repository) as T
        }
    }
}
