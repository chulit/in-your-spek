package id.devspec.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import id.devspec.app.R
import java.util.Locale

/**
 * 4x1 Standard Bar widget: Battery Instrument Ring, device model & charge status,
 * dual RAM/Storage bars with free space, and tap refresh.
 */
class DevSpecWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snap = WidgetDataUpdater.captureSnapshot(context)
        val trackColor = ContextCompat.getColor(context, R.color.widget_track)
        val inkColor = ContextCompat.getColor(context, R.color.widget_ink)

        val batRing = WidgetRingRenderer.renderArcRing(
            context = context,
            percent = snap.batteryLevel,
            centerText = "${snap.batteryLevel}%",
            activeColor = WidgetDataUpdater.batteryRingColor(context, snap),
            trackColor = trackColor,
            textColor = inkColor,
            sizeDp = 48f,
            strokeDp = 5.2f
        )

        val chargePrefix = if (snap.isCharging) "⚡ " else ""
        val statsText = String.format(Locale.US, "%s%.1f°C · %s", chargePrefix, snap.batteryTempC, snap.batteryPowerStr)
        val ramText = "RAM ${snap.ramPercent}% · ${WidgetDataUpdater.formatCompactGb(snap.ramAvailBytes)}"
        val stoText = "STO ${snap.storagePercent}% · ${WidgetDataUpdater.formatCompactGb(snap.storageAvailBytes)}"

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_devspec).apply {
                setImageViewBitmap(R.id.widget_bat_ring, batRing)
                setTextViewText(R.id.widget_model_top, snap.deviceModel)
                setTextViewText(R.id.widget_stats_top, statsText)
                setProgressBar(R.id.widget_ram_bar, 100, snap.ramPercent, false)
                setTextViewText(R.id.widget_ram_text, ramText)
                setProgressBar(R.id.widget_sto_bar, 100, snap.storagePercent, false)
                setTextViewText(R.id.widget_sto_text, stoText)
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
