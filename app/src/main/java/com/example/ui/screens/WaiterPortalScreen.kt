package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.TableBar
import androidx.compose.material.icons.filled.TakeoutDining
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Payments
import androidx.compose.ui.unit.sp
import com.example.model.CafeOrder
import com.example.model.MenuItem
import com.example.model.MenuItemStockAvailability
import com.example.model.OrderItem
import com.example.model.OrderPlacementResult
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.ServewareControlRecord
import com.example.model.ServewareStatus
import com.example.ui.theme.OrderStatusBadge
import com.example.model.WaiterProfile
import com.example.ui.CafeViewModel
import com.example.ui.WaiterNavTab
import com.example.ui.theme.GahwaAmberBorder
import com.example.ui.theme.GahwaGreenBorder
import com.example.ui.theme.GahwaRedBg
import com.example.ui.theme.GahwaRedBorder
import com.example.ui.theme.GahwaRedText
import com.example.ui.theme.AdaptiveContainer
import com.example.ui.theme.GahwaAmberBg
import com.example.ui.theme.GahwaAmberDisc
import com.example.ui.theme.GahwaAmberText
import com.example.ui.theme.GahwaBgDark
import com.example.ui.theme.GahwaCardBg
import com.example.ui.theme.GahwaCardInnerBg
import com.example.ui.theme.GahwaCoffeeVignette
import com.example.ui.theme.GahwaCreamDisc
import com.example.ui.theme.GahwaDialogBg
import com.example.ui.theme.GahwaGold
import com.example.ui.theme.GahwaGoldLight
import com.example.ui.theme.GahwaGoldPillBg
import com.example.ui.theme.GahwaGreen
import com.example.ui.theme.GahwaGreenBg
import com.example.ui.theme.GahwaGreenText
import com.example.ui.theme.GahwaSolidCardBorder
import com.example.ui.theme.GahwaTextMuted
import com.example.ui.theme.GahwaTextPrimary
import com.example.ui.theme.GahwaTextSecondary
import com.example.ui.theme.GahwaTitleOnDark
import com.example.ui.theme.GahwaSubtitleOnDark
import com.example.ui.theme.GahwaUploadedBg
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import kotlinx.coroutines.launch

@Composable
fun WaiterPortalScreen(
  viewModel: CafeViewModel,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val isClockedIn by viewModel.isClockedIn.collectAsState()
  val selectedWaiter by viewModel.selectedWaiter.collectAsState()
  val currentTab by viewModel.currentWaiterTab.collectAsState()
  val waiters by viewModel.waiters.collectAsState()
  val selectedRoom by viewModel.selectedRoom.collectAsState()
  val selectedTableNumber by viewModel.selectedTableNumber.collectAsState()
  val menuItems by viewModel.menuItems.collectAsState()
  val cart by viewModel.cart.collectAsState()
  val orders by viewModel.orders.collectAsState()
  val servewareRecords by viewModel.servewareRecords.collectAsState()
  val orderErrorMessage by viewModel.orderErrorMessage.collectAsState()

  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  var activePaymentOrder by remember { mutableStateOf<CafeOrder?>(null) }
  val currentUser by viewModel.currentUser.collectAsState()
  val activeWaiter = selectedWaiter
    ?: waiters.find { w ->
      currentUser?.fullName?.let { uName ->
        w.name.contains(uName, ignoreCase = true) || uName.contains(w.name, ignoreCase = true)
      } == true
    }
    ?: waiters.firstOrNull()
    ?: WaiterProfile(
      id = "w_auto",
      name = currentUser.fullName.ifBlank { "Waiter (አስተናጋጅ)" },
      initial = currentUser.fullName.firstOrNull()?.toString() ?: "W",
      section = "ውስጥ",
      pin = "",
      phone = ""
    )

  LaunchedEffect(activeWaiter) {
    if (!isClockedIn || selectedWaiter == null) {
      viewModel.clockInWaiter(activeWaiter)
    }
  }

  BackHandler {
    if (currentTab != WaiterNavTab.ORDER) {
      viewModel.setWaiterTab(WaiterNavTab.ORDER)
    } else {
      onNavigateBack()
    }
  }

  val pendingServewareCount = remember(servewareRecords, activeWaiter) {
    servewareRecords.count {
      it.status == ServewareStatus.ISSUED && doesServewareBelongToWaiter(it.waiterName, activeWaiter)
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(GahwaCoffeeVignette)
  ) {
    // Waiter Flow - directly opens order taking interface without showing a waiter selection list or pin prompt
    ScaffoldWithWaiterNav(
      currentTab = currentTab,
      onTabSelected = { viewModel.setWaiterTab(it) },
      selectedWaiter = activeWaiter,
      pendingServewareCount = pendingServewareCount,
      onClockOut = { onNavigateBack() },
      snackbarHostState = snackbarHostState
    ) {
        when (currentTab) {
          WaiterNavTab.TABLES,
          WaiterNavTab.ORDER -> {
            // Waiter Menu Ordering View (In or Out)
            WaiterOrderTakingView(
              viewModel = viewModel,
              menuItems = menuItems,
              cart = cart,
              selectedRoom = selectedRoom,
              selectedTableNumber = selectedTableNumber,
              selectedWaiter = activeWaiter,
              onBack = {
                onNavigateBack()
              },
              onOrderSubmitted = {
                scope.launch {
                  snackbarHostState.showSnackbar("ትዕዛዙ ወደ ወጥ ቤት (Kitchen) ተልኳል!")
                }
              }
            )
          }
          WaiterNavTab.QUEUE -> {
            // Waiter Order Status Queue with Payment Settlement - shows only the history of the person taking the order
            val myOrders = remember(orders, activeWaiter) {
              orders.filter { doesOrderBelongToWaiter(it, activeWaiter) }
            }
            WaiterOrdersQueueView(
              orders = myOrders,
              servewareRecords = servewareRecords,
              currentWaiter = activeWaiter,
              onProcessPayment = { order ->
                activePaymentOrder = order
              },
              onMarkPaidAndClearTable = { order ->
                val success = viewModel.markOrderPaidAndClearTable(order.id, activeWaiter.name)
                scope.launch {
                  if (success) {
                    snackbarHostState.showSnackbar("✓ ትዕዛዝ #${order.orderNumber} ክፍያ ተፈጽሟል!")
                  } else {
                    snackbarHostState.showSnackbar("⚠️ ክፍያው በካሼር አልተረጋገጠም! መጀመሪያ ካሼሩ ማረጋገጥ አለበት።")
                  }
                }
              },
              onBack = {
                viewModel.setWaiterTab(WaiterNavTab.ORDER)
              }
            )
          }
          WaiterNavTab.SERVEWARE -> {
            WaiterServewareView(
              viewModel = viewModel,
              currentWaiter = activeWaiter,
              onBack = {
                viewModel.setWaiterTab(WaiterNavTab.ORDER)
              }
            )
          }
          WaiterNavTab.RECONCILIATION -> {
            // End-of-Day Shift Reconciliation Screen
            WaiterReconciliationView(
              viewModel = viewModel,
              currentWaiter = activeWaiter,
              onBack = {
                viewModel.setWaiterTab(WaiterNavTab.ORDER)
              },
              onProcessPayment = { order ->
                activePaymentOrder = order
              }
            )
          }
        }
      }

    if (activePaymentOrder != null) {
      val targetOrder = activePaymentOrder!!
      PaymentProcessingDialog(
        order = targetOrder,
        onDismiss = { activePaymentOrder = null },
        onPaymentConfirmed = { method, amountTendered, changeGiven, ref ->
          if (targetOrder.cashierVerified) {
            viewModel.processPayment(targetOrder.id, method, amountTendered, changeGiven, ref)
            viewModel.markOrderPaidAndClearTable(targetOrder.id, selectedWaiter?.name ?: "አስተናጋጅ")
            scope.launch {
              snackbarHostState.showSnackbar("ትዕዛዝ #${targetOrder.orderNumber} ክፍያ ተፈጽሟል! ጠረጴዛ ${targetOrder.tableNumber} ጸድቷል!")
            }
          } else {
            viewModel.submitPaymentDetails(targetOrder.id, method, amountTendered, changeGiven, ref)
            scope.launch {
              snackbarHostState.showSnackbar("የክፍያ መረጃ ለካሼር ተልኳል! ካሼሩ ሲያረጋግጠው ጠረጴዛው እንዲጸዳ ይፈቀዳል።")
            }
          }
        }
      )
    }

    orderErrorMessage?.let { errMsg ->
      AlertDialog(
        onDismissRequest = { viewModel.clearOrderErrorMessage() },
        containerColor = GahwaDialogBg,
        shape = RoundedCornerShape(20.dp),
        icon = {
          Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = "Stock Error",
            tint = Color(0xFFEF4444),
            modifier = Modifier.size(36.dp)
          )
        },
        title = {
          Text(
            text = "ክምችት አልበቃም (Order Blocked)",
            color = GahwaTextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp
          )
        },
        text = {
          Text(
            text = errMsg,
            color = GahwaTextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp
          )
        },
        confirmButton = {
          Button(
            onClick = { viewModel.clearOrderErrorMessage() },
            colors = ButtonDefaults.buttonColors(containerColor = HbCaramel)
          ) {
            Text("እሺ (ተረድቻለሁ)", color = HbFrothWhite, fontWeight = FontWeight.Bold)
          }
        },
        modifier = Modifier.testTag("insufficient_stock_error_dialog")
      )
    }

    SnackbarHost(
      hostState = snackbarHostState,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 90.dp)
    )
  }
}

