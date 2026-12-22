package com.example.util

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.FirebaseSyncService
import com.example.data.local.CafeDatabase
import com.example.data.local.InventoryEntity
import com.example.data.local.MenuItemEntity
import com.example.model.APPROVAL_STATUS_PENDING
import com.example.model.LowStockAlert
import com.example.model.normalizeCafeCode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

object CafeNotificationScheduler {
  private const val PERIODIC_WORK_NAME = "gahwa_background_alerts_periodic"
  private const val IMMEDIATE_WORK_NAME = "gahwa_background_alerts_now"

  fun schedulePeriodicChecks(context: Context) {
    val appCtx = context.applicationContext
    if (!CafeNotificationHelper.isBackgroundAlertsEnabled(appCtx)) {
      cancelChecks(appCtx)
      return
    }
    try {
      val request = PeriodicWorkRequestBuilder<CafeAlertWorker>(15, TimeUnit.MINUTES)
        .addTag(PERIODIC_WORK_NAME)
        .build()
      WorkManager.getInstance(appCtx).enqueueUniquePeriodicWork(
        PERIODIC_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request
      )
    } catch (e: Exception) {
      Log.w("CafeAlertScheduler", "Unable to schedule periodic alert worker: ${e.message}")
    }
  }

  fun runImmediateCheck(context: Context) {
    val appCtx = context.applicationContext
    if (!CafeNotificationHelper.isBackgroundAlertsEnabled(appCtx)) return
    try {
      val request = OneTimeWorkRequestBuilder<CafeAlertWorker>()
        .addTag(IMMEDIATE_WORK_NAME)
        .build()
      WorkManager.getInstance(appCtx).enqueueUniqueWork(
        IMMEDIATE_WORK_NAME,
        ExistingWorkPolicy.REPLACE,
        request
      )
    } catch (e: Exception) {
      Log.w("CafeAlertScheduler", "Unable to run immediate alert worker: ${e.message}")
    }
  }

  fun cancelChecks(context: Context) {
    try {
      WorkManager.getInstance(context.applicationContext).cancelUniqueWork(PERIODIC_WORK_NAME)
      WorkManager.getInstance(context.applicationContext).cancelUniqueWork(IMMEDIATE_WORK_NAME)
    } catch (e: Exception) {
      Log.w("CafeAlertScheduler", "Unable to cancel alert worker: ${e.message}")
    }
  }
}

