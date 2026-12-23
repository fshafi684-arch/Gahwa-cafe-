package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Base64
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.model.BankDepositRecord
import com.example.model.CafeOrder
import com.example.model.CloudSyncStatus
import com.example.model.InventoryItem
import com.example.model.MenuItem
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.ServewareBundle
import com.example.model.ServewareControlRecord
import com.example.model.ServewareStatus
import com.example.model.WaiterShiftReconciliation
import java.security.MessageDigest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.example.model.APPROVAL_STATUS_APPROVED
import com.example.model.APPROVAL_STATUS_PENDING
import com.example.model.INVITE_STATUS_UNUSED
import com.example.model.INVITE_STATUS_USED
import com.example.model.StaffInviteCode
import com.example.model.isValidCafeCode
import com.example.model.isValidStaffInviteCode
import com.example.model.normalizeCafeCode
import com.example.model.normalizeStaffInviteCode
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

data class RemoteStaffAccount(
  val id: String,
  val staffUid: String,
  val fullName: String,
  val email: String,
  val phone: String,
  val role: String,
  val isManager: Boolean,
  val approvalStatus: String,
  val cafeId: String = "",
  val cafeName: String = ""
)

data class RemoteCafeWorkspace(
  val cafeId: String,
  val cafeName: String,
  val managerUid: String
)

private data class CurrentUserCloudContext(
  val uid: String,
  val cafeId: String,
  val cafeName: String,
  val role: String,
  val isManager: Boolean,
  val approvalStatus: String
)

