package id.devspec.app.data.datasource

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.telephony.TelephonyManager
import id.devspec.app.data.model.NetworkInfo
import java.net.Inet4Address
import java.net.Inet6Address

class NetworkDataSource(private val context: Context) {

    @Suppress("DEPRECATION")
    fun readNetworkInfo(): NetworkInfo {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val linkProps = activeNetwork?.let { cm.getLinkProperties(it) }

        val ipv4 = mutableListOf<String>()
        val ipv6 = mutableListOf<String>()
        linkProps?.linkAddresses?.forEach { linkAddr ->
            val addr = linkAddr.address
            when (addr) {
                is Inet4Address -> addr.hostAddress?.let { ipv4.add(it) }
                is Inet6Address -> addr.hostAddress?.substringBefore("%")?.let { ipv6.add(it) }
            }
        }

        val transport = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
            else -> "Other"
        }

        val isConnected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val isMetered = cm.isActiveNetworkMetered

        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val wifiInfo = if (transport == "Wi-Fi") runCatching { wm.connectionInfo }.getOrNull() else null
        val rawSsid = wifiInfo?.ssid?.trim('"')
        val cleanSsid = rawSsid?.takeIf { it.isNotBlank() && it != "<unknown ssid>" }

        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val operator = runCatching { tm.networkOperatorName }.getOrNull()?.takeIf { it.isNotBlank() }
        val country = runCatching { tm.networkCountryIso }.getOrNull()?.uppercase()?.takeIf { it.isNotBlank() }
        val isRoaming = runCatching { tm.isNetworkRoaming }.getOrDefault(false)

        return NetworkInfo(
            isConnected = isConnected,
            transportType = transport,
            ipv4Addresses = ipv4,
            ipv6Addresses = ipv6,
            wifiSsid = cleanSsid,
            wifiRssiDbm = wifiInfo?.rssi?.takeIf { it != -127 },
            wifiLinkSpeedMbps = wifiInfo?.linkSpeed?.takeIf { it > 0 },
            wifiFrequencyMhz = wifiInfo?.frequency?.takeIf { it > 0 },
            operatorName = operator,
            countryIso = country,
            isRoaming = isRoaming,
            isMetered = isMetered
        )
    }
}
