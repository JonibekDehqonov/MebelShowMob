package com.mebelshow.core.infrastructure.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.mebelshow.core.domain.Connectivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Сеть считается рабочей, только когда система проверила выход в интернет:
 * Wi-Fi без интернета или страница входа в кафе — это ещё не связь.
 */
internal class AndroidConnectivity(context: Context) : Connectivity {
    private val manager = context.getSystemService(ConnectivityManager::class.java)
    private val online = MutableStateFlow(manager.getNetworkCapabilities(manager.activeNetwork).hasInternet())

    override val isOnline: StateFlow<Boolean> = online.asStateFlow()

    init {
        // Живёт всё время работы приложения, поэтому отписываться не нужно.
        manager.registerDefaultNetworkCallback(
            object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    online.value = capabilities.hasInternet()
                }

                override fun onLost(network: Network) {
                    online.value = false
                }
            },
        )
    }
}

private fun NetworkCapabilities?.hasInternet(): Boolean =
    this != null &&
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
