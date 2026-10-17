package com.example.data.local

import androidx.room.Entity
import com.example.model.RecipeItem

@Entity(
  tableName = "recipes",
  primaryKeys = ["menu_item_id", "inventory_item_name"]
)
data class RecipeEntity(
  val menu_item_id: String,
  val inventory_item_name: String,
  val quantity_needed: Double
) {
  fun toDomain(): RecipeItem {
    return RecipeItem(
      menuItemId = menu_item_id,
      inventoryItemName = inventory_item_name,
      quantityNeeded = quantity_needed
    )
  }

  companion object {
    fun fromDomain(item: RecipeItem): RecipeEntity {
      return RecipeEntity(
        menu_item_id = item.menuItemId,
        inventory_item_name = item.inventoryItemName,
        quantity_needed = item.quantityNeeded
      )
    }
  }
}
