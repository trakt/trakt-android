package tv.trakt.trakt.common.helpers.extensions

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
import android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED

/**
 * Checks if the device has a network connection with validated internet access.
 */
fun Context.isOnline(): Boolean {
    val connectivityManager = getSystemService(ConnectivityManager::class.java) ?: return false
    return connectivityManager.isOnline()
}

@SuppressLint("MissingPermission")
fun ConnectivityManager.isOnline(): Boolean {
    val capabilities = getNetworkCapabilities(activeNetwork) ?: return false
    return capabilities.hasValidatedInternet()
}

fun NetworkCapabilities.hasValidatedInternet(): Boolean {
    return hasCapability(NET_CAPABILITY_INTERNET) &&
        hasCapability(NET_CAPABILITY_VALIDATED)
}

/**
 * Checks if the active network is metered (usually mobile data), where large downloads may cost the user.
 */
@SuppressLint("MissingPermission")
fun Context.isOnMeteredNetwork(): Boolean {
    val connectivityManager = getSystemService(ConnectivityManager::class.java) ?: return false
    return connectivityManager.isActiveNetworkMetered
}
