package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CloudSyncStatus
import com.example.model.BankDepositRecord
import com.example.model.CafeOrder
import com.example.model.CashierProfile
import com.example.model.CashierTab
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.ServewareStatus
import com.example.ui.CafeViewModel
import com.example.ui.theme.AdaptiveContainer
import com.example.ui.theme.GahwaAmberBg
import com.example.ui.theme.GahwaAmberBorder
import com.example.ui.theme.GahwaAmberText
import com.example.ui.theme.GahwaCardBg
import com.example.ui.theme.GahwaCardInnerBg
import com.example.ui.theme.GahwaCoffeeVignette
import com.example.ui.theme.GahwaDialogBg
import com.example.ui.theme.GahwaGreen
import com.example.ui.theme.GahwaGreenBg
import com.example.ui.theme.GahwaGreenBorder
import com.example.ui.theme.GahwaGreenText
import com.example.ui.theme.GahwaRedBg
import com.example.ui.theme.GahwaRedBorder
import com.example.ui.theme.GahwaRedText
import com.example.ui.theme.GahwaSolidCardBorder
import com.example.ui.theme.GahwaSurfaceBg
import com.example.ui.theme.GahwaTextMuted
import com.example.ui.theme.GahwaTextPrimary
import com.example.ui.theme.GahwaTextSecondary
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import com.example.ui.theme.ProvideSafeTextToolbar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CashierPortalScreen(
  viewModel: CafeViewModel,
  onBackToHome: () -> Unit,
  modifier: Modifier = Modifier
) {
  val isCashierAuthenticated by viewModel.isCashierAuthenticated.collectAsState()

  // Cashier passcode requirement removed per user request - opens directly

  BackHandler {
    onBackToHome()
  }

  val orders by viewModel.orders.collectAsState()
  val waiters by viewModel.waiters.collectAsState()
  val servewareRecords by viewModel.servewareRecords.collectAsState()
  val shiftReconciliations by viewModel.shiftReconciliations.collectAsState()
  val cashiers by viewModel.cashiers.collectAsState()
  val selectedCashier by viewModel.selectedCashier.collectAsState()
  val currentUser by viewModel.currentUser.collectAsState()
  val activeCashierName = selectedCashier?.name ?: currentUser.fullName.ifBlank { "Cashier (ካሼር)" }
  val syncStatus by viewModel.syncStatus.collectAsState()
  val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()
  val isSyncingPendingOrders by viewModel.isSyncingPendingOrders.collectAsState()

  var currentTab by remember { mutableStateOf(CashierTab.PENDING) }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  // Live Clock
  var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(Unit) {
    while (true) {
      currentTimeMillis = System.currentTimeMillis()
      delay(1000)
    }
  }
  val timeFormat = remember { SimpleDateFormat("hh:mm:ss a", Locale.getDefault()) }
  val formattedTime = timeFormat.format(Date(currentTimeMillis))

  // Calculations - Order Verification Pipeline, Serveware & EOD
  val pendingOrders = orders.filter { !it.cashierVerified }
  val verifiedOrders = orders.filter { it.cashierVerified }
  val totalPendingAmount = pendingOrders.sumOf { it.total }
  val totalVerifiedAmount = verifiedOrders.sumOf { it.total }
  val totalOrdersAmount = orders.sumOf { it.total }
  val pendingServewareCount = servewareRecords.count { it.status != ServewareStatus.CASHIER_VERIFIED }
  val eodReconciliations = remember(orders, waiters, shiftReconciliations) {
    viewModel.getAllWaitersShiftReconciliations()
  }
  val pendingEodCount = eodReconciliations.count { !it.cashierVerified && (it.totalOrders > 0 || it.isSubmitted) }

  AdaptiveContainer(
    modifier = modifier
      .fillMaxSize()
      .background(GahwaCoffeeVignette)
  ) { spec ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 1280.dp)
      ) {
      // Top Navigation Header
      CashierHeader(
        selectedCashier = selectedCashier,
        activeCashierName = activeCashierName,
        cashiers = cashiers,
        onSelectCashier = { viewModel.setSelectedCashier(it) },
        formattedTime = formattedTime,
        syncStatus = syncStatus,
        onBack = onBackToHome,
        onLock = { viewModel.lockCashierPortal() }
      )

      // Summary Metric Cards Bar - Order Verification Focus
      CashierMetricsBar(
        pendingCount = pendingOrders.size,
        pendingAmount = totalPendingAmount,
        verifiedCount = verifiedOrders.size,
        verifiedAmount = totalVerifiedAmount,
        totalCount = orders.size,
        totalAmount = totalOrdersAmount
      )

      // Tabs: Order Verification, Serveware Control & EOD Payment Collections
      ScrollableTabRow(
        selectedTabIndex = currentTab.ordinal,
        containerColor = HbWarmCream,
        contentColor = HbCaramel,
        edgePadding = 8.dp,
        indicator = { tabPositions ->
          TabRowDefaults.SecondaryIndicator(
            Modifier.tabIndicatorOffset(tabPositions[currentTab.ordinal]),
            color = HbCaramel,
            height = 3.dp
          )
        }
      ) {
        CashierTab.values().forEach { tab ->
          val badgeCount = when (tab) {
            CashierTab.PENDING -> pendingOrders.size
            CashierTab.VERIFIED -> verifiedOrders.size
            CashierTab.SERVEWARE -> pendingServewareCount
            CashierTab.EOD_COLLECTIONS -> pendingEodCount
          }
          val isAlertBadge = (tab == CashierTab.PENDING || tab == CashierTab.SERVEWARE || tab == CashierTab.EOD_COLLECTIONS)
          Tab(
            selected = currentTab == tab,
            onClick = { currentTab = tab },
            modifier = Modifier.testTag("cashier_tab_${tab.name.lowercase()}"),
            text = {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = tab.amharic,
                  fontWeight = if (currentTab == tab) FontWeight.Bold else FontWeight.Medium,
                  fontSize = 13.5.sp,
                  color = if (currentTab == tab) HbCaramel else HbDarkRoast
                )
                if (badgeCount > 0) {
                  Spacer(modifier = Modifier.width(6.dp))
                  Box(
                    modifier = Modifier
                      .clip(CircleShape)
                      .background(
                        if (isAlertBadge) GahwaRedText
                        else if (currentTab == tab) HbCaramel
                        else GahwaSolidCardBorder
                      )
                      .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = "$badgeCount",
                      color = if (isAlertBadge || currentTab == tab) HbFrothWhite else HbDarkRoast,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              }
            }
          )
        }
      }

      // Tab Content: Pending Orders, Verified Orders, Serveware Verification & EOD Collections
      Box(
        modifier = Modifier
          .fillMaxSize()
          .weight(1f)
          .padding(horizontal = 12.dp, vertical = 8.dp)
      ) {
        when (currentTab) {
          CashierTab.PENDING -> {
            PendingOrdersView(
              orders = pendingOrders,
              isTabletOrWide = spec.isTabletOrWide,
              onVerifyOrderToKitchen = { order ->
                viewModel.verifyOrderByCashier(order.id, activeCashierName)
                scope.launch {
                  snackbarHostState.showSnackbar("ትዕዛዝ #${order.orderNumber} ተረጋገጠ! በቀጥታ ወደ ሼፍ ክፍል ተልኳል።")
                }
              }
            )
          }

          CashierTab.VERIFIED -> {
            VerifiedOrdersView(
              orders = verifiedOrders,
              isTabletOrWide = spec.isTabletOrWide
            )
          }

          CashierTab.SERVEWARE -> {
            CashierServewareVerificationView(
              servewareRecords = servewareRecords,
              waiterNames = waiters.map { it.name },
              activeCashierName = activeCashierName,
              isTabletOrWide = spec.isTabletOrWide,
              onVerifyServeware = { recordId, verifiedCounts, note, expectedOverride ->
                viewModel.verifyServewareByCashier(
                  recordId = recordId,
                  cashierName = activeCashierName,
                  verifiedCounts = verifiedCounts,
                  note = note,
                  expectedOverride = expectedOverride
                )
                scope.launch {
                  snackbarHostState.showSnackbar("✓ የተመለሱ ዕቃዎች በካሼር ተረጋግጠዋል!")
                }
              },
              onEditExpectedServeware = { recordId, updatedExpected, note ->
                viewModel.updateExpectedServeware(recordId, updatedExpected, note)
                scope.launch {
                  snackbarHostState.showSnackbar("✓ የወጡ ዕቃዎች ብዛት (${updatedExpected.formatSummaryAm()}) ተስተካክሏል።")
                }
              },
              onAddAdditionalServeware = { recordId, additional, note ->
                viewModel.addAdditionalServewareToRecord(recordId, additional, note)
                scope.launch {
                  snackbarHostState.showSnackbar("✓ ተጨማሪ ዕቃ (${additional.formatSummaryAm()}) ተመዝግቧል።")
                }
              },
              onIssueExtraServeware = { tableNumber, location, waiterName, extra, reason ->
                viewModel.issueExtraServeware(
                  tableNumber = tableNumber,
                  tableLocation = location,
                  waiterName = waiterName,
                  extra = extra,
                  reason = reason
                )
                scope.launch {
                  snackbarHostState.showSnackbar("✓ ለጠረጴዛ $tableNumber ተጨማሪ ዕቃ (${extra.formatSummaryAm()}) ተመዝግቧል።")
                }
              }
            )
          }

          CashierTab.EOD_COLLECTIONS -> {
            CashierEodCollectionsView(
              reconciliations = eodReconciliations,
              servewareRecords = servewareRecords,
              activeCashierName = activeCashierName,
              isTabletOrWide = spec.isTabletOrWide,
              onVerifyWaiterShift = { waiterName, collectedCash, verifiedDigitalAmount, note ->
                viewModel.verifyWaiterShiftByCashier(
                  waiterName = waiterName,
                  cashierName = activeCashierName,
                  collectedCash = collectedCash,
                  verifiedDigitalAmount = verifiedDigitalAmount,
                  note = note
                )
                scope.launch {
                  snackbarHostState.showSnackbar("✓ የ$waiterName የቀን ሂሳብ በካሼር ተሰብስቦ ተረጋግጧል!")
                }
              }
            )
          }
        }
      }
      }

      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 16.dp)
      )
    }
  }
}

