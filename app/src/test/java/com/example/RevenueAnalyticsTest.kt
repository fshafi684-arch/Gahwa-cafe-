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

  @Test
  fun `calculateCafeProfitChartData returns zero and empty slices when no verified orders exist`() {
    val data = com.example.ui.screens.calculateCafeProfitChartData(
      orders = emptyList(),
      menuItems = emptyList(),
      timeframe = com.example.ui.screens.IncomeTimeframe.DAILY
    )
    assertTrue(data.slices.isEmpty())
    assertEquals(0.0, data.totalRevenue, 0.001)
    assertEquals(0.0, data.totalCost, 0.001)
    assertEquals(0.0, data.totalProfit, 0.001)
    assertEquals(0, data.ordersCount)
  }

  @Test
  fun `calculateCafeProfitChartData computes real cafe category profits and total profit`() {
    val now = System.currentTimeMillis()
    val menuItems = listOf(
      com.example.model.MenuItem("m1", "coffee (ቡና)", "ትኩስ መጠጦች", 35.0, "", costPrice = 14.0),
      com.example.model.MenuItem("m30", "Tegabino (ተጋቢኖ)", "ባህላዊ እና ዋና ምግቦች", 190.0, "", costPrice = 85.0)
    )
    val verifiedOrder = CafeOrder(
      id = "v1",
      orderNumber = 1,
      tableNumber = 1,
      tableLocation = "Main",
      waiterName = "Zehara",
      timeAgo = "now",
      items = listOf(
        OrderItem("m1", "coffee (ቡና)", 2, 35.0, unitCost = 14.0), // Rev 70, Cost 28, Profit 42
        OrderItem("m30", "Tegabino (ተጋቢኖ)", 1, 190.0, unitCost = 85.0) // Rev 190, Cost 85, Profit 105
      ),
      status = OrderStatus.SERVED,
      timestamp = now,
      cashierVerified = true,
      totalSalePrice = 260.0,
      cogs = 113.0,
      netProfit = 147.0
    )
    val unverifiedOrder = CafeOrder(
      id = "u1",
      orderNumber = 2,
      tableNumber = 2,
      tableLocation = "Main",
      waiterName = "Zehara",
      timeAgo = "now",
      items = listOf(OrderItem("m1", "coffee (ቡና)", 5, 35.0, unitCost = 14.0)),
      status = OrderStatus.PREPARING,
      timestamp = now,
      cashierVerified = false
    )

    val data = com.example.ui.screens.calculateCafeProfitChartData(
      orders = listOf(verifiedOrder, unverifiedOrder),
      menuItems = menuItems,
      timeframe = com.example.ui.screens.IncomeTimeframe.DAILY
    )

    assertEquals(1, data.ordersCount)
    assertEquals(260.0, data.totalRevenue, 0.001)
    assertEquals(113.0, data.totalCost, 0.001)
    assertEquals(147.0, data.totalProfit, 0.001)
    assertEquals(2, data.slices.size)
    assertTrue(data.slices.none { it.label.contains("Sticker") || it.label.contains("Soda Cover") })
    assertEquals(147.0, data.slices.sumOf { it.value }, 0.001)
  }

  @Test
  fun `PdfReportExporter computes profit report accurately for Daily Weekly and Monthly periods`() {
    val now = System.currentTimeMillis()
    val fiveDaysAgo = now - 5L * 24 * 60 * 60 * 1000
    val twentyDaysAgo = now - 20L * 24 * 60 * 60 * 1000

    val menuItems = listOf(
      com.example.model.MenuItem("m1", "coffee (ቡና)", "ትኩስ መጠጦች", 40.0, "", costPrice = 15.0),
      com.example.model.MenuItem("m30", "Tegabino (ተጋቢኖ)", "ባህላዊ እና ዋና ምግቦች", 200.0, "", costPrice = 90.0)
    )
    val todayOrder = CafeOrder(
      id = "p_today",
      orderNumber = 1,
      tableNumber = 1,
      tableLocation = "Main",
      waiterName = "Zehara (ዛህራ)",
      timeAgo = "now",
      items = listOf(OrderItem("m1", "coffee (ቡና)", 2, 40.0, unitCost = 15.0)), // Rev 80, Cost 30, Profit 50
      status = OrderStatus.SERVED,
      timestamp = now,
      cashierVerified = true
    )
    val weekOrder = CafeOrder(
      id = "p_week",
      orderNumber = 2,
      tableNumber = 2,
      tableLocation = "Takeaway",
      waiterName = "Jamila (ጀሚላ)",
      timeAgo = "5d",
      items = listOf(OrderItem("m30", "Tegabino (ተጋቢኖ)", 1, 200.0, unitCost = 90.0)), // Rev 200, Cost 90, Profit 110
      status = OrderStatus.SERVED,
      timestamp = fiveDaysAgo,
      isTakeaway = true,
      takeawayFee = 10.0, // Total 210, Profit 120
      cashierVerified = true
    )
    val monthOrder = CafeOrder(
      id = "p_month",
      orderNumber = 3,
      tableNumber = 3,
      tableLocation = "Main",
      waiterName = "Zehara (ዛህራ)",
      timeAgo = "20d",
      items = listOf(OrderItem("m1", "coffee (ቡና)", 5, 40.0, unitCost = 15.0)), // Rev 200, Cost 75, Profit 125
      status = OrderStatus.SERVED,
      timestamp = twentyDaysAgo,
      cashierVerified = true
    )

    val allOrders = listOf(todayOrder, weekOrder, monthOrder)
    val waiters = emptyList<com.example.model.WaiterProfile>()

    val daily = com.example.util.PdfReportExporter.buildReportData(com.example.util.ReportPeriod.DAILY, allOrders, waiters, menuItems)
    assertEquals(80.0, daily.totalRevenue, 0.001)
    assertEquals(30.0, daily.totalCogs, 0.001)
    assertEquals(50.0, daily.totalProfit, 0.001)
    assertEquals(62.5, daily.profitMarginPercent, 0.01)

    val weekly = com.example.util.PdfReportExporter.buildReportData(com.example.util.ReportPeriod.WEEKLY, allOrders, waiters, menuItems)
    assertEquals(290.0, weekly.totalRevenue, 0.001)
    assertEquals(120.0, weekly.totalCogs, 0.001)
    assertEquals(170.0, weekly.totalProfit, 0.001)

    val monthly = com.example.util.PdfReportExporter.buildReportData(com.example.util.ReportPeriod.MONTHLY, allOrders, waiters, menuItems)
    assertEquals(490.0, monthly.totalRevenue, 0.001)
    assertEquals(195.0, monthly.totalCogs, 0.001)
    assertEquals(295.0, monthly.totalProfit, 0.001)
    assertTrue(monthly.topItems.isNotEmpty())
    assertTrue(monthly.categorySummary.any { it.profit > 0.0 })
  }

  @Test
  fun `only one manager is allowed to register and manager can reset password and control work`() = kotlinx.coroutines.runBlocking {
    val repo = com.example.data.CafeRepository()

    // 1. Register first Manager -> succeeds
    val mgr1 = repo.registerUser(
      fullName = "Owner One",
      email = "owner1@gahwacafe.com",
      role = "Manager (ስራ አስኪያጅ)",
      pin = "5555",
      phone = "0911223344"
    )
    assertTrue("First manager should register", mgr1.isSuccess)
    assertTrue(repo.hasRegisteredManager.value)

    // 2. Attempt to register second Manager -> fails
    val mgr2 = repo.registerUser(
      fullName = "Second Manager",
      email = "owner2@gahwacafe.com",
      role = "Manager (ስራ አስኪያጅ)",
      pin = "6666",
      phone = "0922334455"
    )
    assertTrue("Second manager must be rejected", mgr2.isFailure)

    // 3. Register a Waiter -> succeeds
    val waiterRes = repo.registerUser(
      fullName = "Hana Tesfaye",
      email = "hana@gahwacafe.com",
      role = "Waiter (አስተናጋጅ)",
      pin = "4444",
      phone = "0933445566"
    )
    assertTrue("Waiter registration should succeed", waiterRes.isSuccess)

    val hanaAccount = repo.registeredAccounts.value.first { it.fullName == "Hana Tesfaye" }

    // 4. Attempting to promote Hana to Manager while Owner One is Manager -> fails
    val promoteFail = repo.updateRegisteredUserWork(
      userId = hanaAccount.id,
      newFullName = hanaAccount.fullName,
      newPhone = hanaAccount.phone,
      newRole = "Manager / ስራ አስኪያጅ"
    )
    assertTrue("Cannot assign a second Manager via role update", promoteFail.isFailure)

    // 5. Manager changes Hana's work role to Cashier -> succeeds
    val changeRoleOk = repo.updateRegisteredUserWork(
      userId = hanaAccount.id,
      newFullName = "Hana Tesfaye",
      newPhone = "0933445566",
      newRole = "Cashier / ገንዘብ ያዥ"
    )
    assertTrue(changeRoleOk.isSuccess)
    assertEquals("Cashier / ገንዘብ ያዥ", repo.registeredAccounts.value.first { it.id == hanaAccount.id }.role)

    // 6. Forgotten password request + Manager reset
    val req = repo.requestPasswordReset("hana@gahwacafe.com")
    assertTrue(req.isSuccess)
    assertTrue(repo.passwordResetRequests.value.contains(hanaAccount.id))

    val resetRes = repo.resetRegisteredUserPassword(hanaAccount.id, "9090")
    assertTrue(resetRes.isSuccess)
    assertTrue(!repo.passwordResetRequests.value.contains(hanaAccount.id))

    // Pending staff cannot sign in before manager approves; once approved, both email & phone + password work
    assertTrue(repo.authenticateUser("hana@gahwacafe.com", "9090").isFailure)
    assertTrue(repo.setUserApprovalStatus(hanaAccount.id, com.example.model.APPROVAL_STATUS_APPROVED).isSuccess)
    assertTrue(repo.authenticateUser("hana@gahwacafe.com", "4444").isFailure)
    assertTrue(repo.authenticateUser("0933445566", "9090").isSuccess)
    val loginNew = repo.authenticateUser("hana@gahwacafe.com", "9090")
    assertTrue(loginNew.isSuccess)
    assertEquals("Cashier / ገንዘብ ያዥ", loginNew.getOrNull()?.role)

    // 7. Removing sole Manager re-opens the 1-Manager slot
    val mgrAccount = repo.registeredAccounts.value.first { it.fullName == "Owner One" }
    assertTrue(repo.deleteRegisteredUser(mgrAccount.id).isSuccess)
    assertTrue(!repo.hasRegisteredManager.value)
  }

  @Test
  fun `low stock alerts come strictly from inventory items and clear on restock or dismiss`() {
    val repo = com.example.data.CafeRepository()

    // Menu items are ordering catalog only — starter catalog must not flash false low-stock alerts
    assertTrue(repo.activeLowStockAlerts.value.isEmpty())
    repo.updateMenuItemStock("m1", 0)
    assertTrue(repo.activeLowStockAlerts.value.isEmpty())

    // Adding a low-stock Inventory item raises an alert
    repo.addInventoryItem("Cake Slices", currentStock = 4.0, unitCost = 30.0, threshold = 10.0, unit = "pcs")
    assertTrue(repo.activeLowStockAlerts.value.any { it.itemName == "Cake Slices" })

    // Restocking above threshold clears its alert automatically
    repo.restockInventoryItem("Cake Slices", 10.0)
    assertTrue(repo.activeLowStockAlerts.value.none { it.itemName == "Cake Slices" })

    // Dismissing an inventory alert removes it from active alerts
    repo.addInventoryItem("Soft Drinks", currentStock = 2.0, unitCost = 32.0, threshold = 10.0, unit = "pcs")
    val softDrinkAlert = repo.activeLowStockAlerts.value.first { it.itemName == "Soft Drinks" }
    repo.dismissLowStockAlert(softDrinkAlert.id)
    assertTrue(repo.activeLowStockAlerts.value.none { it.id == softDrinkAlert.id })
  }

  @Test
  fun `calculateCurrentMonthTrend and calculateCurrentYearTrend use exact calendar windows and include PAID orders`() {
    val cal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.DECEMBER, 20, 12, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val nowMs = cal.timeInMillis
    val decFirstMs = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.DECEMBER, 1, 10, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val novMs = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.NOVEMBER, 15, 10, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val janMs = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.JANUARY, 5, 10, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val prevYearMs = java.util.Calendar.getInstance().apply {
      set(2025, java.util.Calendar.DECEMBER, 31, 20, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis

    val todayOrder = CafeOrder(
      id = "t1", orderNumber = 1, tableNumber = 1, tableLocation = "Main", waiterName = "A",
      timeAgo = "now", items = listOf(OrderItem("m1", "Coffee", 1, 100.0)),
      status = OrderStatus.SERVED, timestamp = nowMs, cashierVerified = true
    )
    // PAID but cashierVerified = false must still count
    val dec1Paid = todayOrder.copy(
      id = "d1", orderNumber = 2, timestamp = decFirstMs,
      items = listOf(OrderItem("m1", "Coffee", 1, 200.0)),
      cashierVerified = false, paymentStatus = com.example.model.PaymentStatus.PAID
    )
    val novOrder = todayOrder.copy(
      id = "n1", orderNumber = 3, timestamp = novMs,
      items = listOf(OrderItem("m1", "Coffee", 1, 300.0))
    )
    val janOrder = todayOrder.copy(
      id = "j1", orderNumber = 4, timestamp = janMs,
      items = listOf(OrderItem("m1", "Coffee", 1, 400.0))
    )
    val lastYearOrder = todayOrder.copy(
      id = "ly1", orderNumber = 5, timestamp = prevYearMs,
      items = listOf(OrderItem("m1", "Coffee", 1, 900.0))
    )

    val all = listOf(todayOrder, dec1Paid, novOrder, janOrder, lastYearOrder)

    val monthPts = RevenueAnalytics.calculateCurrentMonthTrend(all, nowMillis = nowMs)
    assertEquals(20, monthPts.size)
    assertEquals(300.0, monthPts.sumOf { it.totalRevenue }, 0.001)
    assertEquals(200.0, monthPts.first().totalRevenue, 0.001)
    assertEquals(100.0, monthPts.last().totalRevenue, 0.001)

    val yearPts = RevenueAnalytics.calculateCurrentYearTrend(all, nowMillis = nowMs)
    assertEquals(12, yearPts.size)
    assertEquals(1000.0, yearPts.sumOf { it.totalRevenue }, 0.001)
    assertEquals(400.0, yearPts.first().totalRevenue, 0.001)
    assertEquals(300.0, yearPts[10].totalRevenue, 0.001) // November
    assertEquals(300.0, yearPts.last().totalRevenue, 0.001) // December
  }

  @Test
  fun `calculateCafeProfitChartData keeps past orders in Monthly and Yearly tabs while Daily stays today only`() {
    val nowCal = java.util.Calendar.getInstance()
    val nowMs = nowCal.timeInMillis
    val sameMonthPastMs = java.util.Calendar.getInstance().apply {
      set(java.util.Calendar.DAY_OF_MONTH, 1)
      set(java.util.Calendar.HOUR_OF_DAY, 0)
      set(java.util.Calendar.MINUTE, 30)
      set(java.util.Calendar.SECOND, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val janPastMs = java.util.Calendar.getInstance().apply {
      set(java.util.Calendar.DAY_OF_YEAR, 1)
      set(java.util.Calendar.HOUR_OF_DAY, 1)
      set(java.util.Calendar.MINUTE, 0)
      set(java.util.Calendar.SECOND, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis

    val todayOrder = CafeOrder(
      id = "pc_t", orderNumber = 1, tableNumber = 1, tableLocation = "Main", waiterName = "A",
      timeAgo = "now", items = listOf(OrderItem("m1", "coffee (ቡና)", 1, 100.0, unitCost = 40.0)),
      status = OrderStatus.SERVED, timestamp = nowMs, cashierVerified = true,
      totalSalePrice = 100.0, cogs = 40.0, netProfit = 60.0
    )
    val monthEarlier = todayOrder.copy(
      id = "pc_m", orderNumber = 2, timestamp = sameMonthPastMs,
      totalSalePrice = 200.0, cogs = 80.0, netProfit = 120.0
    )
    val yearEarlier = todayOrder.copy(
      id = "pc_y", orderNumber = 3, timestamp = janPastMs,
      totalSalePrice = 300.0, cogs = 120.0, netProfit = 180.0
    )

    val list = if (nowCal.get(java.util.Calendar.DAY_OF_MONTH) == 1) {
      listOf(todayOrder)
    } else if (nowCal.get(java.util.Calendar.MONTH) == java.util.Calendar.JANUARY) {
      listOf(todayOrder, monthEarlier)
    } else {
      listOf(todayOrder, monthEarlier, yearEarlier)
    }

    val daily = com.example.ui.screens.calculateCafeProfitChartData(list, emptyList(), com.example.ui.screens.IncomeTimeframe.DAILY)
    val monthly = com.example.ui.screens.calculateCafeProfitChartData(list, emptyList(), com.example.ui.screens.IncomeTimeframe.MONTHLY)
    val yearly = com.example.ui.screens.calculateCafeProfitChartData(list, emptyList(), com.example.ui.screens.IncomeTimeframe.YEARLY)

    assertTrue(daily.totalProfit >= 60.0)
    assertTrue(monthly.totalProfit >= daily.totalProfit)
    assertTrue(yearly.totalProfit >= monthly.totalProfit)
    if (nowCal.get(java.util.Calendar.DAY_OF_MONTH) > 1) {
      assertEquals(180.0, monthly.totalProfit, 0.001)
    }
    if (nowCal.get(java.util.Calendar.MONTH) > java.util.Calendar.JANUARY) {
      assertEquals(360.0, yearly.totalProfit, 0.001)
    }
  }
}
