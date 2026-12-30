package id.yourspec.app.data.datasource

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import id.yourspec.app.data.model.BatteryInfo
import id.yourspec.app.data.util.DeviceFormatters

class BatteryDataSource(private val context: Context) {

    fun readBatteryInfo(): BatteryInfo {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

        val rawLevel = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val rawScale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val level = if (rawLevel >= 0 && rawScale > 0) {
            (rawLevel * 100f / rawScale).toInt().coerceIn(0, 100)
        } else {
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        }

        val statusCode = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val healthCode = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val pluggedCode = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() } ?: "Unknown"
        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0

        val rawCurrent = runCatching {
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        }.getOrNull()
        val currentMa = DeviceFormatters.normalizeCurrentToMa(rawCurrent)
        val powerWatts = DeviceFormatters.computePowerWatts(voltageMv, currentMa)

        val chargeCounterUah = runCatching {
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        }.getOrNull()?.takeIf { it > 0 }
        val chargeCounterMah = chargeCounterUah?.let { it / 1000f }

        val cycleCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            intent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)?.takeIf { it >= 0 }
        } else {
            null
        }

        val capacityEstimateMah = readDesignCapacityMah()

        return BatteryInfo(
            level = level,
            status = mapStatus(statusCode),
            health = mapHealth(healthCode),
            plugged = mapPlugged(pluggedCode),
            technology = tech,
            temperatureC = tempTenths / 10f,
            voltageMv = voltageMv,
            currentMa = currentMa,
            powerWatts = powerWatts,
            chargeCounterMah = chargeCounterMah,
            cycleCount = cycleCount,
            capacityEstimateMah = capacityEstimateMah
        )
    }

    @SuppressLint("PrivateApi")
    private fun readDesignCapacityMah(): Int? = runCatching {
        val powerProfileClass = Class.forName("com.android.internal.os.PowerProfile")
        val instance = powerProfileClass.getConstructor(Context::class.java).newInstance(context)
        val method = powerProfileClass.getMethod("getBatteryCapacity")
        val value = method.invoke(instance) as? Double
        value?.toInt()?.takeIf { it > 0 }
    }.getOrNull()

    private fun mapStatus(code: Int): String = when (code) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
        BatteryManager.BATTERY_STATUS_FULL -> "Full"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
        else -> "Unknown"
    }

    private fun mapHealth(code: Int): String = when (code) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
        BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
        BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
        else -> "Unknown"
    }

    private fun mapPlugged(code: Int): String = when (code) {
        BatteryManager.BATTERY_PLUGGED_AC -> "AC Adapter"
        BatteryManager.BATTERY_PLUGGED_USB -> "USB"
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
        else -> "Unplugged"
    }
}