@Composable
private fun CashierHeader(
  selectedCashier: CashierProfile?,
  activeCashierName: String,
  cashiers: List<CashierProfile>,
  onSelectCashier: (CashierProfile) -> Unit,
  formattedTime: String,
  syncStatus: CloudSyncStatus,
  onBack: () -> Unit,
  onLock: () -> Unit = {}
) {
  var showCashierMenu by remember { mutableStateOf(false) }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    color = HbFrothWhite,
    shadowElevation = 2.dp
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(HbWarmCream)
            .border(1.dp, GahwaSolidCardBorder, CircleShape)
            .clickable(onClick = onBack)
            .testTag("cashier_back_button"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "ተመለስ",
            tint = HbDarkRoast,
            modifier = Modifier.size(20.dp)
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "የካሼር ክፍል",
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
              color = HbDarkRoast
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(GahwaGreenBg)
                .border(BorderStroke(1.dp, GahwaGreenBorder), RoundedCornerShape(6.dp))
                .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
              Text(
                text = "CASHIER",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = GahwaGreenText
              )
            }
          }
          Text(
            text = "ትዕዛዞችን ማረጋገጥ እና ወደ ኩሽና ማስተላለፍ (Kitchen Dispatch & Verification)",
            fontSize = 11.5.sp,
            color = GahwaTextMuted
          )
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        // Clock
        Text(
          text = formattedTime,
          fontSize = 12.5.sp,
          color = HbCaramel,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(end = 10.dp)
        )

        // Cashier Profile Chip with Dropdown
        Box {
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(16.dp))
              .background(HbWarmCream)
              .border(1.dp, GahwaSolidCardBorder, RoundedCornerShape(16.dp))
              .clickable { showCashierMenu = true }
              .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.Person,
              contentDescription = null,
              tint = HbCaramel,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = activeCashierName.takeWhile { it != '(' }.trim(),
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = HbDarkRoast
            )
          }

          DropdownMenu(
            expanded = showCashierMenu,
            onDismissRequest = { showCashierMenu = false },
            modifier = Modifier.background(HbFrothWhite)
          ) {
            if (cashiers.isEmpty()) {
              DropdownMenuItem(
                text = {
                  Text(
                    text = "No other registered cashiers",
                    fontSize = 12.sp,
                    color = GahwaTextMuted
                  )
                },
                onClick = { showCashierMenu = false }
              )
            } else {
              cashiers.forEach { cashier ->
                DropdownMenuItem(
                  text = {
                    Column {
                      Text(
                        text = cashier.name,
                        color = if (cashier.id == selectedCashier?.id) HbCaramel else HbDarkRoast,
                        fontWeight = if (cashier.id == selectedCashier?.id) FontWeight.Bold else FontWeight.Normal
                      )
                      Text(
                        text = cashier.role,
                        fontSize = 11.sp,
                        color = GahwaTextMuted
                      )
                    }
                  },
                  onClick = {
                    onSelectCashier(cashier)
                    showCashierMenu = false
                  }
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Lock Cashier Button
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(HbWarmCream)
            .border(1.dp, GahwaSolidCardBorder, CircleShape)
            .clickable(onClick = onLock)
            .testTag("cashier_lock_button"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "Lock Cashier Screen",
            tint = HbDarkRoast,
            modifier = Modifier.size(18.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun Surface(
  modifier: Modifier = Modifier,
  color: Color,
  shadowElevation: androidx.compose.ui.unit.Dp,
  content: @Composable () -> Unit
) {
  Box(
    modifier = modifier.background(color)
  ) {
    content()
  }
}

@Composable
private fun CashierMetricsBar(
  pendingCount: Int,
  pendingAmount: Double,
  verifiedCount: Int,
  verifiedAmount: Double,
  totalCount: Int,
  totalAmount: Double
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    MetricItemCard(
      title = "ማረጋገጫ የሚጠብቁ",
      subtitle = "$pendingCount ትዕዛዞች",
      amount = pendingAmount,
      icon = Icons.Default.HourglassTop,
      containerColor = if (pendingCount > 0) GahwaAmberBg else HbWarmCream,
      accentColor = if (pendingCount > 0) GahwaAmberText else HbCaramel,
      modifier = Modifier.weight(1f)
    )

    MetricItemCard(
      title = "የተረጋገጡ (ወደ ኩሽና)",
      subtitle = "$verifiedCount ትዕዛዞች",
      amount = verifiedAmount,
      icon = Icons.Default.Restaurant,
      containerColor = GahwaGreenBg,
      accentColor = GahwaGreenText,
      modifier = Modifier.weight(1f)
    )

    MetricItemCard(
      title = "የዛሬ ጠቅላላ ትዕዛዞች",
      subtitle = "$totalCount ትዕዛዞች",
      amount = totalAmount,
      icon = Icons.Default.ReceiptLong,
      containerColor = HbWarmCream,
      accentColor = HbDarkRoast,
      modifier = Modifier.weight(1f)
    )
  }
}

@Composable
private fun MetricItemCard(
  title: String,
  subtitle: String,
  amount: Double,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  containerColor: Color,
  accentColor: Color,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border = BorderStroke(1.dp, GahwaSolidCardBorder)
  ) {
    Column(
      modifier = Modifier.padding(10.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = title,
          fontSize = 11.sp,
          color = HbDarkRoast,
          fontWeight = FontWeight.Medium
        )
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(16.dp)
        )
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "${"%,.2f".format(amount)} ብር",
        fontSize = 14.5.sp,
        fontWeight = FontWeight.Bold,
        color = accentColor
      )
      Text(
        text = subtitle,
        fontSize = 10.sp,
        color = GahwaTextMuted
      )
    }
  }
}

// -----------------------------------------------------------------------------------------
// Tab 1: Pending Orders View
// -----------------------------------------------------------------------------------------
@Composable
private fun PendingOrdersView(
  orders: List<CafeOrder>,
  isTabletOrWide: Boolean = false,
  onVerifyOrderToKitchen: (CafeOrder) -> Unit
) {
  if (orders.isEmpty()) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center
    ) {
      Card(
        modifier = Modifier.padding(24.dp),
        colors = CardDefaults.cardColors(containerColor = HbWarmCream),
        border = BorderStroke(1.dp, GahwaSolidCardBorder),
        shape = RoundedCornerShape(20.dp)
      ) {
        Column(
          modifier = Modifier.padding(32.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Box(
            modifier = Modifier
              .size(56.dp)
              .clip(CircleShape)
              .background(GahwaGreenBg),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = null,
              tint = GahwaGreenText,
              modifier = Modifier.size(36.dp)
            )
          }
          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = "ሁሉም ትዕዛዞች ተረጋግጠዋል!",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = HbDarkRoast
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "አስተናጋጆች አዲስ ትዕዛዝ ሲያስገቡ የካሼር ማረጋገጫ የሚጠይቁ ትዕዛዞች እዚህ በቅደም ተከተል ይታያሉ። ካሼሩ ሲያረጋግጥ ወደ ኩሽና በቀጥታ ይላካሉ።",
            fontSize = 13.sp,
            color = GahwaTextMuted,
            textAlign = TextAlign.Center
          )
        }
      }
    }
  } else if (isTabletOrWide) {
    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 340.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      items(orders, key = { it.id }) { order ->
        PendingOrderCard(
          order = order,
          onVerifyOrderToKitchen = { onVerifyOrderToKitchen(order) }
        )
      }
    }
  } else {
    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      items(orders, key = { it.id }) { order ->
        PendingOrderCard(
          order = order,
          onVerifyOrderToKitchen = { onVerifyOrderToKitchen(order) }
        )
      }
    }
  }
}

