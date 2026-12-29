package com.ag.sampleadsfirstflow.utils.network

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Realtime internet status. Every callback is only a hint to re-evaluate [isInternetAvailable],
 * because several networks (Wi-Fi, cellular, VPN) can be up at the same time.
 */
class NetworkConnectivityObserver(private val context: Context) {
    private val cm =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    enum class Status { Available, Unavailable, Lost }

    fun observe(): Flow<Status> = callbackFlow {
        fun newCallback() = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(getCurrentStatus())
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                trySend(getCurrentStatus())
            }

            override fun onLost(network: Network) {
                // Exclude the lost network so a still-VALIDATED VPN is not reported as online.
                trySend(
                    if (context.isInternetAvailable(lost = network)) Status.Available
                    else Status.Lost
                )
            }

            override fun onUnavailable() {
                trySend(Status.Unavailable)
            }
        }

        // Real networks (a default NetworkRequest leaves VPNs out).
        val networkCallback = newCallback()
        // The default network, VPN included: reports a VPN (re)connecting or being validated.
        val defaultCallback = newCallback()
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        cm.registerNetworkCallback(request, networkCallback)
        cm.registerDefaultNetworkCallback(defaultCallback)
        trySend(getCurrentStatus())
        awaitClose {
            cm.unregisterNetworkCallback(networkCallback)
            cm.unregisterNetworkCallback(defaultCallback)
        }
    }.distinctUntilChanged()
        // A busy collector (VPN probe) only needs the latest status; never drop that one.
        .conflate()

    fun getCurrentStatus(): Status =
        if (context.isInternetAvailable()) Status.Available else Status.Unavailable
}

/**
 * Call from onCreate. Listens only while the screen is STARTED; coming back to the screen delivers
 * the current status immediately.
 */
fun ComponentActivity.observeNetworkConnectivity(
    onNetworkAvailable: () -> Unit,
    onNetworkLost: () -> Unit,
) {
    val observer = NetworkConnectivityObserver(this)
    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.STARTED) {
            observer.observe().collect { status ->
                if (status == NetworkConnectivityObserver.Status.Available) onNetworkAvailable()
                else onNetworkLost()
            }
        }
    }
}

fun Context.openWifiSettings() {
    runCatching { startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
        .onFailure { runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) } }
}
