package com.example.data.wifi

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.util.Log
import com.example.model.CafeOrder
import com.example.model.CafeTable
import com.example.model.MenuItem
import com.example.model.OrderItem
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.WaiterProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class WifiSyncService {
  private val TAG = "WifiSyncService"
  private val PORT = 8080
  private val UDP_PORT = 8889

  private val _syncState = MutableStateFlow(WifiSyncState())
  val syncState: StateFlow<WifiSyncState> = _syncState.asStateFlow()

  private val scope = CoroutineScope(Dispatchers.IO + Job())
  private var serverSocket: ServerSocket? = null
  private var serverJob: Job? = null
  private var clientPollJob: Job? = null
  private var udpBroadcastJob: Job? = null

  private val httpClient = OkHttpClient.Builder()
    .connectTimeout(3, TimeUnit.SECONDS)
    .readTimeout(3, TimeUnit.SECONDS)
    .writeTimeout(3, TimeUnit.SECONDS)
    .build()

  // Providers and callbacks to CafeRepository
  var getOrdersProvider: (() -> List<CafeOrder>)? = null
  var getTablesProvider: (() -> List<CafeTable>)? = null
  var getWaitersProvider: (() -> List<WaiterProfile>)? = null
  var getMenuProvider: (() -> List<MenuItem>)? = null

  var onRemoteOrderReceived: ((CafeOrder) -> Unit)? = null
  var onRemoteOrderStatusUpdated: ((orderId: String, status: OrderStatus) -> Unit)? = null
  var onRemoteTableUpdated: ((CafeTable) -> Unit)? = null
  var onRemoteLowStockAlert: ((com.example.model.LowStockAlert) -> Unit)? = null
  var onRemoteFullSyncReceived: ((orders: List<CafeOrder>, tables: List<CafeTable>, waiters: List<WaiterProfile>, menu: List<MenuItem>) -> Unit)? = null

  // Offline queue for orders created when not connected
  private val pendingOrdersQueue = ConcurrentHashMap<String, CafeOrder>()

  fun init(context: Context) {
    updateLocalIp(context)
    loadSavedSettings(context)
  }

  private fun loadSavedSettings(context: Context) {
    try {
      val prefs = context.getSharedPreferences("wifi_sync_prefs", Context.MODE_PRIVATE)
      val savedRole = prefs.getString("role", WifiSyncRole.STANDALONE.name) ?: WifiSyncRole.STANDALONE.name
      val savedHostIp = prefs.getString("host_ip", "") ?: ""

      when (WifiSyncRole.valueOf(savedRole)) {
        WifiSyncRole.HOST -> startHost(context)
        WifiSyncRole.CLIENT -> if (savedHostIp.isNotBlank()) startClient(context, savedHostIp)
        else -> { /* Standalone */ }
      }
    } catch (e: Exception) {
      Log.w(TAG, "Error loading saved sync prefs: ${e.message}")
    }
  }

  private fun saveSettings(context: Context, role: WifiSyncRole, hostIp: String) {
    try {
      val prefs = context.getSharedPreferences("wifi_sync_prefs", Context.MODE_PRIVATE)
      prefs.edit()
        .putString("role", role.name)
        .putString("host_ip", hostIp)
        .apply()
    } catch (e: Exception) {
      Log.w(TAG, "Error saving sync prefs: ${e.message}")
    }
  }

  fun getLocalIpAddress(): String {
    try {
      val interfaces = NetworkInterface.getNetworkInterfaces()
      while (interfaces.hasMoreElements()) {
        val intf = interfaces.nextElement()
        if (intf.isLoopback || !intf.isUp) continue
        val addresses = intf.inetAddresses
        while (addresses.hasMoreElements()) {
          val addr = addresses.nextElement()
          if (!addr.isLoopbackAddress && addr is java.net.Inet4Address) {
            val ip = addr.hostAddress ?: ""
            if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
              return ip
            }
          }
        }
      }
    } catch (e: Exception) {
      Log.e(TAG, "Failed to get local IP: ${e.message}")
    }
    return "127.0.0.1"
  }

  fun updateLocalIp(context: Context) {
    val ip = getLocalIpAddress()
    var ssid = "WiFi Network"
    try {
      val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
      val info = wifiManager?.connectionInfo
      if (info != null && info.ssid != null && info.ssid != "<unknown ssid>") {
        ssid = info.ssid.replace("\"", "")
      }
    } catch (_: Exception) {}

    _syncState.update { it.copy(localIp = ip, wifiSsid = ssid) }
  }

  // ==========================================
  // HOST MODE (Device runs embedded HTTP Server)
  // ==========================================

  fun startHost(context: Context) {
    stopCurrent()
    updateLocalIp(context)
    val ip = getLocalIpAddress()

    saveSettings(context, WifiSyncRole.HOST, ip)

    _syncState.update {
      it.copy(
        role = WifiSyncRole.HOST,
        isConnected = true,
        localIp = ip,
        hostIp = ip,
        syncMessage = "ዋና ሰርቨር (Host) በርቷል፡ $ip:$PORT",
        lastSyncTimestamp = System.currentTimeMillis()
      )
    }

    serverJob = scope.launch(Dispatchers.IO) {
      runServer()
    }

    // Announce presence on WiFi via UDP
    udpBroadcastJob = scope.launch(Dispatchers.IO) {
      runUdpBroadcaster(ip)
    }
  }

  private suspend fun runServer() {
    try {
      serverSocket = ServerSocket().apply {
        reuseAddress = true
        bind(InetSocketAddress(PORT))
      }
      Log.i(TAG, "WiFi HTTP Host started on port $PORT")

      while (scope.isActive && serverSocket?.isClosed == false) {
        try {
          val clientSocket = serverSocket?.accept() ?: break
          scope.launch(Dispatchers.IO) {
            handleClientRequest(clientSocket)
          }
        } catch (e: Exception) {
          if (!scope.isActive) break
        }
      }
    } catch (e: Exception) {
      Log.e(TAG, "Server error: ${e.message}")
      _syncState.update {
        it.copy(
          isConnected = false,
          syncMessage = "ሰርቨር ማስጀመር አልተቻለም: ${e.localizedMessage}"
        )
      }
    }
  }

  private fun handleClientRequest(socket: Socket) {
    try {
      socket.soTimeout = 4000
      val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
      val writer = OutputStreamWriter(socket.getOutputStream())

      val requestLine = reader.readLine() ?: return
      val parts = requestLine.split(" ")
      if (parts.size < 2) return

      val method = parts[0]
      val path = parts[1]

      var contentLength = 0
      var line = reader.readLine()
      while (!line.isNullOrEmpty()) {
        if (line.lowercase().startsWith("content-length:")) {
          contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
        }
        line = reader.readLine()
      }

      val body = if (contentLength > 0) {
        val charArray = CharArray(contentLength)
        var readTotal = 0
        while (readTotal < contentLength) {
          val read = reader.read(charArray, readTotal, contentLength - readTotal)
          if (read == -1) break
          readTotal += read
        }
        String(charArray, 0, readTotal)
      } else {
        ""
      }

      when {
        method == "GET" && path == "/api/status" -> {
          val json = JSONObject().apply {
            put("status", "OK")
            put("role", "HOST")
            put("serverTime", System.currentTimeMillis())
            put("hostIp", _syncState.value.localIp)
          }
          sendHttpResponse(writer, 200, json.toString())
        }

        method == "GET" && path == "/api/sync" -> {
          val payload = createSyncPayloadJson()
          sendHttpResponse(writer, 200, payload)
        }

        method == "POST" && path == "/api/orders" -> {
          val orderJson = JSONObject(body)
          val order = parseOrderFromJson(orderJson)
          onRemoteOrderReceived?.invoke(order)

          _syncState.update {
            it.copy(
              lastSyncTimestamp = System.currentTimeMillis(),
              syncMessage = "ትዕዛዝ #${order.orderNumber} ከWiFi ተቀብሏል"
            )
          }

          val response = JSONObject().apply {
            put("success", true)
            put("orderId", order.id)
            put("orderNumber", order.orderNumber)
          }
          sendHttpResponse(writer, 200, response.toString())
        }

        method == "POST" && path == "/api/orders/status" -> {
          val json = JSONObject(body)
          val orderId = json.getString("orderId")
          val statusStr = json.getString("status")
          val status = OrderStatus.valueOf(statusStr)
          onRemoteOrderStatusUpdated?.invoke(orderId, status)

          _syncState.update {
            it.copy(
              lastSyncTimestamp = System.currentTimeMillis(),
              syncMessage = "የሁኔታ ለውጥ በWiFi ተቀብሏል"
            )
          }

          sendHttpResponse(writer, 200, """{"success":true}""")
        }

        method == "POST" && path == "/api/tables" -> {
          val tableJson = JSONObject(body)
          val table = parseTableFromJson(tableJson)
          onRemoteTableUpdated?.invoke(table)
          sendHttpResponse(writer, 200, """{"success":true}""")
        }

        method == "POST" && path == "/api/alerts/low_stock" -> {
          val alertJson = JSONObject(body)
          val alert = com.example.model.LowStockAlert(
            itemName = alertJson.optString("itemName", ""),
            currentStock = alertJson.optDouble("currentStock", 0.0),
            threshold = alertJson.optDouble("threshold", 0.0),
            unit = alertJson.optString("unit", "units"),
            timestamp = alertJson.optLong("timestamp", System.currentTimeMillis())
          )
          onRemoteLowStockAlert?.invoke(alert)
          sendHttpResponse(writer, 200, """{"success":true}""")
        }

        else -> {
          sendHttpResponse(writer, 404, """{"error":"Not found"}""")
        }
      }
    } catch (e: Exception) {
      Log.w(TAG, "Error handling client: ${e.message}")
    } finally {
      try { socket.close() } catch (_: Exception) {}
    }
  }

  private fun sendHttpResponse(writer: OutputStreamWriter, code: Int, json: String) {
    val statusText = if (code == 200) "OK" else "Not Found"
    val bytes = json.toByteArray(Charsets.UTF_8)
    writer.write("HTTP/1.1 $code $statusText\r\n")
    writer.write("Content-Type: application/json; charset=UTF-8\r\n")
    writer.write("Content-Length: ${bytes.size}\r\n")
    writer.write("Access-Control-Allow-Origin: *\r\n")
    writer.write("Connection: close\r\n\r\n")
    writer.write(json)
    writer.flush()
  }

  private suspend fun runUdpBroadcaster(hostIp: String) {
    var socket: DatagramSocket? = null
    try {
      socket = DatagramSocket()
      socket.broadcast = true
      val message = "GAHWA_CAFE_HOST:$hostIp:$PORT"
      val packetData = message.toByteArray()

      while (scope.isActive) {
        try {
          val packet = DatagramPacket(
            packetData,
            packetData.size,
            InetAddress.getByName("255.255.255.255"),
            UDP_PORT
          )
          socket.send(packet)
        } catch (_: Exception) {}
        delay(3000)
      }
    } catch (e: Exception) {
      Log.w(TAG, "UDP Broadcaster notice: ${e.message}")
    } finally {
      socket?.close()
    }
  }

  // ==========================================
  // CLIENT MODE (Connects to Host on WiFi)
  // ==========================================

  fun startClient(context: Context, hostIp: String) {
    stopCurrent()
    updateLocalIp(context)
    val cleanIp = hostIp.trim().removePrefix("http://").substringBefore(":")

    saveSettings(context, WifiSyncRole.CLIENT, cleanIp)

    _syncState.update {
      it.copy(
        role = WifiSyncRole.CLIENT,
        hostIp = cleanIp,
        syncMessage = "ከዋና ሰርቨር $cleanIp ጋር በመገናኘት ላይ...",
        isConnected = false
      )
    }

    clientPollJob = scope.launch(Dispatchers.IO) {
      // First verify connection
      val connected = testConnectionToHost(cleanIp)
      _syncState.update {
        it.copy(
          isConnected = connected,
          syncMessage = if (connected) "ተገናኝቷል ከዋና ሰርቨር ($cleanIp:$PORT)" else "ከ$cleanIp ጋር መገናኘት አልተቻለም"
        )
      }

      // Initial full sync
      if (connected) {
        pullFullSync(cleanIp)
        replayPendingOrders(cleanIp)
      }

      // Polling loop
      while (isActive) {
        delay(1500)
        try {
          pullFullSync(cleanIp)
          replayPendingOrders(cleanIp)
        } catch (e: Exception) {
          _syncState.update {
            it.copy(
              isConnected = false,
              syncMessage = "WiFi ተቋርጧል፡ በመሞከር ላይ..."
            )
          }
        }
      }
    }
  }

  private fun testConnectionToHost(ip: String): Boolean {
    return try {
      val request = Request.Builder()
        .url("http://$ip:$PORT/api/status")
        .get()
        .build()
      val response = httpClient.newCall(request).execute()
      response.isSuccessful
    } catch (e: Exception) {
      false
    }
  }

  private fun pullFullSync(hostIp: String) {
    try {
      val request = Request.Builder()
        .url("http://$hostIp:$PORT/api/sync")
        .get()
        .build()

      val response = httpClient.newCall(request).execute()
      if (response.isSuccessful) {
        val bodyStr = response.body?.string() ?: return
        val json = JSONObject(bodyStr)

        val ordersList = mutableListOf<CafeOrder>()
        val ordersArr = json.optJSONArray("orders") ?: JSONArray()
        for (i in 0 until ordersArr.length()) {
          ordersList.add(parseOrderFromJson(ordersArr.getJSONObject(i)))
        }

        val tablesList = mutableListOf<CafeTable>()
        val tablesArr = json.optJSONArray("tables") ?: JSONArray()
        for (i in 0 until tablesArr.length()) {
          tablesList.add(parseTableFromJson(tablesArr.getJSONObject(i)))
        }

        val waitersList = mutableListOf<WaiterProfile>()
        val waitersArr = json.optJSONArray("waiters") ?: JSONArray()
        for (i in 0 until waitersArr.length()) {
          waitersList.add(parseWaiterFromJson(waitersArr.getJSONObject(i)))
        }

        val menuList = mutableListOf<MenuItem>()
        val menuArr = json.optJSONArray("menu") ?: JSONArray()
        for (i in 0 until menuArr.length()) {
          menuList.add(parseMenuItemFromJson(menuArr.getJSONObject(i)))
        }

        onRemoteFullSyncReceived?.invoke(ordersList, tablesList, waitersList, menuList)

        _syncState.update {
          it.copy(
            isConnected = true,
            syncMessage = "WiFi ተገናኝቷል (ከ$hostIp:$PORT)",
            lastSyncTimestamp = System.currentTimeMillis()
          )
        }
      }
    } catch (e: Exception) {
      // transient network glitch
      Log.w(TAG, "Sync pull notice: ${e.message}")
    }
  }

  // ==========================================
  // AUTO-DISCOVERY ON LOCAL WIFI
  // ==========================================

  fun autoDiscoverHost(context: Context, onHostFound: (String) -> Unit, onNotFound: () -> Unit) {
    scope.launch(Dispatchers.IO) {
      _syncState.update { it.copy(isSearching = true, syncMessage = "በአካባቢው WiFi ላይ ሰርቨር በመፈለግ ላይ...") }
      updateLocalIp(context)
      val localIp = getLocalIpAddress()

      // 1. Try UDP Broadcast listener for 2 seconds
      var foundIp: String? = null
      var udpSocket: DatagramSocket? = null
      try {
        udpSocket = DatagramSocket(UDP_PORT).apply {
          soTimeout = 2000
          broadcast = true
        }
        val buffer = ByteArray(256)
        val packet = DatagramPacket(buffer, buffer.size)
        udpSocket.receive(packet)
        val msg = String(packet.data, 0, packet.length)
        if (msg.startsWith("GAHWA_CAFE_HOST:")) {
          val parts = msg.split(":")
          if (parts.size >= 2) {
            foundIp = parts[1]
          }
        }
      } catch (_: Exception) {
      } finally {
        udpSocket?.close()
      }

      // 2. If UDP broadcast didn't catch, scan common local subnet IP range in parallel
      if (foundIp == null && localIp.contains(".")) {
        val subnet = localIp.substringBeforeLast(".")
        val candidates = mutableListOf<String>()
        // Scan around local IP (e.g. if local is .15, check 1 to 30 first)
        for (i in 1..40) {
          val ip = "$subnet.$i"
          if (ip != localIp) candidates.add(ip)
        }

        // Test in parallel batches
        candidates.chunked(10).forEach { batch ->
          if (foundIp != null) return@forEach
          val jobs = batch.map { targetIp ->
            scope.launch {
              if (testConnectionToHost(targetIp)) {
                foundIp = targetIp
              }
            }
          }
          jobs.forEach { it.join() }
        }
      }

      _syncState.update { it.copy(isSearching = false) }

      withContext(Dispatchers.Main) {
        if (foundIp != null) {
          startClient(context, foundIp!!)
          onHostFound(foundIp!!)
        } else {
          _syncState.update { it.copy(syncMessage = "በWiFi ላይ ዋና ሰርቨር አልተገኘም፡ እባክዎ IP በእጅ ያስገቡ") }
          onNotFound()
        }
      }
    }
  }

  // ==========================================
  // SEND MUTATIONS OVER WIFI
  // ==========================================

  fun syncOrder(order: CafeOrder) {
    val state = _syncState.value
    if (state.role == WifiSyncRole.CLIENT && state.isConnected && state.hostIp.isNotBlank()) {
      scope.launch(Dispatchers.IO) {
        try {
          val json = orderToJson(order)
          val body = json.toString().toRequestBody("application/json".toMediaType())
          val request = Request.Builder()
            .url("http://${state.hostIp}:$PORT/api/orders")
            .post(body)
            .build()
          val response = httpClient.newCall(request).execute()
          if (!response.isSuccessful) {
            pendingOrdersQueue[order.id] = order
          }
        } catch (e: Exception) {
          pendingOrdersQueue[order.id] = order
        }
      }
    } else if (state.role == WifiSyncRole.CLIENT && !state.isConnected) {
      pendingOrdersQueue[order.id] = order
    }
    _syncState.update { it.copy(pendingSyncCount = pendingOrdersQueue.size) }
  }

  fun syncOrderStatus(orderId: String, newStatus: OrderStatus) {
    val state = _syncState.value
    if (state.role == WifiSyncRole.CLIENT && state.isConnected && state.hostIp.isNotBlank()) {
      scope.launch(Dispatchers.IO) {
        try {
          val json = JSONObject().apply {
            put("orderId", orderId)
            put("status", newStatus.name)
          }
          val body = json.toString().toRequestBody("application/json".toMediaType())
          val request = Request.Builder()
            .url("http://${state.hostIp}:$PORT/api/orders/status")
            .post(body)
            .build()
          httpClient.newCall(request).execute()
        } catch (e: Exception) {
          Log.w(TAG, "Status sync error: ${e.message}")
        }
      }
    }
  }

  fun syncTable(table: CafeTable) {
    val state = _syncState.value
    if (state.role == WifiSyncRole.CLIENT && state.isConnected && state.hostIp.isNotBlank()) {
      scope.launch(Dispatchers.IO) {
        try {
          val json = tableToJson(table)
          val body = json.toString().toRequestBody("application/json".toMediaType())
          val request = Request.Builder()
            .url("http://${state.hostIp}:$PORT/api/tables")
            .post(body)
            .build()
          httpClient.newCall(request).execute()
        } catch (_: Exception) {}
      }
    }
  }

  fun broadcastLowStockAlert(alert: com.example.model.LowStockAlert) {
    val state = _syncState.value
    if (state.role == WifiSyncRole.CLIENT && state.isConnected && state.hostIp.isNotBlank()) {
      scope.launch(Dispatchers.IO) {
        try {
          val json = JSONObject().apply {
            put("itemName", alert.itemName)
            put("currentStock", alert.currentStock)
            put("threshold", alert.threshold)
            put("unit", alert.unit)
            put("timestamp", alert.timestamp)
          }
          val body = json.toString().toRequestBody("application/json".toMediaType())
          val request = Request.Builder()
            .url("http://${state.hostIp}:$PORT/api/alerts/low_stock")
            .post(body)
            .build()
          httpClient.newCall(request).execute()
        } catch (e: Exception) {
          Log.w(TAG, "Low stock broadcast error: ${e.message}")
        }
      }
    }
  }

  private fun replayPendingOrders(hostIp: String) {
    if (pendingOrdersQueue.isEmpty()) return
    scope.launch(Dispatchers.IO) {
      val iterator = pendingOrdersQueue.entries.iterator()
      while (iterator.hasNext()) {
        val entry = iterator.next()
        try {
          val json = orderToJson(entry.value)
          val body = json.toString().toRequestBody("application/json".toMediaType())
          val request = Request.Builder()
            .url("http://$hostIp:$PORT/api/orders")
            .post(body)
            .build()
          val response = httpClient.newCall(request).execute()
          if (response.isSuccessful) {
            iterator.remove()
          }
        } catch (_: Exception) {
          break
        }
      }
      _syncState.update { it.copy(pendingSyncCount = pendingOrdersQueue.size) }
    }
  }

  fun syncNow(context: Context) {
    val state = _syncState.value
    if (state.role == WifiSyncRole.CLIENT && state.hostIp.isNotBlank()) {
      scope.launch(Dispatchers.IO) {
        pullFullSync(state.hostIp)
        replayPendingOrders(state.hostIp)
      }
    } else if (state.role == WifiSyncRole.HOST) {
      updateLocalIp(context)
      _syncState.update {
        it.copy(
          lastSyncTimestamp = System.currentTimeMillis(),
          syncMessage = "ዋና ሰርቨር ዝግጁ ነው (${it.localIp}:$PORT)"
        )
      }
    }
  }

  fun stopCurrent() {
    serverJob?.cancel()
    serverJob = null
    clientPollJob?.cancel()
    clientPollJob = null
    udpBroadcastJob?.cancel()
    udpBroadcastJob = null

    try {
      serverSocket?.close()
      serverSocket = null
    } catch (_: Exception) {}

    _syncState.update {
      it.copy(
        role = WifiSyncRole.STANDALONE,
        isConnected = false,
        syncMessage = "WiFi አልተገናኘም"
      )
    }
  }

  // ==========================================
  // JSON SERIALIZATION HELPERS
  // ==========================================

  private fun createSyncPayloadJson(): String {
    val orders = getOrdersProvider?.invoke() ?: emptyList()
    val tables = getTablesProvider?.invoke() ?: emptyList()
    val waiters = getWaitersProvider?.invoke() ?: emptyList()
    val menu = getMenuProvider?.invoke() ?: emptyList()

    val root = JSONObject().apply {
      put("timestamp", System.currentTimeMillis())
      put("hostIp", _syncState.value.localIp)

      val ordersArr = JSONArray()
      orders.forEach { ordersArr.put(orderToJson(it)) }
      put("orders", ordersArr)

      val tablesArr = JSONArray()
      tables.forEach { tablesArr.put(tableToJson(it)) }
      put("tables", tablesArr)

      val waitersArr = JSONArray()
      waiters.forEach { waitersArr.put(waiterToJson(it)) }
      put("waiters", waitersArr)

      val menuArr = JSONArray()
      menu.forEach { menuArr.put(menuItemToJson(it)) }
      put("menu", menuArr)
    }
    return root.toString()
  }

  private fun orderToJson(order: CafeOrder): JSONObject = JSONObject().apply {
    put("id", order.id)
    put("orderNumber", order.orderNumber)
    put("tableNumber", order.tableNumber)
    put("tableLocation", order.tableLocation)
    put("waiterName", order.waiterName)
    put("timeAgo", order.timeAgo)
    put("status", order.status.name)
    put("timestamp", order.timestamp)
    put("isTakeaway", order.isTakeaway)
    put("takeawayFee", order.takeawayFee)
    put("paymentStatus", order.paymentStatus.name)
    put("paymentMethod", order.paymentMethod?.name ?: "")
    put("amountTendered", order.amountTendered ?: 0.0)
    put("changeGiven", order.changeGiven ?: 0.0)
    put("transactionRef", order.transactionRef ?: "")
    put("paidAt", order.paidAt ?: 0L)
    put("cashierVerified", order.cashierVerified)
    put("cashierVerifiedBy", order.cashierVerifiedBy ?: "")
    put("cashierVerifiedAt", order.cashierVerifiedAt ?: 0L)
    put("cashierVerificationMethod", order.cashierVerificationMethod?.name ?: "")
    put("cashierNote", order.cashierNote ?: "")
    put("bankTransferRef", order.bankTransferRef ?: "")
    put("totalSalePrice", order.totalSalePrice)
    put("cogs", order.cogs)
    put("netProfit", order.netProfit)

    val itemsArr = JSONArray()
    order.items.forEach { item ->
      itemsArr.put(JSONObject().apply {
        put("menuItemId", item.menuItemId)
        put("name", item.name)
        put("quantity", item.quantity)
        put("unitPrice", item.unitPrice)
        put("unitCost", item.unitCost)
        put("isPackaged", item.isPackaged)
        put("packagedQuantity", item.packagedQuantity)
      })
    }
    put("items", itemsArr)
  }

  private fun parseOrderFromJson(json: JSONObject): CafeOrder {
    val itemsArr = json.optJSONArray("items") ?: JSONArray()
    val items = mutableListOf<OrderItem>()
    for (i in 0 until itemsArr.length()) {
      val o = itemsArr.getJSONObject(i)
      items.add(
        OrderItem(
          menuItemId = o.optString("menuItemId", ""),
          name = o.optString("name", ""),
          quantity = o.optInt("quantity", 1),
          unitPrice = o.optDouble("unitPrice", 0.0),
          unitCost = o.optDouble("unitCost", 0.0),
          isPackaged = o.optBoolean("isPackaged", false),
          packagedQuantity = o.optInt("packagedQuantity", 0)
        )
      )
    }

    val statusStr = json.optString("status", OrderStatus.PREPARING.name)
    val status = try { OrderStatus.valueOf(statusStr) } catch (_: Exception) { OrderStatus.PREPARING }

    val pStatusStr = json.optString("paymentStatus", PaymentStatus.PENDING.name)
    val pStatus = try { PaymentStatus.valueOf(pStatusStr) } catch (_: Exception) { PaymentStatus.PENDING }

    val pMethodStr = json.optString("paymentMethod", "")
    val pMethod = if (pMethodStr.isNotBlank()) {
      try { PaymentMethod.valueOf(pMethodStr) } catch (_: Exception) { null }
    } else null

    val cMethodStr = json.optString("cashierVerificationMethod", "")
    val cMethod = if (cMethodStr.isNotBlank()) {
      try { PaymentMethod.valueOf(cMethodStr) } catch (_: Exception) { null }
    } else null

    val cashierVerified = json.optBoolean("cashierVerified", false)
    val cashierVerifiedBy = json.optString("cashierVerifiedBy", "").ifBlank { null }
    val cashierVerifiedAt = json.optLong("cashierVerifiedAt", 0L).let { if (it > 0) it else null }
    val cashierNote = json.optString("cashierNote", "").ifBlank { null }
    val bankTransferRef = json.optString("bankTransferRef", "").ifBlank { null }
    val totalSalePrice = json.optDouble("totalSalePrice", 0.0)
    val cogs = json.optDouble("cogs", 0.0)
    val netProfit = json.optDouble("netProfit", 0.0)

    return CafeOrder(
      id = json.optString("id", "order_${System.currentTimeMillis()}"),
      orderNumber = json.optInt("orderNumber", 1),
      tableNumber = json.optInt("tableNumber", 1),
      tableLocation = json.optString("tableLocation", "Main room"),
      waiterName = json.optString("waiterName", "Zehara (ዛህራ)"),
      items = items,
      timeAgo = json.optString("timeAgo", "Just now"),
      status = status,
      timestamp = json.optLong("timestamp", System.currentTimeMillis()),
      isTakeaway = json.optBoolean("isTakeaway", false),
      takeawayFee = json.optDouble("takeawayFee", 0.0),
      paymentStatus = pStatus,
      paymentMethod = pMethod,
      amountTendered = json.optDouble("amountTendered", 0.0).let { if (it > 0) it else null },
      changeGiven = json.optDouble("changeGiven", 0.0).let { if (it > 0) it else null },
      transactionRef = json.optString("transactionRef", "").ifBlank { null },
      paidAt = json.optLong("paidAt", 0L).let { if (it > 0) it else null },
      cashierVerified = cashierVerified,
      cashierVerifiedBy = cashierVerifiedBy,
      cashierVerifiedAt = cashierVerifiedAt,
      cashierVerificationMethod = cMethod,
      cashierNote = cashierNote,
      bankTransferRef = bankTransferRef,
      totalSalePrice = totalSalePrice,
      cogs = cogs,
      netProfit = netProfit
    )
  }

  private fun tableToJson(table: CafeTable): JSONObject = JSONObject().apply {
    put("id", table.id)
    put("number", table.number)
    put("room", table.room)
    put("isOccupied", table.isOccupied)
    put("assignedWaiter", table.assignedWaiter ?: "")
    put("activeOrderId", table.activeOrderId ?: "")
  }

  private fun parseTableFromJson(json: JSONObject): CafeTable {
    val assigned = json.optString("assignedWaiter", "")
    val active = json.optString("activeOrderId", "")
    return CafeTable(
      id = json.optString("id", "tbl_${json.optInt("number", 1)}"),
      number = json.optInt("number", 1),
      room = json.optString("room", "Main room"),
      isOccupied = json.optBoolean("isOccupied", false),
      assignedWaiter = if (assigned.isNotBlank()) assigned else null,
      activeOrderId = if (active.isNotBlank()) active else null
    )
  }

  private fun waiterToJson(waiter: WaiterProfile): JSONObject = JSONObject().apply {
    put("id", waiter.id)
    put("name", waiter.name)
    put("initial", waiter.initial)
    put("section", waiter.section)
    put("pin", waiter.pin)
    put("ordersServedToday", waiter.ordersServedToday)
    put("revenueGenerated", waiter.revenueGenerated)
    put("isStarOfTheDay", waiter.isStarOfTheDay)
    put("starAwardedAt", waiter.starAwardedAt ?: JSONObject.NULL)
    put("isRecognized", waiter.isRecognized)
    put("recognizedAt", waiter.recognizedAt ?: JSONObject.NULL)
    put("recognitionNote", waiter.recognitionNote ?: JSONObject.NULL)
  }

  private fun parseWaiterFromJson(json: JSONObject): WaiterProfile {
    return WaiterProfile(
      id = json.optString("id", "w1"),
      name = json.optString("name", "Zehara (ዛህራ)"),
      initial = json.optString("initial", "ዛ"),
      section = json.optString("section", "ውስጥ"),
      pin = json.optString("pin", "1111"),
      ordersServedToday = json.optInt("ordersServedToday", 0),
      revenueGenerated = json.optDouble("revenueGenerated", 0.0),
      isStarOfTheDay = json.optBoolean("isStarOfTheDay", false),
      starAwardedAt = if (json.has("starAwardedAt") && !json.isNull("starAwardedAt")) json.optLong("starAwardedAt") else null,
      isRecognized = json.optBoolean("isRecognized", false),
      recognizedAt = if (json.has("recognizedAt") && !json.isNull("recognizedAt")) json.optLong("recognizedAt") else null,
      recognitionNote = if (json.has("recognitionNote") && !json.isNull("recognitionNote")) json.optString("recognitionNote") else null
    )
  }

  private fun menuItemToJson(item: MenuItem): JSONObject = JSONObject().apply {
    put("id", item.id)
    put("name", item.name)
    put("category", item.category)
    put("price", item.price)
    put("description", item.description)
    put("isAvailable", item.isAvailable)
    put("costPrice", item.costPrice)
    put("stockQuantity", item.stockQuantity)
    put("trackStock", item.trackStock)
    put("lowStockThreshold", item.lowStockThreshold)
  }

  private fun parseMenuItemFromJson(json: JSONObject): MenuItem {
    val price = json.optDouble("price", 0.0)
    return MenuItem(
      id = json.optString("id", "m1"),
      name = json.optString("name", ""),
      category = json.optString("category", ""),
      price = price,
      description = json.optString("description", ""),
      isAvailable = json.optBoolean("isAvailable", true),
      costPrice = json.optDouble("costPrice", price * 0.45),
      stockQuantity = json.optInt("stockQuantity", 50),
      trackStock = json.optBoolean("trackStock", true),
      lowStockThreshold = json.optInt("lowStockThreshold", 10)
    )
  }
}
