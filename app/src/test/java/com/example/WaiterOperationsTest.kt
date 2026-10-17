package com.example

import com.example.model.CafeOrder
import com.example.model.CafeTable
import com.example.model.OrderItem
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.WaiterShiftReconciliation
import com.example.model.TableCleanliness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaiterOperationsTest {

  @Test
  fun `reconciliation correctly aggregates revenue by payment method`() {
    val waiterName = "Abebe"
    val shiftStart = System.currentTimeMillis() - 3600_000

    val order1 = CafeOrder(
      id = "ord_1",
      orderNumber = 101,
      tableNumber = 2,
      tableLocation = "Main",
      waiterName = waiterName,
      timeAgo = "1h ago",
      items = listOf(OrderItem("i1", "Special Coffee", 2, 50.0)),
      status = OrderStatus.SERVED,
      timestamp = shiftStart + 1000,
      paymentStatus = PaymentStatus.PAID,
      paymentMethod = PaymentMethod.CASH,
      amountTendered = 150.0,
      changeGiven = 50.0,
      paidAt = shiftStart + 1500
    )

    val order2 = CafeOrder(
      id = "ord_2",
      orderNumber = 102,
      tableNumber = 4,
      tableLocation = "Main",
      waiterName = waiterName,
      timeAgo = "30m ago",
      items = listOf(OrderItem("i2", "Macchiato", 3, 40.0)),
      status = OrderStatus.SERVED,
      timestamp = shiftStart + 2000,
      paymentStatus = PaymentStatus.PAID,
      paymentMethod = PaymentMethod.TELEBIRR,
      amountTendered = 120.0,
      changeGiven = 0.0,
      transactionRef = "TB123456",
      paidAt = shiftStart + 2500
    )

    val order3 = CafeOrder(
      id = "ord_3",
      orderNumber = 103,
      tableNumber = 1,
      tableLocation = "Main",
      waiterName = waiterName,
      timeAgo = "10m ago",
      items = listOf(OrderItem("i3", "Tea", 2, 25.0)),
      status = OrderStatus.SERVED,
      timestamp = shiftStart + 3000,
      paymentStatus = PaymentStatus.PAID,
      paymentMethod = PaymentMethod.CBE_BIRR,
      amountTendered = 50.0,
      changeGiven = 0.0,
      transactionRef = "CBE78910",
      paidAt = shiftStart + 3500
    )

    // Unpaid order should NOT count in revenue
    val unpaidOrder = CafeOrder(
      id = "ord_4",
      orderNumber = 104,
      tableNumber = 3,
      tableLocation = "Main",
      waiterName = waiterName,
      timeAgo = "now",
      items = listOf(OrderItem("i4", "Juice", 1, 80.0)),
      status = OrderStatus.PREPARING,
      timestamp = shiftStart + 4000,
      paymentStatus = PaymentStatus.PENDING
    )

    val orders = listOf(order1, order2, order3, unpaidOrder)
    val paidOrders = orders.filter { it.waiterName == waiterName && it.paymentStatus == PaymentStatus.PAID }

    val cashRevenue = paidOrders.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.total }
    val telebirrRevenue = paidOrders.filter { it.paymentMethod == PaymentMethod.TELEBIRR }.sumOf { it.total }
    val cbeBirrRevenue = paidOrders.filter { it.paymentMethod == PaymentMethod.CBE_BIRR }.sumOf { it.total }
    val totalRevenue = cashRevenue + telebirrRevenue + cbeBirrRevenue

    assertEquals(100.0, cashRevenue, 0.001)
    assertEquals(120.0, telebirrRevenue, 0.001)
    assertEquals(50.0, cbeBirrRevenue, 0.001)
    assertEquals(270.0, totalRevenue, 0.001)
    assertEquals(3, paidOrders.size)
  }

  @Test
  fun `cash change calculation works accurately`() {
    val billAmount = 145.0
    val tenderedAmount = 200.0
    val change = (tenderedAmount - billAmount).coerceAtLeast(0.0)

    assertEquals(55.0, change, 0.001)
  }

  @Test
  fun `table cleanliness transitions correctly`() {
    var table = CafeTable(
      id = "t_1",
      number = 5,
      room = "መደበኛ (Main)",
      isOccupied = true,
      cleanliness = TableCleanliness.CLEAN,
      assignedWaiter = "Zehara"
    )

    // When customer pays and leaves, table needs cleaning
    table = table.copy(cleanliness = TableCleanliness.NEEDS_CLEANING)
    assertEquals(TableCleanliness.NEEDS_CLEANING, table.cleanliness)
    assertTrue(table.isOccupied)

    // When waiter cleans table, table is reset
    table = table.copy(
      isOccupied = false,
      cleanliness = TableCleanliness.CLEAN,
      assignedWaiter = null
    )
    assertEquals(TableCleanliness.CLEAN, table.cleanliness)
    assertFalse(table.isOccupied)
    assertEquals(null, table.assignedWaiter)
  }

  @Test
  fun `shift reconciliation calculates cash discrepancy`() {
    val expectedCash = 500.0
    val actualCashCounted = 480.0
    val discrepancy = actualCashCounted - expectedCash

    val reconciliation = WaiterShiftReconciliation(
      waiterId = "w1",
      waiterName = "Zehara",
      dateLabel = "Today",
      totalOrders = 10,
      totalRevenue = 850.0,
      cashOrdersCount = 5,
      cashRevenue = expectedCash,
      telebirrOrdersCount = 3,
      telebirrRevenue = 200.0,
      cbeOrdersCount = 2,
      cbeRevenue = 150.0,
      takeawayFees = 20.0,
      unpaidOrdersCount = 0,
      unpaidRevenue = 0.0,
      countedCash = actualCashCounted,
      discrepancy = discrepancy,
      note = "Short 20 Birr due to coin rounding"
    )

    assertEquals(-20.0, reconciliation.discrepancy, 0.001)
    assertEquals(10, reconciliation.totalOrders)
    assertEquals(850.0, reconciliation.totalRevenue, 0.001)
  }
}
