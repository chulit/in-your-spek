package id.yourspec.app.data.datasource

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.os.storage.StorageManager
import java.io.File
import java.util.Locale

enum class PermStatus { ALLOWED, DENIED, SPECIAL }

data class AppPermissionInfo(
    val rawName: String,
    val label: String,
    val status: PermStatus
)

data class AppComponentInfo(
    val shortName: String,
    val fullName: String,
    val isExported: Boolean,
    val isLauncher: Boolean = false
)

data class AppDetailInfo(
    val packageName: String,
    val label: String,
    val versionName: String,
    val versionCode: Long,
    val targetSdk: Int,
    val minSdk: Int,
    val installerType: String,
    val installerLabel: String,
    val installedAtMs: Long,
    val updatedAtMs: Long,
    val uid: Int,
    val batteryOptimized: Boolean,
    val appBytes: Long,
    val dataBytes: Long,
    val cacheBytes: Long,
    val sourceDir: String?,
    val isSystemApp: Boolean,
    val permissions: List<AppPermissionInfo>,
    val activities: List<AppComponentInfo>,
    val services: List<AppComponentInfo>,
    val receivers: List<AppComponentInfo>,
    val providers: List<AppComponentInfo>,
    val manifestXml: String
)

class AppDetailDataSource(private val context: Context) {

