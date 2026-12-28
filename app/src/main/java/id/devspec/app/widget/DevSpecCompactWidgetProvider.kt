package id.devspec.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import id.devspec.app.R
import java.util.Locale

/**
 * 2x1 Compact Pill widget: Mini Battery Instrument Ring, temp pill, RAM bar, and free RAM label.
 */
class DevSpecCompactWidgetProvider : AppWidgetProvider() {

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
            sizeDp = 42f,
            strokeDp = 4.8f
        )

        val chargePrefix = if (snap.isCharging) "⚡ " else ""
        val tempText = String.format(Locale.US, "%s%.0f°C", chargePrefix, snap.batteryTempC)
        val freeText = "${WidgetDataUpdater.formatCompactGb(snap.ramAvailBytes)} · ${snap.networkLabel}"

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_compact).apply {
                setImageViewBitmap(R.id.w_compact_bat_ring, batRing)
                setTextViewText(R.id.w_compact_ram_label, "RAM ${snap.ramPercent}%")
                setTextViewText(R.id.w_compact_temp, tempText)
                setProgressBar(R.id.w_compact_ram_bar, 100, snap.ramPercent, false)
                setTextViewText(R.id.w_compact_sub, freeText)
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
