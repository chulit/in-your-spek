package id.yourspec.app.data.model

data class BluetoothDeviceEntry(
    val name: String,
    val address: String,
    val deviceType: String
)

data class GpsStatusInfo(
    val gpsEnabled: Boolean,
    val networkEnabled: Boolean,
    val latitude: Double?,
    val longitude: Double?,
    val altitudeMeters: Double?,
    val accuracyMeters: Float?,
    val provider: String?
)
