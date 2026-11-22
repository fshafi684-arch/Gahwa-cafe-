package com.example.data

import com.example.base.FirestoreEmulatorTestBase
import com.example.model.APPROVAL_STATUS_APPROVED
import com.example.model.APPROVAL_STATUS_PENDING
import com.example.model.MSG_WAITING_FOR_ADMIN_APPROVAL
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class UserApprovalRuleTest : FirestoreEmulatorTestBase() {

  private fun uniqueSuffix(): String =
    UUID.randomUUID().toString().replace("-", "").take(8).lowercase()

  @Test
  fun registerStaff_syncsPendingStatusToFirestore_andBlocksSelfApproval() = runBlocking {
    val suffix = uniqueSuffix()
    val mgrEmail = "mgr_$suffix@gahwa.test"
    val staffEmail = "waiter_$suffix@gahwa.test"
    val staffPhone = "0911${suffix.filter { it.isDigit() }.padEnd(6, '7').take(6)}"

    val repo = CafeRepository()
    repo.attachFirebaseSyncServiceForTesting(FirebaseSyncService(firestore, auth))

    // 1. Register sole Manager while signed in as mgrUid
    val mgrUid = signInTestUser(mgrEmail)
    val mgrRes = withTimeout(OP_TIMEOUT_MS) {
      repo.registerUser(
        fullName = "Cafe Manager",
        email = mgrEmail,
        role = "Manager (ስራ አስኪያጅ)",
        pin = "5555",
        phone = "0911000001"
      )
    }
    assertTrue("Manager registration failed: ${mgrRes.exceptionOrNull()}", mgrRes.isSuccess)
    assertEquals(APPROVAL_STATUS_APPROVED, mgrRes.getOrNull()?.approvalStatus)

    val mgrUserDoc = withTimeout(OP_TIMEOUT_MS) {
      firestore.collection(FirebaseSyncService.COLLECTION_USERS).document(mgrUid).get().await()
    }
    assertEquals(true, mgrUserDoc.getBoolean("isManager"))
    assertEquals(APPROVAL_STATUS_APPROVED, mgrUserDoc.getString("approvalStatus"))

    // 2. Staff registers while signed in as staffUid -> defaults to 'pending'
    val staffUid = signInTestUser(staffEmail)
    val staffRes = withTimeout(OP_TIMEOUT_MS) {
      repo.registerUser(
        fullName = "Dawit Waiter",
        email = staffEmail,
        role = "Waitstaff / አስተናጋጅ",
        pin = "4321",
        phone = staffPhone
      )
    }
    assertTrue("Staff registration failed: ${staffRes.exceptionOrNull()}", staffRes.isSuccess)
    val staffProfile = staffRes.getOrNull()!!
    assertEquals(APPROVAL_STATUS_PENDING, staffProfile.approvalStatus)
    assertFalse("Pending staff must not start logged in", staffProfile.isLoggedIn)

    val staffAccount = repo.registeredAccounts.value.first { it.email == staffEmail }
    val userDocSnap = withTimeout(OP_TIMEOUT_MS) {
      firestore.collection(FirebaseSyncService.COLLECTION_USERS).document(staffUid).get().await()
    }
    assertEquals(APPROVAL_STATUS_PENDING, userDocSnap.getString("approvalStatus"))

    val staffDocSnap = withTimeout(OP_TIMEOUT_MS) {
      firestore.collection(FirebaseSyncService.COLLECTION_STAFF_ACCOUNTS).document(staffAccount.id).get().await()
    }
    assertEquals(APPROVAL_STATUS_PENDING, staffDocSnap.getString("approvalStatus"))

    // 3. Staff cannot log in via email OR phone while still 'pending'
    val loginByEmail = withTimeout(OP_TIMEOUT_MS) { repo.authenticateUser(staffEmail, "4321") }
    assertTrue(loginByEmail.isFailure)
    assertEquals(MSG_WAITING_FOR_ADMIN_APPROVAL, loginByEmail.exceptionOrNull()?.message)

    val loginByPhone = withTimeout(OP_TIMEOUT_MS) { repo.authenticateUser(staffPhone, "4321") }
    assertTrue(loginByPhone.isFailure)
    assertEquals(MSG_WAITING_FOR_ADMIN_APPROVAL, loginByPhone.exceptionOrNull()?.message)

    // 4. Staff attempting direct self-approval in Firestore MUST fail with PERMISSION_DENIED
    val selfUserErr = try {
      withTimeout(OP_TIMEOUT_MS) {
        firestore.collection(FirebaseSyncService.COLLECTION_USERS)
          .document(staffUid)
          .update(
            mapOf(
              "approvalStatus" to APPROVAL_STATUS_APPROVED,
              "updatedAt" to FieldValue.serverTimestamp()
            )
          )
          .await()
      }
      null
    } catch (e: Exception) {
      e
    }
    assertEquals(
      FirebaseFirestoreException.Code.PERMISSION_DENIED,
      selfUserErr?.unwrapFirestoreException()?.code
    )

    val selfStaffErr = try {
      withTimeout(OP_TIMEOUT_MS) {
        firestore.collection(FirebaseSyncService.COLLECTION_STAFF_ACCOUNTS)
          .document(staffAccount.id)
          .update(
            mapOf(
              "approvalStatus" to APPROVAL_STATUS_APPROVED,
              "updatedAt" to FieldValue.serverTimestamp()
            )
          )
          .await()
      }
      null
    } catch (e: Exception) {
      e
    }
    assertEquals(
      FirebaseFirestoreException.Code.PERMISSION_DENIED,
      selfStaffErr?.unwrapFirestoreException()?.code
    )
  }

  @Test
  fun approvedManager_togglesStaffApproval_inFirestore_grantsAndRevokesAccess() = runBlocking {
    val suffix = uniqueSuffix()
    val mgrEmail = "mgr2_$suffix@gahwa.test"
    val staffEmail = "cashier_$suffix@gahwa.test"
    val staffPhone = "0922${suffix.filter { it.isDigit() }.padEnd(6, '8').take(6)}"

    val repo = CafeRepository()
    repo.attachFirebaseSyncServiceForTesting(FirebaseSyncService(firestore, auth))

    // Manager registers first
    signInTestUser(mgrEmail)
    assertTrue(
      withTimeout(OP_TIMEOUT_MS) {
        repo.registerUser("Sole Owner", mgrEmail, "Manager (ስራ አስኪያጅ)", "9988", "0911000002")
      }.isSuccess
    )

    // Cashier registers under their own Auth UID -> 'pending'
    val staffUid = signInTestUser(staffEmail)
    assertTrue(
      withTimeout(OP_TIMEOUT_MS) {
        repo.registerUser("Hana Cashier", staffEmail, "Cashier / ገንዘብ ያዥ", "2468", staffPhone)
      }.isSuccess
    )
    val cashierAccount = repo.registeredAccounts.value.first { it.email == staffEmail }
    assertFalse(cashierAccount.isApproved)

    // Manager signs back in and toggles Cashier -> 'approved' via repository
    signInTestUser(mgrEmail)
    val approveRes = withTimeout(OP_TIMEOUT_MS) {
      repo.setUserApprovalStatus(cashierAccount.id, APPROVAL_STATUS_APPROVED)
    }
    assertTrue("Manager approval failed: ${approveRes.exceptionOrNull()}", approveRes.isSuccess)
    assertTrue(repo.registeredAccounts.value.first { it.id == cashierAccount.id }.isApproved)

    val approvedStaffDoc = withTimeout(OP_TIMEOUT_MS) {
      firestore.collection(FirebaseSyncService.COLLECTION_STAFF_ACCOUNTS).document(cashierAccount.id).get().await()
    }
    assertEquals(APPROVAL_STATUS_APPROVED, approvedStaffDoc.getString("approvalStatus"))

    val approvedUserDoc = withTimeout(OP_TIMEOUT_MS) {
      firestore.collection(FirebaseSyncService.COLLECTION_USERS).document(staffUid).get().await()
    }
    assertEquals(APPROVAL_STATUS_APPROVED, approvedUserDoc.getString("approvalStatus"))

    // Cashier logs in with BOTH Phone+Password AND Email+Password after approval
    signInTestUser(staffEmail)
    val emailLogin = withTimeout(OP_TIMEOUT_MS) { repo.authenticateUser(staffEmail, "2468") }
    assertTrue("Approved staff login by email failed: ${emailLogin.exceptionOrNull()}", emailLogin.isSuccess)

    val phoneLogin = withTimeout(OP_TIMEOUT_MS) { repo.authenticateUser(staffPhone, "2468") }
    assertTrue("Approved staff login by phone failed: ${phoneLogin.exceptionOrNull()}", phoneLogin.isSuccess)

    // Manager revokes approval back to 'pending' -> login immediately blocks with Waiting for Admin Approval
    signInTestUser(mgrEmail)
    val revokeRes = withTimeout(OP_TIMEOUT_MS) {
      repo.setUserApprovalStatus(cashierAccount.id, APPROVAL_STATUS_PENDING)
    }
    assertTrue(revokeRes.isSuccess)

    signInTestUser(staffEmail)
    val blockedAfterRevoke = withTimeout(OP_TIMEOUT_MS) { repo.authenticateUser(staffPhone, "2468") }
    assertTrue(blockedAfterRevoke.isFailure)
    assertEquals(MSG_WAITING_FOR_ADMIN_APPROVAL, blockedAfterRevoke.exceptionOrNull()?.message)
  }

  @Test
  fun unauthenticatedCaller_cannotModifyStaffApproval_failsWithPermissionDenied() = runBlocking {
    val suffix = uniqueSuffix()
    val staffEmail = "unauth_$suffix@gahwa.test"
    val staffUid = signInTestUser(staffEmail)
    val repo = CafeRepository()
    repo.attachFirebaseSyncServiceForTesting(FirebaseSyncService(firestore, auth))

    assertTrue(
      withTimeout(OP_TIMEOUT_MS) {
        repo.registerUser("No Auth Target", staffEmail, "Chef / ማብሰያ", "1212", "0933112233")
      }.isSuccess
    )
    val staffAcc = repo.registeredAccounts.value.first { it.email == staffEmail }

    auth.signOut()
    val err = try {
      withTimeout(OP_TIMEOUT_MS) {
        firestore.collection(FirebaseSyncService.COLLECTION_STAFF_ACCOUNTS)
          .document(staffAcc.id)
          .update("approvalStatus", APPROVAL_STATUS_APPROVED)
          .await()
      }
      null
    } catch (e: Exception) {
      e
    }
    assertNotNull("Expected PERMISSION_DENIED for signed-out caller on staff_accounts", err)
    assertEquals(
      FirebaseFirestoreException.Code.PERMISSION_DENIED,
      err?.unwrapFirestoreException()?.code
    )

    val userErr = try {
      withTimeout(OP_TIMEOUT_MS) {
        firestore.collection(FirebaseSyncService.COLLECTION_USERS)
          .document(staffUid)
          .update("approvalStatus", APPROVAL_STATUS_APPROVED)
          .await()
      }
      null
    } catch (e: Exception) {
      e
    }
    assertNotNull("Expected PERMISSION_DENIED for signed-out caller on users", userErr)
    assertEquals(
      FirebaseFirestoreException.Code.PERMISSION_DENIED,
      userErr?.unwrapFirestoreException()?.code
    )
  }

  private companion object {
    const val OP_TIMEOUT_MS = 8000L
  }
}
