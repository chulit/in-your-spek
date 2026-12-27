package id.devspec.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import id.devspec.app.MainActivity
import id.devspec.app.R
import id.devspec.app.data.datasource.BatteryDataSource
import id.devspec.app.data.datasource.CpuAndSystemDataSource
import id.devspec.app.data.util.DeviceFormatters
import java.util.Locale

class DevSpecWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val battery = BatteryDataSource(context).readBatteryInfo()
        val cpuSystem = CpuAndSystemDataSource(context)
        val (ramAvail, ramTotal) = cpuSystem.readMemoryInfo()
        val (stoAvail, stoTotal) = cpuSystem.readStorageInfo()

        val ramUsed = (ramTotal - ramAvail).coerceAtLeast(0L)
        val stoUsed = (stoTotal - stoAvail).coerceAtLeast(0L)

        val topText = String.format(
            Locale.US,
            "BAT %d%%  %.1f°C  %s",
            battery.level,
            battery.temperatureC,
            battery.status
        )
        val bottomText = "RAM ${DeviceFormatters.formatBytes(ramUsed)}/${DeviceFormatters.formatBytes(ramTotal)} • " +
            "STO ${DeviceFormatters.formatBytes(stoUsed)}/${DeviceFormatters.formatBytes(stoTotal)}"

        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_devspec).apply {
                setTextViewText(R.id.widget_stats_top, topText)
                setTextViewText(R.id.widget_stats_bottom, bottomText)
                setOnClickPendingIntent(R.id.widget_root, openIntent)
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
