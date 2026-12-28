package id.devspec.app.data.datasource

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import id.devspec.app.data.model.AppUsageEntry

class UsageStatsDataSource(private val context: Context) {

    fun hasUsageAccess(): Boolean = runCatching {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    fun readTopAppsLast24h(limit: Int = 10): List<AppUsageEntry> {
        if (!hasUsageAccess()) return emptyList()
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val end = System.currentTimeMillis()
            val start = end - 24L * 60L * 60L * 1000L
            val pm = context.packageManager

            val daily = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end).orEmpty()
            val stats = if (daily.any { it.totalTimeInForeground > 0L }) {
                daily
            } else {
                usm.queryUsageStats(UsageStatsManager.INTERVAL_BEST, start, end).orEmpty()
            }

            stats
                .filter { it.totalTimeInForeground > 0L }
                .groupBy { it.packageName }
                .map { (pkg, entries) ->
                    val total = entries.sumOf { it.totalTimeInForeground }
                    val label = runCatching {
                        val ai = pm.getApplicationInfo(pkg, 0)
                        pm.getApplicationLabel(ai).toString()
                    }.getOrDefault(pkg)
                    AppUsageEntry(pkg, label, total)
                }
                .sortedByDescending { it.foregroundTimeMs }
                .take(limit)
        }.getOrDefault(emptyList())
    }
}
