package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.CafeOrder
import com.example.model.CafeTable
import com.example.model.OrderItem
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CloudSyncStatus {
  CONNECTED,
  LOCAL_ONLY,
  CONNECTING,
  ERROR
}

class FirebaseSyncService {
  private val TAG = "FirebaseSyncService"
  private val PREFS_NAME = "gahwa_firebase_prefs"
  private val KEY_PROJECT_ID = "firebase_project_id"
  private val KEY_API_KEY = "firebase_api_key"
  private val KEY_APP_ID = "firebase_app_id"

  private var firestore: FirebaseFirestore? = null
  private var ordersListener: ListenerRegistration? = null
  private var tablesListener: ListenerRegistration? = null

  private val _syncStatus = MutableStateFlow(CloudSyncStatus.LOCAL_ONLY)
  val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

  private val _syncMessage = MutableStateFlow("Local Realtime Active")
  val syncMessage: StateFlow<String> = _syncMessage.asStateFlow()

  private val _lastSyncedTime = MutableStateFlow<Long?>(null)
  val lastSyncedTime: StateFlow<Long?> = _lastSyncedTime.asStateFlow()

  private val _connectedProjectId = MutableStateFlow<String?>(null)
  val connectedProjectId: StateFlow<String?> = _connectedProjectId.asStateFlow()

  fun initialize(context: Context) {
    try {
      // 1. Check if saved custom credentials exist in SharedPreferences
      val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val savedProjectId = prefs.getString(KEY_PROJECT_ID, null)
      val savedApiKey = prefs.getString(KEY_API_KEY, null)
      val savedAppId = prefs.getString(KEY_APP_ID, null)

      if (!savedProjectId.isNullOrBlank() && !savedApiKey.isNullOrBlank() && !savedApiKey.contains("Dummy", ignoreCase = true)) {
        val options = FirebaseOptions.Builder()
          .setProjectId(savedProjectId.trim())
          .setApiKey(savedApiKey.trim())
          .setApplicationId(savedAppId?.trim()?.ifBlank { "com.aistudio.gahwacafe.rkqmve" } ?: "com.aistudio.gahwacafe.rkqmve")
          .build()

        val app = FirebaseApp.initializeApp(context, options)
        firestore = FirebaseFirestore.getInstance(app)
        _syncStatus.value = CloudSyncStatus.CONNECTED
        _connectedProjectId.value = savedProjectId.trim()
        _syncMessage.value = "Connected to Firestore ($savedProjectId)"
        Log.d(TAG, "Firebase Firestore connected via custom credentials: $savedProjectId")
        return
      }

      // 2. Check if default FirebaseApp is configured with a real user backend
      val apps = FirebaseApp.getApps(context)
      if (apps.isNotEmpty()) {
        val app = FirebaseApp.getInstance()
        val pId = app.options.projectId ?: ""
        val key = app.options.apiKey ?: ""
        val isRealBackend = pId.isNotBlank() && key.isNotBlank() &&
          !key.contains("Dummy", ignoreCase = true) &&
          pId != "gahwa-cafe-pos"

        if (isRealBackend) {
          firestore = FirebaseFirestore.getInstance(app)
          _syncStatus.value = CloudSyncStatus.CONNECTED
          _connectedProjectId.value = pId
          _syncMessage.value = "Connected to Firestore ($pId)"
          Log.d(TAG, "Firebase Firestore connected via default FirebaseApp: $pId")
          return
        }
      }

      // 3. Fallback: Local Realtime Active (reliable, fast, no PERMISSION_DENIED stream errors)
      firestore = null
      _syncStatus.value = CloudSyncStatus.LOCAL_ONLY
      _syncMessage.value = "Local Realtime Active (Offline Ready)"
      Log.d(TAG, "Operating in local realtime mode without external cloud overhead.")
    } catch (e: Exception) {
      Log.w(TAG, "Firebase initialization handled: ${e.message}")
      firestore = null
      _syncStatus.value = CloudSyncStatus.LOCAL_ONLY
      _syncMessage.value = "Local Realtime Active"
    }
  }

