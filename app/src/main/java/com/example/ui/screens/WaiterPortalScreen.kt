package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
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
import com.example.model.CafeTable
import com.example.model.MenuItem
import com.example.model.OrderItem
import com.example.model.OrderPlacementResult
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.ServewareControlRecord
import com.example.model.ServewareStatus
import com.example.ui.theme.OrderStatusBadge
import com.example.model.TableCleanliness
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
  val tables by viewModel.tables.collectAsState()
  val selectedRoom by viewModel.selectedRoom.collectAsState()
  val selectedTableNumber by viewModel.selectedTableNumber.collectAsState()
  val menuItems by viewModel.menuItems.collectAsState()
  val cart by viewModel.cart.collectAsState()
  val orders by viewModel.orders.collectAsState()
  val servewareRecords by viewModel.servewareRecords.collectAsState()
  val orderErrorMessage by viewModel.orderErrorMessage.collectAsState()

  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  var authenticatingWaiter by remember { mutableStateOf<WaiterProfile?>(null) }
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
      pin = "1111",
      phone = ""
    )

  LaunchedEffect(activeWaiter) {
    if (!isClockedIn || selectedWaiter == null) {
      viewModel.clockInWaiter(activeWaiter)
    }
  }

  BackHandler {
    when {
      authenticatingWaiter != null -> {
        authenticatingWaiter = null
      }
      currentTab != WaiterNavTab.ORDER -> {
        viewModel.setWaiterTab(WaiterNavTab.ORDER)
      }
      else -> {
        onNavigateBack()
      }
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
              onDeleteOrder = { order ->
                val deleted = viewModel.deleteOrder(order.id)
                scope.launch {
                  val result = snackbarHostState.showSnackbar(
                    message = "ትዕዛዝ #${order.orderNumber} (${if (order.isTakeaway) "Out" else "In"}) ተሰርዟል",
                    actionLabel = "መልስ (UNDO)",
                    duration = SnackbarDuration.Short
                  )
                  if (result == SnackbarResult.ActionPerformed && deleted != null) {
                    viewModel.restoreOrder(deleted)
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
// SCREENSHOT 2: Who is taking orders?
// -------------------------------------------------------------
@Composable
private fun WaiterClockInScreen(
  waiters: List<WaiterProfile>,
  onSelectWaiter: (WaiterProfile) -> Unit,
  onBack: () -> Unit
) {
  AdaptiveContainer(modifier = Modifier.fillMaxSize()) { spec ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 840.dp)
          .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // Top Bar: Back button
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Start,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(HbWarmCream)
              .border(1.dp, Color(0xFFDEC3A6), CircleShape)
              .clickable { onBack() }
              .testTag("waiter_clockin_back_button"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = HbDarkRoast,
              modifier = Modifier.size(22.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(if (spec.isCompactHeight) 12.dp else 28.dp))

        Box(
          modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(HbCaramel)
            .border(2.dp, HbDarkRoast, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Badge,
            contentDescription = "Staff Badge",
            tint = HbFrothWhite,
            modifier = Modifier.size(34.dp)
          )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
          text = "ትዕዛዝ የሚቀበለው ማን ነው?",
          color = HbDarkRoast,
          fontSize = if (spec.isTabletOrWide) 32.sp else 28.sp,
          fontWeight = FontWeight.ExtraBold,
          textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "የስራ ሰዓትዎን ለመጀመር የአስተናጋጅ መለያዎን ይምረጡ",
          color = HbCaramel,
          fontSize = 15.sp,
          fontWeight = FontWeight.Normal,
          textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (spec.isTabletOrWide) {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 320.dp),
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            items(waiters) { waiter ->
              WaiterAccountCard(
                waiter = waiter,
                onClick = { onSelectWaiter(waiter) }
              )
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            items(waiters) { waiter ->
              WaiterAccountCard(
                waiter = waiter,
                onClick = { onSelectWaiter(waiter) }
              )
            }
          }
        }

        Text(
          text = "ደህንነቱ የተጠበቀ የመግቢያ ስርዓት • ጋህዋ ካፌ (Gahwa Cafe)",
          color = Color(0xFF7A4A2B),
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )
      }
    }
  }
}

@Composable
private fun WaiterAccountCard(
  waiter: WaiterProfile,
  onClick: () -> Unit
) {
  val themeIndex = kotlin.math.abs(waiter.id.hashCode()) % 3
  val cardBg = when (themeIndex) {
    0 -> HbDarkRoast    // #5E2A12
    1 -> HbCaramel      // #AF6332
    else -> HbWarmCream // #F9E5CA
  }
  val nameColor = if (themeIndex == 2) HbDarkRoast else HbFrothWhite
  val subColor = if (themeIndex == 2) Color(0xFF6E3E1F) else HbWarmCream
  val avatarBg = if (themeIndex == 1) HbWarmCream else HbCaramel
  val avatarTextColor = if (themeIndex == 1) HbDarkRoast else HbFrothWhite
  val arrowBg = if (themeIndex == 1) HbWarmCream else HbCaramel
  val arrowColor = if (themeIndex == 1) HbDarkRoast else HbFrothWhite
  val cardBorder = when (themeIndex) {
    0 -> Color(0xFF431D0C)
    1 -> Color(0xFF8F471B)
    else -> Color(0xFFDEC3A6)
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .background(cardBg)
      .border(1.dp, cardBorder, RoundedCornerShape(22.dp))
      .clickable { onClick() }
      .padding(horizontal = 16.dp, vertical = 16.dp)
      .testTag("waiter_account_${waiter.name.lowercase()}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Clean solid circular avatar
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(avatarBg)
          .border(1.5.dp, if (themeIndex == 1) HbDarkRoast else HbWarmCream, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = waiter.initial,
          color = avatarTextColor,
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold
        )
      }

      Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = waiter.name,
            color = nameColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.width(8.dp))
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(if (themeIndex == 2) Color(0xFF6E3E1F).copy(alpha = 0.15f) else HbFrothWhite.copy(alpha = 0.22f))
              .padding(horizontal = 7.dp, vertical = 2.dp)
          ) {
            Text(
              text = waiter.section,
              color = nameColor,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "Password Protected",
            tint = nameColor,
            modifier = Modifier.size(13.dp)
          )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "የተመደበው ቦታ: ${waiter.section} • ሚስጥር ቁጥር በማስገባት ይግቡ",
          color = subColor,
          fontSize = 12.sp,
          fontWeight = FontWeight.Normal
        )

        // Honors / Star badges if awarded
        if (waiter.isStarOfTheDay || waiter.isRecognized) {
          Spacer(modifier = Modifier.height(5.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (waiter.isStarOfTheDay) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(if (themeIndex == 2) Color(0xFFFDE68A) else Color(0xFFFEF3C7))
                  .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(6.dp))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                val timeStr = waiter.formattedStarTime()
                Text(
                  text = "🎖️ የቀኑ ምርጥ" + (if (timeStr.isNotEmpty()) " • $timeStr" else ""),
                  color = Color(0xFF78350F),
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
            if (waiter.isRecognized) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(if (themeIndex == 2) Color(0xFFEDE9FE) else Color(0xFFEDE9FE))
                  .border(1.dp, Color(0xFF8B5CF6), RoundedCornerShape(6.dp))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                val timeStr = waiter.formattedRecognizedTime()
                Text(
                  text = "⭐ ልዩ እውቅና" + (if (timeStr.isNotEmpty()) " • $timeStr" else ""),
                  color = Color(0xFF4C1D95),
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }
      }
    }

    Box(
      modifier = Modifier
        .size(34.dp)
        .clip(CircleShape)
        .background(arrowBg),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = "Select",
        tint = arrowColor,
        modifier = Modifier.size(16.dp)
      )
    }
  }
}

@Composable
private fun WaiterPinDialog(
  waiter: WaiterProfile,
  onDismiss: () -> Unit,
  onVerifyPin: (String) -> Boolean
) {
  var pin by remember { mutableStateOf("") }
  var isError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    title = null,
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 360.dp)
          .verticalScroll(rememberScrollState())
          .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // Gold Avatar with Letter
        Box(
          modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(GahwaGold),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = waiter.initial,
            color = Color(0xFF1E120B),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = "የአስተናጋጅ ማረጋገጫ",
          color = GahwaGold,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.5.sp
        )

        Spacer(modifier = Modifier.height(3.dp))

        Text(
          text = "የ${waiter.name} ሚስጥር ቁጥር",
          color = GahwaTextPrimary,
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = "ስራ ለመጀመር ባለ 4 አሃዝ ሚስጥር ቁጥር ያስገቡ",
          color = GahwaTextSecondary,
          fontSize = 12.5.sp
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 4 PIN Dots
        Row(
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          for (i in 0 until 4) {
            val isFilled = i < pin.length
            Box(
              modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(
                  if (isError) Color(0xFFEF4444)
                  else if (isFilled) HbCaramel
                  else Color(0xFFDEC3A6)
                )
                .border(
                  width = 1.5.dp,
                  color = if (isError) Color(0xFFEF4444) else if (isFilled) HbCaramel else Color(0xFFDEC3A6),
                  shape = CircleShape
                )
            )
          }
        }

        if (isError) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "የተሳሳተ ሚስጥር ቁጥር። እንደገና ይሞክሩ።",
            color = Color(0xFFEF4444),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Security badge
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(HbWarmCream)
            .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = null,
              tint = HbCaramel,
              modifier = Modifier.size(12.dp)
            )
            Text(
              text = "የተጠበቀ የመግቢያ ስርዓት",
              color = HbDarkRoast,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Medium
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Custom Numeric Keypad
        NumericKeypad(
          onDigitClick = { digit ->
            if (pin.length < 4) {
              val newPin = pin + digit
              pin = newPin
              isError = false
              if (newPin.length == 4) {
                val success = onVerifyPin(newPin)
                if (!success) {
                  isError = true
                  pin = ""
                }
              }
            }
          },
          onBackspaceClick = {
            if (pin.isNotEmpty()) {
              pin = pin.dropLast(1)
              isError = false
            }
          },
          onClearClick = {
            pin = ""
            isError = false
          }
        )
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.padding(bottom = 6.dp)
      ) {
        Text("ተመለስ", color = GahwaTextSecondary, fontSize = 14.sp)
      }
    },
    shape = RoundedCornerShape(24.dp)
  )
}

