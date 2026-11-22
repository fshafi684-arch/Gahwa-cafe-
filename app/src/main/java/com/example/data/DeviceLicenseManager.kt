package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import com.example.model.DeviceLicenseState
import com.example.model.LicenseAccessStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.util.UUID

class DeviceLicenseManager(
  private val clock: () -> Long = { System.currentTimeMillis() }
) {
  private val _licenseState = MutableStateFlow(DeviceLicenseState())
  val licenseState: StateFlow<DeviceLicenseState> = _licenseState.asStateFlow()

  private var cachedContext: Context? = null

  fun init(
    context: Context,
    latestSaleTimestampMs: Long = 0L,
    earliestKnownOrderTimestampMs: Long = 0L
  ): DeviceLicenseState {
    val appCtx = context.applicationContext
    cachedContext = appCtx
    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val deviceId = getOrCreateDeviceId(appCtx, prefs)
    val nowMs = clock()

    var trialStartMs = prefs.getLong(KEY_TRIAL_START_MS, 0L)
    if (trialStartMs <= 0L) {
      trialStartMs = if (earliestKnownOrderTimestampMs > 0L && earliestKnownOrderTimestampMs < nowMs) {
        earliestKnownOrderTimestampMs
      } else {
        nowMs
      }
      prefs.edit().putLong(KEY_TRIAL_START_MS, trialStartMs).apply()
    } else if (earliestKnownOrderTimestampMs in 1L until trialStartMs) {
      // Cannot make trial start newer than historical sales evidence
      trialStartMs = earliestKnownOrderTimestampMs
      prefs.edit().putLong(KEY_TRIAL_START_MS, trialStartMs).apply()
    }

    val prevMaxSeenMs = prefs.getLong(KEY_MAX_SEEN_CLOCK_MS, trialStartMs)
    val prevTamperFlag = prefs.getBoolean(KEY_CLOCK_TAMPERED, false)
    val isActivated = prefs.getBoolean(KEY_IS_LIFETIME_ACTIVATED, false)
    val activatedAtMs = if (prefs.contains(KEY_ACTIVATED_AT_MS)) prefs.getLong(KEY_ACTIVATED_AT_MS, 0L).takeIf { it > 0L } else null
    val activatedBy = prefs.getString(KEY_ACTIVATED_BY, null)
    val lastCloudSyncMs = if (prefs.contains(KEY_LAST_CLOUD_SYNC_MS)) prefs.getLong(KEY_LAST_CLOUD_SYNC_MS, 0L).takeIf { it > 0L } else null

    val evaluated = evaluateLicenseSnapshot(
      deviceId = deviceId,
      trialStartMs = trialStartMs,
      previousMaxSeenMs = prevMaxSeenMs,
      systemNowMs = nowMs,
      latestSaleTimestampMs = latestSaleTimestampMs,
      previouslyTamperFlagged = prevTamperFlag,
      isLifetimeActivated = isActivated,
      activatedAtMs = activatedAtMs,
      activatedBy = activatedBy,
      lastCloudSyncMs = lastCloudSyncMs
    )

    prefs.edit()
      .putLong(KEY_MAX_SEEN_CLOCK_MS, evaluated.maxSeenClockMs)
      .putBoolean(KEY_CLOCK_TAMPERED, evaluated.isClockTamperDetected)
      .apply()

    _licenseState.value = evaluated
    return evaluated
  }

  fun refreshEvaluation(
    latestSaleTimestampMs: Long = 0L,
    serverNowMs: Long = 0L
  ): DeviceLicenseState {
    val ctx = cachedContext
    val current = _licenseState.value
    val nowMs = maxOf(clock(), serverNowMs)

    if (ctx == null) {
      val start = if (current.trialStartMs > 0L) current.trialStartMs else nowMs
      val evaluated = evaluateLicenseSnapshot(
        deviceId = current.deviceId.ifBlank { "DEV-LOCAL1" },
        trialStartMs = start,
        previousMaxSeenMs = maxOf(current.maxSeenClockMs, start),
        systemNowMs = nowMs,
        latestSaleTimestampMs = latestSaleTimestampMs,
        previouslyTamperFlagged = current.isClockTamperDetected,
        isLifetimeActivated = current.isLifetimeActivated,
        activatedAtMs = current.activatedAtMs,
        activatedBy = current.activatedBy,
        lastCloudSyncMs = current.lastCloudSyncMs
      )
      _licenseState.value = evaluated
      return evaluated
    }

    val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val deviceId = getOrCreateDeviceId(ctx, prefs)
    val trialStartMs = prefs.getLong(KEY_TRIAL_START_MS, nowMs).let {
      if (it <= 0L) {
        prefs.edit().putLong(KEY_TRIAL_START_MS, nowMs).apply()
        nowMs
      } else it
    }
    val prevMaxSeenMs = prefs.getLong(KEY_MAX_SEEN_CLOCK_MS, trialStartMs)
    val prevTamper = prefs.getBoolean(KEY_CLOCK_TAMPERED, false)
    val isActivated = prefs.getBoolean(KEY_IS_LIFETIME_ACTIVATED, false)
    val activatedAtMs = prefs.getLong(KEY_ACTIVATED_AT_MS, 0L).takeIf { it > 0L }
    val activatedBy = prefs.getString(KEY_ACTIVATED_BY, null)
    val lastCloudSyncMs = prefs.getLong(KEY_LAST_CLOUD_SYNC_MS, 0L).takeIf { it > 0L }

    val evaluated = evaluateLicenseSnapshot(
      deviceId = deviceId,
      trialStartMs = trialStartMs,
      previousMaxSeenMs = prevMaxSeenMs,
      systemNowMs = nowMs,
      latestSaleTimestampMs = latestSaleTimestampMs,
      previouslyTamperFlagged = prevTamper,
      isLifetimeActivated = isActivated,
      activatedAtMs = activatedAtMs,
      activatedBy = activatedBy,
      lastCloudSyncMs = lastCloudSyncMs
    )

    prefs.edit()
      .putLong(KEY_MAX_SEEN_CLOCK_MS, evaluated.maxSeenClockMs)
      .putBoolean(KEY_CLOCK_TAMPERED, evaluated.isClockTamperDetected)
      .apply()

    _licenseState.value = evaluated
    return evaluated
  }

  fun markLifetimeActivated(
    activatedAtMs: Long? = null,
    activatedBy: String? = null
  ): DeviceLicenseState {
    val effectiveActivatedAt = activatedAtMs ?: clock()
    cachedContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()
      ?.putBoolean(KEY_IS_LIFETIME_ACTIVATED, true)
      ?.putLong(KEY_ACTIVATED_AT_MS, effectiveActivatedAt)
      ?.putString(KEY_ACTIVATED_BY, activatedBy ?: "Firebase Console (isAllowed)")
      ?.putBoolean(KEY_CLOCK_TAMPERED, false)
      ?.putLong(KEY_LAST_CLOUD_SYNC_MS, clock())
      ?.apply()

    val updated = _licenseState.value.copy(
      status = LicenseAccessStatus.LIFETIME_ACTIVATED,
      isLifetimeActivated = true,
      isClockTamperDetected = false,
      activatedAtMs = effectiveActivatedAt,
      activatedBy = activatedBy ?: "Firebase Console (isAllowed)",
      lastCloudSyncMs = clock()
    )
    _licenseState.value = updated
    return updated
  }

  fun updateLastCloudSync(timestampMs: Long = clock()) {
    cachedContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit()
      ?.putLong(KEY_LAST_CLOUD_SYNC_MS, timestampMs)
      ?.apply()
    _licenseState.value = _licenseState.value.copy(lastCloudSyncMs = timestampMs)
  }

  @SuppressLint("HardwareIds")
  private fun getOrCreateDeviceId(context: Context, prefs: android.content.SharedPreferences): String {
    val existing = prefs.getString(KEY_DEVICE_ID, null)
    if (!existing.isNullOrBlank() && existing.startsWith("DEV-")) {
      return existing
    }
    val rawAndroidId = try {
      Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    } catch (_: Exception) {
      null
    }
    val seed = if (!rawAndroidId.isNullOrBlank() && rawAndroidId != "9774d56d682e549c") {
      rawAndroidId
    } else {
      UUID.randomUUID().toString()
    }
    val formatted = formatDeterministicDeviceId(seed)
    prefs.edit().putString(KEY_DEVICE_ID, formatted).apply()
    return formatted
  }

  companion object {
    const val PREFS_NAME = "gahwa_license_vault"
    private const val KEY_DEVICE_ID = "device_id"
    private const val KEY_TRIAL_START_MS = "trial_start_ms"
    private const val KEY_MAX_SEEN_CLOCK_MS = "max_seen_clock_ms"
    private const val KEY_CLOCK_TAMPERED = "clock_tampered"
    private const val KEY_IS_LIFETIME_ACTIVATED = "is_lifetime_activated"
    private const val KEY_ACTIVATED_AT_MS = "activated_at_ms"
    private const val KEY_ACTIVATED_BY = "activated_by"
    private const val KEY_LAST_CLOUD_SYNC_MS = "last_cloud_sync_ms"

    const val OWNER_CBE_ACCOUNT = "1000720110052"
    const val OWNER_TELEBIRR_NUMBER = "0962493036"
    const val TRIAL_DURATION_DAYS = 14
    const val DAY_MS = 24L * 60L * 60L * 1000L
    const val TRIAL_DURATION_MS = TRIAL_DURATION_DAYS * DAY_MS
    const val CLOCK_ROLLBACK_TOLERANCE_MS = 6L * 60L * 60L * 1000L

    fun formatDeterministicDeviceId(rawSeed: String): String {
      val digest = MessageDigest.getInstance("SHA-256")
        .digest("$rawSeed:gahwa_cafe_license_v1".toByteArray(Charsets.UTF_8))
      val hex = digest.joinToString("") { "%02X".format(it) }
      return "DEV-${hex.take(5)}"
    }

    /**
     * Pure anti-tamper 14-day trial evaluator.
     * - Monotonically advances high-water clock using system clock, previous max-seen clock, and latest sale timestamp.
     * - Detects backward clock manipulation if system clock is set earlier than recorded sales/high-water mark.
     * - Automatically locks on Day 15 (elapsed >= 14 days) unless lifetime activated.
     */
    fun evaluateLicenseSnapshot(
      deviceId: String,
      trialStartMs: Long,
      previousMaxSeenMs: Long,
      systemNowMs: Long,
      latestSaleTimestampMs: Long = 0L,
      previouslyTamperFlagged: Boolean = false,
      isLifetimeActivated: Boolean = false,
      activatedAtMs: Long? = null,
      activatedBy: String? = null,
      lastCloudSyncMs: Long? = null
    ): DeviceLicenseState {
      val highestRecordedEvidenceMs = maxOf(trialStartMs, previousMaxSeenMs, latestSaleTimestampMs)
      val rollbackDetected = (systemNowMs + CLOCK_ROLLBACK_TOLERANCE_MS) < highestRecordedEvidenceMs
      val isTampered = previouslyTamperFlagged || rollbackDetected
      val effectiveNowMs = maxOf(systemNowMs, highestRecordedEvidenceMs)
      val elapsedMs = (effectiveNowMs - trialStartMs).coerceAtLeast(0L)
      val daysElapsed = (elapsedMs / DAY_MS).toInt()
      val expired = elapsedMs >= TRIAL_DURATION_MS
      val daysRemaining = if (expired) {
        0
      } else {
        ((TRIAL_DURATION_MS - elapsedMs + DAY_MS - 1L) / DAY_MS).toInt().coerceIn(1, TRIAL_DURATION_DAYS)
      }

      val status = when {
        isLifetimeActivated -> LicenseAccessStatus.LIFETIME_ACTIVATED
        isTampered -> LicenseAccessStatus.LOCKED_TAMPERED
        expired -> LicenseAccessStatus.LOCKED_EXPIRED
        else -> LicenseAccessStatus.TRIAL_ACTIVE
      }

      return DeviceLicenseState(
        deviceId = deviceId,
        status = status,
        trialStartMs = trialStartMs,
        maxSeenClockMs = effectiveNowMs,
        trialDurationDays = TRIAL_DURATION_DAYS,
        daysElapsed = daysElapsed,
        daysRemaining = daysRemaining,
        isClockTamperDetected = isTampered && !isLifetimeActivated,
        isLifetimeActivated = isLifetimeActivated,
        activatedAtMs = activatedAtMs,
        activatedBy = activatedBy,
        lastCloudSyncMs = lastCloudSyncMs
      )
    }
  }
}