  fun connectWithConfig(
    context: Context,
    projectId: String,
    apiKey: String,
    appId: String,
    onResult: (Boolean, String) -> Unit
  ) {
    if (projectId.isBlank() || apiKey.isBlank()) {
      onResult(false, "Project ID and API Key are required")
      return
    }

    try {
      _syncStatus.value = CloudSyncStatus.CONNECTING
      _syncMessage.value = "Connecting to Firestore ($projectId)..."

      val resolvedAppId = appId.trim().ifBlank { "com.aistudio.gahwacafe.rkqmve" }
      val options = FirebaseOptions.Builder()
        .setProjectId(projectId.trim())
        .setApiKey(apiKey.trim())
        .setApplicationId(resolvedAppId)
        .build()

      val appName = "cloud_sync_${System.currentTimeMillis()}"
      val app = FirebaseApp.initializeApp(context, options, appName)
      val db = FirebaseFirestore.getInstance(app)
      firestore = db

      // Save to SharedPreferences for auto-reconnect
      val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      prefs.edit()
        .putString(KEY_PROJECT_ID, projectId.trim())
        .putString(KEY_API_KEY, apiKey.trim())
        .putString(KEY_APP_ID, resolvedAppId)
        .apply()

      _syncStatus.value = CloudSyncStatus.CONNECTED
      _connectedProjectId.value = projectId.trim()
      _syncMessage.value = "Connected to Firestore (${projectId.trim()})"
      _lastSyncedTime.value = System.currentTimeMillis()

      onResult(true, "Successfully connected to Cloud Firestore: $projectId")
    } catch (e: Exception) {
      Log.e(TAG, "Failed to connect with custom config", e)
      _syncStatus.value = CloudSyncStatus.ERROR
      _syncMessage.value = "Connection error: ${e.localizedMessage}"
      onResult(false, e.localizedMessage ?: "Failed to connect to Firebase")
    }
  }

