package com.example.data

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.model.CafeOrder
import com.example.model.CloudSyncStatus
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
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
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class FirebaseSyncService(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _syncStatus = MutableStateFlow(CloudSyncStatus.LOCAL_ONLY)
  val syncStatus: StateFlow<CloudSyncStatus> = _syncStatus.asStateFlow()

  private val _syncMessage = MutableStateFlow("Local Database Active")
  val syncMessage: StateFlow<String> = _syncMessage.asStateFlow()

  private val _lastSyncedTime = MutableStateFlow<Long?>(null)
  val lastSyncedTime: StateFlow<Long?> = _lastSyncedTime.asStateFlow()

  private val _currentUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
  val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

  private val _connectedProjectId = MutableStateFlow<String?>("gen-lang-client-0296584183")
  val connectedProjectId: StateFlow<String?> = _connectedProjectId.asStateFlow()

  private var ordersListener: ListenerRegistration? = null
  private var ordersCallback: ((List<CafeOrder>) -> Unit)? = null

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
        _syncMessage.value = "Connected to Firestore (${user.displayName ?: user.email ?: "Staff"})"
        attachOrdersListenerIfAuthenticated()
      } else {
        _syncStatus.value = CloudSyncStatus.LOCAL_ONLY
        _syncMessage.value = "Local Mode (Sign in with Google to sync cloud)"
        stopRealtimeSync()
      }
    }
  }

  fun attemptAutoSignIn(context: Context) {
    if (auth.currentUser != null) {
      attachOrdersListenerIfAuthenticated()
      return
    }
    val clientId = try {
      context.getString(R.string.default_web_client_id)
    } catch (e: Exception) {
      return
    }

    val credentialManager = CredentialManager.create(context)
    val googleIdOption = GetGoogleIdOption.Builder()
      .setFilterByAuthorizedAccounts(true)
      .setServerClientId(clientId)
      .setAutoSelectEnabled(true)
      .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()

    scope.launch {
      try {
        val result = credentialManager.getCredential(context, request)
        val credential = result.credential
        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
          val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
          val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
          auth.signInWithCredential(authCredential).await()
          Log.i(TAG, "Silent auto-sign-in succeeded")
        }
      } catch (e: Exception) {
        Log.d(TAG, "Silent auto-sign-in not available: ${e.message}")
      }
    }
  }

  fun signInWithGoogle(
    context: Context,
    onSuccess: (email: String, displayName: String) -> Unit,
    onError: (String) -> Unit,
    coroutineScope: CoroutineScope
  ) {
    val clientId = try {
      context.getString(R.string.default_web_client_id)
    } catch (e: Exception) {
      onError("Google Sign-In configuration missing: default_web_client_id not found")
      return
    }

    val credentialManager = CredentialManager.create(context)
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

    coroutineScope.launch {
      try {
        val result = credentialManager.getCredential(context as Activity, request)
        val credential = result.credential
        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
          val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
          val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
          val authResult = auth.signInWithCredential(authCredential).await()
          val firebaseUser = authResult.user ?: auth.currentUser
          val email = firebaseUser?.email?.trim().orEmpty()
          val displayName = firebaseUser?.displayName?.trim().orEmpty()
          if (email.isBlank()) {
            auth.signOut()
            onError("Google account email not available")
            return@launch
          }
          _syncStatus.value = CloudSyncStatus.CONNECTED
          _syncMessage.value = "Google Authentication Successful"
          onSuccess(email, displayName)
        } else {
          onError("Unexpected credential format received")
        }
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
    val credentialManager = CredentialManager.create(context)
    coroutineScope.launch {
      try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w(TAG, "Failed clearing credential state: ${e.message}")
      } finally {
        _syncStatus.value = CloudSyncStatus.LOCAL_ONLY
        _syncMessage.value = "Signed out - Local storage active"
        onComplete()
      }
    }
  }

  fun syncOrder(order: CafeOrder) {
    if (auth.currentUser == null) return
    scope.launch {
      try {
        val orderMap = hashMapOf<String, Any>(
          "id" to order.id,
          "orderNumber" to order.orderNumber,
          "tableNumber" to order.tableNumber,
          "tableLocation" to order.tableLocation,
          "waiterName" to order.waiterName,
          "status" to order.status.name,
          "totalAmount" to order.total,
          "totalSalePrice" to order.total,
          "isTakeaway" to order.isTakeaway,
          "paymentStatus" to order.paymentStatus.name,
          "timestamp" to order.timestamp,
          "userId" to (auth.currentUser?.uid ?: "anonymous"),
          "items" to order.items.map { item ->
            hashMapOf(
              "menuItemId" to item.menuItemId,
              "name" to item.name,
              "quantity" to item.quantity,
              "unitPrice" to item.unitPrice,
              "unitCost" to item.unitCost
            )
          }
        )
        if (order.paymentMethod != null) {
          orderMap["paymentMethod"] = order.paymentMethod.name
        }
        db.collection("orders").document(order.id).set(orderMap, SetOptions.merge()).await()
        _lastSyncedTime.value = System.currentTimeMillis()
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "orders/${order.id}")
        Log.e(TAG, "Failed to sync order ${order.id} to Firestore", e)
      }
    }
  }

  fun startRealtimeOrdersSync(onOrdersReceived: (List<CafeOrder>) -> Unit) {
    ordersCallback = onOrdersReceived
    attachOrdersListenerIfAuthenticated()
  }

  private fun attachOrdersListenerIfAuthenticated() {
    val callback = ordersCallback ?: return
    val uid = auth.currentUser?.uid
    if (uid == null) {
      Log.d(TAG, "Orders sync deferred: User not authenticated with Google yet.")
      return
    }
    if (ordersListener != null) return

    try {
      ordersListener = db.collection("orders")
        .whereEqualTo("userId", uid)
        .addSnapshotListener { snapshot, error ->
          if (error != null) {
            handleFirestoreError(error, OperationType.LIST, "orders")
            if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
              Log.w(TAG, "Firestore orders listener paused (authentication required): ${error.message}")
              stopRealtimeSync()
            } else {
              Log.e(TAG, "Firestore orders listener failed: ${error.message}")
            }
            return@addSnapshotListener
          }
          if (snapshot != null) {
            val orders = snapshot.documents.mapNotNull { doc ->
              try {
                val id = doc.getString("id") ?: doc.id
                val orderNumber = (doc.getLong("orderNumber") ?: 100L).toInt()
                val tableNumber = (doc.getLong("tableNumber") ?: 1L).toInt()
                val tableLocation = doc.getString("tableLocation") ?: "Main Hall"
                val waiterName = doc.getString("waiterName") ?: "Staff"
                val statusStr = doc.getString("status") ?: "PREPARING"
                val status = try { OrderStatus.valueOf(statusStr) } catch (_: Exception) { OrderStatus.PREPARING }
                val totalAmount = doc.getDouble("totalAmount") ?: doc.getDouble("totalSalePrice") ?: 0.0
                val isTakeaway = doc.getBoolean("isTakeaway") ?: false
                val paymentStatusStr = doc.getString("paymentStatus") ?: "PENDING"
                val paymentStatus = try { PaymentStatus.valueOf(paymentStatusStr) } catch (_: Exception) { PaymentStatus.PENDING }
                val paymentMethodStr = doc.getString("paymentMethod")
                val paymentMethod = paymentMethodStr?.let { try { PaymentMethod.valueOf(it) } catch (_: Exception) { null } }
                val timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()

                val itemsList = (doc.get("items") as? List<*>)?.mapNotNull { itemRaw ->
                  val itemMap = itemRaw as? Map<*, *> ?: return@mapNotNull null
                  val menuItemId = itemMap["menuItemId"] as? String ?: ""
                  val name = itemMap["name"] as? String ?: "Item"
                  val quantity = (itemMap["quantity"] as? Number)?.toInt() ?: 1
                  val unitPrice = (itemMap["unitPrice"] as? Number)?.toDouble() ?: 0.0
                  val unitCost = (itemMap["unitCost"] as? Number)?.toDouble() ?: 0.0
                  com.example.model.OrderItem(
                    menuItemId = menuItemId,
                    name = name,
                    quantity = quantity,
                    unitPrice = unitPrice,
                    unitCost = unitCost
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
                  totalSalePrice = totalAmount,
                  isTakeaway = isTakeaway,
                  paymentStatus = paymentStatus,
                  paymentMethod = paymentMethod,
                  timestamp = timestamp,
                  isSyncedToCloud = true
                )
              } catch (e: Exception) {
                null
              }
            }
            if (orders.isNotEmpty()) {
              callback(orders)
            }
          }
        }
    } catch (e: Exception) {
      Log.e(TAG, "Error attaching Firestore listener", e)
    }
  }

  fun stopRealtimeSync() {
    ordersListener?.remove()
    ordersListener = null
  }

  fun currentFirebaseUid(): String? = auth.currentUser?.uid

  suspend fun syncRegisteredUserToFirestore(
    accountId: String,
    fullName: String,
    email: String,
    phone: String,
    role: String,
    isManager: Boolean,
    approvalStatus: String,
    staffUid: String = auth.currentUser?.uid.orEmpty()
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.success(Unit)
    val safeStatus = if (approvalStatus == APPROVAL_STATUS_APPROVED) APPROVAL_STATUS_APPROVED else APPROVAL_STATUS_PENDING
    val effectiveStaffUid = staffUid.ifBlank { uid }
    return try {
      // Write /users/{uid} when creating/updating own profile
      if (effectiveStaffUid == uid) {
        val userDocRef = db.collection(COLLECTION_USERS).document(uid)
        val existingUserSnap = userDocRef.get().await()
        if (!existingUserSnap.exists()) {
          val userCreate = hashMapOf<String, Any>(
            "userId" to uid,
            "fullName" to fullName.take(100),
            "email" to email.take(150),
            "phone" to phone.take(40),
            "role" to role.take(80),
            "isManager" to isManager,
            "approvalStatus" to safeStatus,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
          userDocRef.set(userCreate).await()
        } else {
          val existingCreatedAt = existingUserSnap.get("createdAt")
          val userUpdate = hashMapOf<String, Any>(
            "fullName" to fullName.take(100),
            "email" to email.take(150),
            "phone" to phone.take(40),
            "role" to role.take(80),
            "updatedAt" to FieldValue.serverTimestamp()
          )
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
          "ownerUid" to uid,
          "staffUid" to effectiveStaffUid,
          "fullName" to fullName.take(100),
          "email" to email.take(150),
          "phone" to phone.take(40),
          "role" to role.take(80),
          "isManager" to isManager,
          "approvalStatus" to safeStatus,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
        staffDocRef.set(staffCreate).await()
      } else {
        val staffUpdate = hashMapOf<String, Any>(
          "fullName" to fullName.take(100),
          "email" to email.take(150),
          "phone" to phone.take(40),
          "role" to role.take(80),
          "updatedAt" to FieldValue.serverTimestamp()
        )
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

  suspend fun deleteStaffAccountFromFirestore(accountId: String) {
    if (auth.currentUser == null) return
    try {
      db.collection(COLLECTION_STAFF_ACCOUNTS).document(accountId).delete().await()
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "$COLLECTION_STAFF_ACCOUNTS/$accountId")
    }
  }

  companion object {
    private const val TAG = "FirebaseSync"
    const val COLLECTION_USERS = "users"
    const val COLLECTION_STAFF_ACCOUNTS = "staff_accounts"
  }
}
