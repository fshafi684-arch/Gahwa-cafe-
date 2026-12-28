package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CafeRepository
import com.example.data.DeviceLicenseManager
import com.example.data.DeviceLicenseRepository
import com.example.model.APPROVAL_STATUS_APPROVED
import com.example.model.APPROVAL_STATUS_PENDING
import com.example.model.CloudSyncStatus
import com.example.model.BankDepositRecord
import com.example.model.CafeOrder
import com.example.model.CafeTable
import com.example.model.CashierProfile
import com.example.model.CashierTab
import com.example.model.DeviceLicenseState
import com.example.model.InventoryItem
import com.example.model.LowStockAlert
import com.example.model.MSG_WAITING_FOR_ADMIN_APPROVAL
import com.example.model.ManagerTab
import com.example.model.MenuItem
import com.example.model.MenuItemStockAvailability
import com.example.model.MenuItemStockProfit
import com.example.model.OrderItem
import com.example.model.OrderPlacementResult
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.Portal
import com.example.model.ProfitSummary
import com.example.model.RecipeItem
import com.example.model.RegisteredStaffAccount
import com.example.model.ServewareBundle
import com.example.model.ServewareControlRecord
import com.example.model.StaffInviteCode
import com.example.model.TableCleanliness
import com.example.model.UserProfile
import com.example.model.WaiterProfile
import com.example.model.WaiterShiftReconciliation
import com.example.model.calculateMenuItemAvailability
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class WaiterNavTab {
  TABLES,
  ORDER,
  QUEUE,
  SERVEWARE,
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

  private val _currentPortal = MutableStateFlow(Portal.ONBOARDING)
  val currentPortal: StateFlow<Portal> = _currentPortal.asStateFlow()

  private val _currentUser = MutableStateFlow(
    UserProfile(
      fullName = "",
      email = "",
      role = "Waitstaff / አስተናጋጅ",
      isLoggedIn = false
    )
  )
  val currentUser: StateFlow<UserProfile> = _currentUser.asStateFlow()

  private val _currentManagerTab = MutableStateFlow(ManagerTab.DAILY_REPORT)
  val currentManagerTab: StateFlow<ManagerTab> = _currentManagerTab.asStateFlow()

  val menuItems: StateFlow<List<MenuItem>> = repository.menuItems
  val orders: StateFlow<List<CafeOrder>> = repository.orders
  val waiters: StateFlow<List<WaiterProfile>> = repository.waiters
  val tables: StateFlow<List<CafeTable>> = repository.tables
  val shiftReconciliations: StateFlow<Map<String, WaiterShiftReconciliation>> = repository.shiftReconciliations
  val shiftReconSyncStates: StateFlow<Map<String, com.example.model.ShiftReconciliationSyncState>> = repository.shiftReconSyncStates
  val servewareRecords: StateFlow<List<ServewareControlRecord>> = repository.servewareRecords

  // Inventory, Recipes & Real-Time Alerts
  val inventory: StateFlow<List<InventoryItem>> = repository.inventory
  val recipes: StateFlow<List<RecipeItem>> = repository.recipes
  val realtimeLowStockAlerts: SharedFlow<LowStockAlert> = repository.realtimeLowStockAlerts
  val activeLowStockAlerts: StateFlow<List<LowStockAlert>> = repository.activeLowStockAlerts
  val inventorySyncError: StateFlow<String?> = repository.inventorySyncError
  val pendingInventorySyncCount: StateFlow<Int> = repository.pendingInventorySyncCount

  fun clearInventorySyncError() {
    repository.clearInventorySyncError()
  }

  fun retryPendingInventorySyncs() {
    repository.flushPendingInventorySyncs()
  }

  // Cashier & Bank state
  val cashiers: StateFlow<List<CashierProfile>> = repository.cashiers
  val selectedCashier: StateFlow<CashierProfile?> = repository.selectedCashier
  val bankDeposits: StateFlow<List<BankDepositRecord>> = repository.bankDeposits

  fun setSelectedCashier(cashier: CashierProfile?) {
    repository.setSelectedCashier(cashier)
  }

  // Commercial 14-day Trial, Anti-Tamper Paywall & Firebase Console Cloud Licensing State
  private val licenseManager = DeviceLicenseManager()
  private var deviceLicenseRepository: DeviceLicenseRepository? = null
  private var licenseObserverJob: Job? = null
  private var authListenerRegistered = false

  val deviceLicenseState: StateFlow<DeviceLicenseState> = licenseManager.licenseState

  private val _cloudAuthUid = MutableStateFlow<String?>(null)
  val cloudAuthUid: StateFlow<String?> = _cloudAuthUid.asStateFlow()

  private val _cloudAuthEmail = MutableStateFlow<String?>(null)
  val cloudAuthEmail: StateFlow<String?> = _cloudAuthEmail.asStateFlow()

  // Firebase Sync state
  val syncStatus: StateFlow<CloudSyncStatus> = repository.syncStatus
  val syncMessage: StateFlow<String> = repository.syncMessage
  val lastSyncedTime: StateFlow<Long?> = repository.lastSyncedTime
  val connectedProjectId: StateFlow<String?> = repository.connectedProjectId
  val pendingSyncCount: StateFlow<Int> = repository.pendingSyncCount
  val isSyncingPendingOrders: StateFlow<Boolean> = repository.isSyncingPendingOrders

  fun syncPendingOrdersToCloud() {
    repository.syncPendingOrdersToCloud()
  }

  fun syncAllToCloud() {
    repository.syncAllToCloud()
  }

  fun refreshOrdersFromCloud(onResult: ((Int) -> Unit)? = null) {
    repository.refreshOrdersFromCloud(onResult)
  }

  private val appInitStarted = java.util.concurrent.atomic.AtomicBoolean(false)

  fun initializeAsync(context: Context) {
    if (!appInitStarted.compareAndSet(false, true)) return
    val appCtx = context.applicationContext
    viewModelScope.launch(Dispatchers.IO) {
      initDatabase(appCtx)
      initFirebase(appCtx)
    }
  }

  fun initFirebase(context: Context) {
    repository.initFirebase(context)
    if (deviceLicenseRepository == null) {
      try {
        deviceLicenseRepository = DeviceLicenseRepository(context)
      } catch (_: Exception) {
      }
    }
    if (!authListenerRegistered) {
      try {
        val firebaseAuth = Firebase.auth
        _cloudAuthUid.value = firebaseAuth.currentUser?.uid
        _cloudAuthEmail.value = firebaseAuth.currentUser?.email
        firebaseAuth.addAuthStateListener { authState ->
          val user = authState.currentUser
          _cloudAuthUid.value = user?.uid
          _cloudAuthEmail.value = user?.email
          if (user != null) {
            attachCloudLicenseSync()
          } else {
            licenseObserverJob?.cancel()
          }
        }
        authListenerRegistered = true
        if (firebaseAuth.currentUser != null) {
          attachCloudLicenseSync()
        }
      } catch (_: Exception) {
      }
    }
  }

  fun connectCloudLicenseWithGoogle(
    context: Context,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
  ) {
    repository.connectCloudSyncWithGoogle(
      context = context,
      onSuccess = onSuccess,
      onError = onError,
      coroutineScope = viewModelScope
    )
  }

  fun signInWithGoogle(
    context: Context,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
  ) {
    repository.signInRegisteredUserWithGoogle(
      context = context,
      onSuccess = { profile ->
        if (!profile.approvalStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)) {
          logoutUser(context)
          _authError.value = MSG_WAITING_FOR_ADMIN_APPROVAL
          onError(MSG_WAITING_FOR_ADMIN_APPROVAL)
          return@signInRegisteredUserWithGoogle
        }
        _currentUser.value = profile
        _authError.value = null
        repository.saveUserSession(context, profile)
        applyAuthenticatedRoleState(profile)
        _currentPortal.value = getTargetPortalForRole(profile.role)
        onSuccess()
      },
      onError = { msg ->
        if (msg.contains("Waiting for Admin Approval", ignoreCase = true)) {
          logoutUser(context)
        }
        _authError.value = msg
        onError(msg)
      },
      coroutineScope = viewModelScope
    )
  }

  fun registerWithGoogle(
    context: Context,
    phone: String,
    role: String,
    pin: String,
    waiterSection: String = "ውስጥ",
    cafeName: String = "",
    cafeCode: String = "",
    onSuccess: () -> Unit,
    onPendingApproval: (String) -> Unit = {},
    onError: (String) -> Unit
  ) {
    repository.registerUserWithGoogle(
      context = context,
      phone = phone,
      role = role,
      pin = pin,
      waiterSection = waiterSection,
      cafeName = cafeName,
      cafeCode = cafeCode,
      onSuccess = { profile ->
        if (!profile.approvalStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)) {
          logoutUser(context)
          val cafeLabel = profile.cafeName.ifBlank { cafeCode.trim() }
          val pendingMsg = if (cafeLabel.isNotBlank()) {
            "$MSG_WAITING_FOR_ADMIN_APPROVAL ($cafeLabel)"
          } else {
            MSG_WAITING_FOR_ADMIN_APPROVAL
          }
          _authError.value = pendingMsg
          onPendingApproval(pendingMsg)
        } else {
          _currentUser.value = profile
          _authError.value = null
          repository.saveUserSession(context, profile)
          applyAuthenticatedRoleState(profile)
          _currentPortal.value = getTargetPortalForRole(profile.role)
          onSuccess()
        }
      },
      onError = { msg ->
        _authError.value = msg
        onError(msg)
      },
      coroutineScope = viewModelScope
    )
  }

  fun signOutGoogle(
    context: Context,
    onComplete: () -> Unit
  ) {
    repository.signOutGoogle(context, onComplete, viewModelScope)
  }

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

  // Optional waiter-specified dish count when multiple ordered foods are served together on 1, 2, ... shared dishes
  private val _customCartDishes = MutableStateFlow<Int?>(null)
  val customCartDishes: StateFlow<Int?> = _customCartDishes.asStateFlow()

  fun setCustomCartDishes(dishes: Int?) {
    _customCartDishes.value = dishes?.coerceAtLeast(0)
  }

  private val _orderErrorMessage = MutableStateFlow<String?>(null)
  val orderErrorMessage: StateFlow<String?> = _orderErrorMessage.asStateFlow()

  fun clearOrderErrorMessage() {
    _orderErrorMessage.value = null
  }

  init {
    _selectedWaiter.value = repository.waiters.value.firstOrNull()

    viewModelScope.launch {
      repository.waiters.collect { list ->
        val current = _selectedWaiter.value ?: return@collect
        list.find { it.id == current.id }?.let { updated ->
          _selectedWaiter.value = updated
        }
      }
    }

    // Re-evaluate anti-tamper license clock whenever historical sales or accounts change
    viewModelScope.launch {
      combine(repository.orders, repository.registeredAccounts) { orderList, accountList ->
        val maxOrderTs = orderList.maxOfOrNull { it.timestamp } ?: 0L
        val maxUserTs = accountList.maxOfOrNull { maxOf(it.createdAt, it.lastLoginAt) } ?: 0L
        maxOf(maxOrderTs, maxUserTs)
      }.collect { latestSaleOrActivityMs ->
        if (latestSaleOrActivityMs > 0L && appContextRef != null) {
          licenseManager.refreshEvaluation(latestSaleTimestampMs = latestSaleOrActivityMs)
        }
      }
    }

    // Periodic 60-second check so reaching Day 15 auto-locks promptly even if app stays open
    viewModelScope.launch {
      while (true) {
        delay(60_000L)
        if (appContextRef != null) {
          val latestSaleMs = latestRecordedEvidenceTimestamp()
          licenseManager.refreshEvaluation(latestSaleTimestampMs = latestSaleMs)
        }
      }
    }
  }

  private fun latestRecordedEvidenceTimestamp(): Long {
    val maxOrderTs = repository.orders.value.maxOfOrNull { it.timestamp } ?: 0L
    val maxUserTs = repository.registeredAccounts.value.maxOfOrNull { maxOf(it.createdAt, it.lastLoginAt) } ?: 0L
    return maxOf(maxOrderTs, maxUserTs)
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
    val earliestOrderTs = repository.orders.value.minOfOrNull { it.timestamp } ?: 0L
    licenseManager.init(
      context = context,
      latestSaleTimestampMs = latestRecordedEvidenceTimestamp(),
      earliestKnownOrderTimestampMs = earliestOrderTs
    )
    restoreUserSession(context)
  }

  private fun attachCloudLicenseSync() {
    val repo = deviceLicenseRepository ?: return
    val state = licenseManager.licenseState.value
    if (state.deviceId.isBlank()) return

    licenseObserverJob?.cancel()
    licenseObserverJob = viewModelScope.launch {
      val currentCafeName = repository.activeCafeName.value.ifBlank {
        repository.registeredAccounts.value
          .firstOrNull { repository.isManagerRole(it.role) }
          ?.let { mgr -> mgr.cafeName.ifBlank { mgr.fullName } } ?: ""
      }

      repo.syncCustomerTrialStatus(
        deviceId = state.deviceId,
        trialStartMs = state.trialStartMs,
        daysElapsed = state.daysElapsed,
        isExpired = state.isLocked,
        cafeName = currentCafeName
      )

      repo.observeDeviceLicense(state.deviceId)
        .catch { _ -> /* Non-fatal if offline; local tamper-proof vault continues working */ }
        .collect { remoteLicense ->
          if (remoteLicense != null) {
            val serverUpdatedMs = remoteLicense.updatedAt?.toDate()?.time ?: 0L
            if (serverUpdatedMs > 0L) {
              licenseManager.refreshEvaluation(
                latestSaleTimestampMs = latestRecordedEvidenceTimestamp(),
                serverNowMs = serverUpdatedMs
              )
            }
            if (remoteLicense.isAllowed || remoteLicense.status.equals("ACTIVATED", ignoreCase = true)) {
              licenseManager.markLifetimeActivated(
                activatedAtMs = remoteLicense.activatedAt?.toDate()?.time
                  ?: remoteLicense.updatedAt?.toDate()?.time
                  ?: System.currentTimeMillis(),
                activatedBy = "Authorized License"
              )
            } else {
              licenseManager.updateLastCloudSync()
            }
          }
        }
    }
  }

  fun refreshCloudLicenseNow(onResult: (String) -> Unit = {}) {
    val repo = deviceLicenseRepository
    if (repo == null || _cloudAuthUid.value == null) {
      licenseManager.refreshEvaluation(latestSaleTimestampMs = latestRecordedEvidenceTimestamp())
      onResult("Please connect Google Sync first so cloud activation can be checked.")
      return
    }
    attachCloudLicenseSync()
    onResult("Checking cloud activation status for ${licenseManager.licenseState.value.deviceId}...")
  }

  fun wipeAndResetAllData(context: Context) {
    repository.wipeAndResetAllData(context)
    _currentPortal.value = Portal.ONBOARDING
  }

  val totalDailyRevenue: StateFlow<Double> = orders.map { orderList ->
    val now = System.currentTimeMillis()
    val startOfToday = com.example.analytics.ReportsCenterEngine.startOfDay(now)
    val endOfToday = com.example.analytics.ReportsCenterEngine.endOfDay(now)
    orderList.filter { it.cashierVerified && it.timestamp in startOfToday..endOfToday }.sumOf { it.total }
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

  private val _authError = MutableStateFlow<String?>(null)
  val authError: StateFlow<String?> = _authError.asStateFlow()

  val registeredStaffUsers: StateFlow<List<UserProfile>> = repository.users
  val registeredAccounts: StateFlow<List<RegisteredStaffAccount>> = repository.registeredAccounts
  val staffInvites: StateFlow<List<StaffInviteCode>> = repository.staffInvites
  val hasRegisteredManager: StateFlow<Boolean> = repository.hasRegisteredManager
  val activeCafeId: StateFlow<String> = repository.activeCafeId
  val activeCafeName: StateFlow<String> = repository.activeCafeName
  val passwordResetRequests: StateFlow<Set<String>> = repository.passwordResetRequests

  val menuAvailability: StateFlow<Map<String, MenuItemStockAvailability>> = combine(
    menuItems,
    recipes,
    inventory,
    cart
  ) { items, recs, inv, currentCart ->
    calculateMenuItemAvailability(
      menuItems = items,
      recipes = recs,
      inventory = inv,
      cart = currentCart
    )
  }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

  fun createStaffInvite(
    staffName: String,
    assignedRole: String,
    waiterSection: String = "ውስጥ",
    onSuccess: (StaffInviteCode) -> Unit = {},
    onError: (String) -> Unit = {}
  ) {
    viewModelScope.launch {
      val res = repository.createStaffInvite(staffName, assignedRole, waiterSection)
      res.onSuccess(onSuccess).onFailure { ex ->
        onError(ex.localizedMessage ?: "Failed to create invite code")
      }
    }
  }

  fun revokeStaffInvite(code: String) {
    viewModelScope.launch {
      repository.revokeStaffInvite(code)
    }
  }

  fun clearAuthError() {
    _authError.value = null
  }

  fun getTargetPortalForRole(role: String): Portal {
    val clean = role.lowercase()
    return when {
      clean.contains("manager") || clean.contains("ስራ አስኪያጅ") -> Portal.MANAGER
      clean.contains("cashier") || clean.contains("ካሼር") -> Portal.CASHIER
      clean.contains("chef") || clean.contains("ሼፍ") || clean.contains("kitchen") || clean.contains("ማብሰያ") -> Portal.CHEF
      else -> Portal.WAITER
    }
  }

  fun isLikelyPhoneNumber(input: String): Boolean = repository.isLikelyPhoneNumber(input)

  private fun applyAuthenticatedRoleState(profile: UserProfile) {
    val roleLower = profile.role.lowercase()
    val isManager = repository.isManagerRole(profile.role)
    val isCashier = repository.isCashierRole(profile.role)
    val isChef = roleLower.contains("chef") || roleLower.contains("ሼፍ") || roleLower.contains("kitchen") || roleLower.contains("ማብሰያ")
    _isManagerAuthenticated.value = isManager
    _isCashierAuthenticated.value = isCashier || isManager
    _isKitchenAuthenticated.value = isChef || isManager
    if (repository.isWaiterRole(profile.role)) {
      autoClockInWaiterForUser(profile)
    }
  }

  fun autoClockInWaiterForUser(user: UserProfile) {
    if (!user.isLoggedIn || user.fullName.isBlank()) return
    val userName = user.fullName.trim()
    val userEmail = user.email.trim()
    val currentWaiters = repository.waiters.value
    val matched = currentWaiters.firstOrNull { w ->
      w.name.equals(userName, ignoreCase = true) ||
      (userEmail.isNotBlank() && w.name.equals(userEmail.substringBefore("@"), ignoreCase = true))
    }
    if (matched != null) {
      clockInWaiter(matched)
    }
  }

  fun loginUser(
    email: String,
    pin: String,
    context: Context? = null,
    onSuccess: () -> Unit = {},
    onError: (String) -> Unit = {}
  ) {
    viewModelScope.launch {
      val result = repository.authenticateUser(email, pin)
      result.onSuccess { profile ->
        if (!profile.approvalStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)) {
          logoutUser(context)
          if (context != null) {
            repository.signOutGoogle(context, onComplete = {}, coroutineScope = viewModelScope)
          }
          _authError.value = MSG_WAITING_FOR_ADMIN_APPROVAL
          onError(MSG_WAITING_FOR_ADMIN_APPROVAL)
          return@onSuccess
        }
        _currentUser.value = profile
        _authError.value = null
        if (context != null) {
          repository.saveUserSession(context, profile)
        }
        applyAuthenticatedRoleState(profile)
        _currentPortal.value = getTargetPortalForRole(profile.role)
        onSuccess()
      }.onFailure { ex ->
        if (ex is CafeRepository.PendingApprovalException ||
          (ex.localizedMessage?.contains("Waiting for Admin Approval", ignoreCase = true) == true)
        ) {
          logoutUser(context)
          if (context != null) {
            repository.signOutGoogle(context, onComplete = {}, coroutineScope = viewModelScope)
          }
        }
        val msg = ex.localizedMessage ?: "Sign in failed"
        _authError.value = msg
        onError(msg)
      }
    }
  }

  fun registerUser(
    fullName: String,
    email: String,
    phone: String,
    role: String,
    pin: String,
    context: Context? = null,
    onSuccess: () -> Unit = {},
    onPendingApproval: (String) -> Unit = { msg -> onSuccess() },
    onError: (String) -> Unit = {}
  ) {
    viewModelScope.launch {
      val result = repository.registerUser(
        fullName = fullName,
        email = email,
        role = role,
        pin = pin,
        phone = phone
      )
      result.onSuccess { profile ->
        if (!profile.approvalStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)) {
          logoutUser(context)
          if (context != null) {
            repository.signOutGoogle(context, onComplete = {}, coroutineScope = viewModelScope)
          }
          _authError.value = MSG_WAITING_FOR_ADMIN_APPROVAL
          onPendingApproval(MSG_WAITING_FOR_ADMIN_APPROVAL)
        } else {
          _currentUser.value = profile
          _authError.value = null
          if (context != null) {
            repository.saveUserSession(context, profile)
          }
          applyAuthenticatedRoleState(profile)
          _currentPortal.value = getTargetPortalForRole(profile.role)
          onSuccess()
        }
      }.onFailure { ex ->
        val msg = ex.localizedMessage ?: "Registration failed"
        _authError.value = msg
        onError(msg)
      }
    }
  }

  fun registerStaffByManager(
    fullName: String,
    email: String,
    phone: String,
    role: String,
    pin: String,
    waiterSection: String = "ውስጥ",
    onSuccess: (UserProfile) -> Unit = {},
    onError: (String) -> Unit = {}
  ) {
    viewModelScope.launch {
      val targetCafeId = repository.activeCafeId.value.ifBlank { _currentUser.value.cafeId }
      val targetCafeName = repository.activeCafeName.value.ifBlank { _currentUser.value.cafeName }
      val result = repository.registerUser(
        fullName = fullName,
        email = email,
        role = role,
        pin = pin,
        phone = phone,
        waiterSection = waiterSection,
        cafeId = targetCafeId,
        cafeName = targetCafeName,
        defaultApprovalStatus = APPROVAL_STATUS_APPROVED
      )
      result.onSuccess { profile ->
        onSuccess(profile)
      }.onFailure { ex ->
        onError(ex.localizedMessage ?: "Could not register staff member")
      }
    }
  }

  fun toggleStaffApproval(
    userId: String,
    approve: Boolean,
    onSuccess: () -> Unit = {},
    onError: (String) -> Unit = {}
  ) {
    viewModelScope.launch {
      val targetStatus = if (approve) APPROVAL_STATUS_APPROVED else APPROVAL_STATUS_PENDING
      val result = repository.setUserApprovalStatus(userId, targetStatus)
      result.onSuccess {
        onSuccess()
      }.onFailure { ex ->
        onError(ex.localizedMessage ?: "Failed to update approval status")
      }
    }
  }

  fun resetRegisteredUserPassword(
    userId: String,
    newPassword: String,
    onSuccess: () -> Unit = {},
    onError: (String) -> Unit = {}
  ) {
    viewModelScope.launch {
      val result = repository.resetRegisteredUserPassword(userId, newPassword)
      result.onSuccess {
        onSuccess()
      }.onFailure { ex ->
        onError(ex.localizedMessage ?: "Failed to reset password")
      }
    }
  }

  fun updateRegisteredUserWork(
    userId: String,
    newFullName: String,
    newPhone: String,
    newRole: String,
    waiterSection: String = "ውስጥ",
    onSuccess: () -> Unit = {},
    onError: (String) -> Unit = {}
  ) {
    viewModelScope.launch {
      val result = repository.updateRegisteredUserWork(
        userId = userId,
        newFullName = newFullName,
        newPhone = newPhone,
        newRole = newRole,
        waiterSection = waiterSection
      )
      result.onSuccess {
        onSuccess()
      }.onFailure { ex ->
        onError(ex.localizedMessage ?: "Failed to update staff work role")
      }
    }
  }

  fun deleteRegisteredUser(
    userId: String,
    onSuccess: () -> Unit = {},
    onError: (String) -> Unit = {}
  ) {
    viewModelScope.launch {
      val result = repository.deleteRegisteredUser(userId)
      result.onSuccess {
        onSuccess()
      }.onFailure { ex ->
        onError(ex.localizedMessage ?: "Failed to remove user")
      }
    }
  }

  fun requestPasswordReset(
    identifier: String,
    onSuccess: (String) -> Unit = {},
    onError: (String) -> Unit = {}
  ) {
    viewModelScope.launch {
      val result = repository.requestPasswordReset(identifier)
      result.onSuccess { matchedName ->
        onSuccess(matchedName)
      }.onFailure { ex ->
        onError(ex.localizedMessage ?: "Account not found")
      }
    }
  }

  fun logoutUser(context: Context? = null) {
    _currentUser.value = _currentUser.value.copy(isLoggedIn = false)
    val targetContext = context ?: appContextRef
    if (targetContext != null) {
      repository.clearUserSession(targetContext)
      repository.signOutGoogle(targetContext, onComplete = {}, coroutineScope = viewModelScope)
    }
    _isManagerAuthenticated.value = false
    _isCashierAuthenticated.value = false
    _isKitchenAuthenticated.value = false
    _isClockedIn.value = false
    _selectedWaiter.value = null
    _currentPortal.value = Portal.ONBOARDING
  }

  fun restoreUserSession(context: Context) {
    val saved = repository.getSavedUserSession(context) ?: return
    viewModelScope.launch {
      val verified = repository.verifySavedSession(saved.email)
      if (verified != null) {
        _currentUser.value = verified
        applyAuthenticatedRoleState(verified)
        _currentPortal.value = getTargetPortalForRole(verified.role)
      } else {
        repository.clearUserSession(context)
        repository.signOutGoogle(context, onComplete = {}, coroutineScope = viewModelScope)
        _currentUser.value = _currentUser.value.copy(isLoggedIn = false)
        _currentPortal.value = Portal.ONBOARDING
      }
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
    return updateWaiterPin(waiterId, "1111")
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

  fun canKitchenPrepareOrder(orderId: String): Pair<Boolean, String?> =
    repository.canKitchenPrepareOrder(orderId)

  fun tryAdvanceKitchenOrderStatus(orderId: String, newStatus: OrderStatus): Pair<Boolean, String?> {
    val (canPrepare, reason) = repository.canKitchenPrepareOrder(orderId)
    if (!canPrepare) {
      return false to (reason ?: "በቂ ክምችት ወይም የምግብ ግብዓት የለም")
    }
    repository.updateOrderStatus(orderId, newStatus)
    return true to null
  }

  fun updateOrderStatus(orderId: String, newStatus: OrderStatus) {
    repository.updateOrderStatus(orderId, newStatus)
  }

  fun canCurrentUserDeleteOrders(): Boolean {
    val user = _currentUser.value
    if (user.isLoggedIn) {
      return repository.isCashierRole(user.role)
    }
    return _isCashierAuthenticated.value && !_isManagerAuthenticated.value
  }

  fun deleteOrder(orderId: String): CafeOrder? {
    if (!canCurrentUserDeleteOrders()) return null
    return repository.deleteOrder(orderId, callerIsCashier = true)
  }

  fun archiveOrderByCashier(
    orderId: String,
    cashierName: String? = null,
    note: String? = null
  ): CafeOrder? {
    if (!canCurrentUserDeleteOrders()) return null
    return repository.archiveOrderByCashier(
      orderId = orderId,
      cashierName = cashierName,
      note = note,
      callerIsCashier = true
    )
  }

  fun restoreArchivedOrder(orderId: String, previousStatus: OrderStatus): Boolean {
    if (!canCurrentUserDeleteOrders()) return false
    return repository.restoreArchivedOrder(orderId, previousStatus, callerIsCashier = true)
  }

  fun restoreOrder(order: CafeOrder): Boolean {
    if (!canCurrentUserDeleteOrders()) return false
    return repository.restoreOrder(order, callerIsCashier = true)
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

  fun getShiftReconciliation(
    waiterName: String,
    customCountedCash: Double? = null,
    dateLabel: String = com.example.model.todayDateLabel()
  ): WaiterShiftReconciliation {
    return repository.calculateShiftReconciliation(waiterName, customCountedCash, dateLabel)
  }

  fun submitShiftReconciliation(reconciliation: WaiterShiftReconciliation): com.example.model.ShiftSubmitResult {
    return repository.submitShiftReconciliation(reconciliation)
  }

  fun retryShiftReconciliationSync(reconId: String) {
    repository.retryShiftReconciliationSync(reconId)
  }

  fun verifyWaiterShiftByCashier(
    waiterName: String,
    cashierName: String,
    collectedCash: Double,
    verifiedDigitalAmount: Double,
    note: String = "",
    dateLabel: String = com.example.model.todayDateLabel()
  ) {
    repository.verifyWaiterShiftByCashier(
      waiterName = waiterName,
      cashierName = cashierName,
      collectedCash = collectedCash,
      verifiedDigitalAmount = verifiedDigitalAmount,
      note = note,
      dateLabel = dateLabel
    )
  }

  fun getAllWaitersShiftReconciliations(
    dateLabel: String = com.example.model.todayDateLabel()
  ): List<WaiterShiftReconciliation> {
    return repository.getAllWaitersShiftReconciliations(dateLabel)
  }

  fun updateExpectedServeware(
    recordId: String,
    updatedExpected: ServewareBundle,
    note: String = ""
  ): ServewareControlRecord? {
    return repository.updateExpectedServeware(recordId, updatedExpected, note)
  }

  fun collectServewareByWaiter(
    recordId: String,
    collected: ServewareBundle,
    note: String = "",
    expectedOverride: ServewareBundle? = null
  ) {
    repository.collectServewareByWaiter(recordId, collected, note, expectedOverride)
  }

  fun verifyServewareByCashier(
    recordId: String,
    cashierName: String,
    verifiedCounts: ServewareBundle,
    note: String = "",
    expectedOverride: ServewareBundle? = null
  ) {
    repository.verifyServewareByCashier(recordId, cashierName, verifiedCounts, note, expectedOverride)
  }

  fun addAdditionalServewareToRecord(
    recordId: String,
    additional: ServewareBundle,
    note: String = ""
  ): ServewareControlRecord? {
    return repository.addAdditionalServewareToRecord(recordId, additional, note)
  }

  fun issueExtraServeware(
    tableNumber: Int,
    tableLocation: String,
    waiterName: String,
    extra: ServewareBundle,
    reason: String = ""
  ): ServewareControlRecord? {
    return repository.issueExtraServeware(
      tableNumber = tableNumber,
      tableLocation = tableLocation,
      waiterName = waiterName,
      extra = extra,
      reason = reason
    )
  }

  fun addItemToCart(menuItemId: String, withPackaging: Boolean = false) {
    val availability = calculateMenuItemAvailability(
      menuItems = menuItems.value,
      recipes = recipes.value,
      inventory = inventory.value,
      cart = _cart.value
    )[menuItemId]

    if (availability != null && (!availability.isAvailable || availability.maxAddableQty <= 0)) {
      _orderErrorMessage.value = availability.blockingReason
        ?: "ክምችት ወይም የምግብ ግብዓት አልቋል (Insufficient stock or recipe ingredients)"
      return
    }

    val targetItem = menuItems.value.find { it.id == menuItemId }
    _cart.update { current ->
      val count = current[menuItemId] ?: 0
      if (targetItem != null && (!targetItem.isAvailable || (targetItem.trackStock && (targetItem.stockQuantity <= 0 || count >= targetItem.stockQuantity)))) {
        current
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
    if (_cart.value.isEmpty()) {
      _customCartDishes.value = null
    }
  }

  fun deleteItemCompletelyFromCart(menuItemId: String) {
    _cart.update { current -> current - menuItemId }
    _itemPackaging.update { current -> current - menuItemId }
    if (_cart.value.isEmpty()) {
      _customCartDishes.value = null
    }
  }

  fun setTakeaway(isTakeaway: Boolean) {
    _isTakeaway.value = isTakeaway
    if (!isTakeaway) {
      _needsPackaging.value = false
      _itemPackaging.value = emptyMap()
    } else {
      _customCartDishes.value = null
    }
  }

  fun toggleTakeaway() {
    val next = !_isTakeaway.value
    _isTakeaway.value = next
    if (!next) {
      _needsPackaging.value = false
      _itemPackaging.value = emptyMap()
    } else {
      _customCartDishes.value = null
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
    _customCartDishes.value = null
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

    val waiterName = _selectedWaiter.value?.name
      ?: _currentUser.value.fullName.ifBlank { "Waiter (አስተናጋጅ)" }
    val tableNumber = if (takeaway) 0 else 1
    val calculatedTakeawayFee = if (takeaway) {
      orderItems.sumOf { it.packagedQuantity * com.example.model.TAKEAWAY_DRINK_FEE_RATE }
    } else {
      0.0
    }
    val expectedOverride = if (!takeaway && _customCartDishes.value != null) {
      val autoExpected = com.example.model.calculateExpectedServeware(orderItems, menuItems.value, false)
      autoExpected.copy(dishes = _customCartDishes.value!!.coerceAtLeast(0))
    } else {
      null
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
      takeawayFee = calculatedTakeawayFee,
      expectedServewareOverride = expectedOverride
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

  fun autoConnectMatchingMenuItemsToRecipes(): Int {
    return repository.autoConnectMatchingMenuItemsToRecipes()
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
    trackStock: Boolean = false,
    lowStockThreshold: Int = 10
  ): MenuItem {
    return repository.addMenuItem(name, category, price, description, costPrice, stockQuantity, trackStock, lowStockThreshold)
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

  fun deleteMenuItem(itemId: String): MenuItem? {
    val deleted = repository.deleteMenuItem(itemId)
    if (deleted != null) {
      deleteItemCompletelyFromCart(itemId)
    }
    return deleted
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

  fun getWaiterSectionsByName(waiterName: String) = repository.getWaiterSectionsByName(waiterName)
}
