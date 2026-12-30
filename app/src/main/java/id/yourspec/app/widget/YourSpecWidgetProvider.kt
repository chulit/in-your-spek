package id.yourspec.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import id.yourspec.app.R
import java.util.Locale

/**
 * 4x1 Standard Bar widget: Vertical Battery icon, model & stats,
 * dual segmented RAM/Storage bars with free space, and tap refresh.
 */
class YourSpecWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snap = WidgetDataUpdater.captureSnapshot(context)
        val trackColor = ContextCompat.getColor(context, R.color.widget_track)
        val shellColor = ContextCompat.getColor(context, R.color.widget_ink_muted)
        val batColor = WidgetDataUpdater.batteryRingColor(context, snap)
        val ramColor = WidgetDataUpdater.ramRingColor(context, snap)
        val stoColor = WidgetDataUpdater.storageRingColor(context, snap)

        val batIcon = WidgetRingRenderer.renderVerticalBatteryIcon(
            context = context,
            percent = snap.batteryLevel,
            isCharging = snap.isCharging,
            fillColor = batColor,
            shellColor = shellColor,
            trackColor = trackColor,
            widthDp = 22f,
            heightDp = 34f
        )
        val ramBar = WidgetRingRenderer.renderSegmentedBar(
            context = context,
            percent = snap.ramPercent,
            activeColor = ramColor,
            trackColor = trackColor,
            widthDp = 96f,
            heightDp = 7f,
            segments = 10
        )
        val stoBar = WidgetRingRenderer.renderSegmentedBar(
            context = context,
            percent = snap.storagePercent,
            activeColor = stoColor,
            trackColor = trackColor,
            widthDp = 96f,
            heightDp = 7f,
            segments = 10
        )

        val chargePrefix = if (snap.isCharging) "⚡ " else ""
        val statsText = String.format(Locale.US, "%s%.1f°C · %s", chargePrefix, snap.batteryTempC, snap.batteryPowerStr)
        val ramText = "RAM ${snap.ramPercent}% · ${WidgetDataUpdater.formatCompactGb(snap.ramAvailBytes)}"
        val stoText = "STO ${snap.storagePercent}% · ${WidgetDataUpdater.formatCompactGb(snap.storageAvailBytes)}"

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_yourspec).apply {
                setImageViewBitmap(R.id.widget_bat_icon, batIcon)
                setTextViewText(R.id.widget_bat_pct, "${snap.batteryLevel}%")
                setTextColor(R.id.widget_bat_pct, batColor)
                setTextViewText(R.id.widget_model_top, snap.deviceModel)
                setTextViewText(R.id.widget_stats_top, statsText)
                setImageViewBitmap(R.id.widget_ram_bar_img, ramBar)
                setTextViewText(R.id.widget_ram_text, ramText)
                setImageViewBitmap(R.id.widget_sto_bar_img, stoBar)
                setTextViewText(R.id.widget_sto_text, stoText)
            }
            WidgetDataUpdater.applyClickHandlers(
                views = views,
                context = context,
                rootId = R.id.widget_root,
                refreshId = R.id.widget_refresh_btn,
                providerClass = YourSpecWidgetProvider::class.java,
                appWidgetIds = appWidgetIds
            )
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
