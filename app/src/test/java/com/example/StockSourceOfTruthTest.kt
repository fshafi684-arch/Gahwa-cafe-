package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CafeRepository
import com.example.data.local.CafeDatabase
import com.example.model.InventoryItem
import com.example.model.MenuItem
import com.example.model.OrderItem
import com.example.model.OrderPlacementResult
import com.example.model.parseSafeStockNumber
import com.example.util.CafeAlertWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StockSourceOfTruthTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    runBlocking(Dispatchers.IO) {
      CafeDatabase.getDatabase(context).clearAllTables()
    }
    context.getSharedPreferences(CafeAlertWorker.PENDING_INV_SYNC_PREFS, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
  }

  private fun awaitCondition(timeoutMs: Long = 3000L, condition: () -> Boolean) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline) {
      if (condition()) return
      Thread.sleep(25L)
    }
    assertTrue("Timed out waiting for condition", condition())
  }

  @Test
  fun `parseSafeStockNumber accepts valid numbers and rejects invalid input`() {
    assertEquals(12.5, parseSafeStockNumber("12.5")!!, 0.0001)
    assertEquals(12.5, parseSafeStockNumber(" 12,5 ")!!, 0.0001)
    assertEquals(0.0, parseSafeStockNumber("0")!!, 0.0001)
    assertEquals(42.0, parseSafeStockNumber("42")!!, 0.0001)

    assertNull(parseSafeStockNumber(""))
    assertNull(parseSafeStockNumber("   "))
    assertNull(parseSafeStockNumber("-1"))
    assertNull(parseSafeStockNumber("abc"))
    assertNull(parseSafeStockNumber("NaN"))
    assertNull(parseSafeStockNumber("Infinity"))
    assertNull(parseSafeStockNumber("-Infinity"))
  }

  @Test
  fun `menu items default to catalog only and starter cake and soft drink are healthy`() {
    val repo = CafeRepository()
    assertTrue(repo.menuItems.value.all { !it.trackStock })

    val cakeMenu = repo.menuItems.value.find { it.id == "m26" }
    val softDrinkMenu = repo.menuItems.value.find { it.id == "m71" }
    assertNotNull(cakeMenu)
    assertNotNull(softDrinkMenu)
    assertFalse(cakeMenu!!.trackStock)
    assertFalse(softDrinkMenu!!.trackStock)
    assertTrue(softDrinkMenu.isAvailable)

    repo.initDatabase(context)
    awaitCondition { repo.inventory.value.isNotEmpty() }

    val cakeInv = repo.inventory.value.find { it.itemName.contains("Cake Slices") }
    val softInv = repo.inventory.value.find { it.itemName.contains("Soft Drinks") }
    assertNotNull(cakeInv)
    assertNotNull(softInv)
    assertTrue(cakeInv!!.currentStock > cakeInv.lowStockThreshold)
    assertTrue(softInv!!.currentStock > softInv.lowStockThreshold)
    assertTrue(repo.activeLowStockAlerts.value.isEmpty())
  }

  @Test
  fun `pending inventory edit blocks remote overwrite even with newer timestamp`() {
    val repo = CafeRepository()
    repo.initDatabase(context)
    awaitCondition { repo.inventory.value.isNotEmpty() }

    val cakeName = "Cake Slices (ኬክ ተቆራጭ)"
    repo.updateInventoryItem(
      oldName = cakeName,
      newName = cakeName,
      currentStock = 35.0,
      unitCost = 30.0,
      threshold = 8.0,
      unit = "slices"
    )

    awaitCondition {
      repo.inventory.value.find { it.itemName == cakeName }?.currentStock == 35.0 &&
        repo.pendingInventorySyncCount.value > 0
    }

    val futureRemote = InventoryItem(
      itemName = cakeName,
      currentStock = 2.0,
      unitCost = 30.0,
      lowStockThreshold = 8.0,
      unit = "slices",
      updatedAt = System.currentTimeMillis() + 999_999L
    )
    repo.mergeRemoteInventory(listOf(futureRemote))

    val current = repo.inventory.value.find { it.itemName == cakeName }
    assertNotNull(current)
    assertEquals(35.0, current!!.currentStock, 0.001)
    assertTrue(repo.activeLowStockAlerts.value.none { it.itemName == cakeName })
  }

  @Test
  fun `mergeRemoteInventory ignores equal or older timestamp snapshots`() {
    val repo = CafeRepository()
    repo.initDatabase(context)
    awaitCondition { repo.inventory.value.isNotEmpty() }

    // Clear pending queue so timestamp check is what governs the merge
    val softName = "Soft Drinks (የታሸገ ለስላሳ)"
    val now = System.currentTimeMillis() + 50_000L
    context.getSharedPreferences(CafeAlertWorker.PENDING_INV_SYNC_PREFS, Context.MODE_PRIVATE)
      .edit().clear().commit()

    repo.mergeRemoteInventory(
      listOf(
        InventoryItem(softName, currentStock = 40.0, unitCost = 32.0, lowStockThreshold = 10.0, unit = "bottle", updatedAt = now)
      )
    )
    // Equal timestamp must NOT overwrite
    repo.mergeRemoteInventory(
      listOf(
        InventoryItem(softName, currentStock = 1.0, unitCost = 32.0, lowStockThreshold = 10.0, unit = "bottle", updatedAt = now)
      )
    )
    assertEquals(40.0, repo.inventory.value.find { it.itemName == softName }!!.currentStock, 0.001)

    // Strictly newer timestamp updates cleanly
    repo.mergeRemoteInventory(
      listOf(
        InventoryItem(softName, currentStock = 48.0, unitCost = 32.0, lowStockThreshold = 10.0, unit = "bottle", updatedAt = now + 1L)
      )
    )
    assertEquals(48.0, repo.inventory.value.find { it.itemName == softName }!!.currentStock, 0.001)
  }

  @Test
  fun `deleting inventory item removes orphaned linked recipes`() = runBlocking {
    val repo = CafeRepository()
    repo.initDatabase(context)
    awaitCondition { repo.inventory.value.isNotEmpty() }

    val ingredient = "Test Syrup"
    repo.addInventoryItem(ingredient, currentStock = 10.0, unitCost = 15.0, threshold = 2.0, unit = "bottle")
    repo.addOrUpdateRecipe("m26", ingredient, 0.5)
    awaitCondition {
      val dbHasInv = runBlocking(Dispatchers.IO) {
        CafeDatabase.getDatabase(context).inventoryDao().getInventoryItemIgnoreCase(ingredient) != null
      }
      val dbHasRecipe = runBlocking(Dispatchers.IO) {
        CafeDatabase.getDatabase(context).recipeDao().getAllRecipes()
          .any { it.menu_item_id == "m26" && it.inventory_item_name == ingredient }
      }
      dbHasInv && dbHasRecipe &&
        repo.recipes.value.any { it.menuItemId == "m26" && it.inventoryItemName == ingredient }
    }

    repo.deleteInventoryItem(ingredient)
    awaitCondition {
      val dbHasRecipe = runBlocking(Dispatchers.IO) {
        CafeDatabase.getDatabase(context).recipeDao().getAllRecipes()
          .any { it.inventory_item_name.equals(ingredient, ignoreCase = true) }
      }
      repo.inventory.value.none { it.itemName == ingredient } &&
        repo.recipes.value.none { it.inventoryItemName == ingredient } &&
        !dbHasRecipe
    }

    val dbRecipes = CafeDatabase.getDatabase(context).recipeDao().getAllRecipes()
    assertTrue(dbRecipes.none { it.inventory_item_name.equals(ingredient, ignoreCase = true) })
  }

  @Test
  fun `createOrderWithInventoryTransaction deducts inventory case insensitively and updates updatedAt`() = runBlocking {
    val repo = CafeRepository()
    repo.initDatabase(context)
    awaitCondition { repo.inventory.value.isNotEmpty() }

    val beforeTime = System.currentTimeMillis()
    repo.addInventoryItem("House Syrup", currentStock = 10.0, unitCost = 10.0, threshold = 2.0, unit = "L")
    repo.addOrUpdateRecipe("m26", "house syrup", 1.5)
    awaitCondition {
      repo.inventory.value.any { it.itemName == "House Syrup" } &&
        repo.recipes.value.any { it.menuItemId == "m26" && it.inventoryItemName.equals("house syrup", ignoreCase = true) }
    }
    delay(20)

    val result = repo.createOrderWithInventoryTransaction(
      tableNumber = 1,
      tableLocation = "Main",
      waiterName = "Abebe",
      items = listOf(OrderItem("m26", "Cake (ኬክ ተቆራጭ)", 2, 70.0))
    )
    assertTrue(result is OrderPlacementResult.Success)

    val updated = CafeDatabase.getDatabase(context).inventoryDao().getInventoryItemIgnoreCase("house syrup")
    assertNotNull(updated)
    assertEquals(7.0, updated!!.current_stock, 0.001)
    assertTrue(updated.updated_at >= beforeTime)
  }

  @Test
  fun `profit summary derives valuation and low stock counts strictly from inventory table`() {
    val repo = CafeRepository()
    repo.initDatabase(context)
    awaitCondition { repo.inventory.value.isNotEmpty() }

    // Even if a menu item has stockQuantity = 0, it must NOT count as low/out of stock
    repo.updateMenuItemStock("m26", 0)
    // Add one genuinely low-stock inventory item
    repo.addInventoryItem("Low Alert Test Item", currentStock = 1.0, unitCost = 100.0, threshold = 5.0, unit = "kg")
    awaitCondition { repo.inventory.value.any { it.itemName == "Low Alert Test Item" } }

    val expectedValuation = repo.inventory.value.sumOf { it.totalValuation }
    val expectedLow = repo.inventory.value.count { it.isLowStock }
    val expectedOut = repo.inventory.value.count { it.isOutOfStock }

    val summary = repo.calculateProfitSummary()
    assertEquals(expectedValuation, summary.totalInventoryValue, 0.01)
    assertEquals(expectedLow, summary.lowStockCount)
    assertEquals(expectedOut, summary.outOfStockCount)
    assertTrue(repo.activeLowStockAlerts.value.none { it.itemName.contains("Cake (") })
  }

  @Test
  fun `mergeRemoteMenuItems forces trackStock false and ignores stale snapshots`() {
    val repo = CafeRepository()
    val newer = MenuItem(
      id = "m26",
      name = "Cake (ኬክ ተቆራጭ)",
      category = "ቁርስ እና ፈጣን ምግብ",
      price = 95.0,
      description = "Updated price",
      isAvailable = true,
      stockQuantity = 0,
      trackStock = true,
      updatedAt = 5000L
    )
    repo.mergeRemoteMenuItems(listOf(newer))
    val afterNewer = repo.menuItems.value.find { it.id == "m26" }!!
    assertEquals(95.0, afterNewer.price, 0.001)
    assertFalse(afterNewer.trackStock)

    val stale = newer.copy(price = 40.0, trackStock = true, updatedAt = 5000L)
    repo.mergeRemoteMenuItems(listOf(stale))
    val afterStale = repo.menuItems.value.find { it.id == "m26" }!!
    assertEquals(95.0, afterStale.price, 0.001)
    assertFalse(afterStale.trackStock)
  }

  @Test
  fun `switchActiveCafeIfNeeded clears inventory recipes alerts and pending sync queue`() = runBlocking {
    val repo = CafeRepository()
    repo.initDatabase(context)
    awaitCondition { repo.inventory.value.isNotEmpty() }

    repo.switchActiveCafeIfNeeded("cafe_a", "Cafe A")
    repo.addInventoryItem("Cafe A Exclusive Item", currentStock = 1.0, unitCost = 20.0, threshold = 5.0, unit = "kg")
    repo.addOrUpdateRecipe("m26", "Cafe A Exclusive Item", 1.0)
    awaitCondition { repo.pendingInventorySyncCount.value > 0 && repo.recipes.value.isNotEmpty() }

    repo.switchActiveCafeIfNeeded("cafe_b", "Cafe B")

    assertTrue(repo.inventory.value.isEmpty())
    assertTrue(repo.recipes.value.isEmpty())
    assertTrue(repo.activeLowStockAlerts.value.isEmpty())
    assertEquals(0, repo.pendingInventorySyncCount.value)
  }
}
