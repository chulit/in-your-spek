package id.yourspec.app.data.util

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings

/**
 * Dynamically resolves the phone's commercial/marketing name (e.g. "POCO X8 Pro Max",
 * "Galaxy S24 Ultra") across OEM ROMs instead of showing raw model codes (e.g. "2602BPC18G").
 */
object DeviceNameResolver {

    private val marketNameProperties = listOf(
        "ro.product.marketname",
        "ro.product.odm.marketname",
        "ro.product.vendor.marketname",
        "ro.product.system.marketname",
        "ro.product.system_ext.marketname",
        "ro.product.product.marketname",
        "ro.vendor.oplus.market.name",
        "ro.oppo.market.name",
        "ro.vivo.market.name",
        "ro.config.marketing_name",
        "ro.product.display"
    )

    fun resolveMarketName(context: Context): String {
        for (prop in marketNameProperties) {
            val value = readSystemProperty(prop)
            if (isUsefulName(value)) {
                return value!!.trim()
            }
        }

        val settingsName = runCatching {
            Settings.Global.getString(context.contentResolver, "device_name")
        }.getOrNull()
        if (isUsefulName(settingsName)) {
            return settingsName!!.trim()
        }

        return Build.MODEL?.trim().orEmpty()
    }

    internal fun isUsefulName(value: String?): Boolean {
        val cleaned = value?.trim().orEmpty()
        if (cleaned.isBlank()) return false
        val lower = cleaned.lowercase()
        if (lower == "unknown" || lower == "null" || lower == "n/a") return false
        return true
    }

    @SuppressLint("PrivateApi")
    private fun readSystemProperty(key: String): String? = runCatching {
        val sp = Class.forName("android.os.SystemProperties")
        val get = sp.getMethod("get", String::class.java)
        (get.invoke(null, key) as? String)?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull()
}
