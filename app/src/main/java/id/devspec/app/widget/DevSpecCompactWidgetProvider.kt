package id.devspec.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import id.devspec.app.R
import java.util.Locale

/**
 * 2x1 Compact Pill widget: Battery %, temperature badge, and RAM usage bar.
 */
class DevSpecCompactWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snap = WidgetDataUpdater.captureSnapshot(context)
        val tempText = String.format(Locale.US, "%.0f°C", snap.batteryTempC)

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_compact).apply {
                setTextViewText(R.id.w_compact_bat, "${snap.batteryLevel}%")
                setTextViewText(R.id.w_compact_temp, tempText)
                setProgressBar(R.id.w_compact_ram_bar, 100, snap.ramPercent, false)
                setTextViewText(R.id.w_compact_ram_label, "RAM ${snap.ramPercent}%")
            }
            WidgetDataUpdater.applyClickHandlers(
                views = views,
                context = context,
                rootId = R.id.widget_compact_root,
                refreshId = null,
                providerClass = DevSpecCompactWidgetProvider::class.java,
                appWidgetIds = appWidgetIds
            )
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
