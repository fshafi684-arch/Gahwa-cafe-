package com.example

import com.example.analytics.ReportRangePreset
import com.example.analytics.ReportsCenterEngine
import com.example.model.CafeOrder
import com.example.model.InventoryItem
import com.example.model.MenuItem
import com.example.model.OrderItem
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.RecipeItem
import com.example.model.WaiterProfile
import com.example.util.CsvExportType
import com.example.util.CsvReportExporter
import com.example.util.PdfReportExporter
import com.example.util.ReportPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ReportsCenterEngineTest {

  private fun localMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int, min: Int = 0): Long {
    return Calendar.getInstance().apply {
      set(year, monthZeroBased, day, hour, min, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }

  private val sampleMenus = listOf(
    MenuItem(id = "m1", name = "Buna (ቡና)", category = "ትኩስ መጠጦች", price = 50.0, costPrice = 20.0, description = ""),
    MenuItem(id = "m2", name = "Cake Slice (ኬክ)", category = "ቁርስ እና ፈጣን ምግብ", price = 100.0, costPrice = 40.0, description = ""),
    MenuItem(id = "m3", name = "Mango Juice (ማንጎ ጁስ)", category = "ጁስ እና ለስላሳ", price = 120.0, costPrice = 50.0, description = "")
  )

  private val sampleInventory = listOf(
    InventoryItem("Coffee Beans", currentStock = 2.0, unitCost = 800.0, lowStockThreshold = 5.0, unit = "kg"),
    InventoryItem("Cake Slices", currentStock = 0.0, unitCost = 35.0, lowStockThreshold = 8.0, unit = "slices"),
    InventoryItem("Sugar", currentStock = 20.0, unitCost = 100.0, lowStockThreshold = 5.0, unit = "kg")
  )

  private val sampleRecipes = listOf(
    RecipeItem("m1", "coffee beans", 0.02),
    RecipeItem("m1", "Sugar", 0.01),
    RecipeItem("m2", "Cake Slices", 1.0)
  )

  private val sampleWaiters = listOf(
    WaiterProfile(id = "w1", name = "Abebe", initial = "A", section = "ውስጥ"),
    WaiterProfile(id = "w2", name = "Sara", initial = "S", section = "ውጪ")
  )

  @Test
  fun `daily monthly yearly and custom bounds filter orders accurately and match PDF`() {
    val todayNoon = localMillis(2026, Calendar.DECEMBER, 22, 12, 0)
    val oTodayCash = CafeOrder(
      id = "o1", orderNumber = 101, tableNumber = 1, tableLocation = "ውስጥ", waiterName = "Abebe",
      timeAgo = "now",
      items = listOf(OrderItem("m1", "Buna (ቡና)", 2, 50.0, unitCost = 20.0)),
      status = OrderStatus.SERVED, timestamp = localMillis(2026, Calendar.DECEMBER, 22, 9, 30),
      isTakeaway = false, paymentStatus = PaymentStatus.PAID, paymentMethod = PaymentMethod.CASH,
      cashierVerified = true, cashierVerificationMethod = PaymentMethod.CASH,
      totalSalePrice = 100.0, cogs = 40.0, netProfit = 60.0
    )
    val oTodayTakeawayTelebirr = CafeOrder(
      id = "o2", orderNumber = 102, tableNumber = 0, tableLocation = "መውሰጃ", waiterName = "Sara",
      timeAgo = "now",
      items = listOf(OrderItem("m2", "Cake Slice (ኬክ)", 1, 100.0, unitCost = 40.0)),
      status = OrderStatus.SERVED, timestamp = localMillis(2026, Calendar.DECEMBER, 22, 15, 10),
      isTakeaway = true, takeawayFee = 10.0, paymentStatus = PaymentStatus.PAID, paymentMethod = PaymentMethod.TELEBIRR,
      cashierVerified = true, cashierVerificationMethod = PaymentMethod.TELEBIRR,
      totalSalePrice = 110.0, cogs = 40.0, netProfit = 70.0
    )
    val oMonthCbe = CafeOrder(
      id = "o3", orderNumber = 103, tableNumber = 3, tableLocation = "ውስጥ", waiterName = "Abebe",
      timeAgo = "old",
      items = listOf(OrderItem("m3", "Mango Juice (ማንጎ ጁስ)", 1, 120.0, unitCost = 50.0)),
      status = OrderStatus.SERVED, timestamp = localMillis(2026, Calendar.DECEMBER, 5, 11, 0),
      isTakeaway = false, paymentStatus = PaymentStatus.PAID, paymentMethod = PaymentMethod.CBE_BIRR,
      cashierVerified = true, cashierVerificationMethod = PaymentMethod.CBE_BIRR,
      totalSalePrice = 120.0, cogs = 50.0, netProfit = 70.0
    )
    val oYearEarly = CafeOrder(
      id = "o4", orderNumber = 104, tableNumber = 2, tableLocation = "ውስጥ", waiterName = "Sara",
      timeAgo = "very old",
      items = listOf(OrderItem("m1", "Buna (ቡና)", 3, 50.0, unitCost = 20.0)),
      status = OrderStatus.SERVED, timestamp = localMillis(2026, Calendar.MARCH, 10, 14, 0),
      isTakeaway = false, paymentStatus = PaymentStatus.PAID, paymentMethod = PaymentMethod.CASH,
      cashierVerified = true, cashierVerificationMethod = PaymentMethod.CASH,
      totalSalePrice = 150.0, cogs = 60.0, netProfit = 90.0
    )
    val oUnpaidPending = CafeOrder(
      id = "o5", orderNumber = 105, tableNumber = 4, tableLocation = "ውስጥ", waiterName = "Abebe",
      timeAgo = "now",
      items = listOf(OrderItem("m1", "Buna (ቡና)", 1, 50.0, unitCost = 20.0)),
      status = OrderStatus.PREPARING, timestamp = localMillis(2026, Calendar.DECEMBER, 22, 10, 0),
      isTakeaway = false, paymentStatus = PaymentStatus.PENDING, cashierVerified = false
    )

    val allOrders = listOf(oTodayCash, oTodayTakeawayTelebirr, oMonthCbe, oYearEarly, oUnpaidPending)

    // DAILY
    val dailyBounds = ReportsCenterEngine.computeBounds(ReportRangePreset.DAILY, nowMillis = todayNoon)
    val dailySnap = ReportsCenterEngine.buildReportSnapshot(
      ReportRangePreset.DAILY, dailyBounds, allOrders, sampleWaiters, sampleMenus, sampleRecipes, sampleInventory
    )
    assertEquals(3, dailySnap.totalOrdersInRange)
    assertEquals(2, dailySnap.verifiedOrdersCount)
    assertEquals(210.0, dailySnap.totalRevenue, 0.01)
    assertEquals(80.0, dailySnap.totalCost, 0.01)
    assertEquals(130.0, dailySnap.totalProfit, 0.01)
    assertEquals(10.0, dailySnap.serviceTypeSplit.takeawayFees, 0.01)
    assertEquals(100.0, dailySnap.paymentSplit.first { it.method == PaymentMethod.CASH }.revenue, 0.01)
    assertEquals(110.0, dailySnap.paymentSplit.first { it.method == PaymentMethod.TELEBIRR }.revenue, 0.01)
    assertNotNull(dailySnap.topPeakHour)
    assertEquals(0, dailySnap.unlinkedSoldMenuCount)

    // Stock usage (case-insensitive coffee beans + Cake Slices out-of-stock flag)
    val coffeeUsage = dailySnap.stockUsageRows.find { it.itemName == "Coffee Beans" }
    val cakeUsage = dailySnap.stockUsageRows.find { it.itemName == "Cake Slices" }
    assertNotNull(coffeeUsage)
    assertEquals(0.04, coffeeUsage!!.quantityUsed, 0.0001)
    assertTrue(coffeeUsage.isLowStock)
    assertNotNull(cakeUsage)
    assertEquals(1.0, cakeUsage!!.quantityUsed, 0.0001)
    assertTrue(cakeUsage.isOutOfStock)

    // MONTHLY
    val monthBounds = ReportsCenterEngine.computeBounds(ReportRangePreset.MONTHLY, nowMillis = todayNoon)
    val monthSnap = ReportsCenterEngine.buildReportSnapshot(
      ReportRangePreset.MONTHLY, monthBounds, allOrders, sampleWaiters, sampleMenus, sampleRecipes, sampleInventory
    )
    assertEquals(3, monthSnap.verifiedOrdersCount)
    assertEquals(330.0, monthSnap.totalRevenue, 0.01)
    assertEquals(120.0, monthSnap.paymentSplit.first { it.method == PaymentMethod.CBE_BIRR }.revenue, 0.01)
    assertEquals(1, monthSnap.unlinkedSoldMenuCount) // Mango Juice has no recipe

    // YEARLY
    val yearBounds = ReportsCenterEngine.computeBounds(ReportRangePreset.YEARLY, nowMillis = todayNoon)
    val yearSnap = ReportsCenterEngine.buildReportSnapshot(
      ReportRangePreset.YEARLY, yearBounds, allOrders, sampleWaiters, sampleMenus, sampleRecipes, sampleInventory
    )
    assertEquals(4, yearSnap.verifiedOrdersCount)
    assertEquals(480.0, yearSnap.totalRevenue, 0.01)
    assertEquals(12, yearSnap.periodRows.size) // Jan..Dec

    // CUSTOM range reversed dates still normalize properly
    val customBounds = ReportsCenterEngine.computeBounds(
      preset = ReportRangePreset.CUSTOM,
      customStartMillis = localMillis(2026, Calendar.DECEMBER, 10, 18, 0),
      customEndMillis = localMillis(2026, Calendar.DECEMBER, 1, 20, 0)
    )
    val customSnap = ReportsCenterEngine.buildReportSnapshot(
      ReportRangePreset.CUSTOM, customBounds, allOrders, sampleWaiters, sampleMenus, sampleRecipes, sampleInventory
    )
    assertEquals(1, customSnap.verifiedOrdersCount)
    assertEquals(120.0, customSnap.totalRevenue, 0.01)

    // PDF parity check
    val pdfData = PdfReportExporter.buildReportDataForRange(
      period = ReportPeriod.CUSTOM,
      startMillis = customBounds.startMillis,
      endMillis = customBounds.endMillis,
      customDateRangeLabel = customBounds.labelEn,
      orders = allOrders,
      waiters = sampleWaiters,
      menuItems = sampleMenus
    )
    assertEquals(customSnap.totalRevenue, pdfData.totalRevenue, 0.01)
    assertEquals(customSnap.totalCost, pdfData.totalCogs, 0.01)
    assertEquals(customSnap.totalProfit, pdfData.totalProfit, 0.01)
    assertEquals(customBounds.labelEn, pdfData.dateRangeLabel)

    // CSV UTF-8 BOM + Amharic + RFC 4180 escaping
    val csvFull = CsvReportExporter.buildCsvContent(dailySnap, CsvExportType.FULL_REPORT)
    assertTrue(csvFull.startsWith("\uFEFF"))
    assertTrue(csvFull.contains("Gahwa Cafe Reports Center"))
    assertTrue(csvFull.contains("Coffee Beans"))
    assertTrue(csvFull.contains("ጥሬ ገንዘብ"))
    assertFalse(csvFull.contains("NaN"))

    val csvTx = CsvReportExporter.buildCsvContent(dailySnap, CsvExportType.TRANSACTIONS_ONLY)
    assertTrue(csvTx.startsWith("\uFEFF"))
    assertTrue(csvTx.contains("#101"))
    assertTrue(csvTx.contains("#102"))
    assertEquals("\"hello, \"\"world\"\"\"", CsvReportExporter.escapeCell("hello, \"world\""))
  }
}