class FirebaseSyncService(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _syncStatus = MutableStateFlow(CloudSyncStatus.LOCAL_ONLY)
  val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

  private val _syncMessage = MutableStateFlow("Offline Mode • ከመስመር ውጪ")
  val syncMessage: StateFlow<String> = _syncMessage.asStateFlow()

  private val _lastSyncedTime = MutableStateFlow<Long?>(null)
  val lastSyncedTime: StateFlow<Long?> = _lastSyncedTime.asStateFlow()

  private val _currentUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
  val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

  private val _connectedProjectId = MutableStateFlow<String?>("gen-lang-client-0296584183")
  val connectedProjectId: StateFlow<String?> = _connectedProjectId.asStateFlow()

  @Volatile private var activeCafeIdOverride: String = ""
  @Volatile private var activeCafeNameOverride: String = ""
  @Volatile private var lastResolvedUid: String = ""
  @Volatile private var lastResolvedEmail: String = ""
  @Volatile private var cachedUserCloudContext: CurrentUserCloudContext? = null

  private var ordersListener: ListenerRegistration? = null
  private var ordersListenerIsManagerScope: Boolean? = null
  private var ordersListenerCafeId: String? = null
  private var ordersCallback: ((List<CafeOrder>) -> Unit)? = null
  private var orderSyncedCallback: ((String) -> Unit)? = null
  private val orderOwnerUids = ConcurrentHashMap<String, String>()

  private var bankDepositsListener: ListenerRegistration? = null
  private var bankDepositsListenerIsManagerScope: Boolean? = null
  private var bankDepositsListenerCafeId: String? = null
  private var bankDepositsCallback: ((List<BankDepositRecord>) -> Unit)? = null

  private var servewareListener: ListenerRegistration? = null
  private var servewareListenerWideScope: Boolean? = null
  private var servewareListenerCafeId: String? = null
  private var servewareCallback: ((List<ServewareControlRecord>) -> Unit)? = null
  private val servewareOwnerUids = ConcurrentHashMap<String, String>()

  private var shiftReconListener: ListenerRegistration? = null
  private var shiftReconListenerWideScope: Boolean? = null
  private var shiftReconListenerCafeId: String? = null
  private var shiftReconCallback: ((List<WaiterShiftReconciliation>) -> Unit)? = null
  private val shiftReconOwnerUids = ConcurrentHashMap<String, String>()

  private var menuItemsListener: ListenerRegistration? = null
  private var menuItemsListenerCafeId: String? = null
  private var menuItemsCallback: ((List<MenuItem>) -> Unit)? = null

  private var inventoryListener: ListenerRegistration? = null
  private var inventoryListenerCafeId: String? = null
  private var inventoryCallback: ((List<InventoryItem>) -> Unit)? = null

  private var staffListener: ListenerRegistration? = null
  private var staffListenerCafeId: String? = null
  private var staffCallback: ((List<RemoteStaffAccount>) -> Unit)? = null
  private var staffInvitesListener: ListenerRegistration? = null
  private var staffInvitesListenerCafeId: String? = null
  private var staffInvitesCallback: ((List<StaffInviteCode>) -> Unit)? = null
  private var authConnectedCallback: (() -> Unit)? = null

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  init {
    auth.addAuthStateListener { firebaseAuth ->
      val user = firebaseAuth.currentUser
      _currentUser.value = user
      if (user != null) {
        _syncStatus.value = CloudSyncStatus.CONNECTED
        _syncMessage.value = "Synced • ${user.displayName ?: user.email ?: "Staff"}"
        attachOrdersListenerIfAuthenticated()
        attachBankDepositsListenerIfAuthenticated()
        attachServewareListenerIfAuthenticated()
        attachShiftReconciliationsListenerIfAuthenticated()
        attachMenuItemsListenerIfAuthenticated()
        attachInventoryListenerIfAuthenticated()
        scope.launch {
          authConnectedCallback?.invoke()
        }
        attachStaffListenerIfApprovedManager()
        attachStaffInvitesListenerIfApprovedManager()
      } else {
        lastResolvedUid = ""
        lastResolvedEmail = ""
        cachedUserCloudContext = null
        _syncStatus.value = CloudSyncStatus.LOCAL_ONLY
        _syncMessage.value = "Sign in to sync • ለማገናኘት ይግቡ"
        stopRealtimeSync()
      }
    }
  }

  fun attemptAutoSignIn(context: Context) {
    if (auth.currentUser != null) {
      attachOrdersListenerIfAuthenticated()
      return
    }
    val appContext = context.applicationContext
    val clientId = try {
      appContext.getString(R.string.default_web_client_id)
    } catch (e: Exception) {
      return
    }

    scope.launch {
      try {
        val credentialManager = CredentialManager.create(appContext)
        val googleIdOption = GetGoogleIdOption.Builder()
          .setFilterByAuthorizedAccounts(true)
          .setServerClientId(clientId)
          .setAutoSelectEnabled(true)
          .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val result = credentialManager.getCredential(appContext, request)
        val credential = result.credential
        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
          val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
          val googleIdToken = googleCred.idToken
          val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
          val authResult = auth.signInWithCredential(authCredential).await()
          val firebaseUser = authResult.user ?: auth.currentUser
          val resolvedEmail = resolveGoogleAccountEmail(
            firebaseUserEmail = firebaseUser?.email,
            providerEmails = firebaseUser?.providerData?.map { it.email }.orEmpty(),
            additionalProfileEmail = authResult.additionalUserInfo?.profile?.get("email") as? String,
            credentialId = googleCred.id,
            idToken = googleIdToken
          )
          if (firebaseUser != null && resolvedEmail.isNotBlank()) {
            lastResolvedUid = firebaseUser.uid
            lastResolvedEmail = resolvedEmail
          }
          Log.i(TAG, "Silent auto-sign-in succeeded")
        }
      } catch (e: Exception) {
        Log.d(TAG, "Silent auto-sign-in not available: ${e.message}")
      }
    }
  }

  private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

  fun signInWithGoogle(
    context: Context,
    onSuccess: (email: String, displayName: String) -> Unit,
    onError: (String) -> Unit,
    coroutineScope: CoroutineScope
  ) {
    val activity = context.findActivity()
    if (activity == null) {
      onError("Unable to launch Google Sign-In from current context")
      return
    }
    val clientId = try {
      activity.getString(R.string.default_web_client_id)
    } catch (e: Exception) {
      onError("Google Sign-In configuration missing: default_web_client_id not found")
      return
    }

    val credentialManager = CredentialManager.create(activity)
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

    coroutineScope.launch {
      try {
        val result = credentialManager.getCredential(activity, request)
        val credential = result.credential
        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
          val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
          val googleIdToken = googleCred.idToken
          val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
          val authResult = auth.signInWithCredential(authCredential).await()
          val firebaseUser = authResult.user ?: auth.currentUser
          val email = resolveGoogleAccountEmail(
            firebaseUserEmail = firebaseUser?.email,
            providerEmails = firebaseUser?.providerData?.map { it.email }.orEmpty(),
            additionalProfileEmail = authResult.additionalUserInfo?.profile?.get("email") as? String,
            credentialId = googleCred.id,
            idToken = googleIdToken
          )
          val displayName = resolveGoogleDisplayName(
            firebaseDisplayName = firebaseUser?.displayName,
            providerNames = firebaseUser?.providerData?.map { it.displayName }.orEmpty(),
            additionalProfileName = authResult.additionalUserInfo?.profile?.get("name") as? String,
            credentialDisplayName = googleCred.displayName,
            idToken = googleIdToken
          )
          if (email.isBlank()) {
            Log.w(
              TAG,
              "Google sign-in completed for uid=${firebaseUser?.uid}, but no email claim was present in FirebaseUser, providerData, additionalUserInfo, credentialId, or JWT."
            )
            auth.signOut()
            onError("Google account email not available")
            return@launch
          }
          if (firebaseUser != null) {
            lastResolvedUid = firebaseUser.uid
            lastResolvedEmail = email
          }
          _syncStatus.value = CloudSyncStatus.CONNECTED
          _syncMessage.value = "Google Authentication Successful"
          onSuccess(email, displayName)
        } else {
          onError("Unexpected credential format received")
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: GetCredentialCancellationException) {
        Log.w(TAG, "Google Sign-In was cancelled by user: ${e.message}")
        onError("Sign-in cancelled")
      } catch (e: Exception) {
        Log.e(TAG, "Google Sign-In failed", e)
        onError(e.localizedMessage ?: "Google sign-in failed")
      }
    }
  }

  fun signOut(
    context: Context,
    onComplete: () -> Unit,
    coroutineScope: CoroutineScope
  ) {
    auth.signOut()
    clearActiveCafeContext()
    val credentialManager = CredentialManager.create(context)
    coroutineScope.launch {
      try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w(TAG, "Failed clearing credential state: ${e.message}")
      } finally {
        _syncStatus.value = CloudSyncStatus.LOCAL_ONLY
        _syncMessage.value = "Signed out • ወጥተዋል"
        onComplete()
      }
    }
  }

  fun setActiveCafeContext(cafeId: String, cafeName: String = "") {
    val cleanId = normalizeCafeCode(cafeId)
    if (cleanId.isNotBlank()) {
      activeCafeIdOverride = cleanId
    }
    if (cafeName.isNotBlank()) {
      activeCafeNameOverride = cafeName.trim().take(100)
    }
  }

  fun clearActiveCafeContext() {
    activeCafeIdOverride = ""
    activeCafeNameOverride = ""
    lastResolvedUid = ""
    lastResolvedEmail = ""
    cachedUserCloudContext = null
    orderOwnerUids.clear()
    servewareOwnerUids.clear()
    shiftReconOwnerUids.clear()
  }

  fun setOnOrderSyncedListener(onOrderSynced: (String) -> Unit) {
    orderSyncedCallback = onOrderSynced
  }

  private fun isCashierRoleString(role: String): Boolean =
    role.contains("Cashier", ignoreCase = true) || role.contains("ካሼር") || role.contains("ገንዘብ ያዥ")

  private fun isChefRoleString(role: String): Boolean =
    role.contains("Chef", ignoreCase = true) || role.contains("Kitchen", ignoreCase = true) ||
      role.contains("Barista", ignoreCase = true) || role.contains("ሼፍ") || role.contains("ማብሰያ")

  private suspend fun fetchCurrentUserCloudContext(uid: String): CurrentUserCloudContext? {
    return try {
      val userSnap = db.collection(COLLECTION_USERS).document(uid).get().await()
      if (!userSnap.exists()) return null
      val cafeId = userSnap.getString("cafeId")?.let(::normalizeCafeCode).orEmpty()
      if (cafeId.isBlank()) return null
      val cafeName = userSnap.getString("cafeName").orEmpty()
      activeCafeIdOverride = cafeId
      if (cafeName.isNotBlank()) {
        activeCafeNameOverride = cafeName
      }
      CurrentUserCloudContext(
        uid = uid,
        cafeId = cafeId,
        cafeName = cafeName,
        role = userSnap.getString("role").orEmpty(),
        isManager = userSnap.getBoolean("isManager") == true,
        approvalStatus = userSnap.getString("approvalStatus") ?: APPROVAL_STATUS_PENDING
      ).also { cachedUserCloudContext = it }
    } catch (_: Exception) {
      null
    }
  }

  private fun resolveEffectiveCafeId(ctx: CurrentUserCloudContext?): String {
    return ctx?.cafeId?.takeIf { it.isNotBlank() } ?: activeCafeIdOverride
  }

  private suspend fun resolveWriteCafeId(uid: String): String {
    val overrideId = activeCafeIdOverride.takeIf { isValidCafeCode(it) }
    if (overrideId != null) return overrideId
    return fetchCurrentUserCloudContext(uid)?.cafeId.orEmpty()
  }

  fun refreshCloudListenersForCurrentRole() {
    attachOrdersListenerIfAuthenticated(forceRefresh = true)
    attachBankDepositsListenerIfAuthenticated(forceRefresh = true)
    attachServewareListenerIfAuthenticated(forceRefresh = true)
    attachShiftReconciliationsListenerIfAuthenticated(forceRefresh = true)
    attachMenuItemsListenerIfAuthenticated(forceRefresh = true)
    attachInventoryListenerIfAuthenticated(forceRefresh = true)
    attachStaffListenerIfApprovedManager()
  }

  fun syncOrder(order: CafeOrder) {
    val uid = auth.currentUser?.uid ?: return
    scope.launch {
      try {
        val cafeId = resolveWriteCafeId(uid)
        if (!isValidCafeCode(cafeId)) {
          Log.w(TAG, "Skipped order sync for ${order.id}: active cafeId not yet resolved")
          return@launch
        }
        val docRef = db.collection(COLLECTION_ORDERS).document(order.id)
        val resolvedOwnerUid = orderOwnerUids[order.id]?.takeIf { it.isNotBlank() } ?: run {
          val existingOwner = try {
            val snap = docRef.get().await()
            if (snap.exists()) snap.getString("userId") else null
          } catch (_: Exception) {
            null
          }
          existingOwner?.takeIf { it.isNotBlank() } ?: uid
        }

        val orderMap = hashMapOf<String, Any>(
          "id" to order.id,
          "cafeId" to cafeId,
          "orderNumber" to order.orderNumber,
          "tableNumber" to order.tableNumber,
          "tableLocation" to order.tableLocation.take(100),
          "waiterName" to order.waiterName.take(100),
          "status" to order.status.name,
          "totalAmount" to order.total.coerceAtLeast(0.0),
          "totalSalePrice" to order.total.coerceAtLeast(0.0),
          "cogs" to order.totalCost.coerceAtLeast(0.0),
          "netProfit" to order.grossProfit,
          "isTakeaway" to order.isTakeaway,
          "takeawayFee" to order.takeawayFee.coerceAtLeast(0.0),
          "paymentStatus" to order.paymentStatus.name,
          "cashierVerified" to order.cashierVerified,
          "timestamp" to order.timestamp.coerceAtLeast(0L),
          "userId" to resolvedOwnerUid,
          "updatedAt" to FieldValue.serverTimestamp(),
          "items" to order.items.take(200).map { item ->
            hashMapOf(
              "menuItemId" to item.menuItemId,
              "name" to item.name,
              "quantity" to item.quantity,
              "unitPrice" to item.unitPrice,
              "unitCost" to item.unitCost,
              "isPackaged" to item.isPackaged,
              "packagedQuantity" to item.packagedQuantity
            )
          }
        )
        order.paymentMethod?.let { orderMap["paymentMethod"] = it.name }
        order.amountTendered?.let { if (it >= 0.0) orderMap["amountTendered"] = it }
        order.changeGiven?.let { if (it >= 0.0) orderMap["changeGiven"] = it }
        order.transactionRef?.takeIf { it.isNotBlank() }?.let { orderMap["transactionRef"] = it.take(120) }
        order.bankTransferRef?.takeIf { it.isNotBlank() }?.let { orderMap["bankTransferRef"] = it.take(120) }
        order.paidAt?.let { if (it >= 0L) orderMap["paidAt"] = it }
        order.cashierVerifiedBy?.takeIf { it.isNotBlank() }?.let { orderMap["cashierVerifiedBy"] = it.take(100) }
        order.cashierVerifiedAt?.let { if (it >= 0L) orderMap["cashierVerifiedAt"] = it }
        order.cashierVerificationMethod?.let { orderMap["cashierVerificationMethod"] = it.name }
        order.cashierNote?.takeIf { it.isNotBlank() }?.let { orderMap["cashierNote"] = it.take(300) }

        docRef.set(orderMap, SetOptions.merge()).await()
        orderOwnerUids[order.id] = resolvedOwnerUid
        _lastSyncedTime.value = System.currentTimeMillis()
        orderSyncedCallback?.invoke(order.id)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_ORDERS/${order.id}")
        Log.e(TAG, "Failed to sync order ${order.id} to Firestore", e)
      }
    }
  }

  fun deleteOrderFromFirestore(orderId: String) {
    if (auth.currentUser == null || orderId.isBlank()) return
    scope.launch {
      try {
        db.collection(COLLECTION_ORDERS).document(orderId).delete().await()
        orderOwnerUids.remove(orderId)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_ORDERS/$orderId")
      }
    }
  }

  fun syncBankDeposit(deposit: BankDepositRecord) {
    val uid = auth.currentUser?.uid ?: return
    scope.launch {
      try {
        val cafeId = resolveWriteCafeId(uid)
        if (!isValidCafeCode(cafeId)) {
          Log.w(TAG, "Skipped bank deposit sync for ${deposit.id}: active cafeId not yet resolved")
          return@launch
        }
        val docRef = db.collection(COLLECTION_BANK_DEPOSITS).document(deposit.id)
        val existingSnap = try {
          docRef.get().await()
        } catch (_: Exception) {
          null
        }
        val payload = hashMapOf<String, Any>(
          "id" to deposit.id,
          "cafeId" to cafeId,
          "userId" to (existingSnap?.takeIf { it.exists() }?.getString("userId") ?: uid),
          "timestamp" to deposit.timestamp.coerceAtLeast(0L),
          "amount" to deposit.amount.coerceAtLeast(0.0),
          "bankName" to deposit.bankName.ifBlank { "Bank" }.take(120),
          "accountNumber" to deposit.accountNumber.take(80),
          "referenceNumber" to deposit.referenceNumber.take(120),
          "cashierName" to deposit.cashierName.ifBlank { "Cashier" }.take(100),
          "createdAt" to (existingSnap?.takeIf { it.exists() }?.get("createdAt") ?: FieldValue.serverTimestamp()),
          "updatedAt" to FieldValue.serverTimestamp()
        )
        deposit.note?.takeIf { it.isNotBlank() }?.let { payload["note"] = it.take(300) }
        docRef.set(payload, SetOptions.merge()).await()
        _lastSyncedTime.value = System.currentTimeMillis()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_BANK_DEPOSITS/${deposit.id}")
      }
    }
  }

  fun startRealtimeOrdersSync(onOrdersReceived: (List<CafeOrder>) -> Unit) {
    ordersCallback = onOrdersReceived
    attachOrdersListenerIfAuthenticated()
  }

  fun startRealtimeBankDepositsSync(onDepositsReceived: (List<BankDepositRecord>) -> Unit) {
    bankDepositsCallback = onDepositsReceived
    attachBankDepositsListenerIfAuthenticated()
  }

  fun refreshOrdersFromCloud(onComplete: ((Int) -> Unit)? = null) {
    val callback = ordersCallback
    val uid = auth.currentUser?.uid
    if (uid == null) {
      onComplete?.invoke(0)
      return
    }
    attachOrdersListenerIfAuthenticated(forceRefresh = true)
    scope.launch {
      try {
        val userCtx = fetchCurrentUserCloudContext(uid)
        val cafeId = resolveEffectiveCafeId(userCtx)
        if (cafeId.isBlank()) {
          onComplete?.invoke(0)
          return@launch
        }
        val isWideOrdersScope = userCtx != null &&
          userCtx.approvalStatus == APPROVAL_STATUS_APPROVED &&
          (userCtx.isManager || isCashierRoleString(userCtx.role) || isChefRoleString(userCtx.role))
        val query = if (isWideOrdersScope) {
          db.collection(COLLECTION_ORDERS).whereEqualTo("cafeId", cafeId)
        } else {
          db.collection(COLLECTION_ORDERS).whereEqualTo("userId", uid)
        }
        val snapshot = query.get().await()
        val orders = snapshot.documents.mapNotNull { doc -> parseOrderDocument(doc, cafeId) }
        if (orders.isNotEmpty() && callback != null) {
          callback(orders)
        }
        onComplete?.invoke(orders.size)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Manual orders refresh failed: ${e.message}")
        onComplete?.invoke(0)
      }
    }
  }

  private fun parseOrderDocument(doc: com.google.firebase.firestore.DocumentSnapshot, cafeId: String): CafeOrder? {
    return try {
      val docCafe = doc.getString("cafeId")?.let(::normalizeCafeCode).orEmpty()
      if (docCafe.isNotBlank() && !docCafe.equals(cafeId, ignoreCase = true)) return null
      val id = doc.getString("id")?.ifBlank { doc.id } ?: doc.id
      doc.getString("userId")?.takeIf { it.isNotBlank() }?.let { owner ->
        orderOwnerUids[id] = owner
      }
      val orderNumber = (doc.get("orderNumber") as? Number)?.toInt() ?: 100
      val tableNumber = (doc.get("tableNumber") as? Number)?.toInt() ?: 1
      val tableLocation = doc.getString("tableLocation") ?: "Main room"
      val waiterName = doc.getString("waiterName") ?: "Staff"
      val statusStr = doc.getString("status") ?: "PREPARING"
      val status = OrderStatus.entries.firstOrNull { it.name == statusStr } ?: OrderStatus.PREPARING
      val totalAmount = (doc.get("totalSalePrice") as? Number)?.toDouble()
        ?: (doc.get("totalAmount") as? Number)?.toDouble()
        ?: 0.0
      val cogs = (doc.get("cogs") as? Number)?.toDouble() ?: 0.0
      val netProfit = (doc.get("netProfit") as? Number)?.toDouble() ?: 0.0
      val isTakeaway = doc.getBoolean("isTakeaway") ?: false
      val takeawayFee = (doc.get("takeawayFee") as? Number)?.toDouble() ?: 0.0
      val paymentStatusStr = doc.getString("paymentStatus") ?: "PENDING"
      val paymentStatus = PaymentStatus.entries.firstOrNull { it.name == paymentStatusStr } ?: PaymentStatus.PENDING
      val paymentMethodStr = doc.getString("paymentMethod")
      val paymentMethod = paymentMethodStr?.let { raw ->
        PaymentMethod.entries.firstOrNull { it.name == raw }
      }
      val amountTendered = (doc.get("amountTendered") as? Number)?.toDouble()
      val changeGiven = (doc.get("changeGiven") as? Number)?.toDouble()
      val transactionRef = doc.getString("transactionRef")
      val bankTransferRef = doc.getString("bankTransferRef")
      val paidAt = (doc.get("paidAt") as? Number)?.toLong()
      val cashierVerified = doc.getBoolean("cashierVerified") ?: false
      val cashierVerifiedBy = doc.getString("cashierVerifiedBy")
      val cashierVerifiedAt = (doc.get("cashierVerifiedAt") as? Number)?.toLong()
      val cashierVerMethodStr = doc.getString("cashierVerificationMethod")
      val cashierVerificationMethod = cashierVerMethodStr?.let { raw ->
        PaymentMethod.entries.firstOrNull { it.name == raw }
      }
      val cashierNote = doc.getString("cashierNote")
      val timestamp = (doc.get("timestamp") as? Number)?.toLong() ?: System.currentTimeMillis()

      val itemsList = (doc.get("items") as? List<*>)?.mapNotNull { itemRaw ->
        val itemMap = itemRaw as? Map<*, *> ?: return@mapNotNull null
        val menuItemId = itemMap["menuItemId"] as? String ?: ""
        val name = itemMap["name"] as? String ?: "Item"
        val quantity = (itemMap["quantity"] as? Number)?.toInt() ?: 1
        val unitPrice = (itemMap["unitPrice"] as? Number)?.toDouble() ?: 0.0
        val unitCost = (itemMap["unitCost"] as? Number)?.toDouble() ?: 0.0
        val isPackaged = itemMap["isPackaged"] as? Boolean ?: false
        val packagedQuantity = (itemMap["packagedQuantity"] as? Number)?.toInt() ?: 0
        com.example.model.OrderItem(
          menuItemId = menuItemId,
          name = name,
          quantity = quantity,
          unitPrice = unitPrice,
          unitCost = unitCost,
          isPackaged = isPackaged,
          packagedQuantity = packagedQuantity
        )
      } ?: emptyList()

      CafeOrder(
        id = id,
        orderNumber = orderNumber,
        tableNumber = tableNumber,
        tableLocation = tableLocation,
        waiterName = waiterName,
        timeAgo = "just now",
        items = itemsList,
        status = status,
        timestamp = timestamp,
        isTakeaway = isTakeaway,
        takeawayFee = takeawayFee,
        paymentStatus = paymentStatus,
        paymentMethod = paymentMethod,
        amountTendered = amountTendered,
        changeGiven = changeGiven,
        transactionRef = transactionRef,
        paidAt = paidAt,
        cashierVerified = cashierVerified,
        cashierVerifiedBy = cashierVerifiedBy,
        cashierVerifiedAt = cashierVerifiedAt,
        cashierVerificationMethod = cashierVerificationMethod,
        cashierNote = cashierNote,
        bankTransferRef = bankTransferRef,
        isSyncedToCloud = true,
        syncPending = false,
        totalSalePrice = totalAmount,
        cogs = cogs,
        netProfit = netProfit
      )
    } catch (_: Exception) {
      null
    }
  }

  private fun attachOrdersListenerIfAuthenticated(forceRefresh: Boolean = false) {
    val callback = ordersCallback ?: return
    val uid = auth.currentUser?.uid
    if (uid == null) {
      Log.d(TAG, "Orders sync deferred: User not authenticated with Google yet.")
      return
    }

    scope.launch {
      val userCtx = fetchCurrentUserCloudContext(uid) ?: return@launch
      val cafeId = userCtx.cafeId
      val isWideOrdersScope = userCtx.approvalStatus == APPROVAL_STATUS_APPROVED &&
        (userCtx.isManager || isCashierRoleString(userCtx.role) || isChefRoleString(userCtx.role))
      if (auth.currentUser?.uid != uid) return@launch
      if (!forceRefresh &&
        ordersListener != null &&
        ordersListenerCafeId?.equals(cafeId, ignoreCase = true) == true &&
        ordersListenerIsManagerScope == isWideOrdersScope
      ) {
        return@launch
      }
      ordersListener?.remove()
      ordersListener = null

      try {
        val query = if (isWideOrdersScope) {
          // Approved Manager, Cashier, and Chef/Kitchen receive all orders for THIS cafe live across devices
          db.collection(COLLECTION_ORDERS).whereEqualTo("cafeId", cafeId)
        } else {
          db.collection(COLLECTION_ORDERS).whereEqualTo("userId", uid)
        }
        ordersListenerIsManagerScope = isWideOrdersScope
        ordersListenerCafeId = cafeId
        ordersListener = query.addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, COLLECTION_ORDERS)
            if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
              Log.w(TAG, "Firestore orders listener paused (authentication required): ${error.message}")
              ordersListener?.remove()
              ordersListener = null
              ordersListenerIsManagerScope = null
              ordersListenerCafeId = null
            } else {
              Log.e(TAG, "Firestore orders listener failed: ${error.message}")
            }
            return@addSnapshotListener
          }
          if (snapshot != null) {
            val orders = snapshot.documents.mapNotNull { doc -> parseOrderDocument(doc, cafeId) }
            if (orders.isNotEmpty()) {
              callback(orders)
            }
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Error attaching Firestore orders listener", e)
      }
    }
  }

  private fun attachBankDepositsListenerIfAuthenticated(forceRefresh: Boolean = false) {
    val callback = bankDepositsCallback ?: return
    val uid = auth.currentUser?.uid ?: return

    scope.launch {
      val userCtx = fetchCurrentUserCloudContext(uid) ?: return@launch
      val cafeId = userCtx.cafeId
      val isApprovedMgr = userCtx.approvalStatus == APPROVAL_STATUS_APPROVED && userCtx.isManager
      if (auth.currentUser?.uid != uid) return@launch
      if (bankDepositsListener != null &&
        bankDepositsListenerCafeId == cafeId &&
        (!forceRefresh || bankDepositsListenerIsManagerScope == isApprovedMgr)
      ) {
        return@launch
      }
      bankDepositsListener?.remove()
      bankDepositsListener = null

      try {
        val query = if (isApprovedMgr) {
          db.collection(COLLECTION_BANK_DEPOSITS).whereEqualTo("cafeId", cafeId)
        } else {
          db.collection(COLLECTION_BANK_DEPOSITS).whereEqualTo("userId", uid)
        }
        bankDepositsListenerIsManagerScope = isApprovedMgr
        bankDepositsListenerCafeId = cafeId
        bankDepositsListener = query.addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, COLLECTION_BANK_DEPOSITS)
            if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
              bankDepositsListener?.remove()
              bankDepositsListener = null
              bankDepositsListenerIsManagerScope = null
              bankDepositsListenerCafeId = null
            }
            return@addSnapshotListener
          }
          if (snapshot != null) {
            val deposits = snapshot.documents.mapNotNull { doc ->
              try {
                val docCafe = doc.getString("cafeId")?.let(::normalizeCafeCode).orEmpty()
                if (docCafe.isNotBlank() && docCafe != cafeId) return@mapNotNull null
                BankDepositRecord(
                  id = doc.getString("id")?.ifBlank { doc.id } ?: doc.id,
                  timestamp = (doc.get("timestamp") as? Number)?.toLong() ?: System.currentTimeMillis(),
                  amount = (doc.get("amount") as? Number)?.toDouble() ?: 0.0,
                  bankName = doc.getString("bankName") ?: "",
                  accountNumber = doc.getString("accountNumber") ?: "",
                  referenceNumber = doc.getString("referenceNumber") ?: "",
                  cashierName = doc.getString("cashierName") ?: "Cashier",
                  note = doc.getString("note")
                )
              } catch (_: Exception) {
                null
              }
            }
            if (deposits.isNotEmpty()) {
              callback(deposits)
            }
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Error attaching Firestore bank deposits listener", e)
      }
    }
  }

  fun syncServewareRecord(record: ServewareControlRecord) {
    val uid = auth.currentUser?.uid ?: return
    scope.launch {
      try {
        val cafeId = resolveWriteCafeId(uid)
        if (!isValidCafeCode(cafeId)) {
          Log.w(TAG, "Skipped serveware sync for ${record.id}: active cafeId not yet resolved")
          return@launch
        }
        val docRef = db.collection(COLLECTION_SERVEWARE_RECORDS).document(record.id)
        val resolvedOwnerUid = servewareOwnerUids[record.id]?.takeIf { it.isNotBlank() } ?: run {
          val existingOwner = try {
            val snap = docRef.get().await()
            if (snap.exists()) snap.getString("userId") else null
          } catch (_: Exception) {
            null
          }
          existingOwner?.takeIf { it.isNotBlank() } ?: uid
        }

        val payload = hashMapOf<String, Any>(
          "id" to record.id,
          "cafeId" to cafeId,
          "userId" to resolvedOwnerUid,
          "orderId" to record.orderId,
          "orderNumber" to record.orderNumber,
          "tableNumber" to record.tableNumber,
          "tableLocation" to record.tableLocation.take(100),
          "waiterName" to record.waiterName.take(100),
          "foodSummary" to record.foodSummary.take(500),
          "expectedDishes" to record.expected.dishes.coerceAtLeast(0),
          "expectedCups" to record.expected.cups.coerceAtLeast(0),
          "expectedForks" to record.expected.forks.coerceAtLeast(0),
          "expectedSpoons" to record.expected.spoons.coerceAtLeast(0),
          "expectedJuiceGlasses" to record.expected.juiceGlasses.coerceAtLeast(0),
          "waiterDishes" to record.waiterCollected.dishes.coerceAtLeast(0),
          "waiterCups" to record.waiterCollected.cups.coerceAtLeast(0),
          "waiterForks" to record.waiterCollected.forks.coerceAtLeast(0),
          "waiterSpoons" to record.waiterCollected.spoons.coerceAtLeast(0),
          "waiterJuiceGlasses" to record.waiterCollected.juiceGlasses.coerceAtLeast(0),
          "cashierDishes" to record.cashierVerifiedCounts.dishes.coerceAtLeast(0),
          "cashierCups" to record.cashierVerifiedCounts.cups.coerceAtLeast(0),
          "cashierForks" to record.cashierVerifiedCounts.forks.coerceAtLeast(0),
          "cashierSpoons" to record.cashierVerifiedCounts.spoons.coerceAtLeast(0),
          "cashierJuiceGlasses" to record.cashierVerifiedCounts.juiceGlasses.coerceAtLeast(0),
          "status" to record.status.name,
          "createdAt" to record.createdAt.coerceAtLeast(0L),
          "waiterNote" to record.waiterNote.take(300),
          "cashierNote" to record.cashierNote.take(300),
          "updatedAt" to FieldValue.serverTimestamp()
        )
        record.collectedByWaiterAt?.let { if (it >= 0L) payload["collectedByWaiterAt"] = it }
        record.verifiedByCashierName?.takeIf { it.isNotBlank() }?.let { payload["verifiedByCashierName"] = it.take(100) }
        record.verifiedAt?.let { if (it >= 0L) payload["verifiedAt"] = it }

        docRef.set(payload, SetOptions.merge()).await()
        servewareOwnerUids[record.id] = resolvedOwnerUid
        _lastSyncedTime.value = System.currentTimeMillis()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_SERVEWARE_RECORDS/${record.id}")
      }
    }
  }

  fun deleteServewareRecordFromFirestore(recordId: String) {
    if (auth.currentUser == null || recordId.isBlank()) return
    scope.launch {
      try {
        db.collection(COLLECTION_SERVEWARE_RECORDS).document(recordId).delete().await()
        servewareOwnerUids.remove(recordId)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_SERVEWARE_RECORDS/$recordId")
      }
    }
  }

  fun syncShiftReconciliation(
    recon: WaiterShiftReconciliation,
    onResult: ((com.example.model.ShiftReconciliationSyncState) -> Unit)? = null
  ) {
    val uid = auth.currentUser?.uid
    if (uid == null) {
      onResult?.invoke(com.example.model.ShiftReconciliationSyncState.PENDING_RETRY)
      return
    }
    scope.launch {
      try {
        val cafeId = resolveWriteCafeId(uid)
        if (!isValidCafeCode(cafeId)) {
          Log.w(TAG, "Skipped shift reconciliation sync for ${recon.id}: active cafeId not yet resolved")
          onResult?.invoke(com.example.model.ShiftReconciliationSyncState.PENDING_RETRY)
          return@launch
        }
        onResult?.invoke(com.example.model.ShiftReconciliationSyncState.SYNCING)
        val docRef = db.collection(COLLECTION_SHIFT_RECONCILIATIONS).document(recon.id)
        val resolvedOwnerUid = shiftReconOwnerUids[recon.id]?.takeIf { it.isNotBlank() } ?: run {
          val existingOwner = try {
            val snap = docRef.get().await()
            if (snap.exists()) snap.getString("userId") else null
          } catch (_: Exception) {
            null
          }
          existingOwner?.takeIf { it.isNotBlank() } ?: uid
        }

        val payload = hashMapOf<String, Any>(
          "id" to recon.id,
          "cafeId" to cafeId,
          "userId" to resolvedOwnerUid,
          "waiterId" to recon.waiterId.ifBlank { recon.waiterName }.take(128),
          "waiterName" to recon.waiterName.ifBlank { "Waiter" }.take(100),
          "dateLabel" to recon.dateLabel.ifBlank { com.example.model.todayDateLabel() }.take(40),
          "totalOrders" to recon.totalOrders.coerceAtLeast(0),
          "totalRevenue" to recon.totalRevenue.coerceAtLeast(0.0),
          "cashOrdersCount" to recon.cashOrdersCount.coerceAtLeast(0),
          "cashRevenue" to recon.cashRevenue.coerceAtLeast(0.0),
          "telebirrOrdersCount" to recon.telebirrOrdersCount.coerceAtLeast(0),
          "telebirrRevenue" to recon.telebirrRevenue.coerceAtLeast(0.0),
          "cbeOrdersCount" to recon.cbeOrdersCount.coerceAtLeast(0),
          "cbeRevenue" to recon.cbeRevenue.coerceAtLeast(0.0),
          "takeawayFees" to recon.takeawayFees.coerceAtLeast(0.0),
          "unpaidOrdersCount" to recon.unpaidOrdersCount.coerceAtLeast(0),
          "unpaidRevenue" to recon.unpaidRevenue.coerceAtLeast(0.0),
          "countedCash" to recon.countedCash.coerceAtLeast(0.0),
          "discrepancy" to recon.discrepancy,
          "isSubmitted" to recon.isSubmitted,
          "note" to recon.note.take(300),
          "cashierVerified" to recon.cashierVerified,
          "collectedCashByCashier" to recon.collectedCashByCashier.coerceAtLeast(0.0),
          "verifiedDigitalAmount" to recon.verifiedDigitalAmount.coerceAtLeast(0.0),
          "cashierNote" to recon.cashierNote.take(300),
          "updatedAt" to FieldValue.serverTimestamp()
        )
        recon.submittedTimestamp?.let { if (it >= 0L) payload["submittedTimestamp"] = it }
        recon.cashierVerifiedBy?.takeIf { it.isNotBlank() }?.let { payload["cashierVerifiedBy"] = it.take(100) }
        recon.cashierVerifiedAt?.let { if (it >= 0L) payload["cashierVerifiedAt"] = it }

        docRef.set(payload, SetOptions.merge()).await()
        shiftReconOwnerUids[recon.id] = resolvedOwnerUid
        _lastSyncedTime.value = System.currentTimeMillis()
        onResult?.invoke(com.example.model.ShiftReconciliationSyncState.SYNCED)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_SHIFT_RECONCILIATIONS/${recon.id}")
        onResult?.invoke(com.example.model.ShiftReconciliationSyncState.ERROR)
      }
    }
  }

  fun startRealtimeServewareSync(onRecordsReceived: (List<ServewareControlRecord>) -> Unit) {
    servewareCallback = onRecordsReceived
    attachServewareListenerIfAuthenticated()
  }

  fun startRealtimeShiftReconciliationsSync(onReconsReceived: (List<WaiterShiftReconciliation>) -> Unit) {
    shiftReconCallback = onReconsReceived
    attachShiftReconciliationsListenerIfAuthenticated()
  }

  private fun attachServewareListenerIfAuthenticated(forceRefresh: Boolean = false) {
    val callback = servewareCallback ?: return
    val uid = auth.currentUser?.uid ?: return

    scope.launch {
      val userCtx = fetchCurrentUserCloudContext(uid) ?: return@launch
      val cafeId = userCtx.cafeId
      val wideScope = userCtx.approvalStatus == APPROVAL_STATUS_APPROVED &&
        (userCtx.isManager || isCashierRoleString(userCtx.role))
      if (auth.currentUser?.uid != uid) return@launch
      if (servewareListener != null &&
        servewareListenerCafeId == cafeId &&
        (!forceRefresh || servewareListenerWideScope == wideScope)
      ) {
        return@launch
      }
      servewareListener?.remove()
      servewareListener = null

      try {
        val query = if (wideScope) {
          db.collection(COLLECTION_SERVEWARE_RECORDS).whereEqualTo("cafeId", cafeId)
        } else {
          db.collection(COLLECTION_SERVEWARE_RECORDS).whereEqualTo("userId", uid)
        }
        servewareListenerWideScope = wideScope
        servewareListenerCafeId = cafeId
        servewareListener = query.addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, COLLECTION_SERVEWARE_RECORDS)
            if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
              servewareListener?.remove()
              servewareListener = null
              servewareListenerWideScope = null
              servewareListenerCafeId = null
            }
            return@addSnapshotListener
          }
          if (snapshot != null) {
            val records = snapshot.documents.mapNotNull { doc ->
              try {
                val docCafe = doc.getString("cafeId")?.let(::normalizeCafeCode).orEmpty()
                if (docCafe.isNotBlank() && docCafe != cafeId) return@mapNotNull null
                val id = doc.getString("id")?.ifBlank { doc.id } ?: doc.id
                doc.getString("userId")?.takeIf { it.isNotBlank() }?.let { servewareOwnerUids[id] = it }
                val statusStr = doc.getString("status") ?: ServewareStatus.ISSUED.name
                val status = ServewareStatus.entries.firstOrNull { it.name == statusStr } ?: ServewareStatus.ISSUED
                ServewareControlRecord(
                  id = id,
                  orderId = doc.getString("orderId") ?: "",
                  orderNumber = (doc.get("orderNumber") as? Number)?.toInt() ?: 0,
                  tableNumber = (doc.get("tableNumber") as? Number)?.toInt() ?: 1,
                  tableLocation = doc.getString("tableLocation") ?: "Main room",
                  waiterName = doc.getString("waiterName") ?: "Staff",
                  foodSummary = doc.getString("foodSummary") ?: "",
                  expected = ServewareBundle(
                    dishes = (doc.get("expectedDishes") as? Number)?.toInt() ?: 0,
                    cups = (doc.get("expectedCups") as? Number)?.toInt() ?: 0,
                    forks = (doc.get("expectedForks") as? Number)?.toInt() ?: 0,
                    spoons = (doc.get("expectedSpoons") as? Number)?.toInt() ?: 0,
                    juiceGlasses = (doc.get("expectedJuiceGlasses") as? Number)?.toInt() ?: 0
                  ),
                  waiterCollected = ServewareBundle(
                    dishes = (doc.get("waiterDishes") as? Number)?.toInt() ?: 0,
                    cups = (doc.get("waiterCups") as? Number)?.toInt() ?: 0,
                    forks = (doc.get("waiterForks") as? Number)?.toInt() ?: 0,
                    spoons = (doc.get("waiterSpoons") as? Number)?.toInt() ?: 0,
                    juiceGlasses = (doc.get("waiterJuiceGlasses") as? Number)?.toInt() ?: 0
                  ),
                  cashierVerifiedCounts = ServewareBundle(
                    dishes = (doc.get("cashierDishes") as? Number)?.toInt() ?: 0,
                    cups = (doc.get("cashierCups") as? Number)?.toInt() ?: 0,
                    forks = (doc.get("cashierForks") as? Number)?.toInt() ?: 0,
                    spoons = (doc.get("cashierSpoons") as? Number)?.toInt() ?: 0,
                    juiceGlasses = (doc.get("cashierJuiceGlasses") as? Number)?.toInt() ?: 0
                  ),
                  status = status,
                  createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: System.currentTimeMillis(),
                  collectedByWaiterAt = (doc.get("collectedByWaiterAt") as? Number)?.toLong(),
                  waiterNote = doc.getString("waiterNote") ?: "",
                  verifiedByCashierName = doc.getString("verifiedByCashierName"),
                  verifiedAt = (doc.get("verifiedAt") as? Number)?.toLong(),
                  cashierNote = doc.getString("cashierNote") ?: ""
                )
              } catch (_: Exception) {
                null
              }
            }
            if (records.isNotEmpty()) {
              callback(records)
            }
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Error attaching Firestore serveware listener", e)
      }
    }
  }

  private fun attachShiftReconciliationsListenerIfAuthenticated(forceRefresh: Boolean = false) {
    val callback = shiftReconCallback ?: return
    val uid = auth.currentUser?.uid ?: return

    scope.launch {
      val userCtx = fetchCurrentUserCloudContext(uid) ?: return@launch
      val cafeId = userCtx.cafeId
      val wideScope = userCtx.approvalStatus == APPROVAL_STATUS_APPROVED &&
        (userCtx.isManager || isCashierRoleString(userCtx.role))
      if (auth.currentUser?.uid != uid) return@launch
      if (shiftReconListener != null &&
        shiftReconListenerCafeId == cafeId &&
        (!forceRefresh || shiftReconListenerWideScope == wideScope)
      ) {
        return@launch
      }
      shiftReconListener?.remove()
      shiftReconListener = null

      try {
        val query = if (wideScope) {
          db.collection(COLLECTION_SHIFT_RECONCILIATIONS).whereEqualTo("cafeId", cafeId)
        } else {
          db.collection(COLLECTION_SHIFT_RECONCILIATIONS).whereEqualTo("userId", uid)
        }
        shiftReconListenerWideScope = wideScope
        shiftReconListenerCafeId = cafeId
        shiftReconListener = query.addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, COLLECTION_SHIFT_RECONCILIATIONS)
            if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
              shiftReconListener?.remove()
              shiftReconListener = null
              shiftReconListenerWideScope = null
              shiftReconListenerCafeId = null
            }
            return@addSnapshotListener
          }
          if (snapshot != null) {
            val recons = snapshot.documents.mapNotNull { doc ->
              try {
                val docCafe = doc.getString("cafeId")?.let(::normalizeCafeCode).orEmpty()
                if (docCafe.isNotBlank() && docCafe != cafeId) return@mapNotNull null
                val id = doc.getString("id")?.ifBlank { doc.id } ?: doc.id
                doc.getString("userId")?.takeIf { it.isNotBlank() }?.let { shiftReconOwnerUids[id] = it }
                val waiterName = doc.getString("waiterName") ?: return@mapNotNull null
                val submittedTs = (doc.get("submittedTimestamp") as? Number)?.toLong()
                val rawDateLabel = doc.getString("dateLabel")?.trim().orEmpty()
                val dateLabel = rawDateLabel.ifBlank {
                  submittedTs?.let { com.example.model.todayDateLabel(it) } ?: com.example.model.todayDateLabel()
                }
                WaiterShiftReconciliation(
                  waiterId = doc.getString("waiterId") ?: waiterName,
                  waiterName = waiterName,
                  dateLabel = dateLabel,
                  totalOrders = (doc.get("totalOrders") as? Number)?.toInt() ?: 0,
                  totalRevenue = (doc.get("totalRevenue") as? Number)?.toDouble() ?: 0.0,
                  cashOrdersCount = (doc.get("cashOrdersCount") as? Number)?.toInt() ?: 0,
                  cashRevenue = (doc.get("cashRevenue") as? Number)?.toDouble() ?: 0.0,
                  telebirrOrdersCount = (doc.get("telebirrOrdersCount") as? Number)?.toInt() ?: 0,
                  telebirrRevenue = (doc.get("telebirrRevenue") as? Number)?.toDouble() ?: 0.0,
                  cbeOrdersCount = (doc.get("cbeOrdersCount") as? Number)?.toInt() ?: 0,
                  cbeRevenue = (doc.get("cbeRevenue") as? Number)?.toDouble() ?: 0.0,
                  takeawayFees = (doc.get("takeawayFees") as? Number)?.toDouble() ?: 0.0,
                  unpaidOrdersCount = (doc.get("unpaidOrdersCount") as? Number)?.toInt() ?: 0,
                  unpaidRevenue = (doc.get("unpaidRevenue") as? Number)?.toDouble() ?: 0.0,
                  countedCash = (doc.get("countedCash") as? Number)?.toDouble() ?: 0.0,
                  discrepancy = (doc.get("discrepancy") as? Number)?.toDouble() ?: 0.0,
                  isSubmitted = doc.getBoolean("isSubmitted") ?: false,
                  submittedTimestamp = (doc.get("submittedTimestamp") as? Number)?.toLong(),
                  note = doc.getString("note") ?: "",
                  id = id,
                  cashierVerified = doc.getBoolean("cashierVerified") ?: false,
                  cashierVerifiedBy = doc.getString("cashierVerifiedBy"),
                  cashierVerifiedAt = (doc.get("cashierVerifiedAt") as? Number)?.toLong(),
                  collectedCashByCashier = (doc.get("collectedCashByCashier") as? Number)?.toDouble() ?: 0.0,
                  verifiedDigitalAmount = (doc.get("verifiedDigitalAmount") as? Number)?.toDouble() ?: 0.0,
                  cashierNote = doc.getString("cashierNote") ?: ""
                )
              } catch (_: Exception) {
                null
              }
            }
            if (recons.isNotEmpty()) {
              callback(recons)
            }
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Error attaching Firestore shift reconciliations listener", e)
      }
    }
  }

  fun stopRealtimeSync() {
    ordersListener?.remove()
    ordersListener = null
    ordersListenerIsManagerScope = null
    ordersListenerCafeId = null
    bankDepositsListener?.remove()
    bankDepositsListener = null
    bankDepositsListenerIsManagerScope = null
    bankDepositsListenerCafeId = null
    servewareListener?.remove()
    servewareListener = null
    servewareListenerWideScope = null
    servewareListenerCafeId = null
    shiftReconListener?.remove()
    shiftReconListener = null
    shiftReconListenerWideScope = null
    shiftReconListenerCafeId = null
    menuItemsListener?.remove()
    menuItemsListener = null
    menuItemsListenerCafeId = null
    inventoryListener?.remove()
    inventoryListener = null
    inventoryListenerCafeId = null
    staffListener?.remove()
    staffListener = null
    staffListenerCafeId = null
    staffInvitesListener?.remove()
    staffInvitesListener = null
    staffInvitesListenerCafeId = null
  }

  fun startRealtimeMenuItemsSync(onMenuItemsUpdated: (List<MenuItem>) -> Unit) {
    menuItemsCallback = onMenuItemsUpdated
    attachMenuItemsListenerIfAuthenticated()
  }

  fun startRealtimeInventorySync(onInventoryUpdated: (List<InventoryItem>) -> Unit) {
    inventoryCallback = onInventoryUpdated
    attachInventoryListenerIfAuthenticated()
  }

  private fun attachMenuItemsListenerIfAuthenticated(forceRefresh: Boolean = false) {
    val user = auth.currentUser ?: return
    val callback = menuItemsCallback ?: return
    scope.launch {
      try {
        val ctx = fetchCurrentUserCloudContext(user.uid)
        val cafeId = resolveEffectiveCafeId(ctx)
        if (!isValidCafeCode(cafeId)) return@launch
        if (!forceRefresh && menuItemsListener != null && menuItemsListenerCafeId == cafeId) return@launch
        menuItemsListener?.remove()
        menuItemsListenerCafeId = cafeId
        menuItemsListener = db.collection(COLLECTION_MENU_ITEMS)
          .whereEqualTo("cafeId", cafeId)
          .addSnapshotListener { snapshot, error ->
            if (error != null) {
              handleFirestoreError(error, OperationType.LIST, COLLECTION_MENU_ITEMS)
              return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener
            val items = snapshot.documents.mapNotNull { doc ->
              try {
                val id = doc.getString("id")?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val name = doc.getString("name")?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                MenuItem(
                  id = id,
                  name = name,
                  category = doc.getString("category") ?: "",
                  price = (doc.get("price") as? Number)?.toDouble() ?: 0.0,
                  description = doc.getString("description") ?: "",
                  isAvailable = doc.getBoolean("isAvailable") ?: true,
                  imageRes = doc.getString("imageRes") ?: "",
                  costPrice = (doc.get("costPrice") as? Number)?.toDouble() ?: 0.0,
                  stockQuantity = (doc.get("stockQuantity") as? Number)?.toInt() ?: 0,
                  trackStock = false,
                  lowStockThreshold = (doc.get("lowStockThreshold") as? Number)?.toInt() ?: 10,
                  updatedAt = (doc.get("updatedAtMs") as? Number)?.toLong() ?: 0L
                )
              } catch (_: Exception) {
                null
              }
            }
            if (items.isNotEmpty()) {
              callback(items)
            }
          }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Error attaching Firestore menu_items listener", e)
      }
    }
  }

  private fun attachInventoryListenerIfAuthenticated(forceRefresh: Boolean = false) {
    val user = auth.currentUser ?: return
    val callback = inventoryCallback ?: return
    scope.launch {
      try {
        val ctx = fetchCurrentUserCloudContext(user.uid)
        val cafeId = resolveEffectiveCafeId(ctx)
        if (!isValidCafeCode(cafeId)) return@launch
        if (!forceRefresh && inventoryListener != null && inventoryListenerCafeId == cafeId) return@launch
        inventoryListener?.remove()
        inventoryListenerCafeId = cafeId
        inventoryListener = db.collection(COLLECTION_INVENTORY)
          .whereEqualTo("cafeId", cafeId)
          .addSnapshotListener { snapshot, error ->
            if (error != null) {
              handleFirestoreError(error, OperationType.LIST, COLLECTION_INVENTORY)
              return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener
            val items = snapshot.documents.mapNotNull { doc ->
              try {
                val itemName = doc.getString("itemName")?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                InventoryItem(
                  itemName = itemName,
                  currentStock = (doc.get("currentStock") as? Number)?.toDouble() ?: 0.0,
                  unitCost = (doc.get("unitCost") as? Number)?.toDouble() ?: 0.0,
                  lowStockThreshold = (doc.get("lowStockThreshold") as? Number)?.toDouble() ?: 0.0,
                  unit = doc.getString("unit") ?: "units",
                  updatedAt = (doc.get("updatedAtMs") as? Number)?.toLong() ?: 0L
                )
              } catch (_: Exception) {
                null
              }
            }
            if (items.isNotEmpty()) {
              callback(items)
            }
          }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Error attaching Firestore inventory listener", e)
      }
    }
  }

  fun syncMenuItem(
    item: MenuItem,
    isStockOnlyUpdate: Boolean = false,
    onResult: ((Boolean, String?) -> Unit)? = null
  ) {
    val user = auth.currentUser ?: run {
      onResult?.invoke(false, "Not signed in to cloud")
      return
    }
    scope.launch {
      try {
        val ctx = fetchCurrentUserCloudContext(user.uid)
        val cafeId = resolveEffectiveCafeId(ctx)
        if (!isValidCafeCode(cafeId)) {
          onResult?.invoke(false, "Cafe workspace not resolved")
          return@launch
        }
        val docId = menuItemDocId(cafeId, item.id)
        val docRef = db.collection(COLLECTION_MENU_ITEMS).document(docId)
        val ts = if (item.updatedAt > 0L) item.updatedAt else System.currentTimeMillis()
        if (isStockOnlyUpdate && ctx?.isManager != true) {
          docRef.update(
            mapOf(
              "stockQuantity" to item.stockQuantity.coerceAtLeast(0),
              "isAvailable" to item.isAvailable,
              "updatedAtMs" to ts,
              "updatedAt" to FieldValue.serverTimestamp(),
              "userId" to user.uid
            )
          ).await()
        } else {
          val payload = hashMapOf<String, Any>(
            "id" to item.id.take(100),
            "cafeId" to cafeId,
            "userId" to user.uid,
            "name" to item.name.take(150),
            "category" to item.category.take(100),
            "price" to item.price.coerceAtLeast(0.0),
            "description" to item.description.take(500),
            "isAvailable" to item.isAvailable,
            "imageRes" to item.imageRes.take(120),
            "costPrice" to item.costPrice.coerceAtLeast(0.0),
            "stockQuantity" to item.stockQuantity.coerceAtLeast(0),
            "trackStock" to false,
            "lowStockThreshold" to item.lowStockThreshold.coerceAtLeast(0),
            "updatedAtMs" to ts,
            "updatedAt" to FieldValue.serverTimestamp()
          )
          docRef.set(payload, SetOptions.merge()).await()
        }
        _lastSyncedTime.value = System.currentTimeMillis()
        onResult?.invoke(true, null)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_MENU_ITEMS/${item.id}")
        onResult?.invoke(false, e.message ?: "Cloud menu sync failed")
      }
    }
  }

  fun deleteMenuItemFromFirestore(itemId: String) {
    val user = auth.currentUser ?: return
    scope.launch {
      try {
        val ctx = fetchCurrentUserCloudContext(user.uid)
        val cafeId = resolveEffectiveCafeId(ctx)
        if (!isValidCafeCode(cafeId)) return@launch
        val docId = menuItemDocId(cafeId, itemId)
        db.collection(COLLECTION_MENU_ITEMS).document(docId).delete().await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_MENU_ITEMS/$itemId")
      }
    }
  }

  fun syncInventoryItem(
    item: InventoryItem,
    isStockOnlyUpdate: Boolean = false,
    onResult: ((Boolean, String?) -> Unit)? = null
  ) {
    val user = auth.currentUser ?: run {
      onResult?.invoke(false, "Not signed in to cloud")
      return
    }
    scope.launch {
      try {
        val ctx = cachedUserCloudContext?.takeIf { it.uid == user.uid }
          ?: if (isStockOnlyUpdate) fetchCurrentUserCloudContext(user.uid) else null
        val cafeId = if (ctx != null && isValidCafeCode(ctx.cafeId)) {
          ctx.cafeId
        } else {
          resolveWriteCafeId(user.uid)
        }
        if (!isValidCafeCode(cafeId)) {
          onResult?.invoke(false, "Cafe workspace not resolved")
          return@launch
        }
        val docId = inventoryDocId(cafeId, item.itemName)
        val docRef = db.collection(COLLECTION_INVENTORY).document(docId)
        val ts = if (item.updatedAt > 0L) item.updatedAt else System.currentTimeMillis()
        if (isStockOnlyUpdate && ctx?.isManager != true) {
          docRef.update(
            mapOf(
              "currentStock" to item.currentStock.coerceAtLeast(0.0),
              "updatedAtMs" to ts,
              "updatedAt" to FieldValue.serverTimestamp(),
              "userId" to user.uid
            )
          ).await()
        } else {
          val payload = hashMapOf<String, Any>(
            "docId" to docId,
            "cafeId" to cafeId,
            "userId" to user.uid,
            "itemName" to item.itemName.trim().take(150),
            "currentStock" to item.currentStock.coerceAtLeast(0.0),
            "unitCost" to item.unitCost.coerceAtLeast(0.0),
            "lowStockThreshold" to item.lowStockThreshold.coerceAtLeast(0.0),
            "unit" to item.unit.trim().ifBlank { "units" }.take(40),
            "updatedAtMs" to ts,
            "updatedAt" to FieldValue.serverTimestamp()
          )
          docRef.set(payload, SetOptions.merge()).await()
        }
        _lastSyncedTime.value = System.currentTimeMillis()
        onResult?.invoke(true, null)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_INVENTORY/${item.itemName}")
        onResult?.invoke(false, e.message ?: "Cloud stock sync failed")
      }
    }
  }

  fun deleteInventoryItemFromFirestore(
    itemName: String,
    onResult: ((Boolean, String?) -> Unit)? = null
  ) {
    val user = auth.currentUser ?: run {
      onResult?.invoke(false, "Not signed in to cloud")
      return
    }
    scope.launch {
      try {
        val cafeId = resolveWriteCafeId(user.uid)
        if (!isValidCafeCode(cafeId)) {
          onResult?.invoke(false, "Cafe workspace not resolved")
          return@launch
        }
        val docId = inventoryDocId(cafeId, itemName)
        db.collection(COLLECTION_INVENTORY).document(docId).delete().await()
        _lastSyncedTime.value = System.currentTimeMillis()
        onResult?.invoke(true, null)
      } catch (e: CancellationException) {
        throw e
      } catch (e: FirebaseFirestoreException) {
        if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
          onResult?.invoke(true, null)
        } else {
          handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_INVENTORY/$itemName")
          onResult?.invoke(false, e.message ?: "Cloud stock delete failed")
        }
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_INVENTORY/$itemName")
        onResult?.invoke(false, e.message ?: "Cloud stock delete failed")
      }
    }
  }

  fun currentFirebaseUid(): String? = auth.currentUser?.uid

  fun currentFirebaseEmail(): String? {
    val user = auth.currentUser ?: return null
    val direct = user.email?.trim()?.takeIf { it.isNotBlank() }
    if (direct != null) return direct
    val fromProvider = user.providerData
      .firstNotNullOfOrNull { it.email?.trim()?.takeIf(String::isNotBlank) }
    if (fromProvider != null) return fromProvider
    if (user.uid == lastResolvedUid && lastResolvedEmail.isNotBlank()) {
      return lastResolvedEmail
    }
    return null
  }

  fun setOnAuthConnectedListener(onConnected: () -> Unit) {
    authConnectedCallback = onConnected
    if (auth.currentUser != null) {
      scope.launch {
        onConnected()
      }
    }
  }

  fun startRealtimeStaffSyncForManager(onStaffReceived: (List<RemoteStaffAccount>) -> Unit) {
    staffCallback = onStaffReceived
    attachStaffListenerIfApprovedManager()
  }

  fun attachStaffListenerIfApprovedManager() {
    val callback = staffCallback ?: return
    val uid = auth.currentUser?.uid ?: return

    scope.launch {
      try {
        val ctx = fetchCurrentUserCloudContext(uid) ?: return@launch
        val isApprovedMgr = ctx.isManager && ctx.approvalStatus == APPROVAL_STATUS_APPROVED
        if (!isApprovedMgr) return@launch
        val cafeId = ctx.cafeId
        if (staffListener != null && staffListenerCafeId == cafeId) return@launch
        if (auth.currentUser?.uid != uid) return@launch
        staffListener?.remove()
        staffListener = null
        staffListenerCafeId = cafeId

        staffListener = db.collection(COLLECTION_STAFF_ACCOUNTS)
          .whereEqualTo("cafeId", cafeId)
          .addSnapshotListener { snapshot, error ->
            if (error != null) {
              handleFirestoreError(error, OperationType.LIST, COLLECTION_STAFF_ACCOUNTS)
              if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                staffListener?.remove()
                staffListener = null
                staffListenerCafeId = null
              }
              return@addSnapshotListener
            }
            if (snapshot != null) {
              val accounts = snapshot.documents.mapNotNull { doc ->
                val email = doc.getString("email")?.trim().orEmpty()
                if (email.isBlank()) return@mapNotNull null
                RemoteStaffAccount(
                  id = doc.getString("id")?.ifBlank { doc.id } ?: doc.id,
                  staffUid = doc.getString("staffUid").orEmpty(),
                  fullName = doc.getString("fullName").orEmpty().ifBlank { email.substringBefore("@") },
                  email = email,
                  phone = doc.getString("phone").orEmpty(),
                  role = doc.getString("role").orEmpty().ifBlank { "Waitstaff / አስተናጋጅ" },
                  isManager = doc.getBoolean("isManager") ?: false,
                  approvalStatus = doc.getString("approvalStatus") ?: APPROVAL_STATUS_PENDING,
                  cafeId = doc.getString("cafeId").orEmpty().ifBlank { cafeId },
                  cafeName = doc.getString("cafeName").orEmpty().ifBlank { ctx.cafeName }
                )
              }
              scope.launch {
                try {
                  val usersSnap = db.collection(COLLECTION_USERS)
                    .whereEqualTo("cafeId", cafeId)
                    .get()
                    .await()
                  val byUid = accounts.filter { it.staffUid.isNotBlank() }.associateBy { it.staffUid }.toMutableMap()
                  val merged = accounts.toMutableList()
                  for (uDoc in usersSnap.documents) {
                    val uUid = uDoc.getString("userId")?.ifBlank { uDoc.id } ?: uDoc.id
                    val uEmail = uDoc.getString("email")?.trim().orEmpty()
                    if (uEmail.isBlank()) continue
                    if (!byUid.containsKey(uUid) && merged.none { it.email.equals(uEmail, ignoreCase = true) }) {
                      val fromUser = RemoteStaffAccount(
                        id = "user_$uUid",
                        staffUid = uUid,
                        fullName = uDoc.getString("fullName").orEmpty().ifBlank { uEmail.substringBefore("@") },
                        email = uEmail,
                        phone = uDoc.getString("phone").orEmpty(),
                        role = uDoc.getString("role").orEmpty().ifBlank { "Waitstaff / አስተናጋጅ" },
                        isManager = uDoc.getBoolean("isManager") ?: false,
                        approvalStatus = uDoc.getString("approvalStatus") ?: APPROVAL_STATUS_PENDING,
                        cafeId = uDoc.getString("cafeId").orEmpty().ifBlank { cafeId },
                        cafeName = uDoc.getString("cafeName").orEmpty().ifBlank { ctx.cafeName }
                      )
                      merged.add(fromUser)
                      byUid[uUid] = fromUser
                    }
                  }
                  callback(merged)
                } catch (_: Exception) {
                  callback(accounts)
                }
              }
            }
          }
      } catch (e: Exception) {
        Log.d(TAG, "Staff sync skipped or deferred: ${e.message}")
      }
    }
  }

  suspend fun ensureApprovedManagerProfileInFirestore(
    accountId: String,
    fullName: String,
    email: String,
    phone: String,
    role: String,
    cafeId: String = "",
    cafeName: String = ""
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required"))
    return syncRegisteredUserToFirestore(
      accountId = accountId,
      fullName = fullName,
      email = email,
      phone = phone,
      role = role,
      isManager = true,
      approvalStatus = APPROVAL_STATUS_APPROVED,
      staffUid = uid,
      cafeId = cafeId,
      cafeName = cafeName
    )
  }

  suspend fun fetchAccountForCurrentGoogleUser(googleEmail: String): RemoteStaffAccount? {
    val uid = auth.currentUser?.uid ?: return null
    val normalizedGoogleEmail = googleEmail.trim().lowercase()
    return try {
      val userSnap = try {
        db.collection(COLLECTION_USERS).document(uid).get().await()
      } catch (_: Exception) {
        null
      }

      var staffDoc = try {
        db.collection(COLLECTION_STAFF_ACCOUNTS)
          .whereEqualTo("staffUid", uid)
          .limit(1)
          .get()
          .await()
          .documents
          .firstOrNull()
      } catch (_: Exception) {
        null
      }

      if (staffDoc == null) {
        staffDoc = try {
          db.collection(COLLECTION_STAFF_ACCOUNTS)
            .whereEqualTo("ownerUid", uid)
            .get()
            .await()
            .documents
            .firstOrNull { doc ->
              val docStaffUid = doc.getString("staffUid").orEmpty()
              val docEmail = doc.getString("email").orEmpty()
              docStaffUid == uid || (googleEmail.isNotBlank() && docEmail.equals(googleEmail, ignoreCase = true))
            }
        } catch (_: Exception) {
          null
        }
      }

      if (staffDoc == null && normalizedGoogleEmail.isNotBlank()) {
        staffDoc = try {
          db.collection(COLLECTION_STAFF_ACCOUNTS)
            .whereEqualTo("email", normalizedGoogleEmail)
            .limit(1)
            .get()
            .await()
            .documents
            .firstOrNull()
        } catch (_: Exception) {
          null
        }
      }

      if (staffDoc != null) {
        val email = staffDoc.getString("email")?.trim().orEmpty().ifBlank { normalizedGoogleEmail }
        val userDocStatus = userSnap?.takeIf { it.exists() }?.getString("approvalStatus")
        val staffDocStatus = staffDoc.getString("approvalStatus") ?: APPROVAL_STATUS_PENDING
        val resolvedStatus = when {
          userDocStatus == APPROVAL_STATUS_APPROVED -> APPROVAL_STATUS_APPROVED
          else -> staffDocStatus
        }
        val docCafeId = staffDoc.getString("cafeId").orEmpty()
          .ifBlank { userSnap?.takeIf { it.exists() }?.getString("cafeId").orEmpty() }
        var docCafeName = staffDoc.getString("cafeName").orEmpty()
          .ifBlank { userSnap?.takeIf { it.exists() }?.getString("cafeName").orEmpty() }
        if (docCafeName.isBlank() && docCafeId.isNotBlank()) {
          docCafeName = lookupCafeByCode(docCafeId)?.cafeName.orEmpty()
        }
        return RemoteStaffAccount(
          id = staffDoc.getString("id")?.ifBlank { staffDoc.id } ?: staffDoc.id,
          staffUid = staffDoc.getString("staffUid").orEmpty(),
          fullName = staffDoc.getString("fullName").orEmpty().ifBlank { email.substringBefore("@") },
          email = email,
          phone = staffDoc.getString("phone").orEmpty(),
          role = staffDoc.getString("role").orEmpty().ifBlank { "Waitstaff / አስተናጋጅ" },
          isManager = staffDoc.getBoolean("isManager") ?: false,
          approvalStatus = resolvedStatus,
          cafeId = docCafeId,
          cafeName = docCafeName
        )
      }

      if (userSnap != null && userSnap.exists()) {
        val email = userSnap.getString("email")?.trim().orEmpty().ifBlank { normalizedGoogleEmail }
        val docCafeId = userSnap.getString("cafeId").orEmpty()
        var docCafeName = userSnap.getString("cafeName").orEmpty()
        if (docCafeName.isBlank() && docCafeId.isNotBlank()) {
          docCafeName = lookupCafeByCode(docCafeId)?.cafeName.orEmpty()
        }
        return RemoteStaffAccount(
          id = "user_$uid",
          staffUid = uid,
          fullName = userSnap.getString("fullName").orEmpty().ifBlank { email.substringBefore("@") },
          email = email,
          phone = userSnap.getString("phone").orEmpty(),
          role = userSnap.getString("role").orEmpty().ifBlank { "Waitstaff / አስተናጋጅ" },
          isManager = userSnap.getBoolean("isManager") ?: false,
          approvalStatus = userSnap.getString("approvalStatus") ?: APPROVAL_STATUS_PENDING,
          cafeId = docCafeId,
          cafeName = docCafeName
        )
      }

      null
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, "$COLLECTION_USERS/$uid")
      null
    }
  }

  suspend fun linkStaffUidOnGoogleSignIn(
    accountId: String,
    account: RemoteStaffAccount
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required"))
    val normalizedEmail = (currentFirebaseEmail() ?: account.email).trim().lowercase().take(150)
    return try {
      val staffDocRef = db.collection(COLLECTION_STAFF_ACCOUNTS).document(accountId)
      val staffSnap = try {
        staffDocRef.get().await()
      } catch (_: Exception) {
        null
      }
      if (staffSnap != null && staffSnap.exists() && staffSnap.getString("staffUid").isNullOrBlank()) {
        staffDocRef.update(
          mapOf(
            "staffUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      }

      val resolvedCafeId = normalizeCafeCode(
        account.cafeId.ifBlank { staffSnap?.getString("cafeId").orEmpty() }.ifBlank { activeCafeIdOverride }
      )
      val resolvedCafeName = account.cafeName
        .ifBlank { staffSnap?.getString("cafeName").orEmpty() }
        .ifBlank { activeCafeNameOverride }
        .take(100)

      val userDocRef = db.collection(COLLECTION_USERS).document(uid)
      if (!userDocRef.get().await().exists() && isValidCafeCode(resolvedCafeId)) {
        val safeStatus = if (account.approvalStatus == APPROVAL_STATUS_APPROVED) APPROVAL_STATUS_APPROVED else APPROVAL_STATUS_PENDING
        val userCreate = hashMapOf<String, Any>(
          "userId" to uid,
          "cafeId" to resolvedCafeId,
          "fullName" to account.fullName.ifBlank { normalizedEmail.substringBefore("@") }.take(100),
          "email" to normalizedEmail,
          "phone" to account.phone.take(40),
          "role" to account.role.ifBlank { "Waitstaff / አስተናጋጅ" }.take(80),
          "isManager" to account.isManager,
          "approvalStatus" to safeStatus,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
        if (resolvedCafeName.isNotBlank()) {
          userCreate["cafeName"] = resolvedCafeName
        }
        if (staffSnap != null && staffSnap.exists()) {
          userCreate["staffAccountId"] = accountId
        }
        userDocRef.set(userCreate).await()
      }
      Result.success(Unit)
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_STAFF_ACCOUNTS/$accountId")
      Result.failure(e)
    }
  }

  suspend fun lookupCafeByCode(cafeCode: String): RemoteCafeWorkspace? {
    if (auth.currentUser == null) return null
    val normalized = normalizeCafeCode(cafeCode)
    if (!isValidCafeCode(normalized)) return null
    return try {
      val snap = db.collection(COLLECTION_CAFES).document(normalized).get().await()
      if (snap.exists()) {
        RemoteCafeWorkspace(
          cafeId = snap.getString("cafeId")?.let(::normalizeCafeCode).orEmpty().ifBlank { normalized },
          cafeName = snap.getString("cafeName").orEmpty(),
          managerUid = snap.getString("managerUid").orEmpty()
        )
      } else {
        null
      }
    } catch (_: Exception) {
      null
    }
  }

  suspend fun claimOrVerifyCafeWorkspace(
    cafeId: String,
    cafeName: String,
    uid: String
  ): Result<RemoteCafeWorkspace> {
    val normalizedId = normalizeCafeCode(cafeId)
    val cleanName = cafeName.trim().ifBlank { "Gahwa Cafe" }.take(100)
    if (!isValidCafeCode(normalizedId)) {
      return Result.failure(IllegalArgumentException("Invalid Cafe Join Code ($normalizedId)"))
    }
    return try {
      val cafeRef = db.collection(COLLECTION_CAFES).document(normalizedId)
      val existing = cafeRef.get().await()
      if (existing.exists()) {
        val ownerUid = existing.getString("managerUid").orEmpty()
        val existingName = existing.getString("cafeName").orEmpty().ifBlank { cleanName }
        if (ownerUid == uid) {
          Result.success(RemoteCafeWorkspace(cafeId = normalizedId, cafeName = existingName, managerUid = uid))
        } else {
          Result.failure(
            IllegalStateException("ይህ የካፌ መለያ ኮድ ($normalizedId) ቀድሞ በሌላ ካፌ ተይዟል። (Cafe code $normalizedId is already claimed by another cafe.)")
          )
        }
      } else {
        val data = hashMapOf<String, Any>(
          "cafeId" to normalizedId,
          "cafeName" to cleanName,
          "managerUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
        cafeRef.set(data).await()
        Result.success(RemoteCafeWorkspace(cafeId = normalizedId, cafeName = cleanName, managerUid = uid))
      }
    } catch (e: Exception) {
      Result.failure(
        IllegalStateException("Could not create cafe workspace ($normalizedId): ${e.localizedMessage ?: "Permission denied"}", e)
      )
    }
  }

  suspend fun syncRegisteredUserToFirestore(
    accountId: String,
    fullName: String,
    email: String,
    phone: String,
    role: String,
    isManager: Boolean,
    approvalStatus: String,
    staffUid: String = "",
    cafeId: String = "",
    cafeName: String = ""
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.success(Unit)
    val safeStatus = if (approvalStatus == APPROVAL_STATUS_APPROVED) APPROVAL_STATUS_APPROVED else APPROVAL_STATUS_PENDING
    val normalizedEmail = email.trim().lowercase().take(150)
    val authEmail = currentFirebaseEmail()?.trim()?.lowercase().orEmpty()
    val effectiveStaffUid = when {
      staffUid.isNotBlank() -> staffUid
      authEmail.isBlank() || authEmail == normalizedEmail -> uid
      else -> ""
    }
    val effectiveCafeId = normalizeCafeCode(cafeId.ifBlank { activeCafeIdOverride })
    val effectiveCafeName = cafeName.trim().ifBlank { activeCafeNameOverride }.take(100)
    if (!isValidCafeCode(effectiveCafeId)) {
      return Result.failure(IllegalArgumentException("Valid Cafe Join Code is required to sync account"))
    }
    return try {
      if (isManager && safeStatus == APPROVAL_STATUS_APPROVED && effectiveStaffUid == uid) {
        val workspaceRes = claimOrVerifyCafeWorkspace(
          cafeId = effectiveCafeId,
          cafeName = effectiveCafeName.ifBlank { "$fullName Cafe" },
          uid = uid
        )
        if (workspaceRes.isFailure) {
          return Result.failure(workspaceRes.exceptionOrNull() ?: IllegalStateException("Cafe workspace creation failed"))
        }
      }

      // Write /users/{uid} only when creating/updating the signed-in user's own profile
      if (effectiveStaffUid == uid) {
        val userDocRef = db.collection(COLLECTION_USERS).document(uid)
        val existingUserSnap = userDocRef.get().await()
        if (!existingUserSnap.exists()) {
          val userCreate = hashMapOf<String, Any>(
            "userId" to uid,
            "cafeId" to effectiveCafeId,
            "fullName" to fullName.take(100),
            "email" to normalizedEmail,
            "phone" to phone.take(40),
            "role" to role.take(80),
            "isManager" to isManager,
            "approvalStatus" to safeStatus,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
          if (effectiveCafeName.isNotBlank()) {
            userCreate["cafeName"] = effectiveCafeName
          }
          userDocRef.set(userCreate).await()
        } else {
          val existingCreatedAt = existingUserSnap.get("createdAt")
          val userUpdate = hashMapOf<String, Any>(
            "fullName" to fullName.take(100),
            "email" to normalizedEmail,
            "phone" to phone.take(40),
            "role" to role.take(80),
            "updatedAt" to FieldValue.serverTimestamp()
          )
          if (effectiveCafeName.isNotBlank()) {
            userUpdate["cafeName"] = effectiveCafeName
          }
          if (existingCreatedAt != null) {
            userUpdate["createdAt"] = existingCreatedAt
          }
          userDocRef.update(userUpdate).await()
        }
      }

      // Write /staff_accounts/{accountId}
      val staffDocRef = db.collection(COLLECTION_STAFF_ACCOUNTS).document(accountId)
      val existingStaffSnap = staffDocRef.get().await()
      if (!existingStaffSnap.exists()) {
        val staffCreate = hashMapOf<String, Any>(
          "id" to accountId,
          "cafeId" to effectiveCafeId,
          "ownerUid" to uid,
          "staffUid" to effectiveStaffUid,
          "fullName" to fullName.take(100),
          "email" to normalizedEmail,
          "phone" to phone.take(40),
          "role" to role.take(80),
          "isManager" to isManager,
          "approvalStatus" to safeStatus,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
        if (effectiveCafeName.isNotBlank()) {
          staffCreate["cafeName"] = effectiveCafeName
        }
        staffDocRef.set(staffCreate).await()
      } else {
        val staffUpdate = hashMapOf<String, Any>(
          "fullName" to fullName.take(100),
          "email" to normalizedEmail,
          "phone" to phone.take(40),
          "role" to role.take(80),
          "updatedAt" to FieldValue.serverTimestamp()
        )
        if (effectiveCafeName.isNotBlank()) {
          staffUpdate["cafeName"] = effectiveCafeName
        }
        staffDocRef.update(staffUpdate).await()
      }
      Result.success(Unit)
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_STAFF_ACCOUNTS/$accountId")
      Result.failure(e)
    }
  }

  suspend fun updateApprovalStatusInFirestore(
    accountId: String,
    staffUid: String,
    approvalStatus: String
  ): Result<Unit> {
    if (auth.currentUser == null) return Result.success(Unit)
    val targetStatus = if (approvalStatus == APPROVAL_STATUS_APPROVED) APPROVAL_STATUS_APPROVED else APPROVAL_STATUS_PENDING
    return try {
      val updates = hashMapOf<String, Any>(
        "approvalStatus" to targetStatus,
        "updatedAt" to FieldValue.serverTimestamp()
      )
      val staffDocRef = db.collection(COLLECTION_STAFF_ACCOUNTS).document(accountId)
      if (staffDocRef.get().await().exists()) {
        staffDocRef.update(updates).await()
      }
      if (staffUid.isNotBlank()) {
        val userDocRef = db.collection(COLLECTION_USERS).document(staffUid)
        if (userDocRef.get().await().exists()) {
          userDocRef.update(updates).await()
        }
      }
      Result.success(Unit)
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_STAFF_ACCOUNTS/$accountId")
      Result.failure(e)
    }
  }

  suspend fun fetchApprovalStatusFromFirestore(
    accountId: String,
    staffUid: String = ""
  ): String? {
    val currentUid = auth.currentUser?.uid ?: return null
    return try {
      val staffSnap = db.collection(COLLECTION_STAFF_ACCOUNTS).document(accountId).get().await()
      if (staffSnap.exists()) {
        return staffSnap.getString("approvalStatus") ?: APPROVAL_STATUS_PENDING
      }
      val targetUserUid = staffUid.ifBlank { currentUid }
      val userSnap = db.collection(COLLECTION_USERS).document(targetUserUid).get().await()
      if (userSnap.exists()) {
        return userSnap.getString("approvalStatus") ?: APPROVAL_STATUS_PENDING
      }
      null
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, "$COLLECTION_STAFF_ACCOUNTS/$accountId")
      null
    }
  }

  suspend fun deleteStaffAccountFromFirestore(
    accountId: String,
    staffUid: String = "",
    cafeIdToDelete: String = ""
  ) {
    if (auth.currentUser == null) return
    try {
      db.collection(COLLECTION_STAFF_ACCOUNTS).document(accountId).delete().await()
      if (cafeIdToDelete.isNotBlank()) {
        try {
          db.collection(COLLECTION_CAFES).document(normalizeCafeCode(cafeIdToDelete)).delete().await()
        } catch (e: Exception) {
          handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_CAFES/$cafeIdToDelete")
        }
      }
      if (staffUid.isNotBlank()) {
        try {
          db.collection(COLLECTION_USERS).document(staffUid).delete().await()
        } catch (e: Exception) {
          handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_USERS/$staffUid")
        }
      }
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_STAFF_ACCOUNTS/$accountId")
    }
  }

  fun startRealtimeStaffInvitesSyncForManager(onInvitesReceived: (List<StaffInviteCode>) -> Unit) {
    staffInvitesCallback = onInvitesReceived
    attachStaffInvitesListenerIfApprovedManager()
  }

  fun attachStaffInvitesListenerIfApprovedManager() {
    val callback = staffInvitesCallback ?: return
    val uid = auth.currentUser?.uid ?: return

    scope.launch {
      try {
        val ctx = fetchCurrentUserCloudContext(uid) ?: return@launch
        val isApprovedMgr = ctx.isManager && ctx.approvalStatus == APPROVAL_STATUS_APPROVED
        if (!isApprovedMgr) return@launch
        val cafeId = ctx.cafeId
        if (staffInvitesListener != null && staffInvitesListenerCafeId == cafeId) return@launch
        if (auth.currentUser?.uid != uid) return@launch
        staffInvitesListener?.remove()
        staffInvitesListener = null
        staffInvitesListenerCafeId = cafeId

        staffInvitesListener = db.collection(COLLECTION_STAFF_INVITES)
          .whereEqualTo("cafeId", cafeId)
          .addSnapshotListener { snapshot, error ->
            if (error != null) {
              handleFirestoreError(error, OperationType.LIST, COLLECTION_STAFF_INVITES)
              if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                staffInvitesListener?.remove()
                staffInvitesListener = null
                staffInvitesListenerCafeId = null
              }
              return@addSnapshotListener
            }
            if (snapshot != null) {
              val invites = snapshot.documents.mapNotNull { doc ->
                val code = doc.getString("code")?.let(::normalizeStaffInviteCode)
                  ?: normalizeStaffInviteCode(doc.id)
                if (!isValidStaffInviteCode(code)) return@mapNotNull null
                StaffInviteCode(
                  code = code,
                  cafeId = doc.getString("cafeId")?.let(::normalizeCafeCode).orEmpty().ifBlank { cafeId },
                  cafeName = doc.getString("cafeName").orEmpty().ifBlank { ctx.cafeName },
                  staffName = doc.getString("staffName").orEmpty(),
                  assignedRole = doc.getString("assignedRole").orEmpty().ifBlank { "Waitstaff / አስተናጋጅ" },
                  waiterSection = doc.getString("waiterSection").orEmpty().ifBlank { "ውስጥ" },
                  createdByUid = doc.getString("createdByUid").orEmpty(),
                  status = doc.getString("status").orEmpty().ifBlank { INVITE_STATUS_UNUSED },
                  usedByUid = doc.getString("usedByUid").orEmpty(),
                  usedByEmail = doc.getString("usedByEmail").orEmpty(),
                  createdAtMs = (doc.get("createdAtMs") as? Number)?.toLong() ?: System.currentTimeMillis()
                )
              }.sortedByDescending { it.createdAtMs }
              callback(invites)
            }
          }
      } catch (e: Exception) {
        Log.d(TAG, "Staff invites sync skipped or deferred: ${e.message}")
      }
    }
  }

  suspend fun createStaffInviteInFirestore(invite: StaffInviteCode): Result<StaffInviteCode> {
    val uid = auth.currentUser?.uid
      ?: return Result.failure(IllegalStateException("Google Sign-In required"))
    val normCode = normalizeStaffInviteCode(invite.code)
    val normCafeId = normalizeCafeCode(invite.cafeId)
    if (!isValidStaffInviteCode(normCode) || !isValidCafeCode(normCafeId)) {
      return Result.failure(IllegalArgumentException("Invalid invite or cafe code"))
    }
    return try {
      val docRef = db.collection(COLLECTION_STAFF_INVITES).document(normCode)
      if (docRef.get().await().exists()) {
        return Result.failure(IllegalStateException("Invite code already exists; retrying"))
      }
      val payload = hashMapOf<String, Any>(
        "code" to normCode,
        "cafeId" to normCafeId,
        "cafeName" to invite.cafeName.trim().take(100),
        "staffName" to invite.staffName.trim().take(100),
        "assignedRole" to invite.assignedRole.trim().take(80),
        "waiterSection" to invite.waiterSection.trim().ifBlank { "ውስጥ" }.take(40),
        "createdByUid" to uid,
        "status" to INVITE_STATUS_UNUSED,
        "usedByUid" to "",
        "usedByEmail" to "",
        "createdAtMs" to invite.createdAtMs,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      docRef.set(payload).await()
      Result.success(invite.copy(code = normCode, cafeId = normCafeId, createdByUid = uid, status = INVITE_STATUS_UNUSED))
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_STAFF_INVITES/$normCode")
      Result.failure(e)
    }
  }

  suspend fun lookupStaffInviteByCode(inviteCode: String): StaffInviteCode? {
    if (auth.currentUser == null) return null
    val normCode = normalizeStaffInviteCode(inviteCode)
    if (!isValidStaffInviteCode(normCode)) return null
    return try {
      val snap = db.collection(COLLECTION_STAFF_INVITES).document(normCode).get().await()
      if (!snap.exists()) return null
      StaffInviteCode(
        code = normCode,
        cafeId = snap.getString("cafeId")?.let(::normalizeCafeCode).orEmpty(),
        cafeName = snap.getString("cafeName").orEmpty(),
        staffName = snap.getString("staffName").orEmpty(),
        assignedRole = snap.getString("assignedRole").orEmpty().ifBlank { "Waitstaff / አስተናጋጅ" },
        waiterSection = snap.getString("waiterSection").orEmpty().ifBlank { "ውስጥ" },
        createdByUid = snap.getString("createdByUid").orEmpty(),
        status = snap.getString("status").orEmpty().ifBlank { INVITE_STATUS_UNUSED },
        usedByUid = snap.getString("usedByUid").orEmpty(),
        usedByEmail = snap.getString("usedByEmail").orEmpty(),
        createdAtMs = (snap.get("createdAtMs") as? Number)?.toLong() ?: 0L
      )
    } catch (_: Exception) {
      null
    }
  }

  suspend fun markStaffInviteUsed(inviteCode: String, usedByEmail: String): Result<Unit> {
    val uid = auth.currentUser?.uid
      ?: return Result.failure(IllegalStateException("Google Sign-In required"))
    val normCode = normalizeStaffInviteCode(inviteCode)
    if (!isValidStaffInviteCode(normCode)) {
      return Result.failure(IllegalArgumentException("Invalid invite code"))
    }
    return try {
      val docRef = db.collection(COLLECTION_STAFF_INVITES).document(normCode)
      docRef.update(
        mapOf(
          "status" to INVITE_STATUS_USED,
          "usedByUid" to uid,
          "usedByEmail" to usedByEmail.trim().lowercase().take(150),
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_STAFF_INVITES/$normCode")
      Result.failure(e)
    }
  }

  suspend fun revokeStaffInviteFromFirestore(inviteCode: String): Result<Unit> {
    if (auth.currentUser == null) return Result.success(Unit)
    val normCode = normalizeStaffInviteCode(inviteCode)
    return try {
      db.collection(COLLECTION_STAFF_INVITES).document(normCode).delete().await()
      Result.success(Unit)
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_STAFF_INVITES/$normCode")
      Result.failure(e)
    }
  }

  companion object {
    private const val TAG = "FirebaseSync"
    const val COLLECTION_CAFES = "cafes"
    const val COLLECTION_USERS = "users"
    const val COLLECTION_STAFF_ACCOUNTS = "staff_accounts"
    const val COLLECTION_STAFF_INVITES = "staff_invites"
    const val COLLECTION_ORDERS = "orders"
    const val COLLECTION_BANK_DEPOSITS = "bank_deposits"
    const val COLLECTION_SERVEWARE_RECORDS = "serveware_records"
    const val COLLECTION_SHIFT_RECONCILIATIONS = "shift_reconciliations"
    const val COLLECTION_MENU_ITEMS = "menu_items"
    const val COLLECTION_INVENTORY = "inventory"

    fun menuItemDocId(cafeId: String, itemId: String): String {
      val cleanCafe = normalizeCafeCode(cafeId)
      val cleanItem = itemId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(50)
      return "${cleanCafe}__${cleanItem}"
    }

    fun inventoryDocId(cafeId: String, itemName: String): String {
      val cleanCafe = normalizeCafeCode(cafeId)
      val normalized = itemName.trim().lowercase()
      val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
      val hex = digest.joinToString("") { "%02x".format(it) }.take(24)
      return "${cleanCafe}__inv_$hex"
    }

    internal fun parseJwtClaims(idToken: String?): JSONObject? {
      if (idToken.isNullOrBlank()) return null
      val parts = idToken.split(".")
      if (parts.size < 2) return null
      return try {
        val decodedBytes = Base64.decode(
          parts[1],
          Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        )
        JSONObject(String(decodedBytes, Charsets.UTF_8))
      } catch (_: Exception) {
        null
      }
    }

    internal fun resolveGoogleAccountEmail(
      firebaseUserEmail: String?,
      providerEmails: List<String?>,
      additionalProfileEmail: String?,
      credentialId: String?,
      idToken: String?
    ): String {
      val jwtClaims = parseJwtClaims(idToken)
      val jwtEmail = jwtClaims?.optString("email")?.trim()
      return listOfNotNull(
        firebaseUserEmail?.trim()?.takeIf { it.isNotBlank() },
        providerEmails.firstNotNullOfOrNull { it?.trim()?.takeIf(String::isNotBlank) },
        additionalProfileEmail?.trim()?.takeIf { it.contains("@") },
        credentialId?.trim()?.takeIf { it.contains("@") },
        jwtEmail?.takeIf { it.contains("@") }
      ).firstOrNull().orEmpty()
    }

    internal fun resolveGoogleDisplayName(
      firebaseDisplayName: String?,
      providerNames: List<String?>,
      additionalProfileName: String?,
      credentialDisplayName: String?,
      idToken: String?
    ): String {
      val jwtClaims = parseJwtClaims(idToken)
      val jwtName = jwtClaims?.optString("name")?.trim()
      return listOfNotNull(
        firebaseDisplayName?.trim()?.takeIf { it.isNotBlank() },
        providerNames.firstNotNullOfOrNull { it?.trim()?.takeIf(String::isNotBlank) },
        additionalProfileName?.trim()?.takeIf { it.isNotBlank() },
        credentialDisplayName?.trim()?.takeIf { it.isNotBlank() },
        jwtName?.takeIf { it.isNotBlank() }
      ).firstOrNull().orEmpty()
    }
  }
}
