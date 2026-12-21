package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryDao {
  @Query("SELECT * FROM inventory ORDER BY item_name ASC")
  fun getAllInventoryFlow(): Flow<List<InventoryEntity>>

  @Query("SELECT * FROM inventory ORDER BY item_name ASC")
  suspend fun getAllInventory(): List<InventoryEntity>

  @Query("SELECT * FROM inventory WHERE item_name = :name LIMIT 1")
  suspend fun getInventoryItem(name: String): InventoryEntity?

  @Query("SELECT * FROM inventory WHERE LOWER(TRIM(item_name)) = LOWER(TRIM(:name)) LIMIT 1")
  suspend fun getInventoryItemIgnoreCase(name: String): InventoryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOrUpdate(item: InventoryEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(items: List<InventoryEntity>)

  @Query("UPDATE inventory SET current_stock = :newStock, updated_at = :updatedAt WHERE item_name = :name")
  suspend fun updateStock(name: String, newStock: Double, updatedAt: Long = System.currentTimeMillis())

  @Query("DELETE FROM inventory WHERE item_name = :name")
  suspend fun delete(name: String)

  @Query("DELETE FROM inventory")
  suspend fun clearAll()
}
