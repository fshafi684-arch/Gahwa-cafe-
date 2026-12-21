package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.InventoryItem

@Entity(tableName = "inventory")
data class InventoryEntity(
  @PrimaryKey val item_name: String,
  val current_stock: Double,
  val unit_cost: Double,
  val low_stock_threshold: Double,
  val unit: String = "units",
  val updated_at: Long = 0L
) {
  fun toDomain(): InventoryItem {
    return InventoryItem(
      itemName = item_name,
      currentStock = current_stock,
      unitCost = unit_cost,
      lowStockThreshold = low_stock_threshold,
      unit = unit,
      updatedAt = updated_at
    )
  }

  companion object {
    fun fromDomain(item: InventoryItem): InventoryEntity {
      return InventoryEntity(
        item_name = item.itemName,
        current_stock = item.currentStock,
        unit_cost = item.unitCost,
        low_stock_threshold = item.lowStockThreshold,
        unit = item.unit,
        updated_at = item.updatedAt
      )
    }
  }
}