@Composable
private fun PendingOrderCard(
  order: CafeOrder,
  onVerifyOrderToKitchen: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("pending_order_card_${order.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = HbWarmCream),
    border = BorderStroke(1.dp, GahwaAmberBorder)
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      // Kitchen Dispatch Status Banner
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(8.dp))
          .background(Color(0xFFFEF3C7))
          .border(BorderStroke(1.dp, Color(0xFFF59E0B)), RoundedCornerShape(8.dp))
          .padding(horizontal = 10.dp, vertical = 6.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = Icons.Default.HourglassTop,
            contentDescription = null,
            tint = Color(0xFFB45309),
            modifier = Modifier.size(15.dp)
          )
          Text(
            text = "⏳ ወደ ኩሽና አልተላከም • የካሼር ማረጋገጫ ይጠብቃል",
            color = Color(0xFF92400E),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      // Top info row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(HbCaramel)
              .padding(horizontal = 8.dp, vertical = 4.dp)
          ) {
            Text(
              text = "#${order.orderNumber}",
              color = HbFrothWhite,
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          if (order.isTakeaway) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(GahwaAmberBg)
                .border(1.dp, GahwaAmberBorder, RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
              Text(
                text = "የታሸገ (Takeaway)",
                color = GahwaAmberText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }
          } else {
            Text(
              text = "ጠረጴዛ ${order.tableNumber} • ${order.tableLocation}",
              color = HbDarkRoast,
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (order.syncPending) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(GahwaAmberBg)
                .border(BorderStroke(1.dp, GahwaAmberBorder), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                text = "Local",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = GahwaAmberText
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
          } else if (order.isSyncedToCloud) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(GahwaGreenBg)
                .border(BorderStroke(1.dp, GahwaGreenBorder), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                text = "Synced",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = GahwaGreenText
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
          }
          Text(
            text = "አስተናጋጅ: ${order.waiterName}",
            color = HbCaramel,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Items list summary
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(GahwaCardInnerBg)
          .padding(10.dp)
      ) {
        order.items.forEach { item ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "${item.quantity}x ${item.name}",
              fontSize = 13.sp,
              color = HbDarkRoast
            )
            Text(
              text = "${"%,.2f".format(item.totalPrice)} ብር",
              fontSize = 13.sp,
              color = HbCaramel,
              fontWeight = FontWeight.SemiBold
            )
          }
        }

        if (order.isTakeaway && order.takeawayFee > 0.0) {
          HorizontalDivider(
            color = GahwaSolidCardBorder,
            modifier = Modifier.padding(vertical = 4.dp)
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "የማሸጊያ ክፍያ (10 ብር/መጠጥ)",
              fontSize = 12.sp,
              color = GahwaAmberText
            )
            Text(
              text = "+${"%,.2f".format(order.takeawayFee)} ብር",
              fontSize = 12.sp,
              color = GahwaAmberText,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Waiter Proposed payment method if any
      if (order.paymentMethod != null || !order.transactionRef.isNullOrBlank()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(HbFrothWhite)
            .border(BorderStroke(1.dp, GahwaSolidCardBorder), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.ReceiptLong,
            contentDescription = null,
            tint = HbCaramel,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "አስተናጋጅ የላከው መረጃ: ${order.paymentMethod?.amharic ?: ""} ${order.transactionRef?.let { "• ቁጥር: $it" } ?: ""}",
            fontSize = 11.5.sp,
            color = HbDarkRoast
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
      }

      // Total & Action Verification Button
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = "ጠቅላላ የሚከፈል ሂሳብ:",
            fontSize = 11.sp,
            color = GahwaTextMuted
          )
          Text(
            text = "${"%,.2f".format(order.total)} ብር",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = HbDarkRoast
          )
        }

        // Primary 1-Tap Action: Verify Order and Dispatch to Kitchen
        Button(
          onClick = onVerifyOrderToKitchen,
          colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF15803D),
            contentColor = HbFrothWhite
          ),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
          modifier = Modifier.testTag("verify_kitchen_btn_${order.id}")
        ) {
          Icon(
            imageVector = Icons.Default.Restaurant,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "ትዕዛዝ አረጋግጥ (ወደ ኩሽና ላክ)",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}

// -----------------------------------------------------------------------------------------
// Tab 2: Verified Orders View
// -----------------------------------------------------------------------------------------
@Composable
private fun VerifiedOrdersView(
  orders: List<CafeOrder>,
  isTabletOrWide: Boolean = false
) {
  if (orders.isEmpty()) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = "እስካሁን የተረጋገጠ ትዕዛዝ የለም።",
        color = GahwaTextMuted,
        fontSize = 14.sp
      )
    }
  } else if (isTabletOrWide) {
    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 340.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      items(orders, key = { it.id }) { order ->
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = HbWarmCream),
          border = BorderStroke(1.dp, GahwaGreenBorder)
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = "ትዕዛዝ #${order.orderNumber}",
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Bold,
                  color = HbDarkRoast
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (order.isTakeaway) {
                  Text(
                    text = "(የታሸገ)",
                    fontSize = 12.sp,
                    color = GahwaAmberText,
                    fontWeight = FontWeight.SemiBold
                  )
                } else {
                  Text(
                    text = "(ጠረጴዛ ${order.tableNumber})",
                    fontSize = 12.sp,
                    color = GahwaTextMuted
                  )
                }
              }

              // Verification Badge
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(GahwaGreenBg)
                  .border(BorderStroke(1.dp, GahwaGreenBorder), RoundedCornerShape(6.dp))
                  .padding(horizontal = 8.dp, vertical = 3.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Restaurant,
                    contentDescription = null,
                    tint = GahwaGreenText,
                    modifier = Modifier.size(13.dp)
                  )
                  Text(
                    text = "ወደ ኩሽና ተልኳል",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GahwaGreenText
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Items summary
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(GahwaCardInnerBg)
                .padding(8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              order.items.forEach { item ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = "${item.quantity}x ${item.name}",
                    fontSize = 12.sp,
                    color = HbDarkRoast
                  )
                  Text(
                    text = "${"%,.2f".format(item.totalPrice)} ብር",
                    fontSize = 12.sp,
                    color = GahwaTextMuted
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "አረጋጋጭ ካሼር: ${order.cashierVerifiedBy ?: "ዋና ካሼር"} • አስተናጋጅ: ${order.waiterName}",
                fontSize = 11.5.sp,
                color = GahwaTextMuted
              )
              Text(
                text = "ጠቅላላ: ${"%,.2f".format(order.total)} ብር",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = HbDarkRoast
              )
            }
          }
        }
      }
    }
  } else {
    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      items(orders, key = { it.id }) { order ->
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = HbWarmCream),
          border = BorderStroke(1.dp, GahwaGreenBorder)
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = "ትዕዛዝ #${order.orderNumber}",
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Bold,
                  color = HbDarkRoast
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (order.isTakeaway) {
                  Text(
                    text = "(የታሸገ)",
                    fontSize = 12.sp,
                    color = GahwaAmberText,
                    fontWeight = FontWeight.SemiBold
                  )
                } else {
                  Text(
                    text = "(ጠረጴዛ ${order.tableNumber})",
                    fontSize = 12.sp,
                    color = GahwaTextMuted
                  )
                }
              }

              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(GahwaGreenBg)
                  .border(BorderStroke(1.dp, GahwaGreenBorder), RoundedCornerShape(6.dp))
                  .padding(horizontal = 8.dp, vertical = 3.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Restaurant,
                    contentDescription = null,
                    tint = GahwaGreenText,
                    modifier = Modifier.size(13.dp)
                  )
                  Text(
                    text = "ወደ ኩሽና ተልኳል",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GahwaGreenText
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(GahwaCardInnerBg)
                .padding(8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              order.items.forEach { item ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = "${item.quantity}x ${item.name}",
                    fontSize = 12.sp,
                    color = HbDarkRoast
                  )
                  Text(
                    text = "${"%,.2f".format(item.totalPrice)} ብር",
                    fontSize = 12.sp,
                    color = GahwaTextMuted
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "አረጋጋጭ ካሼር: ${order.cashierVerifiedBy ?: "ዋና ካሼር"} • አስተናጋጅ: ${order.waiterName}",
                fontSize = 11.5.sp,
                color = GahwaTextMuted
              )
              Text(
                text = "ጠቅላላ: ${"%,.2f".format(order.total)} ብር",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = HbDarkRoast
              )
            }
          }
        }
      }
    }
  }
}





