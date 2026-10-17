package com.example.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Monitors network availability in real-time using Android's ConnectivityManager.NetworkCallback.
 * Emits true when an active internet-capable network is connected, and false when disconnected.
 */
class NetworkConnectivityMonitor(context: Context) {
  private val TAG = "NetworkMonitor"
  private val connectivityManager = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

  private val _isConnected = MutableStateFlow(checkInitialConnectivity())
  val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

  private var networkCallback: ConnectivityManager.NetworkCallback? = null

  private fun checkInitialConnectivity(): Boolean {
    val cm = connectivityManager ?: return false
    val activeNetwork = cm.activeNetwork ?: return false
    val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }

  fun startMonitoring(onNetworkRestored: (() -> Unit)? = null) {
    val cm = connectivityManager ?: return
    if (networkCallback != null) return

    val request = NetworkRequest.Builder()
      .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      .build()

    val callback = object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        Log.d(TAG, "Network became available")
        val wasDisconnected = !_isConnected.value
        _isConnected.value = true
        if (wasDisconnected) {
          onNetworkRestored?.invoke()
        }
      }

      override fun onLost(network: Network) {
        Log.d(TAG, "Network lost")
        _isConnected.value = checkInitialConnectivity()
      }

      override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
        val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val wasDisconnected = !_isConnected.value
        _isConnected.value = hasInternet
        if (wasDisconnected && hasInternet) {
          onNetworkRestored?.invoke()
        }
      }
    }

    try {
      cm.registerNetworkCallback(request, callback)
      networkCallback = callback
    } catch (e: Exception) {
      Log.w(TAG, "Failed to register network callback: ${e.message}")
    }
  }

  fun stopMonitoring() {
    val cm = connectivityManager ?: return
    networkCallback?.let {
      try {
        cm.unregisterNetworkCallback(it)
      } catch (e: Exception) {
        Log.w(TAG, "Error unregistering network callback: ${e.message}")
      }
      networkCallback = null
    }
  }
}
