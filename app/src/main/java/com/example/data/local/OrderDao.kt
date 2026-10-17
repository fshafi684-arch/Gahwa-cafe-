package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {
  @Query("SELECT * FROM cafe_orders ORDER BY timestamp DESC")
  fun getAllOrdersFlow(): Flow<List<OrderEntity>>

  @Query("SELECT * FROM cafe_orders ORDER BY timestamp DESC")
  suspend fun getAllOrders(): List<OrderEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOrder(order: OrderEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOrders(orders: List<OrderEntity>)

  @Query("UPDATE cafe_orders SET status = :status WHERE id = :orderId")
  suspend fun updateOrderStatus(orderId: String, status: String)

  @Query("UPDATE cafe_orders SET isSynced = :isSynced, syncPending = :syncPending WHERE id = :orderId")
  suspend fun updateSyncStatus(orderId: String, isSynced: Boolean, syncPending: Boolean)

  @Query("SELECT * FROM cafe_orders WHERE syncPending = 1 ORDER BY timestamp ASC")
  suspend fun getPendingSyncOrders(): List<OrderEntity>

  @Query("SELECT * FROM cafe_orders WHERE syncPending = 1 ORDER BY timestamp ASC")
  fun getPendingSyncOrdersFlow(): Flow<List<OrderEntity>>

  @Query("DELETE FROM cafe_orders WHERE id = :orderId")
  suspend fun deleteOrderById(orderId: String)

  @Query("DELETE FROM cafe_orders")
  suspend fun clearAllOrders()
}