// -------------------------------------------------------------
// Waiter Order Taking View
// -------------------------------------------------------------
@Composable
private fun WaiterOrderTakingView(
  viewModel: CafeViewModel,
  menuItems: List<MenuItem>,
  cart: Map<String, Int>,
  selectedRoom: String,
  selectedTableNumber: Int,
  selectedWaiter: WaiterProfile,
  onBack: () -> Unit,
  onOrderSubmitted: () -> Unit
) {
  var selectedCategory by remember { mutableStateOf("ሁሉም") }
  val categories = remember(menuItems) {
    listOf("ሁሉም") + menuItems.map { it.category }.distinct()
  }

  val filteredItems = if (selectedCategory == "ሁሉም") {
    menuItems
  } else {
    menuItems.filter { it.category.equals(selectedCategory, ignoreCase = true) }
  }

  val totalCartCount = cart.values.sum()
  val totalCartPrice = cart.entries.sumOf { (itemId, qty) ->
    val item = menuItems.find { it.id == itemId }
    (item?.price ?: 0.0) * qty
  }

  val isTakeaway by viewModel.isTakeaway.collectAsState()
  val itemPackaging by viewModel.itemPackaging.collectAsState()
  val customCartDishes by viewModel.customCartDishes.collectAsState()
  val menuAvailability by viewModel.menuAvailability.collectAsState()
  val totalPackagedCount = if (isTakeaway) itemPackaging.values.sum() else 0
  val takeawayFee = if (isTakeaway) totalPackagedCount * com.example.model.TAKEAWAY_DRINK_FEE_RATE else 0.0
  val finalTotal = totalCartPrice + takeawayFee

  val autoExpectedServeware = remember(cart, menuItems, isTakeaway, itemPackaging) {
    val menuMap = menuItems.associateBy { it.id }
    val previewItems = cart.entries.mapNotNull { (id, qty) ->
      val m = menuMap[id] ?: return@mapNotNull null
      val pkg = if (isTakeaway) (itemPackaging[id] ?: 0).coerceIn(0, qty) else 0
      OrderItem(
        menuItemId = m.id,
        name = m.name,
        quantity = qty,
        unitPrice = m.price,
        isPackaged = pkg > 0,
        packagedQuantity = pkg
      )
    }
    com.example.model.calculateExpectedServeware(previewItems, menuItems, isTakeaway)
  }
  val effectiveDishesCount = if (!isTakeaway) (customCartDishes ?: autoExpectedServeware.dishes) else 0

  val orderSubmissionScope = rememberCoroutineScope()
  var isSubmittingOrder by remember { mutableStateOf(false) }
  var itemPromptPackaging by remember { mutableStateOf<MenuItem?>(null) }

  // Packaging Confirmation Dialog for each menu item when Takeaway (Out) is selected
  itemPromptPackaging?.let { targetItem ->
    AlertDialog(
      onDismissRequest = { itemPromptPackaging = null },
      containerColor = GahwaDialogBg,
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.ShoppingBag,
            contentDescription = null,
            tint = HbCaramel,
            modifier = Modifier.size(24.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "የፓኬጅ ክፍያ",
            fontWeight = FontWeight.Bold,
            color = HbDarkRoast,
            fontSize = 17.sp
          )
        }
      },
      text = {
        Column {
          Text(
            text = targetItem.name,
            color = HbDarkRoast,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "ለዚህ ምግብ/መጠጥ ፓኬጅ ይፈልጋሉ? ተጨማሪ 10 ብር ክፍያ ይታከላል።",
            color = GahwaTextSecondary,
            fontSize = 13.5.sp
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "ያለ ፓኬጅ ከተመረጠ ምንም ተጨማሪ ክፍያ አይታከልም (0 ብር)።",
            color = Color(0xFF64748B),
            fontSize = 12.sp
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.addItemToCart(targetItem.id, withPackaging = true)
            itemPromptPackaging = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite)
        ) {
          Text("ፓኬጅ ያስፈልጋል (+10 ብር)", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = {
            viewModel.addItemToCart(targetItem.id, withPackaging = false)
            itemPromptPackaging = null
          },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = HbDarkRoast),
          border = BorderStroke(1.dp, Color(0xFFDEC3A6))
        ) {
          Text("ያለ ፓኬጅ (0 ብር)")
        }
      },
      shape = RoundedCornerShape(20.dp)
    )
  }

  AdaptiveContainer(modifier = Modifier.fillMaxSize()) { spec ->
    val isTwoPanePos = spec.isExpandedWidth
    val isTabletGrid = spec.isTabletOrWide

    val diningHeaderAndFilters: @Composable () -> Unit = {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Header for Waiter & Dining Mode with Return Arrow
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(HbWarmCream)
              .border(1.dp, Color(0xFFDEC3A6), CircleShape)
              .clickable { onBack() }
              .testTag("order_taking_back_button"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Clock out / Back",
              tint = HbDarkRoast,
              modifier = Modifier.size(20.dp)
            )
          }

          Spacer(modifier = Modifier.width(12.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (isTakeaway) "Out (ይዞ የሚወጣ)" else "In (እዚህ የሚበላ)",
              color = HbDarkRoast,
              fontSize = 19.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "አስተናጋጅ: ${selectedWaiter.name}",
              color = HbCaramel,
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium
            )
          }

          if (totalCartCount > 0 && !isTwoPanePos) {
            IconButton(
              onClick = { viewModel.clearCart() },
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(0xFFFEF2F2))
                .border(1.dp, Color(0xFFFCA5A5), CircleShape)
            ) {
              Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Clear cart",
                tint = Color(0xFFDC2626)
              )
            }
          }
        }

        // Prominent Dining Mode Selector: In vs Out
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(HbWarmCream)
            .border(1.5.dp, Color(0xFFDEC3A6), RoundedCornerShape(16.dp))
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(12.dp))
              .background(if (!isTakeaway) Color(0xFF15803D) else Color.Transparent)
              .clickable { viewModel.setTakeaway(false) }
              .padding(vertical = 12.dp)
              .testTag("mode_in_button"),
            contentAlignment = Alignment.Center
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Restaurant,
                contentDescription = "In (እዚህ የሚበላ)",
                tint = if (!isTakeaway) Color.White else HbDarkRoast,
                modifier = Modifier.size(18.dp)
              )
              Column {
                Text(
                  text = "In (እዚህ)",
                  color = if (!isTakeaway) Color.White else HbDarkRoast,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "እዚህ የሚበላ",
                  color = if (!isTakeaway) Color.White.copy(alpha = 0.9f) else GahwaTextMuted,
                  fontSize = 11.sp
                )
              }
            }
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(12.dp))
              .background(if (isTakeaway) HbCaramel else Color.Transparent)
              .clickable { viewModel.setTakeaway(true) }
              .padding(vertical = 12.dp)
              .testTag("mode_out_button"),
            contentAlignment = Alignment.Center
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.ShoppingBag,
                contentDescription = "Out (ይዞ የሚወጣ)",
                tint = if (isTakeaway) Color.White else HbDarkRoast,
                modifier = Modifier.size(18.dp)
              )
              Column {
                Text(
                  text = "Out (ውጭ)",
                  color = if (isTakeaway) Color.White else HbDarkRoast,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = if (totalPackagedCount > 0) "ፓኬጅ: $totalPackagedCount (+${takeawayFee.toInt()} ብር)" else "ያለ ፓኬጅ ክፍያ (0 ብር)",
                  color = if (isTakeaway) Color.White.copy(alpha = 0.9f) else GahwaTextMuted,
                  fontSize = 11.sp
                )
              }
            }
          }
        }

        AnimatedVisibility(visible = isTakeaway) {
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (totalPackagedCount > 0) Color(0xFFFFF7ED) else HbWarmCream
            ),
            border = BorderStroke(
              1.5.dp,
              if (totalPackagedCount > 0) HbCaramel else Color(0xFFDEC3A6)
            ),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 4.dp)
              .testTag("packaging_info_card")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(if (totalPackagedCount > 0) HbCaramel else Color(0xFFE2E8F0)),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.ShoppingBag,
                  contentDescription = null,
                  tint = if (totalPackagedCount > 0) Color.White else Color(0xFF64748B),
                  modifier = Modifier.size(18.dp)
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (totalPackagedCount > 0) {
                    "የፓኬጅ ክፍያ: $totalPackagedCount ዕቃዎች (+${takeawayFee.toInt()} ብር)"
                  } else {
                    "የፓኬጅ ክፍያ: 0 ብር (ያለ ፓኬጅ)"
                  },
                  color = HbDarkRoast,
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "ለእያንዳንዱ ምግብ ወይም መጠጥ ፓኬጅ ሲመረጥ ብቻ 10 ብር ይታከላል (ያለ ፓኬጅ 0 ብር)።",
                  color = if (totalPackagedCount > 0) Color(0xFFC2410C) else Color(0xFF64748B),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Medium
                )
              }
            }
          }
        }

        // Category Tabs
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          categories.forEach { cat ->
            val isSelected = (selectedCategory == cat)
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(if (isSelected) HbCaramel else HbWarmCream)
                .border(1.dp, if (isSelected) HbCaramel else Color(0xFFDEC3A6), RoundedCornerShape(20.dp))
                .clickable { selectedCategory = cat }
                .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
              Text(
                text = cat,
                color = if (isSelected) HbFrothWhite else HbDarkRoast,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
              )
            }
          }
        }
      }
    }

    if (isTwoPanePos) {
      // Tablet Expanded Two-Pane POS Layout: Menu Grid (left) + Persistent Order Ticket (right)
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
        ) {
          diningHeaderAndFilters()
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 260.dp),
            modifier = Modifier
              .weight(1f)
              .padding(horizontal = 16.dp, vertical = 8.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            items(filteredItems, key = { it.id }) { item ->
              val qty = cart[item.id] ?: 0
              val pkgQty = itemPackaging[item.id] ?: 0
              val availability = menuAvailability[item.id]
              OrderItemCard(
                item = item,
                quantity = qty,
                availability = availability,
                isTakeaway = isTakeaway,
                packagedQuantity = pkgQty,
                onAdd = {
                  if (isTakeaway) {
                    itemPromptPackaging = item
                  } else {
                    viewModel.addItemToCart(item.id)
                  }
                },
                onRemove = { viewModel.removeItemFromCart(item.id) },
                onDeleteFromCart = { viewModel.deleteItemCompletelyFromCart(item.id) },
                onTogglePackaging = { viewModel.toggleItemPackaging(item.id) }
              )
            }
          }
        }

        // Right-Hand Persistent Order Ticket Sidebar
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = HbDarkRoast,
          border = BorderStroke(1.dp, Color(0xFF431D0C)),
          shadowElevation = 8.dp,
          modifier = Modifier
            .width(340.dp)
            .fillMaxHeight()
            .padding(vertical = 12.dp)
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(16.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  text = "የትዕዛዝ ዝርዝር (Order Ticket)",
                  color = HbFrothWhite,
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = if (isTakeaway) "Out (ይዞ የሚወጣ)" else "In (እዚህ የሚበላ)",
                  color = HbWarmCream,
                  fontSize = 12.sp
                )
              }
              if (totalCartCount > 0) {
                IconButton(
                  onClick = { viewModel.clearCart() },
                  modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFEF2F2))
                ) {
                  Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Clear cart",
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (totalCartCount == 0) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .background(HbWarmCream.copy(alpha = 0.08f))
                  .padding(16.dp),
                contentAlignment = Alignment.Center
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Icon(
                    imageVector = Icons.Default.Restaurant,
                    contentDescription = null,
                    tint = HbWarmCream.copy(alpha = 0.7f),
                    modifier = Modifier.size(36.dp)
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = "ከግራ በኩል ምግብ ወይም መጠጥ ይምረጡ\nSelect items from the menu to build an order",
                    color = HbWarmCream.copy(alpha = 0.85f),
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center
                  )
                }
              }
            } else {
              LazyColumn(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                val cartEntries = cart.entries.filter { it.value > 0 }.toList()
                items(cartEntries, key = { it.key }) { (itemId, qty) ->
                  val item = menuItems.find { it.id == itemId }
                  if (item != null) {
                    val pkgQty = itemPackaging[item.id] ?: 0
                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      color = HbWarmCream,
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      Row(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = item.name,
                            color = HbDarkRoast,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                          )
                          Text(
                            text = "${qty}x ${item.price.toInt()} = ${(qty * item.price).toInt()} ብር" +
                              if (isTakeaway && pkgQty > 0) " (+${pkgQty * 10} ፓኬጅ)" else "",
                            color = Color(0xFF7A3E1B),
                            fontSize = 11.5.sp
                          )
                        }
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                          Box(
                            modifier = Modifier
                              .size(30.dp)
                              .clip(CircleShape)
                              .background(HbCaramel)
                              .clickable { viewModel.removeItemFromCart(item.id) },
                            contentAlignment = Alignment.Center
                          ) {
                            Icon(
                              imageVector = Icons.Default.Remove,
                              contentDescription = "Minus",
                              tint = HbFrothWhite,
                              modifier = Modifier.size(14.dp)
                            )
                          }
                          Text(
                            text = "$qty",
                            color = HbDarkRoast,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 3.dp)
                          )
                          val ticketCanAdd = menuAvailability[item.id]?.let { it.isAvailable && it.maxAddableQty > 0 } ?: true
                          Box(
                            modifier = Modifier
                              .size(30.dp)
                              .clip(CircleShape)
                              .background(if (ticketCanAdd) HbCaramel else Color(0xFFDEC3A6))
                              .clickable(enabled = ticketCanAdd) {
                                if (isTakeaway) itemPromptPackaging = item
                                else viewModel.addItemToCart(item.id)
                              },
                            contentAlignment = Alignment.Center
                          ) {
                            Icon(
                              imageVector = Icons.Default.Add,
                              contentDescription = "Plus",
                              tint = HbFrothWhite,
                              modifier = Modifier.size(14.dp)
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF431D0C))
                .padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "$totalCartCount ዕቃዎች • ጠቅላላ",
                  color = HbWarmCream,
                  fontSize = 13.sp
                )
                Text(
                  text = "${finalTotal.toInt()} ብር",
                  color = HbFrothWhite,
                  fontSize = 22.sp,
                  fontWeight = FontWeight.ExtraBold
                )
              }
              if (isTakeaway && totalPackagedCount > 0 && takeawayFee > 0) {
                Text(
                  text = "(${totalCartPrice.toInt()} + ${takeawayFee.toInt()} ፓኬጅ)",
                  color = HbWarmCream.copy(alpha = 0.85f),
                  fontSize = 11.5.sp
                )
              }
              if (!isTakeaway && (autoExpectedServeware.dishes > 0 || customCartDishes != null)) {
                CartSharedDishSelector(
                  autoDishes = autoExpectedServeware.dishes,
                  effectiveDishes = effectiveDishesCount,
                  isCustomized = customCartDishes != null && customCartDishes != autoExpectedServeware.dishes,
                  onDishesChange = { next -> viewModel.setCustomCartDishes(next) },
                  onResetAuto = { viewModel.setCustomCartDishes(null) }
                )
              }
              Button(
                onClick = {
                  if (!isSubmittingOrder) {
                    isSubmittingOrder = true
                    orderSubmissionScope.launch {
                      val res = viewModel.submitCurrentOrderWithResult()
                      isSubmittingOrder = false
                      if (res is OrderPlacementResult.Success) {
                        onOrderSubmitted()
                      }
                    }
                  }
                },
                enabled = totalCartCount > 0 && !isSubmittingOrder,
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (isTakeaway) HbCaramel else Color(0xFF15803D),
                  contentColor = HbFrothWhite
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(52.dp)
                  .testTag("send_order_to_kitchen_button")
              ) {
                Text(
                  text = if (isTakeaway) {
                    if (totalPackagedCount > 0) "Out (+ፓኬጅ) ላክ" else "Out ትዕዛዝ ላክ"
                  } else "In ትዕዛዝ ላክ",
                  fontWeight = FontWeight.Bold,
                  fontSize = 15.sp
                )
              }
            }
          }
        }
      }
    } else {
      Column(modifier = Modifier.fillMaxSize()) {
        diningHeaderAndFilters()

        if (isTabletGrid) {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 260.dp),
            modifier = Modifier
              .weight(1f)
              .padding(horizontal = 16.dp, vertical = 8.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            items(filteredItems, key = { it.id }) { item ->
              val qty = cart[item.id] ?: 0
              val pkgQty = itemPackaging[item.id] ?: 0
              val availability = menuAvailability[item.id]
              OrderItemCard(
                item = item,
                quantity = qty,
                availability = availability,
                isTakeaway = isTakeaway,
                packagedQuantity = pkgQty,
                onAdd = {
                  if (isTakeaway) {
                    itemPromptPackaging = item
                  } else {
                    viewModel.addItemToCart(item.id)
                  }
                },
                onRemove = { viewModel.removeItemFromCart(item.id) },
                onDeleteFromCart = { viewModel.deleteItemCompletelyFromCart(item.id) },
                onTogglePackaging = { viewModel.toggleItemPackaging(item.id) }
              )
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .weight(1f)
              .padding(horizontal = 16.dp, vertical = 8.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            items(filteredItems) { item ->
              val qty = cart[item.id] ?: 0
              val pkgQty = itemPackaging[item.id] ?: 0
              val availability = menuAvailability[item.id]
              OrderItemCard(
                item = item,
                quantity = qty,
                availability = availability,
                isTakeaway = isTakeaway,
                packagedQuantity = pkgQty,
                onAdd = {
                  if (isTakeaway) {
                    itemPromptPackaging = item
                  } else {
                    viewModel.addItemToCart(item.id)
                  }
                },
                onRemove = { viewModel.removeItemFromCart(item.id) },
                onDeleteFromCart = { viewModel.deleteItemCompletelyFromCart(item.id) },
                onTogglePackaging = { viewModel.toggleItemPackaging(item.id) }
              )
            }
          }
        }

        // Bottom Cart Bar in rich dark roast (#5E2A12)
        if (totalCartCount > 0) {
          Surface(
            color = HbDarkRoast,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, Color(0xFF431D0C)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              if (!isTakeaway && (autoExpectedServeware.dishes > 0 || customCartDishes != null)) {
                CartSharedDishSelector(
                  autoDishes = autoExpectedServeware.dishes,
                  effectiveDishes = effectiveDishesCount,
                  isCustomized = customCartDishes != null && customCartDishes != autoExpectedServeware.dishes,
                  onDishesChange = { next -> viewModel.setCustomCartDishes(next) },
                  onResetAuto = { viewModel.setCustomCartDishes(null) }
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column {
                  Text(
                    text = if (isTakeaway) {
                      if (totalPackagedCount > 0 && takeawayFee > 0) {
                        "$totalCartCount ዕቃዎች • Out (+${takeawayFee.toInt()} ብር ፓኬጅ)"
                      } else {
                        "$totalCartCount ዕቃዎች • Out (ያለ ፓኬጅ ክፍያ)"
                      }
                    } else {
                      "$totalCartCount ዕቃዎች • In (እዚህ የሚበላ)"
                    },
                    color = HbWarmCream,
                    fontSize = 12.sp
                  )
                  Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                      text = "${finalTotal.toInt()} ብር",
                      color = HbFrothWhite,
                      fontSize = 20.sp,
                      fontWeight = FontWeight.Bold
                    )
                    if (isTakeaway && totalPackagedCount > 0 && takeawayFee > 0) {
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = "(${totalCartPrice.toInt()} + ${takeawayFee.toInt()} ፓኬጅ)",
                        color = HbWarmCream.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 2.dp)
                      )
                    }
                  }
                }

                Button(
                  onClick = {
                    if (!isSubmittingOrder) {
                      isSubmittingOrder = true
                      orderSubmissionScope.launch {
                        val res = viewModel.submitCurrentOrderWithResult()
                        isSubmittingOrder = false
                        if (res is OrderPlacementResult.Success) {
                          onOrderSubmitted()
                        }
                      }
                    }
                  },
                  enabled = !isSubmittingOrder,
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (isTakeaway) HbCaramel else Color(0xFF15803D),
                    contentColor = HbFrothWhite
                  ),
                  shape = RoundedCornerShape(24.dp),
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("send_order_to_kitchen_button")
                ) {
                  Text(
                    text = if (isTakeaway) {
                      if (totalPackagedCount > 0) "Out (+ፓኬጅ) ላክ" else "Out ትዕዛዝ ላክ"
                    } else "In ትዕዛዝ ላክ",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CartSharedDishSelector(
  autoDishes: Int,
  effectiveDishes: Int,
  isCustomized: Boolean,
  onDishesChange: (Int) -> Unit,
  onResetAuto: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(Color.White.copy(alpha = 0.08f))
      .border(1.dp, HbWarmCream.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
      .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "ሳህን (Dishes): $effectiveDishes",
        color = HbFrothWhite,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = when {
          isCustomized -> "የተስተካከለ (ራስ-ሰር: $autoDishes)"
          autoDishes > 1 -> "በ1 ወይም 2 ሳህን በጋራ ከሆነ ያስተካክሉ"
          else -> "የሚወጣ ሳህን ብዛት"
        },
        color = HbWarmCream.copy(alpha = 0.8f),
        fontSize = 10.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      if (autoDishes > 1) {
        val showOneDishChip = effectiveDishes != 1
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (showOneDishChip) HbCaramel.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.16f))
            .clickable {
              if (showOneDishChip) onDishesChange(1) else onResetAuto()
            }
            .minimumInteractiveComponentSize()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("cart_shared_one_dish_button"),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = if (showOneDishChip) "1 ሳህን" else "ራስ-ሰር ($autoDishes)",
            color = HbFrothWhite,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      IconButton(
        onClick = { onDishesChange((effectiveDishes - 1).coerceAtLeast(0)) },
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .size(34.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.14f))
          .testTag("cart_dishes_minus_button")
      ) {
        Icon(
          imageVector = Icons.Default.Remove,
          contentDescription = "Decrease dishes",
          tint = HbFrothWhite,
          modifier = Modifier.size(16.dp)
        )
      }

      Text(
        text = "$effectiveDishes",
        color = HbFrothWhite,
        fontSize = 14.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.width(20.dp),
        textAlign = TextAlign.Center
      )

      IconButton(
        onClick = { onDishesChange(effectiveDishes + 1) },
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .size(34.dp)
          .clip(CircleShape)
          .background(HbCaramel)
          .testTag("cart_dishes_plus_button")
      ) {
        Icon(
          imageVector = Icons.Default.Add,
          contentDescription = "Increase dishes",
          tint = HbFrothWhite,
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}

@Composable
private fun OrderItemCard(
  item: MenuItem,
  quantity: Int,
  availability: MenuItemStockAvailability? = null,
  isTakeaway: Boolean = false,
  packagedQuantity: Int = 0,
  onAdd: () -> Unit,
  onRemove: () -> Unit,
  onDeleteFromCart: () -> Unit = {},
  onTogglePackaging: () -> Unit = {}
) {
  val dismissState = rememberSwipeToDismissBoxState(
    confirmValueChange = { dismissValue ->
      if (quantity > 0 && dismissValue == SwipeToDismissBoxValue.EndToStart) {
        onDeleteFromCart()
        true
      } else {
        false
      }
    }
  )

  val canSwipe = quantity > 0
  val isRecipeOrStockBlocked = availability != null && (!availability.isAvailable || availability.maxAddableQty <= 0)
  val canAddMore = if (availability != null) {
    availability.isAvailable && availability.maxAddableQty > 0
  } else {
    val isItemOutOfStock = !item.isAvailable || (item.trackStock && item.isOutOfStock)
    !isItemOutOfStock && (!item.trackStock || quantity < item.stockQuantity)
  }

  SwipeToDismissBox(
    state = dismissState,
    enableDismissFromStartToEnd = false,
    enableDismissFromEndToStart = canSwipe,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp)),
    backgroundContent = {
      val direction = dismissState.dismissDirection
      if (direction == SwipeToDismissBoxValue.EndToStart && canSwipe) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFDC2626))
            .padding(end = 20.dp),
          contentAlignment = Alignment.CenterEnd
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "ከቅርጫት አስወግድ",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Remove from cart",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 10.sp
              )
            }
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Remove item from cart",
              tint = Color.White,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }
    }
  ) {
    Card(
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = HbWarmCream),
      border = BorderStroke(1.dp, if (quantity > 0) HbCaramel else Color(0xFFDEC3A6)),
      modifier = Modifier.fillMaxWidth()
    ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      // Thumbnail
      Box(
        modifier = Modifier
          .size(52.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(HbCaramel),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Restaurant,
          contentDescription = null,
          tint = HbFrothWhite,
          modifier = Modifier.size(24.dp)
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = item.name,
          color = HbDarkRoast,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "${item.price.toInt()} ብር • ${item.category}",
          color = Color(0xFF7A3E1B),
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium
        )
        if (isRecipeOrStockBlocked) {
          Text(
            text = availability?.blockingReason ?: "ክምችት ወይም ግብዓት አልቋል (Out of stock)",
            color = Color(0xFFDC2626),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        } else if (item.trackStock) {
          if (item.isOutOfStock || !item.isAvailable) {
            Text(
              text = "ክምችት አልቋል (Out of stock)",
              color = Color(0xFFDC2626),
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
          } else if (item.isLowStock) {
            Text(
              text = "ዝቅተኛ ክምችት (Low stock)",
              color = Color(0xFFD97706),
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium
            )
          }
        }
        if (isTakeaway && quantity > 0) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .padding(top = 4.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(if (packagedQuantity > 0) HbCaramel.copy(alpha = 0.15f) else Color(0xFFF3F4F6))
              .clickable { onTogglePackaging() }
              .padding(horizontal = 8.dp, vertical = 3.dp)
          ) {
            Text(
              text = if (packagedQuantity > 0) "ፓኬጅ ($packagedQuantity): +${packagedQuantity * 10} ብር" else "ያለ ፓኬጅ (0 ብር)",
              color = if (packagedQuantity > 0) HbCaramel else Color.Gray,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        }
      }

      // Quantity controls
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        if (quantity > 0) {
          Box(
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(HbCaramel)
              .clickable { onRemove() },
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Remove,
              contentDescription = "Minus",
              tint = HbFrothWhite,
              modifier = Modifier.size(16.dp)
            )
          }

          Text(
            text = "$quantity",
            color = HbDarkRoast,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
          )
        }

        Box(
          modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(if (canAddMore) HbCaramel else Color(0xFFDEC3A6))
            .clickable(enabled = canAddMore) { onAdd() }
            .testTag("add_item_${item.id}"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Plus",
            tint = HbFrothWhite,
            modifier = Modifier.size(18.dp)
          )
        }
      }
    }
  }
  }
}

