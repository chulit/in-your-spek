package id.yourspec.app.data.datasource

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import id.yourspec.app.data.model.AppUsageEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AppDailyUsagePoint(
    val dayInitial: String,
    val isToday: Boolean,
    val foregroundMs: Long
)

data class AppBatteryDetailStats(
    val dailyPoints: List<AppDailyUsagePoint>,
    val launchCount24h: Int
)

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
        val end = System.currentTimeMillis()
        return readTopAppsForRange(end - 24L * 60L * 60L * 1000L, end, limit)
    }

    fun readTopAppsForRange(startMs: Long, endMs: Long, limit: Int = 15): List<AppUsageEntry> {
        if (!hasUsageAccess()) return emptyList()
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val safeStart = startMs.coerceAtLeast(endMs - 30L * 24L * 60L * 60L * 1000L)
            val durationMs = (endMs - safeStart).coerceAtLeast(1L)
            val pm = context.packageManager

            val interval = when {
                durationMs > 14L * 24L * 60L * 60L * 1000L -> UsageStatsManager.INTERVAL_MONTHLY
                durationMs > 3L * 24L * 60L * 60L * 1000L -> UsageStatsManager.INTERVAL_WEEKLY
                else -> UsageStatsManager.INTERVAL_DAILY
            }

            val primary = usm.queryUsageStats(interval, safeStart, endMs).orEmpty()
            val stats = if (primary.any { it.totalTimeInForeground > 0L }) {
                primary
            } else {
                usm.queryUsageStats(UsageStatsManager.INTERVAL_BEST, safeStart, endMs).orEmpty()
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

    /**
     * Queries trailing 7-day foreground screen time buckets and 24h launch count
     * for a specific package to power the per-app Battery Monitor detail sheet.
     */
    fun readAppDetail7Days(packageName: String): AppBatteryDetailStats {
        val now = System.currentTimeMillis()
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val initialFmt = SimpleDateFormat("EEEEE", Locale.US)
        val todayKey = keyFmt.format(Date(now))

        val emptyPoints = buildList {
            val cal = Calendar.getInstance().apply { timeInMillis = now }
            cal.add(Calendar.DAY_OF_YEAR, -6)
            repeat(7) {
                val key = keyFmt.format(cal.time)
                add(AppDailyUsagePoint(initialFmt.format(cal.time).uppercase(Locale.US), key == todayKey, 0L))
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        if (!hasUsageAccess()) return AppBatteryDetailStats(emptyPoints, 0)

        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val cal = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, -6)
            }
            val start7d = cal.timeInMillis
            val stats7d = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start7d, now).orEmpty()
                .filter { it.packageName == packageName }

            val byDay = mutableMapOf<String, Long>()
            for (s in stats7d) {
                val dayKey = keyFmt.format(Date(s.firstTimeStamp))
                byDay[dayKey] = (byDay[dayKey] ?: 0L) + s.totalTimeInForeground
            }

            val points = buildList {
                val iter = Calendar.getInstance().apply { timeInMillis = start7d }
                repeat(7) {
                    val key = keyFmt.format(iter.time)
                    val initial = initialFmt.format(iter.time).uppercase(Locale.US)
                    add(AppDailyUsagePoint(initial, key == todayKey, byDay[key] ?: 0L))
                    iter.add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            var launches = 0
            val events = usm.queryEvents(now - 24L * 60L * 60L * 1000L, now)
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.packageName == packageName) {
                    val isResume = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                    } else {
                        @Suppress("DEPRECATION")
                        event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                    }
                    if (isResume) launches++
                }
            }

            AppBatteryDetailStats(points, launches)
        }.getOrDefault(AppBatteryDetailStats(emptyPoints, 0))
    }
}
