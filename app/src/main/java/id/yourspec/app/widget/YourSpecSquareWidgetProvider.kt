package id.yourspec.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import id.yourspec.app.R
import java.util.Locale

/**
 * 2x2 Square widget: Mini brand logo header, horizontal Battery icon hero,
 * and segmented Memory & Storage bar cards.
 */
class YourSpecSquareWidgetProvider : AppWidgetProvider() {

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

        val batIcon = WidgetRingRenderer.renderHorizontalBatteryIcon(
            context = context,
            percent = snap.batteryLevel,
            isCharging = snap.isCharging,
            fillColor = batColor,
            shellColor = shellColor,
            trackColor = trackColor,
            widthDp = 44f,
            heightDp = 22f
        )
        val ramBar = WidgetRingRenderer.renderSegmentedBar(
            context = context,
            percent = snap.ramPercent,
            activeColor = ramColor,
            trackColor = trackColor,
            widthDp = 120f,
            heightDp = 8f,
            segments = 12
        )
        val stoBar = WidgetRingRenderer.renderSegmentedBar(
            context = context,
            percent = snap.storagePercent,
            activeColor = stoColor,
            trackColor = trackColor,
            widthDp = 120f,
            heightDp = 8f,
            segments = 12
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
        val ramFree = "${snap.ramPercent}% · ${WidgetDataUpdater.formatCompactGb(snap.ramAvailBytes)}"
        val stoFree = "${snap.storagePercent}% · ${WidgetDataUpdater.formatCompactGb(snap.storageAvailBytes)}"

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_square).apply {
                setImageViewBitmap(R.id.w_sq_brand_logo, brandBadge)
                setTextViewText(R.id.w_sq_title, snap.deviceModel)
                setImageViewBitmap(R.id.w_sq_bat_icon, batIcon)
                setTextViewText(R.id.w_sq_bat, "${snap.batteryLevel}%")
                setTextColor(R.id.w_sq_bat, batColor)
                setTextViewText(R.id.w_sq_temp, tempText)
                setTextViewText(R.id.w_sq_ram_free, ramFree)
                setImageViewBitmap(R.id.w_sq_ram_bar_img, ramBar)
                setTextViewText(R.id.w_sq_sto_label, stoFree)
                setImageViewBitmap(R.id.w_sq_sto_bar_img, stoBar)
            }
            WidgetDataUpdater.applyClickHandlers(
                views = views,
                context = context,
                rootId = R.id.widget_square_root,
                refreshId = R.id.w_sq_refresh,
                providerClass = YourSpecSquareWidgetProvider::class.java,
                appWidgetIds = appWidgetIds
            )
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
