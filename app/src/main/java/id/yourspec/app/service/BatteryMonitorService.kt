package id.yourspec.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import id.yourspec.app.MainActivity
import id.yourspec.app.R
import id.yourspec.app.data.datasource.BatteryDataSource
import id.yourspec.app.data.datasource.BatteryHistoryDb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Lightweight background foreground service that continuously logs battery samples
 * (level, temp, current, voltage, power, charging, screen-on state) and fires
 * the Charge Alarm notification when the user's target percentage is reached.
 */
class BatteryMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loopJob: Job? = null
    private lateinit var batteryDataSource: BatteryDataSource
    private lateinit var batteryDb: BatteryHistoryDb
    private var alarmFiredForCurrentCharge = false

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_POWER_DISCONNECTED -> {
                    alarmFiredForCurrentCharge = false
                    scope.launch { sampleOnce() }
                }
                Intent.ACTION_POWER_CONNECTED,
                Intent.ACTION_SCREEN_ON,
                Intent.ACTION_SCREEN_OFF -> {
                    scope.launch { sampleOnce() }
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        batteryDataSource = BatteryDataSource(this)
        batteryDb = BatteryHistoryDb(this)
        createChannels()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        ContextCompat.registerReceiver(
            this,
            stateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            setEnabled(this, false)
            stopSelf()
            return START_NOT_STICKY
        }

        setEnabled(this, true)
        startForeground(ONGOING_NOTIFICATION_ID, buildOngoingNotification("Starting battery monitor…"))
        isRunning = true

        if (loopJob?.isActive != true) {
            loopJob = scope.launch {
                while (isActive) {
                    val isCharging = sampleOnce()
                    val intervalMs = if (isCharging) 60_000L else 180_000L
                    delay(intervalMs)
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        loopJob?.cancel()
        scope.cancel()
        runCatching { unregisterReceiver(stateReceiver) }
        super.onDestroy()
    }

    private fun sampleOnce(): Boolean {
        val bat = batteryDataSource.readBatteryInfo()
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val screenOn = pm?.isInteractive ?: true
        val isCharging = bat.status.equals("Charging", ignoreCase = true) ||
            bat.status.equals("Full", ignoreCase = true)

        batteryDb.recordSample(
            level = bat.level,
            tempC = bat.temperatureC,
            isCharging = isCharging,
            isScreenOn = screenOn,
            currentMa = bat.currentMa?.toInt() ?: 0,
            voltageMv = bat.voltageMv,
            powerWatts = bat.powerWatts ?: 0f
        )

        val powerText = bat.powerWatts?.let { String.format(Locale.US, " · %.1fW", it) }.orEmpty()
        val text = String.format(
            Locale.US,
            "%d%% · %.1f°C%s · %s",
            bat.level,
            bat.temperatureC,
            powerText,
            if (isCharging) "Charging" else "On battery"
        )
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(ONGOING_NOTIFICATION_ID, buildOngoingNotification(text))

        // Real Charge Alarm check
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val alarmEnabled = prefs.getBoolean(KEY_ALARM_ENABLED, false)
        val alarmTarget = prefs.getInt(KEY_ALARM_TARGET, 80)
        if (!isCharging) {
            alarmFiredForCurrentCharge = false
        } else if (alarmEnabled && !alarmFiredForCurrentCharge && bat.level >= alarmTarget) {
            alarmFiredForCurrentCharge = true
            fireChargeAlarm(bat.level, alarmTarget)
        }
        return isCharging
    }

    private fun fireChargeAlarm(level: Int, target: Int) {
        val openIntent = PendingIntent.getActivity(
            this,
            302,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Charge target reached ($level%)")
            .setContentText("Battery reached your $target% limit. Unplug to preserve health.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(ALARM_NOTIFICATION_ID, notification)
    }

    private fun buildOngoingNotification(contentText: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            301,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Your spec Battery Monitor")
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent)
            .build()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ONGOING,
                    "Battery monitor",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Ongoing background battery telemetry logging"
                    setShowBadge(false)
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ALARM,
                    "Charge alarm",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alert when battery reaches your target percentage"
                }
            )
        }
    }

    companion object {
        private const val PREFS_NAME = "yourspec_battery_monitor"
        private const val KEY_MONITOR_ENABLED = "monitor_enabled"
        const val KEY_ALARM_ENABLED = "alarm_enabled"
        const val KEY_ALARM_TARGET = "alarm_target"

        private const val CHANNEL_ONGOING = "yourspec_battery_monitor_ongoing"
        private const val CHANNEL_ALARM = "yourspec_battery_charge_alarm"
        private const val ONGOING_NOTIFICATION_ID = 4101
        private const val ALARM_NOTIFICATION_ID = 4102
        const val ACTION_STOP = "id.yourspec.app.ACTION_STOP_BATTERY_MONITOR"

        @Volatile
        var isRunning: Boolean = false
            private set

        fun isEnabled(context: Context): Boolean {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_MONITOR_ENABLED, false)
        }

        fun setEnabled(context: Context, enabled: Boolean) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_MONITOR_ENABLED, enabled)
                .apply()
        }

        fun getAlarmPrefs(context: Context): Pair<Boolean, Int> {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getBoolean(KEY_ALARM_ENABLED, false) to prefs.getInt(KEY_ALARM_TARGET, 80)
        }

        fun setAlarmPrefs(context: Context, enabled: Boolean, targetPercent: Int) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_ALARM_ENABLED, enabled)
                .putInt(KEY_ALARM_TARGET, targetPercent.coerceIn(50, 100))
                .apply()
        }

        fun isBatteryOptimizationIgnored(context: Context): Boolean {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
            return pm.isIgnoringBatteryOptimizations(context.packageName)
        }

        fun start(context: Context) {
            val intent = Intent(context, BatteryMonitorService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, BatteryMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
