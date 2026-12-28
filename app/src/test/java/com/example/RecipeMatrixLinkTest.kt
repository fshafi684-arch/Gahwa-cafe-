package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CafeRepository
import com.example.data.local.CafeDatabase
import com.example.util.CafeAlertWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecipeMatrixLinkTest {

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
  fun `adding menu item with exact case-insensitive inventory match auto-links and updates cost`() {
    val repo = CafeRepository()
    repo.initDatabase(context)
    awaitCondition { repo.inventory.value.isNotEmpty() }

    val invName = "Specialty Honey Bottle"
    repo.addInventoryItem(
      name = invName,
      currentStock = 20.0,
      unitCost = 140.0,
      threshold = 5.0,
      unit = "bottles"
    )
    awaitCondition { repo.inventory.value.any { it.itemName == invName } }

    val created = repo.addMenuItem(
      name = "specialty honey bottle",
      category = "Drinks",
      price = 250.0,
      description = "House honey bottle"
    )

    val linkedRecipes = repo.recipes.value.filter { it.menuItemId == created.id }
    assertEquals(1, linkedRecipes.size)
    assertEquals(invName, linkedRecipes.first().inventoryItemName)
    assertEquals(1.0, linkedRecipes.first().quantityNeeded, 0.0001)
    assertEquals(140.0, created.costPrice, 0.001)
  }

  @Test
  fun `adding updating and removing recipe recalculates menu item cost price`() {
    val repo = CafeRepository()
    repo.initDatabase(context)
    awaitCondition { repo.inventory.value.isNotEmpty() }

    val beanName = "Test Espresso Bean"
    val milkName = "Test Whole Milk"
    repo.addInventoryItem(beanName, 10.0, 500.0, 2.0, "kg")
    repo.addInventoryItem(milkName, 20.0, 100.0, 5.0, "L")
    awaitCondition {
      repo.inventory.value.any { it.itemName == beanName } &&
        repo.inventory.value.any { it.itemName == milkName }
    }

    val created = repo.addMenuItem(
      name = "Signature Flat White Test",
      category = "Coffee",
      price = 200.0,
      description = "Double shot with silky milk"
    )
    assertEquals(200.0 * 0.45, created.costPrice, 0.001)

    repo.addOrUpdateRecipe(created.id, beanName, 0.02) // 10 ETB
    repo.addOrUpdateRecipe(created.id, milkName, 0.25) // 25 ETB
    val afterLink = repo.menuItems.value.first { it.id == created.id }
    assertEquals(35.0, afterLink.costPrice, 0.001)

    // Updating ingredient unitCost cascades to linked menu item
    repo.updateInventoryItem(
      oldName = milkName,
      newName = milkName,
      currentStock = 20.0,
      unitCost = 160.0,
      threshold = 5.0,
      unit = "L"
    )
    val afterCostUpdate = repo.menuItems.value.first { it.id == created.id }
    assertEquals(50.0, afterCostUpdate.costPrice, 0.001) // 10 + 0.25 * 160

    // Removing all recipes restores 45% fallback
    repo.removeRecipe(created.id, beanName)
    repo.removeRecipe(created.id, milkName)
    val afterRemove = repo.menuItems.value.first { it.id == created.id }
    assertEquals(200.0 * 0.45, afterRemove.costPrice, 0.001)
  }

  @Test
  fun `autoConnectMatchingMenuItemsToRecipes links matching unlinked items and skips ambiguous`() {
    val repo = CafeRepository()
    repo.initDatabase(context)
    awaitCondition { repo.inventory.value.isNotEmpty() }

    val uniqueInv = "Avocado Pulp"
    repo.addInventoryItem(uniqueInv, 15.0, 60.0, 3.0, "portion")
    repo.addInventoryItem("Mango Puree Alpha", 10.0, 40.0, 2.0, "portion")
    repo.addInventoryItem("Mango Puree Beta", 10.0, 45.0, 2.0, "portion")
    awaitCondition {
      repo.inventory.value.any { it.itemName == uniqueInv } &&
        repo.inventory.value.any { it.itemName == "Mango Puree Alpha" } &&
        repo.inventory.value.any { it.itemName == "Mango Puree Beta" }
    }

    val matchMenu = repo.addMenuItem(
      name = "Fresh Avocado Pulp Bowl",
      category = "Snacks",
      price = 150.0,
      description = "Freshly blended"
    )
    val ambiguousMenu = repo.addMenuItem(
      name = "Mango Puree",
      category = "Drinks",
      price = 120.0,
      description = "Ambiguous match"
    )

    assertTrue(repo.recipes.value.none { it.menuItemId == matchMenu.id })
    assertTrue(repo.recipes.value.none { it.menuItemId == ambiguousMenu.id })

    val count = repo.autoConnectMatchingMenuItemsToRecipes()
    assertTrue(count >= 1)
    assertTrue(
      repo.recipes.value.any {
        it.menuItemId == matchMenu.id && it.inventoryItemName == uniqueInv
      }
    )
    assertFalse(repo.recipes.value.any { it.menuItemId == ambiguousMenu.id })
    assertEquals(60.0, repo.menuItems.value.first { it.id == matchMenu.id }.costPrice, 0.001)
  }
}
