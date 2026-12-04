package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.ServewareBundle
import com.example.model.ServewareControlRecord
import com.example.model.ServewareStatus

@Entity(tableName = "serveware_records")
data class ServewareEntity(
  @PrimaryKey val id: String,
  val orderId: String,
  val orderNumber: Int,
  val tableNumber: Int,
  val tableLocation: String,
  val waiterName: String,
  val foodSummary: String,
  val expectedDishes: Int,
  val expectedCups: Int,
  val expectedForks: Int,
  val expectedSpoons: Int,
  val expectedJuiceGlasses: Int,
  val waiterDishes: Int,
  val waiterCups: Int,
  val waiterForks: Int,
  val waiterSpoons: Int,
  val waiterJuiceGlasses: Int,
  val cashierDishes: Int,
  val cashierCups: Int,
  val cashierForks: Int,
  val cashierSpoons: Int,
  val cashierJuiceGlasses: Int,
  val status: String,
  val createdAt: Long,
  val collectedByWaiterAt: Long?,
  val waiterNote: String,
  val verifiedByCashierName: String?,
  val verifiedAt: Long?,
  val cashierNote: String
) {
  fun toDomainModel(): ServewareControlRecord {
    val parsedStatus = try {
      ServewareStatus.valueOf(status)
    } catch (_: Exception) {
      ServewareStatus.ISSUED
    }
    return ServewareControlRecord(
      id = id,
      orderId = orderId,
      orderNumber = orderNumber,
      tableNumber = tableNumber,
      tableLocation = tableLocation,
      waiterName = waiterName,
      foodSummary = foodSummary,
      expected = ServewareBundle(
        dishes = expectedDishes,
        cups = expectedCups,
        forks = expectedForks,
        spoons = expectedSpoons,
        juiceGlasses = expectedJuiceGlasses
      ),
      waiterCollected = ServewareBundle(
        dishes = waiterDishes,
        cups = waiterCups,
        forks = waiterForks,
        spoons = waiterSpoons,
        juiceGlasses = waiterJuiceGlasses
      ),
      cashierVerifiedCounts = ServewareBundle(
        dishes = cashierDishes,
        cups = cashierCups,
        forks = cashierForks,
        spoons = cashierSpoons,
        juiceGlasses = cashierJuiceGlasses
      ),
      status = parsedStatus,
      createdAt = createdAt,
      collectedByWaiterAt = collectedByWaiterAt,
      waiterNote = waiterNote,
      verifiedByCashierName = verifiedByCashierName,
      verifiedAt = verifiedAt,
      cashierNote = cashierNote
    )
  }

  companion object {
    fun fromDomainModel(record: ServewareControlRecord): ServewareEntity {
      return ServewareEntity(
        id = record.id,
        orderId = record.orderId,
        orderNumber = record.orderNumber,
        tableNumber = record.tableNumber,
        tableLocation = record.tableLocation,
        waiterName = record.waiterName,
        foodSummary = record.foodSummary,
        expectedDishes = record.expected.dishes,
        expectedCups = record.expected.cups,
        expectedForks = record.expected.forks,
        expectedSpoons = record.expected.spoons,
        expectedJuiceGlasses = record.expected.juiceGlasses,
        waiterDishes = record.waiterCollected.dishes,
        waiterCups = record.waiterCollected.cups,
        waiterForks = record.waiterCollected.forks,
        waiterSpoons = record.waiterCollected.spoons,
        waiterJuiceGlasses = record.waiterCollected.juiceGlasses,
        cashierDishes = record.cashierVerifiedCounts.dishes,
        cashierCups = record.cashierVerifiedCounts.cups,
        cashierForks = record.cashierVerifiedCounts.forks,
        cashierSpoons = record.cashierVerifiedCounts.spoons,
        cashierJuiceGlasses = record.cashierVerifiedCounts.juiceGlasses,
        status = record.status.name,
        createdAt = record.createdAt,
        collectedByWaiterAt = record.collectedByWaiterAt,
        waiterNote = record.waiterNote,
        verifiedByCashierName = record.verifiedByCashierName,
        verifiedAt = record.verifiedAt,
        cashierNote = record.cashierNote
      )
    }
  }
}
