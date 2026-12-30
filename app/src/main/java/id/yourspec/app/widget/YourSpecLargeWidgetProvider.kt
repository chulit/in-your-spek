package id.yourspec.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import id.yourspec.app.R
import java.util.Locale

/**
 * 4x2 Pro Dashboard widget: Real brand logo header, timestamp,
 * Battery icon card, segmented Memory & Storage cards, and 3 telemetry pills.
 */
class YourSpecLargeWidgetProvider : AppWidgetProvider() {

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
            widthDp = 42f,
            heightDp = 22f
        )
        val ramBar = WidgetRingRenderer.renderSegmentedBar(
            context = context,
            percent = snap.ramPercent,
            activeColor = ramColor,
            trackColor = trackColor,
            widthDp = 88f,
            heightDp = 10f,
            segments = 10
        )
        val stoBar = WidgetRingRenderer.renderSegmentedBar(
            context = context,
            percent = snap.storagePercent,
            activeColor = stoColor,
            trackColor = trackColor,
            widthDp = 88f,
            heightDp = 10f,
            segments = 10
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

                setImageViewBitmap(R.id.w_lg_bat_icon, batIcon)
                setTextViewText(R.id.w_lg_bat, "${snap.batteryLevel}%")
                setTextColor(R.id.w_lg_bat, batColor)
                setTextViewText(R.id.w_lg_bat_sub, batSub)

                setTextViewText(R.id.w_lg_ram, "${snap.ramPercent}%")
                setTextColor(R.id.w_lg_ram, ramColor)
                setImageViewBitmap(R.id.w_lg_ram_bar_img, ramBar)
                setTextViewText(R.id.w_lg_ram_sub, ramSub)

                setTextViewText(R.id.w_lg_sto, "${snap.storagePercent}%")
                setTextColor(R.id.w_lg_sto, stoColor)
                setImageViewBitmap(R.id.w_lg_sto_bar_img, stoBar)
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
                providerClass = YourSpecLargeWidgetProvider::class.java,
                appWidgetIds = appWidgetIds
            )
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
