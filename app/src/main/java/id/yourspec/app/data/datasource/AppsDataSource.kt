package id.yourspec.app.data.datasource

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import id.yourspec.app.data.model.AppItem

class AppsDataSource(private val context: Context) {

    @Suppress("DEPRECATION")
    fun listInstalledApps(): List<AppItem> {
        val pm = context.packageManager
        val flags = PackageManager.GET_PERMISSIONS
        val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getInstalledPackages(flags)
        }

        return packages.mapNotNull { pkg ->
            val appInfo = pkg.applicationInfo ?: return@mapNotNull null
            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                .getOrDefault(pkg.packageName)
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkg.longVersionCode
            } else {
                pkg.versionCode.toLong()
            }
            AppItem(
                label = label,
                packageName = pkg.packageName,
                versionName = pkg.versionName ?: "N/A",
                versionCode = versionCode,
                targetSdk = appInfo.targetSdkVersion,
                isSystemApp = isSystem,
                requestedPermissions = pkg.requestedPermissions?.toList() ?: emptyList()
            )
        }.sortedBy { it.label.lowercase() }
    }
}
