package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ServewareDao {
  @Query("SELECT * FROM serveware_records ORDER BY createdAt DESC")
  suspend fun getAllRecords(): List<ServewareEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecord(entity: ServewareEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecords(entities: List<ServewareEntity>)

  @Query("DELETE FROM serveware_records WHERE orderId = :orderId")
  suspend fun deleteByOrderId(orderId: String)

  @Query("DELETE FROM serveware_records")
  suspend fun clearAll()
}