// -------------------------------------------------------------
// Secured Cashier Passcode Screen
// -------------------------------------------------------------
@Composable
fun CashierPasscodeScreen(
  viewModel: CafeViewModel,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  var pin by remember { mutableStateOf("") }
  var isError by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf("") }
  var showForgotDialog by remember { mutableStateOf(false) }
  val cashierPassword by viewModel.cashierPassword.collectAsState()

  BackHandler(onBack = onNavigateBack)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(GahwaCoffeeVignette),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 480.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Top Bar with Return Arrow and Security Pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(HbWarmCream)
            .border(1.dp, Color(0xFFDEC3A6), CircleShape)
            .clickable { onNavigateBack() }
            .testTag("cashier_passcode_back_button"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Return",
            tint = HbDarkRoast,
            modifier = Modifier.size(20.dp)
          )
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(HbCaramel)
            .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Security,
              contentDescription = null,
              tint = HbFrothWhite,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "የተጠበቀ የካሼር ክፍል",
              color = HbFrothWhite,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(26.dp))

      // Shield & Lock Emblem
      Box(
        modifier = Modifier
          .size(76.dp)
          .clip(CircleShape)
          .background(HbCaramel)
          .border(2.5.dp, HbDarkRoast, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Payments,
          contentDescription = "Cashier Security Lock",
          tint = HbFrothWhite,
          modifier = Modifier.size(38.dp)
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = "የካሼር ክፍል (Cashier Portal)",
        color = HbDarkRoast,
        fontSize = 24.sp,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = "የክፍያ ማረጋገጫ እና የባንክ ዝውውር ለመክፈት የሚስጥር ቁጥርዎን ያስገቡ",
        color = HbCaramel,
        fontSize = 13.sp,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(22.dp))

      // PIN Dots Display
      Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        val targetLen = if (cashierPassword.length > 4) cashierPassword.length else 4
        for (i in 0 until targetLen) {
          val isFilled = i < pin.length
          Box(
            modifier = Modifier
              .size(20.dp)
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
          text = errorMessage.ifEmpty { "የተሳሳተ የሚስጥር ቁጥር ነው! እባክዎ እንደገና ይሞክሩ።" },
          color = Color(0xFFEF4444),
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Medium
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Forgot Password Option
      TextButton(
        onClick = { showForgotDialog = true },
        modifier = Modifier.testTag("cashier_forgot_password_button")
      ) {
        Icon(
          imageVector = Icons.Default.Lock,
          contentDescription = null,
          tint = HbCaramel,
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "የሚስጥር ቁጥር ረሱ? (Forgot Password?)",
          color = HbCaramel,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Numeric Keypad
      CashierNumericKeypad(
        onDigitClick = { digit ->
          if (pin.length < 8) {
            val newPin = pin + digit
            pin = newPin
            isError = false
            if (newPin.length >= 4) {
              val success = viewModel.authenticateCashier(newPin)
              if (!success) {
                if (newPin.length == cashierPassword.length) {
                  isError = true
                  errorMessage = "የተሳሳተ የሚስጥር ቁጥር ነው! እንደገና ይሞክሩ።"
                  pin = ""
                }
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
        },
        onSubmitClick = {
          if (pin.isNotBlank()) {
            val success = viewModel.authenticateCashier(pin)
            if (!success) {
              isError = true
              errorMessage = "የተሳሳተ የሚስጥር ቁጥር ነው! እንደገና ይሞክሩ።"
              pin = ""
            }
          }
        }
      )
    }

    if (showForgotDialog) {
      CashierForgotPasswordDialog(
        viewModel = viewModel,
        onDismiss = { showForgotDialog = false },
        onResetSuccess = {
          showForgotDialog = false
        }
      )
    }
  }
}

// -------------------------------------------------------------
// Cashier Numeric Keypad
// -------------------------------------------------------------
@Composable
private fun CashierNumericKeypad(
  onDigitClick: (String) -> Unit,
  onBackspaceClick: () -> Unit,
  onClearClick: () -> Unit,
  onSubmitClick: () -> Unit
) {
  val keys = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf("C", "0", "OK")
  )

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    for (row in keys) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)
      ) {
        for (k in row) {
          when (k) {
            "C" -> {
              Button(
                onClick = onClearClick,
                colors = ButtonDefaults.buttonColors(
                  containerColor = Color(0xFFF3E7D8),
                  contentColor = HbDarkRoast
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .size(width = 80.dp, height = 54.dp)
                  .testTag("cashier_key_clear")
              ) {
                Text("C", fontSize = 18.sp, fontWeight = FontWeight.Bold)
              }
            }
            "OK" -> {
              Button(
                onClick = onSubmitClick,
                colors = ButtonDefaults.buttonColors(
                  containerColor = HbCaramel,
                  contentColor = HbFrothWhite
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .size(width = 80.dp, height = 54.dp)
                  .testTag("cashier_key_ok")
              ) {
                Text("OK", fontSize = 16.sp, fontWeight = FontWeight.Bold)
              }
            }
            else -> {
              Button(
                onClick = { onDigitClick(k) },
                colors = ButtonDefaults.buttonColors(
                  containerColor = HbWarmCream,
                  contentColor = HbDarkRoast
                ),
                border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .size(width = 80.dp, height = 54.dp)
                  .testTag("cashier_key_$k")
              ) {
                Text(text = k, fontSize = 22.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }

    // Backspace bar
    OutlinedButton(
      onClick = onBackspaceClick,
      colors = ButtonDefaults.outlinedButtonColors(contentColor = HbDarkRoast),
      border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth(0.68f)
        .padding(top = 4.dp)
        .testTag("cashier_key_backspace")
    ) {
      Icon(
        imageVector = Icons.Default.Backspace,
        contentDescription = "Backspace",
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text("አጥፋ (Delete)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
  }
}

// -------------------------------------------------------------
// Manager Password Reset Dialog for Cashier
// -------------------------------------------------------------
@Composable
private fun CashierForgotPasswordDialog(
  viewModel: CafeViewModel,
  onDismiss: () -> Unit,
  onResetSuccess: () -> Unit
) {
  var managerPinInput by remember { mutableStateOf("") }
  var newPasswordInput by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }
  var showManagerPin by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.Lock,
          contentDescription = null,
          tint = HbCaramel,
          modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "የይለፍ ቃል ዳግም ማስጀመሪያ",
          color = HbDarkRoast,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold
        )
      }
    },
    text = {
      ProvideSafeTextToolbar {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          text = "የካሼር የሚስጥር ቁጥር ለመቀየር ወይም ዳግም ለማስጀመር የስራ አስኪያጁን (Manager) PIN ያስገቡ።",
          color = HbDarkRoast,
          fontSize = 13.sp
        )

        OutlinedTextField(
          value = managerPinInput,
          onValueChange = {
            managerPinInput = it
            errorText = null
          },
          label = { Text("የስራ አስኪያጅ PIN (Manager PIN)") },
          placeholder = { Text("8888") },
          visualTransformation = if (showManagerPin) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(onClick = { showManagerPin = !showManagerPin }) {
              Icon(
                imageVector = if (showManagerPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = null,
                tint = HbCaramel
              )
            }
          },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          modifier = Modifier.fillMaxWidth().testTag("manager_pin_reset_input"),
          singleLine = true
        )

        OutlinedTextField(
          value = newPasswordInput,
          onValueChange = { newPasswordInput = it },
          label = { Text("አዲስ የካሼር የሚስጥር ቁጥር (ባዶ ከሆነ ወደ 2222)") },
          placeholder = { Text("2222") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          modifier = Modifier.fillMaxWidth().testTag("new_cashier_pin_reset_input"),
          singleLine = true
        )

        if (errorText != null) {
          Text(
            text = errorText!!,
            color = Color(0xFFDC2626),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
          )
        }
      }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val success = viewModel.resetCashierPasswordWithManagerAuth(
            managerPinInput = managerPinInput,
            newPassword = newPasswordInput.ifBlank { "2222" }
          )
          if (success) {
            onResetSuccess()
          } else {
            errorText = "የተሳሳተ የስራ አስኪያጅ (Manager) PIN ነው!"
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
        modifier = Modifier.testTag("confirm_cashier_reset_button")
      ) {
        Text("አረጋግጥ & ክፈት")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("ሰርዝ", color = HbDarkRoast)
      }
    }
  )
}

// -----------------------------------------------------------------------------------------
// Bank Transfer Verification Dialog
// -----------------------------------------------------------------------------------------
@Composable
private fun BankTransferVerificationDialog(
  order: CafeOrder,
  cashierName: String,
  onDismiss: () -> Unit,
  onConfirm: (method: PaymentMethod, bankRef: String, note: String?) -> Unit
) {
  var selectedMethod by remember { mutableStateOf(PaymentMethod.TELEBIRR) }
  var referenceStr by remember { mutableStateOf(order.transactionRef ?: "") }
  var noteStr by remember { mutableStateOf("") }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = HbFrothWhite,
    shape = RoundedCornerShape(20.dp),
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(HbWarmCream)
            .border(1.dp, GahwaSolidCardBorder, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.AccountBalance,
            contentDescription = null,
            tint = HbCaramel,
            modifier = Modifier.size(20.dp)
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = "የባንክ / ቴሌብር ዝውውር ማረጋገጫ",
          color = HbDarkRoast,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold
        )
      }
    },
    text = {
      ProvideSafeTextToolbar {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "ትዕዛዝ #${order.orderNumber} • ${if (order.isTakeaway) "የታሸገ" else "ጠረጴዛ ${order.tableNumber}"}",
          color = HbCaramel,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = "ጠቅላላ ሂሳብ: ${"%,.2f".format(order.total)} ብር",
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold,
          color = HbDarkRoast
        )

        // Merchant Accounts Quick Reference
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(GahwaCardInnerBg)
            .border(1.dp, GahwaSolidCardBorder, RoundedCornerShape(8.dp))
            .padding(10.dp)
        ) {
          Text(
            text = "የካፌው መቀበያ ሂሳቦች:",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = HbCaramel
          )
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = "• ቴሌብር (Telebirr Till): 482910\n• ሲቢኢ ብር (CBE Birr): 100029384812\n• ንግድ ባንክ (CBE Account): 100098765432",
            fontSize = 11.sp,
            color = HbDarkRoast
          )
        }

        // Method Selector
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          listOf(PaymentMethod.TELEBIRR, PaymentMethod.CBE_BIRR).forEach { method ->
            val isSelected = selectedMethod == method
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isSelected) HbCaramel else HbWarmCream)
                .border(1.dp, if (isSelected) HbCaramel else GahwaSolidCardBorder, RoundedCornerShape(8.dp))
                .clickable { selectedMethod = method }
                .padding(vertical = 8.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = method.amharic,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) HbFrothWhite else HbDarkRoast
              )
            }
          }
        }

        OutlinedTextField(
          value = referenceStr,
          onValueChange = {
            referenceStr = it
            errorMessage = null
          },
          label = { Text("የዝውውር ማረጋገጫ ቁጥር / SMS Ref (ለምሳሌ TB-84920)") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("bank_ref_input")
        )

        if (errorMessage != null) {
          Text(
            text = errorMessage!!,
            color = GahwaRedText,
            fontSize = 12.sp
          )
        }

        OutlinedTextField(
          value = noteStr,
          onValueChange = { noteStr = it },
          label = { Text("ማስታወሻ (አስፈላጊ ከሆነ)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (referenceStr.isBlank()) {
            errorMessage = "እባክዎ የባንክ ዝውውር ማረጋገጫ ቁጥር ያስገቡ!"
          } else {
            onConfirm(selectedMethod, referenceStr.trim(), noteStr.ifBlank { null })
          }
        },
        colors = ButtonDefaults.buttonColors(
          containerColor = HbCaramel,
          contentColor = HbFrothWhite
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.testTag("confirm_bank_verification_btn")
      ) {
        Text("ዝውውሩን አረጋግጥ & ፈቃድ ስጥ", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("ተመለስ", color = GahwaTextMuted)
      }
    }
  )
}

