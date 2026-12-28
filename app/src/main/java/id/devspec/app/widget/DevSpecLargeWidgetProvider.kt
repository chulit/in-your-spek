package id.devspec.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import id.devspec.app.R
import java.util.Locale

/**
 * 4x2 Pro Instrument Rings widget: Real brand logo header, timestamp,
 * 3 radial arc gauges (Battery, Memory, Storage), and 3 telemetry pills (CPU, Network, Uptime/Sleep).
 */
class DevSpecLargeWidgetProvider : AppWidgetProvider() {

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
            sizeDp = 64f,
            strokeDp = 6.2f
        )
        val ramRing = WidgetRingRenderer.renderArcRing(
            context = context,
            percent = snap.ramPercent,
            centerText = "${snap.ramPercent}%",
            activeColor = WidgetDataUpdater.ramRingColor(context, snap),
            trackColor = trackColor,
            textColor = inkColor,
            sizeDp = 64f,
            strokeDp = 6.2f
        )
        val stoRing = WidgetRingRenderer.renderArcRing(
            context = context,
            percent = snap.storagePercent,
            centerText = "${snap.storagePercent}%",
            activeColor = WidgetDataUpdater.storageRingColor(context, snap),
            trackColor = trackColor,
            textColor = inkColor,
            sizeDp = 64f,
            strokeDp = 6.2f
        )
        val brandBadge = WidgetRingRenderer.renderBrandBadge(
            context = context,
            style = snap.brandStyle,
            widthDp = 38f,
            heightDp = 26f,
            cornerDp = 7f
        )

        val chargePrefix = if (snap.isCharging) "⚡ " else ""
        val batSub = String.format(Locale.US, "%s%.1f°C · %s", chargePrefix, snap.batteryTempC, snap.batteryPowerStr)
        val ramSub = WidgetDataUpdater.formatCompactGb(snap.ramAvailBytes)
        val stoSub = WidgetDataUpdater.formatCompactGb(snap.storageAvailBytes)
        val uptimeFooter = String.format(Locale.US, "UP %s · %.0f%%", snap.uptimeStr, snap.deepSleepPercent)

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_large).apply {
                setImageViewBitmap(R.id.w_lg_brand_logo, brandBadge)
                setTextViewText(R.id.w_lg_title, snap.deviceModel)
                setTextViewText(R.id.w_lg_subtitle, "${snap.socShortName} · ${snap.androidLabel}")
                setTextViewText(R.id.w_lg_updated, snap.updatedAtStr)

                setImageViewBitmap(R.id.w_lg_bat_ring, batRing)
                setTextViewText(R.id.w_lg_bat_sub, batSub)

                setImageViewBitmap(R.id.w_lg_ram_ring, ramRing)
                setTextViewText(R.id.w_lg_ram_sub, ramSub)

                setImageViewBitmap(R.id.w_lg_sto_ring, stoRing)
                setTextViewText(R.id.w_lg_sto_sub, stoSub)

                setTextViewText(R.id.w_lg_cpu, "CPU ${snap.cpuPeakStr}")
                setTextViewText(R.id.w_lg_net, snap.networkLabel)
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
