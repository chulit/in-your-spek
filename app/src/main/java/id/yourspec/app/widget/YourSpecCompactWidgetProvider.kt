package id.yourspec.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import id.yourspec.app.R
import java.util.Locale

/**
 * 2x1 Compact Pill widget: Vertical Battery icon, temp pill, segmented RAM bar, and free label.
 */
class YourSpecCompactWidgetProvider : AppWidgetProvider() {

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

        val batIcon = WidgetRingRenderer.renderVerticalBatteryIcon(
            context = context,
            percent = snap.batteryLevel,
            isCharging = snap.isCharging,
            fillColor = batColor,
            shellColor = shellColor,
            trackColor = trackColor,
            widthDp = 20f,
            heightDp = 30f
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

        val chargePrefix = if (snap.isCharging) "⚡ " else ""
        val tempText = String.format(Locale.US, "%s%.0f°C", chargePrefix, snap.batteryTempC)
        val freeText = "${WidgetDataUpdater.formatCompactGb(snap.ramAvailBytes)} · ${snap.networkLabel}"

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_compact).apply {
                setImageViewBitmap(R.id.w_compact_bat_icon, batIcon)
                setTextViewText(R.id.w_compact_bat_pct, "${snap.batteryLevel}%")
                setTextColor(R.id.w_compact_bat_pct, batColor)
                setTextViewText(R.id.w_compact_ram_label, "RAM ${snap.ramPercent}%")
                setTextViewText(R.id.w_compact_temp, tempText)
                setImageViewBitmap(R.id.w_compact_ram_bar_img, ramBar)
                setTextViewText(R.id.w_compact_sub, freeText)
            }
            WidgetDataUpdater.applyClickHandlers(
                views = views,
                context = context,
                rootId = R.id.widget_compact_root,
                refreshId = null,
                providerClass = YourSpecCompactWidgetProvider::class.java,
                appWidgetIds = appWidgetIds
            )
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
