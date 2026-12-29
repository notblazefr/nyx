package com.nyx.assistant.ui

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Read-only network observation for presentation. This does not alter the
 * AssistantUiState contract or claim that a configured AI provider exists.
 */
internal fun ConnectivityManager.observeInternetAvailability(): Flow<Boolean> =
    callbackFlow {
        fun hasInternet(): Boolean {
            val network = activeNetwork ?: return false
            val capabilities = getNetworkCapabilities(network) ?: return false
            return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(hasInternet())
            }

            override fun onLost(network: Network) {
                trySend(hasInternet())
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                trySend(hasInternet())
            }
        }

        trySend(hasInternet())
        runCatching { registerDefaultNetworkCallback(callback) }
        awaitClose { runCatching { unregisterNetworkCallback(callback) } }
    }.distinctUntilChanged()