// -------------------------------------------------------------
// Helper: Filter orders taken by current waiter
// -------------------------------------------------------------
private fun doesOrderBelongToWaiter(order: CafeOrder, waiter: WaiterProfile): Boolean {
  val cleanOrder = order.waiterName.trim()
  val cleanWaiter = waiter.name.trim()
  if (cleanOrder.equals(cleanWaiter, ignoreCase = true)) return true
  val shortWaiter = cleanWaiter.takeWhile { it != '(' }.trim()
  val shortOrder = cleanOrder.takeWhile { it != '(' }.trim()
  if (shortWaiter.isNotEmpty() && shortOrder.isNotEmpty() && shortWaiter.equals(shortOrder, ignoreCase = true)) return true
  if (shortWaiter.isNotEmpty() && cleanOrder.contains(shortWaiter, ignoreCase = true)) return true
  if (shortOrder.isNotEmpty() && cleanWaiter.contains(shortOrder, ignoreCase = true)) return true
  return false
}

// -------------------------------------------------------------
// Waiter Queue View
// -------------------------------------------------------------
@Composable
private fun WaiterOrdersQueueView(
  orders: List<CafeOrder>,
  servewareRecords: List<ServewareControlRecord> = emptyList(),
  currentWaiter: WaiterProfile,
  onProcessPayment: (CafeOrder) -> Unit,
  onMarkPaidAndClearTable: (CafeOrder) -> Unit,
  onBack: () -> Unit
) {
  var filterTab by remember { mutableStateOf("ሁሉም") }
  val filteredOrders = remember(orders, filterTab) {
    when (filterTab) {
      "በሂደት ላይ" -> orders.filter { it.paymentStatus != PaymentStatus.PAID || (it.status != OrderStatus.SERVED && it.status != OrderStatus.ARCHIVED) }
      "የተጠናቀቁ" -> orders.filter { it.status == OrderStatus.ARCHIVED || (it.paymentStatus == PaymentStatus.PAID && it.status == OrderStatus.SERVED) }
      else -> orders
    }
  }

  AdaptiveContainer(modifier = Modifier.fillMaxSize()) { spec ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = if (spec.isTabletOrWide) 28.dp else 20.dp, vertical = 14.dp)
    ) {
      // Top Bar with Return Arrow & Waiter Identity
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(HbWarmCream)
            .border(1.dp, Color(0xFFDEC3A6), CircleShape)
            .clickable { onBack() }
            .testTag("waiter_queue_back_button"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back to Tables",
            tint = HbDarkRoast,
            modifier = Modifier.size(20.dp)
          )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column {
          Text(
            text = "የእኔ ትዕዛዞች ታሪክ & ወረፋ",
            color = HbDarkRoast,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "አስተናጋጅ: ${currentWaiter.name} (${orders.size} ትዕዛዞች)",
            color = HbCaramel,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }

      // Filter Chips Row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        val pendingCount = orders.count { it.paymentStatus != PaymentStatus.PAID || (it.status != OrderStatus.SERVED && it.status != OrderStatus.ARCHIVED) }
        val completedCount = orders.count { it.status == OrderStatus.ARCHIVED || (it.paymentStatus == PaymentStatus.PAID && it.status == OrderStatus.SERVED) }

        listOf(
          "ሁሉም" to "ሁሉም (${orders.size})",
          "በሂደት ላይ" to "በሂደት ላይ ($pendingCount)",
          "የተጠናቀቁ" to "የተጠናቀቁ ($completedCount)"
        ).forEach { (key, label) ->
          val isSelected = filterTab == key
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(if (isSelected) HbCaramel else HbWarmCream)
              .border(1.dp, if (isSelected) HbDarkRoast else Color(0xFFDEC3A6), RoundedCornerShape(12.dp))
              .clickable { filterTab = key }
              .padding(horizontal = 12.dp, vertical = 8.dp)
              .testTag("waiter_history_filter_$key")
          ) {
            Text(
              text = label,
              color = if (isSelected) HbFrothWhite else HbDarkRoast,
              fontSize = 12.sp,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
          }
        }
      }

      if (filteredOrders.isEmpty()) {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = HbWarmCream),
          border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(top = 16.dp)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Box(
              modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(Color(0xFFF3E7D8)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Restaurant,
                contentDescription = null,
                tint = HbCaramel,
                modifier = Modifier.size(30.dp)
              )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = if (orders.isEmpty()) "እስካሁን በ${currentWaiter.name} የተመዘገበ ትዕዛዝ የለም" else "በተመረጠው ማጣሪያ ምንም ትዕዛዝ አልተገኘም",
              color = HbDarkRoast,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "አዳዲስ ትዕዛዞችን ለመመዝገብ ከታች 'አዲስ ትዕዛዝ' የሚለውን ይምረጡ።",
              color = HbCaramel,
              fontSize = 12.5.sp,
              textAlign = TextAlign.Center
            )
          }
        }
      } else {
        LazyVerticalGrid(
          columns = if (spec.isTabletOrWide) GridCells.Adaptive(minSize = 340.dp) else GridCells.Fixed(1),
          contentPadding = PaddingValues(bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          item(span = { GridItemSpan(maxLineSpan) }) {
            Card(
              shape = RoundedCornerShape(12.dp),
              colors = CardDefaults.cardColors(containerColor = GahwaAmberBg),
              border = BorderStroke(1.dp, GahwaAmberBorder),
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp)
                .testTag("waiter_cashier_only_delete_notice")
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Lock,
                  contentDescription = null,
                  tint = GahwaAmberText,
                  modifier = Modifier.size(16.dp)
                )
                Text(
                  text = "ትዕዛዝ መሰረዝ የሚችለው ካሼር ብቻ ነው (Only Cashier can delete orders)",
                  color = GahwaAmberText,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }
          }

          items(filteredOrders, key = { it.id }) { order ->
            val isPaid = (order.paymentStatus == PaymentStatus.PAID)
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = HbWarmCream),
              border = BorderStroke(1.dp, if (isPaid) Color(0xFF86EFAC) else Color(0xFFDEC3A6)),
              modifier = Modifier.fillMaxWidth()
            ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                val modeLabel = if (order.isTakeaway) "🛍️ Out (ይዞ የሚወጣ)" else "🍴 In (እዚህ የሚበላ)"
                Text(
                  text = "ትዕዛዝ #${order.orderNumber} • $modeLabel",
                  color = HbDarkRoast,
                  fontWeight = FontWeight.Bold,
                  fontSize = 16.sp
                )
              }

              // Kitchen Status badge with 200ms crossfade
              OrderStatusBadge(status = order.status)
            }

            Spacer(modifier = Modifier.height(8.dp))

            order.items.forEach { item ->
              Text(
                text = "• ${item.quantity}x ${item.name} (${(item.quantity * item.unitPrice).toInt()} ብር)",
                color = Color(0xFF5E2A12),
                fontSize = 13.sp
              )
            }

            if (order.isTakeaway && order.takeawayFee > 0) {
              Text(
                text = "• የፓኬጅ ክፍያ (Takeaway fee) (+${order.takeawayFee.toInt()} ብር)",
                color = HbCaramel,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
              )
            }

            val orderServeware = servewareRecords.find { it.orderId == order.id }
            if (orderServeware != null) {
              Spacer(modifier = Modifier.height(6.dp))
              val swBg = when (orderServeware.status) {
                ServewareStatus.ISSUED -> GahwaAmberBg
                ServewareStatus.WAITER_COLLECTED -> Color(0xFFE0F2FE)
                ServewareStatus.CASHIER_VERIFIED -> if (orderServeware.hasDiscrepancy) GahwaRedBg else GahwaGreenBg
              }
              val swColor = when (orderServeware.status) {
                ServewareStatus.ISSUED -> GahwaAmberText
                ServewareStatus.WAITER_COLLECTED -> Color(0xFF0369A1)
                ServewareStatus.CASHIER_VERIFIED -> if (orderServeware.hasDiscrepancy) GahwaRedText else GahwaGreenText
              }
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(swBg)
                  .padding(horizontal = 8.dp, vertical = 4.dp)
              ) {
                Text(
                  text = "🍽️ ዕቃዎች: ${orderServeware.expected.formatSummaryAm()} • ${orderServeware.status.labelAm}",
                  color = swColor,
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "አስተናጋጅ: ${order.waiterName}",
                color = Color(0xFF7A3E1B),
                fontSize = 12.sp
              )

              // Payment Status Pill
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    if (isPaid) Color(0xFFDCFCE7)
                    else if (order.cashierVerified) Color(0xFFE0F2FE)
                    else Color(0xFFFEF3C7)
                  )
                  .border(
                    1.dp,
                    if (isPaid) Color(0xFF86EFAC)
                    else if (order.cashierVerified) Color(0xFF7DD3FC)
                    else Color(0xFFFDE68A),
                    RoundedCornerShape(12.dp)
                  )
                  .padding(horizontal = 8.dp, vertical = 3.dp)
              ) {
                Text(
                  text = when {
                    isPaid -> "✓ ${order.paymentMethod?.amharic ?: "ተከፍሏል"}"
                    order.cashierVerified -> "✓ በካሼር ተረጋግጧል"
                    else -> "⏳ የካሼር ማረጋገጫ ይጠበቃል"
                  },
                  color = when {
                    isPaid -> Color(0xFF15803D)
                    order.cashierVerified -> Color(0xFF0369A1)
                    else -> Color(0xFFB45309)
                  },
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold
                )
              }

              Text(
                text = "ጠቅላላ: ${order.total.toInt()} ብር",
                color = HbDarkRoast,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
              )
            }

            // Payment Action or Settlement Note
            if (!isPaid) {
              Spacer(modifier = Modifier.height(10.dp))
              if (order.cashierVerified) {
                // Cashier has verified: waiter can mark paid and clear the table!
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Text(
                    text = "✓ አረጋጋጭ ካሼር: ${order.cashierVerifiedBy ?: "ዋና ካሼር"} (${order.cashierVerificationMethod?.amharic ?: "ተረጋግጧል"}${order.bankTransferRef?.let { " • $it" } ?: ""})",
                    color = Color(0xFF15803D),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                  )
                  Button(
                    onClick = { onMarkPaidAndClearTable(order) },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(46.dp)
                      .testTag("pay_order_${order.id}"),
                    colors = ButtonDefaults.buttonColors(
                      containerColor = Color(0xFF15803D),
                      contentColor = HbFrothWhite
                    ),
                    shape = RoundedCornerShape(22.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Default.CheckCircle,
                      contentDescription = "Confirm Paid and Clear Table",
                      modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "✓ ክፍያ አረጋግጥ (${order.total.toInt()} ብር)",
                      fontSize = 13.5.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              } else {
                // Not yet verified by cashier: waiter submits payment info to cashier
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Text(
                    text = "⚠️ ጥሬ ገንዘብ ወይም የባንክ ዝውውሩ በካሼር እስኪረጋገጥ ድረስ መጠበቅ ያስፈልጋል",
                    color = Color(0xFFB45309),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                  )
                  Button(
                    onClick = { onProcessPayment(order) },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(44.dp)
                      .testTag("pay_order_${order.id}"),
                    colors = ButtonDefaults.buttonColors(
                      containerColor = HbCaramel,
                      contentColor = HbFrothWhite
                    ),
                    shape = RoundedCornerShape(22.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Default.Payments,
                      contentDescription = "Pay",
                      modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "የክፍያ መረጃ ለካሼር ላክ (${order.total.toInt()} ብር)",
                      fontSize = 13.5.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              }
            } else if ((order.changeGiven ?: 0.0) > 0) {
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "የተከፈለው: ${(order.amountTendered ?: 0.0).toInt()} ብር • የተመለሰ መልስ: ${(order.changeGiven ?: 0.0).toInt()} ብር",
                color = Color(0xFF15803D),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
              )
            }
          }
            }
          }
        }
      }
    }
  }
}