  fun observeRemoteOrders(onOrdersUpdated: (List<CafeOrder>) -> Unit) {
    if (_syncStatus.value != CloudSyncStatus.CONNECTED) return
    val db = firestore ?: return
    try {
      ordersListener?.remove()
      ordersListener = db.collection("orders")
        .addSnapshotListener { snapshot, error ->
          if (error != null) {
            Log.w(TAG, "Orders snapshot notification: ${error.message}")
            if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
              error.code == FirebaseFirestoreException.Code.UNAVAILABLE
            ) {
              ordersListener?.remove()
              ordersListener = null
              tablesListener?.remove()
              tablesListener = null
              _syncStatus.value = CloudSyncStatus.LOCAL_ONLY
              _syncMessage.value = "Local Realtime Active (Cloud Access Restricted)"
            }
            return@addSnapshotListener
          }

          if (snapshot != null) {
            val orders = snapshot.documents.mapNotNull { doc ->
              try {
                val orderNumber = (doc.getLong("orderNumber") ?: 0L).toInt()
                val tableNumber = (doc.getLong("tableNumber") ?: 0L).toInt()
                val tableLocation = doc.getString("tableLocation") ?: "Main room"
                val waiterName = doc.getString("waiterName") ?: "Zehara (ዛህራ)"
                val timeAgo = doc.getString("timeAgo") ?: "Just now"
                val statusStr = doc.getString("status") ?: OrderStatus.PREPARING.name
                val timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()

                @Suppress("UNCHECKED_CAST")
                val rawItems = doc.get("items") as? List<Map<String, Any>> ?: emptyList()
                val items = rawItems.map { itemMap ->
                  OrderItem(
                    menuItemId = itemMap["menuItemId"] as? String ?: "",
                    name = itemMap["name"] as? String ?: "",
                    quantity = (itemMap["quantity"] as? Long ?: 1L).toInt(),
                    unitPrice = (itemMap["unitPrice"] as? Double) ?: ((itemMap["unitPrice"] as? Long)?.toDouble() ?: 0.0)
                  )
                }

                val status = try {
                  OrderStatus.valueOf(statusStr)
                } catch (_: Exception) {
                  OrderStatus.PREPARING
                }

                val isTakeaway = doc.getBoolean("isTakeaway") ?: false
                val takeawayFee = (doc.getDouble("takeawayFee") ?: (doc.getLong("takeawayFee")?.toDouble())) ?: 0.0

                val paymentStatusStr = doc.getString("paymentStatus") ?: PaymentStatus.PENDING.name
                val pStatus = try { PaymentStatus.valueOf(paymentStatusStr) } catch (_: Exception) { PaymentStatus.PENDING }

                val paymentMethodStr = doc.getString("paymentMethod")
                val pMethod = paymentMethodStr?.let { try { PaymentMethod.valueOf(it) } catch (_: Exception) { null } }

                val amountTendered = (doc.getDouble("amountTendered") ?: doc.getLong("amountTendered")?.toDouble())
                val changeGiven = (doc.getDouble("changeGiven") ?: doc.getLong("changeGiven")?.toDouble())
                val transactionRef = doc.getString("transactionRef")
                val paidAt = doc.getLong("paidAt")
                val cashierVerified = doc.getBoolean("cashierVerified") ?: false
                val cashierVerifiedBy = doc.getString("cashierVerifiedBy")
                val cashierVerifiedAt = doc.getLong("cashierVerifiedAt")
                val cashierVerificationMethodStr = doc.getString("cashierVerificationMethod")
                val cMethod = cashierVerificationMethodStr?.let { try { PaymentMethod.valueOf(it) } catch (_: Exception) { null } }
                val cashierNote = doc.getString("cashierNote")
                val bankTransferRef = doc.getString("bankTransferRef")

                CafeOrder(
                  id = doc.id,
                  orderNumber = orderNumber,
                  tableNumber = tableNumber,
                  tableLocation = tableLocation,
                  waiterName = waiterName,
                  timeAgo = timeAgo,
                  items = items,
                  status = status,
                  timestamp = timestamp,
                  isTakeaway = isTakeaway,
                  takeawayFee = takeawayFee,
                  paymentStatus = pStatus,
                  paymentMethod = pMethod,
                  amountTendered = amountTendered,
                  changeGiven = changeGiven,
                  transactionRef = transactionRef,
                  paidAt = paidAt,
                  cashierVerified = cashierVerified,
                  cashierVerifiedBy = cashierVerifiedBy,
                  cashierVerifiedAt = cashierVerifiedAt,
                  cashierVerificationMethod = cMethod,
                  cashierNote = cashierNote,
                  bankTransferRef = bankTransferRef,
                  isSyncedToCloud = true,
                  syncPending = false
                )
              } catch (e: Exception) {
                Log.w(TAG, "Error parsing order document ${doc.id}: ${e.message}")
                null
              }
            }.sortedByDescending { it.timestamp }

            _lastSyncedTime.value = System.currentTimeMillis()
            onOrdersUpdated(orders)
          }
        }
    } catch (e: Exception) {
      Log.w(TAG, "Failed to observe remote orders: ${e.message}")
    }
  }

  fun observeRemoteTables(onTablesUpdated: (List<CafeTable>) -> Unit) {
    if (_syncStatus.value != CloudSyncStatus.CONNECTED) return
    val db = firestore ?: return
    try {
      tablesListener?.remove()
      tablesListener = db.collection("tables")
        .addSnapshotListener { snapshot, error ->
          if (error != null) {
            Log.w(TAG, "Tables snapshot notification: ${error.message}")
            if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
              error.code == FirebaseFirestoreException.Code.UNAVAILABLE
            ) {
              tablesListener?.remove()
              tablesListener = null
              ordersListener?.remove()
              ordersListener = null
              _syncStatus.value = CloudSyncStatus.LOCAL_ONLY
              _syncMessage.value = "Local Realtime Active (Cloud Access Restricted)"
            }
            return@addSnapshotListener
          }

          if (snapshot != null && !snapshot.isEmpty) {
            val tables = snapshot.documents.mapNotNull { doc ->
              try {
                val id = doc.getString("id") ?: doc.id
                val number = (doc.getLong("number") ?: 0L).toInt()
                val room = doc.getString("room") ?: "Main room"
                val isOccupied = doc.getBoolean("isOccupied") ?: false
                val assignedWaiter = doc.getString("assignedWaiter")?.ifBlank { null }
                val activeOrderId = doc.getString("activeOrderId")?.ifBlank { null }

                CafeTable(
                  id = id,
                  number = number,
                  room = room,
                  isOccupied = isOccupied,
                  assignedWaiter = assignedWaiter,
                  activeOrderId = activeOrderId
                )
              } catch (e: Exception) {
                Log.w(TAG, "Error parsing table document ${doc.id}: ${e.message}")
                null
              }
            }

            if (tables.isNotEmpty()) {
              _lastSyncedTime.value = System.currentTimeMillis()
              onTablesUpdated(tables)
            }
          }
        }
    } catch (e: Exception) {
      Log.w(TAG, "Failed to observe remote tables: ${e.message}")
    }
  }

  fun syncOrderToCloud(order: CafeOrder, onResult: ((Boolean, String?) -> Unit)? = null) {
    if (_syncStatus.value != CloudSyncStatus.CONNECTED) {
      onResult?.invoke(false, "Firestore not connected")
      return
    }
    val db = firestore
    if (db == null) {
      onResult?.invoke(false, "Firestore instance null")
      return
    }
    _lastSyncedTime.value = System.currentTimeMillis()
    try {
      val itemsList = order.items.map { item ->
        mapOf(
          "menuItemId" to item.menuItemId,
          "name" to item.name,
          "quantity" to item.quantity,
          "unitPrice" to item.unitPrice,
          "totalPrice" to item.totalPrice
        )
      }

      val data = hashMapOf<String, Any?>(
        "id" to order.id,
        "orderNumber" to order.orderNumber,
        "tableNumber" to order.tableNumber,
        "tableLocation" to order.tableLocation,
        "waiterName" to order.waiterName,
        "timeAgo" to order.timeAgo,
        "status" to order.status.name,
        "timestamp" to order.timestamp,
        "total" to order.total,
        "isTakeaway" to order.isTakeaway,
        "takeawayFee" to order.takeawayFee,
        "paymentStatus" to order.paymentStatus.name,
        "paymentMethod" to order.paymentMethod?.name,
        "amountTendered" to order.amountTendered,
        "changeGiven" to order.changeGiven,
        "transactionRef" to order.transactionRef,
        "paidAt" to order.paidAt,
        "cashierVerified" to order.cashierVerified,
        "cashierVerifiedBy" to order.cashierVerifiedBy,
        "cashierVerifiedAt" to order.cashierVerifiedAt,
        "cashierVerificationMethod" to order.cashierVerificationMethod?.name,
        "cashierNote" to order.cashierNote,
        "bankTransferRef" to order.bankTransferRef,
        "items" to itemsList
      )

      db.collection("orders").document(order.id).set(data, SetOptions.merge())
        .addOnSuccessListener {
          Log.d(TAG, "Order ${order.id} synced to Firestore")
          onResult?.invoke(true, null)
        }
        .addOnFailureListener { e ->
          Log.w(TAG, "Order sync notice: ${e.message}")
          onResult?.invoke(false, e.message)
        }
    } catch (e: Exception) {
      Log.w(TAG, "Exception syncing order: ${e.message}")
      onResult?.invoke(false, e.message)
    }
  }

  fun updateOrderStatusInCloud(orderId: String, status: OrderStatus) {
    if (_syncStatus.value != CloudSyncStatus.CONNECTED) return
    val db = firestore ?: return
    _lastSyncedTime.value = System.currentTimeMillis()
    try {
      db.collection("orders").document(orderId)
        .update("status", status.name)
        .addOnSuccessListener {
          Log.d(TAG, "Order $orderId status updated to $status in Firestore")
        }
        .addOnFailureListener { e ->
          Log.w(TAG, "Order status update notice: ${e.message}")
        }
    } catch (e: Exception) {
      Log.w(TAG, "Exception updating status: ${e.message}")
    }
  }

  fun syncTableToCloud(table: CafeTable) {
    if (_syncStatus.value != CloudSyncStatus.CONNECTED) return
    val db = firestore ?: return
    try {
      val data = hashMapOf(
        "id" to table.id,
        "number" to table.number,
        "room" to table.room,
        "isOccupied" to table.isOccupied,
        "assignedWaiter" to (table.assignedWaiter ?: ""),
        "activeOrderId" to (table.activeOrderId ?: ""),
        "updatedAt" to System.currentTimeMillis()
      )
      db.collection("tables").document(table.id).set(data, SetOptions.merge())
    } catch (e: Exception) {
      Log.w(TAG, "Table sync notice: ${e.message}")
    }
  }

  fun onDestroy() {
    ordersListener?.remove()
    tablesListener?.remove()
  }
}
