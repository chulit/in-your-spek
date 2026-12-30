package id.yourspec.app.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import id.yourspec.app.MainActivity
import id.yourspec.app.data.datasource.BatteryDataSource
import id.yourspec.app.data.datasource.BatteryHistoryDb
import id.yourspec.app.data.datasource.CpuAndSystemDataSource
import id.yourspec.app.data.util.DeviceFormatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class FloatingMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var updateJob: Job? = null
    private var windowManager: WindowManager? = null
    private var overlayView: TextView? = null

    private lateinit var cpuDataSource: CpuAndSystemDataSource
    private lateinit var batteryDataSource: BatteryDataSource
    private lateinit var batteryDb: BatteryHistoryDb

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        cpuDataSource = CpuAndSystemDataSource(this)
        batteryDataSource = BatteryDataSource(this)
        batteryDb = BatteryHistoryDb(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildNotification())
        attachOverlayIfNeeded()
        startUpdating()
        isRunning = true
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        updateJob?.cancel()
        serviceScope.cancel()
        overlayView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        overlayView = null
        super.onDestroy()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachOverlayIfNeeded() {
        if (overlayView != null) return
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 140
        }

        val tv = TextView(this).apply {
            text = "Your spec..."
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setPadding(24, 14, 24, 14)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 18f
                setColor(Color.argb(215, 13, 17, 23))
                setStroke(2, Color.argb(180, 56, 189, 248))
            }
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f

        tv.setOnTouchListener { _: View, event: MotionEvent ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - touchX).toInt()
                    params.y = initialY + (event.rawY - touchY).toInt()
                    runCatching { wm.updateViewLayout(tv, params) }
                    true
                }
                else -> false
            }
        }

        runCatching {
            wm.addView(tv, params)
            overlayView = tv
        }
    }

    private fun startUpdating() {
        updateJob?.cancel()
        var tickCount = 0
        updateJob = serviceScope.launch {
            while (isActive) {
                val displayText = withContext(Dispatchers.IO) {
                    val cores = cpuDataSource.readCpuCores()
                    val peakMhz = cores.mapNotNull { it.currentMhz }.maxOrNull()
                    val (ramAvail, ramTotal) = cpuDataSource.readMemoryInfo()
                    val ramPct = if (ramTotal > 0) ((ramTotal - ramAvail) * 100L / ramTotal) else 0L
                    val bat = batteryDataSource.readBatteryInfo()

                    // Log a battery sample every ~30 seconds
                    if (tickCount % 20 == 0) {
                        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                        batteryDb.recordSample(
                            level = bat.level,
                            tempC = bat.temperatureC,
                            isCharging = bat.status == "Charging" || bat.status == "Full",
                            isScreenOn = pm.isInteractive,
                            currentMa = bat.currentMa?.toInt() ?: 0,
                            voltageMv = bat.voltageMv,
                            powerWatts = bat.powerWatts ?: 0f
                        )
                    }
                    tickCount++

                    val cpuStr = if (peakMhz != null) DeviceFormatters.formatMhz(peakMhz) else "N/A"
                    val powerStr = bat.powerWatts?.let { String.format(Locale.US, " %.1fW", it) } ?: ""
                    String.format(
                        Locale.US,
                        "CPU %s  RAM %d%%\nBAT %d%% %.1f°C%s",
                        cpuStr,
                        ramPct,
                        bat.level,
                        bat.temperatureC,
                        powerStr
                    )
                }
                overlayView?.text = displayText
                delay(1500L)
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Floating Monitor",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live CPU, RAM, and battery floating overlay"
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingMonitorService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle("Your spec Floating Monitor")
            .setContentText("Live hardware overlay is active")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentIntent(openIntent)
            .addAction(
                Notification.Action.Builder(
                    null,
                    "Stop",
                    stopIntent
                ).build()
            )
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "yourspec_floating_monitor"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "id.yourspec.app.ACTION_STOP_MONITOR"

        @Volatile
        var isRunning: Boolean = false
            private set

        fun start(context: Context) {
            val intent = Intent(context, FloatingMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingMonitorService::class.java))
        }
    }
}
