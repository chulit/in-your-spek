package id.yourspec.app.data.datasource

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import id.yourspec.app.data.model.NetworkInfo
import id.yourspec.app.data.model.SimCardInfo
import id.yourspec.app.data.model.SimProfileInfo
import java.net.Inet4Address
import java.net.Inet6Address
import java.util.Locale

class NetworkDataSource(private val context: Context) {

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    fun readNetworkInfo(): NetworkInfo {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val pm = context.packageManager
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

        // Find dedicated Wi-Fi and Cellular networks even when both are active simultaneously
        val allNetworks = runCatching { cm.allNetworks }.getOrDefault(emptyArray())
        val wifiNetwork = allNetworks.firstOrNull { net ->
            cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
        val mobileNetwork = allNetworks.firstOrNull { net ->
            cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        }

        val wifiLinkProps = wifiNetwork?.let { runCatching { cm.getLinkProperties(it) }.getOrNull() }
        val mobileLinkProps = mobileNetwork?.let { runCatching { cm.getLinkProperties(it) }.getOrNull() }
        val mobileCaps = mobileNetwork?.let { runCatching { cm.getNetworkCapabilities(it) }.getOrNull() }

        // Wi-Fi info & DHCP (check both NetworkCapabilities.transportInfo on API 31+ and WifiManager.connectionInfo)
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val wifiConnected = wifiNetwork != null
        val wifiCaps = wifiNetwork?.let { runCatching { cm.getNetworkCapabilities(it) }.getOrNull() }
        val capsWifiInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (wifiCaps?.transportInfo as? android.net.wifi.WifiInfo)
                ?: (caps?.transportInfo as? android.net.wifi.WifiInfo)
        } else null
        val wmWifiInfo = if (wifiConnected) runCatching { wm.connectionInfo }.getOrNull() else null
        val wifiInfo = capsWifiInfo ?: wmWifiInfo
        val cleanSsid = sequenceOf(capsWifiInfo?.ssid, wmWifiInfo?.ssid)
            .mapNotNull { it?.trim('"') }
            .firstOrNull { it.isNotBlank() && it != "<unknown ssid>" }
        val bssid = sequenceOf(capsWifiInfo?.bssid, wmWifiInfo?.bssid)
            .mapNotNull { it }
            .firstOrNull { it.isNotBlank() && it != "02:00:00:00:00:00" }
        val rssi = (capsWifiInfo?.rssi?.takeIf { it != -127 }) ?: wmWifiInfo?.rssi?.takeIf { it != -127 }
        val freq = (capsWifiInfo?.frequency?.takeIf { it > 0 }) ?: wmWifiInfo?.frequency?.takeIf { it > 0 }
        val channel = freq?.let { frequencyToChannel(it) }
        val signalPct = rssi?.let { levelDbm ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching { wm.calculateSignalLevel(levelDbm) * 20 }.getOrElse { rssiToPercent(levelDbm) }
            } else {
                rssiToPercent(levelDbm)
            }
        }
        val wifiStandard = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wifiInfo != null) {
            when (wifiInfo.wifiStandard) {
                ScanResult.WIFI_STANDARD_LEGACY -> "Wi-Fi 1–3 (802.11a/b/g)"
                ScanResult.WIFI_STANDARD_11N -> "Wi-Fi 4 (802.11n)"
                ScanResult.WIFI_STANDARD_11AC -> "Wi-Fi 5 (802.11ac)"
                ScanResult.WIFI_STANDARD_11AX -> "Wi-Fi 6 (802.11ax)"
                ScanResult.WIFI_STANDARD_11AD -> "WiGig (802.11ad)"
                7 -> "Wi-Fi 7 (802.11be)"
                else -> null
            }
        } else null

        val dhcp = if (wifiConnected) runCatching { wm.dhcpInfo }.getOrNull() else null
        val dhcpServer = dhcp?.serverAddress?.takeIf { it != 0 }?.let { intToIpv4(it) }
        val wifiGateway = dhcp?.gateway?.takeIf { it != 0 }?.let { intToIpv4(it) }
            ?: wifiLinkProps?.routes?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }?.gateway?.hostAddress
        val wifiIpv4Link = wifiLinkProps?.linkAddresses?.firstOrNull { it.address is Inet4Address }
        val wifiSubnet = dhcp?.netmask?.takeIf { it != 0 }?.let { intToIpv4(it) }
            ?: wifiIpv4Link?.prefixLength?.let { prefixToNetmask(it) }
        val wifiDns = wifiLinkProps?.dnsServers?.mapNotNull { it.hostAddress?.substringBefore("%") }
            ?.distinct()
            ?: listOfNotNull(
                dhcp?.dns1?.takeIf { it != 0 }?.let { intToIpv4(it) },
                dhcp?.dns2?.takeIf { it != 0 }?.let { intToIpv4(it) }
            )
        val wifiIpv4 = wifiIpv4Link?.address?.hostAddress
            ?: dhcp?.ipAddress?.takeIf { it != 0 }?.let { intToIpv4(it) }
        val wifiIpv6 = wifiLinkProps?.linkAddresses
            ?.firstOrNull { it.address is Inet6Address }
            ?.address?.hostAddress?.substringBefore("%")

        // Wi-Fi Hardware capabilities
        val wifi5Ghz = runCatching { wm.is5GHzBandSupported }.getOrDefault(false)
        val wifi6Ghz = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { wm.is6GHzBandSupported }.getOrDefault(false)
        } else false
        val wifiDirect = pm.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)
        val wifiAware = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            pm.hasSystemFeature(PackageManager.FEATURE_WIFI_AWARE)
        } else false
        val wifiPasspoint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            pm.hasSystemFeature(PackageManager.FEATURE_WIFI_PASSPOINT)
        } else false
        val supportedStandards = buildList {
            add("b/a/g/n")
            if (wifi5Ghz) add("ac")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) add("ax")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && wifi6Ghz) add("be")
        }.joinToString("/", prefix = "802.11 ")

        // Telephony / Mobile info (prefer default data SIM so Dual-SIM fallback shows SIM 2 XL when active)
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val defaultDataSubId = runCatching {
            SubscriptionManager.getDefaultDataSubscriptionId()
        }.getOrDefault(SubscriptionManager.INVALID_SUBSCRIPTION_ID)
        val defaultDataTm = if (defaultDataSubId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
            runCatching { tm.createForSubscriptionId(defaultDataSubId) }.getOrNull() ?: tm
        } else {
            tm
        }
        val operator = runCatching { defaultDataTm.networkOperatorName }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: runCatching { tm.networkOperatorName }.getOrNull()?.takeIf { it.isNotBlank() }
        val country = runCatching { defaultDataTm.networkCountryIso }.getOrNull()?.uppercase(Locale.US)?.takeIf { it.isNotBlank() }
            ?: runCatching { tm.networkCountryIso }.getOrNull()?.uppercase(Locale.US)?.takeIf { it.isNotBlank() }
        val isRoaming = runCatching { defaultDataTm.isNetworkRoaming }
            .getOrDefault(runCatching { tm.isNetworkRoaming }.getOrDefault(false))
        val phoneCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { tm.activeModemCount }.getOrDefault(1)
        } else {
            runCatching { tm.phoneCount }.getOrDefault(1)
        }
        val phoneType = when (runCatching { tm.phoneType }.getOrDefault(TelephonyManager.PHONE_TYPE_NONE)) {
            TelephonyManager.PHONE_TYPE_GSM -> "GSM"
            TelephonyManager.PHONE_TYPE_CDMA -> "CDMA"
            TelephonyManager.PHONE_TYPE_SIP -> "SIP"
            else -> "None"
        }
        val esimSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY_EUICC)
        } else false

        val mobileIpv4Link = mobileLinkProps?.linkAddresses?.firstOrNull { it.address is Inet4Address }
        val mobileIpv4 = mobileIpv4Link?.address?.hostAddress
        val mobileSubnet = mobileIpv4Link?.prefixLength?.let { prefixToNetmask(it) }
        val mobileIpv6 = mobileLinkProps?.linkAddresses
            ?.firstOrNull { it.address is Inet6Address }
            ?.address?.hostAddress?.substringBefore("%")
        val mobileDns = mobileLinkProps?.dnsServers
            ?.mapNotNull { it.hostAddress?.substringBefore("%") }
            ?.distinct()
            ?: emptyList()
        val mobileLinkSpeedMbps = mobileCaps?.linkDownstreamBandwidthKbps
            ?.takeIf { it > 0 }
            ?.let { it / 1000f }

        // Mobile signal strength (Android 9+ cellSignalStrengths, no location permission needed on most devices)
        var mobileDbm: Int? = null
        var mobileAsu: Int? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val first = tm.signalStrength?.cellSignalStrengths?.firstOrNull()
                if (first != null && first.dbm != Int.MAX_VALUE) {
                    mobileDbm = first.dbm
                    mobileAsu = first.asuLevel.takeIf { it in 0..99 }
                }
            }
        }

        // Subscriptions / Dual SIM
        val simCards = mutableListOf<SimCardInfo>()
        val simProfiles = mutableListOf<SimProfileInfo>()
        val activeSubIds = mutableSetOf<Int>()
        val seenProfileIds = mutableSetOf<Int>()
        var defaultDataSim: String? = null
        var defaultVoiceSim: String? = null
        var defaultSmsSim: String? = null
        var activeDataOperator: String? = null
        var activeDataCountry: String? = null
        var activeDataRoaming: Boolean? = null

        runCatching {
            val sm = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
            val subs = sm.activeSubscriptionInfoList.orEmpty().sortedBy { it.simSlotIndex }
            val dataSubId = SubscriptionManager.getDefaultDataSubscriptionId()
            val voiceSubId = SubscriptionManager.getDefaultVoiceSubscriptionId()
            val smsSubId = SubscriptionManager.getDefaultSmsSubscriptionId()

            subs.forEach { sub ->
                activeSubIds.add(sub.subscriptionId)
                val carrierName = sub.carrierName?.toString()?.takeIf { it.isNotBlank() }
                    ?: sub.displayName?.toString().orEmpty().ifBlank { "Carrier" }
                val slotNum = sub.simSlotIndex + 1
                if (sub.subscriptionId == dataSubId) {
                    val dataTm = runCatching { tm.createForSubscriptionId(sub.subscriptionId) }.getOrNull()
                    activeDataOperator = dataTm?.networkOperatorName?.takeIf { it.isNotBlank() } ?: carrierName
                    activeDataCountry = dataTm?.networkCountryIso?.uppercase(Locale.US)?.takeIf { it.isNotBlank() }
                    activeDataRoaming = runCatching { dataTm?.isNetworkRoaming }.getOrNull()
                }
                val label = "SIM $slotNum ($carrierName)"
                if (sub.subscriptionId == dataSubId) defaultDataSim = label
                if (sub.subscriptionId == voiceSubId) defaultVoiceSim = label
                if (sub.subscriptionId == smsSubId) defaultSmsSim = label

                val isEmbedded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    runCatching { sub.isEmbedded }.getOrDefault(false)
                } else false

                if (seenProfileIds.add(sub.subscriptionId)) {
                    simProfiles.add(
                        SimProfileInfo(
                            displayName = carrierName,
                            stateLabel = "SIM $slotNum",
                            isActive = true,
                            isEmbedded = isEmbedded
                        )
                    )
                }

                val subTm = runCatching { tm.createForSubscriptionId(sub.subscriptionId) }.getOrDefault(tm)
                val mccMnc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    "${sub.mccString.orEmpty()}${sub.mncString.orEmpty()}".ifBlank { "—" }
                } else {
                    String.format(Locale.US, "%d%02d", sub.mcc, sub.mnc)
                }
                val netTypeStr = runCatching {
                    mapNetworkType(subTm.dataNetworkType)
                }.getOrDefault("Restricted")

                simCards.add(
                    SimCardInfo(
                        slotIndex = slotNum,
                        state = "Ready",
                        carrier = carrierName,
                        operatorCode = mccMnc,
                        countryIso = sub.countryIso?.uppercase(Locale.US)?.ifBlank { "—" } ?: "—",
                        isRoaming = sub.dataRoaming == SubscriptionManager.DATA_ROAMING_ENABLE,
                        networkType = netTypeStr
                    )
                )
            }

            // Collect disabled / inactive eSIM & SIM profiles
            val extraSubs = mutableListOf<android.telephony.SubscriptionInfo>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { extraSubs.addAll(sm.accessibleSubscriptionInfoList.orEmpty()) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                runCatching {
                    @Suppress("UNCHECKED_CAST")
                    val allMethod = sm.javaClass.getMethod("getAllSubscriptionInfoList")
                    val allList = allMethod.invoke(sm) as? List<android.telephony.SubscriptionInfo>
                    if (allList != null) extraSubs.addAll(allList)
                }
            }
            extraSubs.forEach { sub ->
                if (sub.subscriptionId in activeSubIds) return@forEach
                if (!seenProfileIds.add(sub.subscriptionId)) return@forEach
                val name = sub.displayName?.toString()?.takeIf { it.isNotBlank() }
                    ?: sub.carrierName?.toString()?.takeIf { it.isNotBlank() }
                    ?: "SIM Profile"
                val isEmbedded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    runCatching { sub.isEmbedded }.getOrDefault(true)
                } else true
                simProfiles.add(
                    SimProfileInfo(
                        displayName = name,
                        stateLabel = "Disabled",
                        isActive = false,
                        isEmbedded = isEmbedded
                    )
                )
            }
        }

        // Graceful fallback if READ_PHONE_STATE is not granted
        if (simCards.isEmpty() && !operator.isNullOrBlank()) {
            simCards.add(
                SimCardInfo(
                    slotIndex = 1,
                    state = if (runCatching { defaultDataTm.simState }.getOrDefault(0) == TelephonyManager.SIM_STATE_READY) "Ready" else "Unknown",
                    carrier = operator,
                    operatorCode = runCatching { defaultDataTm.networkOperator }.getOrNull()?.takeIf { it.isNotBlank() } ?: "—",
                    countryIso = country ?: "—",
                    isRoaming = isRoaming,
                    networkType = runCatching { mapNetworkType(defaultDataTm.networkType) }.getOrDefault("Restricted")
                )
            )
        }

        // Sort: disabled first (matching reference screenshot), then active SIM 1 / SIM 2
        val orderedProfiles = simProfiles.sortedWith(
            compareBy<SimProfileInfo> { if (it.isActive) 1 else 0 }.thenBy { it.stateLabel }
        )

        return NetworkInfo(
            isConnected = isConnected,
            transportType = transport,
            ipv4Addresses = ipv4,
            ipv6Addresses = ipv6,
            wifiSsid = cleanSsid,
            wifiRssiDbm = rssi,
            wifiLinkSpeedMbps = wifiInfo?.linkSpeed?.takeIf { it > 0 },
            wifiFrequencyMhz = freq,
            operatorName = activeDataOperator ?: operator,
            countryIso = activeDataCountry ?: country,
            isRoaming = activeDataRoaming ?: isRoaming,
            isMetered = isMetered,
            wifiConnected = wifiConnected,
            wifiBssid = bssid,
            wifiChannel = channel,
            wifiStandard = wifiStandard,
            wifiSignalPercent = signalPct,
            wifiDhcpServer = dhcpServer,
            wifiGateway = wifiGateway,
            wifiSubnetMask = wifiSubnet,
            wifiDnsList = wifiDns,
            wifiIpv4 = wifiIpv4,
            wifiIpv6 = wifiIpv6,
            wifiSupportedStandards = supportedStandards,
            wifiDirectSupported = wifiDirect,
            wifiAwareSupported = wifiAware,
            wifiPasspointSupported = wifiPasspoint,
            wifi5GhzSupported = wifi5Ghz,
            wifi6GhzSupported = wifi6Ghz,
            isDualSim = phoneCount > 1 || simCards.size > 1,
            phoneType = phoneType,
            esimSupported = esimSupported,
            mobileConnected = mobileNetwork != null,
            mobileLinkSpeedMbps = mobileLinkSpeedMbps,
            mobileInterface = mobileLinkProps?.interfaceName,
            mobileDnsList = mobileDns,
            mobileSubnetMask = mobileSubnet,
            mobileIpv4 = mobileIpv4,
            mobileIpv6 = mobileIpv6,
            mobileSignalDbm = mobileDbm,
            mobileSignalAsu = mobileAsu,
            defaultDataSim = defaultDataSim,
            defaultVoiceSim = defaultVoiceSim,
            defaultSmsSim = defaultSmsSim,
            simCards = simCards,
            hasPhonePermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_STATE
            ) == PackageManager.PERMISSION_GRANTED,
            simProfiles = orderedProfiles
        )
    }

    private fun intToIpv4(ip: Int): String = String.format(
        Locale.US,
        "%d.%d.%d.%d",
        ip and 0xff,
        ip shr 8 and 0xff,
        ip shr 16 and 0xff,
        ip shr 24 and 0xff
    )

    private fun prefixToNetmask(prefix: Int): String {
        val mask = if (prefix <= 0) 0 else -1 shl (32 - prefix)
        return String.format(
            Locale.US,
            "%d.%d.%d.%d",
            mask ushr 24 and 0xff,
            mask ushr 16 and 0xff,
            mask ushr 8 and 0xff,
            mask and 0xff
        )
    }

    private fun frequencyToChannel(freqMhz: Int): Int? = when (freqMhz) {
        2484 -> 14
        in 2412..2472 -> (freqMhz - 2407) / 5
        in 5160..5885 -> (freqMhz - 5000) / 5
        in 5955..7115 -> (freqMhz - 5950) / 5
        else -> null
    }

    private fun rssiToPercent(rssi: Int): Int {
        return when {
            rssi <= -100 -> 0
            rssi >= -50 -> 100
            else -> 2 * (rssi + 100)
        }.coerceIn(0, 100)
    }

    @Suppress("DEPRECATION")
    private fun mapNetworkType(type: Int): String = when (type) {
        TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
        TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE"
        TelephonyManager.NETWORK_TYPE_HSPAP -> "HSPA+"
        TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_HSDPA,
        TelephonyManager.NETWORK_TYPE_HSUPA -> "3G HSPA"
        TelephonyManager.NETWORK_TYPE_UMTS -> "3G UMTS"
        TelephonyManager.NETWORK_TYPE_EDGE -> "2G EDGE"
        TelephonyManager.NETWORK_TYPE_GPRS -> "2G GPRS"
        else -> "Unknown"
    }
}
