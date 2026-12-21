package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.LowStockAlert

object CafeNotificationHelper {
  const val PREFS_NAME = "gahwa_notification_prefs"
  private const val KEY_BG_ALERTS_ENABLED = "background_alerts_enabled"
  private const val KEY_LAST_LOW_STOCK_SIG = "last_low_stock_sig"
  private const val KEY_LAST_APPROVAL_SIG = "last_approval_sig"
  private const val KEY_LAST_EOD_SIG = "last_eod_sig"

  const val EXTRA_TARGET_PORTAL = "gahwa_target_portal"
  const val EXTRA_TARGET_MANAGER_TAB = "gahwa_target_manager_tab"

  private const val LOW_STOCK_CHANNEL_ID = "gahwa_low_stock_alerts"
  private const val LOW_STOCK_CHANNEL_NAME = "Low Stock Alerts (የክምችት ማንቂያ)"
  private const val LOW_STOCK_CHANNEL_DESC = "Notifies the manager when menu items or ingredients are low or out of stock."
  private const val LOW_STOCK_NOTIFICATION_ID = 4101

  private const val APPROVAL_CHANNEL_ID = "gahwa_staff_approvals"
  private const val APPROVAL_CHANNEL_NAME = "Staff Approvals (የሰራተኛ ፈቃድ)"
  private const val APPROVAL_CHANNEL_DESC = "Notifies the manager when a new staff account is waiting for approval."
  private const val APPROVAL_NOTIFICATION_ID = 4102

  private const val EOD_CHANNEL_ID = "gahwa_eod_reconciliations"
  private const val EOD_CHANNEL_NAME = "End-of-Day Reports (የእለት ማስረከቢያ)"
  private const val EOD_CHANNEL_DESC = "Notifies managers and cashiers when a waiter submits an end-of-day reconciliation."
  private const val EOD_NOTIFICATION_ID = 4103

