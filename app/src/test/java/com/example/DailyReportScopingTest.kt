package com.example

import com.example.analytics.ReportsCenterEngine
import com.example.data.CafeRepository
import com.example.model.CafeOrder
import com.example.model.OrderItem
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.ui.CafeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DailyReportScopingTest {

  @Before
  fun setUp() {
    Dispatchers.setMain(UnconfinedTestDispatcher())
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun `totalDailyRevenue includes only today's cashier-verified transactions`() = runBlocking {
    val repo = CafeRepository()
    val vm = CafeViewModel(repo)

    val now = System.currentTimeMillis()
    val startToday = ReportsCenterEngine.startOfDay(now)
    val yesterdayNoon = startToday - (12L * 3_600_000L)
    val lastWeek = startToday - (7L * 86_400_000L)

    val todayOrder = CafeOrder(
      id = "today_1", orderNumber = 1, tableNumber = 1, tableLocation = "ውስጥ", waiterName = "Abebe",
      timeAgo = "now", items = listOf(OrderItem("m1", "Buna", 2, 60.0)),
      status = OrderStatus.SERVED, timestamp = now,
      paymentStatus = PaymentStatus.PAID, paymentMethod = PaymentMethod.CASH,
      cashierVerified = true, cashierVerificationMethod = PaymentMethod.CASH,
      totalSalePrice = 120.0
    )
    val yesterdayOrder = todayOrder.copy(id = "yest_1", orderNumber = 2, timestamp = yesterdayNoon, totalSalePrice = 500.0)
    val lastWeekOrder = todayOrder.copy(id = "old_1", orderNumber = 3, timestamp = lastWeek, totalSalePrice = 900.0)
    val todayUnverified = todayOrder.copy(id = "today_u", orderNumber = 4, cashierVerified = false, paymentStatus = PaymentStatus.PENDING, totalSalePrice = 300.0)

    val ordersField = CafeRepository::class.java.getDeclaredField("_orders")
    ordersField.isAccessible = true
    @Suppress("UNCHECKED_CAST")
    val ordersFlow = ordersField.get(repo) as MutableStateFlow<List<CafeOrder>>
    ordersFlow.value = listOf(todayOrder, yesterdayOrder, lastWeekOrder, todayUnverified)

    val dailyTotal = withTimeout(5000L) {
      vm.totalDailyRevenue.first { it > 0.0 }
    }
    assertEquals(120.0, dailyTotal, 0.01)
  }
}
