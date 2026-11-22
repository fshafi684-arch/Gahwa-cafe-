package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
  @Query("SELECT * FROM cafe_users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
  suspend fun getUserByEmail(email: String): UserEntity?

  @Query("SELECT * FROM cafe_users WHERE LOWER(email) = LOWER(:email) AND pin = :pin LIMIT 1")
  suspend fun authenticate(email: String, pin: String): UserEntity?

  @Query("SELECT * FROM cafe_users ORDER BY fullName ASC")
  fun getAllUsersFlow(): Flow<List<UserEntity>>

  @Query("SELECT * FROM cafe_users ORDER BY fullName ASC")
  suspend fun getAllUsers(): List<UserEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertUser(user: UserEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertUsers(users: List<UserEntity>)

  @Update
  suspend fun updateUser(user: UserEntity)

  @Query("UPDATE cafe_users SET lastLoginAt = :loginTime WHERE id = :userId")
  suspend fun updateLastLogin(userId: String, loginTime: Long)

  @Query("UPDATE cafe_users SET approvalStatus = :status WHERE id = :userId")
  suspend fun updateApprovalStatus(userId: String, status: String)

  @Query("DELETE FROM cafe_users WHERE id = :userId")
  suspend fun deleteUser(userId: String)

  @Query("SELECT COUNT(*) FROM cafe_users")
  suspend fun getUserCount(): Int

  @Query("DELETE FROM cafe_users")
  suspend fun clearAllUsers()
}