@Composable
private fun NumericKeypad(
  onDigitClick: (String) -> Unit,
  onBackspaceClick: () -> Unit,
  onClearClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val rows = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf("C", "0", "⌫")
  )

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    for (row in rows) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
      ) {
        for (key in row) {
          Box(
            modifier = Modifier
              .size(54.dp)
              .clip(CircleShape)
              .background(HbWarmCream)
              .border(1.dp, Color(0xFFDEC3A6), CircleShape)
              .clickable {
                when (key) {
                  "C" -> onClearClick()
                  "⌫" -> onBackspaceClick()
                  else -> onDigitClick(key)
                }
              },
            contentAlignment = Alignment.Center
          ) {
            when (key) {
              "⌫" -> Icon(
                imageVector = Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Backspace",
                tint = HbDarkRoast,
                modifier = Modifier.size(18.dp)
              )
              "C" -> Text(
                text = "C",
                color = HbCaramel,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
              )
              else -> Text(
                text = key,
                color = HbDarkRoast,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
          }
        }
      }
    }
  }
}

// -------------------------------------------------------------
// SCREENSHOT 1: Tables Floor Plan View
// -------------------------------------------------------------
@Composable
private fun TablesFloorPlanView(
  tables: List<CafeTable>,
  orders: List<CafeOrder> = emptyList(),
  selectedRoom: String,
  selectedTableNumber: Int,
  currentWaiter: WaiterProfile,
  onSelectRoom: (String) -> Unit,
  onSelectTable: (Int) -> Unit,
  onProceedToOrder: () -> Unit,
  onClearTable: (Int, String) -> Unit,
  canClearTable: (Int, String) -> Boolean = { _, _ -> true },
  onBack: () -> Unit
) {
  val roomTables = tables.filter { it.room == selectedRoom }.ifEmpty {
    // Fallback tables 1 to 9 if empty
    (1..9).map { CafeTable(id = "fb_$it", number = it, room = selectedRoom) }
  }

  val selectedTable = roomTables.find { it.number == selectedTableNumber }

  AdaptiveContainer(modifier = Modifier.fillMaxSize()) { spec ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 880.dp)
          .padding(horizontal = if (spec.isTabletOrWide) 28.dp else 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
    // Top Bar with Return Arrow, Title, and Switch Waiter
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 8.dp, bottom = 18.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      // Return Arrow Button
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(HbWarmCream)
          .border(1.dp, Color(0xFFDEC3A6), CircleShape)
          .clickable { onBack() }
          .testTag("tables_back_button"),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Return",
          tint = HbDarkRoast,
          modifier = Modifier.size(20.dp)
        )
      }

      // Center Title with Sparkle
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(HbWarmCream)
            .border(1.dp, Color(0xFFDEC3A6), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = "Sparkle",
            tint = HbCaramel,
            modifier = Modifier.size(17.dp)
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "ጠረጴዛዎች",
          color = HbDarkRoast,
          fontSize = 24.sp,
          fontWeight = FontWeight.Bold
        )
      }

      // Right action: Switch Waiter / Logout Button
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(HbWarmCream)
          .border(1.dp, Color(0xFFDEC3A6), CircleShape)
          .clickable { onBack() }
          .testTag("tables_switch_waiter_button"),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Logout,
          contentDescription = "Switch Waiter",
          tint = HbCaramel,
          modifier = Modifier.size(18.dp)
        )
      }
    }

    var showHonorsDialog by remember { mutableStateOf(false) }

    // Prominent Honors / Recognition Banner for the current waiter
    if (currentWaiter.isStarOfTheDay || currentWaiter.isRecognized) {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
          containerColor = if (currentWaiter.isStarOfTheDay) Color(0xFFFEF3C7) else Color(0xFFEDE9FE)
        ),
        border = BorderStroke(
          1.5.dp,
          if (currentWaiter.isStarOfTheDay) Color(0xFFF59E0B) else Color(0xFF8B5CF6)
        ),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { showHonorsDialog = true }
          .padding(bottom = 12.dp)
          .testTag("waiter_honors_banner")
      ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f)
            ) {
              Text(
                text = if (currentWaiter.isStarOfTheDay) "🎖️" else "⭐",
                fontSize = 22.sp
              )
              Column {
                Text(
                  text = if (currentWaiter.isStarOfTheDay) "እንኳን ደስ አለዎት! የቀኑ ምርጥ አስተናጋጅ (Star of the Day)!"
                  else "የስራ አስኪያጅ ልዩ እውቅና (Manager Recognition)!",
                  color = if (currentWaiter.isStarOfTheDay) Color(0xFF78350F) else Color(0xFF4C1D95),
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold
                )
                val awardTime = if (currentWaiter.isStarOfTheDay) currentWaiter.formattedStarTime() else currentWaiter.formattedRecognizedTime()
                if (awardTime.isNotEmpty()) {
                  Text(
                    text = "የተሰጠበት ሰዓት: $awardTime",
                    color = if (currentWaiter.isStarOfTheDay) Color(0xFF92400E) else Color(0xFF6D28D9),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                  )
                }
              }
            }

            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (currentWaiter.isStarOfTheDay) Color(0xFFF59E0B) else Color(0xFF7C3AED))
                .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Text(
                text = "ዝርዝር እይ",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          if (currentWaiter.isRecognized && !currentWaiter.recognitionNote.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "💬 የምስጋና መልእክት: \"${currentWaiter.recognitionNote}\"",
              color = Color(0xFF5B21B6),
              fontSize = 11.5.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        }
      }
    }

    if (showHonorsDialog) {
      HonorsAndRecognitionDialog(
        waiter = currentWaiter,
        onDismiss = { showHonorsDialog = false }
      )
    }

    // Room Filter Pill Segmented Control
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(32.dp))
        .background(HbWarmCream)
        .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(32.dp))
        .padding(4.dp),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      val isMain = (selectedRoom == "Main room")
      // Main room pill
      Box(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(28.dp))
          .background(if (isMain) HbCaramel else Color.Transparent)
          .clickable { onSelectRoom("Main room") }
          .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "ውስጥ (ዋና አዳራሽ)",
          color = if (isMain) HbFrothWhite else HbDarkRoast,
          fontSize = 15.sp,
          fontWeight = if (isMain) FontWeight.Bold else FontWeight.Medium
        )
      }

      // Open Space pill
      val isOpen = (selectedRoom == "Open Space")
      Box(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(28.dp))
          .background(if (isOpen) HbCaramel else Color.Transparent)
          .clickable { onSelectRoom("Open Space") }
          .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "ውጪ (ክፍት ቦታ)",
          color = if (isOpen) HbFrothWhite else HbDarkRoast,
          fontSize = 15.sp,
          fontWeight = if (isOpen) FontWeight.Bold else FontWeight.Medium
        )
      }
    }

    Spacer(modifier = Modifier.height(20.dp))

    // Adaptive Table Grid (3 on phone, adaptive 135.dp cells on tablet)
    LazyVerticalGrid(
      columns = if (spec.isTabletOrWide) GridCells.Adaptive(minSize = 135.dp) else GridCells.Fixed(3),
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      items(roomTables) { table ->
        val isSelected = (table.number == selectedTableNumber)
        TableGridCard(
          table = table,
          isSelected = isSelected,
          currentWaiter = currentWaiter,
          onClick = { onSelectTable(table.number) }
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Table Action Section
    val isNeedsCleaning = (selectedTable?.cleanliness == TableCleanliness.NEEDS_CLEANING)
    val isOccupied = (selectedTable?.isOccupied == true)

    if (isNeedsCleaning) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // Prominent Clear & Clean Table Button
        Button(
          onClick = { onClearTable(selectedTableNumber, selectedRoom) },
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("clear_table_button"),
          colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF15803D), // Green
            contentColor = HbFrothWhite
          ),
          shape = RoundedCornerShape(30.dp)
        ) {
          Icon(
            imageVector = Icons.Default.CleaningServices,
            contentDescription = "Clean Table",
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "ጠረጴዛ $selectedTableNumber አጽዳና አዘጋጅ (Clear & Clean)",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
          )
        }

        // Secondary Order Button
        Button(
          onClick = onProceedToOrder,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("select_table_order_button"),
          colors = ButtonDefaults.buttonColors(
            containerColor = HbCaramel,
            contentColor = HbFrothWhite
          ),
          shape = RoundedCornerShape(30.dp)
        ) {
          Text(
            text = "አዲስ ትዕዛዝ መዝግብ (Take New Order)",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    } else if (isOccupied) {
      val isClearable = canClearTable(selectedTableNumber, selectedRoom)
      val tableActiveOrder = orders.firstOrNull {
        it.tableNumber == selectedTableNumber &&
        it.paymentStatus != PaymentStatus.PAID
      }

      if (tableActiveOrder != null && tableActiveOrder.cashierVerified) {
        Card(
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(
            containerColor = Color(0xFFDCFCE7)
          ),
          border = BorderStroke(1.dp, Color(0xFF86EFAC)),
          modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = null,
              tint = Color(0xFF15803D),
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = "✓ ትዕዛዙ በካሼር ተረጋግጦ ወደ ኩሽና ተልኳል",
              color = Color(0xFF15803D),
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Button(
          onClick = { onClearTable(selectedTableNumber, selectedRoom) },
          modifier = Modifier
            .weight(1f)
            .height(54.dp)
            .testTag("clear_table_button"),
          colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF15803D),
            contentColor = HbFrothWhite
          ),
          shape = RoundedCornerShape(30.dp)
        ) {
          Icon(
            imageVector = Icons.Default.CleaningServices,
            contentDescription = "Clear Table",
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "ጠረጴዛ አስለቅቅ",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
          )
        }

        Button(
          onClick = onProceedToOrder,
          modifier = Modifier
            .weight(1.3f)
            .height(54.dp)
            .testTag("select_table_order_button"),
          colors = ButtonDefaults.buttonColors(
            containerColor = HbCaramel,
            contentColor = HbFrothWhite
          ),
          shape = RoundedCornerShape(30.dp)
        ) {
          Text(
            text = "ትዕዛዝ ጨምር",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.width(6.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = "Order",
            modifier = Modifier.size(18.dp)
          )
        }
      }
    } else {
      // Big Bottom Button: "Select Table 3 & Order ->"
      Button(
        onClick = onProceedToOrder,
        modifier = Modifier
          .fillMaxWidth()
          .height(58.dp)
          .testTag("select_table_order_button"),
        colors = ButtonDefaults.buttonColors(
          containerColor = HbCaramel,
          contentColor = HbFrothWhite
        ),
        shape = RoundedCornerShape(30.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center
        ) {
          Text(
            text = "ጠረጴዛ $selectedTableNumber ይምረጡና ትዕዛዝ ይመዝግቡ",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.width(8.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = "Order",
            modifier = Modifier.size(18.dp)
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun TableGridCard(
  table: CafeTable,
  isSelected: Boolean,
  currentWaiter: WaiterProfile,
  onClick: () -> Unit
) {
  val isNeedsCleaning = (table.cleanliness == TableCleanliness.NEEDS_CLEANING)
  val cardBg by animateColorAsState(
    targetValue = when {
      isSelected -> HbDarkRoast                     // #5E2A12 - Selected table card
      isNeedsCleaning -> Color(0xFFFEF3C7)           // Amber/Gold - Needs Cleaning
      table.isOccupied -> HbCaramel                 // #AF6332 - Occupied table card
      else -> HbWarmCream                           // #F9E5CA - Available table card
    },
    label = "table_card_bg"
  )

  val numberColor = when {
    isSelected || table.isOccupied -> HbFrothWhite
    isNeedsCleaning -> Color(0xFFB45309)
    else -> HbDarkRoast
  }
  val waiterLabel = when {
    isSelected -> "አስተናጋጅ: ${table.assignedWaiter ?: currentWaiter.name}"
    isNeedsCleaning -> "ጽዳት ይፈልጋል"
    table.isOccupied && table.assignedWaiter != null -> "አስተናጋጅ: ${table.assignedWaiter}"
    else -> null
  }

  Box(
    modifier = Modifier
      .aspectRatio(0.92f)
      .clip(RoundedCornerShape(20.dp))
      .background(cardBg)
      .border(
        width = if (isSelected) 2.dp else 1.dp,
        color = if (isSelected) HbFrothWhite else Color(0xFFDEC3A6),
        shape = RoundedCornerShape(20.dp)
      )
      .clickable { onClick() }
      .padding(8.dp)
      .testTag("table_card_${table.number}")
  ) {
    // If occupied and not selected, show indicator dot in top right (Screenshot 1: Table 7)
    if (table.isOccupied && !isSelected) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(4.dp)
          .size(10.dp)
          .clip(CircleShape)
          .background(HbCaramel)
      )
    }

    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      // Top place settings dash indicator
      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(top = 4.dp)
      ) {
        Box(
          modifier = Modifier
            .width(14.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (isSelected) HbFrothWhite else Color(0xFFDEC3A6))
        )
        Box(
          modifier = Modifier
            .width(14.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (isSelected) HbFrothWhite else Color(0xFFDEC3A6))
        )
      }

      // Center: Table Number & Optional Waiter
      Column(
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Text(
          text = "${table.number}",
          color = numberColor,
          fontSize = 30.sp,
          fontWeight = FontWeight.Bold
        )

        if (waiterLabel != null) {
          Text(
            text = waiterLabel,
            color = if (isSelected) HbFrothWhite else HbCaramel,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      // Bottom place settings dash indicator
      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(bottom = 4.dp)
      ) {
        Box(
          modifier = Modifier
            .width(14.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (isSelected) HbFrothWhite else Color(0xFFDEC3A6))
        )
        Box(
          modifier = Modifier
            .width(14.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (isSelected) HbFrothWhite else Color(0xFFDEC3A6))
        )
      }
    }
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
              OrderItemCard(
                item = item,
                quantity = qty,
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
                          Box(
                            modifier = Modifier
                              .size(30.dp)
                              .clip(CircleShape)
                              .background(HbCaramel)
                              .clickable {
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
              OrderItemCard(
                item = item,
                quantity = qty,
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
              OrderItemCard(
                item = item,
                quantity = qty,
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
        if (item.trackStock) {
          if (item.isOutOfStock || !item.isAvailable) {
            Text(
              text = "ክምችት አልቋል (Out of stock)",
              color = Color(0xFFDC2626),
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
          } else if (item.isLowStock) {
            Text(
              text = "ቀሪ: ${item.stockQuantity} ብቻ (Low stock)",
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
      val isItemOutOfStock = item.trackStock && (item.isOutOfStock || !item.isAvailable)
      val canAddMore = !isItemOutOfStock && (!item.trackStock || quantity < item.stockQuantity)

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
  onDeleteOrder: (CafeOrder) -> Unit,
  onBack: () -> Unit
) {
  var filterTab by remember { mutableStateOf("ሁሉም") }
  val filteredOrders = remember(orders, filterTab) {
    when (filterTab) {
      "በሂደት ላይ" -> orders.filter { it.paymentStatus != PaymentStatus.PAID || it.status != OrderStatus.SERVED }
      "የተጠናቀቁ" -> orders.filter { it.paymentStatus == PaymentStatus.PAID && it.status == OrderStatus.SERVED }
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
        val pendingCount = orders.count { it.paymentStatus != PaymentStatus.PAID || it.status != OrderStatus.SERVED }
        val completedCount = orders.count { it.paymentStatus == PaymentStatus.PAID && it.status == OrderStatus.SERVED }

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
              colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
              border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp)
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Delete,
                  contentDescription = null,
                  tint = Color(0xFFDC2626),
                  modifier = Modifier.size(16.dp)
                )
                Text(
                  text = "👈 ያልተከፈለ ትዕዛዝ ለመሰረዝ ወደ ግራ ያንሸራትቱ (Swipe left to delete)",
                  color = Color(0xFF991B1B),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }
          }

          items(filteredOrders, key = { it.id }) { order ->
          val isPaid = (order.paymentStatus == PaymentStatus.PAID)
          val dismissState = rememberSwipeToDismissBoxState(
            confirmValueChange = { dismissValue ->
              if (!isPaid && dismissValue == SwipeToDismissBoxValue.EndToStart) {
                onDeleteOrder(order)
                true
              } else {
                false
              }
            }
          )

          SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = false,
            enableDismissFromEndToStart = !isPaid,
            modifier = Modifier.clip(RoundedCornerShape(16.dp)),
            backgroundContent = {
              val direction = dismissState.dismissDirection
              if (direction == SwipeToDismissBoxValue.EndToStart && !isPaid) {
                Box(
                  modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFDC2626))
                    .padding(end = 24.dp),
                  contentAlignment = Alignment.CenterEnd
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Column(horizontalAlignment = Alignment.End) {
                      Text(
                        text = "ሰርዝ (Delete)",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                      )
                      Text(
                        text = "ትዕዛዝ #${order.orderNumber} ይሰረዛል",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                      )
                    }
                    Box(
                      modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.25f)),
                      contentAlignment = Alignment.Center
                    ) {
                      Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                      )
                    }
                  }
                }
              }
            }
          ) {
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

// -------------------------------------------------------------
// Honors & Recognition Dialog for Waiters
// -------------------------------------------------------------
@Composable
private fun HonorsAndRecognitionDialog(
  waiter: WaiterProfile,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(GahwaGold),
          contentAlignment = Alignment.Center
        ) {
          Text(text = "🏆", fontSize = 20.sp)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = "የአስተናጋጅ የክብር ማዕረግ እና እውቅና",
            color = HbDarkRoast,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "${waiter.name} (${waiter.section})",
            color = HbCaramel,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Shift summary pill
        Card(
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = HbWarmCream),
          border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(text = "የዛሬ የስራ አፈጻጸም", color = HbCaramel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
              Text(text = "${waiter.ordersServedToday} የተጠናቀቁ ትዕዛዞች", color = HbDarkRoast, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(text = "የተሰበሰበ ገቢ", color = HbCaramel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
              Text(text = "${waiter.revenueGenerated.toInt()} ETB", color = GahwaGold, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
          }
        }

        // 1. Star of the Day Card
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (waiter.isStarOfTheDay) Color(0xFFFEF3C7) else HbWarmCream
          ),
          border = BorderStroke(
            1.5.dp,
            if (waiter.isStarOfTheDay) Color(0xFFF59E0B) else Color(0xFFDEC3A6)
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "🎖️", fontSize = 18.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "የቀኑ ምርጥ አስተናጋጅ (Star of the Day)",
                  color = if (waiter.isStarOfTheDay) Color(0xFF78350F) else HbDarkRoast,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold
                )
              }
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(if (waiter.isStarOfTheDay) Color(0xFFF59E0B) else Color(0xFFDEC3A6))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text(
                  text = if (waiter.isStarOfTheDay) "ንቁ (Active) ✓" else "አልተመረጠም",
                  color = if (waiter.isStarOfTheDay) Color.White else HbDarkRoast,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (waiter.isStarOfTheDay) {
              val starTime = waiter.formattedStarTime()
              Text(
                text = "የተሸለመበት ሰዓት: ${if (starTime.isNotEmpty()) starTime else "ዛሬ"}",
                color = Color(0xFF92400E),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "በዛሬው ዕለት የላቀ የደንበኞች አያያዝ፣ ቅልጥፍና እና ታማኝነት በማሳየታቸው የቀኑ ኮከብ ሆነው ተሸልመዋል!",
                color = Color(0xFF78350F),
                fontSize = 11.5.sp
              )
            } else {
              Text(
                text = "እስካሁን ለዛሬ የቀኑ ኮከብ አልተመረጠም። በትጋት በመስራት እና ደንበኞችን በቅልጥፍና በማስተናገድ የቀኑ ኮከብ ይሁኑ!",
                color = HbCaramel,
                fontSize = 11.5.sp
              )
            }
          }
        }

        // 2. Manager Recognition Card
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (waiter.isRecognized) Color(0xFFEDE9FE) else HbWarmCream
          ),
          border = BorderStroke(
            1.5.dp,
            if (waiter.isRecognized) Color(0xFF8B5CF6) else Color(0xFFDEC3A6)
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "⭐", fontSize = 18.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "የስራ አስኪያጅ ልዩ እውቅና",
                  color = if (waiter.isRecognized) Color(0xFF4C1D95) else HbDarkRoast,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold
                )
              }
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(if (waiter.isRecognized) Color(0xFF7C3AED) else Color(0xFFDEC3A6))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text(
                  text = if (waiter.isRecognized) "የተሰጠ ✓" else "አልተሰጠም",
                  color = if (waiter.isRecognized) Color.White else HbDarkRoast,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (waiter.isRecognized) {
              val recTime = waiter.formattedRecognizedTime()
              Text(
                text = "የተሰጠበት ሰዓት: ${if (recTime.isNotEmpty()) recTime else "ዛሬ"}",
                color = Color(0xFF6D28D9),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
              )
              Spacer(modifier = Modifier.height(4.dp))
              val note = waiter.recognitionNote
              Text(
                text = "💬 የምስጋና መልእክት: \"${note ?: "ምርጥ አገልግሎትና ትጋት!"}\"",
                color = Color(0xFF4C1D95),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
            } else {
              Text(
                text = "እስካሁን የስራ አስኪያጅ ልዩ እውቅና አልተመዘገበም።",
                color = HbCaramel,
                fontSize = 11.5.sp
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
        modifier = Modifier.fillMaxWidth()
      ) {
        Text("ተመለስ (Close)")
      }
    },
    shape = RoundedCornerShape(20.dp)
  )
}
