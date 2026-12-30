package id.yourspec.app.data.datasource

import android.content.Context
import android.net.ConnectivityManager
import id.yourspec.app.data.model.LanHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Discovers active hosts on the local IPv4 Wi-Fi/Ethernet subnet without root.
 * Uses bounded concurrency so scans finish quickly without exhausting sockets.
 */
class NetworkMapperDataSource(private val context: Context) {

    suspend fun scanLocalSubnet(maxHosts: Int = 64): List<LanHost> = withContext(Dispatchers.IO) {
        val localIp = getLocalIpv4() ?: return@withContext emptyList()
        val prefix = localIp.substringBeforeLast(".")
        val semaphore = Semaphore(16)

        coroutineScope {
            val targets = (1..maxHosts).map { "$prefix.$it" }
            targets.map { ip ->
                async {
                    semaphore.withPermit {
                        if (ip == localIp) {
                            LanHost(ip, "This Device", isSelf = true, openPortHint = null)
                        } else {
                            probeHost(ip)
                        }
                    }
                }
            }.awaitAll().filterNotNull()
        }
    }

    private fun probeHost(ip: String): LanHost? {
        val commonPorts = listOf(80, 443, 53, 8080, 22)
        val openPort = commonPorts.firstOrNull { port ->
            runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(ip, port), 160)
                    true
                }
            }.getOrDefault(false)
        }
        val reachable = openPort != null || runCatching {
            InetAddress.getByName(ip).isReachable(180)
        }.getOrDefault(false)

        if (!reachable) return null
        val hostname = runCatching {
            InetAddress.getByName(ip).canonicalHostName
        }.getOrDefault(ip).let { if (it == ip) "LAN Device" else it }

        return LanHost(
            ipAddress = ip,
            hostname = hostname,
            isSelf = false,
            openPortHint = openPort
        )
    }

    private fun getLocalIpv4(): String? = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val linkProps = cm.activeNetwork?.let { cm.getLinkProperties(it) } ?: return null
        linkProps.linkAddresses
            .map { it.address }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { !it.isLoopbackAddress }
            ?.hostAddress
    }.getOrNull()
}
