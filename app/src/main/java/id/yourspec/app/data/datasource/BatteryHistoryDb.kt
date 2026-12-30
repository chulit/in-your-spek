package id.yourspec.app.data.datasource

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import id.yourspec.app.data.model.BatteryMonitorSummary
import id.yourspec.app.data.model.BatterySample
import id.yourspec.app.data.model.ChargingSession
import id.yourspec.app.data.model.DailyBatteryStat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Local SQLite store for continuous Battery Monitor history, drain analytics,
 * charging sessions, and 7-day summaries.
 */
class BatteryHistoryDb(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_SAMPLES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                timestamp_ms INTEGER NOT NULL,
                level INTEGER NOT NULL,
                temp_c REAL NOT NULL,
                is_charging INTEGER NOT NULL,
                is_screen_on INTEGER NOT NULL,
                current_ma INTEGER NOT NULL DEFAULT 0,
                voltage_mv INTEGER NOT NULL DEFAULT 0,
                power_watts REAL NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            runCatching { db.execSQL("ALTER TABLE $TABLE_SAMPLES ADD COLUMN current_ma INTEGER NOT NULL DEFAULT 0") }
            runCatching { db.execSQL("ALTER TABLE $TABLE_SAMPLES ADD COLUMN voltage_mv INTEGER NOT NULL DEFAULT 0") }
            runCatching { db.execSQL("ALTER TABLE $TABLE_SAMPLES ADD COLUMN power_watts REAL NOT NULL DEFAULT 0") }
        }
    }

    fun recordSample(
        level: Int,
        tempC: Float,
        isCharging: Boolean,
        isScreenOn: Boolean,
        currentMa: Int = 0,
        voltageMv: Int = 0,
        powerWatts: Float = 0f
    ) {
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("timestamp_ms", now)
            put("level", level)
            put("temp_c", tempC)
            put("is_charging", if (isCharging) 1 else 0)
            put("is_screen_on", if (isScreenOn) 1 else 0)
            put("current_ma", currentMa)
            put("voltage_mv", voltageMv)
            put("power_watts", powerWatts)
        }
        writableDatabase.insert(TABLE_SAMPLES, null, values)
        // Retain up to 15,000 samples (~30 days of history)
        val thirtyDaysAgo = now - 30L * 24L * 60L * 60L * 1000L
        writableDatabase.execSQL(
            "DELETE FROM $TABLE_SAMPLES WHERE timestamp_ms < ? OR id NOT IN (SELECT id FROM $TABLE_SAMPLES ORDER BY timestamp_ms DESC LIMIT 15000)",
            arrayOf(thirtyDaysAgo)
        )
    }

    fun getRecentSamples(limit: Int = 15000): List<BatterySample> {
        val list = mutableListOf<BatterySample>()
        readableDatabase.rawQuery(
            "SELECT id, timestamp_ms, level, temp_c, is_charging, is_screen_on, current_ma, voltage_mv, power_watts FROM $TABLE_SAMPLES ORDER BY timestamp_ms DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    BatterySample(
                        id = cursor.getLong(0),
                        timestampMs = cursor.getLong(1),
                        level = cursor.getInt(2),
                        tempC = cursor.getFloat(3),
                        isCharging = cursor.getInt(4) == 1,
                        isScreenOn = cursor.getInt(5) == 1,
                        currentMa = cursor.getInt(6),
                        voltageMv = cursor.getInt(7),
                        powerWatts = cursor.getFloat(8)
                    )
                )
            }
        }
        return list.reversed()
    }

    fun getSummary(): BatteryMonitorSummary {
        val samples = getRecentSamples(limit = 15000)
        return computeSummary(samples, System.currentTimeMillis())
    }

    fun clearAll() {
        writableDatabase.delete(TABLE_SAMPLES, null, null)
    }

    companion object {
        private const val DB_NAME = "yourspec_battery.db"
        private const val DB_VERSION = 2
        private const val TABLE_SAMPLES = "battery_samples"
        private const val MAX_SAMPLE_GAP_MS = 30 * 60 * 1000L

        /**
         * Pure function to compute SOT, screen-off time, separate drain rates,
         * average temps, charging sessions, and 7-day charging stats.
         */
        fun computeSummary(
            orderedSamples: List<BatterySample>,
            nowMs: Long = orderedSamples.lastOrNull()?.timestampMs ?: System.currentTimeMillis()
        ): BatteryMonitorSummary {
            if (orderedSamples.size < 2) {
                val emptyDaily = computeDailyStats(emptyList(), nowMs)
                return BatteryMonitorSummary(
                    samples = orderedSamples,
                    estimatedScreenOnMs = 0L,
                    estimatedScreenOffMs = 0L,
                    drainPerHourPercent = null,
                    dailyChargingStats = emptyDaily
                )
            }

            var sotMs = 0L
            var offMs = 0L
            var totalDropPct = 0
            var dischargeMs = 0L

            var onDropPct = 0
            var onDischargeMs = 0L
            var offDropPct = 0
            var offDischargeMs = 0L
            var pluggedInMs = 0L

            var onTempSum = 0f
            var onTempCount = 0
            var offTempSum = 0f
            var offTempCount = 0

            for (sample in orderedSamples) {
                if (sample.tempC > 0f) {
                    if (sample.isScreenOn) {
                        onTempSum += sample.tempC
                        onTempCount++
                    } else {
                        offTempSum += sample.tempC
                        offTempCount++
                    }
                }
            }

            for (i in 1 until orderedSamples.size) {
                val prev = orderedSamples[i - 1]
                val curr = orderedSamples[i]
                val dt = (curr.timestampMs - prev.timestampMs).coerceIn(0L, MAX_SAMPLE_GAP_MS)
                if (prev.isCharging) pluggedInMs += dt
                if (prev.isScreenOn) sotMs += dt else offMs += dt

                if (!prev.isCharging && !curr.isCharging) {
                    val drop = (prev.level - curr.level).coerceAtLeast(0)
                    dischargeMs += dt
                    totalDropPct += drop
                    if (prev.isScreenOn) {
                        onDischargeMs += dt
                        onDropPct += drop
                    } else {
                        offDischargeMs += dt
                        offDropPct += drop
                    }
                }
            }

            val drainPerHour = if (dischargeMs >= 60_000L && totalDropPct > 0) {
                totalDropPct / (dischargeMs / 3_600_000f)
            } else null

            val onDrainPerHr = if (onDischargeMs >= 60_000L && onDropPct > 0) {
                onDropPct / (onDischargeMs / 3_600_000f)
            } else null

            val offDrainPerHr = if (offDischargeMs >= 60_000L && offDropPct > 0) {
                offDropPct / (offDischargeMs / 3_600_000f)
            } else null

            val sessions = extractChargingSessions(orderedSamples)
            val daily = computeDailyStats(sessions, nowMs, orderedSamples)

            return BatteryMonitorSummary(
                samples = orderedSamples,
                estimatedScreenOnMs = sotMs,
                estimatedScreenOffMs = offMs,
                drainPerHourPercent = drainPerHour,
                screenOnDrainPerHr = onDrainPerHr,
                screenOffDrainPerHr = offDrainPerHr,
                screenOnAvgTempC = if (onTempCount > 0) onTempSum / onTempCount else null,
                screenOffAvgTempC = if (offTempCount > 0) offTempSum / offTempCount else null,
                screenOnPercentDrop = onDropPct,
                screenOffPercentDrop = offDropPct,
                totalPluggedInMs = pluggedInMs,
                lastChargeSession = sessions.firstOrNull(),
                chargingSessions = sessions,
                dailyChargingStats = daily
            )
        }

        /**
         * Groups contiguous charging samples (gap <= 30 min) into ChargingSession objects,
         * sorted newest-first.
         */
        fun extractChargingSessions(orderedSamples: List<BatterySample>): List<ChargingSession> {
            val sessions = mutableListOf<ChargingSession>()
            var current = mutableListOf<BatterySample>()

            fun flush() {
                if (current.size >= 2) {
                    val start = current.first()
                    val end = current.last()
                    val positivePowers = current.map { kotlin.math.abs(it.powerWatts) }.filter { it > 0.1f }
                    val avgW = if (positivePowers.isNotEmpty()) positivePowers.average().toFloat() else 0f
                    val peakW = positivePowers.maxOrNull() ?: 0f
                    val maxT = current.maxOf { it.tempC }
                    sessions.add(
                        ChargingSession(
                            startTimeMs = start.timestampMs,
                            endTimeMs = end.timestampMs,
                            startLevel = start.level,
                            endLevel = maxOf(end.level, current.maxOf { it.level }),
                            avgPowerW = avgW,
                            peakPowerW = peakW,
                            maxTempC = maxT,
                            sampleCount = current.size
                        )
                    )
                }
                current = mutableListOf()
            }

            for (sample in orderedSamples) {
                if (sample.isCharging) {
                    if (current.isNotEmpty()) {
                        val gap = sample.timestampMs - current.last().timestampMs
                        if (gap > MAX_SAMPLE_GAP_MS) flush()
                    }
                    current.add(sample)
                } else {
                    flush()
                }
            }
            flush()
            return sessions.sortedByDescending { it.endTimeMs }
        }

        /**
         * Aggregates charging sessions and daily discharge rates across the trailing 7 calendar days (oldest -> today).
         */
        fun computeDailyStats(
            sessions: List<ChargingSession>,
            nowMs: Long,
            orderedSamples: List<BatterySample> = emptyList()
        ): List<DailyBatteryStat> {
            val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val initialFmt = SimpleDateFormat("EEEEE", Locale.US)
            val todayKey = keyFmt.format(Date(nowMs))

            val byDay = sessions.groupBy { keyFmt.format(Date(it.endTimeMs)) }
            val dropByDay = mutableMapOf<String, Int>()
            val dischargeMsByDay = mutableMapOf<String, Long>()
            for (i in 1 until orderedSamples.size) {
                val prev = orderedSamples[i - 1]
                val curr = orderedSamples[i]
                if (!prev.isCharging && !curr.isCharging) {
                    val dt = (curr.timestampMs - prev.timestampMs).coerceIn(0L, MAX_SAMPLE_GAP_MS)
                    val drop = (prev.level - curr.level).coerceAtLeast(0)
                    val key = keyFmt.format(Date(curr.timestampMs))
                    dropByDay[key] = (dropByDay[key] ?: 0) + drop
                    dischargeMsByDay[key] = (dischargeMsByDay[key] ?: 0L) + dt
                }
            }

            val result = mutableListOf<DailyBatteryStat>()
            val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
            cal.add(Calendar.DAY_OF_YEAR, -6)

            repeat(7) {
                val key = keyFmt.format(cal.time)
                val initial = initialFmt.format(cal.time).uppercase(Locale.US)
                val daySessions = byDay[key].orEmpty()
                val powers = daySessions.map { it.avgPowerW }.filter { it > 0.1f }
                val dayDrop = dropByDay[key] ?: 0
                val dayMs = dischargeMsByDay[key] ?: 0L
                val dayDrain = if (dayMs >= 60_000L && dayDrop > 0) {
                    dayDrop / (dayMs / 3_600_000f)
                } else null
                result.add(
                    DailyBatteryStat(
                        dayInitial = initial,
                        dayKey = key,
                        isToday = key == todayKey,
                        chargesCount = daySessions.size,
                        chargingTimeMs = daySessions.sumOf { it.durationMs },
                        chargedPercent = daySessions.sumOf { it.chargedPercent },
                        avgPowerW = if (powers.isNotEmpty()) powers.average().toFloat() else 0f,
                        drainPercentPerHr = dayDrain
                    )
                )
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return result
        }
    }
}
