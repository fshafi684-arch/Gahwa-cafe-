package com.example

import com.example.analytics.RevenueAnalytics
import com.example.analytics.TrendTimeframe
import com.example.model.CafeOrder
import com.example.model.OrderItem
import com.example.model.OrderStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RevenueAnalyticsTest {

  @Test
  fun `calculateDailyTrend handles empty orders gracefully`() {
    val result = RevenueAnalytics.calculateDailyTrend(emptyList(), daysCount = 7)
    assertEquals(7, result.size)
    result.forEach { point ->
      assertEquals(0.0, point.totalRevenue, 0.001)
      assertEquals(0, point.ordersCount)
    }
  }

  @Test
  fun `calculateDailyTrend accurately groups orders and takeaway fees`() {
    val now = System.currentTimeMillis()
    val order1 = CafeOrder(
      id = "test_1",
      orderNumber = 1,
      tableNumber = 1,
      tableLocation = "Main",
      waiterName = "Zehara",
      timeAgo = "now",
      items = listOf(OrderItem("m1", "Coffee", 2, 50.0)),
      status = OrderStatus.SERVED,
      timestamp = now,
      isTakeaway = false,
      cashierVerified = true
    )
    val order2 = CafeOrder(
      id = "test_2",
      orderNumber = 2,
      tableNumber = 2,
      tableLocation = "Takeaway",
      waiterName = "Jamila",
      timeAgo = "now",
      items = listOf(OrderItem("m2", "Tea", 1, 60.0)),
      status = OrderStatus.SERVED,
      timestamp = now,
      isTakeaway = true,
      takeawayFee = 10.0,
      cashierVerified = true
    )

    val points = RevenueAnalytics.calculateDailyTrend(listOf(order1, order2), daysCount = 7)
    val todayPoint = points.last()

    assertEquals(2, todayPoint.ordersCount)
    assertEquals(1, todayPoint.dineInCount)
    assertEquals(1, todayPoint.takeawayCount)
    assertEquals(100.0, todayPoint.dineInRevenue, 0.001)
    // Takeaway total is items (60) + fee (10) = 70
    assertEquals(70.0, todayPoint.takeawayRevenue, 0.001)
    assertEquals(10.0, todayPoint.takeawayFees, 0.001)
    assertEquals(170.0, todayPoint.totalRevenue, 0.001)
  }

  @Test
  fun `calculateWeeklyTrend generates correct week intervals`() {
    val result = RevenueAnalytics.calculateWeeklyTrend(emptyList(), weeksCount = 4)
    assertEquals(4, result.size)
    assertTrue(result[0].label.contains("Week") || result[0].shortLabel.contains("W"))
  }

  @Test
  fun `calculateSummary computes metrics accurately`() {
    val points = RevenueAnalytics.calculateDailyTrend(emptyList(), daysCount = 7)
    val summary = RevenueAnalytics.calculateSummary(points, emptyList())
    assertEquals(0.0, summary.totalRevenue, 0.001)
    assertEquals(0, summary.totalOrders)
    assertNotNull(summary.peakPeriodLabel)
  }

  @Test
  fun `calculateCategoryDistribution calculates proportions accurately`() {
    val now = System.currentTimeMillis()
    val orders = listOf(
      CafeOrder(
        id = "c1",
        orderNumber = 1,
        tableNumber = 1,
        tableLocation = "Main",
        waiterName = "Abebe",
        timeAgo = "now",
        items = listOf(
          OrderItem("1", "Special Buna Coffee", 2, 40.0), // 80 ETB
          OrderItem("2", "Beef Tibs with Injera", 1, 320.0) // 320 ETB
        ),
        status = OrderStatus.SERVED,
        timestamp = now,
        cashierVerified = true
      ),
      CafeOrder(
        id = "c2",
        orderNumber = 2,
        tableNumber = 2,
        tableLocation = "Garden",
        waiterName = "Chala",
        timeAgo = "now",
        items = listOf(
          OrderItem("3", "Mango Spris Juice", 2, 100.0) // 200 ETB
        ),
        status = OrderStatus.SERVED,
        timestamp = now,
        cashierVerified = true
      )
    )

    val slices = RevenueAnalytics.calculateCategoryDistribution(orders)
    assertTrue(slices.any { it.id == "coffee" && it.revenue == 80.0 })
    assertTrue(slices.any { it.id == "food" && it.revenue == 320.0 })
    assertTrue(slices.any { it.id == "juice" && it.revenue == 200.0 })

    val totalPercentage = slices.sumOf { it.percentage.toDouble() }
    assertEquals(100.0, totalPercentage, 1.0)
  }

  @Test
  fun `calculateCategoryDistribution returns empty list when no orders exist`() {
    val slices = RevenueAnalytics.calculateCategoryDistribution(emptyList())
    assertTrue(slices.isEmpty())
  }

  @Test
  fun `ChartType includes AREA_CURVE, BAR_CHART, and PIE_CHART`() {
    val types = com.example.analytics.ChartType.values()
    assertEquals(3, types.size)
    assertTrue(types.contains(com.example.analytics.ChartType.PIE_CHART))
  }
}
