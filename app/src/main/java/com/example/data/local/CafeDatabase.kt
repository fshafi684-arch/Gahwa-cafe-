package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    OrderEntity::class,
    InventoryEntity::class,
    RecipeEntity::class,
    UserEntity::class,
    CafeTableEntity::class
  ],
  version = 8,
  exportSchema = false
)
abstract class CafeDatabase : RoomDatabase() {
  abstract fun orderDao(): OrderDao
  abstract fun inventoryDao(): InventoryDao
  abstract fun recipeDao(): RecipeDao
  abstract fun userDao(): UserDao
  abstract fun tableDao(): CafeTableDao

  companion object {
    @Volatile
    private var INSTANCE: CafeDatabase? = null

    fun getDatabase(context: Context): CafeDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          CafeDatabase::class.java,
          "gahwa_cafe_v8.db"
        )
          .fallbackToDestructiveMigration()
          .build()
        INSTANCE = instance
        instance
      }
    }
  }
}
