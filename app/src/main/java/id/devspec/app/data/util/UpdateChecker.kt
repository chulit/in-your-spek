package id.devspec.app.data.util

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val releaseName: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String?,
    val matchedAbi: String?,
    val isUpdateAvailable: Boolean
)

/**
 * Checks GitHub Releases (chulit/in-your-spek) for newer DevSpec versions
 * and selects the matching per-ABI APK asset without external dependencies.
 */
object UpdateChecker {

    private const val RELEASES_LATEST_API =
        "https://api.github.com/repos/chulit/in-your-spek/releases/latest"

    fun checkLatestRelease(
        currentVersion: String,
        supportedAbis: List<String>
    ): Result<AppUpdateInfo> = runCatching {
        val conn = (URL(RELEASES_LATEST_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "YourSpec/$currentVersion")
        }

        val code = conn.responseCode
        val body = try {
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        } finally {
            conn.disconnect()
        }

        if (code !in 200..299) {
            throw IllegalStateException("GitHub API returned HTTP $code")
        }

        parseReleaseJson(body, currentVersion, supportedAbis)
    }

    internal fun parseReleaseJson(
        jsonBody: String,
        currentVersion: String,
        supportedAbis: List<String>
    ): AppUpdateInfo {
        val root = JSONObject(jsonBody)
        val tagName = root.optString("tag_name", "").trim()
        val latestVersion = normalizeVersion(tagName)
        val releaseName = root.optString("name", tagName).ifBlank { "Your spec $tagName" }
        val notes = root.optString("body", "").trim()
        val htmlUrl = root.optString(
            "html_url",
            "https://github.com/chulit/in-your-spek/releases"
        )

        val assetsArray = root.optJSONArray("assets")
        val apkAssets = mutableListOf<Pair<String, String>>()
        if (assetsArray != null) {
            for (i in 0 until assetsArray.length()) {
                val asset = assetsArray.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                val url = asset.optString("browser_download_url", "")
                if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                    apkAssets.add(name to url)
                }
            }
        }

        val (matchedAbi, apkUrl) = selectBestApkAsset(apkAssets, supportedAbis)
        val isLegacyDevSpecRelease =
            releaseName.contains("DevSpec", ignoreCase = true) &&
                apkAssets.none { (name, _) -> name.startsWith("YourSpec", ignoreCase = true) }
        val hasUpdate = !isLegacyDevSpecRelease && isNewerVersion(currentVersion, latestVersion)

        return AppUpdateInfo(
            currentVersion = normalizeVersion(currentVersion),
            latestVersion = latestVersion,
            releaseName = releaseName,
            releaseNotes = notes,
            releasePageUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
            matchedAbi = matchedAbi,
            isUpdateAvailable = hasUpdate
        )
    }

    fun selectBestApkAsset(
        assets: List<Pair<String, String>>,
        supportedAbis: List<String>
    ): Pair<String?, String?> {
        if (assets.isEmpty()) return null to null
        for (abi in supportedAbis) {
            val match = assets.firstOrNull { (name, _) ->
                name.contains(abi, ignoreCase = true)
            }
            if (match != null) return abi to match.second
        }
        val universal = assets.firstOrNull { (name, _) ->
            name.contains("universal", ignoreCase = true)
        }
        return if (universal != null) "universal" to universal.second else null to assets.first().second
    }

    fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")

    /**
     * Returns true if [latest] is strictly greater than [current] under SemVer (major.minor.patch).
     */
    fun isNewerVersion(current: String, latest: String): Boolean {
        val curParts = normalizeVersion(current).split(".").map { it.toIntOrNull() ?: 0 }
        val latParts = normalizeVersion(latest).split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(curParts.size, latParts.size, 3)
        for (i in 0 until maxLen) {
            val c = curParts.getOrElse(i) { 0 }
            val l = latParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }
}
