package com.example

import com.example.data.DeviceLicenseManager
import com.example.model.LicenseAccessStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceLicenseTest {

  private val startMs = 1_700_000_000_000L
  private val dayMs = DeviceLicenseManager.DAY_MS

  @Test
  fun testDeterministicDeviceIdFormat() {
    val id1 = DeviceLicenseManager.formatDeterministicDeviceId("abc123android")
    val id2 = DeviceLicenseManager.formatDeterministicDeviceId("abc123android")
    val id3 = DeviceLicenseManager.formatDeterministicDeviceId("other_device")

    assertTrue("Device ID must start with DEV-", id1.startsWith("DEV-"))
    assertEquals(9, id1.length) // "DEV-" + 5 hex chars
    assertEquals("Same seed should yield identical ID", id1, id2)
    assertFalse("Different seeds should differ", id1 == id3)
  }

  @Test
  fun testTrialActiveThroughDay14() {
    // Day 0 (fresh install)
    val day0 = DeviceLicenseManager.evaluateLicenseSnapshot(
      deviceId = "DEV-8F92A",
      trialStartMs = startMs,
      previousMaxSeenMs = startMs,
      systemNowMs = startMs
    )
    assertEquals(LicenseAccessStatus.TRIAL_ACTIVE, day0.status)
    assertFalse(day0.isLocked)
    assertEquals(14, day0.daysRemaining)
    assertEquals(0, day0.daysElapsed)

    // Day 14 (13 days, 23 hours elapsed -> still active, 1 day remaining)
    val almostEnd = startMs + (14L * dayMs) - 3600_000L
    val day14End = DeviceLicenseManager.evaluateLicenseSnapshot(
      deviceId = "DEV-8F92A",
      trialStartMs = startMs,
      previousMaxSeenMs = almostEnd,
      systemNowMs = almostEnd
    )
    assertEquals(LicenseAccessStatus.TRIAL_ACTIVE, day14End.status)
    assertFalse(day14End.isLocked)
    assertEquals(1, day14End.daysRemaining)
  }

  @Test
  fun testAutoLocksOnDay15() {
    val day15Start = startMs + DeviceLicenseManager.TRIAL_DURATION_MS
    val expired = DeviceLicenseManager.evaluateLicenseSnapshot(
      deviceId = "DEV-8F92A",
      trialStartMs = startMs,
      previousMaxSeenMs = startMs + (13L * dayMs),
      systemNowMs = day15Start
    )
    assertEquals(LicenseAccessStatus.LOCKED_EXPIRED, expired.status)
    assertTrue("App must auto-lock once Day 15 starts", expired.isLocked)
    assertEquals(0, expired.daysRemaining)
    assertEquals(14, expired.daysElapsed)
  }

  @Test
  fun testClockRollbackAgainstLastSaleBlocksTampering() {
    // Cafe recorded a sale on Day 15
    val lastSaleOnDay15 = startMs + (14L * dayMs) + (2L * 3600_000L)
    // User turns device clock backward to Day 2
    val rolledBackClock = startMs + (2L * dayMs)

    val result = DeviceLicenseManager.evaluateLicenseSnapshot(
      deviceId = "DEV-8F92A",
      trialStartMs = startMs,
      previousMaxSeenMs = startMs + (10L * dayMs),
      systemNowMs = rolledBackClock,
      latestSaleTimestampMs = lastSaleOnDay15
    )

    assertTrue("Clock rollback behind recorded sale must be locked", result.isLocked)
    assertEquals(LicenseAccessStatus.LOCKED_TAMPERED, result.status)
    assertTrue("Tamper flag must be raised", result.isClockTamperDetected)
    assertTrue("Monotonic clock cannot move backwards", result.maxSeenClockMs >= lastSaleOnDay15)
  }

  @Test
  fun testMidTrialClockRollbackBlocksCheating() {
    // Last seen Day 10, user rolls clock backward by 5 days to Day 5
    val maxSeenDay10 = startMs + (10L * dayMs)
    val rolledBackDay5 = startMs + (5L * dayMs)

    val result = DeviceLicenseManager.evaluateLicenseSnapshot(
      deviceId = "DEV-8F92A",
      trialStartMs = startMs,
      previousMaxSeenMs = maxSeenDay10,
      systemNowMs = rolledBackDay5
    )

    assertEquals(LicenseAccessStatus.LOCKED_TAMPERED, result.status)
    assertTrue(result.isLocked)
    assertTrue(result.isClockTamperDetected)
    assertEquals(maxSeenDay10, result.maxSeenClockMs)
  }

  @Test
  fun testLifetimeActivationUnlocksPermanently() {
    val result = DeviceLicenseManager.evaluateLicenseSnapshot(
      deviceId = "DEV-8F92A",
      trialStartMs = startMs,
      previousMaxSeenMs = startMs + (30L * dayMs),
      systemNowMs = startMs + (2L * dayMs), // Even if clock was rolled back after activation
      latestSaleTimestampMs = startMs + (30L * dayMs),
      previouslyTamperFlagged = true,
      isLifetimeActivated = true,
      activatedAtMs = startMs + (15L * dayMs),
      activatedBy = "Firebase Console (isAllowed)"
    )

    assertEquals(LicenseAccessStatus.LIFETIME_ACTIVATED, result.status)
    assertFalse("Lifetime activated devices must remain unlocked", result.isLocked)
    assertFalse("Clock tamper lock must not affect lifetime licensed users", result.isClockTamperDetected)
    assertTrue(result.isLifetimeActivated)
  }
}