  private const val TEST_NOTIFICATION_ID = 4199

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      createChannelIfMissing(
        manager,
        LOW_STOCK_CHANNEL_ID,
        LOW_STOCK_CHANNEL_NAME,
        LOW_STOCK_CHANNEL_DESC
      )
      createChannelIfMissing(
        manager,
        APPROVAL_CHANNEL_ID,
        APPROVAL_CHANNEL_NAME,
        APPROVAL_CHANNEL_DESC
      )
      createChannelIfMissing(
        manager,
        EOD_CHANNEL_ID,
        EOD_CHANNEL_NAME,
        EOD_CHANNEL_DESC
      )
    }
  }

  private fun createChannelIfMissing(
    manager: NotificationManager,
    id: String,
    name: String,
    descriptionText: String
  ) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.getNotificationChannel(id) == null) {
      val channel = NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
        description = descriptionText
        enableVibration(true)
      }
      manager.createNotificationChannel(channel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED &&
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    } else {
      NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
  }

  fun isBackgroundAlertsEnabled(context: Context): Boolean {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_BG_ALERTS_ENABLED, true)
  }

  fun setBackgroundAlertsEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_BG_ALERTS_ENABLED, enabled)
      .apply()
    if (enabled) {
      CafeNotificationScheduler.schedulePeriodicChecks(context)
    } else {
      CafeNotificationScheduler.cancelChecks(context)
    }
  }

  fun clearDeduplicationState(context: Context) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .remove(KEY_LAST_LOW_STOCK_SIG)
      .remove(KEY_LAST_APPROVAL_SIG)
      .remove(KEY_LAST_EOD_SIG)
      .apply()
  }

  private fun buildContentIntent(
    context: Context,
    requestCode: Int,
    targetPortal: String,
    targetManagerTab: String? = null
  ): PendingIntent {
    val launchIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_TARGET_PORTAL, targetPortal)
      if (!targetManagerTab.isNullOrBlank()) {
        putExtra(EXTRA_TARGET_MANAGER_TAB, targetManagerTab)
      }
    }
    return PendingIntent.getActivity(
      context,
      requestCode,
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
  }

  fun notifyLowStock(context: Context, alerts: List<LowStockAlert>, force: Boolean = false) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    if (alerts.isEmpty()) {
      prefs.edit().remove(KEY_LAST_LOW_STOCK_SIG).apply()
      return
    }
    val signature = alerts
      .sortedBy { it.itemName }
      .joinToString("|") { "${it.itemName}:${formatStockAmount(it.currentStock)}:${formatStockAmount(it.threshold)}" }
    if (!force && signature == prefs.getString(KEY_LAST_LOW_STOCK_SIG, null)) {
      return
    }

    ensureChannels(context)
    if (!hasNotificationPermission(context)) return

    val pendingIntent = buildContentIntent(
      context = context,
      requestCode = LOW_STOCK_NOTIFICATION_ID,
      targetPortal = "MANAGER",
      targetManagerTab = "STOCK_PROFIT"
    )

    val outOfStockCount = alerts.count { it.currentStock <= 0.0 }
    val title = if (alerts.size == 1) {
      val item = alerts.first()
      if (item.currentStock <= 0.0) {
        "አልቋል • Out of Stock: ${item.itemName}"
      } else {
        "ዝቅተኛ ክምችት • Low Stock: ${item.itemName}"
      }
    } else {
      "የክምችት ማንቂያ • ${alerts.size} Items Low on Stock"
    }

    val summaryLine = if (outOfStockCount > 0) {
      "$outOfStockCount አልቋል፣ ${alerts.size - outOfStockCount} ዝቅተኛ ክምችት ላይ ናቸው"
    } else {
      val first = alerts.first()
      "${first.itemName}: ${formatStockAmount(first.currentStock)} ${first.unit} ቀርቷል"
    }

    val detailedText = alerts.take(6).joinToString("\n") { alert ->
      val statusLabel = if (alert.currentStock <= 0.0) "አልቋል (0" else "ቀሪ (${formatStockAmount(alert.currentStock)}"
      "• ${alert.itemName}: $statusLabel ${alert.unit} / ማንቂያ ${formatStockAmount(alert.threshold)})"
    } + if (alerts.size > 6) "\n+ ${alerts.size - 6} more items..." else ""

    val builder = NotificationCompat.Builder(context, LOW_STOCK_CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(title)
      .setContentText(summaryLine)
      .setStyle(NotificationCompat.BigTextStyle().bigText(detailedText))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)

    if (postNotification(context, LOW_STOCK_NOTIFICATION_ID, builder)) {
      prefs.edit().putString(KEY_LAST_LOW_STOCK_SIG, signature).apply()
    }
  }

  fun notifyPendingApprovals(context: Context, pendingNames: List<String>, force: Boolean = false) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val cleanNames = pendingNames.map { it.trim() }.filter { it.isNotBlank() }.sorted()
    if (cleanNames.isEmpty()) {
      prefs.edit().remove(KEY_LAST_APPROVAL_SIG).apply()
      return
    }
    val signature = cleanNames.joinToString("|")
    if (!force && signature == prefs.getString(KEY_LAST_APPROVAL_SIG, null)) {
      return
    }

    ensureChannels(context)
    if (!hasNotificationPermission(context)) return

    val pendingIntent = buildContentIntent(
      context = context,
      requestCode = APPROVAL_NOTIFICATION_ID,
      targetPortal = "MANAGER",
      targetManagerTab = "STAFF_LIST"
    )

    val title = if (cleanNames.size == 1) {
      "የሰራተኛ ፈቃድ ጥያቄ • Approval Needed"
    } else {
      "${cleanNames.size} ሰራተኞች ፈቃድ እየጠበቁ ነው"
    }
    val body = cleanNames.take(5).joinToString(", ") +
      if (cleanNames.size > 5) " +${cleanNames.size - 5} more" else ""

    val builder = NotificationCompat.Builder(context, APPROVAL_CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText("እባክዎ መግቢያ ፈቃድ ይስጡ:\n• " + cleanNames.take(6).joinToString("\n• ")))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_MESSAGE)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)

    if (postNotification(context, APPROVAL_NOTIFICATION_ID, builder)) {
      prefs.edit().putString(KEY_LAST_APPROVAL_SIG, signature).apply()
    }
  }

  fun notifyPendingEodSubmissions(
    context: Context,
    waiterNames: List<String>,
    targetPortal: String,
    force: Boolean = false
  ) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val cleanNames = waiterNames.map { it.trim() }.filter { it.isNotBlank() }.sorted()
    if (cleanNames.isEmpty()) {
      prefs.edit().remove(KEY_LAST_EOD_SIG).apply()
      return
    }
    val signature = cleanNames.joinToString("|")
    if (!force && signature == prefs.getString(KEY_LAST_EOD_SIG, null)) {
      return
    }

    ensureChannels(context)
    if (!hasNotificationPermission(context)) return

    val pendingIntent = buildContentIntent(
      context = context,
      requestCode = EOD_NOTIFICATION_ID,
      targetPortal = targetPortal
    )

    val title = if (cleanNames.size == 1) {
      "የእለት ማስረከቢያ • EOD Submitted"
    } else {
      "${cleanNames.size} የእለት ማስረከቢያዎች ማረጋገጫ ይጠብቃሉ"
    }
    val body = cleanNames.take(5).joinToString(", ") +
      if (cleanNames.size > 5) " +${cleanNames.size - 5} more" else ""

    val builder = NotificationCompat.Builder(context, EOD_CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText("ማረጋገጫ የሚጠብቁ አስተናጋጆች:\n• " + cleanNames.take(6).joinToString("\n• ")))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_STATUS)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)

    if (postNotification(context, EOD_NOTIFICATION_ID, builder)) {
      prefs.edit().putString(KEY_LAST_EOD_SIG, signature).apply()
    }
  }

  fun notifyTestAlert(context: Context): Boolean {
    ensureChannels(context)
    if (!hasNotificationPermission(context)) return false
    val pendingIntent = buildContentIntent(
      context = context,
      requestCode = TEST_NOTIFICATION_ID,
      targetPortal = "MANAGER"
    )
    val builder = NotificationCompat.Builder(context, LOW_STOCK_CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle("ጋህዋ ካፌ • Notifications Active")
      .setContentText("Background alerts are enabled for stock, approvals, and EOD reports.")
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
    return postNotification(context, TEST_NOTIFICATION_ID, builder)
  }

  private fun postNotification(
    context: Context,
    notificationId: Int,
    builder: NotificationCompat.Builder
  ): Boolean {
    return try {
      NotificationManagerCompat.from(context).notify(notificationId, builder.build())
      true
    } catch (_: SecurityException) {
      false
    }
  }

  private fun formatStockAmount(value: Double): String {
    return if (value % 1.0 == 0.0) {
      value.toInt().toString()
    } else {
      String.format(java.util.Locale.US, "%.1f", value)
    }
  }
}
