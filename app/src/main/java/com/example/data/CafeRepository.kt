package com.example.data

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.CafeDatabase
import com.example.data.local.InventoryDao
import com.example.data.local.InventoryEntity
import com.example.data.local.OrderDao
import com.example.data.local.OrderEntity
import com.example.data.local.RecipeDao
import com.example.data.local.RecipeEntity
import com.example.data.sync.NetworkConnectivityMonitor
import com.example.data.wifi.WifiSyncRole
import com.example.data.wifi.WifiSyncService
import com.example.data.wifi.WifiSyncState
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
import com.example.model.TableCleanliness
import com.example.model.WaiterProfile
import com.example.model.WaiterShiftReconciliation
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

class CafeRepository(
  private val firebaseSync: FirebaseSyncService = FirebaseSyncService(),
  private val wifiSync: WifiSyncService = WifiSyncService()
) {

  private var cafeDatabase: CafeDatabase? = null
  private var orderDao: OrderDao? = null
  private var inventoryDao: InventoryDao? = null
  private var recipeDao: RecipeDao? = null
  private val repoScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
  private var networkMonitor: NetworkConnectivityMonitor? = null

  private val _inventory = MutableStateFlow<List<InventoryItem>>(emptyList())
  val inventory: StateFlow<List<InventoryItem>> = _inventory.asStateFlow()

  private val _recipes = MutableStateFlow<List<RecipeItem>>(emptyList())
  val recipes: StateFlow<List<RecipeItem>> = _recipes.asStateFlow()

  private val _realtimeLowStockAlerts = MutableSharedFlow<LowStockAlert>(replay = 5, extraBufferCapacity = 30)
  val realtimeLowStockAlerts: SharedFlow<LowStockAlert> = _realtimeLowStockAlerts.asSharedFlow()

  private val _activeLowStockAlerts = MutableStateFlow<List<LowStockAlert>>(emptyList())
  val activeLowStockAlerts: StateFlow<List<LowStockAlert>> = _activeLowStockAlerts.asStateFlow()

  private val _pendingSyncCount = MutableStateFlow(0)
  val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

  private val _isSyncingPendingOrders = MutableStateFlow(false)
  val isSyncingPendingOrders: StateFlow<Boolean> = _isSyncingPendingOrders.asStateFlow()

  fun initDatabase(context: Context) {
    val db = CafeDatabase.getDatabase(context)
    cafeDatabase = db
    val dao = db.orderDao()
    orderDao = dao
    val invDao = db.inventoryDao()
    inventoryDao = invDao
    val recDao = db.recipeDao()
    recipeDao = recDao

    // Listen to real-time remote socket low stock alarms
    wifiSync.onRemoteLowStockAlert = { alert ->
      _realtimeLowStockAlerts.tryEmit(alert)
      _activeLowStockAlerts.update { list ->
        listOf(alert) + list.filterNot { it.itemName == alert.itemName }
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
        // Commercial production mode: starts clean with zero sample orders
        _orders.value = emptyList()
      }

      // Collect pending sync count
      val pending = dao.getPendingSyncOrders()
      _pendingSyncCount.value = pending.size
    }

    // Seed & Observe Inventory and Recipe tables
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
          InventoryEntity("Cake Slices (ኬክ ተቆራጭ)", current_stock = 6.0, unit_cost = 30.0, low_stock_threshold = 10.0, unit = "pcs"), // Low stock triggered!
          InventoryEntity("Fish Fillet (የተመረጠ አሳ)", current_stock = 22.0, unit_cost = 280.0, low_stock_threshold = 5.0, unit = "kg"),
          InventoryEntity("Fresh Avocado (አቮካዶ)", current_stock = 28.0, unit_cost = 70.0, low_stock_threshold = 6.0, unit = "kg"),
          InventoryEntity("Fresh Mango (ማንጎ)", current_stock = 24.0, unit_cost = 80.0, low_stock_threshold = 5.0, unit = "kg"),
          InventoryEntity("Bottled Water 1L (ውሃ 1ሊ)", current_stock = 50.0, unit_cost = 25.0, low_stock_threshold = 12.0, unit = "pcs"),
          InventoryEntity("Soft Drinks (የታሸገ ለስላሳ)", current_stock = 5.0, unit_cost = 32.0, low_stock_threshold = 10.0, unit = "pcs"), // Low stock triggered!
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
    }

    // Observe Inventory changes reactively
    repoScope.launch {
      invDao.getAllInventoryFlow().collect { invEntities ->
        val domainList = invEntities.map { it.toDomain() }
        _inventory.value = domainList
        // Update active low-stock alerts
        val lowStockAlerts = domainList.filter { it.isLowStock || it.isOutOfStock }.map {
          LowStockAlert(
            itemName = it.itemName,
            currentStock = it.currentStock,
            threshold = it.lowStockThreshold,
            unit = it.unit
          )
        }
        _activeLowStockAlerts.update { current ->
          val currentIds = current.associateBy { it.itemName }
          lowStockAlerts.map { newAlert ->
            currentIds[newAlert.itemName] ?: newAlert
          }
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

  val syncStatus: StateFlow<CloudSyncStatus> = firebaseSync.syncStatus
  val syncMessage: StateFlow<String> = firebaseSync.syncMessage
  val lastSyncedTime: StateFlow<Long?> = firebaseSync.lastSyncedTime

  val wifiSyncState: StateFlow<WifiSyncState> = wifiSync.syncState

  init {
    wifiSync.getOrdersProvider = { _orders.value }
    wifiSync.getTablesProvider = { _tables.value }
    wifiSync.getWaitersProvider = { _waiters.value }
    wifiSync.getMenuProvider = { _menuItems.value }

    wifiSync.onRemoteOrderReceived = { order ->
      _orders.update { current ->
        if (current.none { it.id == order.id }) {
          listOf(order) + current
        } else {
          current.map { if (it.id == order.id) order else it }
        }
      }
      orderDao?.let { dao ->
        repoScope.launch {
          dao.insertOrder(OrderEntity.fromDomainModel(order))
        }
      }
      _tables.update { tableList ->
        tableList.map { table ->
          if (table.number == order.tableNumber && table.room == order.tableLocation) {
            table.copy(
              isOccupied = order.status != OrderStatus.SERVED,
              assignedWaiter = order.waiterName,
              activeOrderId = if (order.status != OrderStatus.SERVED) order.id else null
            )
          } else {
            table
          }
        }
      }
    }

    wifiSync.onRemoteOrderStatusUpdated = { orderId, newStatus ->
      updateOrderStatusInternal(orderId, newStatus, syncWifi = false)
    }

    wifiSync.onRemoteTableUpdated = { table ->
      _tables.update { list ->
        list.map { if (it.number == table.number && it.room == table.room) table else it }
      }
    }

    wifiSync.onRemoteFullSyncReceived = { orders, tables, remoteWaiters, menu ->
      if (orders.isNotEmpty()) {
        orderDao?.let { dao ->
          repoScope.launch {
            dao.insertOrders(orders.map { OrderEntity.fromDomainModel(it) })
          }
        }
        _orders.update { current ->
          val currentIds = current.associateBy { it.id }
          val merged = orders.map { remote ->
            currentIds[remote.id]?.let { local ->
              if (local.status == OrderStatus.SERVED) local else remote
            } ?: remote
          }
          val remoteIds = orders.map { it.id }.toSet()
          val unsyncedLocal = current.filter { it.id !in remoteIds }
          (unsyncedLocal + merged).distinctBy { it.id }.sortedByDescending { it.orderNumber }
        }
      }
      if (tables.isNotEmpty()) {
        _tables.value = tables
      }
      if (remoteWaiters.isNotEmpty()) {
        _waiters.update { currentList ->
          currentList.map { local ->
            val remote = remoteWaiters.find { it.id == local.id || it.name == local.name }
            if (remote != null) {
              local.copy(
                ordersServedToday = maxOf(local.ordersServedToday, remote.ordersServedToday),
                revenueGenerated = maxOf(local.revenueGenerated, remote.revenueGenerated),
                isStarOfTheDay = local.isStarOfTheDay || remote.isStarOfTheDay,
                isRecognized = local.isRecognized || remote.isRecognized
              )
            } else {
              local
            }
          }
        }
      }
      if (menu.isNotEmpty() && menu.size >= _menuItems.value.size) {
        _menuItems.value = menu
      }
    }
  }

  // 71 Menu Catalog items matching the official menu and prices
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
      MenuItem("m10", "Sprice (አስፐሪስ)", "ትኩስ መጠጦች", 40.0, "ትኩስ ሻይና ቡና ድብልቅ"),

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
      MenuItem("m22", "Chachabsa (ጨጨብሳ)", "ቁርስ እና ፈጣን ምግብ", 170.0, "ለስላሳ ጨጨብሳ በቅቤ"),
      MenuItem("m23", "Fatira (ፈጢራ)", "ቁርስ እና ፈጣን ምግብ", 150.0, "ትኩስ ፈጢራ"),
      MenuItem("m24", "Special Fatira (ፈጢራ ስፔሻል)", "ቁርስ እና ፈጣን ምግብ", 170.0, "በእንቁላልና ማር የቀረበ ልዩ ፈጢራ"),
      MenuItem("m25", "Enkulal Sandwich Special (እንቁላል ሳንድዊች ስፔሻል)", "ቁርስ እና ፈጣን ምግብ", 170.0, "በዳቦ የተዘጋጀ ልዩ የእንቁላል ሳንድዊች"),
      MenuItem("m26", "Cake (ኬክ ተቆራጭ)", "ቁርስ እና ፈጣን ምግብ", 70.0, "ጣፋጭ የተቆረጠ ኬክ", costPrice = 30.0, stockQuantity = 6, lowStockThreshold = 10),
      MenuItem("m27", "bred (ዳቦ)", "ቁርስ እና ፈጣን ምግብ", 20.0, "ትኩስ ዳቦ"),
      MenuItem("m28", "enjara (እንጀራ)", "ቁርስ እና ፈጣን ምግብ", 25.0, "ንፁህ የጤፍ እንጀራ"),
      MenuItem("m29", "Take away (ቴክ አዌ)", "ቁርስ እና ፈጣን ምግብ", 10.0, "የመያዣና የማሸጊያ ክፍያ"),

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
      MenuItem("m51", "Pasta Firfir (ፓስታ ፍርፍር)", "ባህላዊ እና ዋና ምግቦች", 190.0, "ፓስታና እንጀራ ፍርፍር በአንድ ላይ"),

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
      MenuItem("m61", "sprice (እስፐርስ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 150.0, "የተለያዩ ፍራፍሬዎች ድብልቅ ስፕሪስ ጁስ"),
      MenuItem("m62", "telba (ተልባ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 150.0, "የተፈጥሮ የተልባ መጠጥ"),
      MenuItem("m63", "Special Juice (ስፔሻል ጁስ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 170.0, "ልዩ የተመረጡ ፍራፍሬዎች ጁስ"),
      MenuItem("m64", "Special telba (ስፔሻል ተልባ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 170.0, "በልዩ መንገድ የተዘጋጀ ተልባ"),
      MenuItem("m65", "Pineapple (አናናስ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 170.0, "ትኩስ የአናናስ ጁስ"),
      MenuItem("m66", "Habhab (ሀብሀብ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 170.0, "ቀዝቃዛና ጣፋጭ የሀብሀብ ጁስ"),
      MenuItem("m67", "Fruit Punch (ፍሩት ፑንች)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 220.0, "የተለያዩ ትኩስ ፍራፍሬዎች ፑንች"),
      MenuItem("m68", "Water 1L (ውሃ 1ሊትር)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 50.0, "1 ሊትር የታሸገ ውሃ"),
      MenuItem("m69", "Water 0.5L (ውሃ 1/2ሊትር)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 40.0, "ግማሽ ሊትር የታሸገ ውሃ"),
      MenuItem("m70", "Water 0.25L (ውሃ 1/4ሊትር)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 30.0, "ሩብ ሊትር የታሸገ ውሃ"),
      MenuItem("m71", "Soft Drink (ለስላሳ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች", 60.0, "ቀዝቃዛ የታሸገ ለስላሳ መጠጥ", costPrice = 32.0, stockQuantity = 0, isAvailable = false)
    )
  )
  val menuItems: StateFlow<List<MenuItem>> = _menuItems.asStateFlow()

  // Live Orders queue - starts clean with no sample orders
  private val _orders = MutableStateFlow<List<CafeOrder>>(emptyList())
  val orders: StateFlow<List<CafeOrder>> = _orders.asStateFlow()

  // Waiters:
  // Zehara (ዛህራ) ውስጥ
  // Jamila (ጀሚላ) ውጪ
  // Yacin (ያሲን) ውጪ
  private val _waiters = MutableStateFlow(
    listOf(
      WaiterProfile(
        id = "w_zehara",
        name = "Zehara (ዛህራ)",
        initial = "ዛ",
        section = "ውስጥ",
        pin = "1111",
        ordersServedToday = 0,
        revenueGenerated = 0.0,
        isStarOfTheDay = false,
        isRecognized = false
      ),
      WaiterProfile(
        id = "w_jamila",
        name = "Jamila (ጀሚላ)",
        initial = "ጀ",
        section = "ውጪ",
        pin = "2222",
        ordersServedToday = 0,
        revenueGenerated = 0.0,
        isStarOfTheDay = false,
        isRecognized = false
      ),
      WaiterProfile(
        id = "w_yacin",
        name = "Yacin (ያሲን)",
        initial = "ያ",
        section = "ውጪ",
        pin = "3333",
        ordersServedToday = 0,
        revenueGenerated = 0.0,
        isStarOfTheDay = false,
        isRecognized = false
      )
    )
  )
  val waiters: StateFlow<List<WaiterProfile>> = _waiters.asStateFlow()

  // Cashiers
  private val _cashiers = MutableStateFlow(
    listOf(
      CashierProfile(id = "c_sara", name = "Sara (ሳራ - ዋና ካሼር)", role = "ዋና ካሼር (Head Cashier)"),
      CashierProfile(id = "c_helen", name = "Helen (ሄለን)", role = "ካሼር (Cashier)")
    )
  )
  val cashiers: StateFlow<List<CashierProfile>> = _cashiers.asStateFlow()

  private val _selectedCashier = MutableStateFlow<CashierProfile>(_cashiers.value.first())
  val selectedCashier: StateFlow<CashierProfile> = _selectedCashier.asStateFlow()

  fun setSelectedCashier(cashier: CashierProfile) {
    _selectedCashier.value = cashier
  }

  // Bank Deposits (Cash transferred to Bank)
  private val _bankDeposits = MutableStateFlow<List<BankDepositRecord>>(
    listOf(
      BankDepositRecord(
        id = "dep_init_1",
        timestamp = System.currentTimeMillis() - 14400_000,
        amount = 3200.0,
        bankName = "CBE (የኢትዮጵያ ንግድ ባንክ)",
        accountNumber = "100029384812",
        referenceNumber = "CBE-DEP-84192",
        cashierName = "Sara (ሳራ - ዋና ካሼር)",
        note = "የጠዋት ሽያጭ ጥሬ ገንዘብ ገቢ (Morning Cashier Shift Deposit)"
      )
    )
  )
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

  private var nextOrderNumber = 101

  val connectedProjectId: StateFlow<String?> = firebaseSync.connectedProjectId

  fun initFirebase(context: Context) {
    firebaseSync.initialize(context)
    if (firebaseSync.syncStatus.value == CloudSyncStatus.CONNECTED) {
      firebaseSync.observeRemoteOrders { remoteOrders ->
        val remoteMap = remoteOrders.associateBy { it.id }
        val merged = remoteOrders + _orders.value.filter { it.id !in remoteMap }
        _orders.value = merged.sortedByDescending { it.timestamp }
        orderDao?.let { dao ->
          repoScope.launch {
            dao.insertOrders(remoteOrders.map { OrderEntity.fromDomainModel(it, isSynced = true, syncPending = false) })
          }
        }
      }
      firebaseSync.observeRemoteTables { remoteTables ->
        val remoteMap = remoteTables.associateBy { it.id }
        _tables.update { currentList ->
          currentList.map { table ->
            remoteMap[table.id] ?: table
          }
        }
      }
      // Trigger sync of any pending cached orders created while offline
      syncPendingOrdersToCloud()
    }
  }

  fun connectFirebaseWithConfig(
    context: Context,
    projectId: String,
    apiKey: String,
    appId: String,
    onResult: (Boolean, String) -> Unit
  ) {
    firebaseSync.connectWithConfig(context, projectId, apiKey, appId) { success, msg ->
      if (success) {
        firebaseSync.observeRemoteOrders { remoteOrders ->
          val remoteMap = remoteOrders.associateBy { it.id }
          val merged = remoteOrders + _orders.value.filter { it.id !in remoteMap }
          _orders.value = merged.sortedByDescending { it.timestamp }
          orderDao?.let { dao ->
            repoScope.launch {
              dao.insertOrders(remoteOrders.map { OrderEntity.fromDomainModel(it, isSynced = true, syncPending = false) })
            }
          }
        }
        firebaseSync.observeRemoteTables { remoteTables ->
          val remoteMap = remoteTables.associateBy { it.id }
          _tables.update { currentList ->
            currentList.map { table ->
              remoteMap[table.id] ?: table
            }
          }
        }
        // Sync pending cached orders and existing active tables
        syncPendingOrdersToCloud()
        _tables.value.filter { it.isOccupied }.forEach { firebaseSync.syncTableToCloud(it) }
      }
      onResult(success, msg)
    }
  }

  fun syncPendingOrdersToCloud() {
    val dao = orderDao ?: return
    if (firebaseSync.syncStatus.value != CloudSyncStatus.CONNECTED) return
    if (_isSyncingPendingOrders.value) return

    repoScope.launch {
      _isSyncingPendingOrders.value = true
      try {
        val pendingEntities = dao.getPendingSyncOrders()
        android.util.Log.d("CafeRepository", "Syncing ${pendingEntities.size} pending cached orders to Firestore...")
        for (entity in pendingEntities) {
          val domainOrder = entity.toDomainModel()
          firebaseSync.syncOrderToCloud(domainOrder) { success, errorMsg ->
            if (success) {
              repoScope.launch {
                dao.updateSyncStatus(entity.id, isSynced = true, syncPending = false)
                // Update in-memory order flag
                _orders.update { list ->
                  list.map { if (it.id == entity.id) it.copy(isSyncedToCloud = true, syncPending = false) else it }
                }
                android.util.Log.d("CafeRepository", "Successfully synced cached order ${entity.id} to Firestore")
              }
            } else {
              android.util.Log.w("CafeRepository", "Failed to sync order ${entity.id}: $errorMsg")
            }
          }
        }
      } catch (e: Exception) {
        android.util.Log.w("CafeRepository", "Error syncing pending orders: ${e.message}")
      } finally {
        _isSyncingPendingOrders.value = false
      }
    }
  }

  fun syncAllToCloud() {
    syncPendingOrdersToCloud()
    _orders.value.forEach { order ->
      firebaseSync.syncOrderToCloud(order) { success, _ ->
        if (success) {
          orderDao?.let { dao ->
            repoScope.launch {
              dao.updateSyncStatus(order.id, isSynced = true, syncPending = false)
            }
          }
          _orders.update { list ->
            list.map { if (it.id == order.id) it.copy(isSyncedToCloud = true, syncPending = false) else it }
          }
        }
      }
    }
    _tables.value.filter { it.isOccupied }.forEach { firebaseSync.syncTableToCloud(it) }
  }

  fun updateOrderStatus(orderId: String, newStatus: OrderStatus) {
    updateOrderStatusInternal(orderId, newStatus, syncWifi = true)
  }

  private fun updateOrderStatusInternal(orderId: String, newStatus: OrderStatus, syncWifi: Boolean) {
    _orders.update { list ->
      list.map { order ->
        if (order.id == orderId) {
          val previousStatus = order.status
          val updated = order.copy(status = newStatus)
          orderDao?.let { dao ->
            repoScope.launch {
              dao.updateOrderStatus(orderId, newStatus.name)
              dao.updateSyncStatus(orderId, isSynced = false, syncPending = true)
            }
          }
          firebaseSync.updateOrderStatusInCloud(orderId, newStatus)
          firebaseSync.syncOrderToCloud(updated) { success, _ ->
            if (success) {
              orderDao?.let { dao ->
                repoScope.launch {
                  dao.updateSyncStatus(orderId, isSynced = true, syncPending = false)
                }
              }
              _orders.update { oList ->
                oList.map { if (it.id == orderId) it.copy(isSyncedToCloud = true, syncPending = false) else it }
              }
            }
          }
          if (syncWifi) {
            wifiSync.syncOrderStatus(orderId, newStatus)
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

  fun deleteOrder(orderId: String): CafeOrder? {
    var deletedOrder: CafeOrder? = null
    _orders.update { list ->
      val target = list.find { it.id == orderId }
      deletedOrder = target
      list.filterNot { it.id == orderId }
    }
    deletedOrder?.let { order ->
      // Restock items from deleted order
      _menuItems.update { list ->
        list.map { item ->
          val orderedItem = order.items.firstOrNull { it.menuItemId == item.id }
          if (orderedItem != null && item.trackStock) {
            val restored = item.stockQuantity + orderedItem.quantity
            item.copy(
              stockQuantity = restored,
              isAvailable = if (restored > 0) true else item.isAvailable
            )
          } else {
            item
          }
        }
      }
      orderDao?.let { dao ->
        repoScope.launch {
          dao.deleteOrderById(orderId)
        }
      }
      val remainingOnTable = _orders.value.any {
        it.tableNumber == order.tableNumber && it.tableLocation == order.tableLocation && it.status != OrderStatus.SERVED
      }
      if (!remainingOnTable && !order.isTakeaway) {
        clearTable(order.tableNumber, order.tableLocation)
      }
    }
    return deletedOrder
  }

  fun restoreOrder(order: CafeOrder) {
    _orders.update { list ->
      if (list.any { it.id == order.id }) list else (list + order).sortedByDescending { it.timestamp }
    }
    // Re-deduct stock for restored order
    _menuItems.update { list ->
      list.map { item ->
        val orderedItem = order.items.firstOrNull { it.menuItemId == item.id }
        if (orderedItem != null && item.trackStock) {
          val remaining = (item.stockQuantity - orderedItem.quantity).coerceAtLeast(0)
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
        dao.insertOrder(OrderEntity.fromDomainModel(order, isSynced = false, syncPending = true))
      }
    }
    if (!order.isTakeaway && order.status != OrderStatus.SERVED) {
      _tables.update { tableList ->
        tableList.map { table ->
          if (table.number == order.tableNumber && table.room == order.tableLocation) {
            val updatedTable = table.copy(
              isOccupied = true,
              assignedWaiter = order.waiterName,
              activeOrderId = order.id
            )
            firebaseSync.syncTableToCloud(updatedTable)
            updatedTable
          } else {
            table
          }
        }
      }
    }
  }

  suspend fun createOrderWithInventoryTransaction(
    tableNumber: Int,
    tableLocation: String,
    waiterName: String,
    items: List<OrderItem>,
    isTakeaway: Boolean = false,
    takeawayFee: Double? = null
  ): OrderPlacementResult {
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
      val transactionResult = db.withTransaction {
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

        // 2. Validate Inventory - BLOCK THE ORDER IF STOCK IS INSUFFICIENT
        for ((ingredientName, neededQty) in requiredIngredients) {
          val inv = invDao.getInventoryItem(ingredientName)
          if (inv != null && inv.current_stock < neededQty) {
            return@withTransaction OrderPlacementResult.InsufficientStock(
              itemName = ingredientName,
              required = neededQty,
              available = inv.current_stock,
              message = "ክምችት በቂ አይደለም: $ingredientName! የሚያስፈልገው: $neededQty ${inv.unit}፣ በክምችት ያለው: ${inv.current_stock} ${inv.unit}። እባክዎ መጀመሪያ ክምችት ይሙሉ!"
            )
          }
        }

        // 3. Deduct from Inventory.current_stock and calculate COGS
        var calculatedCogs = 0.0
        val triggeredAlerts = mutableListOf<LowStockAlert>()

        for ((ingredientName, neededQty) in requiredIngredients) {
          val inv = invDao.getInventoryItem(ingredientName)
          if (inv != null) {
            val cost = neededQty * inv.unit_cost
            calculatedCogs += cost
            val newStock = (inv.current_stock - neededQty).coerceAtLeast(0.0)
            // Deduction query in database
            invDao.updateStock(ingredientName, newStock)

            // INJECT THE REAL-TIME ALARM TRIGGER
            // Right after the deduction query, conditional check:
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
        _orders.update { listOf(order) + it }

        // Deduct direct menu item stock for catalog UI sync
        _menuItems.update { list ->
          list.map { menuItem ->
            val orderedItem = items.firstOrNull { it.menuItemId == menuItem.id }
            if (orderedItem != null && menuItem.trackStock) {
              val remaining = (menuItem.stockQuantity - orderedItem.quantity).coerceAtLeast(0)
              menuItem.copy(
                stockQuantity = remaining,
                isAvailable = if (remaining == 0) false else menuItem.isAvailable
              )
            } else {
              menuItem
            }
          }
        }

        // Update table occupancy
        _tables.update { tableList ->
          tableList.map { table ->
            if (table.number == tableNumber && table.room == tableLocation) {
              val updatedTable = table.copy(
                isOccupied = true,
                assignedWaiter = waiterName,
                activeOrderId = order.id
              )
              firebaseSync.syncTableToCloud(updatedTable)
              updatedTable
            } else {
              table
            }
          }
        }

        // Real-Time Alarm Trigger: Notify Manager Dashboard & Broadcast via WiFi socket
        for (alert in transactionResult.lowStockAlerts) {
          _realtimeLowStockAlerts.tryEmit(alert)
          _activeLowStockAlerts.update { list ->
            listOf(alert) + list.filterNot { it.itemName == alert.itemName }
          }
          wifiSync.broadcastLowStockAlert(alert)
        }

        // Sync order to WiFi & Cloud
        wifiSync.syncOrder(order)
        firebaseSync.syncOrderToCloud(order) { success, _ ->
          if (success) {
            oDao?.let { dao ->
              repoScope.launch {
                dao.updateSyncStatus(order.id, isSynced = true, syncPending = false)
              }
            }
            _orders.update { list ->
              list.map { if (it.id == order.id) it.copy(isSyncedToCloud = true, syncPending = false) else it }
            }
          }
        }
      }

      return transactionResult
    } else {
      // In-memory atomic fallback
      val calculatedCogs = items.sumOf { it.totalCost }.takeIf { it > 0.0 } ?: (totalSalePrice * 0.45)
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
        totalSalePrice = totalSalePrice,
        cogs = calculatedCogs,
        netProfit = netProfit
      )
      _orders.update { listOf(order) + it }
      wifiSync.syncOrder(order)
      return OrderPlacementResult.Success(order, emptyList())
    }
  }

  fun createOrder(
    tableNumber: Int,
    tableLocation: String,
    waiterName: String,
    items: List<OrderItem>,
    isTakeaway: Boolean = false,
    takeawayFee: Double? = null
  ): CafeOrder {
    var createdOrder: CafeOrder? = null
    kotlinx.coroutines.runBlocking {
      val res = createOrderWithInventoryTransaction(
        tableNumber = tableNumber,
        tableLocation = tableLocation,
        waiterName = waiterName,
        items = items,
        isTakeaway = isTakeaway,
        takeawayFee = takeawayFee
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
    _activeLowStockAlerts.update { list -> list.filterNot { it.id == alertId } }
  }

  fun restockInventoryItem(name: String, addedAmount: Double) {
    repoScope.launch {
      val inv = inventoryDao?.getInventoryItem(name)
      if (inv != null) {
        val updated = inv.current_stock + addedAmount
        inventoryDao?.updateStock(name, updated)
        if (updated > inv.low_stock_threshold) {
          _activeLowStockAlerts.update { list -> list.filterNot { it.itemName == name } }
        }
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
    repoScope.launch {
      val trimmedNew = newName.trim()
      val trimmedOld = oldName.trim()
      if (trimmedNew.isNotBlank() && trimmedNew != trimmedOld) {
        // Name changed: remove old primary key entry, insert new, update recipe references
        inventoryDao?.delete(trimmedOld)
        inventoryDao?.insertOrUpdate(
          InventoryEntity(
            item_name = trimmedNew,
            current_stock = currentStock,
            unit_cost = unitCost,
            low_stock_threshold = threshold,
            unit = unit.trim()
          )
        )
        recipeDao?.updateIngredientName(trimmedOld, trimmedNew)
        _activeLowStockAlerts.update { list -> list.filterNot { it.itemName == trimmedOld } }
      } else {
        inventoryDao?.insertOrUpdate(
          InventoryEntity(
            item_name = trimmedOld,
            current_stock = currentStock,
            unit_cost = unitCost,
            low_stock_threshold = threshold,
            unit = unit.trim()
          )
        )
        if (currentStock > threshold) {
          _activeLowStockAlerts.update { list -> list.filterNot { it.itemName == trimmedOld } }
        }
      }
    }
  }

  fun addInventoryItem(name: String, currentStock: Double, unitCost: Double, threshold: Double, unit: String = "units") {
    repoScope.launch {
      inventoryDao?.insertOrUpdate(
        InventoryEntity(
          item_name = name,
          current_stock = currentStock,
          unit_cost = unitCost,
          low_stock_threshold = threshold,
          unit = unit
        )
      )
    }
  }

  fun deleteInventoryItem(name: String) {
    repoScope.launch {
      inventoryDao?.delete(name)
      _activeLowStockAlerts.update { list -> list.filterNot { it.itemName == name } }
    }
  }

  fun addOrUpdateRecipe(menuItemId: String, ingredientName: String, quantityNeeded: Double) {
    repoScope.launch {
      recipeDao?.insertRecipe(com.example.data.local.RecipeEntity(menuItemId, ingredientName, quantityNeeded))
      val allRecs = recipeDao?.getAllRecipes() ?: emptyList()
      _recipes.value = allRecs.map { it.toDomain() }
    }
  }

  fun removeRecipe(menuItemId: String, ingredientName: String) {
    repoScope.launch {
      recipeDao?.deleteRecipe(menuItemId, ingredientName)
      val allRecs = recipeDao?.getAllRecipes() ?: emptyList()
      _recipes.value = allRecs.map { it.toDomain() }
    }
  }

  fun clearTable(tableNumber: Int, room: String) {
    _tables.update { list ->
      list.map { table ->
        if (table.number == tableNumber && table.room == room) {
          val updated = table.copy(
            isOccupied = false,
            cleanliness = TableCleanliness.CLEAN,
            assignedWaiter = null,
            activeOrderId = null
          )
          firebaseSync.syncTableToCloud(updated)
          wifiSync.syncTable(updated)
          updated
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
          val updated = table.copy(
            isOccupied = false,
            cleanliness = TableCleanliness.NEEDS_CLEANING
          )
          firebaseSync.syncTableToCloud(updated)
          wifiSync.syncTable(updated)
          updated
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
    _orders.update { list ->
      list.map { order ->
        if (order.id == orderId) {
          val updated = order.copy(
            paymentMethod = method,
            amountTendered = amountTendered ?: order.amountTendered,
            changeGiven = changeGiven ?: order.changeGiven,
            transactionRef = transactionRef ?: order.transactionRef,
            bankTransferRef = if (method != PaymentMethod.CASH) (transactionRef ?: order.bankTransferRef) else order.bankTransferRef
          )
          orderDao?.let { dao ->
            repoScope.launch {
              dao.insertOrder(OrderEntity.fromDomainModel(updated, isSynced = false, syncPending = true))
            }
          }
          firebaseSync.syncOrderToCloud(updated) { success, _ ->
            if (success) {
              orderDao?.let { dao ->
                repoScope.launch {
                  dao.updateSyncStatus(updated.id, isSynced = true, syncPending = false)
                }
              }
              _orders.update { oList ->
                oList.map { if (it.id == updated.id) it.copy(isSyncedToCloud = true, syncPending = false) else it }
              }
            }
          }
          wifiSync.syncOrder(updated)
          updated
        } else {
          order
        }
      }
    }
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
            changeGiven = changeGiven ?: 0.0
          )
          if (!wasAlreadyVerified) {
            orderToCredit = updated
          }
          orderDao?.let { dao ->
            repoScope.launch {
              dao.insertOrder(OrderEntity.fromDomainModel(updated, isSynced = false, syncPending = true))
            }
          }
          firebaseSync.syncOrderToCloud(updated) { success, _ ->
            if (success) {
              orderDao?.let { dao ->
                repoScope.launch {
                  dao.updateSyncStatus(updated.id, isSynced = true, syncPending = false)
                }
              }
              _orders.update { oList ->
                oList.map { if (it.id == updated.id) it.copy(isSyncedToCloud = true, syncPending = false) else it }
              }
            }
          }
          wifiSync.syncOrder(updated)
          updated
        } else {
          order
        }
      }
    }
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
    _orders.update { list ->
      list.map { order ->
        if (order.id == orderId) {
          val wasAlreadyVerified = order.cashierVerified
          val updated = order.copy(
            cashierVerified = true,
            cashierVerifiedBy = cashierName,
            cashierVerifiedAt = now,
            cashierNote = note ?: order.cashierNote,
            status = if (order.status == OrderStatus.READY || order.status == OrderStatus.SERVED) order.status else OrderStatus.PREPARING
          )
          if (!wasAlreadyVerified) {
            orderToCredit = updated
          }
          orderDao?.let { dao ->
            repoScope.launch {
              dao.insertOrder(OrderEntity.fromDomainModel(updated, isSynced = false, syncPending = true))
            }
          }
          firebaseSync.syncOrderToCloud(updated) { success, _ ->
            if (success) {
              orderDao?.let { dao ->
                repoScope.launch {
                  dao.updateSyncStatus(updated.id, isSynced = true, syncPending = false)
                }
              }
              _orders.update { oList ->
                oList.map { if (it.id == updated.id) it.copy(isSyncedToCloud = true, syncPending = false) else it }
              }
            }
          }
          wifiSync.syncOrder(updated)
          updated
        } else {
          order
        }
      }
    }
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
    _orders.update { list ->
      list.map { ord ->
        if (ord.id == orderId) {
          val updated = ord.copy(
            paymentStatus = PaymentStatus.PAID,
            paidAt = now
          )
          orderDao?.let { dao ->
            repoScope.launch {
              dao.insertOrder(OrderEntity.fromDomainModel(updated, isSynced = false, syncPending = true))
            }
          }
          firebaseSync.syncOrderToCloud(updated) { success, _ ->
            if (success) {
              orderDao?.let { dao ->
                repoScope.launch {
                  dao.updateSyncStatus(updated.id, isSynced = true, syncPending = false)
                }
              }
              _orders.update { oList ->
                oList.map { if (it.id == updated.id) it.copy(isSyncedToCloud = true, syncPending = false) else it }
              }
            }
          }
          wifiSync.syncOrder(updated)
          updated
        } else {
          ord
        }
      }
    }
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
            cashierVerificationMethod = method
          )
          if (!wasAlreadyVerified) {
            orderToCredit = updated
          }
          orderDao?.let { dao ->
            repoScope.launch {
              dao.insertOrder(OrderEntity.fromDomainModel(updated, isSynced = false, syncPending = true))
            }
          }
          firebaseSync.syncOrderToCloud(updated) { success, _ ->
            if (success) {
              orderDao?.let { dao ->
                repoScope.launch {
                  dao.updateSyncStatus(updated.id, isSynced = true, syncPending = false)
                }
              }
              _orders.update { oList ->
                oList.map { if (it.id == updated.id) it.copy(isSyncedToCloud = true, syncPending = false) else it }
              }
            }
          }
          wifiSync.syncOrder(updated)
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
    orderToCredit?.let { ord ->
      incrementWaiterStats(ord.waiterName, ord.total)
    }
  }

  fun calculateShiftReconciliation(waiterName: String, customCountedCash: Double? = null): WaiterShiftReconciliation {
    val cleanName = waiterName.takeWhile { it != '(' }.trim()
    val waiterOrders = _orders.value.filter {
      it.waiterName.equals(waiterName, ignoreCase = true) ||
      it.waiterName.contains(cleanName, ignoreCase = true) ||
      waiterName.contains(it.waiterName, ignoreCase = true)
    }

    val paidOrders = waiterOrders.filter { it.paymentStatus == PaymentStatus.PAID }
    val unpaidOrders = waiterOrders.filter { it.paymentStatus != PaymentStatus.PAID }

    val cashOrders = paidOrders.filter { it.paymentMethod == PaymentMethod.CASH }
    val telebirrOrders = paidOrders.filter { it.paymentMethod == PaymentMethod.TELEBIRR }
    val cbeOrders = paidOrders.filter { it.paymentMethod == PaymentMethod.CBE_BIRR }

    val cashRev = cashOrders.sumOf { it.total }
    val telebirrRev = telebirrOrders.sumOf { it.total }
    val cbeRev = cbeOrders.sumOf { it.total }
    val totalRev = paidOrders.sumOf { it.total }
    val takeawayFees = paidOrders.filter { it.isTakeaway }.sumOf { it.takeawayFee }
    val unpaidRev = unpaidOrders.sumOf { it.total }

    val existing = _shiftReconciliations.value[waiterName]
    val counted = customCountedCash ?: existing?.countedCash ?: cashRev

    return WaiterShiftReconciliation(
      waiterId = waiterName,
      waiterName = waiterName,
      dateLabel = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date()),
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
      note = existing?.note ?: ""
    )
  }

  fun submitShiftReconciliation(reconciliation: WaiterShiftReconciliation) {
    val updated = reconciliation.copy(
      isSubmitted = true,
      submittedTimestamp = System.currentTimeMillis()
    )
    _shiftReconciliations.update { map ->
      map + (reconciliation.waiterName to updated)
    }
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

  fun toggleMenuItemAvailability(itemId: String) {
    _menuItems.update { list ->
      list.map { item ->
        if (item.id == itemId) item.copy(isAvailable = !item.isAvailable) else item
      }
    }
  }

  fun addMenuItem(
    name: String,
    category: String,
    price: Double,
    description: String,
    costPrice: Double = price * 0.45,
    stockQuantity: Int = 50,
    trackStock: Boolean = true,
    lowStockThreshold: Int = 10
  ) {
    val newItem = MenuItem(
      id = "m_${System.currentTimeMillis()}",
      name = name,
      category = category,
      price = price,
      description = description,
      isAvailable = if (trackStock) stockQuantity > 0 else true,
      costPrice = costPrice,
      stockQuantity = stockQuantity,
      trackStock = trackStock,
      lowStockThreshold = lowStockThreshold
    )
    _menuItems.update { it + newItem }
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
    _menuItems.update { list ->
      list.map { item ->
        if (item.id == itemId) {
          val newStock = stockQuantity ?: item.stockQuantity
          val newTrack = trackStock ?: item.trackStock
          item.copy(
            name = name,
            category = category,
            price = price,
            description = description,
            costPrice = costPrice ?: item.costPrice,
            stockQuantity = newStock,
            trackStock = newTrack,
            lowStockThreshold = lowStockThreshold ?: item.lowStockThreshold,
            isAvailable = if (newTrack && newStock <= 0) false else item.isAvailable
          )
        } else {
          item
        }
      }
    }
  }

  fun updateMenuItemStock(itemId: String, newStock: Int) {
    _menuItems.update { list ->
      list.map { item ->
        if (item.id == itemId) {
          val safe = newStock.coerceAtLeast(0)
          item.copy(
            stockQuantity = safe,
            isAvailable = if (item.trackStock && safe <= 0) false else (if (safe > 0) true else item.isAvailable)
          )
        } else item
      }
    }
  }

  fun restockMenuItem(itemId: String, addedAmount: Int) {
    _menuItems.update { list ->
      list.map { item ->
        if (item.id == itemId) {
          val updated = (item.stockQuantity + addedAmount).coerceAtLeast(0)
          item.copy(
            stockQuantity = updated,
            isAvailable = if (updated > 0) true else item.isAvailable
          )
        } else item
      }
    }
  }

  fun updateMenuItemCost(itemId: String, newCost: Double) {
    _menuItems.update { list ->
      list.map { item ->
        if (item.id == itemId) item.copy(costPrice = newCost.coerceAtLeast(0.0)) else item
      }
    }
  }

  fun updateMenuItemStockDetails(
    itemId: String,
    stockQuantity: Int,
    costPrice: Double,
    trackStock: Boolean,
    lowStockThreshold: Int
  ) {
    _menuItems.update { list ->
      list.map { item ->
        if (item.id == itemId) {
          val safeStock = stockQuantity.coerceAtLeast(0)
          item.copy(
            stockQuantity = safeStock,
            costPrice = costPrice.coerceAtLeast(0.0),
            trackStock = trackStock,
            lowStockThreshold = lowStockThreshold.coerceAtLeast(1),
            isAvailable = if (trackStock && safeStock <= 0) false else (if (safeStock > 0) true else item.isAvailable)
          )
        } else item
      }
    }
  }

  fun calculateProfitSummary(): ProfitSummary {
    val completedOrders = _orders.value.filter {
      it.cashierVerified || it.paymentStatus == PaymentStatus.PAID || it.status == OrderStatus.SERVED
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

    val currentItems = _menuItems.value
    val totalInventoryValue = currentItems.filter { it.trackStock }.sumOf { it.totalInventoryCostValue }
    val potentialRevenue = currentItems.filter { it.trackStock }.sumOf { it.potentialRevenue }
    val potentialProfit = currentItems.filter { it.trackStock }.sumOf { it.potentialProfit }
    val lowStockCount = currentItems.count { it.isLowStock }
    val outOfStockCount = currentItems.count { it.isOutOfStock }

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
      it.cashierVerified || it.paymentStatus == PaymentStatus.PAID || it.status == OrderStatus.SERVED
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
        it.status == OrderStatus.SERVED && (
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

  fun getZeharaSections(): List<HistoricalServedSection> = getWaiterServedSections("Zehara")
  fun getJamilaSections(): List<HistoricalServedSection> = getWaiterServedSections("Jamila")
  fun getYacinSections(): List<HistoricalServedSection> = getWaiterServedSections("Yacin")

  // Backward compatibility aliases
  fun getLaylaSections(): List<HistoricalServedSection> = getZeharaSections()
  fun getTariqSections(): List<HistoricalServedSection> = getJamilaSections()
  fun getAmeenSections(): List<HistoricalServedSection> = getYacinSections()
  fun getFatimaSections(): List<HistoricalServedSection> = emptyList()
  fun getZaydSections(): List<HistoricalServedSection> = emptyList()

  // WiFi Synchronization Controls
  fun initWifiSync(context: Context) {
    wifiSync.init(context)
  }

  fun startWifiHost(context: Context) {
    wifiSync.startHost(context)
  }

  fun startWifiClient(context: Context, hostIp: String) {
    wifiSync.startClient(context, hostIp)
  }

  fun autoDiscoverWifiHost(context: Context, onFound: (String) -> Unit, onNotFound: () -> Unit) {
    wifiSync.autoDiscoverHost(context, onFound, onNotFound)
  }

  fun syncWifiNow(context: Context) {
    wifiSync.syncNow(context)
  }

  fun stopWifiSync() {
    wifiSync.stopCurrent()
  }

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

}