// -----------------------------------------------------------------------------------------
// Record New Bank Deposit Dialog
// -----------------------------------------------------------------------------------------
@Composable
private fun RecordBankDepositDialog(
  cashierName: String,
  onDismiss: () -> Unit,
  onConfirm: (amount: Double, bank: String, account: String, ref: String, note: String?) -> Unit
) {
  val bankOptions = listOf(
    "CBE (የኢትዮጵያ ንግድ ባንክ)" to "100098765432",
    "Telebirr (ቴሌብር Till)" to "482910",
    "Awash Bank (አዋሽ ባንክ)" to "013204982100",
    "Dashen Bank (ዳሽን ባንክ)" to "52910482910"
  )

  var selectedBankIndex by remember { mutableStateOf(0) }
  var amountStr by remember { mutableStateOf("") }
  var refStr by remember { mutableStateOf("") }
  var noteStr by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = HbFrothWhite,
    shape = RoundedCornerShape(20.dp),
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(HbWarmCream)
            .border(1.dp, GahwaSolidCardBorder, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.AccountBalance,
            contentDescription = null,
            tint = HbCaramel,
            modifier = Modifier.size(20.dp)
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = "አዲስ የባንክ ገቢ መዝግብ",
          color = HbDarkRoast,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold
        )
      }
    },
    text = {
      ProvideSafeTextToolbar {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "ጥሬ ገንዘብ ወደ ካፌው ባንክ ሂሳብ ገቢ መደረጉን መመዝገቢያ",
          fontSize = 12.sp,
          color = GahwaTextMuted
        )

        // Select Bank
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(text = "ባንክ ይምረጡ:", fontSize = 12.sp, color = HbDarkRoast, fontWeight = FontWeight.Medium)
          bankOptions.forEachIndexed { index, (bank, acc) ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(if (selectedBankIndex == index) HbCaramel else HbWarmCream)
                .border(1.dp, if (selectedBankIndex == index) HbCaramel else GahwaSolidCardBorder, RoundedCornerShape(8.dp))
                .clickable { selectedBankIndex = index }
                .padding(horizontal = 10.dp, vertical = 7.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = bank,
                fontSize = 12.sp,
                color = if (selectedBankIndex == index) HbFrothWhite else HbDarkRoast,
                fontWeight = if (selectedBankIndex == index) FontWeight.Bold else FontWeight.Normal
              )
              Text(
                text = acc,
                fontSize = 11.sp,
                color = if (selectedBankIndex == index) HbWarmCream else GahwaTextMuted
              )
            }
          }
        }

        OutlinedTextField(
          value = amountStr,
          onValueChange = {
            amountStr = it
            errorMsg = null
          },
          label = { Text("ገቢ የተደረገው ገንዘብ መጠን (ብር)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("deposit_amount_input")
        )

        OutlinedTextField(
          value = refStr,
          onValueChange = {
            refStr = it
            errorMsg = null
          },
          label = { Text("የባንክ ደረሰኝ / ዝውውር ቁጥር (Slip / Ref No)") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("deposit_ref_input")
        )

        OutlinedTextField(
          value = noteStr,
          onValueChange = { noteStr = it },
          label = { Text("ማስታወሻ (ለምሳሌ የከሰዓት ሽያጭ ገቢ)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        if (errorMsg != null) {
          Text(
            text = errorMsg!!,
            color = GahwaRedText,
            fontSize = 12.sp
          )
        }
      }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val amt = amountStr.toDoubleOrNull()
          if (amt == null || amt <= 0.0) {
            errorMsg = "እባክዎ ትክክለኛ የገንዘብ መጠን ያስገቡ!"
          } else if (refStr.isBlank()) {
            errorMsg = "እባክዎ የባንክ ደረሰኝ ወይም ማረጋገጫ ቁጥር ያስገቡ!"
          } else {
            val (bank, acc) = bankOptions[selectedBankIndex]
            onConfirm(amt, bank, acc, refStr.trim(), noteStr.ifBlank { null })
          }
        },
        colors = ButtonDefaults.buttonColors(
          containerColor = HbCaramel,
          contentColor = HbFrothWhite
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.testTag("submit_bank_deposit_btn")
      ) {
        Text("ገቢውን መዝግብ", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("ተመለስ", color = GahwaTextMuted)
      }
    }
  )
}
