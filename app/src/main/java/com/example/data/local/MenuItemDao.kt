package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MenuItemDao {
  @Query("SELECT * FROM cafe_menu_items ORDER BY category ASC, name ASC")
  fun getAllMenuItems(): Flow<List<MenuItemEntity>>

  @Query("SELECT * FROM cafe_menu_items ORDER BY category ASC, name ASC")
  suspend fun getAllMenuItemsList(): List<MenuItemEntity>

  @Query("SELECT * FROM cafe_menu_items WHERE id = :id LIMIT 1")
  suspend fun getMenuItemById(id: String): MenuItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(item: MenuItemEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(items: List<MenuItemEntity>)

  @Update
  suspend fun update(item: MenuItemEntity)

  @Query("DELETE FROM cafe_menu_items WHERE id = :id")
  suspend fun delete(id: String)

  @Query("DELETE FROM cafe_menu_items")
  suspend fun clearAll()
}
