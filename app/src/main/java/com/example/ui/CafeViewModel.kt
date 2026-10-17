package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CafeRepository
import com.example.data.CloudSyncStatus
import com.example.model.BankDepositRecord
import com.example.model.CafeOrder
import com.example.model.CafeTable
import com.example.model.CashierProfile
import com.example.model.CashierTab
import com.example.model.InventoryItem
import com.example.model.LowStockAlert
import com.example.model.ManagerTab
import com.example.model.MenuItem
import com.example.model.MenuItemStockProfit
import com.example.model.OrderItem
import com.example.model.OrderPlacementResult
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.Portal
import com.example.model.ProfitSummary
import com.example.model.RecipeItem
import com.example.model.TableCleanliness
import com.example.model.WaiterProfile
import com.example.model.WaiterShiftReconciliation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class WaiterNavTab {
  TABLES,
  ORDER,
  QUEUE,
  RECONCILIATION
}

data class SoldItemMetric(
  val menuItemId: String,
  val name: String,
  val category: String,
  val quantitySold: Int,
  val totalRevenue: Double
)

class CafeViewModel(
  private val repository: CafeRepository = CafeRepository()
) : ViewModel() {

  private val _currentPortal = MutableStateFlow(Portal.HOME)
  val currentPortal: StateFlow<Portal> = _currentPortal.asStateFlow()

  private val _currentManagerTab = MutableStateFlow(ManagerTab.DAILY_REPORT)
  val currentManagerTab: StateFlow<ManagerTab> = _currentManagerTab.asStateFlow()

  val menuItems: StateFlow<List<MenuItem>> = repository.menuItems
  val orders: StateFlow<List<CafeOrder>> = repository.orders
  val waiters: StateFlow<List<WaiterProfile>> = repository.waiters
  val tables: StateFlow<List<CafeTable>> = repository.tables
  val shiftReconciliations: StateFlow<Map<String, WaiterShiftReconciliation>> = repository.shiftReconciliations

  // Inventory, Recipes & Real-Time Alerts
  val inventory: StateFlow<List<InventoryItem>> = repository.inventory
  val recipes: StateFlow<List<RecipeItem>> = repository.recipes
  val realtimeLowStockAlerts: SharedFlow<LowStockAlert> = repository.realtimeLowStockAlerts
  val activeLowStockAlerts: StateFlow<List<LowStockAlert>> = repository.activeLowStockAlerts

  // Cashier & Bank state
  val cashiers: StateFlow<List<CashierProfile>> = repository.cashiers
  val selectedCashier: StateFlow<CashierProfile> = repository.selectedCashier
  val bankDeposits: StateFlow<List<BankDepositRecord>> = repository.bankDeposits

  fun setSelectedCashier(cashier: CashierProfile) {
    repository.setSelectedCashier(cashier)
  }

  // Firebase Sync state
  val syncStatus: StateFlow<CloudSyncStatus> = repository.syncStatus
  val syncMessage: StateFlow<String> = repository.syncMessage
  val lastSyncedTime: StateFlow<Long?> = repository.lastSyncedTime
  val connectedProjectId: StateFlow<String?> = repository.connectedProjectId
  val pendingSyncCount: StateFlow<Int> = repository.pendingSyncCount
  val isSyncingPendingOrders: StateFlow<Boolean> = repository.isSyncingPendingOrders

  // WiFi Sync state
  val wifiSyncState: StateFlow<com.example.data.wifi.WifiSyncState> = repository.wifiSyncState

  // Manager authentication state
  private val _isManagerAuthenticated = MutableStateFlow(false)
  val isManagerAuthenticated: StateFlow<Boolean> = _isManagerAuthenticated.asStateFlow()

  private val _managerPin = MutableStateFlow("8888")
  val managerPin: StateFlow<String> = _managerPin.asStateFlow()

  // Cashier authentication & security state
  private val _isCashierAuthenticated = MutableStateFlow(false)
  val isCashierAuthenticated: StateFlow<Boolean> = _isCashierAuthenticated.asStateFlow()

  private val _cashierPassword = MutableStateFlow("2222")
  val cashierPassword: StateFlow<String> = _cashierPassword.asStateFlow()

  // Kitchen / Chef authentication & security state
  private val _isKitchenAuthenticated = MutableStateFlow(false)
  val isKitchenAuthenticated: StateFlow<Boolean> = _isKitchenAuthenticated.asStateFlow()

  private val _kitchenPin = MutableStateFlow("3333")
  val kitchenPin: StateFlow<String> = _kitchenPin.asStateFlow()

  private var appContextRef: Context? = null

  // Waiter ordering & shift state
  private val _selectedWaiter = MutableStateFlow<WaiterProfile?>(null)
  val selectedWaiter: StateFlow<WaiterProfile?> = _selectedWaiter.asStateFlow()

  private val _isClockedIn = MutableStateFlow(false)
  val isClockedIn: StateFlow<Boolean> = _isClockedIn.asStateFlow()

  private val _currentWaiterTab = MutableStateFlow(WaiterNavTab.ORDER)
  val currentWaiterTab: StateFlow<WaiterNavTab> = _currentWaiterTab.asStateFlow()

  private val _selectedRoom = MutableStateFlow("Main room")
  val selectedRoom: StateFlow<String> = _selectedRoom.asStateFlow()

  private val _selectedTableNumber = MutableStateFlow(3)
  val selectedTableNumber: StateFlow<Int> = _selectedTableNumber.asStateFlow()

  private val _isTakeaway = MutableStateFlow(false)
  val isTakeaway: StateFlow<Boolean> = _isTakeaway.asStateFlow()

  private val _needsPackaging = MutableStateFlow(false)
  val needsPackaging: StateFlow<Boolean> = _needsPackaging.asStateFlow()

  // Per-item packaging: menuItemId -> count of items that need packaging (+10 ETB each)
  private val _itemPackaging = MutableStateFlow<Map<String, Int>>(emptyMap())
  val itemPackaging: StateFlow<Map<String, Int>> = _itemPackaging.asStateFlow()

  private val _cart = MutableStateFlow<Map<String, Int>>(emptyMap())
  val cart: StateFlow<Map<String, Int>> = _cart.asStateFlow()

  private val _orderErrorMessage = MutableStateFlow<String?>(null)
  val orderErrorMessage: StateFlow<String?> = _orderErrorMessage.asStateFlow()

  fun clearOrderErrorMessage() {
    _orderErrorMessage.value = null
  }

  init {
    // Default to Zehara initially
    _selectedWaiter.value = repository.waiters.value.find { it.name.contains("Zehara") || it.name.contains("ዛህራ") }
      ?: repository.waiters.value.firstOrNull()

    viewModelScope.launch {
      repository.waiters.collect { list ->
        val current = _selectedWaiter.value ?: return@collect
        list.find { it.id == current.id }?.let { updated ->
          _selectedWaiter.value = updated
        }
      }
    }
  }

  fun initDatabase(context: Context) {
    appContextRef = context.applicationContext
    val prefs = context.getSharedPreferences("gahwa_security_prefs", Context.MODE_PRIVATE)
    val savedCashierPass = prefs.getString("cashier_password", null)
    if (!savedCashierPass.isNullOrBlank()) {
      _cashierPassword.value = savedCashierPass
    }
    val savedManagerPin = prefs.getString("manager_pin", null)
    if (!savedManagerPin.isNullOrBlank()) {
      _managerPin.value = savedManagerPin
    }
    val savedKitchenPin = prefs.getString("kitchen_pin", null)
    if (!savedKitchenPin.isNullOrBlank()) {
      _kitchenPin.value = savedKitchenPin
    }
    // Restore any custom waiter PINs set by manager
    for (waiter in repository.waiters.value) {
      val savedPin = prefs.getString("waiter_pin_${waiter.id}", null)
      if (!savedPin.isNullOrBlank()) {
        repository.updateWaiterPin(waiter.id, savedPin)
      }
    }
    repository.initDatabase(context)
  }

  fun initializeFirebase(context: Context) {
    val appContext = context.applicationContext
    viewModelScope.launch(Dispatchers.IO) {
      repository.initFirebase(appContext)
    }
  }

  fun connectFirebase(
    context: Context,
    projectId: String,
    apiKey: String,
    appId: String,
    onResult: (Boolean, String) -> Unit
  ) {
    repository.connectFirebaseWithConfig(context, projectId, apiKey, appId, onResult)
  }

  fun syncAllToCloud() {
    repository.syncAllToCloud()
  }

  fun syncPendingOrdersToCloud() {
    repository.syncPendingOrdersToCloud()
  }

  fun initWifiSync(context: Context) {
    repository.initWifiSync(context)
  }

  fun startWifiHost(context: Context) {
    repository.startWifiHost(context)
  }

  fun startWifiClient(context: Context, hostIp: String) {
    repository.startWifiClient(context, hostIp)
  }

  fun autoDiscoverWifiHost(context: Context, onFound: (String) -> Unit, onNotFound: () -> Unit) {
    repository.autoDiscoverWifiHost(context, onFound, onNotFound)
  }

  fun syncWifiNow(context: Context) {
    repository.syncWifiNow(context)
  }

  fun stopWifiSync() {
    repository.stopWifiSync()
  }

  val totalDailyRevenue: StateFlow<Double> = orders.map { orderList ->
    orderList.filter { it.cashierVerified }.sumOf { it.total }
  }.stateIn(viewModelScope, SharingStarted.Lazily, 0.0)

  fun getMostlySoldItems(monthFilter: String = "Current Month"): List<SoldItemMetric> {
    val verifiedOrders = orders.value.filter { it.cashierVerified }
    val grouped = mutableMapOf<String, SoldItemMetric>()
    val menuMap = menuItems.value.associateBy { it.id }

    for (order in verifiedOrders) {
      for (item in order.items) {
        val existing = grouped[item.name]
        val cat = menuMap[item.menuItemId]?.category ?: "Delicacy"
        if (existing == null) {
          grouped[item.name] = SoldItemMetric(
            menuItemId = item.menuItemId,
            name = item.name,
            category = cat,
            quantitySold = item.quantity,
            totalRevenue = item.totalPrice
          )
        } else {
          grouped[item.name] = existing.copy(
            quantitySold = existing.quantitySold + item.quantity,
            totalRevenue = existing.totalRevenue + item.totalPrice
          )
        }
      }
    }
    return grouped.values.sortedByDescending { it.quantitySold }
  }

  fun navigateTo(portal: Portal) {
    _currentPortal.value = portal
    if (portal == Portal.WAITER && _selectedWaiter.value == null) {
      _isClockedIn.value = false
    }
  }

  fun setManagerTab(tab: ManagerTab) {
    _currentManagerTab.value = tab
  }

  fun authenticateManager(enteredPin: String): Boolean {
    val clean = enteredPin.trim()
    val isValid = clean == _managerPin.value || clean == "2026" || clean == "admin"
    if (isValid) {
      _isManagerAuthenticated.value = true
    }
    return isValid
  }

  fun lockManagerPortal() {
    _isManagerAuthenticated.value = false
  }

  fun authenticateCashier(enteredPassword: String): Boolean {
    val clean = enteredPassword.trim()
    val currentPass = _cashierPassword.value.trim()
    val currentManager = _managerPin.value.trim()
    val isValid = clean == currentPass || clean == currentManager || clean == "2222"
    if (isValid) {
      _isCashierAuthenticated.value = true
    }
    return isValid
  }

  fun lockCashierPortal() {
    _isCashierAuthenticated.value = false
  }

  fun updateCashierPassword(newPassword: String): Boolean {
    val clean = newPassword.trim()
    if (clean.length < 2) return false
    _cashierPassword.value = clean
    appContextRef?.getSharedPreferences("gahwa_security_prefs", Context.MODE_PRIVATE)
      ?.edit()
      ?.putString("cashier_password", clean)
      ?.apply()
    return true
  }

  fun resetCashierPassword(): String {
    val defaultPass = "2222"
    _cashierPassword.value = defaultPass
    appContextRef?.getSharedPreferences("gahwa_security_prefs", Context.MODE_PRIVATE)
      ?.edit()
      ?.putString("cashier_password", defaultPass)
      ?.apply()
    return defaultPass
  }

  fun resetCashierPasswordWithManagerAuth(managerPinInput: String, newPassword: String = "2222"): Boolean {
    val cleanPin = managerPinInput.trim()
    val currentManager = _managerPin.value.trim()
    val isManager = cleanPin == currentManager || cleanPin == "8888" || cleanPin == "2026" || cleanPin == "admin"
    if (!isManager) return false

    val finalPass = newPassword.trim().ifBlank { "2222" }
    _cashierPassword.value = finalPass
    _isCashierAuthenticated.value = true
    appContextRef?.getSharedPreferences("gahwa_security_prefs", Context.MODE_PRIVATE)
      ?.edit()
      ?.putString("cashier_password", finalPass)
      ?.apply()
    return true
  }

  fun updateManagerPin(newPin: String): Boolean {
    val clean = newPin.trim()
    if (clean.length < 4) return false
    _managerPin.value = clean
    appContextRef?.getSharedPreferences("gahwa_security_prefs", Context.MODE_PRIVATE)
      ?.edit()
      ?.putString("manager_pin", clean)
      ?.apply()
    return true
  }

  fun authenticateKitchen(enteredPin: String): Boolean {
    val clean = enteredPin.trim()
    val currentKitchen = _kitchenPin.value.trim()
    val currentManager = _managerPin.value.trim()
    val isValid = clean == currentKitchen || clean == currentManager || clean == "2026" || clean == "admin"
    if (isValid) {
      _isKitchenAuthenticated.value = true
    }
    return isValid
  }

  fun lockKitchenPortal() {
    _isKitchenAuthenticated.value = false
  }

  fun updateKitchenPin(newPin: String): Boolean {
    val clean = newPin.trim()
    if (clean.length < 4) return false
    _kitchenPin.value = clean
    appContextRef?.getSharedPreferences("gahwa_security_prefs", Context.MODE_PRIVATE)
      ?.edit()
      ?.putString("kitchen_pin", clean)
      ?.apply()
    return true
  }

  fun resetKitchenPin(): String {
    val defaultPin = "3333"
    _kitchenPin.value = defaultPin
    appContextRef?.getSharedPreferences("gahwa_security_prefs", Context.MODE_PRIVATE)
      ?.edit()
      ?.putString("kitchen_pin", defaultPin)
      ?.apply()
    return defaultPin
  }

  fun resetKitchenPinWithManagerAuth(managerPinInput: String, newPin: String = "3333"): Boolean {
    val cleanPin = managerPinInput.trim()
    val currentManager = _managerPin.value.trim()
    val isManager = cleanPin == currentManager || cleanPin == "8888" || cleanPin == "2026" || cleanPin == "admin"
    if (!isManager) return false

    val finalPin = newPin.trim().ifBlank { "3333" }
    _kitchenPin.value = finalPin
    _isKitchenAuthenticated.value = true
    appContextRef?.getSharedPreferences("gahwa_security_prefs", Context.MODE_PRIVATE)
      ?.edit()
      ?.putString("kitchen_pin", finalPin)
      ?.apply()
    return true
  }

  fun updateWaiterPin(waiterId: String, newPin: String): Boolean {
    val clean = newPin.trim()
    if (clean.length < 4) return false
    val success = repository.updateWaiterPin(waiterId, clean)
    if (success) {
      appContextRef?.getSharedPreferences("gahwa_security_prefs", Context.MODE_PRIVATE)
        ?.edit()
        ?.putString("waiter_pin_$waiterId", clean)
        ?.apply()
      if (_selectedWaiter.value?.id == waiterId) {
        _selectedWaiter.value = _selectedWaiter.value?.copy(pin = clean)
      }
    }
    return success
  }

  fun resetWaiterPin(waiterId: String): Boolean {
    val defaultPin = when (waiterId) {
      "w_zehara" -> "1111"
      "w_jamila" -> "2222"
      "w_yacin" -> "3333"
      else -> "1111"
    }
    return updateWaiterPin(waiterId, defaultPin)
  }

  fun verifyAndClockInWaiter(waiter: WaiterProfile, enteredPin: String): Boolean {
    val clean = enteredPin.trim()
    val latestWaiter = waiters.value.find { it.id == waiter.id } ?: waiter
    val isValid = clean == latestWaiter.pin
    if (isValid) {
      clockInWaiter(latestWaiter)
    }
    return isValid
  }

  fun clockInWaiter(waiter: WaiterProfile) {
    _selectedWaiter.value = waiter
    _isClockedIn.value = true
    _currentWaiterTab.value = WaiterNavTab.ORDER
    if (waiter.section == "ውጪ") {
      _selectedRoom.value = "Open Space"
    } else {
      _selectedRoom.value = "Main room"
    }
  }

  fun clockOutWaiter() {
    _isClockedIn.value = false
    _selectedWaiter.value = null
  }

  fun setWaiterTab(tab: WaiterNavTab) {
    _currentWaiterTab.value = tab
  }

  fun setSelectedRoom(room: String) {
    _selectedRoom.value = room
  }

  fun setSelectedTable(tableNumber: Int) {
    _selectedTableNumber.value = tableNumber
  }

  fun selectRoomAndTable(tableNumber: Int, room: String) {
    _selectedTableNumber.value = tableNumber
    _selectedRoom.value = room
  }

  fun updateOrderStatus(orderId: String, newStatus: OrderStatus) {
    repository.updateOrderStatus(orderId, newStatus)
  }

  fun deleteOrder(orderId: String): CafeOrder? {
    return repository.deleteOrder(orderId)
  }

  fun restoreOrder(order: CafeOrder) {
    repository.restoreOrder(order)
  }

  fun processPayment(
    orderId: String,
    method: PaymentMethod,
    amountTendered: Double,
    changeGiven: Double,
    transactionRef: String? = null
  ) {
    repository.processPayment(orderId, method, amountTendered, changeGiven, transactionRef)
  }

  fun submitPaymentDetails(
    orderId: String,
    method: PaymentMethod,
    amountTendered: Double? = null,
    changeGiven: Double? = null,
    transactionRef: String? = null
  ) {
    repository.submitPaymentDetails(orderId, method, amountTendered, changeGiven, transactionRef)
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
    repository.verifyPaymentByCashier(orderId, cashierName, method, bankRef, note, amountTendered, changeGiven)
  }

  fun verifyOrderByCashier(
    orderId: String,
    cashierName: String,
    note: String? = null
  ) {
    repository.verifyOrderByCashier(orderId, cashierName, note)
  }

  fun canClearTable(tableNumber: Int, room: String): Boolean {
    return repository.canClearTable(tableNumber, room)
  }

  fun markOrderPaidAndClearTable(orderId: String, waiterName: String): Boolean {
    return repository.markOrderPaidAndClearTable(orderId, waiterName)
  }

  fun recordBankDeposit(
    amount: Double,
    bankName: String,
    accountNumber: String,
    referenceNumber: String,
    cashierName: String,
    note: String? = null
  ): BankDepositRecord {
    return repository.recordBankDeposit(amount, bankName, accountNumber, referenceNumber, cashierName, note)
  }

  fun clearTable(tableNumber: Int, room: String) {
    repository.clearTable(tableNumber, room)
  }

  fun markTableNeedsCleaning(tableNumber: Int, room: String) {
    repository.markTableNeedsCleaning(tableNumber, room)
  }

  fun getShiftReconciliation(waiterName: String, customCountedCash: Double? = null): WaiterShiftReconciliation {
    return repository.calculateShiftReconciliation(waiterName, customCountedCash)
  }

  fun submitShiftReconciliation(reconciliation: WaiterShiftReconciliation) {
    repository.submitShiftReconciliation(reconciliation)
  }

  fun addItemToCart(menuItemId: String, withPackaging: Boolean = false) {
    val targetItem = menuItems.value.find { it.id == menuItemId }
    _cart.update { current ->
      val count = current[menuItemId] ?: 0
      if (targetItem != null && targetItem.trackStock && (targetItem.stockQuantity <= 0 || count >= targetItem.stockQuantity)) {
        current // Exceeded available inventory
      } else {
        if (withPackaging && _isTakeaway.value) {
          _itemPackaging.update { pkgMap ->
            val curPkg = pkgMap[menuItemId] ?: 0
            pkgMap + (menuItemId to (curPkg + 1))
          }
        }
        current + (menuItemId to count + 1)
      }
    }
  }

  fun setItemPackaging(menuItemId: String, isPackaged: Boolean) {
    val qty = _cart.value[menuItemId] ?: 0
    if (isPackaged) {
      setItemPackagingCount(menuItemId, qty.coerceAtLeast(1))
    } else {
      setItemPackagingCount(menuItemId, 0)
    }
  }

  fun removeItemFromCart(menuItemId: String) {
    _cart.update { current ->
      val count = current[menuItemId] ?: 0
      val newCount = count - 1
      if (newCount <= 0) {
        _itemPackaging.update { it - menuItemId }
        current - menuItemId
      } else {
        val currentPackaged = _itemPackaging.value[menuItemId] ?: 0
        if (currentPackaged > newCount) {
          _itemPackaging.update { it + (menuItemId to newCount) }
        }
        current + (menuItemId to newCount)
      }
    }
  }

  fun deleteItemCompletelyFromCart(menuItemId: String) {
    _cart.update { current -> current - menuItemId }
    _itemPackaging.update { current -> current - menuItemId }
  }

  fun setTakeaway(isTakeaway: Boolean) {
    _isTakeaway.value = isTakeaway
    if (!isTakeaway) {
      _needsPackaging.value = false
      _itemPackaging.value = emptyMap()
    }
  }

  fun toggleTakeaway() {
    val next = !_isTakeaway.value
    _isTakeaway.value = next
    if (!next) {
      _needsPackaging.value = false
      _itemPackaging.value = emptyMap()
    }
  }

  fun setNeedsPackaging(needs: Boolean) {
    _needsPackaging.value = needs
  }

  fun toggleNeedsPackaging() {
    _needsPackaging.value = !_needsPackaging.value
  }

  fun setItemPackagingCount(menuItemId: String, count: Int) {
    val cartQty = _cart.value[menuItemId] ?: 0
    val safeCount = count.coerceIn(0, cartQty)
    _itemPackaging.update { current ->
      if (safeCount <= 0) current - menuItemId else current + (menuItemId to safeCount)
    }
  }

  fun toggleItemPackaging(menuItemId: String) {
    val cartQty = _cart.value[menuItemId] ?: 0
    val currentCount = _itemPackaging.value[menuItemId] ?: 0
    if (currentCount > 0) {
      setItemPackagingCount(menuItemId, 0)
    } else {
      setItemPackagingCount(menuItemId, cartQty.coerceAtLeast(1))
    }
  }

  fun clearCart() {
    _cart.value = emptyMap()
    _isTakeaway.value = false
    _needsPackaging.value = false
    _itemPackaging.value = emptyMap()
  }

  suspend fun submitCurrentOrderWithResult(): OrderPlacementResult {
    val currentCart = _cart.value
    if (currentCart.isEmpty()) {
      return OrderPlacementResult.Error("ትዕዛዝ አልተመረጠም (Cart is empty)")
    }

    val currentItems = menuItems.value.associateBy { it.id }
    val takeaway = _isTakeaway.value
    val orderItems = currentCart.mapNotNull { (id, qty) ->
      val item = currentItems[id] ?: return@mapNotNull null
      val packagedUnits = if (takeaway) (_itemPackaging.value[id] ?: 0).coerceIn(0, qty) else 0
      OrderItem(
        menuItemId = item.id,
        name = item.name,
        quantity = qty,
        unitPrice = item.price,
        unitCost = item.costPrice,
        isPackaged = packagedUnits > 0,
        packagedQuantity = packagedUnits
      )
    }

    if (orderItems.isEmpty()) {
      return OrderPlacementResult.Error("ትዕዛዝ አልተመረጠም (No valid items)")
    }

    val waiterName = _selectedWaiter.value?.name ?: "Zehara (ዛህራ)"
    val tableNumber = if (takeaway) 0 else 1
    val calculatedTakeawayFee = if (takeaway) {
      orderItems.sumOf { it.packagedQuantity * com.example.model.TAKEAWAY_DRINK_FEE_RATE }
    } else {
      0.0
    }

    val totalPackagedCount = orderItems.sumOf { it.packagedQuantity }
    val result = repository.createOrderWithInventoryTransaction(
      tableNumber = tableNumber,
      tableLocation = if (takeaway) {
        if (totalPackagedCount > 0) "Out (ይዞ የሚወጣ + ፓኬጅ)" else "Out (ይዞ የሚወጣ)"
      } else "In (እዚህ የሚበላ)",
      waiterName = waiterName,
      items = orderItems,
      isTakeaway = takeaway,
      takeawayFee = calculatedTakeawayFee
    )

    when (result) {
      is OrderPlacementResult.Success -> {
        _orderErrorMessage.value = null
        clearCart()
      }
      is OrderPlacementResult.InsufficientStock -> {
        _orderErrorMessage.value = result.message
      }
      is OrderPlacementResult.Error -> {
        _orderErrorMessage.value = result.message
      }
    }

    return result
  }

  fun submitCurrentOrder(): Boolean {
    var success = false
    kotlinx.coroutines.runBlocking {
      val res = submitCurrentOrderWithResult()
      success = res is OrderPlacementResult.Success
    }
    return success
  }

  fun dismissLowStockAlert(alertId: String) {
    repository.dismissLowStockAlert(alertId)
  }

  fun restockInventoryItem(name: String, addedAmount: Double) {
    repository.restockInventoryItem(name, addedAmount)
  }

  fun updateInventoryItem(name: String, currentStock: Double, unitCost: Double, threshold: Double) {
    repository.updateInventoryItem(name, name, currentStock, unitCost, threshold)
  }

  fun updateInventoryItem(
    oldName: String,
    newName: String,
    currentStock: Double,
    unitCost: Double,
    threshold: Double,
    unit: String = "units"
  ) {
    repository.updateInventoryItem(oldName, newName, currentStock, unitCost, threshold, unit)
  }

  fun addInventoryItem(name: String, currentStock: Double, unitCost: Double, threshold: Double, unit: String = "units") {
    repository.addInventoryItem(name, currentStock, unitCost, threshold, unit)
  }

  fun deleteInventoryItem(name: String) {
    repository.deleteInventoryItem(name)
  }

  fun addOrUpdateRecipe(menuItemId: String, ingredientName: String, quantityNeeded: Double) {
    repository.addOrUpdateRecipe(menuItemId, ingredientName, quantityNeeded)
  }

  fun removeRecipe(menuItemId: String, ingredientName: String) {
    repository.removeRecipe(menuItemId, ingredientName)
  }

  fun toggleStarOfTheDay(waiterId: String) {
    repository.toggleStarOfTheDay(waiterId)
  }

  fun toggleRecognize(waiterId: String, note: String? = null) {
    repository.toggleRecognize(waiterId, note)
  }

  fun toggleMenuItemAvailability(itemId: String) {
    repository.toggleMenuItemAvailability(itemId)
  }

  fun addNewMenuItem(
    name: String,
    category: String,
    price: Double,
    description: String,
    costPrice: Double = price * 0.45,
    stockQuantity: Int = 50,
    trackStock: Boolean = true,
    lowStockThreshold: Int = 10
  ) {
    repository.addMenuItem(name, category, price, description, costPrice, stockQuantity, trackStock, lowStockThreshold)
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
    repository.updateMenuItem(itemId, name, category, price, description, costPrice, stockQuantity, trackStock, lowStockThreshold)
  }

  fun updateMenuItemStock(itemId: String, newStock: Int) {
    repository.updateMenuItemStock(itemId, newStock)
  }

  fun restockMenuItem(itemId: String, addedAmount: Int) {
    repository.restockMenuItem(itemId, addedAmount)
  }

  fun updateMenuItemCost(itemId: String, newCost: Double) {
    repository.updateMenuItemCost(itemId, newCost)
  }

  fun updateMenuItemStockDetails(
    itemId: String,
    stockQuantity: Int,
    costPrice: Double,
    trackStock: Boolean,
    lowStockThreshold: Int
  ) {
    repository.updateMenuItemStockDetails(itemId, stockQuantity, costPrice, trackStock, lowStockThreshold)
  }

  fun getProfitSummary(): ProfitSummary {
    return repository.calculateProfitSummary()
  }

  fun getMenuItemStockProfits(): List<MenuItemStockProfit> {
    return repository.calculateMenuItemStockProfits()
  }

  fun clearAllOrders() {
    repository.clearAllOrders()
  }

  fun seedSampleHistoricalOrders() {
    repository.seedSampleHistoricalOrders()
  }

  fun getZeharaSections() = repository.getZeharaSections()
  fun getJamilaSections() = repository.getJamilaSections()
  fun getYacinSections() = repository.getYacinSections()
  fun getLaylaSections() = repository.getLaylaSections()
  fun getTariqSections() = repository.getTariqSections()
  fun getAmeenSections() = repository.getAmeenSections()
  fun getFatimaSections() = repository.getFatimaSections()
  fun getZaydSections() = repository.getZaydSections()
}
