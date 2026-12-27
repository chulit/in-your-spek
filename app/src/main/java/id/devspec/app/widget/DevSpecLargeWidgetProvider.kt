package id.devspec.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import id.devspec.app.R
import id.devspec.app.data.util.DeviceFormatters
import java.util.Locale

/**
 * 4x2 Pro Dashboard widget: Device/SoC header, 3 metric columns (Battery, RAM, Storage),
 * CPU peak clock, and uptime / deep sleep footer.
 */
class DevSpecLargeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snap = WidgetDataUpdater.captureSnapshot(context)
        val batSub = String.format(Locale.US, "%.1f°C • %s", snap.batteryTempC, snap.batteryPowerStr)
        val ramSub = "${DeviceFormatters.formatBytes(snap.ramUsedBytes)}/${DeviceFormatters.formatBytes(snap.ramTotalBytes)}"
        val stoSub = "${DeviceFormatters.formatBytes(snap.storageUsedBytes)}/${DeviceFormatters.formatBytes(snap.storageTotalBytes)}"
        val uptimeFooter = String.format(Locale.US, "UP %s • SLEEP %.0f%%", snap.uptimeStr, snap.deepSleepPercent)

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_large).apply {
                setTextViewText(R.id.w_lg_title, "DEVSPEC • ${snap.deviceModel}")
                setTextViewText(R.id.w_lg_subtitle, "${snap.socShortName} • ${snap.androidLabel}")

                setTextViewText(R.id.w_lg_bat, "${snap.batteryLevel}%")
                setProgressBar(R.id.w_lg_bat_bar, 100, snap.batteryLevel, false)
                setTextViewText(R.id.w_lg_bat_sub, batSub)

                setTextViewText(R.id.w_lg_ram, "${snap.ramPercent}%")
                setProgressBar(R.id.w_lg_ram_bar, 100, snap.ramPercent, false)
                setTextViewText(R.id.w_lg_ram_sub, ramSub)

                setTextViewText(R.id.w_lg_sto, "${snap.storagePercent}%")
                setProgressBar(R.id.w_lg_sto_bar, 100, snap.storagePercent, false)
                setTextViewText(R.id.w_lg_sto_sub, stoSub)

                setTextViewText(R.id.w_lg_cpu, "CPU PEAK: ${snap.cpuPeakStr}")
                setTextViewText(R.id.w_lg_uptime, uptimeFooter)
            }
            WidgetDataUpdater.applyClickHandlers(
                views = views,
                context = context,
                rootId = R.id.widget_large_root,
                refreshId = R.id.w_lg_refresh,
                providerClass = DevSpecLargeWidgetProvider::class.java,
                appWidgetIds = appWidgetIds
            )
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
