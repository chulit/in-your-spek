package id.devspec.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import id.devspec.app.R
import id.devspec.app.data.util.DeviceFormatters
import java.util.Locale

/**
 * 2x2 Square Card widget: Hero battery %, temp, RAM/Storage bars, and device footer.
 */
class DevSpecSquareWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snap = WidgetDataUpdater.captureSnapshot(context)
        val tempText = String.format(Locale.US, "%.1f°C", snap.batteryTempC)
        val ramLabel = "RAM ${DeviceFormatters.formatBytes(snap.ramUsedBytes)} / ${DeviceFormatters.formatBytes(snap.ramTotalBytes)}"
        val stoLabel = "STO ${DeviceFormatters.formatBytes(snap.storageUsedBytes)} / ${DeviceFormatters.formatBytes(snap.storageTotalBytes)}"

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_square).apply {
                setTextViewText(R.id.w_sq_bat, "${snap.batteryLevel}%")
                setTextViewText(R.id.w_sq_temp, tempText)
                setProgressBar(R.id.w_sq_bat_bar, 100, snap.batteryLevel, false)
                setTextViewText(R.id.w_sq_ram_label, ramLabel)
                setProgressBar(R.id.w_sq_ram_bar, 100, snap.ramPercent, false)
                setTextViewText(R.id.w_sq_sto_label, stoLabel)
                setProgressBar(R.id.w_sq_sto_bar, 100, snap.storagePercent, false)
                setTextViewText(R.id.w_sq_footer, "${snap.deviceModel} • ${snap.androidLabel}")
            }
            WidgetDataUpdater.applyClickHandlers(
                views = views,
                context = context,
                rootId = R.id.widget_square_root,
                refreshId = R.id.w_sq_refresh,
                providerClass = DevSpecSquareWidgetProvider::class.java,
                appWidgetIds = appWidgetIds
            )
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
