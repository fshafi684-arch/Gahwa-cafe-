package com.example.data.wifi

enum class WifiSyncRole {
  STANDALONE,
  HOST,     // Device acts as the local WiFi server (Kitchen/Manager or designated hub)
  CLIENT    // Device connects to the host over WiFi (Waiter handhelds or other screens)
}

data class WifiSyncState(
  val role: WifiSyncRole = WifiSyncRole.STANDALONE,
  val isConnected: Boolean = false,
  val localIp: String = "127.0.0.1",
  val hostIp: String = "",
  val port: Int = 8080,
  val connectedClientsCount: Int = 0,
  val syncMessage: String = "WiFi አልተገናኘም",
  val lastSyncTimestamp: Long? = null,
  val wifiSsid: String = "WiFi",
  val isSearching: Boolean = false,
  val pendingSyncCount: Int = 0
)

data class WifiSyncPayload(
  val timestamp: Long,
  val hostName: String,
  val ordersJson: String,
  val tablesJson: String,
  val waitersJson: String,
  val menuItemsJson: String
)
