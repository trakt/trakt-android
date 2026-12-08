package tv.trakt.trakt.common.networking.helpers

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import tv.trakt.trakt.common.helpers.extensions.hasValidatedInternet
import tv.trakt.trakt.common.helpers.extensions.isOnline

class ConnectivityMonitor(
    context: Context,
) {
    private val connectivityManager = requireNotNull(
        context.getSystemService(ConnectivityManager::class.java),
    )

    @SuppressLint("MissingPermission")
    fun observeOnline(): Flow<Boolean> {
        return callbackFlow {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities,
                ) {
                    trySend(networkCapabilities.hasValidatedInternet())
                }

                override fun onLost(network: Network) {
                    trySend(false)
                }
            }

            trySend(connectivityManager.isOnline())
            connectivityManager.registerDefaultNetworkCallback(callback)

            awaitClose {
                connectivityManager.unregisterNetworkCallback(callback)
            }
        }.distinctUntilChanged()
    }
}
