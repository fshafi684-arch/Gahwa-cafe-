package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CafeTableDao {
  @Query("SELECT * FROM cafe_tables ORDER BY number ASC")
  fun getAllTablesFlow(): Flow<List<CafeTableEntity>>

  @Query("SELECT * FROM cafe_tables ORDER BY number ASC")
  suspend fun getAllTables(): List<CafeTableEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTable(table: CafeTableEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTables(tables: List<CafeTableEntity>)

  @Update
  suspend fun updateTable(table: CafeTableEntity)

  @Query("UPDATE cafe_tables SET isOccupied = :isOccupied, activeOrderId = :activeOrderId WHERE id = :tableId")
  suspend fun updateTableOccupancy(tableId: String, isOccupied: Boolean, activeOrderId: String?)

  @Query("UPDATE cafe_tables SET cleanliness = :cleanliness WHERE id = :tableId")
  suspend fun updateTableCleanliness(tableId: String, cleanliness: String)

  @Query("UPDATE cafe_tables SET assignedWaiter = :assignedWaiter WHERE id = :tableId")
  suspend fun updateTableWaiter(tableId: String, assignedWaiter: String?)

  @Query("DELETE FROM cafe_tables")
  suspend fun clearAllTables()
}
