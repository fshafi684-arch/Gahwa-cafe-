package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    OrderEntity::class,
    InventoryEntity::class,
    RecipeEntity::class,
    UserEntity::class,
    CafeTableEntity::class,
    ServewareEntity::class,
    ShiftReconciliationEntity::class,
    MenuItemEntity::class
  ],
  version = 12,
  exportSchema = false
)
abstract class CafeDatabase : RoomDatabase() {
  abstract fun orderDao(): OrderDao
  abstract fun inventoryDao(): InventoryDao
  abstract fun recipeDao(): RecipeDao
  abstract fun userDao(): UserDao
  abstract fun tableDao(): CafeTableDao
  abstract fun servewareDao(): ServewareDao
  abstract fun shiftReconciliationDao(): ShiftReconciliationDao
  abstract fun menuItemDao(): MenuItemDao

  companion object {
    @Volatile
    private var INSTANCE: CafeDatabase? = null

    private val MIGRATION_8_9 = object : Migration(8, 9) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `serveware_records` (
            `id` TEXT NOT NULL,
            `orderId` TEXT NOT NULL,
            `orderNumber` INTEGER NOT NULL,
            `tableNumber` INTEGER NOT NULL,
            `tableLocation` TEXT NOT NULL,
            `waiterName` TEXT NOT NULL,
            `foodSummary` TEXT NOT NULL,
            `expectedDishes` INTEGER NOT NULL,
            `expectedCups` INTEGER NOT NULL,
            `expectedForks` INTEGER NOT NULL,
            `expectedSpoons` INTEGER NOT NULL,
            `expectedJuiceGlasses` INTEGER NOT NULL,
            `waiterDishes` INTEGER NOT NULL,
            `waiterCups` INTEGER NOT NULL,
            `waiterForks` INTEGER NOT NULL,
            `waiterSpoons` INTEGER NOT NULL,
            `waiterJuiceGlasses` INTEGER NOT NULL,
            `cashierDishes` INTEGER NOT NULL,
            `cashierCups` INTEGER NOT NULL,
            `cashierForks` INTEGER NOT NULL,
            `cashierSpoons` INTEGER NOT NULL,
            `cashierJuiceGlasses` INTEGER NOT NULL,
            `status` TEXT NOT NULL,
            `createdAt` INTEGER NOT NULL,
            `collectedByWaiterAt` INTEGER,
            `waiterNote` TEXT NOT NULL,
            `verifiedByCashierName` TEXT,
            `verifiedAt` INTEGER,
            `cashierNote` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `shift_reconciliations` (
            `id` TEXT NOT NULL,
            `waiterId` TEXT NOT NULL,
            `waiterName` TEXT NOT NULL,
            `dateLabel` TEXT NOT NULL,
            `totalOrders` INTEGER NOT NULL,
            `totalRevenue` REAL NOT NULL,
            `cashOrdersCount` INTEGER NOT NULL,
            `cashRevenue` REAL NOT NULL,
            `telebirrOrdersCount` INTEGER NOT NULL,
            `telebirrRevenue` REAL NOT NULL,
            `cbeOrdersCount` INTEGER NOT NULL,
            `cbeRevenue` REAL NOT NULL,
            `takeawayFees` REAL NOT NULL,
            `unpaidOrdersCount` INTEGER NOT NULL,
            `unpaidRevenue` REAL NOT NULL,
            `countedCash` REAL NOT NULL,
            `discrepancy` REAL NOT NULL,
            `isSubmitted` INTEGER NOT NULL,
            `submittedTimestamp` INTEGER,
            `note` TEXT NOT NULL,
            `cashierVerified` INTEGER NOT NULL,
            `cashierVerifiedBy` TEXT,
            `cashierVerifiedAt` INTEGER,
            `collectedCashByCashier` REAL NOT NULL,
            `verifiedDigitalAmount` REAL NOT NULL,
            `cashierNote` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
      }
    }

    private val MIGRATION_9_10 = object : Migration(9, 10) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `cafe_users` ADD COLUMN `cafeId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `cafe_users` ADD COLUMN `cafeName` TEXT NOT NULL DEFAULT ''")
      }
    }

    private val MIGRATION_10_11 = object : Migration(10, 11) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `cafe_menu_items` (
            `id` TEXT NOT NULL,
            `name` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `price` REAL NOT NULL,
            `description` TEXT NOT NULL,
            `isAvailable` INTEGER NOT NULL,
            `imageRes` TEXT NOT NULL,
            `costPrice` REAL NOT NULL,
            `stockQuantity` INTEGER NOT NULL,
            `trackStock` INTEGER NOT NULL,
            `lowStockThreshold` INTEGER NOT NULL,
            `updatedAt` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("ALTER TABLE `inventory` ADD COLUMN `updated_at` INTEGER NOT NULL DEFAULT 0")
      }
    }

    private val MIGRATION_11_12 = object : Migration(11, 12) {
      override fun migrate(db: SupportSQLiteDatabase) {
        // Inventory Table is the single source of truth for stock counts and low-stock alerts.
        // Disable competing menu-item stock tracking and unlock Soft Drink (m71) if locked by old stock=0 default.
        db.execSQL("UPDATE `cafe_menu_items` SET `trackStock` = 0")
        db.execSQL("UPDATE `cafe_menu_items` SET `isAvailable` = 1 WHERE `id` = 'm71' AND `stockQuantity` = 0")
      }
    }

    fun getDatabase(context: Context): CafeDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          CafeDatabase::class.java,
          "gahwa_cafe_v8.db"
        )
          .addMigrations(MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12)
          .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3, 4, 5, 6, 7)
          .build()
        INSTANCE = instance
        instance
      }
    }
  }
}
