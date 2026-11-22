package com.example.data

import com.example.base.FirestoreEmulatorTestBase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class DeviceLicenseRepositoryRuleTest : FirestoreEmulatorTestBase() {

  private fun uniqueDeviceId(): String {
    val suffix = UUID.randomUUID().toString().replace("-", "").take(8).uppercase()
    return "DEV-$suffix"
  }

  @Test
  fun syncCustomerTrialStatus_authenticatedCustomer_createsAppDeviceWithIsAllowedFalse() = runBlocking {
    val uid = signInTestUser(ALICE_EMAIL)
    val repo = DeviceLicenseRepository(firestore, auth)
    val deviceId = uniqueDeviceId()

    val result = withTimeout(OP_TIMEOUT_MS) {
      repo.syncCustomerTrialStatus(
        deviceId = deviceId,
        trialStartMs = 1700000000000L,
        daysElapsed = 3,
        isExpired = false,
        cafeName = "Gahwa Bole"
      )
    }
    assertTrue("Expected trial sync success, got ${result.exceptionOrNull()}", result.isSuccess)
    val device = result.getOrNull()
    assertNotNull(device)
    assertEquals(deviceId, device?.deviceId)
    assertEquals(uid, device?.userId)
    assertEquals("TRIAL", device?.status)
    assertFalse(device?.isAllowed ?: true)
  }

  @Test
  fun observeDeviceLicense_unauthenticatedUser_failsWithPermissionDenied() = runBlocking {
    auth.signOut()
    val repo = DeviceLicenseRepository(firestore, auth)
    val docRef = firestore.collection(DeviceLicenseRepository.COLLECTION_APP_DEVICES).document(uniqueDeviceId())

    val exception = try {
      withTimeout(FLOW_TIMEOUT_MS) {
        repo.observeDeviceLicense(docRef.id).first()
      }
      null
    } catch (e: Exception) {
      e
    }
    assertNotNull("Expected rejection for unauthenticated observeDeviceLicense", exception)
  }

  @Test
  fun directCustomerSelfAllow_failsWithPermissionDenied() = runBlocking {
    val uid = signInTestUser(ALICE_EMAIL)
    val repo = DeviceLicenseRepository(firestore, auth)
    val deviceId = uniqueDeviceId()

    val syncRes = withTimeout(OP_TIMEOUT_MS) {
      repo.syncCustomerTrialStatus(
        deviceId = deviceId,
        trialStartMs = 1700000000000L,
        daysElapsed = 14,
        isExpired = true,
        cafeName = "Gahwa Piassa"
      )
    }
    assertTrue(syncRes.isSuccess)

    // Customer directly trying to flip isAllowed -> true MUST be denied by Firestore rules
    val thrown = try {
      withTimeout(OP_TIMEOUT_MS) {
        firestore.collection(DeviceLicenseRepository.COLLECTION_APP_DEVICES)
          .document(deviceId)
          .update(
            mapOf(
              "isAllowed" to true,
              "updatedAt" to FieldValue.serverTimestamp()
            )
          )
          .await()
      }
      null
    } catch (e: Exception) {
      e
    }
    val firestoreException = thrown?.unwrapFirestoreException()
    assertNotNull("Expected FirebaseFirestoreException for customer $uid, got $thrown", firestoreException)
    assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreException?.code)
  }

  @Test
  fun crossUserRead_differentCustomer_failsWithPermissionDenied() = runBlocking {
    signInTestUser(ALICE_EMAIL)
    val aliceRepo = DeviceLicenseRepository(firestore, auth)
    val deviceId = uniqueDeviceId()

    val syncRes = withTimeout(OP_TIMEOUT_MS) {
      aliceRepo.syncCustomerTrialStatus(
        deviceId = deviceId,
        trialStartMs = 1700000000000L,
        daysElapsed = 1,
        isExpired = false,
        cafeName = "Alice Cafe"
      )
    }
    assertTrue(syncRes.isSuccess)

    // Sign in as Bob and attempt to read Alice's app_devices document
    signInTestUser(BOB_EMAIL)
    val thrown = try {
      withTimeout(OP_TIMEOUT_MS) {
        firestore.collection(DeviceLicenseRepository.COLLECTION_APP_DEVICES)
          .document(deviceId)
          .get()
          .await()
      }
      null
    } catch (e: Exception) {
      e
    }
    val firestoreException = thrown?.unwrapFirestoreException()
    assertNotNull("Expected PERMISSION_DENIED on cross-user app_devices read", firestoreException)
    assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreException?.code)
  }

  @Test
  fun firebaseConsole_togglesIsAllowedTrue_unlocksCustomerInRealtime() = runBlocking {
    // 1. Customer device registers under app_devices/{deviceId} with isAllowed = false
    signInTestUser(ALICE_EMAIL)
    val customerRepo = DeviceLicenseRepository(firestore, auth)
    val deviceId = uniqueDeviceId()
    val initRes = withTimeout(OP_TIMEOUT_MS) {
      customerRepo.syncCustomerTrialStatus(
        deviceId = deviceId,
        trialStartMs = 1700000000000L,
        daysElapsed = 15,
        isExpired = true,
        cafeName = "Gahwa Kazanchis"
      )
    }
    assertTrue(initRes.isSuccess)
    assertFalse(initRes.getOrNull()?.isAllowed ?: true)

    // 2. Owner opens Firebase Console -> Firestore Database -> app_devices -> {deviceId}
    // and changes isAllowed from false -> true
    toggleAppDeviceAllowedViaConsoleRest(deviceId, isAllowed = true)

    // 3. Customer app listener immediately receives isAllowed == true and unlocks automatically
    val liveDevice = withTimeout(FLOW_TIMEOUT_MS) {
      customerRepo.observeDeviceLicense(deviceId).first { it?.isAllowed == true }
    }
    assertNotNull(liveDevice)
    assertTrue(liveDevice?.isAllowed == true)
  }

  private companion object {
    const val ALICE_EMAIL = "alice_cafe@test.com"
    const val BOB_EMAIL = "bob_cafe@test.com"
    const val OP_TIMEOUT_MS = 8000L
    const val FLOW_TIMEOUT_MS = 8000L
  }
}
