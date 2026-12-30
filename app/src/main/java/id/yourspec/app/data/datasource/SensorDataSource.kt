package id.yourspec.app.data.datasource

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import id.yourspec.app.data.model.SensorItem
import id.yourspec.app.data.model.SensorLiveReading
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class SensorDataSource(context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun listSensors(): List<SensorItem> {
        return sensorManager.getSensorList(Sensor.TYPE_ALL)
            .map { sensor ->
                val reportingMode = when (sensor.reportingMode) {
                    Sensor.REPORTING_MODE_CONTINUOUS -> "Continuous"
                    Sensor.REPORTING_MODE_ON_CHANGE -> "On-change"
                    Sensor.REPORTING_MODE_ONE_SHOT -> "One-shot"
                    Sensor.REPORTING_MODE_SPECIAL_TRIGGER -> "Special trigger"
                    else -> "Unknown"
                }
                SensorItem(
                    name = sensor.name,
                    vendor = sensor.vendor,
                    type = sensor.type,
                    typeName = mapTypeName(sensor.type, sensor.name),
                    powerMa = sensor.power,
                    resolution = sensor.resolution,
                    maxRange = sensor.maximumRange,
                    isWakeUp = sensor.isWakeUpSensor,
                    minDelayUs = sensor.minDelay,
                    version = sensor.version,
                    reportingMode = reportingMode
                )
            }
            .sortedBy { it.typeName }
    }

    fun observeSensor(sensorType: Int): Flow<SensorLiveReading> = callbackFlow {
        val sensor = sensorManager.getDefaultSensor(sensorType)
            ?: sensorManager.getSensorList(sensorType).firstOrNull()
        if (sensor == null) {
            close()
            return@callbackFlow
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                trySend(
                    SensorLiveReading(
                        sensorName = sensor.name,
                        type = sensor.type,
                        values = event.values.toList(),
                        timestampMs = System.currentTimeMillis()
                    )
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }

    @Suppress("DEPRECATION")
    private fun mapTypeName(type: Int, fallbackName: String): String = when (type) {
        Sensor.TYPE_ACCELEROMETER -> "Accelerometer"
        Sensor.TYPE_GYROSCOPE -> "Gyroscope"
        Sensor.TYPE_MAGNETIC_FIELD -> "Magnetic field"
        Sensor.TYPE_ORIENTATION -> "Orientation"
        Sensor.TYPE_LIGHT -> "Light"
        Sensor.TYPE_PROXIMITY -> "Proximity"
        Sensor.TYPE_PRESSURE -> "Barometer"
        Sensor.TYPE_GRAVITY -> "Gravity"
        Sensor.TYPE_LINEAR_ACCELERATION -> "Linear acceleration"
        Sensor.TYPE_ROTATION_VECTOR -> "Rotation vector"
        Sensor.TYPE_GAME_ROTATION_VECTOR -> "Game rotation vector"
        Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> "Geomagnetic rotation vector"
        Sensor.TYPE_STEP_COUNTER -> "Step counter"
        Sensor.TYPE_STEP_DETECTOR -> "Step detector"
        Sensor.TYPE_AMBIENT_TEMPERATURE -> "Ambient temperature"
        Sensor.TYPE_RELATIVE_HUMIDITY -> "Humidity"
        Sensor.TYPE_SIGNIFICANT_MOTION -> "Significant motion"
        Sensor.TYPE_HEART_RATE -> "Heart rate"
        Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> "Magnetic field (uncalibrated)"
        Sensor.TYPE_GYROSCOPE_UNCALIBRATED -> "Gyroscope (uncalibrated)"
        Sensor.TYPE_ACCELEROMETER_UNCALIBRATED -> "Accelerometer (uncalibrated)"
        27 -> "Device orientation"
        Sensor.TYPE_POSE_6DOF -> "Pose 6DOF"
        Sensor.TYPE_STATIONARY_DETECT -> "Stationary detect"
        Sensor.TYPE_MOTION_DETECT -> "Motion detect"
        else -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && type == Sensor.TYPE_HEAD_TRACKER) {
                "Head tracker"
            } else {
                fallbackName.ifBlank { "Sensor ($type)" }
            }
        }
    }
}
