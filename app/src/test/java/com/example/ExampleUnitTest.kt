package com.example

import com.example.data.CafeRepository
import com.example.model.OrderItem
import com.example.model.OrderStatus
import com.example.ui.CafeViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun testNoSampleRecordsByDefault() = runBlocking {
    val repository = CafeRepository()
    val orders = repository.orders.first()
    val waiters = repository.waiters.first()
    val cashiers = repository.cashiers.first()
    val deposits = repository.bankDeposits.first()
    val accounts = repository.registeredAccounts.first()
    assertEquals("Must not have any sample orders by default", 0, orders.size)
    assertEquals("Must not have any sample waiters by default", 0, waiters.size)
    assertEquals("Must not have any sample cashiers by default", 0, cashiers.size)
    assertEquals("Must not have any sample bank deposits by default", 0, deposits.size)
    assertEquals("Must not have any sample registered accounts by default", 0, accounts.size)
  }

  @Test
  fun testDailyIncomeUpdatesWhenOrderServed() = runBlocking {
    val repository = CafeRepository()
    val viewModel = CafeViewModel(repository)

    // Initial state: 0 revenue
    assertEquals(0.0, viewModel.totalDailyRevenue.value, 0.01)

    // Place an order for 2 coffees (60 ETB each) = 120 ETB
    val order = repository.createOrder(
      tableNumber = 1,
      tableLocation = "Main Floor",
      waiterName = "Layla",
      items = listOf(
        OrderItem(menuItemId = "1", name = "Ethiopian Jebena Buna", quantity = 2, unitPrice = 60.0)
      )
    )

    // Before serving (PREPARING): daily revenue must remain 0
    assertEquals(0.0, viewModel.totalDailyRevenue.value, 0.01)

    // Mark as READY
    repository.updateOrderStatus(order.id, OrderStatus.READY)
    assertEquals(0.0, viewModel.totalDailyRevenue.value, 0.01)

    // Mark as SERVED
    repository.updateOrderStatus(order.id, OrderStatus.SERVED)
    val currentOrders = repository.orders.first()
    val servedTotal = currentOrders.filter { it.status == OrderStatus.SERVED }.sumOf { it.total }
    assertEquals(120.0, servedTotal, 0.01)

    // Before cashier verification: verified revenue is 0
    assertEquals(0.0, viewModel.totalDailyRevenue.value, 0.01)

    // Cashier verifies payment: verified revenue updates to 120 ETB
    repository.verifyPaymentByCashier(order.id, "Cashier", com.example.model.PaymentMethod.CASH)
    val verifiedTotal = viewModel.orders.value.filter { it.cashierVerified }.sumOf { it.total }
    assertEquals(120.0, verifiedTotal, 0.01)

    // Verify mostly sold items rank
    val mostlySold = viewModel.getMostlySoldItems()
    assertEquals(1, mostlySold.size)
    assertEquals("Ethiopian Jebena Buna", mostlySold[0].name)
    assertEquals(2, mostlySold[0].quantitySold)
    assertEquals(120.0, mostlySold[0].totalRevenue, 0.01)
  }

  @Test
  fun testMultipleServedOrdersRanking() = runBlocking {
    val repository = CafeRepository()
    val viewModel = CafeViewModel(repository)

    // Order 1: 3 coffees
    val o1 = repository.createOrder(
      tableNumber = 1,
      tableLocation = "Main Floor",
      waiterName = "Tariq",
      items = listOf(OrderItem(menuItemId = "1", name = "Buna", quantity = 3, unitPrice = 50.0))
    )
    repository.updateOrderStatus(o1.id, OrderStatus.SERVED)
    repository.verifyPaymentByCashier(o1.id, "Cashier", com.example.model.PaymentMethod.CASH)

    // Order 2: 5 Tibs
    val o2 = repository.createOrder(
      tableNumber = 2,
      tableLocation = "Terrace",
      waiterName = "Layla",
      items = listOf(OrderItem(menuItemId = "2", name = "Special Tibs", quantity = 5, unitPrice = 300.0))
    )
    repository.updateOrderStatus(o2.id, OrderStatus.SERVED)
    repository.verifyPaymentByCashier(o2.id, "Cashier", com.example.model.PaymentMethod.CASH)

    val mostlySold = viewModel.getMostlySoldItems()
    assertEquals(2, mostlySold.size)
    // #1 must be Special Tibs (5 units sold)
    assertEquals("Special Tibs", mostlySold[0].name)
    assertEquals(5, mostlySold[0].quantitySold)
    assertEquals(1500.0, mostlySold[0].totalRevenue, 0.01)

    // #2 must be Buna (3 units sold)
    assertEquals("Buna", mostlySold[1].name)
    assertEquals(3, mostlySold[1].quantitySold)
    assertEquals(150.0, mostlySold[1].totalRevenue, 0.01)
  }

  @Test
  fun testKitchenSwipeToDeleteAndUndo() = runBlocking {
    val repository = CafeRepository()
    val viewModel = CafeViewModel(repository)

    val order = repository.createOrder(
      tableNumber = 4,
      tableLocation = "Main Floor",
      waiterName = "Sara",
      items = listOf(OrderItem(menuItemId = "10", name = "Cappuccino", quantity = 1, unitPrice = 75.0))
    )

    assertEquals(1, viewModel.orders.value.size)

    // Swipe to Delete action
    val deleted = viewModel.deleteOrder(order.id)
    assertEquals(order.id, deleted?.id)
    assertEquals(0, viewModel.orders.value.size)

    // Swipe Undo action
    viewModel.restoreOrder(deleted!!)
    assertEquals(1, viewModel.orders.value.size)
    assertEquals(order.id, viewModel.orders.value.first().id)

    // Swipe to Complete action (PREPARING -> READY -> SERVED)
    viewModel.updateOrderStatus(order.id, OrderStatus.READY)
    assertEquals(OrderStatus.READY, viewModel.orders.value.first().status)

    viewModel.updateOrderStatus(order.id, OrderStatus.SERVED)
    assertEquals(OrderStatus.SERVED, viewModel.orders.value.first().status)
  }

  @Test
  fun testStrictRegisteredStaffLoginAndApprovalGate() = runBlocking {
    val repository = CafeRepository()

    // 1. Unregistered email, name, or phone must NEVER be allowed to sign in
    assertTrue("Unregistered email must fail", repository.authenticateUser("stranger@cafe.com", "1111").isFailure)
    assertTrue("Unregistered name must fail", repository.authenticateUser("Random Stranger", "1111").isFailure)
    assertTrue("Unregistered phone must fail", repository.authenticateUser("0911001111", "1111").isFailure)
    assertEquals("No account should be auto-created on failed login", 0, repository.registeredAccounts.value.size)

    // 2. Missing-email (phone-only) registration must fail because both phone & email are required
    val phoneOnlyFail = repository.registerUser(
      fullName = "Phone Only",
      email = "0911001111",
      role = "Waitstaff / አስተናጋጅ",
      pin = "1111",
      phone = "0911001111"
    )
    assertTrue("Phone-only registration must fail", phoneOnlyFail.isFailure)

    // 3. Register a real waiter with BOTH phone and email + password -> defaults to pending
    val regResult = repository.registerUser(
      fullName = "Abebe Kebede",
      email = "abebe@gahwacafe.com",
      role = "Waitstaff / አስተናጋጅ",
      pin = "4321",
      phone = "0911001111"
    )
    assertTrue("Regular waiter registration should succeed", regResult.isSuccess)
    assertEquals(com.example.model.APPROVAL_STATUS_PENDING, regResult.getOrNull()?.approvalStatus)

    // 4. Before Manager approval, login fails with Waiting for Admin Approval
    val pendingLogin = repository.authenticateUser("abebe@gahwacafe.com", "4321")
    assertTrue("Pending user login must be blocked", pendingLogin.isFailure)
    assertEquals(com.example.model.MSG_WAITING_FOR_ADMIN_APPROVAL, pendingLogin.exceptionOrNull()?.message)

    // 5. Manager toggles status to 'approved'
    val account = repository.registeredAccounts.value.first { it.email == "abebe@gahwacafe.com" }
    assertTrue(repository.setUserApprovalStatus(account.id, com.example.model.APPROVAL_STATUS_APPROVED).isSuccess)

    // 6. Blank PIN, backdoor PINs, or wrong PIN still fail
    assertTrue("Blank PIN must fail", repository.authenticateUser("abebe@gahwacafe.com", "").isFailure)
    assertTrue("Backdoor PIN 8888 must fail", repository.authenticateUser("abebe@gahwacafe.com", "8888").isFailure)
    assertTrue("Backdoor PIN 2026 must fail", repository.authenticateUser("abebe@gahwacafe.com", "2026").isFailure)
    assertTrue("Wrong PIN must fail", repository.authenticateUser("0911001111", "9999").isFailure)

    // 7. Approved staff signs in cleanly with EITHER registered email OR registered phone + password
    val emailLogin = repository.authenticateUser("abebe@gahwacafe.com", "4321")
    assertTrue("Approved waiter should sign in with email and PIN", emailLogin.isSuccess)
    assertEquals("Abebe Kebede", emailLogin.getOrNull()?.fullName)

    val phoneLogin = repository.authenticateUser("0911001111", "4321")
    assertTrue("Approved waiter should sign in with phone and PIN", phoneLogin.isSuccess)
    assertEquals("Abebe Kebede", phoneLogin.getOrNull()?.fullName)
  }
}
