package id.yourspec.app.data.datasource

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import id.yourspec.app.data.model.ShizukuStatus

/**
 * Safely checks whether Shizuku is installed so YourSpec can surface readiness
 * for privileged reads on non-rooted Android devices.
 */
object ShizukuHelper {

    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    fun checkStatus(context: Context): ShizukuStatus {
        val pm = context.packageManager
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(SHIZUKU_PACKAGE, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(SHIZUKU_PACKAGE, 0)
            }
        }.getOrNull()

        return if (pkgInfo != null) {
            ShizukuStatus(
                isInstalled = true,
                versionName = pkgInfo.versionName,
                note = "Shizuku installed — privileged shell bridge available once started."
            )
        } else {
            ShizukuStatus(
                isInstalled = false,
                versionName = null,
                note = "Not installed (optional). Install Shizuku to unlock restricted sysfs data without root."
            )
        }
    }
}
