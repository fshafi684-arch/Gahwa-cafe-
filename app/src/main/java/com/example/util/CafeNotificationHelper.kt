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
  private const val LOW_STOCK_CHANNEL_ID = "gahwa_low_stock_alerts"
  private const val LOW_STOCK_CHANNEL_NAME = "Low Stock Alerts (የክምችት ማንቂያ)"
  private const val LOW_STOCK_CHANNEL_DESC = "Notifies the manager when menu items or ingredients are low or out of stock."
  private const val LOW_STOCK_NOTIFICATION_ID = 4101

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      val existing = manager.getNotificationChannel(LOW_STOCK_CHANNEL_ID)
      if (existing == null) {
        val channel = NotificationChannel(
          LOW_STOCK_CHANNEL_ID,
          LOW_STOCK_CHANNEL_NAME,
          NotificationManager.IMPORTANCE_HIGH
        ).apply {
          description = LOW_STOCK_CHANNEL_DESC
          enableVibration(true)
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun notifyLowStock(context: Context, alerts: List<LowStockAlert>) {
    if (alerts.isEmpty()) return
    ensureChannels(context)
    if (!hasNotificationPermission(context)) return

    val launchIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      0,
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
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

    try {
      NotificationManagerCompat.from(context).notify(LOW_STOCK_NOTIFICATION_ID, builder.build())
    } catch (_: SecurityException) {
      // Permission revoked concurrently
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
