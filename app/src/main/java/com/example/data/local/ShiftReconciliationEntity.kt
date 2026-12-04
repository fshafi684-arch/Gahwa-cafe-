package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.WaiterShiftReconciliation

@Entity(tableName = "shift_reconciliations")
data class ShiftReconciliationEntity(
  @PrimaryKey val id: String,
  val waiterId: String,
  val waiterName: String,
  val dateLabel: String,
  val totalOrders: Int,
  val totalRevenue: Double,
  val cashOrdersCount: Int,
  val cashRevenue: Double,
  val telebirrOrdersCount: Int,
  val telebirrRevenue: Double,
  val cbeOrdersCount: Int,
  val cbeRevenue: Double,
  val takeawayFees: Double,
  val unpaidOrdersCount: Int,
  val unpaidRevenue: Double,
  val countedCash: Double,
  val discrepancy: Double,
  val isSubmitted: Boolean,
  val submittedTimestamp: Long?,
  val note: String,
  val cashierVerified: Boolean,
  val cashierVerifiedBy: String?,
  val cashierVerifiedAt: Long?,
  val collectedCashByCashier: Double,
  val verifiedDigitalAmount: Double,
  val cashierNote: String
) {
  fun toDomainModel(): WaiterShiftReconciliation {
    return WaiterShiftReconciliation(
      waiterId = waiterId,
      waiterName = waiterName,
      dateLabel = dateLabel,
      totalOrders = totalOrders,
      totalRevenue = totalRevenue,
      cashOrdersCount = cashOrdersCount,
      cashRevenue = cashRevenue,
      telebirrOrdersCount = telebirrOrdersCount,
      telebirrRevenue = telebirrRevenue,
      cbeOrdersCount = cbeOrdersCount,
      cbeRevenue = cbeRevenue,
      takeawayFees = takeawayFees,
      unpaidOrdersCount = unpaidOrdersCount,
      unpaidRevenue = unpaidRevenue,
      countedCash = countedCash,
      discrepancy = discrepancy,
      isSubmitted = isSubmitted,
      submittedTimestamp = submittedTimestamp,
      note = note,
      id = id,
      cashierVerified = cashierVerified,
      cashierVerifiedBy = cashierVerifiedBy,
      cashierVerifiedAt = cashierVerifiedAt,
      collectedCashByCashier = collectedCashByCashier,
      verifiedDigitalAmount = verifiedDigitalAmount,
      cashierNote = cashierNote
    )
  }

  companion object {
    fun fromDomainModel(recon: WaiterShiftReconciliation): ShiftReconciliationEntity {
      return ShiftReconciliationEntity(
        id = recon.id,
        waiterId = recon.waiterId,
        waiterName = recon.waiterName,
        dateLabel = recon.dateLabel,
        totalOrders = recon.totalOrders,
        totalRevenue = recon.totalRevenue,
        cashOrdersCount = recon.cashOrdersCount,
        cashRevenue = recon.cashRevenue,
        telebirrOrdersCount = recon.telebirrOrdersCount,
        telebirrRevenue = recon.telebirrRevenue,
        cbeOrdersCount = recon.cbeOrdersCount,
        cbeRevenue = recon.cbeRevenue,
        takeawayFees = recon.takeawayFees,
        unpaidOrdersCount = recon.unpaidOrdersCount,
        unpaidRevenue = recon.unpaidRevenue,
        countedCash = recon.countedCash,
        discrepancy = recon.discrepancy,
        isSubmitted = recon.isSubmitted,
        submittedTimestamp = recon.submittedTimestamp,
        note = recon.note,
        cashierVerified = recon.cashierVerified,
        cashierVerifiedBy = recon.cashierVerifiedBy,
        cashierVerifiedAt = recon.cashierVerifiedAt,
        collectedCashByCashier = recon.collectedCashByCashier,
        verifiedDigitalAmount = recon.verifiedDigitalAmount,
        cashierNote = recon.cashierNote
      )
    }
  }
}
