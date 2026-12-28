package com.example.data

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.example.data.local.CafeDatabase
import com.example.data.local.InventoryDao
import com.example.data.local.InventoryEntity
import com.example.data.local.MenuItemDao
import com.example.data.local.MenuItemEntity
import com.example.data.local.OrderDao
import com.example.data.local.OrderEntity
import com.example.data.local.RecipeDao
import com.example.data.local.RecipeEntity
import com.example.data.local.UserDao
import com.example.data.local.UserEntity
import com.example.data.local.CafeTableDao
import com.example.data.local.CafeTableEntity
import com.example.data.local.ServewareDao
import com.example.data.local.ServewareEntity
import com.example.data.local.ShiftReconciliationDao
import com.example.data.local.ShiftReconciliationEntity
import com.example.util.CafeNotificationHelper
import com.example.util.CafeNotificationScheduler
import com.example.model.APPROVAL_STATUS_APPROVED
import com.example.model.APPROVAL_STATUS_PENDING
import com.example.model.CloudSyncStatus
import com.example.model.INVITE_STATUS_UNUSED
import com.example.model.INVITE_STATUS_USED
import com.example.model.MSG_WAITING_FOR_ADMIN_APPROVAL
import com.example.model.RegisteredStaffAccount
import com.example.model.StaffInviteCode
import com.example.model.UserProfile
import com.example.model.generateCafeCode
import com.example.model.generateStaffInviteCode
import com.example.model.isValidCafeCode
import com.example.model.isValidStaffInviteCode
import com.example.model.normalizeCafeCode
import com.example.model.normalizeStaffInviteCode
import com.example.data.sync.NetworkConnectivityMonitor
import com.example.model.CafeOrder
import com.example.model.CafeTable
import com.example.model.HistoricalServedSection
import com.example.model.InventoryItem
import com.example.model.LowStockAlert
import com.example.model.MenuItem
import com.example.model.MenuItemStockProfit
import com.example.model.OrderItem
import com.example.model.OrderPlacementResult
import com.example.model.ProfitSummary
import com.example.model.RecipeItem
import com.example.model.BankDepositRecord
import com.example.model.CashierProfile
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.ServewareBundle
import com.example.model.ServewareControlRecord
import com.example.model.ServewareStatus
import com.example.model.ShiftReconciliationSyncState
import com.example.model.ShiftSubmitResult
import com.example.model.TableCleanliness
import com.example.model.WaiterProfile
import com.example.model.WaiterShiftReconciliation
import com.example.model.buildReconciliationId
import com.example.model.calculateExpectedServeware
import com.example.model.doesWaiterMatch
import com.example.model.effectivePaymentMethod
import com.example.model.isTimestampOnDate
import com.example.model.normalizeWaiterKey
import com.example.model.todayDateLabel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CafeRepository {

  private var cafeDatabase: CafeDatabase? = null
  private var orderDao: OrderDao? = null
  private var inventoryDao: InventoryDao? = null
  private var recipeDao: RecipeDao? = null
  private var userDao: UserDao? = null
  private var tableDao: CafeTableDao? = null
  private var servewareDao: ServewareDao? = null
  private var shiftReconciliationDao: ShiftReconciliationDao? = null
  private var menuItemDao: MenuItemDao? = null
  private var firebaseSync: FirebaseSyncService? = null
  private var appContext: Context? = null
  private val repoScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
  private var networkMonitor: NetworkConnectivityMonitor? = null

  private val _users = MutableStateFlow<List<UserProfile>>(emptyList())
  val users: StateFlow<List<UserProfile>> = _users.asStateFlow()

  private val _registeredAccounts = MutableStateFlow<List<RegisteredStaffAccount>>(emptyList())
  val registeredAccounts: StateFlow<List<RegisteredStaffAccount>> = _registeredAccounts.asStateFlow()

  private val _staffInvites = MutableStateFlow<List<StaffInviteCode>>(emptyList())
  val staffInvites: StateFlow<List<StaffInviteCode>> = _staffInvites.asStateFlow()

  private val _locallyDeductedOrderIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

  @Volatile private var cloudManagerLockKnown: Boolean = false
  private val _hasRegisteredManager = MutableStateFlow(false)
  val hasRegisteredManager: StateFlow<Boolean> = _hasRegisteredManager.asStateFlow()

  private val _activeCafeId = MutableStateFlow("")
  val activeCafeId: StateFlow<String> = _activeCafeId.asStateFlow()

  private val _activeCafeName = MutableStateFlow("")
  val activeCafeName: StateFlow<String> = _activeCafeName.asStateFlow()

  private val _passwordResetRequests = MutableStateFlow<Set<String>>(emptySet())
  val passwordResetRequests: StateFlow<Set<String>> = _passwordResetRequests.asStateFlow()

  private val _inventory = MutableStateFlow<List<InventoryItem>>(emptyList())
  val inventory: StateFlow<List<InventoryItem>> = _inventory.asStateFlow()

  private val _recipes = MutableStateFlow<List<RecipeItem>>(emptyList())
  val recipes: StateFlow<List<RecipeItem>> = _recipes.asStateFlow()

  private val _realtimeLowStockAlerts = MutableSharedFlow<LowStockAlert>(replay = 5, extraBufferCapacity = 30)
  val realtimeLowStockAlerts: SharedFlow<LowStockAlert> = _realtimeLowStockAlerts.asSharedFlow()

  private val _activeLowStockAlerts = MutableStateFlow<List<LowStockAlert>>(emptyList())
  val activeLowStockAlerts: StateFlow<List<LowStockAlert>> = _activeLowStockAlerts.asStateFlow()

  private val _inventorySyncError = MutableStateFlow<String?>(null)
  val inventorySyncError: StateFlow<String?> = _inventorySyncError.asStateFlow()

  private val _pendingInventorySyncCount = MutableStateFlow(0)
  val pendingInventorySyncCount: StateFlow<Int> = _pendingInventorySyncCount.asStateFlow()

  @Volatile
  private var isInitialInventoryLoaded = false

  private val pendingInventoryLock = Any()

  private fun pendingInventoryPrefs() = appContext?.getSharedPreferences(
    com.example.util.CafeAlertWorker.PENDING_INV_SYNC_PREFS,
    Context.MODE_PRIVATE
  )

  private fun readPendingSet(key: String): MutableSet<String> {
    return pendingInventoryPrefs()?.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
  }

  private fun writePendingSet(key: String, values: Set<String>) {
    pendingInventoryPrefs()?.edit()?.putStringSet(key, values.toSet())?.apply()
    refreshPendingInventorySyncCount()
  }

  private fun refreshPendingInventorySyncCount() {
    val upserts = readPendingSet(com.example.util.CafeAlertWorker.KEY_PENDING_UPSERTS)
    val deletes = readPendingSet(com.example.util.CafeAlertWorker.KEY_PENDING_DELETES)
    _pendingInventorySyncCount.value = upserts.size + deletes.size
  }

  private fun normalizedKey(name: String): String = name.trim().lowercase()

  private fun markInventoryPendingUpsert(itemName: String) {
    val key = normalizedKey(itemName)
    if (key.isEmpty()) return
    synchronized(pendingInventoryLock) {
      val upserts = readPendingSet(com.example.util.CafeAlertWorker.KEY_PENDING_UPSERTS)
      val deletes = readPendingSet(com.example.util.CafeAlertWorker.KEY_PENDING_DELETES)
      deletes.removeAll { normalizedKey(it) == key }
      upserts.add(itemName.trim())
      pendingInventoryPrefs()?.edit()
        ?.putStringSet(com.example.util.CafeAlertWorker.KEY_PENDING_UPSERTS, upserts)
        ?.putStringSet(com.example.util.CafeAlertWorker.KEY_PENDING_DELETES, deletes)
        ?.apply()
      refreshPendingInventorySyncCount()
    }
  }

  private fun clearInventoryPendingUpsert(itemName: String) {
    val key = normalizedKey(itemName)
    if (key.isEmpty()) return
    synchronized(pendingInventoryLock) {
      val upserts = readPendingSet(com.example.util.CafeAlertWorker.KEY_PENDING_UPSERTS)
      val removed = upserts.removeAll { normalizedKey(it) == key }
      if (removed) {
        writePendingSet(com.example.util.CafeAlertWorker.KEY_PENDING_UPSERTS, upserts)
      }
    }
  }

  private fun markInventoryPendingDelete(itemName: String) {
    val key = normalizedKey(itemName)
    if (key.isEmpty()) return
    synchronized(pendingInventoryLock) {
      val upserts = readPendingSet(com.example.util.CafeAlertWorker.KEY_PENDING_UPSERTS)
      val deletes = readPendingSet(com.example.util.CafeAlertWorker.KEY_PENDING_DELETES)
      upserts.removeAll { normalizedKey(it) == key }
      deletes.add(itemName.trim())
      pendingInventoryPrefs()?.edit()
        ?.putStringSet(com.example.util.CafeAlertWorker.KEY_PENDING_UPSERTS, upserts)
        ?.putStringSet(com.example.util.CafeAlertWorker.KEY_PENDING_DELETES, deletes)
        ?.apply()
      refreshPendingInventorySyncCount()
    }
  }

  private fun clearInventoryPendingDelete(itemName: String) {
    val key = normalizedKey(itemName)
    if (key.isEmpty()) return
    synchronized(pendingInventoryLock) {
      val deletes = readPendingSet(com.example.util.CafeAlertWorker.KEY_PENDING_DELETES)
      val removed = deletes.removeAll { normalizedKey(it) == key }
      if (removed) {
        writePendingSet(com.example.util.CafeAlertWorker.KEY_PENDING_DELETES, deletes)
      }
    }
  }

  private fun isInventoryPendingUpsert(itemName: String): Boolean {
    val key = normalizedKey(itemName)
    return synchronized(pendingInventoryLock) {
      readPendingSet(com.example.util.CafeAlertWorker.KEY_PENDING_UPSERTS).any { normalizedKey(it) == key }
    }
  }

  private fun isInventoryPendingDelete(itemName: String): Boolean {
    val key = normalizedKey(itemName)
    return synchronized(pendingInventoryLock) {
      readPendingSet(com.example.util.CafeAlertWorker.KEY_PENDING_DELETES).any { normalizedKey(it) == key }
    }
  }

  private fun clearAllPendingInventorySync() {
    synchronized(pendingInventoryLock) {
      pendingInventoryPrefs()?.edit()?.clear()?.apply()
      _pendingInventorySyncCount.value = 0
      _inventorySyncError.value = null
    }
  }

  fun clearInventorySyncError() {
    _inventorySyncError.value = null
  }

  private fun syncInventoryWithRetryState(item: InventoryItem, isStockOnlyUpdate: Boolean = false) {
    markInventoryPendingUpsert(item.itemName)
    val sync = firebaseSync ?: return
    sync.syncInventoryItem(item, isStockOnlyUpdate = isStockOnlyUpdate) { success, err ->
      if (success) {
        clearInventoryPendingUpsert(item.itemName)
        if (_pendingInventorySyncCount.value == 0) {
          _inventorySyncError.value = null
        }
      } else if (!err.isNullOrBlank()) {
        _inventorySyncError.value = null
        Log.w("CafeRepository", "Queued silent inventory sync retry for ${item.itemName}: $err")
      }
    }
  }

  private fun deleteInventoryWithRetryState(itemName: String) {
    markInventoryPendingDelete(itemName)
    val sync = firebaseSync ?: return
    sync.deleteInventoryItemFromFirestore(itemName) { success, err ->
      if (success) {
        clearInventoryPendingDelete(itemName)
        if (_pendingInventorySyncCount.value == 0) {
          _inventorySyncError.value = null
        }
      } else if (!err.isNullOrBlank()) {
        _inventorySyncError.value = null
        Log.w("CafeRepository", "Queued silent inventory delete retry for $itemName: $err")
      }
    }
  }

  fun flushPendingInventorySyncs() {
    val sync = firebaseSync ?: return
    if (sync.currentFirebaseUid() == null) return
    val pendingDeletes = synchronized(pendingInventoryLock) {
      readPendingSet(com.example.util.CafeAlertWorker.KEY_PENDING_DELETES).toList()
    }
    val pendingUpserts = synchronized(pendingInventoryLock) {
      readPendingSet(com.example.util.CafeAlertWorker.KEY_PENDING_UPSERTS).toList()
    }
    pendingDeletes.forEach { delName ->
      sync.deleteInventoryItemFromFirestore(delName) { success, _ ->
        if (success) {
          clearInventoryPendingDelete(delName)
          if (_pendingInventorySyncCount.value == 0) _inventorySyncError.value = null
        }
      }
    }
    if (pendingUpserts.isNotEmpty()) {
      repoScope.launch {
        pendingUpserts.forEach { upsertName ->
          val localItem = inventoryDao?.getInventoryItemIgnoreCase(upsertName)?.toDomain()
            ?: _inventory.value.find { it.itemName.equals(upsertName, ignoreCase = true) }
          if (localItem == null) {
            clearInventoryPendingUpsert(upsertName)
          } else {
            sync.syncInventoryItem(localItem) { success, _ ->
              if (success) {
                clearInventoryPendingUpsert(localItem.itemName)
                if (_pendingInventorySyncCount.value == 0) _inventorySyncError.value = null
              }
            }
          }
        }
      }
    }
  }

  private val _pendingSyncCount = MutableStateFlow(0)
  val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

  private val _isSyncingPendingOrders = MutableStateFlow(false)
  val isSyncingPendingOrders: StateFlow<Boolean> = _isSyncingPendingOrders.asStateFlow()

  fun initDatabase(context: Context) {
    appContext = context.applicationContext
    refreshPendingInventorySyncCount()
    val db = CafeDatabase.getDatabase(context)
    cafeDatabase = db
    val dao = db.orderDao()
    orderDao = dao
    val invDao = db.inventoryDao()
    inventoryDao = invDao
    val recDao = db.recipeDao()
    recipeDao = recDao
    val uDao = db.userDao()
    userDao = uDao
    val tDao = db.tableDao()
    tableDao = tDao
    val swDao = db.servewareDao()
    servewareDao = swDao
    val srDao = db.shiftReconciliationDao()
    shiftReconciliationDao = srDao
    val mDao = db.menuItemDao()
    menuItemDao = mDao

    val sessionPrefs = context.getSharedPreferences("gahwa_auth_session", Context.MODE_PRIVATE)
    val savedCafeId = sessionPrefs.getString("cafe_id", "").orEmpty()
    val savedCafeName = sessionPrefs.getString("cafe_name", "").orEmpty()
    if (savedCafeId.isNotBlank()) {
      _activeCafeId.value = normalizeCafeCode(savedCafeId)
    }
    if (savedCafeName.isNotBlank()) {
      _activeCafeName.value = savedCafeName
    }

    initFirebase(context)
    if (_activeCafeId.value.isNotBlank()) {
      firebaseSync?.setActiveCafeContext(_activeCafeId.value, _activeCafeName.value)
    }

    // Multi-cafe commercial release: no pre-seeded sample staff accounts.
    // Cafes create independent workspaces and Managers/Staff register directly in the app.
    repoScope.launch {
      refreshUsersList()
      if (_activeCafeId.value.isBlank()) {
        val inferred = getCurrentEntities().firstOrNull { it.cafeId.isNotBlank() }
        if (inferred != null) {
          val normId = normalizeCafeCode(inferred.cafeId)
          _activeCafeId.value = normId
          if (_activeCafeName.value.isBlank() && inferred.cafeName.isNotBlank()) {
            _activeCafeName.value = inferred.cafeName
          }
          firebaseSync?.setActiveCafeContext(normId, _activeCafeName.value)
        }
      }
    }

    // Seed/Load table states in the database
    repoScope.launch {
      val savedTables = tDao.getAllTables()
      if (savedTables.isEmpty()) {
        val initialEntities = _tables.value.map { table ->
          CafeTableEntity(
            id = table.id,
            number = table.number,
            room = table.room,
            isOccupied = table.isOccupied,
            cleanliness = table.cleanliness.name,
            assignedWaiter = table.assignedWaiter,
            activeOrderId = table.activeOrderId
          )
        }
        tDao.insertTables(initialEntities)
      } else {
        _tables.value = savedTables.map { entity ->
          CafeTable(
            id = entity.id,
            number = entity.number,
            room = entity.room,
            isOccupied = entity.isOccupied,
            cleanliness = try { TableCleanliness.valueOf(entity.cleanliness) } catch (e: Exception) { TableCleanliness.CLEAN },
            assignedWaiter = entity.assignedWaiter,
            activeOrderId = entity.activeOrderId
          )
        }
      }
    }

    if (networkMonitor == null) {
      val monitor = NetworkConnectivityMonitor(context)
      networkMonitor = monitor
      monitor.startMonitoring(
        onNetworkRestored = {
          android.util.Log.d("CafeRepository", "Network connection restored! Triggering auto-sync of cached orders...")
          syncPendingOrdersToCloud()
        }
      )
    }

    repoScope.launch {
      val savedEntities = dao.getAllOrders()
      // Purge any previously saved sample/seed orders to guarantee a clean database
      val realEntities = savedEntities.filterNot { it.id.startsWith("seed_") }
      if (savedEntities.size != realEntities.size) {
        savedEntities.filter { it.id.startsWith("seed_") }.forEach {
          dao.deleteOrderById(it.id)
        }
      }
      if (realEntities.isNotEmpty()) {
        val domainOrders = realEntities.map { it.toDomainModel() }
        _orders.update { current ->
          val currentIds = current.associateBy { it.id }
          val merged = domainOrders.map { saved ->
            currentIds[saved.id] ?: saved
          }
          val savedIds = domainOrders.map { it.id }.toSet()
          val unsaved = current.filter { it.id !in savedIds && !it.id.startsWith("seed_") }
          (merged + unsaved).sortedByDescending { it.timestamp }
        }
      } else {
        // Commercial production mode: purge only seed_ entries without clobbering already-arrived remote orders
        _orders.update { current -> current.filterNot { it.id.startsWith("seed_") } }
      }

      // Collect pending sync count
      val pending = dao.getPendingSyncOrders()
      _pendingSyncCount.value = pending.size

      // Load durable serveware tracking records
      val savedServeware = swDao.getAllRecords().map { it.toDomainModel() }
      if (savedServeware.isNotEmpty()) {
        _servewareRecords.update { current ->
          val map = current.associateBy { it.orderId }.toMutableMap()
          savedServeware.forEach { rec -> if (!map.containsKey(rec.orderId)) map[rec.orderId] = rec }
          map.values.sortedByDescending { it.createdAt }
        }
      }
      // Ensure any persisted dine-in orders lacking a serveware record get one derived automatically
      _orders.value.forEach { ord ->
        ensureServewareRecordForOrder(ord, syncToCloud = false)
      }

      // Load durable EOD shift reconciliations keyed by unique date+waiter ID
      val savedRecons = srDao.getAllReconciliations().map { it.toDomainModel() }
      if (savedRecons.isNotEmpty()) {
        _shiftReconciliations.update { current ->
          val map = current.toMutableMap()
          savedRecons.forEach { rec -> map.putIfAbsent(rec.id, rec) }
          map
        }
      }
    }

    // Seed Inventory & Recipes BEFORE starting the reactive collector to avoid startup races
    repoScope.launch {
      val existingInventory = invDao.getAllInventory()
      if (existingInventory.isEmpty()) {
        val defaultIngredients = listOf(
          InventoryEntity("Coffee Beans (የቡና ፍሬ)", current_stock = 45.0, unit_cost = 250.0, low_stock_threshold = 5.0, unit = "kg"),
          InventoryEntity("Fresh Milk (ትኩስ ወተት)", current_stock = 35.0, unit_cost = 50.0, low_stock_threshold = 8.0, unit = "L"),
          InventoryEntity("Tea Leaves (የሻይ ቅጠል)", current_stock = 18.0, unit_cost = 180.0, low_stock_threshold = 3.0, unit = "kg"),
          InventoryEntity("Sugar (ስኳር)", current_stock = 55.0, unit_cost = 110.0, low_stock_threshold = 10.0, unit = "kg"),
          InventoryEntity("Eggs (እንቁላል)", current_stock = 140.0, unit_cost = 18.0, low_stock_threshold = 30.0, unit = "pcs"),
          InventoryEntity("Injera (እንጀራ)", current_stock = 110.0, unit_cost = 14.0, low_stock_threshold = 25.0, unit = "pcs"),
          InventoryEntity("Teff/Shiro Flour (የሽሮ ዱቄት)", current_stock = 30.0, unit_cost = 140.0, low_stock_threshold = 5.0, unit = "kg"),
          InventoryEntity("Butter / Niter Qibe (ንፁህ ለጋ ቅቤ)", current_stock = 12.0, unit_cost = 650.0, low_stock_threshold = 2.5, unit = "kg"),
          InventoryEntity("Bread / Loaf (ዳቦ)", current_stock = 75.0, unit_cost = 12.0, low_stock_threshold = 15.0, unit = "pcs"),
          InventoryEntity("Cake Slices (ኬክ ተቆራጭ)", current_stock = 20.0, unit_cost = 30.0, low_stock_threshold = 10.0, unit = "pcs"),
          InventoryEntity("Fish Fillet (የተመረጠ አሳ)", current_stock = 22.0, unit_cost = 280.0, low_stock_threshold = 5.0, unit = "kg"),
          InventoryEntity("Fresh Avocado (አቮካዶ)", current_stock = 28.0, unit_cost = 70.0, low_stock_threshold = 6.0, unit = "kg"),
          InventoryEntity("Fresh Mango (ማንጎ)", current_stock = 24.0, unit_cost = 80.0, low_stock_threshold = 5.0, unit = "kg"),
          InventoryEntity("Bottled Water 1L (ውሃ 1ሊ)", current_stock = 50.0, unit_cost = 25.0, low_stock_threshold = 12.0, unit = "pcs"),
          InventoryEntity("Soft Drinks (የታሸገ ለስላሳ)", current_stock = 24.0, unit_cost = 32.0, low_stock_threshold = 10.0, unit = "pcs"),
          InventoryEntity("Takeaway Containers (የማሸጊያ እቃ)", current_stock = 90.0, unit_cost = 4.0, low_stock_threshold = 20.0, unit = "pcs")
        )
        invDao.insertAll(defaultIngredients)

        val defaultRecipes = listOf(
          RecipeEntity("m1", "Coffee Beans (የቡና ፍሬ)", 0.02),
          RecipeEntity("m1", "Sugar (ስኳር)", 0.01),
          RecipeEntity("m2", "Coffee Beans (የቡና ፍሬ)", 0.02),
          RecipeEntity("m2", "Fresh Milk (ትኩስ ወተት)", 0.15),
          RecipeEntity("m2", "Sugar (ስኳር)", 0.01),
          RecipeEntity("m3", "Coffee Beans (የቡና ፍሬ)", 0.04),
          RecipeEntity("m3", "Fresh Milk (ትኩስ ወተት)", 0.20),
          RecipeEntity("m3", "Sugar (ስኳር)", 0.01),
          RecipeEntity("m4", "Fresh Milk (ትኩስ ወተት)", 0.25),
          RecipeEntity("m4", "Coffee Beans (የቡና ፍሬ)", 0.01),
          RecipeEntity("m4", "Sugar (ስኳር)", 0.01),
          RecipeEntity("m5", "Fresh Milk (ትኩስ ወተት)", 0.30),
          RecipeEntity("m5", "Sugar (ስኳር)", 0.01),
          RecipeEntity("m6", "Tea Leaves (የሻይ ቅጠል)", 0.015),
          RecipeEntity("m6", "Sugar (ስኳር)", 0.02),
          RecipeEntity("m11", "Eggs (እንቁላል)", 3.0),
          RecipeEntity("m11", "Injera (እንጀራ)", 1.0),
          RecipeEntity("m11", "Butter / Niter Qibe (ንፁህ ለጋ ቅቤ)", 0.02),
          RecipeEntity("m12", "Eggs (እንቁላል)", 3.0),
          RecipeEntity("m12", "Injera (እንጀራ)", 1.0),
          RecipeEntity("m12", "Butter / Niter Qibe (ንፁህ ለጋ ቅቤ)", 0.03),
          RecipeEntity("m13", "Bread / Loaf (ዳቦ)", 2.0),
          RecipeEntity("m13", "Butter / Niter Qibe (ንፁህ ለጋ ቅቤ)", 0.02),
          RecipeEntity("m16", "Injera (እንጀራ)", 2.0),
          RecipeEntity("m16", "Butter / Niter Qibe (ንፁህ ለጋ ቅቤ)", 0.03),
          RecipeEntity("m21", "Butter / Niter Qibe (ንፁህ ለጋ ቅቤ)", 0.06),
          RecipeEntity("m21", "Bread / Loaf (ዳቦ)", 2.0),
          RecipeEntity("m26", "Cake Slices (ኬክ ተቆራጭ)", 1.0),
          RecipeEntity("m27", "Bread / Loaf (ዳቦ)", 1.0),
          RecipeEntity("m28", "Injera (እንጀራ)", 1.0),
          RecipeEntity("m30", "Teff/Shiro Flour (የሽሮ ዱቄት)", 0.15),
          RecipeEntity("m30", "Injera (እንጀራ)", 2.0),
          RecipeEntity("m30", "Butter / Niter Qibe (ንፁህ ለጋ ቅቤ)", 0.03),
          RecipeEntity("m31", "Teff/Shiro Flour (የሽሮ ዱቄት)", 0.12),
          RecipeEntity("m31", "Injera (እንጀራ)", 2.0),
          RecipeEntity("m53", "Fish Fillet (የተመረጠ አሳ)", 0.30),
          RecipeEntity("m53", "Injera (እንጀራ)", 1.0),
          RecipeEntity("m59", "Fresh Avocado (አቮካዶ)", 0.35),
          RecipeEntity("m59", "Sugar (ስኳር)", 0.01),
          RecipeEntity("m60", "Fresh Mango (ማንጎ)", 0.35),
          RecipeEntity("m60", "Sugar (ስኳር)", 0.01),
          RecipeEntity("m68", "Bottled Water 1L (ውሃ 1ሊ)", 1.0),
          RecipeEntity("m71", "Soft Drinks (የታሸገ ለስላሳ)", 1.0)
        )
        recDao.insertRecipes(defaultRecipes)
      }

      val allRecs = recDao.getAllRecipes()
      _recipes.value = allRecs.map { it.toDomain() }

      // Observe Inventory changes reactively ONLY after seeding completes, protecting pending local edits
      invDao.getAllInventoryFlow().collect { invEntities ->
        val domainList = invEntities.map { it.toDomain() }
        _inventory.update { current ->
          val memByKey = current.associateBy { normalizedKey(it.itemName) }
          domainList
            .filterNot { isInventoryPendingDelete(it.itemName) }
            .map { dbItem ->
              val mem = memByKey[normalizedKey(dbItem.itemName)]
              if (mem != null && (mem.updatedAt > dbItem.updatedAt || isInventoryPendingUpsert(dbItem.itemName))) {
                mem
              } else {
                dbItem
              }
            }
        }
        isInitialInventoryLoaded = true
        refreshActiveLowStockAlerts(_inventory.value)
      }
    }

    // Seed & load persisted Menu Items (catalog/availability only; trackStock stays false)
    repoScope.launch {
      val savedMenu = mDao.getAllMenuItemsList()
      if (savedMenu.isEmpty()) {
        val defaults = _menuItems.value.map { it.copy(trackStock = false) }
        val entities = defaults.map { MenuItemEntity.fromDomain(it) }
        mDao.insertAll(entities)
      } else {
        val domainMenu = savedMenu.map {
          val domain = it.toDomainModel()
          domain.copy(
            trackStock = false,
            isAvailable = if (domain.id == "m71" && domain.stockQuantity == 0 && domain.updatedAt == 0L) true else domain.isAvailable
          )
        }
        _menuItems.update { current ->
          val currentById = current.associateBy { it.id }
          val merged = domainMenu.map { saved ->
            val mem = currentById[saved.id]
            if (mem != null && mem.updatedAt > saved.updatedAt) mem.copy(trackStock = false) else saved
          }
          val savedIds = domainMenu.map { it.id }.toSet()
          val unsaved = current.filter { it.id !in savedIds && it.updatedAt > 0L }.map { it.copy(trackStock = false) }
          merged + unsaved
        }
      }
    }

    // Reactively observe pending sync count from Room
    repoScope.launch {
      dao.getPendingSyncOrdersFlow().collect { pendingList ->
        _pendingSyncCount.value = pendingList.size
      }
    }
  }

  private val _syncStatus = MutableStateFlow(CloudSyncStatus.LOCAL_ONLY)
  val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

  private val _syncMessage = MutableStateFlow("Offline Mode • ከመስመር ውጪ")
  val syncMessage: StateFlow<String> = _syncMessage.asStateFlow()

  private val _lastSyncedTime = MutableStateFlow<Long?>(null)
  val lastSyncedTime: StateFlow<Long?> = _lastSyncedTime.asStateFlow()

  private val _connectedProjectId = MutableStateFlow<String?>(null)
  val connectedProjectId: StateFlow<String?> = _connectedProjectId.asStateFlow()

  private val _dismissedLowStockNames = java.util.Collections.synchronizedSet(mutableSetOf<String>())

  private fun refreshActiveLowStockAlerts(
    inventoryList: List<InventoryItem> = _inventory.value
  ) {
    // Gate startup low-stock evaluation until local Room data finishes loading
    if (cafeDatabase != null && !isInitialInventoryLoaded) {
      return
    }
    val combined = mutableListOf<LowStockAlert>()
    val seenNames = mutableSetOf<String>()

    inventoryList.filter { it.isLowStock || it.isOutOfStock }.forEach { inv ->
      if (inv.itemName !in _dismissedLowStockNames && seenNames.add(inv.itemName)) {
        combined.add(
          LowStockAlert(
            itemName = inv.itemName,
            currentStock = inv.currentStock,
            threshold = inv.lowStockThreshold,
            unit = inv.unit
          )
        )
      }
    }

    inventoryList.filter { !it.isLowStock && !it.isOutOfStock }.forEach {
      _dismissedLowStockNames.remove(it.itemName)
    }

    _activeLowStockAlerts.update { current ->
      val currentIds = current.associateBy { it.itemName }
      combined.map { next ->
        val existing = currentIds[next.itemName]
        if (existing != null && existing.currentStock == next.currentStock && existing.threshold == next.threshold) {
          existing
        } else {
          next
        }
      }
    }
  }



  // 68 Menu Catalog items matching the official menu and prices
  private val _menuItems = MutableStateFlow(
    listOf(
      // Hot Drinks (ትኩስ መጠጦች)
      MenuItem("m1", "coffee (ቡና)", "ትኩስ መጠጦች", 35.0, "ትኩስ ጥቁር ቡና", costPrice = 14.0, stockQuantity = 85),
      MenuItem("m2", "Macchiato (ማኪያቶ)", "ትኩስ መጠጦች", 60.0, "ወተት ከቡና አረፋ ጋር", costPrice = 28.0, stockQuantity = 60),
      MenuItem("m3", "Double Macchiato (ደብል ማኪያቶ)", "ትኩስ መጠጦች", 100.0, "ድርብ እስፕሬሶ ማኪያቶ"),
      MenuItem("m4", "Milk with Coffee (ወተት በቡና)", "ትኩስ መጠጦች", 80.0, "ትኩስ ወተት በትንሽ ቡና"),
      MenuItem("m5", "Milk (ወተት)", "ትኩስ መጠጦች", 70.0, "ትኩስ የተፈላ ንፁህ ወተት"),
      MenuItem("m6", "Normal Tea (ኖርማል ሻይ)", "ትኩስ መጠጦች", 30.0, "ኖርማል ትኩስ ሻይ"),
      MenuItem("m7", "Tea (እስፔሻል ሻይ)", "ትኩስ መጠጦች", 100.0, "በቅመማ ቅመም የተዘጋጀ ልዩ ሻይ"),
      MenuItem("m8", "Kashir (ቀሽር)", "ትኩስ መጠጦች", 40.0, "ባህላዊ የቡና ቀሽር ሻይ"),
      MenuItem("m9", "pent (ለውዝ)", "ትኩስ መጠጦች", 60.0, "ጣፋጭ የለውዝ ትኩስ መጠጥ"),
      MenuItem("m10", "Tea & Coffee Mix (አስፐሪስ)", "ትኩስ መጠጦች", 40.0, "ትኩስ ሻይና ቡና ድብልቅ"),

      // Breakfast & Snacks (ቁርስ እና ፈጣን ምግብ)
      MenuItem("m11", "Enkulal Firfir (እንቁላል ፍርፍር)", "ቁርስ እና ፈጣን ምግብ", 150.0, "በሽንኩርትና ቃሪያ የተጠበሰ እንቁላል ፍርፍር"),
      MenuItem("m12", "Special Enkulal (እንቁላል ስፔሻል)", "ቁርስ እና ፈጣን ምግብ", 150.0, "በልዩ ቅመሞች የተጠበሰ እንቁላል"),
      MenuItem("m13", "Ful (ፉል)", "ቁርስ እና ፈጣን ምግብ", 120.0, "ትኩስ ፉል በዘይትና በቅመሞች"),
      MenuItem("m14", "Special Ful (ፉል ስፔሻል)", "ቁርስ እና ፈጣን ምግብ", 150.0, "በእንቁላል፣ አይብና እርጎ የቀረበ ፉል"),
      MenuItem("m15", "zamne (ዘመን)", "ቁርስ እና ፈጣን ምግብ", 150.0, "ልዩ የዘመን ቁርስ"),
      MenuItem("m16", "Firfir (ፍርፍር)", "ቁርስ እና ፈጣን ምግብ", 170.0, "በቅቤና በርበሬ የተዘጋጀ የእንጀራ ፍርፍር"),
      MenuItem("m17", "Special Firfir (ፍርፍር ስፔሻል)", "ቁርስ እና ፈጣን ምግብ", 190.0, "በእንቁላል ወይም ስጋ የታጀበ ልዩ ፍርፍር"),
      MenuItem("m18", "Pasta & Firfir (ፓስታና ፍርፍር)", "ቁርስ እና ፈጣን ምግብ", 170.0, "የፓስታና የፍርፍር ቅልቅል"),
      MenuItem("m19", "Sudan Ful (ሱዳን ፉል)", "ቁርስ እና ፈጣን ምግብ", 170.0, "በባህላዊ የሱዳን መንገድ የተዘጋጀ ፉል"),
      MenuItem("m20", "Ayeb be Enkulal (አይብ በእንቁላል)", "ቁርስ እና ፈጣን ምግብ", 200.0, "የተጠበሰ እንቁላል ከለስላሳ አይብ ጋር"),
      MenuItem("m21", "Chechebsa (ቸቸብሳ)", "ቁርስ እና ፈጣን ምግብ", 200.0, "በተነጠረ ለጋ ቅቤና በርበሬ የተጠበሰ ቂጣ"),
      MenuItem("m23", "Fatira (ፈጢራ)", "ቁርስ እና ፈጣን ምግብ", 150.0, "ትኩስ ፈጢራ"),
      MenuItem("m24", "Special Fatira (ፈጢራ ስፔሻል)", "ቁርስ እና ፈጣን ምግብ", 170.0, "በእንቁላልና ማር የቀረበ ልዩ ፈጢራ"),
      MenuItem("m25", "Enkulal Sandwich Special (እንቁላል ሳንድዊች ስፔሻል)", "ቁርስ እና ፈጣን ምግብ", 170.0, "በዳቦ የተዘጋጀ ልዩ የእንቁላል ሳንድዊች"),
      MenuItem("m26", "Cake (ኬክ ተቆራጭ)", "ቁርስ እና ፈጣን ምግብ", 70.0, "ጣፋጭ የተቆረጠ ኬክ", costPrice = 30.0, trackStock = false),
      MenuItem("m27", "bred (ዳቦ)", "ቁርስ እና ፈጣን ምግብ", 20.0, "ትኩስ ዳቦ"),
      MenuItem("m28", "enjara (እንጀራ)", "ቁርስ እና ፈጣን ምግብ", 25.0, "ንፁህ የጤፍ እንጀራ"),

      // Traditional & Main Dishes (ባህላዊ እና ዋና ምግቦች)
      MenuItem("m30", "Tegabino (ተጋቢኖ)", "ባህላዊ እና ዋና ምግቦች", 190.0, "በትኩሱ በሸክላ ድስት የሚንተከተክ ተጋቢኖ"),
      MenuItem("m31", "Shiro Wot (ሽሮ ፈሰስ)", "ባህላዊ እና ዋና ምግቦች", 190.0, "ጣፋጭ የሽሮ ፈሰስ ወጥ በእንጀራ"),
      MenuItem("m32", "Shiro be Atkilt (ሽሮ አትክልት)", "ባህላዊ እና ዋና ምግቦች", 200.0, "ሽሮ ከተለያዩ አትክልቶች ጋር"),
      MenuItem("m33", "Gomen/Tegabino (ጎመን ተጋቢኖ)", "ባህላዊ እና ዋና ምግቦች", 200.0, "የተጋቢኖና የጎመን ውህደት"),
      MenuItem("m34", "Misir be Ayeb (ምስር በአይብ)", "ባህላዊ እና ዋና ምግቦች", 220.0, "የምስር ወጥ ከአይብ ጋር"),
      MenuItem("m35", "Pasta be sego (ፓስታ በስጎ)", "ባህላዊ እና ዋና ምግቦች", 190.0, "የተቀቀለ ፓስታ በቀይ የስጎ መረቅ"),
      MenuItem("m36", "Pasta be Atkilt (ፓስታ በአትክልት)", "ባህላዊ እና ዋና ምግቦች", 190.0, "ፓስታ ከተጠበሱ አትክልቶች ጋር"),
      MenuItem("m37", "Pasta be Enkulal (ፓስታ በእንቁላል)", "ባህላዊ እና ዋና ምግቦች", 200.0, "ፓስታ ከተጠበሰ እንቁላል ጋር"),
      MenuItem("m38", "Rice be Sego (ሩዝ በሰጎ)", "ባህላዊ እና ዋና ምግቦች", 190.0, "ነጭ ሩዝ በጣፋጭ የስጎ ወጥ"),
      MenuItem("m39", "Rice be Atkilt (ሩዝ በአትክልት)", "ባህላዊ እና ዋና ምግቦች", 190.0, "ሩዝ ከተደባለቁ አትክልቶች ጋር"),
      MenuItem("m40", "Rice be Enkulal (ሩዝ በእንቁላል)", "ባህላዊ እና ዋና ምግቦች", 200.0, "ሩዝ ከተጠበሰ እንቁላል ጋር"),
      MenuItem("m41", "Special (የቤቱ ስፔሻል)", "ባህላዊ እና ዋና ምግቦች", 300.0, "የካፌው ልዩና የተሟላ የቤቱ ስፔሻል ምግብ"),
      MenuItem("m42", "Gomen tebs (ጎመን ጥብስ)", "ባህላዊ እና ዋና ምግቦች", 190.0, "በሽንኩርትና ቃሪያ የተጠበሰ ትኩስ ጎመን"),
      MenuItem("m43", "Gomen Kitfo (ጎመን ክትፎ)", "ባህላዊ እና ዋና ምግቦች", 220.0, "በቅቤና አይብ የተዘጋጀ የጎመን ክትፎ"),
      MenuItem("m44", "yetkamamchi (የተቀመመች)", "ባህላዊ እና ዋና ምግቦች", 220.0, "ልዩ የተቀመመች ባህላዊ ምግብ"),
      MenuItem("m45", "Abros (አበሮስ)", "ባህላዊ እና ዋና ምግቦች", 230.0, "ጣፋጭ ባህላዊ አበሮስ"),
      MenuItem("m46", "Special Tegabino (ስፔሻል ተጋቢኖ)", "ባህላዊ እና ዋና ምግቦች", 220.0, "በልዩ ቅመሞች የቀረበ ተጋቢኖ"),
      MenuItem("m47", "collection (ኮሌክሽን)", "ባህላዊ እና ዋና ምግቦች", 200.0, "የተለያዩ ምግቦች ጥንቅር"),
      MenuItem("m48", "Mahberawi (ማህበራዊ)", "ባህላዊ እና ዋና ምግቦች", 230.0, "ለአንድ ላይ የሚቀርብ ማህበራዊ በያይነት"),
      MenuItem("m49", "Agelegle (አገልግል)", "ባህላዊ እና ዋና ምግቦች", 350.0, "በባህላዊ አገልግል የቀረበ የበለፀገ ምግብ"),
      MenuItem("m50", "Ergo (እርጎ)", "ባህላዊ እና ዋና ምግቦች", 120.0, "ቀዝቃዛና ንፁህ እርጎ"),

      // Fish Specials (የዓሳ ምግቦች)
      MenuItem("m52", "Asa Gulashe (አሳ ጉላሽ)", "የዓሳ ምግቦች", 330.0, "ጣፋጭ የዓሳ ጉላሽ መረቅ በእንጀራ ወይም ዳቦ"),
      MenuItem("m53", "Asa Lableb (አሳ ለብለብ)", "የዓሳ ምግቦች", 330.0, "በትኩሱ የቀረበ የአሳ ለብለብ"),
      MenuItem("m54", "gomen be Asa (ጐመን በአሳ)", "የዓሳ ምግቦች", 330.0, "የጎመንና የአሳ ጣፋጭ ውህደት"),
      MenuItem("m55", "Asa Dulet (አሳ ዱለት)", "የዓሳ ምግቦች", 330.0, "በሽንኩርትና ቃሪያ የተከተፈ የአሳ ዱለት"),
      MenuItem("m56", "Asa shkla (አሳ ሸክላ)", "የዓሳ ምግቦች", 330.0, "በትኩስ የሸክላ ሳህን የሚንተከተክ አሳ"),
      MenuItem("m57", "Asa finger (አሳ ፊንገር)", "የዓሳ ምግቦች", 330.0, "በዘይት የተጠበሰ ጥርት ያለ አሳ ፊንገር"),
      MenuItem("m58", "Asa kotelet (አሳ ኮተሌት)", "የዓሳ ምግቦች", 330.0, "የተጠበሰ ጣፋጭ የአሳ ኮተሌት"),

      // Juices & Cold Drinks (ትኩስ ጁስ እና ለስላሳ መጠጦች)
      MenuItem("m59", "Avocado (አቮካዶ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 150.0, "ትኩስ የተፈጥሮ አቮካዶ ጁስ"),
      MenuItem("m60", "Mango (ማንጎ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 150.0, "ጣፋጭ የማንጎ ጁስ"),
      MenuItem("m61", "Mixed Fruit Spris (ስፕሪስ ጁስ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 150.0, "የተለያዩ ፍራፍሬዎች ድብልቅ ስፕሪስ ጁስ"),
      MenuItem("m62", "telba (ተልባ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 150.0, "የተፈጥሮ የተልባ መጠጥ"),
      MenuItem("m63", "Special Juice (ስፔሻል ጁስ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 170.0, "ልዩ የተመረጡ ፍራፍሬዎች ጁስ"),
      MenuItem("m64", "Special telba (ስፔሻል ተልባ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 170.0, "በልዩ መንገድ የተዘጋጀ ተልባ"),
      MenuItem("m65", "Pineapple (አናናስ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 170.0, "ትኩስ የአናናስ ጁስ"),
      MenuItem("m66", "Habhab (ሀብሀብ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 170.0, "ቀዝቃዛና ጣፋጭ የሀብሀብ ጁስ"),
      MenuItem("m67", "Fruit Punch (ፍሩት ፑንች)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 220.0, "የተለያዩ ትኩስ ፍራፍሬዎች ፑንች"),
      MenuItem("m68", "Water 1L (ውሃ 1ሊትር)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 50.0, "1 ሊትር የታሸገ ውሃ"),
      MenuItem("m69", "Water 0.5L (ውሃ 1/2ሊትር)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 40.0, "ግማሽ ሊትር የታሸገ ውሃ"),
      MenuItem("m70", "Water 0.25L (ውሃ 1/4ሊትር)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 30.0, "ሩብ ሊትር የታሸገ ውሃ"),
      MenuItem("m71", "Soft Drink (ለስላሳ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 60.0, "ቀዝቃዛ የታሸገ ለስላሳ መጠጥ", costPrice = 32.0, isAvailable = true, trackStock = false)
    )
  )
  val menuItems: StateFlow<List<MenuItem>> = _menuItems.asStateFlow()

  // Live Orders queue - starts clean with no sample orders
  private val _orders = MutableStateFlow<List<CafeOrder>>(emptyList())
  val orders: StateFlow<List<CafeOrder>> = _orders.asStateFlow()

  // Registered waiters populated dynamically as real waitstaff sign up or are added by Manager
  private val _waiters = MutableStateFlow<List<WaiterProfile>>(emptyList())
  val waiters: StateFlow<List<WaiterProfile>> = _waiters.asStateFlow()

  // Registered cashiers populated dynamically from registered accounts
  private val _cashiers = MutableStateFlow<List<CashierProfile>>(emptyList())
  val cashiers: StateFlow<List<CashierProfile>> = _cashiers.asStateFlow()

  private val _selectedCashier = MutableStateFlow<CashierProfile?>(null)
  val selectedCashier: StateFlow<CashierProfile?> = _selectedCashier.asStateFlow()

  fun setSelectedCashier(cashier: CashierProfile?) {
    _selectedCashier.value = cashier
  }

  // Bank Deposits (Cash transferred to Bank) - starts clean with zero sample records
  private val _bankDeposits = MutableStateFlow<List<BankDepositRecord>>(emptyList())
  val bankDeposits: StateFlow<List<BankDepositRecord>> = _bankDeposits.asStateFlow()

  fun recordBankDeposit(
    amount: Double,
    bankName: String,
    accountNumber: String,
    referenceNumber: String,
    cashierName: String,
    note: String? = null
  ): BankDepositRecord {
    val deposit = BankDepositRecord(
      id = "dep_${System.currentTimeMillis()}",
      timestamp = System.currentTimeMillis(),
      amount = amount,
      bankName = bankName,
      accountNumber = accountNumber,
      referenceNumber = referenceNumber,
      cashierName = cashierName,
      note = note
    )
    _bankDeposits.update { listOf(deposit) + it }
    firebaseSync?.syncBankDeposit(deposit)
    return deposit
  }

  // Tables for Main room and Open Space (1 to 9 each) - starts completely available
  private val _tables = MutableStateFlow(
    buildList {
      // Main room tables 1 to 9
      for (i in 1..9) {
        add(
          CafeTable(
            id = "main_$i",
            number = i,
            room = "Main room",
            isOccupied = false,
            assignedWaiter = null
          )
        )
      }
      // Open Space tables 1 to 9
      for (i in 1..9) {
        add(
          CafeTable(
            id = "open_$i",
            number = i,
            room = "Open Space",
            isOccupied = false,
            assignedWaiter = null
          )
        )
      }
    }
  )
  val tables: StateFlow<List<CafeTable>> = _tables.asStateFlow()

  private val _shiftReconciliations = MutableStateFlow<Map<String, WaiterShiftReconciliation>>(emptyMap())
  val shiftReconciliations: StateFlow<Map<String, WaiterShiftReconciliation>> = _shiftReconciliations.asStateFlow()

  private val _shiftReconSyncStates = MutableStateFlow<Map<String, ShiftReconciliationSyncState>>(emptyMap())
  val shiftReconSyncStates: StateFlow<Map<String, ShiftReconciliationSyncState>> = _shiftReconSyncStates.asStateFlow()

  private val _servewareRecords = MutableStateFlow<List<ServewareControlRecord>>(emptyList())
  val servewareRecords: StateFlow<List<ServewareControlRecord>> = _servewareRecords.asStateFlow()

  private var nextOrderNumber = 101

  fun wipeAndResetAllData(context: Context) {
    repoScope.launch {
      // 1. Clear database tables
      orderDao?.clearAllOrders()
      userDao?.clearAllUsers()
      tableDao?.clearAllTables()
      inventoryDao?.clearAll()
      menuItemDao?.clearAll()
      recipeDao?.clearAll()
      servewareDao?.clearAll()
      shiftReconciliationDao?.clearAll()

      // 2. Clear in-memory state
      _orders.value = emptyList()
      _activeLowStockAlerts.value = emptyList()
      _bankDeposits.value = emptyList()
      _shiftReconciliations.value = emptyMap()
      _shiftReconSyncStates.value = emptyMap()
      _servewareRecords.value = emptyList()
      _waiters.value = emptyList()
      _cashiers.value = emptyList()
      _selectedCashier.value = null
      _users.value = emptyList()
      _registeredAccounts.value = emptyList()
      _staffInvites.value = emptyList()
      _locallyDeductedOrderIds.clear()
      cloudManagerLockKnown = false
      _hasRegisteredManager.value = false
      _activeCafeId.value = ""
      _activeCafeName.value = ""
      firebaseSync?.clearActiveCafeContext()
      _passwordResetRequests.value = emptySet()

      // 3. Clear app session/data SharedPreferences (intentionally preserving gahwa_license_vault)
      context.getSharedPreferences("gahwa_auth_session", Context.MODE_PRIVATE).edit().clear().apply()
      context.getSharedPreferences("gahwa_security_prefs", Context.MODE_PRIVATE).edit().clear().apply()
      context.getSharedPreferences("gahwa_firebase_prefs", Context.MODE_PRIVATE).edit().clear().apply()
      context.getSharedPreferences("gahwa_cafe_prefs", Context.MODE_PRIVATE).edit().clear().apply()
      clearAllPendingInventorySync()
      isInitialInventoryLoaded = false
      _inventory.value = emptyList()
      _recipes.value = emptyList()
      _dismissedLowStockNames.clear()

      // 4. Re-initialize tables & inventory cleanly
      initDatabase(context)
    }
  }

  fun initFirebase(context: Context) {
    appContext = context.applicationContext
    if (firebaseSync == null) {
      try {
        val service = FirebaseSyncService(context)
        firebaseSync = service
        repoScope.launch {
          service.syncStatus.collect { status -> _syncStatus.value = status }
        }
        repoScope.launch {
          service.syncMessage.collect { msg -> _syncMessage.value = msg }
        }
        repoScope.launch {
          service.lastSyncedTime.collect { time -> _lastSyncedTime.value = time }
        }
        repoScope.launch {
          service.connectedProjectId.collect { id -> _connectedProjectId.value = id }
        }
        service.startRealtimeOrdersSync { remoteOrders ->
          _orders.update { current ->
            val currentMap = current.associateBy { it.id }.toMutableMap()
            val toPersist = mutableListOf<OrderEntity>()
            for (remote in remoteOrders) {
              val local = currentMap[remote.id]
              if (local == null || !local.syncPending) {
                currentMap[remote.id] = remote
                toPersist.add(OrderEntity.fromDomainModel(remote, isSynced = true, syncPending = false))
              }
            }
            if (toPersist.isNotEmpty()) {
              orderDao?.let { dao ->
                repoScope.launch {
                  dao.insertOrders(toPersist)
                }
              }
            }
            currentMap.values.sortedByDescending { it.timestamp }
          }
          remoteOrders.forEach { remote ->
            ensureServewareRecordForOrder(remote, syncToCloud = false)
          }
        }
        service.setOnOrderSyncedListener { orderId ->
          _orders.update { list ->
            list.map { if (it.id == orderId) it.copy(isSyncedToCloud = true, syncPending = false) else it }
          }
          orderDao?.let { dao ->
            repoScope.launch {
              dao.updateSyncStatus(orderId, isSynced = true, syncPending = false)
            }
          }
        }
        service.startRealtimeBankDepositsSync { remoteDeposits ->
          _bankDeposits.update { current ->
            val currentMap = current.associateBy { it.id }.toMutableMap()
            for (remote in remoteDeposits) {
              currentMap[remote.id] = remote
            }
            currentMap.values.sortedByDescending { it.timestamp }
          }
        }
        service.startRealtimeServewareSync { remoteRecords ->
          _servewareRecords.update { current ->
            val map = current.associateBy { it.id }.toMutableMap()
            val toPersist = mutableListOf<ServewareEntity>()
            for (remote in remoteRecords) {
              val local = map[remote.id]
              if (local == null || remote.status.ordinal >= local.status.ordinal) {
                map[remote.id] = remote
                toPersist.add(ServewareEntity.fromDomainModel(remote))
              }
            }
            if (toPersist.isNotEmpty()) {
              servewareDao?.let { dao ->
                repoScope.launch { dao.insertRecords(toPersist) }
              }
            }
            map.values.sortedByDescending { it.createdAt }
          }
        }
        service.startRealtimeShiftReconciliationsSync { remoteRecons ->
          _shiftReconciliations.update { current ->
            val map = current.toMutableMap()
            val toPersist = mutableListOf<ShiftReconciliationEntity>()
            val syncedIds = mutableSetOf<String>()
            for (remote in remoteRecons) {
              val local = map[remote.id]
              val remoteWins = when {
                local == null -> true
                remote.cashierVerified && !local.cashierVerified -> true
                remote.cashierVerified && local.cashierVerified ->
                  (remote.cashierVerifiedAt ?: 0L) >= (local.cashierVerifiedAt ?: 0L)
                local.cashierVerified -> false
                remote.isSubmitted && !local.isSubmitted -> true
                remote.isSubmitted && local.isSubmitted ->
                  (remote.submittedTimestamp ?: 0L) >= (local.submittedTimestamp ?: 0L)
                else -> true
              }
              if (remoteWins) {
                map[remote.id] = remote
                toPersist.add(ShiftReconciliationEntity.fromDomainModel(remote))
                syncedIds.add(remote.id)
              }
            }
            if (toPersist.isNotEmpty()) {
              shiftReconciliationDao?.let { dao ->
                repoScope.launch { dao.insertReconciliations(toPersist) }
              }
            }
            if (syncedIds.isNotEmpty()) {
              _shiftReconSyncStates.update { states ->
                val updated = states.toMutableMap()
                syncedIds.forEach { updated[it] = ShiftReconciliationSyncState.SYNCED }
                updated
              }
            }
            map
          }
          retryPendingShiftReconciliations()
        }
        service.startRealtimeStaffSyncForManager { remoteStaff ->
          repoScope.launch {
            mergeRemoteStaffAccounts(remoteStaff)
          }
        }
        service.startRealtimeStaffInvitesSyncForManager { remoteInvites ->
          _staffInvites.value = remoteInvites
        }
        service.startRealtimeMenuItemsSync { remoteItems ->
          mergeRemoteMenuItems(remoteItems)
        }
        service.startRealtimeInventorySync { remoteInventory ->
          mergeRemoteInventory(remoteInventory)
        }
        service.setOnAuthConnectedListener {
          repoScope.launch {
            onGoogleCloudConnected()
          }
        }
        service.attemptAutoSignIn(context)
      } catch (e: Exception) {
        Log.e("CafeRepository", "Failed initializing FirebaseSyncService: ${e.message}", e)
      }
    }
  }

  fun refreshOrdersFromCloud(onComplete: ((Int) -> Unit)? = null) {
    val sync = firebaseSync
    if (sync == null) {
      onComplete?.invoke(_orders.value.size)
      return
    }
    sync.refreshOrdersFromCloud { fetchedCount ->
      onComplete?.invoke(fetchedCount)
    }
  }

  fun connectCloudSyncWithGoogle(
    context: Context,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    coroutineScope: CoroutineScope
  ) {
    firebaseSync?.signInWithGoogle(
      context = context,
      onSuccess = { _, _ ->
        coroutineScope.launch {
          onGoogleCloudConnected()
        }
        onSuccess()
      },
      onError = onError,
      coroutineScope = coroutineScope
    ) ?: onError("እባክዎ ትንሽ ይጠብቁ • Service is starting up. Please try again.")
  }

  fun attachFirebaseSyncServiceForTesting(service: FirebaseSyncService) {
    firebaseSync = service
  }

  private fun approvalSyncPrefs() =
    appContext?.getSharedPreferences("gahwa_pending_approval_sync", Context.MODE_PRIVATE)

  private fun savePendingApprovalSync(userId: String, email: String, staffUid: String, status: String) {
    val prefs = approvalSyncPrefs() ?: return
    val normalizedEmail = email.trim().lowercase()
    prefs.edit()
      .putString("status_$userId", status)
      .putString("staff_uid_$userId", staffUid)
      .putString("email_$userId", normalizedEmail)
      .apply()
    if (normalizedEmail.isNotBlank()) {
      prefs.edit().putString("email_status_$normalizedEmail", status).apply()
    }
  }

  private fun getPendingApprovalOverride(userId: String, email: String): String? {
    val prefs = approvalSyncPrefs() ?: return null
    val byId = prefs.getString("status_$userId", null)
    if (!byId.isNullOrBlank()) return byId
    val normalizedEmail = email.trim().lowercase()
    if (normalizedEmail.isNotBlank()) {
      val byEmail = prefs.getString("email_status_$normalizedEmail", null)
      if (!byEmail.isNullOrBlank()) return byEmail
    }
    return null
  }

  private fun clearPendingApprovalSync(userId: String, email: String) {
    val prefs = approvalSyncPrefs() ?: return
    val normalizedEmail = email.trim().lowercase()
    val editor = prefs.edit()
      .remove("status_$userId")
      .remove("staff_uid_$userId")
      .remove("email_$userId")
    if (normalizedEmail.isNotBlank()) {
      editor.remove("email_status_$normalizedEmail")
    }
    editor.apply()
  }

  internal suspend fun switchActiveCafeIfNeeded(newCafeId: String, newCafeName: String) {
    val cleanId = normalizeCafeCode(newCafeId)
    if (cleanId.isBlank()) return
    val currentId = normalizeCafeCode(_activeCafeId.value)
    if (currentId.isNotBlank() && !currentId.equals(cleanId, ignoreCase = true)) {
      orderDao?.clearAllOrders()
      userDao?.clearAllUsers()
      servewareDao?.clearAll()
      shiftReconciliationDao?.clearAll()
      inventoryDao?.clearAll()
      menuItemDao?.clearAll()
      recipeDao?.clearAll()
      clearAllPendingInventorySync()
      _inventory.value = emptyList()
      _recipes.value = emptyList()
      _activeLowStockAlerts.value = emptyList()
      _dismissedLowStockNames.clear()
      _menuItems.update { list -> list.map { it.copy(trackStock = false, updatedAt = 0L) } }
      _orders.value = emptyList()
      _bankDeposits.value = emptyList()
      _shiftReconciliations.value = emptyMap()
      _shiftReconSyncStates.value = emptyMap()
      _servewareRecords.value = emptyList()
      _waiters.value = emptyList()
      _cashiers.value = emptyList()
      _selectedCashier.value = null
      _users.value = emptyList()
      _registeredAccounts.value = emptyList()
      _staffInvites.value = emptyList()
      _locallyDeductedOrderIds.clear()
      _passwordResetRequests.value = emptySet()
      approvalSyncPrefs()?.edit()?.clear()?.apply()
      cloudManagerLockKnown = false
      _hasRegisteredManager.value = false
    }
    _activeCafeId.value = cleanId
    val cleanName = newCafeName.trim()
    if (cleanName.isNotBlank()) {
      _activeCafeName.value = cleanName
    }
    firebaseSync?.setActiveCafeContext(cleanId, _activeCafeName.value)
  }

  private suspend fun ensureApprovedManagerProfileSynced(sync: FirebaseSyncService): Boolean {
    val uid = sync.currentFirebaseUid() ?: return false
    val currentEntities = getCurrentEntities()
    val authEmail = sync.currentFirebaseEmail()?.trim().orEmpty()
    val localManager = currentEntities.firstOrNull {
      isManagerRole(it.role) && (authEmail.isBlank() || it.email.equals(authEmail, ignoreCase = true))
    } ?: return false
    val resolvedCafeId = normalizeCafeCode(localManager.cafeId.ifBlank { _activeCafeId.value })
      .ifBlank { generateCafeCode() }
    val resolvedCafeName = localManager.cafeName.ifBlank { _activeCafeName.value }
      .ifBlank { "${localManager.fullName} Cafe" }
    if (resolvedCafeId != _activeCafeId.value || (resolvedCafeName.isNotBlank() && resolvedCafeName != _activeCafeName.value)) {
      _activeCafeId.value = resolvedCafeId
      _activeCafeName.value = resolvedCafeName
      sync.setActiveCafeContext(resolvedCafeId, resolvedCafeName)
    }
    if ((localManager.staffUid != uid || localManager.cafeId != resolvedCafeId || localManager.cafeName != resolvedCafeName) && userDao != null) {
      userDao?.updateUser(
        localManager.copy(
          staffUid = uid,
          cafeId = resolvedCafeId,
          cafeName = resolvedCafeName
        )
      )
      refreshUsersList()
    }
    val res = sync.ensureApprovedManagerProfileInFirestore(
      accountId = localManager.id,
      fullName = localManager.fullName,
      email = localManager.email,
      phone = localManager.phone,
      role = localManager.role,
      cafeId = resolvedCafeId,
      cafeName = resolvedCafeName
    )
    return res.isSuccess
  }

  suspend fun flushPendingApprovalSyncs() {
    val sync = firebaseSync ?: return
    if (sync.currentFirebaseUid() == null) return
    val prefs = approvalSyncPrefs() ?: return
    val keys = prefs.all.keys.filter { it.startsWith("status_") }
    if (keys.isEmpty()) return

    ensureApprovedManagerProfileSynced(sync)
    val entities = getCurrentEntities()
    for (key in keys) {
      val userId = key.removePrefix("status_")
      val status = prefs.getString(key, null) ?: continue
      val storedEmail = prefs.getString("email_$userId", "").orEmpty()
      val storedStaffUid = prefs.getString("staff_uid_$userId", "").orEmpty()
      val entity = entities.find { it.id == userId || (storedEmail.isNotBlank() && it.email.equals(storedEmail, ignoreCase = true)) }
      val targetId = entity?.id ?: userId
      val targetStaffUid = entity?.staffUid?.ifBlank { storedStaffUid } ?: storedStaffUid
      val targetEmail = entity?.email ?: storedEmail

      val res = sync.updateApprovalStatusInFirestore(
        accountId = targetId,
        staffUid = targetStaffUid,
        approvalStatus = status
      )
      if (res.isSuccess) {
        clearPendingApprovalSync(userId, targetEmail)
        if (targetId != userId) {
          clearPendingApprovalSync(targetId, targetEmail)
        }
      }
    }
  }

  suspend fun onGoogleCloudConnected() {
    val sync = firebaseSync ?: return
    if (sync.currentFirebaseUid() == null) return
    if (_activeCafeId.value.isNotBlank()) {
      sync.setActiveCafeContext(_activeCafeId.value, _activeCafeName.value)
    }
    val isMgrSynced = ensureApprovedManagerProfileSynced(sync)
    if (isMgrSynced) {
      flushPendingApprovalSyncs()
      sync.attachStaffListenerIfApprovedManager()
      sync.attachStaffInvitesListenerIfApprovedManager()
    }
    flushPendingInventorySyncs()
    sync.refreshCloudListenersForCurrentRole()
    syncPendingOrdersToCloud()
  }

  private suspend fun upsertRemoteAccountToLocal(remote: RemoteStaffAccount): UserEntity {
    val currentEntities = getCurrentEntities()
    val existing = currentEntities.find {
      it.id == remote.id || it.email.equals(remote.email, ignoreCase = true)
    }
    val pendingOverride = existing?.let { getPendingApprovalOverride(it.id, it.email) }
      ?: getPendingApprovalOverride(remote.id, remote.email)
    val effectiveStatus = pendingOverride ?: remote.approvalStatus
    val resolvedPin = existing?.pin?.ifBlank { null }
      ?: "G_AUTH_${remote.staffUid.take(6).ifBlank { remote.id.take(6) }}"
    val resolvedCafeId = normalizeCafeCode(remote.cafeId).ifBlank { existing?.cafeId ?: _activeCafeId.value }
    val resolvedCafeName = remote.cafeName.ifBlank { existing?.cafeName ?: _activeCafeName.value }

    val entity = UserEntity(
      id = remote.id,
      fullName = remote.fullName.ifBlank { existing?.fullName ?: remote.email.substringBefore("@") },
      email = remote.email,
      role = remote.role.ifBlank { existing?.role ?: "Waitstaff / አስተናጋጅ" },
      pin = resolvedPin,
      phone = remote.phone.ifBlank { existing?.phone ?: "" },
      approvalStatus = effectiveStatus,
      staffUid = remote.staffUid.ifBlank { existing?.staffUid ?: "" },
      cafeId = resolvedCafeId,
      cafeName = resolvedCafeName,
      createdAt = existing?.createdAt ?: System.currentTimeMillis(),
      lastLoginAt = existing?.lastLoginAt ?: System.currentTimeMillis()
    )

    if (userDao != null) {
      if (existing != null && existing.id != entity.id) {
        userDao?.deleteUser(existing.id)
      }
      userDao?.insertUser(entity)
      refreshUsersList()
    } else {
      val updated = currentEntities
        .filterNot { it.id == entity.id || it.email.equals(entity.email, ignoreCase = true) } + entity
      syncAccountStateFromEntities(updated)
    }
    return entity
  }

  suspend fun mergeRemoteStaffAccounts(remoteAccounts: List<RemoteStaffAccount>) {
    if (remoteAccounts.isEmpty()) return
    val activeCafe = normalizeCafeCode(_activeCafeId.value)
    val filteredRemote = if (activeCafe.isNotBlank()) {
      remoteAccounts.filter { it.cafeId.isBlank() || normalizeCafeCode(it.cafeId).equals(activeCafe, ignoreCase = true) }
    } else {
      remoteAccounts
    }
    if (filteredRemote.isEmpty()) return

    val currentEntities = getCurrentEntities()
    val byEmail = currentEntities.associateBy { it.email.trim().lowercase() }.toMutableMap()
    val byId = currentEntities.associateBy { it.id }.toMutableMap()
    var changed = false

    for (remote in filteredRemote) {
      val cleanEmail = remote.email.trim()
      if (cleanEmail.isBlank()) continue
      val existing = byId[remote.id] ?: byEmail[cleanEmail.lowercase()]
      val pendingOverride = existing?.let { getPendingApprovalOverride(it.id, it.email) }
        ?: getPendingApprovalOverride(remote.id, cleanEmail)
      val effectiveStatus = pendingOverride ?: remote.approvalStatus
      val resolvedCafeId = normalizeCafeCode(remote.cafeId).ifBlank { existing?.cafeId ?: activeCafe }
      val resolvedCafeName = remote.cafeName.ifBlank { existing?.cafeName ?: _activeCafeName.value }

      val merged = if (existing != null) {
        existing.copy(
          id = remote.id,
          fullName = remote.fullName.ifBlank { existing.fullName },
          email = cleanEmail,
          phone = remote.phone.ifBlank { existing.phone },
          role = remote.role.ifBlank { existing.role },
          approvalStatus = effectiveStatus,
          staffUid = remote.staffUid.ifBlank { existing.staffUid },
          cafeId = resolvedCafeId.ifBlank { existing.cafeId },
          cafeName = resolvedCafeName.ifBlank { existing.cafeName }
        )
      } else {
        UserEntity(
          id = remote.id,
          fullName = remote.fullName.ifBlank { cleanEmail.substringBefore("@") },
          email = cleanEmail,
          role = remote.role.ifBlank { "Waitstaff / አስተናጋጅ" },
          pin = "G_AUTH_${remote.staffUid.take(6).ifBlank { remote.id.take(6) }}",
          phone = remote.phone,
          approvalStatus = effectiveStatus,
          staffUid = remote.staffUid,
          cafeId = resolvedCafeId,
          cafeName = resolvedCafeName
        )
      }

      if (existing != merged) {
        changed = true
        if (userDao != null) {
          if (existing != null && existing.id != merged.id) {
            userDao?.deleteUser(existing.id)
          }
          userDao?.insertUser(merged)
        }
        byId[merged.id] = merged
        byEmail[cleanEmail.lowercase()] = merged
      }
    }

    if (changed) {
      if (userDao != null) {
        refreshUsersList()
      } else {
        syncAccountStateFromEntities(byEmail.values.toList())
      }
    }
  }

  class PendingApprovalException(message: String = MSG_WAITING_FOR_ADMIN_APPROVAL) : IllegalStateException(message)

  fun signInRegisteredUserWithGoogle(
    context: Context,
    onSuccess: (UserProfile) -> Unit,
    onError: (String) -> Unit,
    coroutineScope: CoroutineScope
  ) {
    val sync = firebaseSync
    if (sync == null) {
      onError("እባክዎ ትንሽ ይጠብቁ • Service is starting up. Please try again.")
      return
    }
    sync.signInWithGoogle(
      context = context,
      onSuccess = { googleEmail, _ ->
        coroutineScope.launch {
          val uid = sync.currentFirebaseUid().orEmpty()
          val remoteAccount = sync.fetchAccountForCurrentGoogleUser(googleEmail)
          if (remoteAccount != null && remoteAccount.cafeId.isNotBlank()) {
            switchActiveCafeIfNeeded(remoteAccount.cafeId, remoteAccount.cafeName)
          }
          val currentEntities = getCurrentEntities()
          var matched = currentEntities.find {
            it.email.equals(googleEmail, ignoreCase = true) ||
              (uid.isNotBlank() && it.staffUid == uid)
          }
          if (remoteAccount != null) {
            if (uid.isNotBlank() && remoteAccount.staffUid != uid) {
              sync.linkStaffUidOnGoogleSignIn(remoteAccount.id, remoteAccount)
            }
            matched = upsertRemoteAccountToLocal(
              if (uid.isNotBlank() && remoteAccount.staffUid.isBlank()) {
                remoteAccount.copy(staffUid = uid)
              } else {
                remoteAccount
              }
            )
          } else if (matched != null) {
            if (matched.cafeId.isNotBlank()) {
              switchActiveCafeIfNeeded(matched.cafeId, matched.cafeName)
            }
            if (uid.isNotBlank() && matched.staffUid != uid) {
              sync.linkStaffUidOnGoogleSignIn(
                accountId = matched.id,
                account = RemoteStaffAccount(
                  id = matched.id,
                  staffUid = matched.staffUid,
                  fullName = matched.fullName,
                  email = matched.email,
                  phone = matched.phone,
                  role = matched.role,
                  isManager = isManagerRole(matched.role),
                  approvalStatus = matched.approvalStatus,
                  cafeId = matched.cafeId,
                  cafeName = matched.cafeName
                )
              )
            }
          }
          if (matched == null) {
            sync.signOut(context, onComplete = {}, coroutineScope = coroutineScope)
            onError("ያልተመዘገበ አካውንት ($googleEmail)! በስራ አስኪያጅዎ ቀድመው እንዲታከሉ ወይም የካፌ መለያ ኮድ ተጠቅመው ይመዝገቡ። (Account not registered yet. Ask your Manager to add your Google email or Sign Up with your Cafe Join Code.)")
            return@launch
          }

          if (uid.isNotBlank() && matched.staffUid != uid) {
            val updatedStaffUid = matched.copy(staffUid = uid)
            if (userDao != null) {
              userDao?.updateUser(updatedStaffUid)
              refreshUsersList()
            } else {
              val latest = getCurrentEntities()
              syncAccountStateFromEntities(latest.map { if (it.id == matched.id) updatedStaffUid else it })
            }
            matched = updatedStaffUid
          }

          val remoteStatus = sync.fetchApprovalStatusFromFirestore(
            accountId = matched.id,
            staffUid = matched.staffUid.ifBlank { uid }
          )
          val localPendingOverride = getPendingApprovalOverride(matched.id, matched.email)
          val effectiveStatus = localPendingOverride ?: remoteStatus ?: matched.approvalStatus

          if (effectiveStatus != matched.approvalStatus) {
            if (userDao != null) {
              userDao?.updateApprovalStatus(matched.id, effectiveStatus)
              refreshUsersList()
            } else {
              val latest = getCurrentEntities()
              syncAccountStateFromEntities(
                latest.map { if (it.id == matched.id) it.copy(approvalStatus = effectiveStatus) else it }
              )
            }
          }
          if (!effectiveStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)) {
            clearUserSession(context)
            sync.signOut(context, onComplete = {}, coroutineScope = coroutineScope)
            onError(MSG_WAITING_FOR_ADMIN_APPROVAL)
            return@launch
          }
          if (matched.cafeId.isNotBlank()) {
            switchActiveCafeIfNeeded(matched.cafeId, matched.cafeName)
          }
          userDao?.updateLastLogin(matched.id, System.currentTimeMillis())
          refreshUsersList()
          onGoogleCloudConnected()
          val profile = UserProfile(
            fullName = matched.fullName,
            email = matched.email,
            phone = matched.phone,
            role = matched.role,
            isLoggedIn = true,
            approvalStatus = effectiveStatus,
            cafeId = matched.cafeId,
            cafeName = matched.cafeName
          )
          onSuccess(profile)
        }
      },
      onError = onError,
      coroutineScope = coroutineScope
    )
  }

  fun registerUserWithGoogle(
    context: Context,
    phone: String,
    role: String,
    pin: String,
    waiterSection: String = "ውስጥ",
    cafeName: String = "",
    cafeCode: String = "",
    onSuccess: (UserProfile) -> Unit,
    onError: (String) -> Unit,
    coroutineScope: CoroutineScope
  ) {
    val cleanRole = role.trim().ifBlank { "Waitstaff / አስተናጋጅ" }
    val cleanPhone = phone.trim()
    val cleanPin = pin.trim()
    val cleanCafeName = cafeName.trim()
    val normInviteCode = normalizeStaffInviteCode(cafeCode)
    val isManager = isManagerRole(cleanRole)

    if (!isLikelyPhoneNumber(cleanPhone)) {
      onError("እባክዎ ትክክለኛ ስልክ ቁጥር ያስገቡ (Valid phone number is required alongside Google account to register)")
      return
    }
    if (cleanPin.length < 4) {
      onError("እባክዎ ቢያንስ 4 ቁምፊ የይለፍ ቃል (Password / PIN) ያስገቡ (Password / PIN must be at least 4 characters)")
      return
    }
    if (isManager && cleanCafeName.isBlank()) {
      onError("እባክዎ የካፌዎን ስም ያስገቡ (Please enter your Cafe / Business Name to create a workspace)")
      return
    }
    if (!isManager && !isValidStaffInviteCode(normInviteCode)) {
      onError("እባክዎ ከስራ አስኪያጅዎ ለእርስዎ ብቻ የተሰጠውን የተለየ መጋበዣ ኮድ (ምሳሌ፦ GHW-8K2M-9P4Q) ያስገቡ (Enter your personal single-use invite code, or tap Sign in with Google if your Manager already added you)")
      return
    }

    val sync = firebaseSync
    if (sync == null) {
      onError("እባክዎ ትንሽ ይጠብቁ • Service is starting up. Please try again.")
      return
    }
    sync.signInWithGoogle(
      context = context,
      onSuccess = { googleEmail, displayName ->
        coroutineScope.launch {
          val uid = sync.currentFirebaseUid().orEmpty()
          // 1. Check if this Google account already exists (including Manager pre-added staff!)
          val existingRemote = sync.fetchAccountForCurrentGoogleUser(googleEmail)
          if (existingRemote != null) {
            if (existingRemote.cafeId.isNotBlank()) {
              switchActiveCafeIfNeeded(existingRemote.cafeId, existingRemote.cafeName)
            }
            if (uid.isNotBlank() && existingRemote.staffUid != uid) {
              sync.linkStaffUidOnGoogleSignIn(existingRemote.id, existingRemote)
            }
            val restored = upsertRemoteAccountToLocal(
              if (uid.isNotBlank() && existingRemote.staffUid.isBlank()) {
                existingRemote.copy(staffUid = uid)
              } else {
                existingRemote
              }
            )
            val profile = UserProfile(
              fullName = restored.fullName,
              email = restored.email,
              phone = restored.phone,
              role = restored.role,
              isLoggedIn = restored.approvalStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true),
              approvalStatus = restored.approvalStatus,
              cafeId = restored.cafeId,
              cafeName = restored.cafeName
            )
            if (!profile.approvalStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)) {
              clearUserSession(context)
              sync.signOut(context, onComplete = {}, coroutineScope = coroutineScope)
            } else {
              onGoogleCloudConnected()
            }
            onSuccess(profile)
            return@launch
          }

          val resolvedName = displayName.ifBlank { googleEmail.substringBefore("@") }

          // 2. New Manager -> Create an isolated Cafe Workspace with unique GHW-XXXXX code
          if (isManager) {
            var candidateCode = generateCafeCode()
            var attempts = 0
            while (attempts < 5 && sync.lookupCafeByCode(candidateCode) != null) {
              candidateCode = generateCafeCode()
              attempts++
            }
            switchActiveCafeIfNeeded(candidateCode, cleanCafeName)
            val regResult = registerUser(
              fullName = resolvedName,
              email = googleEmail,
              role = cleanRole,
              pin = cleanPin,
              phone = cleanPhone,
              waiterSection = waiterSection,
              cafeId = candidateCode,
              cafeName = cleanCafeName,
              createNewCafe = true
            )
            regResult.onSuccess { profile ->
              onGoogleCloudConnected()
              onSuccess(profile)
            }.onFailure { ex ->
              sync.signOut(context, onComplete = {}, coroutineScope = coroutineScope)
              onError(ex.localizedMessage ?: "Cafe workspace registration failed")
            }
            return@launch
          }

          // 3. New Staff self-sign-up -> Verify personal single-use invite code
          val invite = sync.lookupStaffInviteByCode(normInviteCode)
          if (invite == null) {
            sync.signOut(context, onComplete = {}, coroutineScope = coroutineScope)
            onError("ይህ የግል መጋበዣ ኮድ ($normInviteCode) አልተገኘም ወይም ተሰርዟል። ስራ አስኪያጅዎን አዲስ የግል ኮድ ይጠይቁ። (Invalid or revoked personal invite code $normInviteCode.)")
            return@launch
          }
          if (invite.isUsed) {
            sync.signOut(context, onComplete = {}, coroutineScope = coroutineScope)
            onError("ይህ የመጋበዣ ኮድ ($normInviteCode) ቀድሞ በሌላ ሰራተኛ ጥቅም ላይ ውሏል። ስራ አስኪያጅዎን ለእርስዎ የተለየ አዲስ ኮድ ይጠይቁ። (Invite code $normInviteCode has already been used.)")
            return@launch
          }

          val workspace = sync.lookupCafeByCode(invite.cafeId)
          val targetCafeId = workspace?.cafeId ?: invite.cafeId
          val targetCafeName = workspace?.cafeName?.ifBlank { invite.cafeName } ?: invite.cafeName
          val effectiveRole = invite.assignedRole.ifBlank { cleanRole }
          val effectiveSection = invite.waiterSection.ifBlank { waiterSection }

          switchActiveCafeIfNeeded(targetCafeId, targetCafeName)
          val regResult = registerUser(
            fullName = resolvedName,
            email = googleEmail,
            role = effectiveRole,
            pin = cleanPin,
            phone = cleanPhone,
            waiterSection = effectiveSection,
            cafeId = targetCafeId,
            cafeName = targetCafeName
          )
          regResult.onSuccess { profile ->
            sync.markStaffInviteUsed(normInviteCode, googleEmail)
            _staffInvites.update { list ->
              list.map {
                if (it.code == normInviteCode) {
                  it.copy(status = INVITE_STATUS_USED, usedByUid = uid, usedByEmail = googleEmail.trim().lowercase())
                } else it
              }
            }
            if (!profile.approvalStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)) {
              clearUserSession(context)
              sync.signOut(context, onComplete = {}, coroutineScope = coroutineScope)
            } else {
              onGoogleCloudConnected()
            }
            onSuccess(profile)
          }.onFailure { ex ->
            sync.signOut(context, onComplete = {}, coroutineScope = coroutineScope)
            onError(ex.localizedMessage ?: "Google registration failed")
          }
        }
      },
      onError = onError,
      coroutineScope = coroutineScope
    )
  }

  suspend fun createStaffInvite(
    staffName: String,
    assignedRole: String,
    waiterSection: String = "ውስጥ"
  ): Result<StaffInviteCode> {
    val cleanName = staffName.trim()
    val cleanRole = assignedRole.trim().ifBlank { "Waitstaff / አስተናጋጅ" }
    if (cleanName.isBlank()) {
      return Result.failure(IllegalArgumentException("እባክዎ የሰራተኛውን ስም ያስገቡ (Staff name is required)"))
    }
    if (isManagerRole(cleanRole)) {
      return Result.failure(IllegalArgumentException("Only Waiter, Cashier, or Chef invite codes can be generated"))
    }
    val entities = getCurrentEntities()
    val mgrEntity = entities.firstOrNull { isManagerRole(it.role) }
    val resolvedCafeId = normalizeCafeCode(_activeCafeId.value.ifBlank { mgrEntity?.cafeId.orEmpty() })
      .ifBlank {
        if (firebaseSync == null) generateCafeCode() else ""
      }
    if (!isValidCafeCode(resolvedCafeId)) {
      return Result.failure(IllegalStateException("Active Cafe Workspace ID not found"))
    }
    val resolvedCafeName = _activeCafeName.value.ifBlank { mgrEntity?.cafeName.orEmpty() }

    var candidate = StaffInviteCode(
      code = generateStaffInviteCode(),
      cafeId = resolvedCafeId,
      cafeName = resolvedCafeName,
      staffName = cleanName,
      assignedRole = cleanRole,
      waiterSection = waiterSection.ifBlank { "ውስጥ" },
      createdByUid = firebaseSync?.currentFirebaseUid().orEmpty(),
      status = INVITE_STATUS_UNUSED
    )

    val sync = firebaseSync
    if (sync != null) {
      if (sync.currentFirebaseUid() == null) {
        return Result.failure(IllegalStateException("እባክዎ መጀመሪያ በGoogle Sign-In ይግቡ (Please sign in with Google to publish unique invite codes to the cloud)"))
      }
      ensureApprovedManagerProfileSynced(sync)
      var lastErr: Throwable? = null
      repeat(3) {
        val res = sync.createStaffInviteInFirestore(candidate)
        if (res.isSuccess) {
          val created = res.getOrThrow()
          _staffInvites.update { list -> listOf(created) + list.filterNot { it.code == created.code } }
          return Result.success(created)
        }
        lastErr = res.exceptionOrNull()
        candidate = candidate.copy(code = generateStaffInviteCode())
      }
      return Result.failure(lastErr ?: IllegalStateException("Could not create staff invite code"))
    } else {
      _staffInvites.update { list -> listOf(candidate) + list.filterNot { it.code == candidate.code } }
      return Result.success(candidate)
    }
  }

  suspend fun revokeStaffInvite(code: String): Result<Unit> {
    val normCode = normalizeStaffInviteCode(code)
    _staffInvites.update { list -> list.filterNot { it.code == normCode } }
    return firebaseSync?.revokeStaffInviteFromFirestore(normCode) ?: Result.success(Unit)
  }

  fun redeemLocalStaffInviteForTesting(code: String, staffEmail: String): Result<StaffInviteCode> {
    val normCode = normalizeStaffInviteCode(code)
    if (!isValidStaffInviteCode(normCode)) {
      return Result.failure(IllegalArgumentException("Invalid or shared code rejected: $normCode"))
    }
    val existing = _staffInvites.value.find { it.code == normCode }
      ?: return Result.failure(IllegalArgumentException("Invite code not found: $normCode"))
    if (existing.isUsed) {
      return Result.failure(IllegalStateException("Invite code $normCode has already been used"))
    }
    val updated = existing.copy(status = INVITE_STATUS_USED, usedByEmail = staffEmail.trim().lowercase())
    _staffInvites.update { list -> list.map { if (it.code == normCode) updated else it } }
    return Result.success(updated)
  }

  fun signOutGoogle(
    context: Context,
    onComplete: () -> Unit,
    coroutineScope: CoroutineScope
  ) {
    firebaseSync?.signOut(context, onComplete, coroutineScope) ?: onComplete()
  }

  fun syncPendingOrdersToCloud() {
    val sync = firebaseSync ?: return
    if (sync.currentFirebaseUid() == null) return
    _orders.value
      .filter { it.syncPending || !it.isSyncedToCloud }
      .forEach { order ->
        sync.syncOrder(order)
      }
    _bankDeposits.value.forEach { deposit ->
      sync.syncBankDeposit(deposit)
    }
    flushPendingInventorySyncs()
  }

  fun syncAllToCloud() {
    val sync = firebaseSync ?: return
    if (sync.currentFirebaseUid() == null) return
    _orders.value.forEach { order ->
      sync.syncOrder(order)
    }
    _bankDeposits.value.forEach { deposit ->
      sync.syncBankDeposit(deposit)
    }
    _menuItems.value.forEach { item ->
      sync.syncMenuItem(item)
    }
    _inventory.value.forEach { inv ->
      sync.syncInventoryItem(inv)
    }
  }

  fun updateOrderStatus(orderId: String, newStatus: OrderStatus) {
    var syncedUpdate: CafeOrder? = null
    _orders.update { list ->
      list.map { order ->
        if (order.id == orderId) {
          val previousStatus = order.status
          // Never regress an archived historical order back to an active status via generic status updates
          if (previousStatus == OrderStatus.ARCHIVED && newStatus != OrderStatus.ARCHIVED) {
            return@map order
          }
          val updated = order.copy(status = newStatus, syncPending = true)
          syncedUpdate = updated
          orderDao?.let { dao ->
            repoScope.launch {
              dao.updateOrderStatus(orderId, newStatus.name)
              dao.updateSyncStatus(orderId, isSynced = false, syncPending = true)
            }
          }
          if (newStatus == OrderStatus.SERVED && previousStatus != OrderStatus.SERVED) {
            // Note: Table stays occupied until waiter settles bill and clears table
            // Only update waiter's served count and revenue after cashier has verified the payment
            if (order.cashierVerified) {
              incrementWaiterStats(order.waiterName, order.total)
            }
          }
          updated
        } else {
          order
        }
      }
    }
    syncedUpdate?.let { firebaseSync?.syncOrder(it) }
  }

  private fun incrementWaiterStats(waiterName: String, orderTotal: Double) {
    _waiters.update { list ->
      list.map { waiter ->
        val matches = waiter.name.equals(waiterName, ignoreCase = true) ||
          waiter.name.contains(waiterName, ignoreCase = true) ||
          waiterName.contains(waiter.name, ignoreCase = true) ||
          waiter.name.takeWhile { it != '(' }.trim().equals(waiterName.takeWhile { it != '(' }.trim(), ignoreCase = true)
        if (matches) {
          waiter.copy(
            ordersServedToday = waiter.ordersServedToday + 1,
            revenueGenerated = waiter.revenueGenerated + orderTotal
          )
        } else {
          waiter
        }
      }
    }
  }

  /**
   * Archives a verified/completed order instead of permanently deleting it so daily, monthly,
   * and yearly financial reports remain completely intact while removing it from active queues.
   */
  fun archiveOrderByCashier(
    orderId: String,
    cashierName: String? = null,
    note: String? = null,
    callerIsCashier: Boolean = false
  ): CafeOrder? {
    if (!callerIsCashier) {
      runCatching { Log.w("CafeRepository", "Blocked unauthorized order archive attempt for $orderId (Cashier role required)") }
      return null
    }
    val now = System.currentTimeMillis()
    var archivedOrder: CafeOrder? = null
    var orderToCredit: CafeOrder? = null
    _orders.update { list ->
      list.map { order ->
        if (order.id == orderId) {
          if (order.status == OrderStatus.ARCHIVED) {
            archivedOrder = order
            return@map order
          }
          val wasAlreadyVerified = order.cashierVerified
          val updated = order.copy(
            status = OrderStatus.ARCHIVED,
            cashierVerified = true,
            cashierVerifiedBy = cashierName?.takeIf { it.isNotBlank() } ?: order.cashierVerifiedBy,
            cashierVerifiedAt = order.cashierVerifiedAt ?: now,
            cashierNote = note ?: order.cashierNote,
            syncPending = true
          )
          archivedOrder = updated
          if (!wasAlreadyVerified) {
            orderToCredit = updated
          }
          orderDao?.let { dao ->
            repoScope.launch {
              dao.insertOrder(OrderEntity.fromDomainModel(updated, isSynced = false, syncPending = true))
            }
          }
          updated
        } else {
          order
        }
      }
    }
    archivedOrder?.let { order ->
      firebaseSync?.syncOrder(order)
      orderToCredit?.let { ord ->
        incrementWaiterStats(ord.waiterName, ord.total)
      }
      val remainingOnTable = _orders.value.any {
        it.tableNumber == order.tableNumber &&
          it.tableLocation == order.tableLocation &&
          it.status != OrderStatus.SERVED &&
          it.status != OrderStatus.ARCHIVED
      }
      if (!remainingOnTable && !order.isTakeaway) {
        clearTable(order.tableNumber, order.tableLocation)
      }
    }
    return archivedOrder
  }

  /**
   * Restores an accidentally archived order back to its previous active status without altering inventory.
   */
  fun restoreArchivedOrder(
    orderId: String,
    previousStatus: OrderStatus,
    callerIsCashier: Boolean = false
  ): Boolean {
    if (!callerIsCashier || previousStatus == OrderStatus.ARCHIVED) return false
    var restored: CafeOrder? = null
    _orders.update { list ->
      list.map { order ->
        if (order.id == orderId && order.status == OrderStatus.ARCHIVED) {
          val updated = order.copy(status = previousStatus, syncPending = true)
          restored = updated
          orderDao?.let { dao ->
            repoScope.launch {
              dao.insertOrder(OrderEntity.fromDomainModel(updated, isSynced = false, syncPending = true))
            }
          }
          updated
        } else {
          order
        }
      }
    }
    restored?.let { order ->
      firebaseSync?.syncOrder(order)
      return true
    }
    return false
  }

  /**
   * Deletes an unverified order. Strictly restricted to Cashier callers only — Waiters, Chefs,
   * and Managers are blocked. Verified or archived orders are NEVER permanently deleted; they
   * are archived instead so financial reporting remains intact.
   */
  fun deleteOrder(orderId: String, callerIsCashier: Boolean = false): CafeOrder? {
    if (!callerIsCashier) {
      runCatching { Log.w("CafeRepository", "Blocked unauthorized order deletion attempt for $orderId (Cashier role required)") }
      return null
    }
    val existingTarget = _orders.value.find { it.id == orderId } ?: return null
    if (existingTarget.cashierVerified || existingTarget.status == OrderStatus.ARCHIVED) {
      runCatching { Log.i("CafeRepository", "Archiving verified order $orderId instead of permanently deleting it") }
      archiveOrderByCashier(orderId, callerIsCashier = true)
      return null
    }
    var deletedOrder: CafeOrder? = null
    _orders.update { list ->
      val target = list.find { it.id == orderId }
      deletedOrder = target
      list.filterNot { it.id == orderId }
    }
    deletedOrder?.let { order ->
      val wasLocallyDeducted = _locallyDeductedOrderIds.remove(orderId)
      // Restock direct menu items from deleted order
      _menuItems.update { list ->
        list.map { item ->
          val totalQty = order.items.filter { it.menuItemId == item.id }.sumOf { it.quantity }
          if (totalQty > 0 && item.trackStock) {
            val restored = item.stockQuantity + totalQty
            item.copy(
              stockQuantity = restored,
              isAvailable = if (restored > 0) true else item.isAvailable
            )
          } else {
            item
          }
        }
      }
      if (wasLocallyDeducted) {
        val invMap = _inventory.value.associateBy { it.itemName.trim().lowercase() }
        val restoreByInvName = mutableMapOf<String, Double>()
        for (orderItem in order.items) {
          val recs = _recipes.value.filter { it.menuItemId == orderItem.menuItemId }
          if (recs.isNotEmpty()) {
            recs.forEach { rec ->
              val key = rec.inventoryItemName.trim().lowercase()
              restoreByInvName[key] = (restoreByInvName[key] ?: 0.0) + (rec.quantityNeeded * orderItem.quantity)
            }
          } else {
            val fallbackInv = invMap[orderItem.name.trim().lowercase()]
            if (fallbackInv != null) {
              val key = fallbackInv.itemName.trim().lowercase()
              restoreByInvName[key] = (restoreByInvName[key] ?: 0.0) + orderItem.quantity
            }
          }
        }
        if (restoreByInvName.isNotEmpty()) {
          val restoreNow = System.currentTimeMillis()
          _inventory.update { list ->
            list.map { inv ->
              val addQty = restoreByInvName[inv.itemName.trim().lowercase()] ?: 0.0
              if (addQty > 0.0) inv.copy(currentStock = inv.currentStock + addQty, updatedAt = restoreNow) else inv
            }
          }
          inventoryDao?.let { invDao ->
            repoScope.launch {
              for ((key, addQty) in restoreByInvName) {
                val matchedInv = invMap[key] ?: continue
                val existingDb = invDao.getInventoryItemIgnoreCase(matchedInv.itemName) ?: continue
                val restoredQty = (existingDb.current_stock + addQty).coerceAtLeast(0.0)
                invDao.updateStock(existingDb.item_name, restoredQty, restoreNow)
                syncInventoryWithRetryState(
                  existingDb.copy(current_stock = restoredQty, updated_at = restoreNow).toDomain(),
                  isStockOnlyUpdate = true
                )
              }
            }
          }
          refreshActiveLowStockAlerts()
        }
      }
      orderDao?.let { dao ->
        repoScope.launch {
          dao.deleteOrderById(orderId)
        }
      }
      firebaseSync?.deleteOrderFromFirestore(orderId)
      _servewareRecords.update { list -> list.filterNot { it.orderId == orderId } }
      servewareDao?.let { swDao ->
        repoScope.launch { swDao.deleteByOrderId(orderId) }
      }
      firebaseSync?.deleteServewareRecordFromFirestore("sw_$orderId")
      val remainingOnTable = _orders.value.any {
        it.tableNumber == order.tableNumber &&
          it.tableLocation == order.tableLocation &&
          it.status != OrderStatus.SERVED &&
          it.status != OrderStatus.ARCHIVED
      }
      if (!remainingOnTable && !order.isTakeaway) {
        clearTable(order.tableNumber, order.tableLocation)
      }
    }
    return deletedOrder
  }

  fun restoreOrder(order: CafeOrder, callerIsCashier: Boolean = false): Boolean {
    if (!callerIsCashier) {
      runCatching { Log.w("CafeRepository", "Blocked unauthorized order restore attempt for ${order.id} (Cashier role required)") }
      return false
    }
    val orderToRestore = order.copy(isSyncedToCloud = false, syncPending = true)
    _orders.update { list ->
      if (list.any { it.id == orderToRestore.id }) list else (list + orderToRestore).sortedByDescending { it.timestamp }
    }
    _locallyDeductedOrderIds.add(orderToRestore.id)
    // Re-deduct stock for restored order
    _menuItems.update { list ->
      list.map { item ->
        val totalQty = orderToRestore.items.filter { it.menuItemId == item.id }.sumOf { it.quantity }
        if (totalQty > 0 && item.trackStock) {
          val remaining = (item.stockQuantity - totalQty).coerceAtLeast(0)
          item.copy(
            stockQuantity = remaining,
            isAvailable = if (remaining == 0) false else item.isAvailable
          )
        } else {
          item
        }
      }
    }
    orderDao?.let { dao ->
      repoScope.launch {
        dao.insertOrder(OrderEntity.fromDomainModel(orderToRestore, isSynced = false, syncPending = true))
      }
    }
    firebaseSync?.syncOrder(orderToRestore)
    ensureServewareRecordForOrder(orderToRestore, syncToCloud = true)
    if (!orderToRestore.isTakeaway && orderToRestore.status != OrderStatus.SERVED && orderToRestore.status != OrderStatus.ARCHIVED) {
      _tables.update { tableList ->
        tableList.map { table ->
          if (table.number == orderToRestore.tableNumber && table.room == orderToRestore.tableLocation) {
            val updatedTable = table.copy(
              isOccupied = true,
              assignedWaiter = orderToRestore.waiterName,
              activeOrderId = orderToRestore.id
            )
            updatedTable
          } else {
            table
          }
        }
      }
    }
    return true
  }

  /**
   * Validates that direct [MenuItem] availability/stock AND all recipe ingredients in [InventoryItem]
   * are sufficient for the requested [items].
   */
  fun validateIngredientsAndStockForOrder(items: List<OrderItem>): OrderPlacementResult.InsufficientStock? {
    val qtyByMenuId = mutableMapOf<String, Int>()
    for (orderItem in items) {
      qtyByMenuId[orderItem.menuItemId] = (qtyByMenuId[orderItem.menuItemId] ?: 0) + orderItem.quantity
    }
    val menuMap = _menuItems.value.associateBy { it.id }
    for ((menuId, totalQty) in qtyByMenuId) {
      val menuItem = menuMap[menuId] ?: continue
      if (!menuItem.isAvailable) {
        return OrderPlacementResult.InsufficientStock(
          itemName = menuItem.name,
          required = totalQty.toDouble(),
          available = menuItem.stockQuantity.toDouble(),
          message = "${menuItem.name} አልቋል / በአሁኑ ጊዜ አይገኝም (Item is currently unavailable)"
        )
      }
      if (menuItem.trackStock && menuItem.stockQuantity < totalQty) {
        return OrderPlacementResult.InsufficientStock(
          itemName = menuItem.name,
          required = totalQty.toDouble(),
          available = menuItem.stockQuantity.toDouble(),
          message = "ክምችት በቂ አይደለም: ${menuItem.name}! የሚያስፈልገው: $totalQty፣ በክምችት ያለው: ${menuItem.stockQuantity}።"
        )
      }
    }

    val invList = _inventory.value
    if (invList.isNotEmpty()) {
      val invByName = invList.associateBy { it.itemName.trim().lowercase() }
      val requiredIngredients = mutableMapOf<String, Double>()
      val recipesByMenuId = _recipes.value.groupBy { it.menuItemId }
      for (orderItem in items) {
        val itemRecipes = recipesByMenuId[orderItem.menuItemId].orEmpty()
        if (itemRecipes.isNotEmpty()) {
          for (rec in itemRecipes) {
            val key = rec.inventoryItemName.trim().lowercase()
            requiredIngredients[key] = (requiredIngredients[key] ?: 0.0) + (rec.quantityNeeded * orderItem.quantity)
          }
        } else {
          val fallbackKey = orderItem.name.trim().lowercase()
          if (invByName.containsKey(fallbackKey)) {
            requiredIngredients[fallbackKey] = (requiredIngredients[fallbackKey] ?: 0.0) + orderItem.quantity.toDouble()
          }
        }
      }
      for ((ingKey, neededQty) in requiredIngredients) {
        val inv = invByName[ingKey] ?: continue
        if (inv.currentStock + 1e-6 < neededQty) {
          return OrderPlacementResult.InsufficientStock(
            itemName = inv.itemName,
            required = neededQty,
            available = inv.currentStock,
            message = "የምግብ ግብዓት ክምችት በቂ አይደለም: ${inv.itemName}! የሚያስፈልገው: $neededQty ${inv.unit}፣ ያለው: ${inv.currentStock} ${inv.unit}።"
          )
        }
      }
    }
    return null
  }

  /**
   * Verifies whether the kitchen has enough stock and recipe ingredients to prepare/complete [orderId].
   * Locally placed orders whose ingredients were already reserved/deducted at placement time remain
   * executable unless a synced/external order arrives without local stock reservation.
   */
  fun canKitchenPrepareOrder(orderId: String): Pair<Boolean, String?> {
    val order = _orders.value.find { it.id == orderId }
      ?: return false to "Order not found"
    if (order.id in _locallyDeductedOrderIds) {
      return true to null
    }
    val shortage = validateIngredientsAndStockForOrder(order.items)
    return if (shortage != null) {
      false to "ኩሽና ማዘጋጀት አይችልም — ${shortage.message}"
    } else {
      true to null
    }
  }

  internal fun injectRemoteSyncedOrderForTesting(order: CafeOrder) {
    _locallyDeductedOrderIds.remove(order.id)
    _orders.update { listOf(order) + it }
  }

  suspend fun createOrderWithInventoryTransaction(
    tableNumber: Int,
    tableLocation: String,
    waiterName: String,
    items: List<OrderItem>,
    isTakeaway: Boolean = false,
    takeawayFee: Double? = null,
    expectedServewareOverride: ServewareBundle? = null
  ): OrderPlacementResult {
    // Validate direct MenuItem availability / stock before attempting inventory deduction
    val menuQtyMap = mutableMapOf<String, Int>()
    for (orderItem in items) {
      menuQtyMap[orderItem.menuItemId] = (menuQtyMap[orderItem.menuItemId] ?: 0) + orderItem.quantity
    }
    val menuById = _menuItems.value.associateBy { it.id }
    for ((menuId, totalQty) in menuQtyMap) {
      val menuItem = menuById[menuId] ?: continue
      if (!menuItem.isAvailable) {
        return OrderPlacementResult.InsufficientStock(
          itemName = menuItem.name,
          required = totalQty.toDouble(),
          available = menuItem.stockQuantity.toDouble(),
          message = "${menuItem.name} አልቋል / በአሁኑ ጊዜ አይገኝም (Item is currently unavailable)"
        )
      }
      if (menuItem.trackStock && menuItem.stockQuantity < totalQty) {
        return OrderPlacementResult.InsufficientStock(
          itemName = menuItem.name,
          required = totalQty.toDouble(),
          available = menuItem.stockQuantity.toDouble(),
          message = "ክምችት በቂ አይደለም: ${menuItem.name}! የሚያስፈልገው: $totalQty፣ በክምችት ያለው: ${menuItem.stockQuantity}።"
        )
      }
    }

    val db = cafeDatabase
    val invDao = inventoryDao
    val recDao = recipeDao
    val oDao = orderDao

    val assignedOrderNumber = (_orders.value.maxOfOrNull { it.orderNumber } ?: 100) + 1
    val uniqueId = "ord_${System.currentTimeMillis()}_${(100..999).random()}"

    val effectiveTakeawayFee = if (isTakeaway) {
      takeawayFee ?: com.example.model.calculateTakeawayFee(items, _menuItems.value)
    } else {
      0.0
    }

    val orderTime = System.currentTimeMillis()
    val subtotal = items.sumOf { it.totalPrice }
    val totalSalePrice = subtotal + effectiveTakeawayFee

    if (db != null && invDao != null && recDao != null) {
      val deductedInventoryItems = mutableListOf<InventoryEntity>()
      val transactionResult = db.withTransaction {
        deductedInventoryItems.clear()
        // 1. Gather required ingredients across recipes
        val requiredIngredients = mutableMapOf<String, Double>()

        for (orderItem in items) {
          val itemRecipes = recDao.getRecipesForMenuItem(orderItem.menuItemId)
          if (itemRecipes.isNotEmpty()) {
            for (rec in itemRecipes) {
              val needed = rec.quantity_needed * orderItem.quantity
              requiredIngredients[rec.inventory_item_name] =
                (requiredIngredients[rec.inventory_item_name] ?: 0.0) + needed
            }
          } else {
            // Fallback recipe mapping
            val fallbackName = orderItem.name
            val needed = 1.0 * orderItem.quantity
            requiredIngredients[fallbackName] =
              (requiredIngredients[fallbackName] ?: 0.0) + needed
          }
        }

        // 2. Validate Inventory (case-insensitive) - BLOCK THE ORDER IF STOCK IS INSUFFICIENT
        for ((ingredientName, neededQty) in requiredIngredients) {
          val inv = invDao.getInventoryItemIgnoreCase(ingredientName)
          if (inv != null && inv.current_stock + 1e-6 < neededQty) {
            return@withTransaction OrderPlacementResult.InsufficientStock(
              itemName = inv.item_name,
              required = neededQty,
              available = inv.current_stock,
              message = "ክምችት በቂ አይደለም: ${inv.item_name}! የሚያስፈልገው: $neededQty ${inv.unit}፣ በክምችት ያለው: ${inv.current_stock} ${inv.unit}። እባክዎ መጀመሪያ ክምችት ይሙሉ!"
            )
          }
        }

        // 3. Deduct from Inventory.current_stock and calculate COGS
        var calculatedCogs = 0.0
        val triggeredAlerts = mutableListOf<LowStockAlert>()

        for ((ingredientName, neededQty) in requiredIngredients) {
          val inv = invDao.getInventoryItemIgnoreCase(ingredientName)
          if (inv != null) {
            val cost = neededQty * inv.unit_cost
            calculatedCogs += cost
            val newStock = (inv.current_stock - neededQty).coerceAtLeast(0.0)
            // Deduction query in database
            val deductTs = System.currentTimeMillis()
            invDao.updateStock(inv.item_name, newStock, deductTs)
            deductedInventoryItems.add(inv.copy(current_stock = newStock, updated_at = deductTs))

            // INJECT THE REAL-TIME ALARM TRIGGER
            if (newStock <= inv.low_stock_threshold) {
              val alert = LowStockAlert(
                itemName = inv.item_name,
                currentStock = newStock,
                threshold = inv.low_stock_threshold,
                unit = inv.unit,
                timestamp = System.currentTimeMillis()
              )
              triggeredAlerts.add(alert)
            }
          }
        }

        if (calculatedCogs <= 0.0) {
          calculatedCogs = items.sumOf { it.totalCost }.takeIf { it > 0.0 } ?: (totalSalePrice * 0.45)
        }

        // 4. Calculate Net Profit: (Selling Price) - (Sum of ingredient costs used)
        val netProfit = (totalSalePrice - calculatedCogs).coerceAtLeast(0.0)

        // 5. Construct Order with total_sale_price, cogs, and net_profit
        val order = CafeOrder(
          id = uniqueId,
          orderNumber = assignedOrderNumber,
          tableNumber = tableNumber,
          tableLocation = tableLocation,
          waiterName = waiterName,
          timeAgo = "Just now",
          items = items,
          status = OrderStatus.PREPARING,
          timestamp = orderTime,
          isTakeaway = isTakeaway,
          takeawayFee = effectiveTakeawayFee,
          totalSalePrice = totalSalePrice,
          cogs = calculatedCogs,
          netProfit = netProfit
        )

        // Save order to Room database
        oDao?.insertOrder(OrderEntity.fromDomainModel(order, isSynced = false, syncPending = true))

        OrderPlacementResult.Success(order, triggeredAlerts)
      }

      if (transactionResult is OrderPlacementResult.Success) {
        val order = transactionResult.order
        _locallyDeductedOrderIds.add(order.id)
        _orders.update { listOf(order) + it }

        // Deduct direct menu item stock and persist to Room + Firestore
        val deductNow = System.currentTimeMillis()
        val updatedMenuToPersist = mutableListOf<MenuItem>()
        _menuItems.update { list ->
          list.map { menuItem ->
            val orderedQty = menuQtyMap[menuItem.id] ?: 0
            if (orderedQty > 0 && menuItem.trackStock) {
              val remaining = (menuItem.stockQuantity - orderedQty).coerceAtLeast(0)
              val updated = menuItem.copy(
                stockQuantity = remaining,
                isAvailable = if (remaining == 0) false else menuItem.isAvailable,
                updatedAt = deductNow
              )
              updatedMenuToPersist.add(updated)
              updated
            } else {
              menuItem
            }
          }
        }
        if (updatedMenuToPersist.isNotEmpty()) {
          menuItemDao?.let { dao ->
            repoScope.launch {
              dao.insertAll(updatedMenuToPersist.map { MenuItemEntity.fromDomain(it) })
            }
          }
          updatedMenuToPersist.forEach { firebaseSync?.syncMenuItem(it, isStockOnlyUpdate = true) }
        }
        // Sync deducted ingredient inventory items to Firestore with pending retry tracking
        if (deductedInventoryItems.isNotEmpty()) {
          deductedInventoryItems.forEach { entity ->
            syncInventoryWithRetryState(entity.toDomain(), isStockOnlyUpdate = true)
          }
        }

        // Update table occupancy
        _tables.update { tableList ->
          tableList.map { table ->
            if (table.number == tableNumber && table.room == tableLocation) {
              table.copy(
                isOccupied = true,
                assignedWaiter = waiterName,
                activeOrderId = order.id
              )
            } else {
              table
            }
          }
        }

        // Real-Time Alarm Trigger: Notify Manager Dashboard
        for (alert in transactionResult.lowStockAlerts) {
          _dismissedLowStockNames.remove(alert.itemName)
          _realtimeLowStockAlerts.tryEmit(alert)
        }
        // Check if any menu item just dropped into low or out of stock
        _menuItems.value.filter { item ->
          menuQtyMap.containsKey(item.id) && (item.isLowStock || item.isOutOfStock)
        }.forEach { item ->
          _dismissedLowStockNames.remove(item.name)
          _realtimeLowStockAlerts.tryEmit(
            LowStockAlert(
              itemName = item.name,
              currentStock = item.stockQuantity.toDouble(),
              threshold = item.lowStockThreshold.toDouble(),
              unit = "pcs"
            )
          )
        }
        refreshActiveLowStockAlerts()
        firebaseSync?.syncOrder(order)
        ensureServewareRecordForOrder(
          order = order,
          syncToCloud = true,
          expectedOverride = expectedServewareOverride
        )
      }

      return transactionResult
    } else {
      // In-memory atomic fallback with full recipe & inventory enforcement
      val invByName = _inventory.value.associateBy { it.itemName.trim().lowercase() }
      val requiredByKey = mutableMapOf<String, Double>()
      val recipesByMenuId = _recipes.value.groupBy { it.menuItemId }
      for (orderItem in items) {
        val itemRecipes = recipesByMenuId[orderItem.menuItemId].orEmpty()
        if (itemRecipes.isNotEmpty()) {
          for (rec in itemRecipes) {
            val key = rec.inventoryItemName.trim().lowercase()
            requiredByKey[key] = (requiredByKey[key] ?: 0.0) + (rec.quantityNeeded * orderItem.quantity)
          }
        } else {
          val fallbackKey = orderItem.name.trim().lowercase()
          if (invByName.containsKey(fallbackKey)) {
            requiredByKey[fallbackKey] = (requiredByKey[fallbackKey] ?: 0.0) + orderItem.quantity.toDouble()
          }
        }
      }

      for ((key, neededQty) in requiredByKey) {
        val inv = invByName[key] ?: continue
        if (inv.currentStock + 1e-6 < neededQty) {
          return OrderPlacementResult.InsufficientStock(
            itemName = inv.itemName,
            required = neededQty,
            available = inv.currentStock,
            message = "ክምችት በቂ አይደለም: ${inv.itemName}! የሚያስፈልገው: $neededQty ${inv.unit}፣ በክምችት ያለው: ${inv.currentStock} ${inv.unit}። እባክዎ መጀመሪያ ክምችት ይሙሉ!"
          )
        }
      }

      var calculatedCogs = 0.0
      val triggeredAlerts = mutableListOf<LowStockAlert>()
      if (requiredByKey.isNotEmpty()) {
        val deductNow = System.currentTimeMillis()
        _inventory.update { list ->
          list.map { inv ->
            val neededQty = requiredByKey[inv.itemName.trim().lowercase()] ?: 0.0
            if (neededQty > 0.0) {
              calculatedCogs += neededQty * inv.unitCost
              val newStock = (inv.currentStock - neededQty).coerceAtLeast(0.0)
              if (newStock <= inv.lowStockThreshold) {
                triggeredAlerts.add(
                  LowStockAlert(
                    itemName = inv.itemName,
                    currentStock = newStock,
                    threshold = inv.lowStockThreshold,
                    unit = inv.unit
                  )
                )
              }
              inv.copy(currentStock = newStock, updatedAt = deductNow)
            } else inv
          }
        }
      }

      if (calculatedCogs <= 0.0) {
        calculatedCogs = items.sumOf { it.totalCost }.takeIf { it > 0.0 } ?: (totalSalePrice * 0.45)
      }
      val netProfit = (totalSalePrice - calculatedCogs).coerceAtLeast(0.0)
      val order = CafeOrder(
        id = uniqueId,
        orderNumber = assignedOrderNumber,
        tableNumber = tableNumber,
        tableLocation = tableLocation,
        waiterName = waiterName,
        timeAgo = "Just now",
        items = items,
        status = OrderStatus.PREPARING,
        timestamp = orderTime,
        isTakeaway = isTakeaway,
        takeawayFee = effectiveTakeawayFee,
        syncPending = true,
        totalSalePrice = totalSalePrice,
        cogs = calculatedCogs,
        netProfit = netProfit
      )
      _locallyDeductedOrderIds.add(order.id)
      _orders.update { listOf(order) + it }
      _menuItems.update { list ->
        list.map { menuItem ->
          val orderedQty = menuQtyMap[menuItem.id] ?: 0
          if (orderedQty > 0 && menuItem.trackStock) {
            val remaining = (menuItem.stockQuantity - orderedQty).coerceAtLeast(0)
            menuItem.copy(
              stockQuantity = remaining,
              isAvailable = if (remaining == 0) false else menuItem.isAvailable
            )
          } else {
            menuItem
          }
        }
      }
      _tables.update { tableList ->
        tableList.map { table ->
          if (table.number == tableNumber && table.room == tableLocation) {
            table.copy(
              isOccupied = true,
              assignedWaiter = waiterName,
              activeOrderId = order.id
            )
          } else {
            table
          }
        }
      }
      for (alert in triggeredAlerts) {
        _dismissedLowStockNames.remove(alert.itemName)
        _realtimeLowStockAlerts.tryEmit(alert)
      }
      refreshActiveLowStockAlerts()
      firebaseSync?.syncOrder(order)
      ensureServewareRecordForOrder(
        order = order,
        syncToCloud = true,
        expectedOverride = expectedServewareOverride
      )
      return OrderPlacementResult.Success(order, triggeredAlerts)
    }
  }

  fun createOrder(
    tableNumber: Int,
    tableLocation: String,
    waiterName: String,
    items: List<OrderItem>,
    isTakeaway: Boolean = false,
    takeawayFee: Double? = null,
    expectedServewareOverride: ServewareBundle? = null
  ): CafeOrder {
    var createdOrder: CafeOrder? = null
    kotlinx.coroutines.runBlocking {
      val res = createOrderWithInventoryTransaction(
        tableNumber = tableNumber,
        tableLocation = tableLocation,
        waiterName = waiterName,
        items = items,
        isTakeaway = isTakeaway,
        takeawayFee = takeawayFee,
        expectedServewareOverride = expectedServewareOverride
      )
      if (res is OrderPlacementResult.Success) {
        createdOrder = res.order
      }
    }
    return createdOrder ?: CafeOrder(
      id = "ord_${System.currentTimeMillis()}_${(100..999).random()}",
      orderNumber = (_orders.value.maxOfOrNull { it.orderNumber } ?: 100) + 1,
      tableNumber = tableNumber,
      tableLocation = tableLocation,
      waiterName = waiterName,
      timeAgo = "Just now",
      items = items,
      status = OrderStatus.PREPARING,
      totalSalePrice = items.sumOf { it.totalPrice },
      cogs = items.sumOf { it.totalCost },
      netProfit = (items.sumOf { it.totalPrice } - items.sumOf { it.totalCost }).coerceAtLeast(0.0)
    )
  }

  fun dismissLowStockAlert(alertId: String) {
    val target = _activeLowStockAlerts.value.find { it.id == alertId }
    if (target != null) {
      _dismissedLowStockNames.add(target.itemName)
    }
    _activeLowStockAlerts.update { list -> list.filterNot { it.id == alertId } }
  }

  fun restockInventoryItem(name: String, addedAmount: Double) {
    val cleanName = name.trim()
    val now = System.currentTimeMillis()
    var updatedDomain: InventoryItem? = null
    _inventory.update { list ->
      list.map { item ->
        if (item.itemName.equals(cleanName, ignoreCase = true)) {
          val updated = (item.currentStock + addedAmount).coerceAtLeast(0.0)
          if (updated > item.lowStockThreshold) {
            _activeLowStockAlerts.update { alerts -> alerts.filterNot { it.itemName == item.itemName } }
          }
          item.copy(currentStock = updated, updatedAt = now).also { updatedDomain = it }
        } else item
      }
    }
    updatedDomain?.let { markInventoryPendingUpsert(it.itemName) }
    refreshActiveLowStockAlerts()
    repoScope.launch {
      val inv = inventoryDao?.getInventoryItemIgnoreCase(cleanName)
      if (inv != null) {
        val updated = (inv.current_stock + addedAmount).coerceAtLeast(0.0)
        inventoryDao?.updateStock(inv.item_name, updated, now)
        if (updated > inv.low_stock_threshold) {
          _activeLowStockAlerts.update { list -> list.filterNot { it.itemName == inv.item_name } }
        }
        syncInventoryWithRetryState(inv.copy(current_stock = updated, updated_at = now).toDomain())
      } else {
        updatedDomain?.let { syncInventoryWithRetryState(it) }
      }
    }
  }

  fun updateInventoryItem(
    oldName: String,
    newName: String = oldName,
    currentStock: Double,
    unitCost: Double,
    threshold: Double,
    unit: String = "units"
  ) {
    val trimmedNew = newName.trim()
    val trimmedOld = oldName.trim()
    val finalName = trimmedNew.ifBlank { trimmedOld }
    val cleanUnit = unit.trim().ifBlank { "units" }
    val safeStock = currentStock.coerceAtLeast(0.0)
    val safeCost = unitCost.coerceAtLeast(0.0)
    val safeThreshold = threshold.coerceAtLeast(0.0)
    val now = System.currentTimeMillis()
    val updatedItem = InventoryItem(
      itemName = finalName,
      currentStock = safeStock,
      unitCost = safeCost,
      lowStockThreshold = safeThreshold,
      unit = cleanUnit,
      updatedAt = now
    )
    _inventory.update { list ->
      val filtered = list.filterNot { it.itemName.equals(trimmedOld, ignoreCase = true) || it.itemName.equals(finalName, ignoreCase = true) }
      (filtered + updatedItem).sortedBy { it.itemName }
    }
    val renamed = trimmedNew.isNotBlank() && !trimmedNew.equals(trimmedOld, ignoreCase = true)
    if (renamed) {
      _recipes.update { recs ->
        recs.map { rec ->
          if (rec.inventoryItemName.equals(trimmedOld, ignoreCase = true)) {
            rec.copy(inventoryItemName = finalName)
          } else rec
        }
      }
      _activeLowStockAlerts.update { list -> list.filterNot { it.itemName.equals(trimmedOld, ignoreCase = true) } }
      clearInventoryPendingUpsert(trimmedOld)
      markInventoryPendingDelete(trimmedOld)
    } else if (safeStock > safeThreshold) {
      _activeLowStockAlerts.update { list -> list.filterNot { it.itemName.equals(trimmedOld, ignoreCase = true) } }
    }
    markInventoryPendingUpsert(finalName)
    refreshActiveLowStockAlerts()
    repoScope.launch {
      val entity = InventoryEntity.fromDomain(updatedItem)
      val db = cafeDatabase
      if (db != null) {
        db.withTransaction {
          val existingOld = inventoryDao?.getInventoryItemIgnoreCase(trimmedOld)
          if (renamed) {
            if (existingOld != null) {
              inventoryDao?.delete(existingOld.item_name)
              recipeDao?.updateIngredientName(existingOld.item_name, finalName)
            } else {
              inventoryDao?.delete(trimmedOld)
              recipeDao?.updateIngredientName(trimmedOld, finalName)
            }
          }
          inventoryDao?.insertOrUpdate(entity)
        }
      } else {
        if (renamed) {
          inventoryDao?.delete(trimmedOld)
          recipeDao?.updateIngredientName(trimmedOld, finalName)
        }
        inventoryDao?.insertOrUpdate(entity)
      }
      if (renamed) {
        deleteInventoryWithRetryState(trimmedOld)
      }
      syncInventoryWithRetryState(updatedItem)
    }
    recalculateAllLinkedMenuCosts()
  }

  fun addInventoryItem(name: String, currentStock: Double, unitCost: Double, threshold: Double, unit: String = "units") {
    val cleanName = name.trim()
    val now = System.currentTimeMillis()
    val domainItem = InventoryItem(
      itemName = cleanName,
      currentStock = currentStock.coerceAtLeast(0.0),
      unitCost = unitCost.coerceAtLeast(0.0),
      lowStockThreshold = threshold.coerceAtLeast(0.0),
      unit = unit.trim().ifBlank { "units" },
      updatedAt = now
    )
    _inventory.update { list ->
      val idx = list.indexOfFirst { it.itemName.equals(cleanName, ignoreCase = true) }
      (if (idx >= 0) list.toMutableList().apply { set(idx, domainItem) } else list + domainItem).sortedBy { it.itemName }
    }
    markInventoryPendingUpsert(cleanName)
    refreshActiveLowStockAlerts()
    repoScope.launch {
      inventoryDao?.insertOrUpdate(InventoryEntity.fromDomain(domainItem))
      syncInventoryWithRetryState(domainItem)
    }
  }

  fun deleteInventoryItem(name: String) {
    val cleanName = name.trim()
    _inventory.update { list -> list.filterNot { it.itemName.equals(cleanName, ignoreCase = true) } }
    _recipes.update { list -> list.filterNot { it.inventoryItemName.equals(cleanName, ignoreCase = true) } }
    _activeLowStockAlerts.update { list -> list.filterNot { it.itemName.equals(cleanName, ignoreCase = true) } }
    _dismissedLowStockNames.removeAll { it.equals(cleanName, ignoreCase = true) }
    markInventoryPendingDelete(cleanName)
    repoScope.launch {
      val existing = inventoryDao?.getInventoryItemIgnoreCase(cleanName)
      val targetName = existing?.item_name ?: cleanName
      val db = cafeDatabase
      if (db != null) {
        db.withTransaction {
          inventoryDao?.delete(targetName)
          recipeDao?.deleteRecipesForIngredient(targetName)
        }
      } else {
        inventoryDao?.delete(targetName)
        recipeDao?.deleteRecipesForIngredient(targetName)
      }
      deleteInventoryWithRetryState(targetName)
    }
  }

  fun recalculateMenuItemCostFromRecipes(menuItemId: String) {
    val itemRecipes = _recipes.value.filter { it.menuItemId == menuItemId }
    val invMap = _inventory.value.associateBy { it.itemName.trim().lowercase() }
    val targetMenu = _menuItems.value.find { it.id == menuItemId } ?: return
    val newCost = if (itemRecipes.isEmpty()) {
      targetMenu.price * 0.45
    } else {
      val sum = itemRecipes.sumOf { rec ->
        val inv = invMap[rec.inventoryItemName.trim().lowercase()]
        if (inv != null) rec.quantityNeeded * inv.unitCost else 0.0
      }
      if (sum > 0.0) sum else targetMenu.costPrice
    }
    if (kotlin.math.abs(newCost - targetMenu.costPrice) > 0.001) {
      val now = System.currentTimeMillis()
      val updated = targetMenu.copy(costPrice = newCost, updatedAt = now)
      _menuItems.update { list -> list.map { if (it.id == menuItemId) updated else it } }
      persistAndSyncMenuItem(updated)
    }
  }

  private fun recalculateAllLinkedMenuCosts() {
    val linkedMenuIds = _recipes.value.map { it.menuItemId }.distinct()
    linkedMenuIds.forEach { menuId ->
      recalculateMenuItemCostFromRecipes(menuId)
    }
  }

  /**
   * Connects any unlinked menu items whose names match existing raw inventory items
   * (exact match first, then clear single-ingredient containment match) with qty 1.0.
   * Returns the number of menu items newly connected to the recipe matrix.
   */
  fun autoConnectMatchingMenuItemsToRecipes(): Int {
    val inventoryList = _inventory.value
    if (inventoryList.isEmpty()) return 0
    val linkedMenuIds = _recipes.value.map { it.menuItemId }.toSet()
    var connectedCount = 0

    for (menu in _menuItems.value) {
      if (menu.id in linkedMenuIds) continue
      val menuNorm = menu.name.trim().lowercase()
      if (menuNorm.isBlank()) continue

      val matchedInv = inventoryList.firstOrNull {
        it.itemName.trim().lowercase() == menuNorm
      } ?: run {
        val containsMatches = inventoryList.filter { inv ->
          val invNorm = inv.itemName.trim().lowercase()
          invNorm.length >= 3 && (menuNorm.contains(invNorm) || invNorm.contains(menuNorm))
        }
        if (containsMatches.size == 1) containsMatches.first() else null
      }

      if (matchedInv != null) {
        addOrUpdateRecipe(menu.id, matchedInv.itemName, 1.0)
        connectedCount++
      }
    }
    return connectedCount
  }

  fun addOrUpdateRecipe(menuItemId: String, ingredientName: String, quantityNeeded: Double) {
    val cleanIngredient = ingredientName.trim()
    val newRec = RecipeItem(menuItemId = menuItemId, inventoryItemName = cleanIngredient, quantityNeeded = quantityNeeded.coerceAtLeast(0.0))
    _recipes.update { list ->
      list.filterNot { it.menuItemId == menuItemId && it.inventoryItemName.equals(cleanIngredient, ignoreCase = true) } + newRec
    }
    recalculateMenuItemCostFromRecipes(menuItemId)
    repoScope.launch {
      recipeDao?.insertRecipe(com.example.data.local.RecipeEntity(menuItemId, newRec.inventoryItemName, newRec.quantityNeeded))
      recipeDao?.getAllRecipes()?.let { allRecs ->
        _recipes.value = allRecs.map { it.toDomain() }
      }
    }
  }

  fun removeRecipe(menuItemId: String, ingredientName: String) {
    _recipes.update { list ->
      list.filterNot { it.menuItemId == menuItemId && it.inventoryItemName.equals(ingredientName.trim(), ignoreCase = true) }
    }
    recalculateMenuItemCostFromRecipes(menuItemId)
    repoScope.launch {
      recipeDao?.deleteRecipe(menuItemId, ingredientName)
      recipeDao?.getAllRecipes()?.let { allRecs ->
        _recipes.value = allRecs.map { it.toDomain() }
      }
    }
  }

  fun clearTable(tableNumber: Int, room: String) {
    _tables.update { list ->
      list.map { table ->
        if (table.number == tableNumber && table.room == room) {
          table.copy(
            isOccupied = false,
            cleanliness = TableCleanliness.CLEAN,
            assignedWaiter = null,
            activeOrderId = null
          )
        } else {
          table
        }
      }
    }
  }

  fun markTableNeedsCleaning(tableNumber: Int, room: String) {
    _tables.update { list ->
      list.map { table ->
        if (table.number == tableNumber && table.room == room) {
          table.copy(
            isOccupied = false,
            cleanliness = TableCleanliness.NEEDS_CLEANING
          )
        } else {
          table
        }
      }
    }
  }

  fun submitPaymentDetails(
    orderId: String,
    method: PaymentMethod,
    amountTendered: Double? = null,
    changeGiven: Double? = null,
    transactionRef: String? = null
  ) {
    var syncedUpdate: CafeOrder? = null
    _orders.update { list ->
      list.map { order ->
        if (order.id == orderId) {
          val updated = order.copy(
            paymentMethod = method,
            amountTendered = amountTendered ?: order.amountTendered,
            changeGiven = changeGiven ?: order.changeGiven,
            transactionRef = transactionRef ?: order.transactionRef,
            bankTransferRef = if (method != PaymentMethod.CASH) (transactionRef ?: order.bankTransferRef) else order.bankTransferRef,
            syncPending = true
          )
          syncedUpdate = updated
          orderDao?.let { dao ->
            repoScope.launch {
              dao.insertOrder(OrderEntity.fromDomainModel(updated, isSynced = false, syncPending = true))
            }
          }
          updated
        } else {
          order
        }
      }
    }
    syncedUpdate?.let { firebaseSync?.syncOrder(it) }
  }

  fun verifyPaymentByCashier(
    orderId: String,
    cashierName: String,
    method: PaymentMethod,
    bankRef: String? = null,
    note: String? = null,
    amountTendered: Double? = null,
    changeGiven: Double? = null
  ) {
    val now = System.currentTimeMillis()
    var orderToCredit: CafeOrder? = null
    var syncedUpdate: CafeOrder? = null
    _orders.update { list ->
      list.map { order ->
        if (order.id == orderId) {
          val wasAlreadyVerified = order.cashierVerified
          val updated = order.copy(
            paymentStatus = PaymentStatus.PAID,
            paidAt = order.paidAt ?: now,
            cashierVerified = true,
            cashierVerifiedBy = cashierName,
            cashierVerifiedAt = now,
            cashierVerificationMethod = method,
            paymentMethod = method,
            bankTransferRef = bankRef ?: order.bankTransferRef,
            transactionRef = bankRef ?: order.transactionRef,
            cashierNote = note,
            amountTendered = amountTendered ?: (if (method == PaymentMethod.CASH) order.total else order.amountTendered),
            changeGiven = changeGiven ?: 0.0,
            syncPending = true
          )
          syncedUpdate = updated
          if (!wasAlreadyVerified) {
            orderToCredit = updated
          }
          orderDao?.let { dao ->
            repoScope.launch {
              dao.insertOrder(OrderEntity.fromDomainModel(updated, isSynced = false, syncPending = true))
            }
          }
          updated
        } else {
          order
        }
      }
    }
    syncedUpdate?.let { firebaseSync?.syncOrder(it) }
    // Update waiter stats and daily report after cashier verification
    orderToCredit?.let { ord ->
      incrementWaiterStats(ord.waiterName, ord.total)
    }
  }

  /**
   * Cashier verifies the order so that it can be dispatched and displayed on the kitchen portal.
   */
  fun verifyOrderByCashier(
    orderId: String,
    cashierName: String,
    note: String? = null
  ) {
    val now = System.currentTimeMillis()
    var orderToCredit: CafeOrder? = null
    var syncedUpdate: CafeOrder? = null
    _orders.update { list ->
      list.map { order ->
        if (order.id == orderId) {
          val wasAlreadyVerified = order.cashierVerified
          val updated = order.copy(
            cashierVerified = true,
            cashierVerifiedBy = cashierName,
            cashierVerifiedAt = now,
            cashierNote = note ?: order.cashierNote,
            status = if (order.status == OrderStatus.READY || order.status == OrderStatus.SERVED || order.status == OrderStatus.ARCHIVED) order.status else OrderStatus.PREPARING,
            syncPending = true
          )
          syncedUpdate = updated
          if (!wasAlreadyVerified) {
            orderToCredit = updated
          }
          orderDao?.let { dao ->
            repoScope.launch {
              dao.insertOrder(OrderEntity.fromDomainModel(updated, isSynced = false, syncPending = true))
            }
          }
          updated
        } else {
          order
        }
      }
    }
    syncedUpdate?.let { firebaseSync?.syncOrder(it) }
    orderToCredit?.let { ord ->
      incrementWaiterStats(ord.waiterName, ord.total)
    }
  }

  fun canClearTable(tableNumber: Int, room: String): Boolean {
    // Waiters are allowed to clear tables before the payment is done
    return true
  }

  fun markOrderPaidAndClearTable(orderId: String, waiterName: String): Boolean {
    val order = _orders.value.find { it.id == orderId } ?: return false
    val now = System.currentTimeMillis()
    var syncedUpdate: CafeOrder? = null
    _orders.update { list ->
      list.map { ord ->
        if (ord.id == orderId) {
          val updated = ord.copy(
            paymentStatus = PaymentStatus.PAID,
            paidAt = now,
            syncPending = true
          )
          syncedUpdate = updated
          orderDao?.let { dao ->
            repoScope.launch {
              dao.insertOrder(OrderEntity.fromDomainModel(updated, isSynced = false, syncPending = true))
            }
          }
          updated
        } else {
          ord
        }
      }
    }
    syncedUpdate?.let { firebaseSync?.syncOrder(it) }
    // Clear the table so it becomes immediately available for other guests
    clearTable(order.tableNumber, order.tableLocation)
    return true
  }

  fun processPayment(
    orderId: String,
    method: PaymentMethod,
    amountTendered: Double,
    changeGiven: Double,
    transactionRef: String? = null
  ) {
    val now = System.currentTimeMillis()
    var orderToCredit: CafeOrder? = null
    var syncedUpdate: CafeOrder? = null
    _orders.update { list ->
      list.map { order ->
        if (order.id == orderId) {
          val wasAlreadyVerified = order.cashierVerified
          val updated = order.copy(
            paymentStatus = PaymentStatus.PAID,
            paymentMethod = method,
            amountTendered = amountTendered,
            changeGiven = changeGiven,
            transactionRef = transactionRef,
            paidAt = now,
            cashierVerified = true,
            cashierVerifiedBy = order.cashierVerifiedBy ?: "Cashier (ካሼር)",
            cashierVerifiedAt = order.cashierVerifiedAt ?: now,
            cashierVerificationMethod = method,
            syncPending = true
          )
          syncedUpdate = updated
          if (!wasAlreadyVerified) {
            orderToCredit = updated
          }
          orderDao?.let { dao ->
            repoScope.launch {
              dao.insertOrder(OrderEntity.fromDomainModel(updated, isSynced = false, syncPending = true))
            }
          }
          // For dine-in orders, after payment the table is ready for clearance/cleaning
          if (!order.isTakeaway) {
            markTableNeedsCleaning(order.tableNumber, order.tableLocation)
          }
          updated
        } else {
          order
        }
      }
    }
    syncedUpdate?.let { firebaseSync?.syncOrder(it) }
    orderToCredit?.let { ord ->
      incrementWaiterStats(ord.waiterName, ord.total)
    }
  }

  private fun findShiftReconciliationForWaiterOnDate(
    waiterName: String,
    dateLabel: String = todayDateLabel()
  ): WaiterShiftReconciliation? {
    val targetId = buildReconciliationId(dateLabel, waiterName)
    val byId = _shiftReconciliations.value[targetId]
    if (byId != null && byId.dateLabel == dateLabel) return byId
    return _shiftReconciliations.value.values.firstOrNull {
      it.dateLabel == dateLabel && doesWaiterMatch(it.waiterName, waiterName)
    }
  }

  private fun syncShiftReconciliationWithState(recon: WaiterShiftReconciliation) {
    val service = firebaseSync
    if (service == null) {
      _shiftReconSyncStates.update { it + (recon.id to ShiftReconciliationSyncState.PENDING_RETRY) }
      return
    }
    _shiftReconSyncStates.update { it + (recon.id to ShiftReconciliationSyncState.SYNCING) }
    service.syncShiftReconciliation(recon) { resultState ->
      _shiftReconSyncStates.update { it + (recon.id to resultState) }
    }
  }

  fun retryShiftReconciliationSync(reconId: String) {
    val recon = _shiftReconciliations.value[reconId] ?: return
    syncShiftReconciliationWithState(recon)
  }

  fun retryPendingShiftReconciliations() {
    val pendingIds = _shiftReconSyncStates.value
      .filterValues { it == ShiftReconciliationSyncState.PENDING_RETRY || it == ShiftReconciliationSyncState.ERROR }
      .keys
      .toList()
    pendingIds.forEach { reconId ->
      _shiftReconciliations.value[reconId]?.let { recon ->
        if (recon.isSubmitted) {
          syncShiftReconciliationWithState(recon)
        }
      }
    }
  }

  fun calculateShiftReconciliation(
    waiterName: String,
    customCountedCash: Double? = null,
    dateLabel: String = todayDateLabel()
  ): WaiterShiftReconciliation {
    val waiterOrders = _orders.value.filter { order ->
      isTimestampOnDate(order.timestamp, dateLabel) && doesWaiterMatch(order.waiterName, waiterName)
    }

    val paidOrders = waiterOrders.filter { it.paymentStatus == PaymentStatus.PAID }
    val unpaidOrders = waiterOrders.filter { it.paymentStatus != PaymentStatus.PAID }

    val cashOrders = paidOrders.filter { effectivePaymentMethod(it) == PaymentMethod.CASH }
    val telebirrOrders = paidOrders.filter { effectivePaymentMethod(it) == PaymentMethod.TELEBIRR }
    val cbeOrders = paidOrders.filter { effectivePaymentMethod(it) == PaymentMethod.CBE_BIRR }

    val cashRev = cashOrders.sumOf { it.total }
    val telebirrRev = telebirrOrders.sumOf { it.total }
    val cbeRev = cbeOrders.sumOf { it.total }
    val totalRev = paidOrders.sumOf { it.total }
    val takeawayFees = paidOrders.filter { it.isTakeaway }.sumOf { it.takeawayFee }
    val unpaidRev = unpaidOrders.sumOf { it.total }

    val existing = findShiftReconciliationForWaiterOnDate(waiterName, dateLabel)
    val counted = (customCountedCash ?: existing?.countedCash ?: cashRev).coerceAtLeast(0.0)
    val canonicalId = existing?.id ?: buildReconciliationId(dateLabel, waiterName)

    return WaiterShiftReconciliation(
      waiterId = existing?.waiterId?.ifBlank { waiterName } ?: waiterName,
      waiterName = waiterName,
      dateLabel = dateLabel,
      totalOrders = waiterOrders.size,
      totalRevenue = totalRev,
      cashOrdersCount = cashOrders.size,
      cashRevenue = cashRev,
      telebirrOrdersCount = telebirrOrders.size,
      telebirrRevenue = telebirrRev,
      cbeOrdersCount = cbeOrders.size,
      cbeRevenue = cbeRev,
      takeawayFees = takeawayFees,
      unpaidOrdersCount = unpaidOrders.size,
      unpaidRevenue = unpaidRev,
      countedCash = counted,
      discrepancy = counted - cashRev,
      isSubmitted = existing?.isSubmitted ?: false,
      submittedTimestamp = existing?.submittedTimestamp,
      note = existing?.note ?: "",
      id = canonicalId,
      cashierVerified = existing?.cashierVerified ?: false,
      cashierVerifiedBy = existing?.cashierVerifiedBy,
      cashierVerifiedAt = existing?.cashierVerifiedAt,
      collectedCashByCashier = existing?.collectedCashByCashier ?: 0.0,
      verifiedDigitalAmount = existing?.verifiedDigitalAmount ?: 0.0,
      cashierNote = existing?.cashierNote ?: ""
    )
  }

  fun submitShiftReconciliation(reconciliation: WaiterShiftReconciliation): ShiftSubmitResult {
    val targetDate = reconciliation.dateLabel.ifBlank { todayDateLabel() }
    val canonical = calculateShiftReconciliation(
      waiterName = reconciliation.waiterName,
      customCountedCash = reconciliation.countedCash,
      dateLabel = targetDate
    )
    if (canonical.unpaidOrdersCount > 0) {
      return ShiftSubmitResult.BlockedUnpaidOrders(
        unpaidCount = canonical.unpaidOrdersCount,
        unpaidAmount = canonical.unpaidRevenue
      )
    }
    val updated = canonical.copy(
      isSubmitted = true,
      submittedTimestamp = System.currentTimeMillis(),
      note = reconciliation.note.trim()
    )
    _shiftReconciliations.update { map ->
      map + (updated.id to updated)
    }
    shiftReconciliationDao?.let { dao ->
      repoScope.launch {
        dao.insertReconciliation(ShiftReconciliationEntity.fromDomainModel(updated))
      }
    }
    syncShiftReconciliationWithState(updated)
    return ShiftSubmitResult.Submitted(updated)
  }

  fun verifyWaiterShiftByCashier(
    waiterName: String,
    cashierName: String,
    collectedCash: Double,
    verifiedDigitalAmount: Double,
    note: String = "",
    dateLabel: String = todayDateLabel()
  ) {
    val currentRecon = calculateShiftReconciliation(waiterName = waiterName, dateLabel = dateLabel)
    val now = System.currentTimeMillis()
    val updated = currentRecon.copy(
      isSubmitted = true,
      submittedTimestamp = currentRecon.submittedTimestamp ?: now,
      cashierVerified = true,
      cashierVerifiedBy = cashierName.ifBlank { "Cashier (ካሼር)" },
      cashierVerifiedAt = now,
      collectedCashByCashier = collectedCash.coerceAtLeast(0.0),
      verifiedDigitalAmount = verifiedDigitalAmount.coerceAtLeast(0.0),
      cashierNote = note.trim()
    )
    _shiftReconciliations.update { map ->
      map + (updated.id to updated)
    }
    shiftReconciliationDao?.let { dao ->
      repoScope.launch {
        dao.insertReconciliation(ShiftReconciliationEntity.fromDomainModel(updated))
      }
    }
    syncShiftReconciliationWithState(updated)
  }

  fun getAllWaitersShiftReconciliations(dateLabel: String = todayDateLabel()): List<WaiterShiftReconciliation> {
    val waiterByKey = linkedMapOf<String, String>()
    fun registerName(name: String) {
      val trimmed = name.trim()
      if (trimmed.isEmpty()) return
      val key = normalizeWaiterKey(trimmed)
      if (key.isEmpty()) return
      val existing = waiterByKey[key]
      if (existing == null || trimmed.length < existing.length) {
        waiterByKey[key] = trimmed
      }
    }

    _waiters.value.forEach { registerName(it.name) }
    _orders.value
      .filter { isTimestampOnDate(it.timestamp, dateLabel) }
      .forEach { registerName(it.waiterName) }
    _shiftReconciliations.value.values
      .filter { it.dateLabel == dateLabel }
      .forEach { registerName(it.waiterName) }

    return waiterByKey.values
      .map { calculateShiftReconciliation(it, dateLabel = dateLabel) }
      .sortedWith(compareBy<WaiterShiftReconciliation> { it.cashierVerified }.thenByDescending { it.isSubmitted }.thenByDescending { it.totalRevenue })
  }

  private fun ensureServewareRecordForOrder(
    order: CafeOrder,
    syncToCloud: Boolean = false,
    expectedOverride: ServewareBundle? = null
  ) {
    val autoExpected = calculateExpectedServeware(order.items, _menuItems.value, order.isTakeaway)
    val expected = expectedOverride ?: autoExpected
    if (expected.isEmpty()) return
    val recordId = "sw_${order.id}"
    val existing = _servewareRecords.value.find { it.orderId == order.id || it.id == recordId }
    if (existing != null) return

    val baseSummary = order.items.joinToString(", ") { "${it.quantity}x ${it.name}" }
    val dishNote = if (expectedOverride != null && autoExpected.dishes != expected.dishes && expected.dishes > 0) {
      if (expected.dishes == 1) " • (በ1 ሳህን በጋራ)" else " • (በ${expected.dishes} ሳህን)"
    } else {
      ""
    }
    val foodSummary = (baseSummary + dishNote).take(480)
    val record = ServewareControlRecord(
      id = recordId,
      orderId = order.id,
      orderNumber = order.orderNumber,
      tableNumber = order.tableNumber,
      tableLocation = order.tableLocation,
      waiterName = order.waiterName,
      foodSummary = foodSummary,
      expected = expected,
      status = ServewareStatus.ISSUED,
      createdAt = order.timestamp
    )
    _servewareRecords.update { current ->
      if (current.any { it.orderId == order.id }) current else listOf(record) + current
    }
    servewareDao?.let { dao ->
      repoScope.launch { dao.insertRecord(ServewareEntity.fromDomainModel(record)) }
    }
    if (syncToCloud) {
      firebaseSync?.syncServewareRecord(record)
    }
  }

  fun updateExpectedServeware(
    recordId: String,
    updatedExpected: ServewareBundle,
    note: String = ""
  ): ServewareControlRecord? {
    if (updatedExpected.isEmpty()) return null
    val cleanNote = note.trim()
    var updatedRecord: ServewareControlRecord? = null
    _servewareRecords.update { list ->
      list.map { rec ->
        if (rec.id == recordId) {
          val summaryTag = when {
            cleanNote.isNotBlank() -> " • የተስተካከለ: $cleanNote"
            rec.expected.dishes != updatedExpected.dishes ->
              if (updatedExpected.dishes == 1) " • (በ1 ሳህን በጋራ)" else " • (ሳህን: ${updatedExpected.dishes})"
            else -> ""
          }
          val nextSummary = if (summaryTag.isNotBlank() && !rec.foodSummary.endsWith(summaryTag)) {
            (rec.foodSummary + summaryTag).take(480)
          } else {
            rec.foodSummary
          }
          val next = rec.copy(
            expected = updatedExpected,
            foodSummary = nextSummary
          )
          updatedRecord = next
          next
        } else {
          rec
        }
      }
    }
    updatedRecord?.let { rec ->
      servewareDao?.let { dao ->
        repoScope.launch { dao.insertRecord(ServewareEntity.fromDomainModel(rec)) }
      }
      firebaseSync?.syncServewareRecord(rec)
    }
    return updatedRecord
  }

  fun collectServewareByWaiter(
    recordId: String,
    collected: ServewareBundle,
    note: String = "",
    expectedOverride: ServewareBundle? = null
  ) {
    val now = System.currentTimeMillis()
    var updatedRecord: ServewareControlRecord? = null
    _servewareRecords.update { list ->
      list.map { rec ->
        if (rec.id == recordId) {
          val resolvedExpected = expectedOverride?.takeIf { !it.isEmpty() } ?: rec.expected
          val dishChangedNote = if (resolvedExpected.dishes != rec.expected.dishes && resolvedExpected.dishes > 0) {
            if (resolvedExpected.dishes == 1) " • (በ1 ሳህን በጋራ)" else " • (በ${resolvedExpected.dishes} ሳህን)"
          } else {
            ""
          }
          val next = rec.copy(
            expected = resolvedExpected,
            foodSummary = if (dishChangedNote.isNotBlank()) (rec.foodSummary + dishChangedNote).take(480) else rec.foodSummary,
            waiterCollected = collected,
            status = ServewareStatus.WAITER_COLLECTED,
            collectedByWaiterAt = now,
            waiterNote = note.trim()
          )
          updatedRecord = next
          next
        } else {
          rec
        }
      }
    }
    updatedRecord?.let { rec ->
      servewareDao?.let { dao ->
        repoScope.launch { dao.insertRecord(ServewareEntity.fromDomainModel(rec)) }
      }
      firebaseSync?.syncServewareRecord(rec)
    }
  }

  fun verifyServewareByCashier(
    recordId: String,
    cashierName: String,
    verifiedCounts: ServewareBundle,
    note: String = "",
    expectedOverride: ServewareBundle? = null
  ) {
    val now = System.currentTimeMillis()
    var updatedRecord: ServewareControlRecord? = null
    _servewareRecords.update { list ->
      list.map { rec ->
        if (rec.id == recordId) {
          val resolvedExpected = expectedOverride?.takeIf { !it.isEmpty() } ?: rec.expected
          val dishChangedNote = if (resolvedExpected.dishes != rec.expected.dishes && resolvedExpected.dishes > 0) {
            if (resolvedExpected.dishes == 1) " • (በ1 ሳህን በጋራ)" else " • (በ${resolvedExpected.dishes} ሳህን)"
          } else {
            ""
          }
          val resolvedWaiterCollected = if (rec.waiterCollected.isEmpty() && rec.status == ServewareStatus.ISSUED) {
            verifiedCounts
          } else {
            rec.waiterCollected
          }
          val next = rec.copy(
            expected = resolvedExpected,
            foodSummary = if (dishChangedNote.isNotBlank()) (rec.foodSummary + dishChangedNote).take(480) else rec.foodSummary,
            waiterCollected = resolvedWaiterCollected,
            collectedByWaiterAt = rec.collectedByWaiterAt ?: now,
            cashierVerifiedCounts = verifiedCounts,
            status = ServewareStatus.CASHIER_VERIFIED,
            verifiedByCashierName = cashierName.ifBlank { "Cashier (ካሼር)" },
            verifiedAt = now,
            cashierNote = note.trim()
          )
          updatedRecord = next
          next
        } else {
          rec
        }
      }
    }
    updatedRecord?.let { rec ->
      servewareDao?.let { dao ->
        repoScope.launch { dao.insertRecord(ServewareEntity.fromDomainModel(rec)) }
      }
      firebaseSync?.syncServewareRecord(rec)
    }
  }

  fun addAdditionalServewareToRecord(
    recordId: String,
    additional: ServewareBundle,
    note: String = ""
  ): ServewareControlRecord? {
    if (additional.isEmpty()) return null
    val existing = _servewareRecords.value.find { it.id == recordId } ?: return null
    val cleanNote = note.trim()

    // If the original record is already closed/verified by cashier, create a supplemental extra record
    // so closed verification history remains auditable.
    if (existing.status == ServewareStatus.CASHIER_VERIFIED) {
      val orderTag = if (existing.orderNumber > 0) "#${existing.orderNumber}" else "ጠረጴዛ ${existing.tableNumber}"
      val reason = if (cleanNote.isNotBlank()) "ተጨማሪ ለ$orderTag: $cleanNote" else "ተጨማሪ ለ$orderTag"
      return issueExtraServeware(
        tableNumber = existing.tableNumber,
        tableLocation = existing.tableLocation,
        waiterName = existing.waiterName,
        extra = additional,
        reason = reason
      )
    }

    val extraTag = " • +ተጨማሪ: ${additional.formatSummaryAm()}" +
      if (cleanNote.isNotBlank()) " ($cleanNote)" else ""
    var updatedRecord: ServewareControlRecord? = null
    _servewareRecords.update { list ->
      list.map { rec ->
        if (rec.id == recordId) {
          val next = rec.copy(
            expected = rec.expected + additional,
            foodSummary = (rec.foodSummary + extraTag).take(480)
          )
          updatedRecord = next
          next
        } else {
          rec
        }
      }
    }
    updatedRecord?.let { rec ->
      servewareDao?.let { dao ->
        repoScope.launch { dao.insertRecord(ServewareEntity.fromDomainModel(rec)) }
      }
      firebaseSync?.syncServewareRecord(rec)
    }
    return updatedRecord
  }

  fun issueExtraServeware(
    tableNumber: Int,
    tableLocation: String,
    waiterName: String,
    extra: ServewareBundle,
    reason: String = ""
  ): ServewareControlRecord? {
    if (extra.isEmpty()) return null
    val now = System.currentTimeMillis()
    val cleanReason = reason.trim()
    val suffix = java.util.UUID.randomUUID().toString().take(6)
    val summary = buildString {
      append("ተጨማሪ ዕቃ (Extra): ")
      append(extra.formatSummaryAm())
      if (cleanReason.isNotBlank()) {
        append(" • ")
        append(cleanReason)
      }
    }.take(480)

    val record = ServewareControlRecord(
      id = "sw_extra_${now}_$suffix",
      orderId = "extra_${now}_$suffix",
      orderNumber = 0,
      tableNumber = tableNumber.coerceAtLeast(0),
      tableLocation = tableLocation.ifBlank { "In (እዚህ የሚበላ)" }.take(95),
      waiterName = waiterName.ifBlank { "Waiter (አስተናጋጅ)" }.take(95),
      foodSummary = summary,
      expected = extra,
      status = ServewareStatus.ISSUED,
      createdAt = now,
      waiterNote = cleanReason.take(280)
    )
    _servewareRecords.update { current -> listOf(record) + current }
    servewareDao?.let { dao ->
      repoScope.launch { dao.insertRecord(ServewareEntity.fromDomainModel(record)) }
    }
    firebaseSync?.syncServewareRecord(record)
    return record
  }

  fun updateWaiterPin(waiterId: String, newPin: String): Boolean {
    val clean = newPin.trim()
    if (clean.length < 4) return false
    var updated = false
    _waiters.update { list ->
      list.map { waiter ->
        if (waiter.id == waiterId) {
          updated = true
          waiter.copy(pin = clean)
        } else {
          waiter
        }
      }
    }
    return updated
  }

  fun toggleStarOfTheDay(waiterId: String) {
    _waiters.update { list ->
      list.map { waiter ->
        if (waiter.id == waiterId) {
          val nextStar = !waiter.isStarOfTheDay
          waiter.copy(
            isStarOfTheDay = nextStar,
            starAwardedAt = if (nextStar) System.currentTimeMillis() else null
          )
        } else {
          waiter
        }
      }
    }
  }

  fun toggleRecognize(waiterId: String, customMessage: String? = null) {
    _waiters.update { list ->
      list.map { waiter ->
        if (waiter.id == waiterId) {
          val nextRecognized = !waiter.isRecognized
          waiter.copy(
            isRecognized = nextRecognized,
            recognizedAt = if (nextRecognized) System.currentTimeMillis() else null,
            recognitionNote = if (nextRecognized) (customMessage ?: "ምርጥ አገልግሎትና ትጋት! (Outstanding customer service and dedication)") else null
          )
        } else {
          waiter
        }
      }
    }
  }

  fun addOrUpdateWaiter(waiter: WaiterProfile) {
    _waiters.update { list ->
      if (list.any { it.id == waiter.id }) {
        list.map { if (it.id == waiter.id) waiter else it }
      } else {
        list + waiter
      }
    }
  }

  private fun persistAndSyncMenuItem(item: MenuItem) {
    repoScope.launch {
      menuItemDao?.insert(MenuItemEntity.fromDomain(item))
    }
    firebaseSync?.syncMenuItem(item)
  }

  internal fun mergeRemoteMenuItems(remoteItems: List<MenuItem>) {
    if (remoteItems.isEmpty()) return
    val toPersist = mutableListOf<MenuItemEntity>()
    _menuItems.update { current ->
      val map = current.associateBy { it.id }.toMutableMap()
      for (remote in remoteItems) {
        val normalizedRemote = remote.copy(trackStock = false)
        val local = map[normalizedRemote.id]
        if (local == null || normalizedRemote.updatedAt > local.updatedAt) {
          map[normalizedRemote.id] = normalizedRemote
          toPersist.add(MenuItemEntity.fromDomain(normalizedRemote))
        }
      }
      map.values.sortedWith(compareBy<MenuItem> { it.category }.thenBy { it.id })
    }
    if (toPersist.isNotEmpty()) {
      repoScope.launch {
        menuItemDao?.insertAll(toPersist)
      }
    }
  }

  internal fun mergeRemoteInventory(remoteItems: List<InventoryItem>) {
    if (remoteItems.isEmpty()) return
    val toPersist = mutableListOf<InventoryEntity>()
    _inventory.update { current ->
      val map = current.associateBy { normalizedKey(it.itemName) }.toMutableMap()
      for (remote in remoteItems) {
        val key = normalizedKey(remote.itemName)
        if (isInventoryPendingUpsert(remote.itemName) || isInventoryPendingDelete(remote.itemName)) {
          continue
        }
        val local = map[key]
        if (local == null || remote.updatedAt > local.updatedAt) {
          map[key] = remote
          toPersist.add(InventoryEntity.fromDomain(remote))
        }
      }
      map.values.sortedBy { it.itemName }
    }
    if (toPersist.isNotEmpty()) {
      repoScope.launch {
        inventoryDao?.insertAll(toPersist)
      }
    }
    refreshActiveLowStockAlerts()
  }

  fun toggleMenuItemAvailability(itemId: String) {
    val now = System.currentTimeMillis()
    var persisted: MenuItem? = null
    _menuItems.update { list ->
      list.map { item ->
        if (item.id == itemId) {
          item.copy(isAvailable = !item.isAvailable, updatedAt = now).also { persisted = it }
        } else item
      }
    }
    persisted?.let { persistAndSyncMenuItem(it) }
  }

  fun addMenuItem(
    name: String,
    category: String,
    price: Double,
    description: String,
    costPrice: Double = price * 0.45,
    stockQuantity: Int = 50,
    trackStock: Boolean = false,
    lowStockThreshold: Int = 10
  ): MenuItem {
    val now = System.currentTimeMillis()
    val uniqueSuffix = java.util.UUID.randomUUID().toString().take(6)
    val newItem = MenuItem(
      id = "m_${now}_$uniqueSuffix",
      name = name,
      category = category,
      price = price,
      description = description,
      isAvailable = true,
      costPrice = costPrice,
      stockQuantity = stockQuantity,
      trackStock = false,
      lowStockThreshold = lowStockThreshold,
      updatedAt = now
    )
    _menuItems.update { it + newItem }
    persistAndSyncMenuItem(newItem)
    // Automatically link if an exact matching inventory ingredient already exists
    val exactInv = _inventory.value.firstOrNull {
      it.itemName.trim().equals(name.trim(), ignoreCase = true)
    }
    if (exactInv != null) {
      addOrUpdateRecipe(newItem.id, exactInv.itemName, 1.0)
    }
    refreshActiveLowStockAlerts()
    return _menuItems.value.find { it.id == newItem.id } ?: newItem
  }

  fun updateMenuItem(
    itemId: String,
    name: String,
    category: String,
    price: Double,
    description: String,
    costPrice: Double? = null,
    stockQuantity: Int? = null,
    trackStock: Boolean? = null,
    lowStockThreshold: Int? = null
  ) {
    val now = System.currentTimeMillis()
    var persisted: MenuItem? = null
    _menuItems.update { list ->
      list.map { item ->
        if (item.id == itemId) {
          val newStock = stockQuantity ?: item.stockQuantity
          item.copy(
            name = name,
            category = category,
            price = price,
            description = description,
            costPrice = costPrice ?: item.costPrice,
            stockQuantity = newStock,
            trackStock = false,
            lowStockThreshold = lowStockThreshold ?: item.lowStockThreshold,
            updatedAt = now
          ).also { persisted = it }
        } else {
          item
        }
      }
    }
    persisted?.let { updated ->
      persistAndSyncMenuItem(updated)
    }
    refreshActiveLowStockAlerts()
  }

  fun deleteMenuItem(itemId: String): MenuItem? {
    var removedItem: MenuItem? = null
    _menuItems.update { list ->
      val target = list.find { it.id == itemId }
      removedItem = target
      list.filterNot { it.id == itemId }
    }
    removedItem?.let { deleted ->
      _recipes.update { list -> list.filterNot { it.menuItemId == itemId } }
      repoScope.launch {
        menuItemDao?.delete(itemId)
        recipeDao?.deleteRecipesForMenuItem(itemId)
      }
      firebaseSync?.deleteMenuItemFromFirestore(itemId)
      _dismissedLowStockNames.remove(deleted.name)
      _activeLowStockAlerts.update { list -> list.filterNot { it.itemName == deleted.name } }
      refreshActiveLowStockAlerts()
    }
    return removedItem
  }

  fun updateMenuItemStock(itemId: String, newStock: Int) {
    val now = System.currentTimeMillis()
    var persisted: MenuItem? = null
    _menuItems.update { list ->
      list.map { item ->
        if (item.id == itemId) {
          val safe = newStock.coerceAtLeast(0)
          item.copy(
            stockQuantity = safe,
            trackStock = false,
            updatedAt = now
          ).also { persisted = it }
        } else item
      }
    }
    persisted?.let { updated ->
      persistAndSyncMenuItem(updated)
    }
    refreshActiveLowStockAlerts()
  }

  fun restockMenuItem(itemId: String, addedAmount: Int) {
    val now = System.currentTimeMillis()
    var persisted: MenuItem? = null
    _menuItems.update { list ->
      list.map { item ->
        if (item.id == itemId) {
          val updated = (item.stockQuantity + addedAmount).coerceAtLeast(0)
          item.copy(
            stockQuantity = updated,
            isAvailable = if (updated > 0) true else item.isAvailable,
            updatedAt = now
          ).also { persisted = it }
        } else item
      }
    }
    persisted?.let { persistAndSyncMenuItem(it) }
    refreshActiveLowStockAlerts()
  }

  fun updateMenuItemCost(itemId: String, newCost: Double) {
    val now = System.currentTimeMillis()
    var persisted: MenuItem? = null
    _menuItems.update { list ->
      list.map { item ->
        if (item.id == itemId) {
          item.copy(costPrice = newCost.coerceAtLeast(0.0), updatedAt = now).also { persisted = it }
        } else item
      }
    }
    persisted?.let { persistAndSyncMenuItem(it) }
  }

  fun updateMenuItemStockDetails(
    itemId: String,
    stockQuantity: Int,
    costPrice: Double,
    trackStock: Boolean,
    lowStockThreshold: Int
  ) {
    val now = System.currentTimeMillis()
    var persisted: MenuItem? = null
    _menuItems.update { list ->
      list.map { item ->
        if (item.id == itemId) {
          val safeStock = stockQuantity.coerceAtLeast(0)
          item.copy(
            stockQuantity = safeStock,
            costPrice = costPrice.coerceAtLeast(0.0),
            trackStock = false,
            lowStockThreshold = lowStockThreshold.coerceAtLeast(1),
            updatedAt = now
          ).also { persisted = it }
        } else item
      }
    }
    persisted?.let { updated ->
      persistAndSyncMenuItem(updated)
    }
    refreshActiveLowStockAlerts()
  }

  fun calculateProfitSummary(): ProfitSummary {
    val completedOrders = _orders.value.filter {
      it.cashierVerified || it.paymentStatus == PaymentStatus.PAID || it.status == OrderStatus.SERVED || it.status == OrderStatus.ARCHIVED
    }
    val menuMap = _menuItems.value.associateBy { it.id }

    var totalRevenue = 0.0
    var totalCost = 0.0
    var totalItemsSold = 0

    for (order in completedOrders) {
      totalRevenue += order.total
      for (item in order.items) {
        totalItemsSold += item.quantity
        val unitCost = if (item.unitCost > 0.0) {
          item.unitCost
        } else {
          menuMap[item.menuItemId]?.costPrice ?: (item.unitPrice * 0.45)
        }
        totalCost += (item.quantity * unitCost)
      }
    }

    val grossProfit = (totalRevenue - totalCost).coerceAtLeast(0.0)
    val margin = if (totalRevenue > 0) (grossProfit / totalRevenue) * 100.0 else 0.0

    // Inventory Table is the single source of truth for valuation and low/out-of-stock KPIs
    val currentInventory = _inventory.value
    val totalInventoryValue = currentInventory.sumOf { it.totalValuation }
    val lowStockCount = currentInventory.count { it.isLowStock }
    val outOfStockCount = currentInventory.count { it.isOutOfStock }

    val avgMarkupFactor = if (totalRevenue > 0.0 && totalCost > 0.0) {
      (totalRevenue / totalCost).coerceIn(1.0, 5.0)
    } else {
      val menuMargins = _menuItems.value.mapNotNull { m ->
        if (m.price > 0.0 && m.costPrice > 0.0) (m.price / m.costPrice).coerceIn(1.0, 5.0) else null
      }
      if (menuMargins.isNotEmpty()) menuMargins.average() else 1.8
    }
    val potentialRevenue = totalInventoryValue * avgMarkupFactor
    val potentialProfit = (potentialRevenue - totalInventoryValue).coerceAtLeast(0.0)

    return ProfitSummary(
      totalRevenue = totalRevenue,
      totalCostOfGoodsSold = totalCost,
      grossProfit = grossProfit,
      profitMarginPercent = margin,
      totalOrdersCount = completedOrders.size,
      totalItemsSold = totalItemsSold,
      totalInventoryValue = totalInventoryValue,
      potentialInventoryRevenue = potentialRevenue,
      potentialInventoryProfit = potentialProfit,
      lowStockCount = lowStockCount,
      outOfStockCount = outOfStockCount
    )
  }

  fun calculateMenuItemStockProfits(): List<MenuItemStockProfit> {
    val completedOrders = _orders.value.filter {
      it.cashierVerified || it.paymentStatus == PaymentStatus.PAID || it.status == OrderStatus.SERVED || it.status == OrderStatus.ARCHIVED
    }
    val menuMap = _menuItems.value.associateBy { it.id }

    val soldMap = mutableMapOf<String, Triple<Int, Double, Double>>()

    for (order in completedOrders) {
      for (item in order.items) {
        val prev = soldMap[item.menuItemId] ?: Triple(0, 0.0, 0.0)
        val unitCost = if (item.unitCost > 0.0) {
          item.unitCost
        } else {
          menuMap[item.menuItemId]?.costPrice ?: (item.unitPrice * 0.45)
        }
        val cost = item.quantity * unitCost
        soldMap[item.menuItemId] = Triple(
          prev.first + item.quantity,
          prev.second + item.totalPrice,
          prev.third + cost
        )
      }
    }

    return _menuItems.value.map { menuItem ->
      val (qtySold, rev, cost) = soldMap[menuItem.id] ?: Triple(0, 0.0, 0.0)
      val profit = (rev - cost).coerceAtLeast(0.0)
      val margin = if (rev > 0) (profit / rev) * 100.0 else menuItem.profitMarginPercent
      MenuItemStockProfit(
        item = menuItem,
        quantitySold = qtySold,
        revenueGenerated = rev,
        costOfGoodsSold = cost,
        realizedProfit = profit,
        profitMarginPercent = margin
      )
    }
  }

  // Dynamic served breakdown from real orders served by waiters
  fun getWaiterServedSections(waiterName: String): List<HistoricalServedSection> {
    val cleanName = waiterName.takeWhile { it != '(' }.trim()
    return _orders.value
      .filter {
        (it.status == OrderStatus.SERVED || it.status == OrderStatus.ARCHIVED) && (
          it.waiterName.equals(waiterName, ignoreCase = true) ||
          it.waiterName.contains(cleanName, ignoreCase = true) ||
          waiterName.contains(it.waiterName, ignoreCase = true)
        )
      }
      .map { order ->
        HistoricalServedSection(
          tableTitle = "Table ${order.tableNumber} (${order.tableLocation})",
          amount = order.total,
          itemsSummary = order.items.map { "• ${it.quantity}x ${it.name} (${(it.unitPrice * it.quantity).toInt()} ETB)" }
        )
      }
  }

  fun getWaiterSectionsByName(waiterName: String): List<HistoricalServedSection> =
    getWaiterServedSections(waiterName)

  fun clearAllOrders() {
    _orders.value = emptyList()
    orderDao?.let { dao ->
      repoScope.launch {
        dao.clearAllOrders()
      }
    }
  }

  // Deprecated stub for backwards compatibility, returns empty list
  fun seedSampleHistoricalOrders() {
    // No-op in commercial release
  }

  fun normalizePhoneNumber(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return when {
      digits.startsWith("251") && digits.length >= 11 -> "0" + digits.substring(3)
      digits.length == 9 && (digits.startsWith("9") || digits.startsWith("7")) -> "0$digits"
      else -> digits
    }
  }

  fun isLikelyPhoneNumber(input: String): Boolean {
    val clean = input.trim()
    if (clean.contains("@")) return false
    val digits = clean.filter { it.isDigit() }
    val invalidChars = clean.count { !it.isDigit() && it != '+' && it != ' ' && it != '-' && it != '(' && it != ')' }
    return digits.length >= 8 && invalidChars == 0
  }

  fun matchPhone(input: String, targetPhone: String): Boolean {
    val normInput = normalizePhoneNumber(input)
    val normTarget = normalizePhoneNumber(targetPhone)
    if (normInput.isBlank() || normTarget.isBlank()) return false
    if (normInput == normTarget) return true
    val minLen = minOf(normInput.length, normTarget.length)
    if (minLen >= 8 && normInput.takeLast(8) == normTarget.takeLast(8)) {
      return true
    }
    return false
  }

  fun isManagerRole(role: String): Boolean {
    val lower = role.lowercase()
    return lower.contains("manager") || lower.contains("ስራ አስኪያጅ")
  }

  fun isWaiterRole(role: String): Boolean {
    val lower = role.lowercase()
    return lower.contains("wait") || lower.contains("አስተናጋጅ")
  }

  fun isCashierRole(role: String): Boolean {
    val lower = role.lowercase()
    return lower.contains("cashier") || lower.contains("ካሼር") || lower.contains("ገንዘብ")
  }

  private suspend fun getCurrentEntities(): List<UserEntity> {
    val dao = userDao
    return if (dao != null) {
      dao.getAllUsers()
    } else {
      _registeredAccounts.value.map {
        UserEntity(
          id = it.id,
          fullName = it.fullName,
          email = it.email,
          role = it.role,
          pin = it.pin,
          phone = it.phone,
          approvalStatus = it.approvalStatus,
          staffUid = it.staffUid,
          cafeId = it.cafeId,
          cafeName = it.cafeName,
          createdAt = it.createdAt,
          lastLoginAt = it.lastLoginAt
        )
      }
    }
  }

  private fun syncAccountStateFromEntities(entities: List<UserEntity>) {
    _registeredAccounts.value = entities.map {
      RegisteredStaffAccount(
        id = it.id,
        fullName = it.fullName,
        email = it.email,
        role = it.role,
        pin = it.pin,
        phone = it.phone,
        approvalStatus = it.approvalStatus,
        staffUid = it.staffUid,
        cafeId = it.cafeId,
        cafeName = it.cafeName,
        createdAt = it.createdAt,
        lastLoginAt = it.lastLoginAt
      )
    }
    _users.value = entities.map {
      UserProfile(
        fullName = it.fullName,
        email = it.email,
        phone = it.phone,
        role = it.role,
        isLoggedIn = false,
        approvalStatus = it.approvalStatus,
        cafeId = it.cafeId,
        cafeName = it.cafeName
      )
    }
    _hasRegisteredManager.value = cloudManagerLockKnown || entities.any { isManagerRole(it.role) }
    val inferredCafe = entities.firstOrNull { it.cafeId.isNotBlank() }
    if (inferredCafe != null && _activeCafeId.value.isBlank()) {
      val normId = normalizeCafeCode(inferredCafe.cafeId)
      _activeCafeId.value = normId
      if (_activeCafeName.value.isBlank() && inferredCafe.cafeName.isNotBlank()) {
        _activeCafeName.value = inferredCafe.cafeName
      }
      firebaseSync?.setActiveCafeContext(normId, _activeCafeName.value)
    }

    // Dynamically keep active Waiters synced with approved registered waitstaff entities
    val existingWaiters = _waiters.value
    val waiterEntities = entities.filter {
      isWaiterRole(it.role) && it.approvalStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)
    }
    val syncedWaiters = waiterEntities.map { entity ->
      val prev = existingWaiters.find { w ->
        w.id == "w_${entity.id}" ||
          w.name.equals(entity.fullName, ignoreCase = true) ||
          (entity.phone.isNotBlank() && matchPhone(entity.phone, w.phone))
      }
      prev?.copy(
        name = entity.fullName,
        initial = entity.fullName.firstOrNull()?.toString() ?: "W",
        pin = entity.pin,
        phone = entity.phone
      ) ?: WaiterProfile(
        id = "w_${entity.id}",
        name = entity.fullName,
        initial = entity.fullName.firstOrNull()?.toString() ?: "W",
        section = "ውስጥ",
        pin = entity.pin,
        phone = entity.phone,
        ordersServedToday = 0,
        revenueGenerated = 0.0,
        isStarOfTheDay = false,
        isRecognized = false
      )
    }
    _waiters.value = syncedWaiters

    // Dynamically keep active Cashiers synced with approved registered cashier entities
    val syncedCashiers = entities.filter {
      isCashierRole(it.role) && it.approvalStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)
    }.map { entity ->
      CashierProfile(
        id = "c_${entity.id}",
        name = entity.fullName,
        role = entity.role
      )
    }
    _cashiers.value = syncedCashiers
    val currentSelected = _selectedCashier.value
    if (currentSelected == null || syncedCashiers.none { it.id == currentSelected.id }) {
      _selectedCashier.value = syncedCashiers.firstOrNull()
    }
  }

  suspend fun authenticateUser(identifier: String, pin: String): Result<UserProfile> {
    val cleanId = identifier.trim()
    val cleanPin = pin.trim()
    val isPhoneId = isLikelyPhoneNumber(cleanId)
    val isEmailId = isValidEmailAddress(cleanId)
    if (cleanId.isBlank() || (!isPhoneId && !isEmailId)) {
      return Result.failure(
        IllegalArgumentException("እባክዎ የተመዘገበ ስልክ ቁጥር ወይም ኢሜይል ያስገቡ (Valid registered Phone number or Email is required)")
      )
    }
    if (cleanPin.isBlank()) {
      return Result.failure(IllegalArgumentException("Password / PIN is required"))
    }

    val allUsers = getCurrentEntities()

    // Strict registered-accounts-only lookup by registered Phone Number OR Email
    val matchedDbUser = allUsers.find { u ->
      if (isPhoneId) {
        u.phone.isNotBlank() && matchPhone(cleanId, u.phone)
      } else {
        u.email.equals(cleanId, ignoreCase = true)
      }
    } ?: return Result.failure(
      IllegalArgumentException("ያልተመዘገበ ተጠቃሚ! የተመዘገቡ ሰራተኞች እና ስራ አስኪያጅ ብቻ መግባት ይችላሉ። (Access denied: Unregistered account. Please register first.)")
    )

    if (matchedDbUser.pin != cleanPin) {
      return Result.failure(IllegalArgumentException("Incorrect Password / PIN for this account"))
    }

    // Check Firestore approval status upon login if Firebase is connected/authenticated,
    // while honoring any unsynced local Manager approval decision on this device
    val remoteStatus = firebaseSync?.fetchApprovalStatusFromFirestore(
      accountId = matchedDbUser.id,
      staffUid = matchedDbUser.staffUid
    )
    val localPendingOverride = getPendingApprovalOverride(matchedDbUser.id, matchedDbUser.email)
    val effectiveStatus = localPendingOverride ?: remoteStatus ?: matchedDbUser.approvalStatus
    if (effectiveStatus != matchedDbUser.approvalStatus) {
      if (userDao != null) {
        userDao?.updateApprovalStatus(matchedDbUser.id, effectiveStatus)
        refreshUsersList()
      } else {
        syncAccountStateFromEntities(
          allUsers.map { if (it.id == matchedDbUser.id) it.copy(approvalStatus = effectiveStatus) else it }
        )
      }
    }

    // Block login & trigger sign-out if not marked as 'approved'
    if (!effectiveStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)) {
      return Result.failure(PendingApprovalException(MSG_WAITING_FOR_ADMIN_APPROVAL))
    }

    if (matchedDbUser.cafeId.isNotBlank()) {
      switchActiveCafeIfNeeded(matchedDbUser.cafeId, matchedDbUser.cafeName)
    }
    userDao?.updateLastLogin(matchedDbUser.id, System.currentTimeMillis())
    refreshUsersList()
    val profile = UserProfile(
      fullName = matchedDbUser.fullName,
      email = matchedDbUser.email,
      phone = matchedDbUser.phone,
      role = matchedDbUser.role,
      isLoggedIn = true,
      approvalStatus = effectiveStatus,
      cafeId = matchedDbUser.cafeId,
      cafeName = matchedDbUser.cafeName
    )
    if (isWaiterRole(matchedDbUser.role)) {
      val existingWaiter = _waiters.value.find {
        it.id == "w_${matchedDbUser.id}" ||
          it.name.equals(matchedDbUser.fullName, ignoreCase = true)
      }
      val waiterProfile = existingWaiter?.copy(pin = matchedDbUser.pin, phone = matchedDbUser.phone) ?: WaiterProfile(
        id = "w_${matchedDbUser.id}",
        name = matchedDbUser.fullName,
        initial = matchedDbUser.fullName.firstOrNull()?.toString() ?: "W",
        section = "ውስጥ",
        pin = matchedDbUser.pin,
        phone = matchedDbUser.phone,
        ordersServedToday = 0,
        revenueGenerated = 0.0,
        isStarOfTheDay = false,
        isRecognized = false
      )
      addOrUpdateWaiter(waiterProfile)
    }
    return Result.success(profile)
  }

  suspend fun registerUser(
    fullName: String,
    email: String,
    role: String,
    pin: String,
    phone: String = "",
    waiterSection: String = "ውስጥ",
    cafeId: String = "",
    cafeName: String = "",
    createNewCafe: Boolean = false,
    defaultApprovalStatus: String? = null
  ): Result<UserProfile> {
    val cleanName = fullName.trim()
    val cleanEmail = email.trim()
    val cleanPin = pin.trim()
    val cleanRole = role.trim().ifBlank { "Waitstaff / አስተናጋጅ" }
    val cleanPhone = phone.trim()

    if (cleanName.isBlank()) {
      return Result.failure(IllegalArgumentException("Full name is required"))
    }
    if (!isLikelyPhoneNumber(cleanPhone)) {
      return Result.failure(
        IllegalArgumentException("እባክዎ ትክክለኛ ስልክ ቁጥር ያስገቡ (Valid phone number is required for registration)")
      )
    }
    if (cleanEmail.isBlank() || isLikelyPhoneNumber(cleanEmail) || !isValidEmailAddress(cleanEmail)) {
      return Result.failure(
        IllegalArgumentException("እባክዎ ትክክለኛ ኢሜይል ያስገቡ (Valid Email address is required alongside phone number)")
      )
    }
    if (cleanPin.length < 4) {
      return Result.failure(
        IllegalArgumentException("የይለፍ ቃል ቢያንስ 4 ቁምፊ መሆን አለበት (Password / PIN must be at least 4 characters)")
      )
    }

    val isManager = isManagerRole(cleanRole)
    val requestedCafeId = normalizeCafeCode(cafeId).ifBlank {
      if (createNewCafe) "" else _activeCafeId.value
    }
    val effectiveCafeId = if (createNewCafe) {
      requestedCafeId.ifBlank { generateCafeCode() }
    } else {
      requestedCafeId.ifBlank { if (isManager) generateCafeCode() else "" }
    }
    val cleanCafeName = cafeName.trim().ifBlank {
      if (!createNewCafe) _activeCafeName.value else ""
    }

    if (createNewCafe && effectiveCafeId.isNotBlank()) {
      switchActiveCafeIfNeeded(effectiveCafeId, cleanCafeName)
    }

    val currentEntities = getCurrentEntities()

    // Enforce Single Manager Rule per cafe workspace
    if (isManager && currentEntities.any {
        isManagerRole(it.role) &&
          (effectiveCafeId.isBlank() || it.cafeId.isBlank() || it.cafeId.equals(effectiveCafeId, ignoreCase = true))
      }
    ) {
      return Result.failure(
        IllegalStateException("አንድ ስራ አስኪያጅ ብቻ መመዝገብ ይችላል። (Only one Manager is allowed per cafe.)")
      )
    }

    val existingByEmail = currentEntities.any { it.email.equals(cleanEmail, ignoreCase = true) }
    val existingByPhone = currentEntities.any { it.phone.isNotBlank() && matchPhone(cleanPhone, it.phone) }
    if (existingByEmail || existingByPhone) {
      return Result.failure(IllegalArgumentException("An account with this email or phone already exists. Please sign in."))
    }

    if (effectiveCafeId.isNotBlank()) {
      _activeCafeId.value = effectiveCafeId
      if (cleanCafeName.isNotBlank()) {
        _activeCafeName.value = cleanCafeName
      }
      firebaseSync?.setActiveCafeContext(effectiveCafeId, _activeCafeName.value)
    }

    // Self-registered staff default to 'pending'; Manager & Manager pre-added staff start 'approved'
    val effectiveApprovalStatus = defaultApprovalStatus
      ?: if (isManager) APPROVAL_STATUS_APPROVED else APPROVAL_STATUS_PENDING
    val authUid = firebaseSync?.currentFirebaseUid().orEmpty()
    val authEmail = firebaseSync?.currentFirebaseEmail()?.trim().orEmpty()
    val isSelfRegistration = authUid.isNotBlank() && (authEmail.isBlank() || authEmail.equals(cleanEmail, ignoreCase = true))
    val assignedStaffUid = if (isSelfRegistration) authUid else ""

    val newEntity = UserEntity(
      id = "user_${System.currentTimeMillis()}_${(100..999).random()}",
      fullName = cleanName,
      email = cleanEmail.lowercase(),
      role = cleanRole,
      pin = cleanPin,
      phone = cleanPhone,
      approvalStatus = effectiveApprovalStatus,
      staffUid = assignedStaffUid,
      cafeId = effectiveCafeId,
      cafeName = cleanCafeName
    )

    if (userDao != null) {
      userDao?.insertUser(newEntity)
      refreshUsersList()
    } else {
      syncAccountStateFromEntities(currentEntities + newEntity)
    }

    val syncRes = firebaseSync?.syncRegisteredUserToFirestore(
      accountId = newEntity.id,
      fullName = newEntity.fullName,
      email = newEntity.email,
      phone = newEntity.phone,
      role = newEntity.role,
      isManager = isManager,
      approvalStatus = effectiveApprovalStatus,
      staffUid = assignedStaffUid,
      cafeId = newEntity.cafeId,
      cafeName = newEntity.cafeName
    )
    if (isManager && syncRes != null && syncRes.isFailure) {
      cloudManagerLockKnown = true
      if (userDao != null) {
        userDao?.deleteUser(newEntity.id)
        refreshUsersList()
      } else {
        syncAccountStateFromEntities(currentEntities)
      }
      _hasRegisteredManager.value = true
      return Result.failure(
        syncRes.exceptionOrNull()
          ?: IllegalStateException("አንድ ስራ አስኪያጅ ብቻ መመዝገብ ይችላል። (Could not create cafe Manager workspace.)")
      )
    }

    if (isWaiterRole(newEntity.role) && effectiveApprovalStatus == APPROVAL_STATUS_APPROVED) {
      val newWaiter = WaiterProfile(
        id = "w_${newEntity.id}",
        name = cleanName,
        initial = cleanName.firstOrNull()?.toString() ?: "W",
        section = waiterSection,
        pin = cleanPin,
        phone = cleanPhone,
        ordersServedToday = 0,
        revenueGenerated = 0.0,
        isStarOfTheDay = false,
        isRecognized = false
      )
      addOrUpdateWaiter(newWaiter)
    }

    val profile = UserProfile(
      fullName = newEntity.fullName,
      email = newEntity.email,
      phone = newEntity.phone,
      role = newEntity.role,
      isLoggedIn = effectiveApprovalStatus == APPROVAL_STATUS_APPROVED,
      approvalStatus = effectiveApprovalStatus,
      cafeId = newEntity.cafeId,
      cafeName = newEntity.cafeName
    )
    return Result.success(profile)
  }

  suspend fun setUserApprovalStatus(userId: String, status: String): Result<Unit> {
    val safeStatus = if (status.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)) {
      APPROVAL_STATUS_APPROVED
    } else {
      APPROVAL_STATUS_PENDING
    }

    val currentEntities = getCurrentEntities()
    val target = currentEntities.find { it.id == userId }
      ?: return Result.failure(IllegalArgumentException("User account not found"))

    if (isManagerRole(target.role) && safeStatus != APPROVAL_STATUS_APPROVED) {
      return Result.failure(IllegalStateException("The sole Manager account cannot be set to pending"))
    }

    // Persist locally first so Manager approval always works even when logged in via Phone/Email + Password or offline
    savePendingApprovalSync(
      userId = target.id,
      email = target.email,
      staffUid = target.staffUid,
      status = safeStatus
    )
    if (userDao != null) {
      userDao?.updateApprovalStatus(userId, safeStatus)
      refreshUsersList()
    } else {
      syncAccountStateFromEntities(
        currentEntities.map { if (it.id == userId) it.copy(approvalStatus = safeStatus) else it }
      )
    }

    val sync = firebaseSync
    if (sync != null && sync.currentFirebaseUid() != null) {
      ensureApprovedManagerProfileSynced(sync)
      val remoteRes = sync.updateApprovalStatusInFirestore(
        accountId = target.id,
        staffUid = target.staffUid,
        approvalStatus = safeStatus
      )
      if (remoteRes.isSuccess) {
        clearPendingApprovalSync(target.id, target.email)
        flushPendingApprovalSyncs()
      }
    }
    return Result.success(Unit)
  }

  private fun isValidEmailAddress(input: String): Boolean {
    val clean = input.trim()
    val atIndex = clean.indexOf('@')
    if (atIndex <= 0) return false
    val domain = clean.substring(atIndex + 1)
    return domain.contains('.') && !domain.startsWith('.') && !domain.endsWith('.') && !clean.contains(' ')
  }

  suspend fun resetRegisteredUserPassword(userId: String, newPassword: String): Result<Unit> {
    val cleanPassword = newPassword.trim()
    if (cleanPassword.length < 4) {
      return Result.failure(IllegalArgumentException("Password / PIN must be at least 4 characters (ቢያንስ 4 ቁምፊዎች መሆን አለበት)"))
    }

    val currentEntities = getCurrentEntities()
    val target = currentEntities.find { it.id == userId }
      ?: return Result.failure(IllegalArgumentException("User account not found"))

    val updated = target.copy(pin = cleanPassword)
    if (userDao != null) {
      userDao?.updateUser(updated)
      refreshUsersList()
    } else {
      syncAccountStateFromEntities(currentEntities.map { if (it.id == userId) updated else it })
    }

    // Clear any pending forgotten-password request for this account
    _passwordResetRequests.update { it - userId }

    // Sync waiter PIN if this user is a waiter
    val matchingWaiter = _waiters.value.find { w ->
      w.id == "w_${target.id}" ||
      w.name.equals(target.fullName, ignoreCase = true) ||
      (target.phone.isNotBlank() && matchPhone(target.phone, w.phone))
    }
    if (matchingWaiter != null) {
      updateWaiterPin(matchingWaiter.id, cleanPassword)
    }

    return Result.success(Unit)
  }

  suspend fun updateRegisteredUserWork(
    userId: String,
    newFullName: String,
    newPhone: String,
    newRole: String,
    waiterSection: String = "ውስጥ"
  ): Result<Unit> {
    val cleanName = newFullName.trim()
    val cleanPhone = newPhone.trim()
    val cleanRole = newRole.trim()
    if (cleanName.isBlank()) {
      return Result.failure(IllegalArgumentException("Full name cannot be empty"))
    }
    if (cleanRole.isBlank()) {
      return Result.failure(IllegalArgumentException("Work role cannot be empty"))
    }

    val currentEntities = getCurrentEntities()
    val target = currentEntities.find { it.id == userId }
      ?: return Result.failure(IllegalArgumentException("User account not found"))

    // Enforce Single Manager Rule across role assignments
    if (isManagerRole(cleanRole) && currentEntities.any { it.id != userId && isManagerRole(it.role) }) {
      return Result.failure(
        IllegalStateException("አንድ ስራ አስኪያጅ ብቻ ይፈቀዳል። (Only one Manager account is allowed.)")
      )
    }

    val updated = target.copy(
      fullName = cleanName,
      phone = cleanPhone,
      role = cleanRole
    )

    if (userDao != null) {
      userDao?.updateUser(updated)
      refreshUsersList()
    } else {
      syncAccountStateFromEntities(currentEntities.map { if (it.id == userId) updated else it })
    }

    firebaseSync?.syncRegisteredUserToFirestore(
      accountId = updated.id,
      fullName = updated.fullName,
      email = updated.email,
      phone = updated.phone,
      role = updated.role,
      isManager = isManagerRole(updated.role),
      approvalStatus = updated.approvalStatus,
      staffUid = updated.staffUid,
      cafeId = updated.cafeId,
      cafeName = updated.cafeName
    )

    // Sync Waiters list according to updated work role (only if approved)
    val matchingWaiter = _waiters.value.find { w ->
      w.id == "w_${target.id}" ||
      w.name.equals(target.fullName, ignoreCase = true) ||
      (target.phone.isNotBlank() && matchPhone(target.phone, w.phone))
    }
    if (isWaiterRole(cleanRole) && updated.approvalStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)) {
      val updatedWaiter = (matchingWaiter ?: WaiterProfile(
        id = "w_${updated.id}",
        name = cleanName,
        initial = cleanName.firstOrNull()?.toString() ?: "W",
        section = waiterSection,
        pin = updated.pin,
        phone = cleanPhone
      )).copy(
        name = cleanName,
        initial = cleanName.firstOrNull()?.toString() ?: "W",
        section = waiterSection,
        phone = cleanPhone,
        pin = updated.pin
      )
      addOrUpdateWaiter(updatedWaiter)
    } else if (matchingWaiter != null) {
      _waiters.update { list -> list.filterNot { it.id == matchingWaiter.id } }
    }

    return Result.success(Unit)
  }

  suspend fun deleteRegisteredUser(userId: String): Result<Unit> {
    val currentEntities = getCurrentEntities()
    val target = currentEntities.find { it.id == userId }
      ?: return Result.failure(IllegalArgumentException("User account not found"))

    if (userDao != null) {
      userDao?.deleteUser(userId)
      refreshUsersList()
    } else {
      syncAccountStateFromEntities(currentEntities.filterNot { it.id == userId })
    }

    firebaseSync?.deleteStaffAccountFromFirestore(
      accountId = userId,
      staffUid = target.staffUid,
      cafeIdToDelete = if (isManagerRole(target.role)) target.cafeId else ""
    )

    _passwordResetRequests.update { it - userId }
    _waiters.update { list ->
      list.filterNot { w ->
        w.id == "w_${target.id}" ||
        w.name.equals(target.fullName, ignoreCase = true) ||
        (target.phone.isNotBlank() && matchPhone(target.phone, w.phone))
      }
    }
    return Result.success(Unit)
  }

  suspend fun requestPasswordReset(identifier: String): Result<String> {
    val cleanId = identifier.trim()
    if (cleanId.isBlank()) {
      return Result.failure(IllegalArgumentException("Please enter your Phone, Name or Email"))
    }
    val isPhone = isLikelyPhoneNumber(cleanId)
    val currentEntities = getCurrentEntities()
    val matched = currentEntities.find { u ->
      (isPhone && matchPhone(cleanId, u.phone)) ||
      u.email.equals(cleanId, ignoreCase = true) ||
      u.fullName.equals(cleanId, ignoreCase = true) ||
      u.fullName.contains(cleanId, ignoreCase = true)
    }
    if (matched == null) {
      return Result.failure(IllegalArgumentException("No registered account found for '$cleanId'"))
    }
    _passwordResetRequests.update { it + matched.id }
    return Result.success(matched.fullName)
  }

  suspend fun refreshUsersList() {
    userDao?.let { dao ->
      val entities = dao.getAllUsers()
      syncAccountStateFromEntities(entities)
    }
  }

  fun saveUserSession(context: Context, profile: UserProfile) {
    if (!profile.approvalStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)) {
      clearUserSession(context)
      return
    }
    val effectiveCafeId = normalizeCafeCode(profile.cafeId.ifBlank { _activeCafeId.value })
    val effectiveCafeName = profile.cafeName.ifBlank { _activeCafeName.value }
    if (effectiveCafeId.isNotBlank()) {
      _activeCafeId.value = effectiveCafeId
      if (effectiveCafeName.isNotBlank()) {
        _activeCafeName.value = effectiveCafeName
      }
      firebaseSync?.setActiveCafeContext(effectiveCafeId, _activeCafeName.value)
    }
    val prefs = context.getSharedPreferences("gahwa_auth_session", Context.MODE_PRIVATE)
    prefs.edit()
      .putString("user_name", profile.fullName)
      .putString("user_email", profile.email)
      .putString("user_phone", profile.phone)
      .putString("user_role", profile.role)
      .putString("cafe_id", effectiveCafeId)
      .putString("cafe_name", effectiveCafeName)
      .putBoolean("is_logged_in", profile.isLoggedIn)
      .apply()
    if (profile.isLoggedIn) {
      CafeNotificationScheduler.schedulePeriodicChecks(context)
    }
  }

  fun getSavedUserSession(context: Context): UserProfile? {
    val prefs = context.getSharedPreferences("gahwa_auth_session", Context.MODE_PRIVATE)
    val isLoggedIn = prefs.getBoolean("is_logged_in", false)
    if (!isLoggedIn) return null
    val email = prefs.getString("user_email", null) ?: return null
    val phone = prefs.getString("user_phone", "") ?: ""
    val name = prefs.getString("user_name", "Staff Member") ?: "Staff Member"
    val role = prefs.getString("user_role", "Waitstaff / አስተናጋጅ") ?: "Waitstaff / አስተናጋጅ"
    val cafeId = prefs.getString("cafe_id", "") ?: ""
    val cafeName = prefs.getString("cafe_name", "") ?: ""
    return UserProfile(
      fullName = name,
      email = email,
      phone = phone,
      role = role,
      isLoggedIn = true,
      cafeId = cafeId,
      cafeName = cafeName
    )
  }

  suspend fun verifySavedSession(email: String): UserProfile? {
    val cleanEmail = email.trim()
    if (cleanEmail.isBlank() || isLikelyPhoneNumber(cleanEmail)) return null
    val currentEntities = getCurrentEntities()
    if (_registeredAccounts.value.isEmpty() && currentEntities.isNotEmpty()) {
      syncAccountStateFromEntities(currentEntities)
    }
    val matched = currentEntities.find { it.email.equals(cleanEmail, ignoreCase = true) } ?: return null
    val remoteStatus = firebaseSync?.fetchApprovalStatusFromFirestore(
      accountId = matched.id,
      staffUid = matched.staffUid
    )
    val localPendingOverride = getPendingApprovalOverride(matched.id, matched.email)
    val effectiveStatus = localPendingOverride ?: remoteStatus ?: matched.approvalStatus
    if (effectiveStatus != matched.approvalStatus) {
      if (userDao != null) {
        userDao?.updateApprovalStatus(matched.id, effectiveStatus)
        refreshUsersList()
      } else {
        syncAccountStateFromEntities(
          currentEntities.map { if (it.id == matched.id) it.copy(approvalStatus = effectiveStatus) else it }
        )
      }
    }
    if (!effectiveStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)) {
      return null
    }
    if (matched.cafeId.isNotBlank()) {
      switchActiveCafeIfNeeded(matched.cafeId, matched.cafeName)
    }
    return UserProfile(
      fullName = matched.fullName,
      email = matched.email,
      phone = matched.phone,
      role = matched.role,
      isLoggedIn = true,
      approvalStatus = effectiveStatus,
      cafeId = matched.cafeId,
      cafeName = matched.cafeName
    )
  }

  fun clearUserSession(context: Context) {
    val prefs = context.getSharedPreferences("gahwa_auth_session", Context.MODE_PRIVATE)
    prefs.edit().clear().apply()
    CafeNotificationScheduler.cancelChecks(context)
    CafeNotificationHelper.clearDeduplicationState(context)
  }

  fun persistTableState(table: CafeTable) {
    tableDao?.let { dao ->
      repoScope.launch {
        dao.insertTable(
          CafeTableEntity(
            id = table.id,
            number = table.number,
            room = table.room,
            isOccupied = table.isOccupied,
            cleanliness = table.cleanliness.name,
            assignedWaiter = table.assignedWaiter,
            activeOrderId = table.activeOrderId
          )
        )
      }
    }
  }
}

