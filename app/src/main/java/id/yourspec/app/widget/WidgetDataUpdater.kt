package id.yourspec.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import id.yourspec.app.MainActivity
import id.yourspec.app.R
import id.yourspec.app.data.datasource.BatteryDataSource
import id.yourspec.app.data.datasource.CpuAndSystemDataSource
import id.yourspec.app.data.util.BrandInfo
import id.yourspec.app.data.util.DeviceBrandStyle
import id.yourspec.app.data.util.DeviceFormatters
import id.yourspec.app.data.util.DeviceNameResolver
import id.yourspec.app.data.util.SocDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class WidgetSnapshot(
    val deviceModel: String,
    val socShortName: String,
    val androidLabel: String,
    val brandStyle: DeviceBrandStyle,
    val batteryLevel: Int,
    val batteryTempC: Float,
    val batteryStatus: String,
    val isCharging: Boolean,
    val batteryPowerStr: String,
    val ramUsedBytes: Long,
    val ramAvailBytes: Long,
    val ramTotalBytes: Long,
    val ramPercent: Int,
    val storageUsedBytes: Long,
    val storageAvailBytes: Long,
    val storageTotalBytes: Long,
    val storagePercent: Int,
    val cpuPeakStr: String,
    val networkLabel: String,
    val uptimeStr: String,
    val deepSleepPercent: Float,
    val updatedAtStr: String
)

object WidgetDataUpdater {

    const val ACTION_REFRESH_WIDGET = "id.yourspec.app.ACTION_REFRESH_WIDGET"

    fun captureSnapshot(context: Context): WidgetSnapshot {
        val bat = BatteryDataSource(context).readBatteryInfo()
        val cpuSys = CpuAndSystemDataSource(context)
        val (ramAvail, ramTotal) = cpuSys.readMemoryInfo()
        val (stoAvail, stoTotal) = cpuSys.readStorageInfo()
        val (uptimeMs, _, deepSleepPct) = cpuSys.readUptimeAndDeepSleep()
        val cores = cpuSys.readCpuCores()
        val peakMhz = cores.mapNotNull { it.currentMhz }.maxOrNull()

        val ramUsed = (ramTotal - ramAvail).coerceAtLeast(0L)
        val stoUsed = (stoTotal - stoAvail).coerceAtLeast(0L)
        val ramPct = if (ramTotal > 0L) ((ramUsed * 100L) / ramTotal).toInt().coerceIn(0, 100) else 0
        val stoPct = if (stoTotal > 0L) ((stoUsed * 100L) / stoTotal).toInt().coerceIn(0, 100) else 0

        val rawSoc = cpuSys.getSocName()
        val socSpec = SocDatabase.lookup(rawSoc, Build.BOARD)
        val socName = socSpec?.commercialName ?: rawSoc
        val powerStr = bat.powerWatts?.let { String.format(Locale.US, "%.1fW", it) } ?: bat.status
        val isCharging = bat.status.equals("Charging", ignoreCase = true) ||
            bat.status.equals("Full", ignoreCase = true)

        val resolvedModel = DeviceNameResolver.resolveMarketName(context)
        val brandStyle = BrandInfo.resolve(Build.BRAND, Build.MANUFACTURER, resolvedModel)
        val updatedAt = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

        return WidgetSnapshot(
            deviceModel = resolvedModel,
            socShortName = socName,
            androidLabel = "Android ${Build.VERSION.RELEASE}",
            brandStyle = brandStyle,
            batteryLevel = bat.level,
            batteryTempC = bat.temperatureC,
            batteryStatus = bat.status,
            isCharging = isCharging,
            batteryPowerStr = powerStr,
            ramUsedBytes = ramUsed,
            ramAvailBytes = ramAvail.coerceAtLeast(0L),
            ramTotalBytes = ramTotal,
            ramPercent = ramPct,
            storageUsedBytes = stoUsed,
            storageAvailBytes = stoAvail.coerceAtLeast(0L),
            storageTotalBytes = stoTotal,
            storagePercent = stoPct,
            cpuPeakStr = if (peakMhz != null) DeviceFormatters.formatMhz(peakMhz) else "N/A",
            networkLabel = readActiveNetworkLabel(context),
            uptimeStr = DeviceFormatters.formatDuration(uptimeMs),
            deepSleepPercent = deepSleepPct,
            updatedAtStr = updatedAt
        )
    }

    fun formatCompactGb(bytes: Long): String {
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        return if (gb >= 100.0) {
            String.format(Locale.US, "%.0fG free", gb)
        } else {
            String.format(Locale.US, "%.1fG free", gb)
        }
    }

    fun batteryRingColor(context: Context, snap: WidgetSnapshot): Int {
        return if (snap.batteryLevel <= 20 || snap.batteryTempC >= 41f) {
            ContextCompat.getColor(context, R.color.widget_warn)
        } else {
            ContextCompat.getColor(context, R.color.widget_good)
        }
    }

    fun ramRingColor(context: Context, snap: WidgetSnapshot): Int {
        return if (snap.ramPercent >= 85) {
            ContextCompat.getColor(context, R.color.widget_warn)
        } else {
            ContextCompat.getColor(context, R.color.widget_accent)
        }
    }

    fun storageRingColor(context: Context, snap: WidgetSnapshot): Int {
        return if (snap.storagePercent >= 90) {
            ContextCompat.getColor(context, R.color.widget_warn)
        } else {
            ContextCompat.getColor(context, R.color.widget_accent)
        }
    }

    private fun readActiveNetworkLabel(context: Context): String {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return "Offline"
            val network = cm.activeNetwork ?: return "Offline"
            val caps = cm.getNetworkCapabilities(network) ?: return "Offline"
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                else -> "Online"
            }
        }.getOrDefault("Offline")
    }

    fun openAppPendingIntent(context: Context): PendingIntent {
        return PendingIntent.getActivity(
            context,
            10,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun refreshPendingIntent(context: Context, providerClass: Class<*>, appWidgetIds: IntArray): PendingIntent {
        val intent = Intent(context, providerClass).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
        }
        return PendingIntent.getBroadcast(
            context,
            providerClass.name.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun applyClickHandlers(
        views: RemoteViews,
        context: Context,
        rootId: Int,
        refreshId: Int?,
        providerClass: Class<*>,
        appWidgetIds: IntArray
    ) {
        views.setOnClickPendingIntent(rootId, openAppPendingIntent(context))
        if (refreshId != null) {
            views.setOnClickPendingIntent(
                refreshId,
                refreshPendingIntent(context, providerClass, appWidgetIds)
            )
        }
    }
}
