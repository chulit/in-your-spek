package id.yourspec.app.data.datasource

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import id.yourspec.app.data.model.BenchmarkHistoryEntry
import id.yourspec.app.data.model.SuiteRunResult

/**
 * Local SQLite store for completed benchmark runs so users can compare
 * performance across runs, OS updates, and thermal conditions.
 */
class BenchmarkHistoryDb(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_RUNS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                timestamp_ms INTEGER NOT NULL,
                mode_name TEXT NOT NULL,
                duration_ms INTEGER NOT NULL,
                overall_score INTEGER NOT NULL,
                cpu_score INTEGER NOT NULL,
                memory_score INTEGER NOT NULL,
                disk_score INTEGER NOT NULL,
                gpu_score INTEGER NOT NULL,
                stability_pct REAL NOT NULL,
                start_temp_c REAL,
                end_temp_c REAL,
                thermal_verdict TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_RUNS")
        onCreate(db)
    }

    fun saveRun(result: SuiteRunResult): Long {
        val values = ContentValues().apply {
            put("timestamp_ms", result.timestampMs)
            put("mode_name", result.mode.label)
            put("duration_ms", result.durationMs)
            put("overall_score", result.overallScore)
            put("cpu_score", result.cpuScore)
            put("memory_score", result.memoryScore)
            put("disk_score", result.diskScore)
            put("gpu_score", result.gpuScore)
            put("stability_pct", result.stabilityPercent)
            if (result.startTempC != null) put("start_temp_c", result.startTempC) else putNull("start_temp_c")
            if (result.endTempC != null) put("end_temp_c", result.endTempC) else putNull("end_temp_c")
            put("thermal_verdict", result.thermalVerdict)
        }
        val id = writableDatabase.insert(TABLE_RUNS, null, values)
        // Keep last 50 runs
        writableDatabase.execSQL(
            "DELETE FROM $TABLE_RUNS WHERE id NOT IN (SELECT id FROM $TABLE_RUNS ORDER BY timestamp_ms DESC LIMIT 50)"
        )
        return id
    }

    fun getRecentRuns(limit: Int = 30): List<BenchmarkHistoryEntry> {
        val list = mutableListOf<BenchmarkHistoryEntry>()
        readableDatabase.rawQuery(
            """
            SELECT id, timestamp_ms, mode_name, duration_ms, overall_score, cpu_score,
                   memory_score, disk_score, gpu_score, stability_pct, start_temp_c,
                   end_temp_c, thermal_verdict
            FROM $TABLE_RUNS
            ORDER BY timestamp_ms DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    BenchmarkHistoryEntry(
                        id = c.getLong(0),
                        timestampMs = c.getLong(1),
                        modeName = c.getString(2),
                        durationMs = c.getLong(3),
                        overallScore = c.getInt(4),
                        cpuScore = c.getInt(5),
                        memoryScore = c.getInt(6),
                        diskScore = c.getInt(7),
                        gpuScore = c.getInt(8),
                        stabilityPercent = c.getFloat(9),
                        startTempC = if (c.isNull(10)) null else c.getFloat(10),
                        endTempC = if (c.isNull(11)) null else c.getFloat(11),
                        thermalVerdict = c.getString(12)
                    )
                )
            }
        }
        return list
    }

    fun deleteRun(id: Long) {
        writableDatabase.delete(TABLE_RUNS, "id = ?", arrayOf(id.toString()))
    }

    fun clearAll() {
        writableDatabase.delete(TABLE_RUNS, null, null)
    }

    companion object {
        private const val DB_NAME = "yourspec_benchmarks.db"
        private const val DB_VERSION = 1
        private const val TABLE_RUNS = "benchmark_runs"
    }
}
