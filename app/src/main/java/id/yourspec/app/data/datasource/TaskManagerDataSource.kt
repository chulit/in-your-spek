package id.yourspec.app.data.datasource

import android.app.ActivityManager
import android.content.Context
import id.yourspec.app.data.model.ProcessMemorySnapshot

class TaskManagerDataSource(private val context: Context) {

    @Suppress("DEPRECATION")
    fun readSnapshot(): ProcessMemorySnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)

        val runtime = Runtime.getRuntime()
        val usedHeapMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024f * 1024f)
        val maxHeapMb = runtime.maxMemory() / (1024f * 1024f)

        val processes = runCatching {
            am.runningAppProcesses.orEmpty().map { proc ->
                "${proc.processName} (pid ${proc.pid})"
            }
        }.getOrDefault(emptyList())

        return ProcessMemorySnapshot(
            appHeapUsedMb = usedHeapMb,
            appHeapMaxMb = maxHeapMb,
            systemAvailableBytes = mi.availMem,
            systemTotalBytes = mi.totalMem,
            isLowMemory = mi.lowMemory,
            runningProcesses = processes
        )
    }
}
