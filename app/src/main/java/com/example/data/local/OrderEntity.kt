package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.CafeOrder
import com.example.model.OrderItem
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import org.json.JSONArray
import org.json.JSONObject

/**
 * Room Database entity representing a Cafe Order.
 * Includes exact timestamp (epoch milliseconds) for tracking duration and prioritizing kitchen items.
 */
@Entity(tableName = "cafe_orders")
data class OrderEntity(
  @PrimaryKey val id: String,
  val orderNumber: Int,
  val tableNumber: Int,
  val tableLocation: String,
  val waiterName: String,
  val timeAgo: String,
  val status: String,
  val timestamp: Long = System.currentTimeMillis(),
  val itemsJson: String = "[]",
  val isTakeaway: Boolean = false,
  val takeawayFee: Double = 0.0,
  val paymentStatus: String = "PENDING",
  val paymentMethod: String? = null,
  val amountTendered: Double? = null,
  val changeGiven: Double? = null,
  val transactionRef: String? = null,
  val paidAt: Long? = null,
  val cashierVerified: Boolean = false,
  val cashierVerifiedBy: String? = null,
  val cashierVerifiedAt: Long? = null,
  val cashierVerificationMethod: String? = null,
  val cashierNote: String? = null,
  val bankTransferRef: String? = null,
  val isSynced: Boolean = false,
  val syncPending: Boolean = true,
  val total_sale_price: Double = 0.0,
  val cogs: Double = 0.0,
  val net_profit: Double = 0.0
) {
  fun toDomainModel(): CafeOrder {
    val itemsList = mutableListOf<OrderItem>()
    try {
      val jsonArray = JSONArray(itemsJson)
      for (i in 0 until jsonArray.length()) {
        val obj = jsonArray.getJSONObject(i)
        itemsList.add(
          OrderItem(
            menuItemId = obj.optString("menuItemId", ""),
            name = obj.optString("name", ""),
            quantity = obj.optInt("quantity", 1),
            unitPrice = obj.optDouble("unitPrice", 0.0),
            unitCost = obj.optDouble("unitCost", 0.0),
            isPackaged = obj.optBoolean("isPackaged", false),
            packagedQuantity = obj.optInt("packagedQuantity", 0)
          )
        )
      }
    } catch (e: Exception) {
      // Return whatever parsed
    }

    val orderStatus = try {
      OrderStatus.valueOf(status)
    } catch (e: Exception) {
      OrderStatus.PREPARING
    }

    val pStatus = try {
      PaymentStatus.valueOf(paymentStatus)
    } catch (e: Exception) {
      PaymentStatus.PENDING
    }

    val pMethod = paymentMethod?.let {
      try {
        PaymentMethod.valueOf(it)
      } catch (e: Exception) {
        null
      }
    }

    val cMethod = cashierVerificationMethod?.let {
      try {
        PaymentMethod.valueOf(it)
      } catch (e: Exception) {
        null
      }
    }

    return CafeOrder(
      id = id,
      orderNumber = orderNumber,
      tableNumber = tableNumber,
      tableLocation = tableLocation,
      waiterName = waiterName,
      timeAgo = timeAgo,
      items = itemsList,
      status = orderStatus,
      timestamp = timestamp,
      isTakeaway = isTakeaway,
      takeawayFee = takeawayFee,
      paymentStatus = pStatus,
      paymentMethod = pMethod,
      amountTendered = amountTendered,
      changeGiven = changeGiven,
      transactionRef = transactionRef,
      paidAt = paidAt,
      cashierVerified = cashierVerified,
      cashierVerifiedBy = cashierVerifiedBy,
      cashierVerifiedAt = cashierVerifiedAt,
      cashierVerificationMethod = cMethod,
      cashierNote = cashierNote,
      bankTransferRef = bankTransferRef,
      isSyncedToCloud = isSynced,
      syncPending = syncPending,
      totalSalePrice = total_sale_price,
      cogs = cogs,
      netProfit = net_profit
    )
  }

  companion object {
    fun fromDomainModel(order: CafeOrder, isSynced: Boolean = order.isSyncedToCloud, syncPending: Boolean = order.syncPending): OrderEntity {
      val jsonArray = JSONArray()
      order.items.forEach { item ->
        val obj = JSONObject().apply {
          put("menuItemId", item.menuItemId)
          put("name", item.name)
          put("quantity", item.quantity)
          put("unitPrice", item.unitPrice)
          put("unitCost", item.unitCost)
          put("isPackaged", item.isPackaged)
          put("packagedQuantity", item.packagedQuantity)
        }
        jsonArray.put(obj)
      }

      return OrderEntity(
        id = order.id,
        orderNumber = order.orderNumber,
        tableNumber = order.tableNumber,
        tableLocation = order.tableLocation,
        waiterName = order.waiterName,
        timeAgo = order.timeAgo,
        status = order.status.name,
        timestamp = order.timestamp,
        itemsJson = jsonArray.toString(),
        isTakeaway = order.isTakeaway,
        takeawayFee = order.takeawayFee,
        paymentStatus = order.paymentStatus.name,
        paymentMethod = order.paymentMethod?.name,
        amountTendered = order.amountTendered,
        changeGiven = order.changeGiven,
        transactionRef = order.transactionRef,
        paidAt = order.paidAt,
        cashierVerified = order.cashierVerified,
        cashierVerifiedBy = order.cashierVerifiedBy,
        cashierVerifiedAt = order.cashierVerifiedAt,
        cashierVerificationMethod = order.cashierVerificationMethod?.name,
        cashierNote = order.cashierNote,
        bankTransferRef = order.bankTransferRef,
        isSynced = isSynced,
        syncPending = syncPending,
        total_sale_price = order.totalSalePrice,
        cogs = order.cogs,
        net_profit = order.netProfit
      )
    }
  }
}
