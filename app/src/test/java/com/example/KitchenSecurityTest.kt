package com.example

import com.example.ui.CafeViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class KitchenSecurityTest {

  private lateinit var viewModel: CafeViewModel

  @Before
  fun setup() {
    viewModel = CafeViewModel()
  }

  @Test
  fun `kitchen portal starts locked`() {
    assertFalse(viewModel.isKitchenAuthenticated.value)
    assertEquals("3333", viewModel.kitchenPin.value)
  }

  @Test
  fun `kitchen authenticates with default pin`() {
    val result = viewModel.authenticateKitchen("3333")
    assertTrue(result)
    assertTrue(viewModel.isKitchenAuthenticated.value)
  }

  @Test
  fun `kitchen authenticates with manager pin as fallback`() {
    val result = viewModel.authenticateKitchen("8888")
    assertTrue(result)
    assertTrue(viewModel.isKitchenAuthenticated.value)
  }

  @Test
  fun `kitchen rejects invalid pin`() {
    val result = viewModel.authenticateKitchen("9999")
    assertFalse(result)
    assertFalse(viewModel.isKitchenAuthenticated.value)
  }

  @Test
  fun `kitchen portal can be locked after authentication`() {
    viewModel.authenticateKitchen("3333")
    assertTrue(viewModel.isKitchenAuthenticated.value)

    viewModel.lockKitchenPortal()
    assertFalse(viewModel.isKitchenAuthenticated.value)
  }

  @Test
  fun `kitchen pin can be updated`() {
    val updateResult = viewModel.updateKitchenPin("5555")
    assertTrue(updateResult)
    assertEquals("5555", viewModel.kitchenPin.value)

    // Old pin fails
    assertFalse(viewModel.authenticateKitchen("3333"))
    // New pin succeeds
    assertTrue(viewModel.authenticateKitchen("5555"))
  }

  @Test
  fun `kitchen pin rejects pins shorter than 4 digits`() {
    val updateResult = viewModel.updateKitchenPin("12")
    assertFalse(updateResult)
    assertEquals("3333", viewModel.kitchenPin.value)
  }

  @Test
  fun `kitchen pin can be reset with manager authorization`() {
    viewModel.updateKitchenPin("7777")
    assertEquals("7777", viewModel.kitchenPin.value)

    // Fails with wrong manager pin
    val wrongManagerAuth = viewModel.resetKitchenPinWithManagerAuth("9999", "3333")
    assertFalse(wrongManagerAuth)
    assertEquals("7777", viewModel.kitchenPin.value)

    // Succeeds with correct manager pin (8888)
    val success = viewModel.resetKitchenPinWithManagerAuth("8888", "4444")
    assertTrue(success)
    assertEquals("4444", viewModel.kitchenPin.value)
    assertTrue(viewModel.isKitchenAuthenticated.value)
  }

  @Test
  fun `1234 is never accepted as default password for any role`() {
    // Manager rejects 1234
    assertFalse(viewModel.authenticateManager("1234"))

    // Cashier rejects 1234
    assertFalse(viewModel.authenticateCashier("1234"))

    // Kitchen rejects 1234
    assertFalse(viewModel.authenticateKitchen("1234"))

    // Waiters reject 1234
    for (waiter in viewModel.waiters.value) {
      assertFalse(viewModel.verifyAndClockInWaiter(waiter, "1234"))
    }
  }

  @Test
  fun `inventory can be added and existing ones edited`() {
    viewModel.addInventoryItem(
      name = "Organic Honey (ማር)",
      currentStock = 20.0,
      unitCost = 150.0,
      threshold = 5.0,
      unit = "kg"
    )

    // Edit the existing item
    viewModel.updateInventoryItem(
      oldName = "Organic Honey (ማር)",
      newName = "Pure Honey (የተጣራ ማር)",
      currentStock = 35.0,
      unitCost = 160.0,
      threshold = 8.0,
      unit = "kg"
    )
  }
}
