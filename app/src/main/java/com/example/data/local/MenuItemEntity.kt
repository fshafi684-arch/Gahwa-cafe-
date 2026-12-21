package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.MenuItem

/**
 * Room Database entity representing a Menu Item catalog entry.
 */
@Entity(tableName = "cafe_menu_items")
data class MenuItemEntity(
  @PrimaryKey val id: String,
  val name: String,
  val category: String,
  val price: Double,
  val description: String,
  val isAvailable: Boolean = true,
  val imageRes: String = "",
  val costPrice: Double = 0.0,
  val stockQuantity: Int = 100,
  val trackStock: Boolean = false,
  val lowStockThreshold: Int = 10,
  val updatedAt: Long = 0L
) {
  fun toDomainModel(): MenuItem {
    return MenuItem(
      id = id,
      name = name,
      category = category,
      price = price,
      description = description,
      isAvailable = isAvailable,
      imageRes = imageRes,
      costPrice = costPrice,
      stockQuantity = stockQuantity,
      trackStock = trackStock,
      lowStockThreshold = lowStockThreshold,
      updatedAt = updatedAt
    )
  }

  companion object {
    fun fromDomain(item: MenuItem): MenuItemEntity {
      return MenuItemEntity(
        id = item.id,
        name = item.name,
        category = item.category,
        price = item.price,
        description = item.description,
        isAvailable = item.isAvailable,
        imageRes = item.imageRes,
        costPrice = item.costPrice,
        stockQuantity = item.stockQuantity,
        trackStock = item.trackStock,
        lowStockThreshold = item.lowStockThreshold,
        updatedAt = item.updatedAt
      )
    }
  }
}