// -------------------------------------------------------------
// Docked Bottom Navigation Bar (Phone) / Navigation Rail (Tablet)
// -------------------------------------------------------------
@Composable
private fun ScaffoldWithWaiterNav(
  currentTab: WaiterNavTab,
  onTabSelected: (WaiterNavTab) -> Unit,
  selectedWaiter: WaiterProfile,
  pendingServewareCount: Int = 0,
  onClockOut: () -> Unit,
  snackbarHostState: SnackbarHostState,
  content: @Composable () -> Unit
) {
  val isOrder = (currentTab == WaiterNavTab.ORDER || currentTab == WaiterNavTab.TABLES)
  val isQueue = (currentTab == WaiterNavTab.QUEUE)
  val isServeware = (currentTab == WaiterNavTab.SERVEWARE)
  val isReconcile = (currentTab == WaiterNavTab.RECONCILIATION)

  AdaptiveContainer(
    modifier = Modifier
      .fillMaxSize()
      .background(GahwaCoffeeVignette)
  ) { spec ->
    if (spec.isTabletOrWide) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .background(GahwaCoffeeVignette)
      ) {
        // Left Navigation Rail on Tablets
        Box(
          modifier = Modifier
            .fillMaxHeight()
            .width(104.dp)
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(
            modifier = Modifier
              .fillMaxHeight()
              .fillMaxWidth()
              .clip(RoundedCornerShape(28.dp))
              .background(HbDarkRoast)
              .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(28.dp))
              .padding(vertical = 18.dp, horizontal = 6.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onTabSelected(WaiterNavTab.ORDER) }
                .padding(vertical = 8.dp)
                .testTag("waiter_nav_order")
            ) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(if (isOrder) HbCaramel else Color.Transparent),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.Restaurant,
                  contentDescription = "New Order",
                  tint = if (isOrder) HbFrothWhite else HbWarmCream,
                  modifier = Modifier.size(22.dp)
                )
              }
              Text(
                text = "አዲስ ትዕዛዝ",
                color = if (isOrder) HbFrothWhite else HbWarmCream,
                fontSize = 11.sp,
                fontWeight = if (isOrder) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
              )
            }

            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onTabSelected(WaiterNavTab.QUEUE) }
                .padding(vertical = 8.dp)
                .testTag("waiter_nav_queue")
            ) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(if (isQueue) HbCaramel else Color.Transparent),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.AccessTime,
                  contentDescription = "Queue",
                  tint = if (isQueue) HbFrothWhite else HbWarmCream,
                  modifier = Modifier.size(22.dp)
                )
              }
              Text(
                text = "የትዕዛዝ ወረፋ",
                color = if (isQueue) HbFrothWhite else HbWarmCream,
                fontSize = 11.sp,
                fontWeight = if (isQueue) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
              )
            }

            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onTabSelected(WaiterNavTab.SERVEWARE) }
                .padding(vertical = 8.dp)
                .testTag("waiter_nav_serveware")
            ) {
              Box(contentAlignment = Alignment.TopEnd) {
                Box(
                  modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isServeware) HbCaramel else Color.Transparent),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.CleaningServices,
                    contentDescription = "Serveware",
                    tint = if (isServeware) HbFrothWhite else HbWarmCream,
                    modifier = Modifier.size(22.dp)
                  )
                }
                if (pendingServewareCount > 0) {
                  Box(
                    modifier = Modifier
                      .clip(CircleShape)
                      .background(Color(0xFFDC2626))
                      .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = "$pendingServewareCount",
                      color = Color.White,
                      fontSize = 9.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              }
              Text(
                text = "ዕቃዎች",
                color = if (isServeware) HbFrothWhite else HbWarmCream,
                fontSize = 11.sp,
                fontWeight = if (isServeware) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
              )
            }

            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onTabSelected(WaiterNavTab.RECONCILIATION) }
                .padding(vertical = 8.dp)
                .testTag("waiter_nav_reconciliation")
            ) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(if (isReconcile) HbCaramel else Color.Transparent),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.AssignmentTurnedIn,
                  contentDescription = "Reconciliation",
                  tint = if (isReconcile) HbFrothWhite else HbWarmCream,
                  modifier = Modifier.size(22.dp)
                )
              }
              Text(
                text = "የቀን ማጠቃለያ",
                color = if (isReconcile) HbFrothWhite else HbWarmCream,
                fontSize = 11.sp,
                fontWeight = if (isReconcile) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
              )
            }
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
        ) {
          content()
        }
      }
    } else {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .background(GahwaCoffeeVignette)
      ) {
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
        ) {
          content()
        }

        Surface(
          color = GahwaCoffeeVignette,
          modifier = Modifier.fillMaxWidth()
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 8.dp)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(HbDarkRoast)
                .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(28.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.SpaceEvenly,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                  .clickable { onTabSelected(WaiterNavTab.ORDER) }
                  .padding(vertical = 4.dp, horizontal = 8.dp)
                  .testTag("waiter_nav_order")
              ) {
                Box(
                  modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (isOrder) HbCaramel else Color.Transparent),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.Restaurant,
                    contentDescription = "New Order",
                    tint = if (isOrder) HbFrothWhite else HbWarmCream,
                    modifier = Modifier.size(20.dp)
                  )
                }
                Text(
                  text = "አዲስ ትዕዛዝ",
                  color = if (isOrder) HbFrothWhite else HbWarmCream,
                  fontSize = 10.5.sp,
                  fontWeight = if (isOrder) FontWeight.Bold else FontWeight.Normal,
                  maxLines = 1,
                  modifier = Modifier.padding(top = 2.dp)
                )
              }

              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                  .clickable { onTabSelected(WaiterNavTab.QUEUE) }
                  .padding(vertical = 4.dp, horizontal = 8.dp)
                  .testTag("waiter_nav_queue")
              ) {
                Box(
                  modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (isQueue) HbCaramel else Color.Transparent),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = "Queue",
                    tint = if (isQueue) HbFrothWhite else HbWarmCream,
                    modifier = Modifier.size(20.dp)
                  )
                }
                Text(
                  text = "የትዕዛዝ ወረፋ",
                  color = if (isQueue) HbFrothWhite else HbWarmCream,
                  fontSize = 10.5.sp,
                  fontWeight = if (isQueue) FontWeight.Bold else FontWeight.Normal,
                  maxLines = 1,
                  modifier = Modifier.padding(top = 2.dp)
                )
              }

              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                  .clickable { onTabSelected(WaiterNavTab.SERVEWARE) }
                  .padding(vertical = 4.dp, horizontal = 8.dp)
                  .testTag("waiter_nav_serveware")
              ) {
                Box(contentAlignment = Alignment.TopEnd) {
                  Box(
                    modifier = Modifier
                      .size(38.dp)
                      .clip(CircleShape)
                      .background(if (isServeware) HbCaramel else Color.Transparent),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = Icons.Default.CleaningServices,
                      contentDescription = "Serveware",
                      tint = if (isServeware) HbFrothWhite else HbWarmCream,
                      modifier = Modifier.size(20.dp)
                    )
                  }
                  if (pendingServewareCount > 0) {
                    Box(
                      modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFDC2626))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                      contentAlignment = Alignment.Center
                    ) {
                      Text(
                        text = "$pendingServewareCount",
                        color = Color.White,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                      )
                    }
                  }
                }
                Text(
                  text = "ዕቃዎች",
                  color = if (isServeware) HbFrothWhite else HbWarmCream,
                  fontSize = 10.5.sp,
                  fontWeight = if (isServeware) FontWeight.Bold else FontWeight.Normal,
                  maxLines = 1,
                  modifier = Modifier.padding(top = 2.dp)
                )
              }

              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                  .clickable { onTabSelected(WaiterNavTab.RECONCILIATION) }
                  .padding(vertical = 4.dp, horizontal = 8.dp)
                  .testTag("waiter_nav_reconciliation")
              ) {
                Box(
                  modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (isReconcile) HbCaramel else Color.Transparent),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.AssignmentTurnedIn,
                    contentDescription = "Reconciliation",
                    tint = if (isReconcile) HbFrothWhite else HbWarmCream,
                    modifier = Modifier.size(20.dp)
                  )
                }
                Text(
                  text = "የቀን ማጠቃለያ",
                  color = if (isReconcile) HbFrothWhite else HbWarmCream,
                  fontSize = 10.5.sp,
                  fontWeight = if (isReconcile) FontWeight.Bold else FontWeight.Normal,
                  maxLines = 1,
                  modifier = Modifier.padding(top = 2.dp)
                )
              }
            }
          }
        }
      }
    }
  }
}


