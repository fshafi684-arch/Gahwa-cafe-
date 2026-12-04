package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ShiftReconciliationDao {
  @Query("SELECT * FROM shift_reconciliations ORDER BY submittedTimestamp DESC")
  suspend fun getAllReconciliations(): List<ShiftReconciliationEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertReconciliation(entity: ShiftReconciliationEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertReconciliations(entities: List<ShiftReconciliationEntity>)

  @Query("DELETE FROM shift_reconciliations")
  suspend fun clearAll()
}
