package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cafe_tables")
data class CafeTableEntity(
  @PrimaryKey
  val id: String,
  val number: Int,
  val room: String,
  val isOccupied: Boolean = false,
  val cleanliness: String = "CLEAN",
  val assignedWaiter: String? = null,
  val activeOrderId: String? = null
)