class CafeAlertWorker(
  appContext: Context,
  workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val ctx = applicationContext
    if (!CafeNotificationHelper.isBackgroundAlertsEnabled(ctx)) {
      return Result.success()
    }
    CafeNotificationHelper.ensureChannels(ctx)

    val sessionPrefs = ctx.getSharedPreferences("gahwa_auth_session", Context.MODE_PRIVATE)
    val isLoggedIn = sessionPrefs.getBoolean("is_logged_in", false)
    if (!isLoggedIn) {
      return Result.success()
    }
    val role = sessionPrefs.getString("user_role", "").orEmpty()
    val roleLower = role.lowercase()
    val isManager = roleLower.contains("manager") || role.contains("ስራ አስኪያጅ")
    val isCashier = roleLower.contains("cashier") || role.contains("ካሼር") || role.contains("ገንዘብ ያዥ")
    if (!isManager && !isCashier) {
      return Result.success()
    }
    val cafeId = normalizeCafeCode(sessionPrefs.getString("cafe_id", "").orEmpty())

    return try {
      val db = CafeDatabase.getDatabase(ctx)
      val menuDao = db.menuItemDao()
      val invDao = db.inventoryDao()
      val reconDao = db.shiftReconciliationDao()

      val lowStockAlerts = mutableListOf<LowStockAlert>()
      val seenAlertNames = mutableSetOf<String>()
      val pendingApprovalNames = mutableListOf<String>()
      val pendingEodWaiters = mutableListOf<String>()

      val pendingPrefs = ctx.getSharedPreferences(PENDING_INV_SYNC_PREFS, Context.MODE_PRIVATE)
      val pendingUpsertKeys = pendingPrefs.getStringSet(KEY_PENDING_UPSERTS, emptySet()).orEmpty().toMutableSet()
      val pendingDeleteKeys = pendingPrefs.getStringSet(KEY_PENDING_DELETES, emptySet()).orEmpty().toMutableSet()

      val firebaseUser = try { Firebase.auth.currentUser } catch (_: Exception) { null }
      if (firebaseUser != null && cafeId.isNotBlank()) {
        try {
          val firestore = FirebaseFirestore.getInstance(ctx.getString(R.string.firestore_database_id))

          // 0. Flush any pending local inventory deletes/upserts before pulling remote snapshots
          if (isManager && (pendingUpsertKeys.isNotEmpty() || pendingDeleteKeys.isNotEmpty())) {
            val clearedDeletes = mutableSetOf<String>()
            for (delName in pendingDeleteKeys.toList()) {
              try {
                val docId = FirebaseSyncService.inventoryDocId(cafeId, delName)
                firestore.collection(FirebaseSyncService.COLLECTION_INVENTORY).document(docId).delete().await()
                clearedDeletes.add(delName)
              } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
                if (e.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.NOT_FOUND) {
                  clearedDeletes.add(delName)
                }
              } catch (_: Exception) {
                // Keep queued for next worker run
              }
            }
            if (clearedDeletes.isNotEmpty()) {
              pendingDeleteKeys.removeAll(clearedDeletes)
              pendingPrefs.edit().putStringSet(KEY_PENDING_DELETES, pendingDeleteKeys).apply()
            }

            val clearedUpserts = mutableSetOf<String>()
            for (upsertKey in pendingUpsertKeys.toList()) {
              val localItem = invDao.getInventoryItemIgnoreCase(upsertKey)
              if (localItem == null) {
                clearedUpserts.add(upsertKey)
                continue
              }
              try {
                val docId = FirebaseSyncService.inventoryDocId(cafeId, localItem.item_name)
                val ts = if (localItem.updated_at > 0L) localItem.updated_at else System.currentTimeMillis()
                val payload = hashMapOf<String, Any>(
                  "docId" to docId,
                  "cafeId" to cafeId,
                  "userId" to firebaseUser.uid,
                  "itemName" to localItem.item_name.trim().take(150),
                  "currentStock" to localItem.current_stock.coerceAtLeast(0.0),
                  "unitCost" to localItem.unit_cost.coerceAtLeast(0.0),
                  "lowStockThreshold" to localItem.low_stock_threshold.coerceAtLeast(0.0),
                  "unit" to localItem.unit.trim().ifBlank { "units" }.take(40),
                  "updatedAtMs" to ts,
                  "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
                firestore.collection(FirebaseSyncService.COLLECTION_INVENTORY).document(docId)
                  .set(payload, com.google.firebase.firestore.SetOptions.merge())
                  .await()
                clearedUpserts.add(upsertKey)
              } catch (_: Exception) {
                // Keep queued and protected from remote overwrite
              }
            }
            if (clearedUpserts.isNotEmpty()) {
              pendingUpsertKeys.removeAll(clearedUpserts)
              pendingPrefs.edit().putStringSet(KEY_PENDING_UPSERTS, pendingUpsertKeys).apply()
            }
          }

          val normalizedPendingUpserts = pendingUpsertKeys.map { it.trim().lowercase() }.toSet()
          val normalizedPendingDeletes = pendingDeleteKeys.map { it.trim().lowercase() }.toSet()

          // 1. Sync & check remote inventory (for managers)
          if (isManager) {
            val invSnap = firestore.collection(FirebaseSyncService.COLLECTION_INVENTORY)
              .whereEqualTo("cafeId", cafeId)
              .get()
              .await()
            val remoteInv = invSnap.documents.mapNotNull { doc ->
              val name = doc.getString("itemName")?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
              val stock = (doc.get("currentStock") as? Number)?.toDouble() ?: return@mapNotNull null
              val cost = (doc.get("unitCost") as? Number)?.toDouble() ?: 0.0
              val threshold = (doc.get("lowStockThreshold") as? Number)?.toDouble() ?: 0.0
              val unit = doc.getString("unit") ?: "units"
              val updatedAt = (doc.get("updatedAtMs") as? Number)?.toLong() ?: 0L
              InventoryEntity(name, stock, cost, threshold, unit, updatedAt)
            }
            if (remoteInv.isNotEmpty()) {
              remoteInv.forEach { remote ->
                val normKey = remote.item_name.trim().lowercase()
                if (normKey in normalizedPendingUpserts || normKey in normalizedPendingDeletes) {
                  return@forEach
                }
                val local = invDao.getInventoryItemIgnoreCase(remote.item_name)
                if (local == null || remote.updated_at > local.updated_at) {
                  invDao.insertOrUpdate(remote)
                }
              }
            }

            // 2. Sync remote menu items (catalog/availability only; trackStock stays false)
            val menuSnap = firestore.collection(FirebaseSyncService.COLLECTION_MENU_ITEMS)
              .whereEqualTo("cafeId", cafeId)
              .get()
              .await()
            val remoteMenu = menuSnap.documents.mapNotNull { doc ->
              val id = doc.getString("id")?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
              val name = doc.getString("name")?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
              MenuItemEntity(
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
            }
            if (remoteMenu.isNotEmpty()) {
              remoteMenu.forEach { remote ->
                val local = menuDao.getMenuItemById(remote.id)
                if (local == null || remote.updatedAt > local.updatedAt) {
                  menuDao.insert(remote)
                }
              }
            }

            // 3. Check pending staff approvals for manager
            val staffSnap = firestore.collection(FirebaseSyncService.COLLECTION_STAFF_ACCOUNTS)
              .whereEqualTo("cafeId", cafeId)
              .get()
              .await()
            staffSnap.documents.forEach { doc ->
              val status = doc.getString("approvalStatus") ?: ""
              val staffIsMgr = doc.getBoolean("isManager") ?: false
              val fullName = doc.getString("fullName").orEmpty().trim()
              if (!staffIsMgr && status.equals(APPROVAL_STATUS_PENDING, ignoreCase = true) && fullName.isNotBlank()) {
                pendingApprovalNames.add(fullName)
              }
            }
          }

          // 4. Check unverified waiter EOD reconciliations (manager & cashier)
          val reconSnap = firestore.collection(FirebaseSyncService.COLLECTION_SHIFT_RECONCILIATIONS)
            .whereEqualTo("cafeId", cafeId)
            .get()
            .await()
          reconSnap.documents.forEach { doc ->
            val submitted = doc.getBoolean("isSubmitted") ?: false
            val verified = doc.getBoolean("cashierVerified") ?: false
            val waiterName = doc.getString("waiterName").orEmpty().trim()
            val dateLabel = doc.getString("dateLabel").orEmpty().trim()
            if (submitted && !verified && waiterName.isNotBlank()) {
              pendingEodWaiters.add(if (dateLabel.isNotBlank()) "$waiterName ($dateLabel)" else waiterName)
            }
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.w("CafeAlertWorker", "Cloud refresh skipped (falling back to local Room): ${e.message}")
        }
      }

      // Local Room checks: strictly read from the Inventory Table (single source of truth for stock alerts)
      if (isManager) {
        invDao.getAllInventory().forEach { inv ->
          if (inv.current_stock <= inv.low_stock_threshold && seenAlertNames.add(inv.item_name)) {
            lowStockAlerts.add(
              LowStockAlert(
                itemName = inv.item_name,
                currentStock = inv.current_stock,
                threshold = inv.low_stock_threshold,
                unit = inv.unit
              )
            )
          }
        }
        if (pendingApprovalNames.isEmpty()) {
          db.userDao().getAllUsers().forEach { user ->
            val uRole = user.role.lowercase()
            val uIsMgr = uRole.contains("manager") || user.role.contains("ስራ አስኪያጅ")
            if (!uIsMgr && user.approvalStatus.equals(APPROVAL_STATUS_PENDING, ignoreCase = true)) {
              pendingApprovalNames.add(user.fullName)
            }
          }
        }
        CafeNotificationHelper.notifyLowStock(ctx, lowStockAlerts)
        CafeNotificationHelper.notifyPendingApprovals(ctx, pendingApprovalNames)
      }

      if (pendingEodWaiters.isEmpty()) {
        reconDao.getAllReconciliations().forEach { rec ->
          if (rec.isSubmitted && !rec.cashierVerified && rec.waiterName.isNotBlank()) {
            pendingEodWaiters.add(if (rec.dateLabel.isNotBlank()) "${rec.waiterName} (${rec.dateLabel})" else rec.waiterName)
          }
        }
      }
      CafeNotificationHelper.notifyPendingEodSubmissions(
        context = ctx,
        waiterNames = pendingEodWaiters,
        targetPortal = if (isManager) "MANAGER" else "CASHIER"
      )

      Result.success()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e("CafeAlertWorker", "Background alert check failed: ${e.message}", e)
      Result.retry()
    }
  }

  companion object {
    const val PENDING_INV_SYNC_PREFS = "gahwa_pending_inventory_sync"
    const val KEY_PENDING_UPSERTS = "pending_upserts"
    const val KEY_PENDING_DELETES = "pending_deletes"
  }
}
