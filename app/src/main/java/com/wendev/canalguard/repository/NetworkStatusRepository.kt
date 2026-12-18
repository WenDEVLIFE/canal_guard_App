package com.wendev.canalguard.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/** Repository boundary for checking current network availability. */
interface NetworkStatusRepository {
    /** Returns true when an active network reports internet capability. */
    fun isOnline(): Boolean
}

class AndroidNetworkStatusRepository(context: Context) : NetworkStatusRepository {
    private val connectivityManager: ConnectivityManager? =
        context.applicationContext.getSystemService(ConnectivityManager::class.java)

    override fun isOnline(): Boolean {
        val manager = connectivityManager ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