    @Suppress("DEPRECATION")
    fun loadDetail(packageName: String): AppDetailInfo? = runCatching {
        val pm = context.packageManager
        val flags = PackageManager.GET_PERMISSIONS or
            PackageManager.GET_ACTIVITIES or
            PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or
            PackageManager.GET_PROVIDERS

        val pi: PackageInfo = pm.getPackageInfo(packageName, flags)
        val ai = pi.applicationInfo
        val label = ai?.let { pm.getApplicationLabel(it).toString() } ?: packageName
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pi.longVersionCode
        } else {
            pi.versionCode.toLong()
        }
        val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) ai?.minSdkVersion ?: 0 else 0
        val targetSdk = ai?.targetSdkVersion ?: 0
        val isSplit = ai?.splitSourceDirs?.isNotEmpty() == true
        val installerType = if (isSplit) "Split APK" else "APK"

        val installerPkg = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                pm.getInstallerPackageName(packageName)
            }
        }.getOrNull()
        val installerLabel = when {
            installerPkg.isNullOrBlank() -> "Package installer"
            installerPkg == "com.android.vending" -> "Google Play Store"
            installerPkg == "com.google.android.packageinstaller" || installerPkg == "com.miui.packageinstaller" -> "Package installer"
            else -> runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(installerPkg, 0)).toString()
            }.getOrDefault(installerPkg)
        }

        val pmPower = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryOptimized = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && pmPower != null) {
            !runCatching { pmPower.isIgnoringBatteryOptimizations(packageName) }.getOrDefault(false)
        } else true

        // Storage stats (uses StorageStatsManager on API 26+, APK file size fallback)
        var appBytes = ai?.sourceDir?.let { runCatching { File(it).length() }.getOrDefault(0L) } ?: 0L
        ai?.splitSourceDirs?.forEach { path ->
            appBytes += runCatching { File(path).length() }.getOrDefault(0L)
        }
        var dataBytes = 0L
        var cacheBytes = 0L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val ssm = context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
                val stats = ssm.queryStatsForPackage(StorageManager.UUID_DEFAULT, packageName, Process.myUserHandle())
                appBytes = stats.appBytes.coerceAtLeast(appBytes)
                dataBytes = stats.dataBytes
                cacheBytes = stats.cacheBytes
            }
        }

        // Permissions with status
        val specialPerms = setOf(
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.PACKAGE_USAGE_STATS",
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "android.permission.WRITE_SETTINGS",
            "android.permission.MANAGE_EXTERNAL_STORAGE"
        )
        val reqPerms = pi.requestedPermissions ?: emptyArray()
        val reqFlags = pi.requestedPermissionsFlags ?: IntArray(0)
        val permList = reqPerms.mapIndexed { idx, raw ->
            val granted = idx < reqFlags.size && (reqFlags[idx] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
            val status = when {
                raw in specialPerms -> PermStatus.SPECIAL
                granted -> PermStatus.ALLOWED
                else -> PermStatus.DENIED
            }
            val prettyLabel = runCatching {
                pm.getPermissionInfo(raw, 0).loadLabel(pm).toString()
                    .replaceFirstChar { it.uppercaseChar() }
            }.getOrElse {
                raw.substringAfterLast('.').replace('_', ' ').lowercase(Locale.US)
                    .replaceFirstChar { it.uppercaseChar() }
            }
            AppPermissionInfo(rawName = raw, label = prettyLabel, status = status)
        }.sortedWith(compareBy<AppPermissionInfo> { it.status.ordinal }.thenBy { it.label })

        // Launcher activity detection
        val launcherComponent = runCatching {
            pm.getLaunchIntentForPackage(packageName)?.component?.className
        }.getOrNull()

        val activities = pi.activities.orEmpty().map {
            AppComponentInfo(
                shortName = it.name.substringAfterLast('.'),
                fullName = it.name,
                isExported = it.exported,
                isLauncher = it.name == launcherComponent
            )
        }.sortedWith(compareByDescending<AppComponentInfo> { it.isLauncher }.thenByDescending { it.isExported }.thenBy { it.shortName })

        val services = pi.services.orEmpty().map {
            AppComponentInfo(it.name.substringAfterLast('.'), it.name, it.exported)
        }.sortedWith(compareByDescending<AppComponentInfo> { it.isExported }.thenBy { it.shortName })

        val receivers = pi.receivers.orEmpty().map {
            AppComponentInfo(it.name.substringAfterLast('.'), it.name, it.exported)
        }.sortedWith(compareByDescending<AppComponentInfo> { it.isExported }.thenBy { it.shortName })

        val providers = pi.providers.orEmpty().map {
            AppComponentInfo(it.name.substringAfterLast('.'), it.name, it.exported)
        }.sortedWith(compareByDescending<AppComponentInfo> { it.isExported }.thenBy { it.shortName })

        val isSys = ((ai?.flags ?: 0) and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0

        val manifestXml = buildManifestXml(
            packageName = packageName,
            versionName = pi.versionName.orEmpty(),
            versionCode = versionCode,
            minSdk = minSdk,
            targetSdk = targetSdk,
            permissions = reqPerms.toList(),
            activities = activities,
            services = services,
            receivers = receivers,
            providers = providers
        )

        AppDetailInfo(
            packageName = packageName,
            label = label,
            versionName = pi.versionName.orEmpty().ifBlank { "—" },
            versionCode = versionCode,
            targetSdk = targetSdk,
            minSdk = minSdk,
            installerType = installerType,
            installerLabel = installerLabel,
            installedAtMs = pi.firstInstallTime,
            updatedAtMs = pi.lastUpdateTime,
            uid = ai?.uid ?: 0,
            batteryOptimized = batteryOptimized,
            appBytes = appBytes,
            dataBytes = dataBytes,
            cacheBytes = cacheBytes,
            sourceDir = ai?.sourceDir,
            isSystemApp = isSys,
            permissions = permList,
            activities = activities,
            services = services,
            receivers = receivers,
            providers = providers,
            manifestXml = manifestXml
        )
    }.getOrNull()

    private fun buildManifestXml(
        packageName: String,
        versionName: String,
        versionCode: Long,
        minSdk: Int,
        targetSdk: Int,
        permissions: List<String>,
        activities: List<AppComponentInfo>,
        services: List<AppComponentInfo>,
        receivers: List<AppComponentInfo>,
        providers: List<AppComponentInfo>
    ): String = buildString {
        appendLine("<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\"")
        appendLine("    android:versionCode=\"$versionCode\"")
        appendLine("    android:versionName=\"$versionName\"")
        appendLine("    package=\"$packageName\">")
        appendLine("  <uses-sdk")
        appendLine("      android:minSdkVersion=\"$minSdk\"")
        appendLine("      android:targetSdkVersion=\"$targetSdk\" />")
        permissions.forEach { p ->
            appendLine("  <uses-permission android:name=\"$p\" />")
        }
        appendLine("  <application>")
        activities.forEach { a ->
            appendLine("    <activity android:name=\"${a.fullName}\" android:exported=\"${a.isExported}\" />")
        }
        services.forEach { s ->
            appendLine("    <service android:name=\"${s.fullName}\" android:exported=\"${s.isExported}\" />")
        }
        receivers.forEach { r ->
            appendLine("    <receiver android:name=\"${r.fullName}\" android:exported=\"${r.isExported}\" />")
        }
        providers.forEach { p ->
            appendLine("    <provider android:name=\"${p.fullName}\" android:exported=\"${p.isExported}\" />")
        }
        appendLine("  </application>")
        appendLine("</manifest>")
    }
}
