package com.ag.sampleadsfirstflow.utils.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

private const val PROBE_HOST = "8.8.8.8"
private const val PROBE_PORT = 53
private const val PROBE_TIMEOUT_MS = 1_500

/**
 * Quick synchronous check: the default network reaches the internet (VALIDATED).
 *
 * A VPN keeps VALIDATED for a while after the network underneath is gone, so while on VPN at least
 * one validated non-VPN network is required as well.
 *
 * @param lost network reported by `onLost`; the system may still report it, even as the active
 * and validated one, for a moment.
 */
fun Context.isInternetAvailable(lost: Network? = null): Boolean {
    val cm = connectivityManager
    val active = cm.activeNetwork ?: return false
    // A replacement network, if any, is delivered by the next callback.
    if (active == lost) return false
    val caps = cm.getNetworkCapabilities(active) ?: return false
    if (!caps.hasValidatedInternet()) return false
    if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return true
    return cm.hasValidatedRealNetwork(lost)
}

/**
 * [isInternetAvailable] plus, on VPN only, a TCP probe to make sure the tunnel carries traffic.
 * Use it where the answer gates a whole flow (splash).
 */
suspend fun Context.hasInternetAccess(): Boolean {
    if (!isInternetAvailable()) return false
    if (!isOnVpn()) return true
    return withContext(Dispatchers.IO) {
        runCatching {
            Socket().use { it.connect(InetSocketAddress(PROBE_HOST, PROBE_PORT), PROBE_TIMEOUT_MS) }
        }.isSuccess
    }
}

/** Confirms a network that has just come back: VALIDATED may lag and a VPN may not be up yet. */
suspend fun Context.hasInternetAccessWithRetry(
    attempts: Int = 3,
    intervalMs: Long = 300L,
): Boolean {
    repeat(attempts) { attempt ->
        if (hasInternetAccess()) return true
        if (attempt < attempts - 1) delay(intervalMs)
    }
    return false
}

private val Context.connectivityManager: ConnectivityManager
    get() = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

private fun Context.isOnVpn(): Boolean {
    val cm = connectivityManager
    val active = cm.activeNetwork ?: return false
    return cm.getNetworkCapabilities(active)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
}

@Suppress("DEPRECATION") // allNetworks is the only way to answer synchronously
private fun ConnectivityManager.hasValidatedRealNetwork(lost: Network?): Boolean =
    allNetworks.any { network ->
        val caps = if (network == lost) null else getNetworkCapabilities(network)
        caps != null &&
            !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) &&
            caps.hasValidatedInternet()
    }

private fun NetworkCapabilities.hasValidatedInternet(): Boolean =
    hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
