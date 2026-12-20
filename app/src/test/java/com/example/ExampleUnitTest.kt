package com.example

import com.example.data.CafeRepository
import com.example.model.OrderItem
import com.example.model.OrderStatus
import com.example.ui.CafeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExampleUnitTest {
  @Before
  fun setUpMainDispatcher() {
    Dispatchers.setMain(Dispatchers.Unconfined)
  }

  @After
  fun tearDownMainDispatcher() {
    Dispatchers.resetMain()
  }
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
    repository.verifyOrderByCashier(order.id, "Meron Cashier")
    assertEquals(1, viewModel.orders.value.size)

    // Without Cashier authentication (e.g., Waiter, Chef, or Manager), delete MUST be rejected
    viewModel.lockCashierPortal()
    val blockedDelete = viewModel.deleteOrder(order.id)
    assertEquals(null, blockedDelete)
    assertEquals(1, viewModel.orders.value.size)
    assertEquals(null, repository.deleteOrder(order.id, callerIsCashier = false))

    // Manager PIN authenticates Manager (NOT Cashier) -> STILL blocked from deleting orders
    assertTrue(viewModel.authenticateManager("8888"))
    viewModel.authenticateCashier("2222")
    assertEquals(null, viewModel.deleteOrder(order.id))
    viewModel.lockManagerPortal()

    // Pure Cashier authentication CAN delete & undo-restore even after cashier verification
    assertTrue(viewModel.authenticateCashier("2222"))
    val deleted = viewModel.deleteOrder(order.id)
    assertEquals(order.id, deleted?.id)
    assertEquals(0, viewModel.orders.value.size)

    assertTrue(viewModel.restoreOrder(deleted!!))
    assertEquals(1, viewModel.orders.value.size)
    assertEquals(order.id, viewModel.orders.value.first().id)

    // Kitchen completion action (PREPARING -> READY -> SERVED)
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

  @Test
  fun testRemoteStaffMergeAndApprovalSync() = runBlocking {
    val repository = CafeRepository()
    val remotePending = com.example.data.RemoteStaffAccount(
      id = "acc_remote_1",
      staffUid = "uid_remote_1",
      fullName = "Blen Remote",
      email = "blen@gahwacafe.com",
      phone = "0955667788",
      role = "Waitstaff / አስተናጋጅ",
      isManager = false,
      approvalStatus = com.example.model.APPROVAL_STATUS_PENDING
    )
    repository.mergeRemoteStaffAccounts(listOf(remotePending))
    assertEquals(1, repository.registeredAccounts.value.size)
    assertEquals(
      com.example.model.APPROVAL_STATUS_PENDING,
      repository.registeredAccounts.value.first().approvalStatus
    )

    // Manager approves locally without Google auth connected
    assertTrue(
      repository.setUserApprovalStatus("acc_remote_1", com.example.model.APPROVAL_STATUS_APPROVED).isSuccess
    )
    assertEquals(
      com.example.model.APPROVAL_STATUS_APPROVED,
      repository.registeredAccounts.value.first().approvalStatus
    )

    // Merging updated remote snapshot updates cleanly without creating duplicate rows
    val remoteApproved = remotePending.copy(approvalStatus = com.example.model.APPROVAL_STATUS_APPROVED)
    repository.mergeRemoteStaffAccounts(listOf(remoteApproved))
    assertEquals(1, repository.registeredAccounts.value.size)
    assertEquals(
      com.example.model.APPROVAL_STATUS_APPROVED,
      repository.registeredAccounts.value.first().approvalStatus
    )
  }

  @Test
  fun testServewareCalculationWaiterCollectionAndCashierVerification() = runBlocking {
    val repository = CafeRepository()
    val viewModel = CafeViewModel(repository)

    // 1. Dine-in order: 2x Pasta (2 dishes, 2 forks), 1x Buna coffee (1 cup, 1 spoon), 1x Mango Juice (1 juiceGlass, 1 spoon)
    val dineInOrder = repository.createOrder(
      tableNumber = 3,
      tableLocation = "In (እዚህ የሚበላ)",
      waiterName = "Zehara",
      items = listOf(
        OrderItem(menuItemId = "m18", name = "Pasta with Sauce (ፓስታ)", quantity = 2, unitPrice = 150.0),
        OrderItem(menuItemId = "m1", name = "coffee (ቡና)", quantity = 1, unitPrice = 35.0),
        OrderItem(menuItemId = "m60", name = "Mango Juice (ማንጎ ጁስ)", quantity = 1, unitPrice = 90.0)
      ),
      isTakeaway = false
    )

    // 2. Takeaway order -> 0 expected serveware, no record created
    repository.createOrder(
      tableNumber = 0,
      tableLocation = "Out (ይዞ የሚወጣ)",
      waiterName = "Zehara",
      items = listOf(
        OrderItem(menuItemId = "m1", name = "coffee (ቡና)", quantity = 2, unitPrice = 35.0, isPackaged = true, packagedQuantity = 2)
      ),
      isTakeaway = true,
      takeawayFee = 20.0
    )

    assertEquals(1, viewModel.servewareRecords.value.size)
    val rec = viewModel.servewareRecords.value.first()
    assertEquals(dineInOrder.id, rec.orderId)
    assertEquals(com.example.model.ServewareStatus.ISSUED, rec.status)
    assertEquals(2, rec.expected.dishes)
    assertEquals(1, rec.expected.cups)
    assertEquals(2, rec.expected.forks)
    assertEquals(2, rec.expected.spoons)
    assertEquals(1, rec.expected.juiceGlasses)
    assertEquals(8, rec.expected.totalPieces)

    // 3. Waiter collects & returns (reports 1 spoon missing)
    val collected = rec.expected.copy(spoons = 1)
    viewModel.collectServewareByWaiter(rec.id, collected, note = "1 spoon left on counter")
    val afterWaiter = viewModel.servewareRecords.value.first()
    assertEquals(com.example.model.ServewareStatus.WAITER_COLLECTED, afterWaiter.status)
    assertEquals(1, afterWaiter.waiterCollected.spoons)

    // 4. Cashier verifies returned serveware with 1 spoon missing
    viewModel.verifyServewareByCashier(rec.id, "Meron Cashier", collected, note = "Confirmed 1 spoon missing")
    val verified = viewModel.servewareRecords.value.first()
    assertEquals(com.example.model.ServewareStatus.CASHIER_VERIFIED, verified.status)
    assertEquals("Meron Cashier", verified.verifiedByCashierName)
    assertEquals(1, verified.missingSpoons)
    assertEquals(1, verified.totalMissing)
    assertTrue(verified.hasDiscrepancy)
  }

  @Test
  fun testWaiterEodSubmissionAndCashierPaymentCollectionVerification() = runBlocking {
    val repository = CafeRepository()
    val viewModel = CafeViewModel(repository)

    // Waiter Hana completes 1 Cash order (200 ETB) and 1 Telebirr order (150 ETB)
    val cashOrder = repository.createOrder(
      tableNumber = 1,
      tableLocation = "Main room",
      waiterName = "Hana",
      items = listOf(OrderItem("m30", "Tegabino", 1, 200.0))
    )
    repository.verifyPaymentByCashier(cashOrder.id, "Meron", com.example.model.PaymentMethod.CASH)
    repository.processPayment(cashOrder.id, com.example.model.PaymentMethod.CASH, 200.0, 0.0)

    val telebirrOrder = repository.createOrder(
      tableNumber = 2,
      tableLocation = "Main room",
      waiterName = "Hana",
      items = listOf(OrderItem("m18", "Pasta", 1, 150.0))
    )
    repository.verifyPaymentByCashier(telebirrOrder.id, "Meron", com.example.model.PaymentMethod.TELEBIRR)
    repository.processPayment(telebirrOrder.id, com.example.model.PaymentMethod.TELEBIRR, 150.0, 0.0, "TB-901")

    // Waiter submits EOD reconciliation
    val recon = viewModel.getShiftReconciliation("Hana", customCountedCash = 200.0)
    assertEquals(200.0, recon.cashRevenue, 0.01)
    assertEquals(150.0, recon.telebirrRevenue, 0.01)
    assertEquals(350.0, recon.expectedCollectedTotal, 0.01)
    viewModel.submitShiftReconciliation(recon)

    // Cashier collects 190 ETB cash (-10 variance) & verifies 150 ETB digital
    viewModel.verifyWaiterShiftByCashier(
      waiterName = "Hana",
      cashierName = "Meron",
      collectedCash = 190.0,
      verifiedDigitalAmount = 150.0,
      note = "10 ETB change coin shortage"
    )

    val allRecons = viewModel.getAllWaitersShiftReconciliations()
    val hanaRecon = allRecons.first { it.waiterName == "Hana" }
    assertTrue(hanaRecon.cashierVerified)
    assertEquals("Meron", hanaRecon.cashierVerifiedBy)
    assertEquals(190.0, hanaRecon.collectedCashByCashier, 0.01)
    assertEquals(150.0, hanaRecon.verifiedDigitalAmount, 0.01)
    assertEquals(-10.0, hanaRecon.cashierCashVariance, 0.01)
    assertEquals("10 ETB change coin shortage", hanaRecon.cashierNote)
  }

  @Test
  fun testPdfReportIncludesPerWaiterDailyServedItemsBreakdown() {
    val now = System.currentTimeMillis()
    val orders = listOf(
      com.example.model.CafeOrder(
        id = "o1",
        orderNumber = 1,
        tableNumber = 1,
        tableLocation = "Main room",
        waiterName = "Zehara",
        timeAgo = "now",
        items = listOf(
          OrderItem("m1", "coffee (ቡና)", 3, 40.0, unitCost = 15.0),
          OrderItem("m30", "Tegabino (ተጋቢኖ)", 1, 200.0, unitCost = 90.0)
        ),
        status = OrderStatus.SERVED,
        timestamp = now,
        cashierVerified = true
      ),
      com.example.model.CafeOrder(
        id = "o2",
        orderNumber = 2,
        tableNumber = 0,
        tableLocation = "Takeaway",
        waiterName = "Zehara",
        timeAgo = "now",
        items = listOf(
          OrderItem("m1", "coffee (ቡና)", 2, 40.0, unitCost = 15.0)
        ),
        status = OrderStatus.SERVED,
        timestamp = now,
        isTakeaway = true,
        takeawayFee = 20.0,
        cashierVerified = true
      ),
      com.example.model.CafeOrder(
        id = "o3",
        orderNumber = 3,
        tableNumber = 4,
        tableLocation = "Main room",
        waiterName = "Blen",
        timeAgo = "now",
        items = listOf(
          OrderItem("m60", "Mango Juice", 2, 100.0, unitCost = 40.0)
        ),
        status = OrderStatus.SERVED,
        timestamp = now,
        cashierVerified = true
      )
    )

    val report = com.example.util.PdfReportExporter.buildReportData(
      period = com.example.util.ReportPeriod.DAILY,
      orders = orders,
      waiters = emptyList()
    )

    assertEquals(2, report.staffSummary.size)
    val zehara = report.staffSummary.first { it.name == "Zehara" }
    assertEquals(2, zehara.ordersCount)
    assertEquals(1, zehara.dineInCount)
    assertEquals(1, zehara.takeawayCount)
    assertEquals(2, zehara.servedItems.size)
    assertEquals("coffee (ቡና)", zehara.servedItems[0].name)
    assertEquals(5, zehara.servedItems[0].quantity)
    assertEquals("Tegabino (ተጋቢኖ)", zehara.servedItems[1].name)
    assertEquals(1, zehara.servedItems[1].quantity)

    val blen = report.staffSummary.first { it.name == "Blen" }
    assertEquals(1, blen.ordersCount)
    assertEquals(1, blen.servedItems.size)
    assertEquals("Mango Juice", blen.servedItems[0].name)
    assertEquals(2, blen.servedItems[0].quantity)
  }

  @Test
  fun testAddAdditionalServewareToActiveAndVerifiedRecords() = runBlocking {
    val repository = CafeRepository()
    val viewModel = CafeViewModel(repository)

    val order = repository.createOrder(
      tableNumber = 3,
      tableLocation = "In (እዚህ የሚበላ)",
      waiterName = "Zehara",
      items = listOf(OrderItem(menuItemId = "m18", name = "Pasta with Sauce (ፓስታ)", quantity = 1, unitPrice = 150.0)),
      isTakeaway = false
    )

    val initialRec = viewModel.servewareRecords.value.first { it.orderId == order.id }
    assertEquals(1, initialRec.expected.dishes)
    assertEquals(1, initialRec.expected.forks)
    assertEquals(0, initialRec.expected.spoons)

    // Customer asks for 1 sharing plate, 2 extra spoons, and 1 water glass
    val added = viewModel.addAdditionalServewareToRecord(
      recordId = initialRec.id,
      additional = com.example.model.ServewareBundle(dishes = 1, spoons = 2, juiceGlasses = 1),
      note = "Extra sharing dish and water glass"
    )
    assertNotNull(added)
    assertEquals(2, added!!.expected.dishes)
    assertEquals(1, added.expected.forks)
    assertEquals(2, added.expected.spoons)
    assertEquals(1, added.expected.juiceGlasses)
    assertTrue(added.foodSummary.contains("+ተጨማሪ"))

    // Waiter collects & Cashier verifies all updated items
    viewModel.collectServewareByWaiter(added.id, added.expected)
    viewModel.verifyServewareByCashier(added.id, "Meron Cashier", added.expected)
    val verified = viewModel.servewareRecords.value.first { it.id == added.id }
    assertEquals(com.example.model.ServewareStatus.CASHIER_VERIFIED, verified.status)
    assertEquals(0, verified.totalMissing)

    // Adding extra serveware after Cashier already verified creates a supplemental record without altering closed history
    val supplemental = viewModel.addAdditionalServewareToRecord(
      recordId = verified.id,
      additional = com.example.model.ServewareBundle(cups = 1),
      note = "Late extra cup"
    )
    assertNotNull(supplemental)
    assertNotEquals(verified.id, supplemental!!.id)
    assertEquals(0, supplemental.orderNumber)
    assertEquals(1, supplemental.expected.cups)
    assertEquals(com.example.model.ServewareStatus.ISSUED, supplemental.status)
    assertEquals(2, viewModel.servewareRecords.value.size)
  }

  @Test
  fun testStandaloneIssueExtraServewareWorkflow() = runBlocking {
    val repository = CafeRepository()
    val viewModel = CafeViewModel(repository)

    val extraRec = viewModel.issueExtraServeware(
      tableNumber = 7,
      tableLocation = "ውጪ (Open Space)",
      waiterName = "Blen",
      extra = com.example.model.ServewareBundle(dishes = 2, cups = 1, forks = 2, spoons = 3, juiceGlasses = 2),
      reason = "Sharing plates & extra water glasses"
    )
    assertNotNull(extraRec)
    assertEquals(0, extraRec!!.orderNumber)
    assertEquals(7, extraRec.tableNumber)
    assertEquals(10, extraRec.expected.totalPieces)
    assertEquals(com.example.model.ServewareStatus.ISSUED, extraRec.status)

    // Waiter collects 9 pieces (1 spoon missing), Cashier verifies
    val returned = extraRec.expected.copy(spoons = 2)
    viewModel.collectServewareByWaiter(extraRec.id, returned, note = "1 spoon missing")
    viewModel.verifyServewareByCashier(extraRec.id, "Meron Cashier", returned, note = "Missing 1 spoon")

    val finalRec = viewModel.servewareRecords.value.first { it.id == extraRec.id }
    assertEquals(com.example.model.ServewareStatus.CASHIER_VERIFIED, finalRec.status)
    assertEquals(1, finalRec.missingSpoons)
    assertEquals(1, finalRec.totalMissing)
    assertTrue(finalRec.hasDiscrepancy)
  }

  @Test
  fun testCustomSharedDishCountAtOrderSubmission() = runBlocking {
    val repository = CafeRepository()
    val viewModel = CafeViewModel(repository)

    // Pick 2 pasta + 1 shiro + 1 coffee from menuItems
    val pasta = viewModel.menuItems.value.first { it.id == "m18" }
    val shiro = viewModel.menuItems.value.first { it.id == "m30" }
    val coffee = viewModel.menuItems.value.first { it.id == "m1" }

    viewModel.setTakeaway(false)
    viewModel.addItemToCart(pasta.id)
    viewModel.addItemToCart(pasta.id)
    viewModel.addItemToCart(shiro.id)
    viewModel.addItemToCart(coffee.id)

    // Auto would expect 3 dishes (2 pasta + 1 shiro), but waiter specifies all served together on 1 dish
    viewModel.setCustomCartDishes(1)
    assertEquals(1, viewModel.customCartDishes.value)

    val result = viewModel.submitCurrentOrderWithResult()
    assertTrue(result is com.example.model.OrderPlacementResult.Success)
    assertEquals(null, viewModel.customCartDishes.value)

    val rec = viewModel.servewareRecords.value.first()
    assertEquals(1, rec.expected.dishes)
    assertEquals(1, rec.expected.cups)
    assertEquals(2, rec.expected.forks)
    assertEquals(2, rec.expected.spoons)
    assertTrue(rec.foodSummary.contains("በ1 ሳህን በጋራ"))
  }

  @Test
  fun testPostOrderSharedDishAdjustmentPreventsFalseMissingCount() = runBlocking {
    val repository = CafeRepository()
    val viewModel = CafeViewModel(repository)

    val order = repository.createOrder(
      tableNumber = 4,
      tableLocation = "In (እዚህ የሚበላ)",
      waiterName = "Zehara",
      items = listOf(
        OrderItem(menuItemId = "m18", name = "Pasta with Sauce (ፓስታ)", quantity = 3, unitPrice = 150.0)
      ),
      isTakeaway = false
    )

    val rec = viewModel.servewareRecords.value.first { it.orderId == order.id }
    assertEquals(3, rec.expected.dishes)
    assertEquals(3, rec.expected.forks)

    // Waiter adjusts expected dishes from 3 down to 2 because 3 pasta portions were served on 2 dishes
    val adjusted = viewModel.updateExpectedServeware(
      recordId = rec.id,
      updatedExpected = rec.expected.copy(dishes = 2),
      note = "Served on 2 shared dishes"
    )
    assertNotNull(adjusted)
    assertEquals(2, adjusted!!.expected.dishes)
    assertEquals(3, adjusted.expected.forks)

    // Waiter returns 2 dishes & 3 forks; Cashier verifies with 1 dish after recounting -> 0 missing
    val returnedOneDish = adjusted.expected.copy(dishes = 1)
    viewModel.collectServewareByWaiter(
      recordId = adjusted.id,
      collected = returnedOneDish,
      expectedOverride = adjusted.expected.copy(dishes = 1)
    )
    viewModel.verifyServewareByCashier(
      recordId = adjusted.id,
      cashierName = "Meron Cashier",
      verifiedCounts = returnedOneDish,
      expectedOverride = adjusted.expected.copy(dishes = 1)
    )

    val finalRec = viewModel.servewareRecords.value.first { it.id == adjusted.id }
    assertEquals(1, finalRec.expected.dishes)
    assertEquals(1, finalRec.cashierVerifiedCounts.dishes)
    assertEquals(0, finalRec.totalMissing)
    assertEquals(false, finalRec.hasDiscrepancy)
  }

  @Test
  fun testGoogleEmailResolutionFallbacks() {
    assertEquals(
      "provider@gmail.com",
      com.example.data.FirebaseSyncService.resolveGoogleAccountEmail(
        firebaseUserEmail = null,
        providerEmails = listOf(null, "  provider@gmail.com  "),
        additionalProfileEmail = "other@gmail.com",
        credentialId = "cred@gmail.com",
        idToken = null
      )
    )
    assertEquals(
      "profile@gmail.com",
      com.example.data.FirebaseSyncService.resolveGoogleAccountEmail(
        firebaseUserEmail = "",
        providerEmails = listOf("", null),
        additionalProfileEmail = "profile@gmail.com",
        credentialId = "cred@gmail.com",
        idToken = null
      )
    )
    assertEquals(
      "cred@gmail.com",
      com.example.data.FirebaseSyncService.resolveGoogleAccountEmail(
        firebaseUserEmail = null,
        providerEmails = emptyList(),
        additionalProfileEmail = null,
        credentialId = "cred@gmail.com",
        idToken = null
      )
    )
    assertEquals(
      "Gahwa Owner",
      com.example.data.FirebaseSyncService.resolveGoogleDisplayName(
        firebaseDisplayName = null,
        providerNames = listOf(null, " Gahwa Owner "),
        additionalProfileName = "Backup Name",
        credentialDisplayName = "Cred Name",
        idToken = null
      )
    )
  }

  @Test
  fun testRecipeAndMenuStockBlocksWaiterAndKitchen() = runBlocking {
    val repository = CafeRepository()
    val viewModel = CafeViewModel(repository)

    val pasta = viewModel.menuItems.value.first { it.id == "m18" }
    // Configure recipe: Pasta needs 200g dry pasta; set dry pasta inventory to 150g (NOT enough for 1 order!)
    viewModel.addInventoryItem("Dry Pasta", currentStock = 150.0, unitCost = 0.2, threshold = 200.0, unit = "grams")
    viewModel.addOrUpdateRecipe(pasta.id, "Dry Pasta", quantityNeeded = 200.0)

    // 1. Waiter tries to add item -> blocked immediately due to insufficient recipe ingredient
    viewModel.addItemToCart(pasta.id)
    assertEquals(0, viewModel.cart.value[pasta.id] ?: 0)
    assertNotNull(viewModel.orderErrorMessage.value)
    assertTrue(viewModel.menuAvailability.value[pasta.id]?.isAvailable == false)

    // 2. Direct submission attempt -> also returns InsufficientStock
    val blockedSubmit = repository.createOrderWithInventoryTransaction(
      tableNumber = 1,
      tableLocation = "Main room",
      waiterName = "Blen",
      items = listOf(OrderItem(pasta.id, pasta.name, 1, pasta.price, pasta.costPrice))
    )
    assertTrue(blockedSubmit is com.example.model.OrderPlacementResult.InsufficientStock)

    // 3. Kitchen receives an external/synced order while inventory lacks ingredients -> Kitchen advancement is blocked
    val externalOrder = com.example.model.CafeOrder(
      id = "ord_ext_shortage_test",
      orderNumber = 999,
      tableNumber = 2,
      tableLocation = "Main room",
      waiterName = "Blen",
      timeAgo = "Just now",
      items = listOf(OrderItem(pasta.id, pasta.name, 1, pasta.price, pasta.costPrice)),
      status = OrderStatus.PREPARING,
      totalSalePrice = pasta.price,
      cogs = pasta.costPrice,
      netProfit = (pasta.price - pasta.costPrice).coerceAtLeast(0.0)
    )
    repository.injectRemoteSyncedOrderForTesting(externalOrder)
    val (canPrepBefore, reasonBefore) = viewModel.canKitchenPrepareOrder(externalOrder.id)
    assertEquals(false, canPrepBefore)
    assertNotNull(reasonBefore)
    val (kitchenOk, kitchenErr) = viewModel.tryAdvanceKitchenOrderStatus(externalOrder.id, OrderStatus.READY)
    assertEquals(false, kitchenOk)
    assertNotNull(kitchenErr)
    assertEquals(OrderStatus.PREPARING, viewModel.orders.value.first { it.id == externalOrder.id }.status)

    // 4. Restock Dry Pasta to 500g -> Waiter can add up to 2 portions, blocked on 3rd; Kitchen can now complete
    viewModel.restockInventoryItem("Dry Pasta", 350.0) // now 500g
    val (canPrepAfter, _) = viewModel.canKitchenPrepareOrder(externalOrder.id)
    assertEquals(true, canPrepAfter)
    val (kitchenOkAfter, _) = viewModel.tryAdvanceKitchenOrderStatus(externalOrder.id, OrderStatus.READY)
    assertEquals(true, kitchenOkAfter)

    viewModel.clearOrderErrorMessage()
    viewModel.addItemToCart(pasta.id)
    viewModel.addItemToCart(pasta.id)
    assertEquals(2, viewModel.cart.value[pasta.id])
    // 3rd portion needs 600g > 500g -> blocked!
    viewModel.addItemToCart(pasta.id)
    assertEquals(2, viewModel.cart.value[pasta.id])

    val okSubmit = viewModel.submitCurrentOrderWithResult()
    assertTrue(okSubmit is com.example.model.OrderPlacementResult.Success)
    // Dry Pasta deducted: 500g - 400g = 100g
    val remainingPasta = viewModel.inventory.value.first { it.itemName == "Dry Pasta" }.currentStock
    assertEquals(100.0, remainingPasta, 0.01)

    // Cashier deletes that order -> inventory restocked back to 500g
    val placedId = (okSubmit as com.example.model.OrderPlacementResult.Success).order.id
    viewModel.authenticateCashier("2222")
    assertNotNull(viewModel.deleteOrder(placedId))
    val restockedPasta = viewModel.inventory.value.first { it.itemName == "Dry Pasta" }.currentStock
    assertEquals(500.0, restockedPasta, 0.01)
  }

  @Test
  fun testUniqueSingleUseStaffInvites() = runBlocking {
    val repository = CafeRepository()

    // Shared short cafe code format MUST be rejected by personal invite validator
    assertEquals(false, com.example.model.isValidStaffInviteCode("GHW-7K2M9"))
    assertEquals(true, com.example.model.isValidStaffInviteCode("ghw-8k2m-9p4q"))

    val inv1 = repository.createStaffInvite("Dawit", "Waitstaff / አስተናጋጅ", "ውስጥ").getOrThrow()
    val inv2 = repository.createStaffInvite("Meron", "Cashier / ገንዘብ ያዥ", "ውስጥ").getOrThrow()
    assertNotEquals("Each staff member must get a distinct code", inv1.code, inv2.code)
    assertTrue(com.example.model.isValidStaffInviteCode(inv1.code))

    // Redeeming inv1 once succeeds; attempting to redeem inv1 for another email fails
    val firstRedeem = repository.redeemLocalStaffInviteForTesting(inv1.code, "dawit@gmail.com")
    assertTrue(firstRedeem.isSuccess)
    val secondRedeem = repository.redeemLocalStaffInviteForTesting(inv1.code, "stranger@gmail.com")
    assertTrue(secondRedeem.isFailure)
  }

  @Test
  fun testDeleteMenuItemCleansRecipesAlertsAndCart() = runBlocking {
    val repository = CafeRepository()
    val viewModel = CafeViewModel(repository)

    val initialCount = viewModel.menuItems.value.size
    val target = viewModel.menuItems.value.first { it.id == "m1" }
    viewModel.addInventoryItem("Coffee Beans", currentStock = 500.0, unitCost = 0.5, threshold = 50.0, unit = "g")
    viewModel.addOrUpdateRecipe(target.id, "Coffee Beans", quantityNeeded = 15.0)
    viewModel.addItemToCart(target.id)
    assertEquals(1, viewModel.cart.value[target.id])

    val deleted = viewModel.deleteMenuItem(target.id)
    assertNotNull(deleted)
    assertEquals(target.id, deleted?.id)
    assertEquals(initialCount - 1, viewModel.menuItems.value.size)
    assertTrue(viewModel.menuItems.value.none { it.id == target.id })
    assertTrue(viewModel.recipes.value.none { it.menuItemId == target.id })
    assertEquals(null, viewModel.cart.value[target.id])
    assertEquals(null, viewModel.deleteMenuItem("nonexistent_id"))
  }
}
