package id.devspec.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import id.devspec.app.R
import java.util.Locale

/**
 * 2x2 Square Instrument widget: Mini brand logo header, dual ring gauges (Battery & Memory),
 * and compact Storage bar with free space.
 */
class DevSpecSquareWidgetProvider : AppWidgetProvider() {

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
            sizeDp = 58f,
            strokeDp = 5.8f
        )
        val ramRing = WidgetRingRenderer.renderArcRing(
            context = context,
            percent = snap.ramPercent,
            centerText = "${snap.ramPercent}%",
            activeColor = WidgetDataUpdater.ramRingColor(context, snap),
            trackColor = trackColor,
            textColor = inkColor,
            sizeDp = 58f,
            strokeDp = 5.8f
        )
        val brandBadge = WidgetRingRenderer.renderBrandBadge(
            context = context,
            style = snap.brandStyle,
            widthDp = 30f,
            heightDp = 20f,
            cornerDp = 5f
        )

        val chargePrefix = if (snap.isCharging) "⚡ " else ""
        val tempText = String.format(Locale.US, "%s%.1f°C", chargePrefix, snap.batteryTempC)
        val ramFree = WidgetDataUpdater.formatCompactGb(snap.ramAvailBytes)
        val stoFree = WidgetDataUpdater.formatCompactGb(snap.storageAvailBytes)

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_square).apply {
                setImageViewBitmap(R.id.w_sq_brand_logo, brandBadge)
                setTextViewText(R.id.w_sq_title, snap.deviceModel)
                setImageViewBitmap(R.id.w_sq_bat_ring, batRing)
                setTextViewText(R.id.w_sq_temp, tempText)
                setImageViewBitmap(R.id.w_sq_ram_ring, ramRing)
                setTextViewText(R.id.w_sq_ram_free, ramFree)
                setTextViewText(R.id.w_sq_sto_label, stoFree)
                setProgressBar(R.id.w_sq_sto_bar, 100, snap.storagePercent, false)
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
