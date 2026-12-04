package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "cafe_users",
  indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
  @PrimaryKey
  val id: String,
  val fullName: String,
  val email: String,
  val role: String,
  val pin: String,
  val phone: String = "",
  val approvalStatus: String = "pending",
  val staffUid: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val lastLoginAt: Long = System.currentTimeMillis(),
  val cafeId: String = "",
  val cafeName: String = ""
)
