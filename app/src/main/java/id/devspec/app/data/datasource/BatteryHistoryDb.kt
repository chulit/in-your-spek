package id.devspec.app.data.datasource

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import id.devspec.app.data.model.BatteryMonitorSummary
import id.devspec.app.data.model.BatterySample

/**
 * Lightweight local SQLite store for Battery Monitor 2 history and SOT estimation.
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
                is_screen_on INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_SAMPLES")
        onCreate(db)
    }

    fun recordSample(level: Int, tempC: Float, isCharging: Boolean, isScreenOn: Boolean) {
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("timestamp_ms", now)
            put("level", level)
            put("temp_c", tempC)
            put("is_charging", if (isCharging) 1 else 0)
            put("is_screen_on", if (isScreenOn) 1 else 0)
        }
        writableDatabase.insert(TABLE_SAMPLES, null, values)
        // Keep only the last 500 samples so database stays tiny
        writableDatabase.execSQL(
            "DELETE FROM $TABLE_SAMPLES WHERE id NOT IN (SELECT id FROM $TABLE_SAMPLES ORDER BY timestamp_ms DESC LIMIT 500)"
        )
    }

    fun getRecentSamples(limit: Int = 60): List<BatterySample> {
        val list = mutableListOf<BatterySample>()
        readableDatabase.rawQuery(
            "SELECT id, timestamp_ms, level, temp_c, is_charging, is_screen_on FROM $TABLE_SAMPLES ORDER BY timestamp_ms DESC LIMIT ?",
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
                        isScreenOn = cursor.getInt(5) == 1
                    )
                )
            }
        }
        return list.reversed()
    }

    fun getSummary(): BatteryMonitorSummary {
        val samples = getRecentSamples(limit = 120)
        return computeSummary(samples)
    }

    fun clearAll() {
        writableDatabase.delete(TABLE_SAMPLES, null, null)
    }

    companion object {
        private const val DB_NAME = "devspec_battery.db"
        private const val DB_VERSION = 1
        private const val TABLE_SAMPLES = "battery_samples"

        /**
         * Pure function to compute SOT, screen-off time, and discharge rate from ordered samples.
         */
        fun computeSummary(orderedSamples: List<BatterySample>): BatteryMonitorSummary {
            if (orderedSamples.size < 2) {
                return BatteryMonitorSummary(
                    samples = orderedSamples,
                    estimatedScreenOnMs = 0L,
                    estimatedScreenOffMs = 0L,
                    drainPerHourPercent = null
                )
            }
            var sotMs = 0L
            var offMs = 0L
            var totalDropPct = 0
            var dischargeMs = 0L

            for (i in 1 until orderedSamples.size) {
                val prev = orderedSamples[i - 1]
                val curr = orderedSamples[i]
                val dt = (curr.timestampMs - prev.timestampMs).coerceIn(0L, 30 * 60 * 1000L)
                if (prev.isScreenOn) sotMs += dt else offMs += dt
                if (!prev.isCharging && !curr.isCharging && curr.level < prev.level) {
                    totalDropPct += (prev.level - curr.level)
                    dischargeMs += dt
                } else if (!prev.isCharging && !curr.isCharging) {
                    dischargeMs += dt
                }
            }

            val drainPerHour = if (dischargeMs >= 60_000L && totalDropPct > 0) {
                totalDropPct / (dischargeMs / 3_600_000f)
            } else {
                null
            }

            return BatteryMonitorSummary(
                samples = orderedSamples,
                estimatedScreenOnMs = sotMs,
                estimatedScreenOffMs = offMs,
                drainPerHourPercent = drainPerHour
            )
        }
    }
}
