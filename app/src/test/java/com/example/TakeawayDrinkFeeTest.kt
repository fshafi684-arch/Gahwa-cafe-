package com.example

import com.example.data.CafeRepository
import com.example.model.CafeOrder
import com.example.model.OrderItem
import com.example.model.OrderStatus
import com.example.model.calculateTakeawayDrinkCount
import com.example.model.calculateTakeawayFee
import com.example.model.isDrinkItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TakeawayDrinkFeeTest {

  @Test
  fun `isDrinkItem correctly identifies drinks and non-drinks`() {
    // Hot drinks
    assertTrue(isDrinkItem("m1", "coffee (ቡና)", "ትኩስ መጠጦች"))
    assertTrue(isDrinkItem("m2", "Macchiato (ማኪያቶ)", "ትኩስ መጠጦች"))
    assertTrue(isDrinkItem("m6", "Normal Tea (ኖርማል ሻይ)", "ትኩስ መጠጦች"))
    assertTrue(isDrinkItem("m8", "Kashir (ቀሽር)", "ትኩስ መጠጦች"))

    // Juices and cold drinks
    assertTrue(isDrinkItem("m59", "Avocado (አቮካዶ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች"))
    assertTrue(isDrinkItem("m60", "Mango (ማንጎ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች"))
    assertTrue(isDrinkItem("m61", "sprice (እስፐርስ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች"))
    assertTrue(isDrinkItem("m68", "Water 1L (ውሃ 1ሊትር)", "ትኩስ ጁስ እና ለስላሳ መጠጦች"))
    assertTrue(isDrinkItem("m71", "Soft Drink (ለስላሳ)", "ትኩስ ጁስ እና ለስላሳ መጠጦች"))

    // Non-drinks
    assertFalse(isDrinkItem("m11", "Enkulal Firfir (እንቁላል ፍርፍር)", "ቁርስ እና ፈጣን ምግብ"))
    assertFalse(isDrinkItem("m13", "Ful (ፉል)", "ቁርስ እና ፈጣን ምግብ"))
    assertFalse(isDrinkItem("m21", "Chechebsa (ቸቸብሳ)", "ቁርስ እና ፈጣን ምግብ"))
    assertFalse(isDrinkItem("m26", "Cake (ኬክ ተቆራጭ)", "ቁርስ እና ፈጣን ምግብ"))
    assertFalse(isDrinkItem("m27", "bred (ዳቦ)", "ቁርስ እና ፈጣን ምግብ"))
    assertFalse(isDrinkItem("m30", "Tegabino (ተጋቢኖ)", "ባህላዊ እና ዋና ምግቦች"))
    assertFalse(isDrinkItem("m31", "Shiro Wot (ሽሮ ፈሰስ)", "ባህላዊ እና ዋና ምግቦች"))
    assertFalse(isDrinkItem("m52", "Asa Gulashe (አሳ ጉላሽ)", "የዓሳ ምግቦች"))
  }

  @Test
  fun `takeaway fee adds 10 birr for each takeaway drink`() {
    val items = listOf(
      OrderItem(menuItemId = "m1", name = "coffee (ቡና)", quantity = 2, unitPrice = 35.0),
      OrderItem(menuItemId = "m6", name = "Normal Tea (ኖርማል ሻይ)", quantity = 3, unitPrice = 30.0),
      OrderItem(menuItemId = "m21", name = "Chechebsa (ቸቸብሳ)", quantity = 1, unitPrice = 200.0)
    )

    // 2 coffees + 3 teas = 5 drinks (Chechebsa is food)
    val drinkCount = calculateTakeawayDrinkCount(items)
    assertEquals(5, drinkCount)

    // 5 drinks * 10 Birr = 50 Birr
    val fee = calculateTakeawayFee(items)
    assertEquals(50.0, fee, 0.001)
  }

  @Test
  fun `takeaway order with zero drinks has zero takeaway fee`() {
    val foodOnlyItems = listOf(
      OrderItem(menuItemId = "m11", name = "Enkulal Firfir", quantity = 2, unitPrice = 150.0),
      OrderItem(menuItemId = "m27", name = "Bread", quantity = 3, unitPrice = 20.0)
    )

    val drinkCount = calculateTakeawayDrinkCount(foodOnlyItems)
    assertEquals(0, drinkCount)

    val fee = calculateTakeawayFee(foodOnlyItems)
    assertEquals(0.0, fee, 0.001)
  }

  @Test
  fun `CafeOrder total includes takeaway fee when isTakeaway is true`() {
    val items = listOf(
      OrderItem(menuItemId = "m1", name = "coffee (ቡና)", quantity = 3, unitPrice = 35.0) // 105 Birr
    )
    val fee = calculateTakeawayFee(items) // 3 * 10 = 30 Birr

    val takeawayOrder = CafeOrder(
      id = "ord_takeaway_test",
      orderNumber = 101,
      tableNumber = 1,
      tableLocation = "Takeaway",
      waiterName = "Zehara",
      timeAgo = "Just now",
      items = items,
      status = OrderStatus.PREPARING,
      isTakeaway = true,
      takeawayFee = fee
    )

    assertEquals(105.0, takeawayOrder.subtotal, 0.001)
    assertEquals(30.0, takeawayOrder.takeawayFee, 0.001)
    assertEquals(135.0, takeawayOrder.total, 0.001) // 105 + 30
  }

  @Test
  fun `repository createOrder computes dynamic per-drink takeaway fee when isTakeaway is true`() {
    val repo = CafeRepository()
    val items = listOf(
      OrderItem(menuItemId = "m1", name = "coffee (ቡና)", quantity = 4, unitPrice = 35.0),
      OrderItem(menuItemId = "m59", name = "Avocado (አቮካዶ)", quantity = 2, unitPrice = 150.0)
    )
    // 4 coffees + 2 juices = 6 drinks -> 6 * 10 = 60 Birr takeaway fee

    val order = repo.createOrder(
      tableNumber = 5,
      tableLocation = "Takeaway (ፓኬጅ)",
      waiterName = "Jamila",
      items = items,
      isTakeaway = true
    )

    assertEquals(60.0, order.takeawayFee, 0.001)
    assertEquals((4 * 35.0) + (2 * 150.0), order.subtotal, 0.001)
    assertEquals(order.subtotal + 60.0, order.total, 0.001)
  }

  @Test
  fun `repository createOrder respects zero takeaway fee when package is not needed`() {
    val repo = CafeRepository()
    val items = listOf(
      OrderItem(menuItemId = "m1", name = "coffee (ቡና)", quantity = 2, unitPrice = 35.0)
    )

    val order = repo.createOrder(
      tableNumber = 0,
      tableLocation = "Out (ይዞ የሚወጣ)",
      waiterName = "Jamila",
      items = items,
      isTakeaway = true,
      takeawayFee = 0.0
    )

    assertEquals(0.0, order.takeawayFee, 0.001)
    assertEquals(70.0, order.subtotal, 0.001)
    assertEquals(70.0, order.total, 0.001)
  }
}
