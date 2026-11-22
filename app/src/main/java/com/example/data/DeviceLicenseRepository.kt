package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@IgnoreExtraProperties
data class FirestoreAppDevice(
  @DocumentId val id: String = "",
  val deviceId: String = "",
  val userId: String = "",
  val cafeName: String = "",
  val status: String = "TRIAL",
  val plan: String = "TRIAL_14D",
  @get:PropertyName("isAllowed")
  @set:PropertyName("isAllowed")
  var isAllowed: Boolean = false,
  val trialStartMs: Long = 0L,
  val daysElapsed: Int = 0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
  val activatedAt: Timestamp? = null
)

class DeviceLicenseRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Google Sign-In required before accessing app_devices.")
  }

  /**
   * Real-time listener on `app_devices/{deviceId}`.
   * When the owner opens Firebase Console -> Firestore Database -> `app_devices` -> `{deviceId}`
   * and toggles `isAllowed` from `false` to `true`, this flow emits immediately and unlocks the app.
   */
  fun observeDeviceLicense(deviceId: String): Flow<FirestoreAppDevice?> = flow {
    requireUserId()
    val docRef = db.collection(COLLECTION_APP_DEVICES).document(deviceId)
    emitAll(
      docRef.snapshots()
        .map { snapshot ->
          if (!snapshot.exists()) null
          else snapshot.toObject(FirestoreAppDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null) {
            handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
          }
          throw error
        }
    )
  }

  /**
   * Registers this customer device under `app_devices/{deviceId}` with `isAllowed = false`
   * on first sync, or updates elapsed trial status. If the owner pre-created the device ID doc
   * in Firebase Console with `isAllowed = true` and blank `userId`, claims it for this device.
   */
  suspend fun syncCustomerTrialStatus(
    deviceId: String,
    trialStartMs: Long,
    daysElapsed: Int,
    isExpired: Boolean,
    cafeName: String = ""
  ): Result<FirestoreAppDevice?> {
    val uid = auth.currentUser?.uid
      ?: return Result.failure(IllegalStateException("Google Sign-In required"))
    val docRef = db.collection(COLLECTION_APP_DEVICES).document(deviceId)
    val safeCafeName = cafeName.take(100)
    val safeStatus = if (isExpired) "LOCKED" else "TRIAL"

    return try {
      val existingSnap = docRef.get().await()
      if (!existingSnap.exists()) {
        val createPayload = buildMap<String, Any> {
          put("deviceId", deviceId)
          put("userId", uid)
          if (safeCafeName.isNotBlank()) put("cafeName", safeCafeName)
          put("status", safeStatus)
          put("plan", "TRIAL_14D")
          put("isAllowed", false)
          put("trialStartMs", trialStartMs)
          put("daysElapsed", daysElapsed.coerceAtLeast(0))
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
        docRef.set(createPayload).await()
        Result.success(
          FirestoreAppDevice(
            id = deviceId,
            deviceId = deviceId,
            userId = uid,
            cafeName = safeCafeName,
            status = safeStatus,
            plan = "TRIAL_14D",
            isAllowed = false,
            trialStartMs = trialStartMs,
            daysElapsed = daysElapsed.coerceAtLeast(0)
          )
        )
      } else {
        val existing = existingSnap.toObject(
          FirestoreAppDevice::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )
        if (existing != null && existing.userId.isBlank() && existing.isAllowed) {
          val claimUpdates = buildMap<String, Any> {
            put("userId", uid)
            if (safeCafeName.isNotBlank()) put("cafeName", safeCafeName)
            put("updatedAt", FieldValue.serverTimestamp())
          }
          docRef.update(claimUpdates).await()
        } else if (existing != null && !existing.isAllowed && existing.userId == uid) {
          val telemetryUpdates = buildMap<String, Any> {
            if (safeCafeName.isNotBlank()) put("cafeName", safeCafeName)
            put("status", safeStatus)
            put("daysElapsed", daysElapsed.coerceAtLeast(0))
            put("updatedAt", FieldValue.serverTimestamp())
          }
          docRef.update(telemetryUpdates).await()
        }
        val refreshed = docRef.get().await().toObject(
          FirestoreAppDevice::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )
        Result.success(refreshed)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path)
      Result.failure(e)
    }
  }

  companion object {
    const val COLLECTION_APP_DEVICES = "app_devices"
  }
}
