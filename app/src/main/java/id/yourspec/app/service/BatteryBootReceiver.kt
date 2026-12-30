package id.yourspec.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Restarts BatteryMonitorService after reboot if the user enabled continuous monitoring.
 */
class BatteryBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED && BatteryMonitorService.isEnabled(context)) {
            runCatching { BatteryMonitorService.start(context) }
        }
    }
}
