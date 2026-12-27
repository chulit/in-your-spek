package id.devspec.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import id.devspec.app.R
import java.util.Locale

/**
 * 4x1 Standard Bar widget: Battery readout + dual RAM/Storage progress bars + tap refresh.
 */
class DevSpecWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snap = WidgetDataUpdater.captureSnapshot(context)
        val topText = String.format(
            Locale.US,
            "BAT %d%% • %.1f°C • %s",
            snap.batteryLevel,
            snap.batteryTempC,
            snap.batteryPowerStr
        )

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_devspec).apply {
                setTextViewText(R.id.widget_stats_top, topText)
                setProgressBar(R.id.widget_ram_bar, 100, snap.ramPercent, false)
                setTextViewText(R.id.widget_ram_text, "RAM ${snap.ramPercent}%")
                setProgressBar(R.id.widget_sto_bar, 100, snap.storagePercent, false)
                setTextViewText(R.id.widget_sto_text, "STO ${snap.storagePercent}%")
            }
            WidgetDataUpdater.applyClickHandlers(
                views = views,
                context = context,
                rootId = R.id.widget_root,
                refreshId = R.id.widget_refresh_btn,
                providerClass = DevSpecWidgetProvider::class.java,
                appWidgetIds = appWidgetIds
            )
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
