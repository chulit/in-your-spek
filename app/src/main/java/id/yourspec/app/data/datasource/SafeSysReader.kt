package id.yourspec.app.data.datasource

import java.io.File

/**
 * Safely reads restricted /proc and /sys files without crashing on SELinux denials.
 */
object SafeSysReader {

    fun readFirstLine(path: String): String? = runCatching {
        val file = File(path)
        if (!file.exists() || !file.canRead()) return null
        file.bufferedReader().use { it.readLine()?.trim() }?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    fun readLines(path: String): List<String> = runCatching {
        val file = File(path)
        if (!file.exists() || !file.canRead()) return emptyList()
        file.readLines().map { it.trim() }.filter { it.isNotEmpty() }
    }.getOrDefault(emptyList())

    fun fileExists(path: String): Boolean = runCatching {
        File(path).exists()
    }.getOrDefault(false)
}
