package id.devspec.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import id.devspec.app.MainActivity
import id.devspec.app.data.datasource.BatteryDataSource
import id.devspec.app.data.datasource.CpuAndSystemDataSource
import id.devspec.app.data.util.DeviceFormatters
import id.devspec.app.data.util.SocDatabase
import java.util.Locale

data class WidgetSnapshot(
    val deviceModel: String,
    val socShortName: String,
    val androidLabel: String,
    val batteryLevel: Int,
    val batteryTempC: Float,
    val batteryStatus: String,
    val batteryPowerStr: String,
    val ramUsedBytes: Long,
    val ramTotalBytes: Long,
    val ramPercent: Int,
    val storageUsedBytes: Long,
    val storageTotalBytes: Long,
    val storagePercent: Int,
    val cpuPeakStr: String,
    val uptimeStr: String,
    val deepSleepPercent: Float
)

object WidgetDataUpdater {

    const val ACTION_REFRESH_WIDGET = "id.devspec.app.ACTION_REFRESH_WIDGET"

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

        val resolvedModel = id.devspec.app.data.util.DeviceNameResolver.resolveMarketName(context)
        return WidgetSnapshot(
            deviceModel = resolvedModel,
            socShortName = socName,
            androidLabel = "Android ${Build.VERSION.RELEASE}",
            batteryLevel = bat.level,
            batteryTempC = bat.temperatureC,
            batteryStatus = bat.status,
            batteryPowerStr = powerStr,
            ramUsedBytes = ramUsed,
            ramTotalBytes = ramTotal,
            ramPercent = ramPct,
            storageUsedBytes = stoUsed,
            storageTotalBytes = stoTotal,
            storagePercent = stoPct,
            cpuPeakStr = if (peakMhz != null) DeviceFormatters.formatMhz(peakMhz) else "N/A",
            uptimeStr = DeviceFormatters.formatDuration(uptimeMs),
            deepSleepPercent = deepSleepPct
        )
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
