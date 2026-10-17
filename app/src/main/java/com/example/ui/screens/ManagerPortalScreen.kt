package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.analytics.RevenueAnalytics
import com.example.data.CloudSyncStatus
import com.example.model.CafeOrder
import com.example.model.HistoricalServedSection
import com.example.model.ManagerTab
import com.example.model.MenuItem
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.WaiterProfile
import com.example.ui.CafeViewModel
import com.example.ui.SoldItemMetric
import com.example.ui.charts.RechartsMiniVelocitySparkline
import com.example.ui.theme.GahwaAmberDisc
import com.example.ui.theme.GahwaBgDark
import com.example.ui.theme.GahwaCardBg
import com.example.ui.theme.GahwaCardInnerBg
import com.example.ui.theme.GahwaCoffeeVignette
import com.example.ui.theme.GahwaCreamDisc
import com.example.ui.theme.GahwaDialogBg
import com.example.ui.theme.GahwaGold
import com.example.ui.theme.GahwaGoldLight
import com.example.ui.theme.GahwaGoldPillBg
import com.example.ui.theme.GahwaGreenText
import com.example.ui.theme.GahwaRedText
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
fun ManagerPortalScreen(
  viewModel: CafeViewModel,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val currentTab by viewModel.currentManagerTab.collectAsState()
  val orders by viewModel.orders.collectAsState()
  val menuItems by viewModel.menuItems.collectAsState()
  val totalRevenue by viewModel.totalDailyRevenue.collectAsState()
  val waiters by viewModel.waiters.collectAsState()
  val syncStatus by viewModel.syncStatus.collectAsState()
  val syncMessage by viewModel.syncMessage.collectAsState()
  val connectedProjectId by viewModel.connectedProjectId.collectAsState()
  val isManagerAuthenticated by viewModel.isManagerAuthenticated.collectAsState()

  if (!isManagerAuthenticated) {
    ManagerPasscodeScreen(
      viewModel = viewModel,
      onNavigateBack = onNavigateBack,
      modifier = modifier
    )
    return
  }

  var showAddDialog by remember { mutableStateOf(false) }
  var showFirebaseDialog by remember { mutableStateOf(false) }
  val wifiSyncState by viewModel.wifiSyncState.collectAsState()
  val activeLowStockAlerts by viewModel.activeLowStockAlerts.collectAsState()
  var showWifiDialog by remember { mutableStateOf(false) }
  var editingItem by remember { mutableStateOf<MenuItem?>(null) }
  var waiterToChangePin by remember { mutableStateOf<WaiterProfile?>(null) }
  var waiterToRecognize by remember { mutableStateOf<WaiterProfile?>(null) }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  LaunchedEffect(Unit) {
    viewModel.realtimeLowStockAlerts.collect { alert ->
      snackbarHostState.showSnackbar(
        message = "አስቸኳይ የክምችት ማንቂያ: ${alert.itemName} ቀሪ ክምችት ${alert.currentStock} ${alert.unit} ብቻ ቀርቷል!",
        actionLabel = "እሺ",
        duration = androidx.compose.material3.SnackbarDuration.Long
      )
    }
  }

  val activeOrdersCount = orders.count { it.status != OrderStatus.SERVED }

  val handleBack: () -> Unit = {
    if (currentTab != ManagerTab.DAILY_REPORT) {
      viewModel.setManagerTab(ManagerTab.DAILY_REPORT)
    } else {
      viewModel.lockManagerPortal()
      onNavigateBack()
    }
  }

  BackHandler(onBack = handleBack)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(GahwaCoffeeVignette)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(top = 16.dp)
    ) {
      // Top Navigation Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        // Back Button
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(HbDarkRoast)
            .clickable(onClick = handleBack)
            .testTag("manager_back_button"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = HbWarmCream,
            modifier = Modifier.size(20.dp)
          )
        }

        // Center Title & Subtitle
        Column(
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(HbCaramel)
              .padding(horizontal = 14.dp, vertical = 4.dp)
          ) {
            Text(
              text = "የስራ አስኪያጅ ክፍል",
              color = HbFrothWhite,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.5.sp
            )
          }

          Spacer(modifier = Modifier.height(3.dp))

          Text(
            text = "የጋህዋ ካፌ አስተዳደር",
            color = HbDarkRoast,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          // WiFi Local Sync Status indicator
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(if (wifiSyncState.isConnected) Color(0xFFDCFCE7) else HbWarmCream)
              .border(1.dp, if (wifiSyncState.isConnected) Color(0xFF16A34A) else Color(0xFFDEC3A6), CircleShape)
              .clickable {
                showWifiDialog = true
              }
              .testTag("manager_wifi_status"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = if (wifiSyncState.isConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
              contentDescription = "WiFi Sync",
              tint = if (wifiSyncState.isConnected) Color(0xFF16A34A) else HbCaramel,
              modifier = Modifier.size(20.dp)
            )
          }

          // Firebase Sync Status indicator
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(HbWarmCream)
              .border(1.dp, Color(0xFFDEC3A6), CircleShape)
              .clickable {
                showFirebaseDialog = true
              }
              .testTag("manager_firebase_status"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.CloudDone,
              contentDescription = "Firebase Sync",
              tint = if (syncStatus == CloudSyncStatus.CONNECTED) Color(0xFF16A34A) else HbCaramel,
              modifier = Modifier.size(20.dp)
            )
          }

          // Lock Manager Portal Button
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(HbWarmCream)
              .border(1.dp, Color(0xFFDEC3A6), CircleShape)
              .clickable {
                viewModel.lockManagerPortal()
              }
              .testTag("manager_lock_button"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = "Lock Manager Portal",
              tint = HbCaramel,
              modifier = Modifier.size(19.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      if (activeLowStockAlerts.isNotEmpty()) {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("realtime_low_stock_alarm_banner"),
          colors = CardDefaults.cardColors(containerColor = Color(0xFF451A1A)),
          border = BorderStroke(1.5.dp, Color(0xFFDC2626)),
          shape = RoundedCornerShape(14.dp)
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth()
            ) {
              Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Alert",
                tint = Color(0xFFEF4444),
                modifier = Modifier.size(24.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "አስቸኳይ የክምችት ማንቂያ (Live Low Stock Alarm!)",
                  color = Color(0xFFFCA5A5),
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp
                )
                Text(
                  text = "${activeLowStockAlerts.size} ጥሬ ዕቃዎች ከገደብ በታች ወርደዋል - ወዲያውኑ ይሙሉ!",
                  color = Color(0xFFFECACA),
                  fontSize = 11.sp
                )
              }
              Button(
                onClick = { viewModel.setManagerTab(ManagerTab.STOCK_PROFIT) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
              ) {
                Text("ክምችት እይ / ሙላ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              activeLowStockAlerts.forEach { alert ->
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF2A1212))
                    .border(1.dp, Color(0xFF7F1D1D), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                  Text(
                    text = "${alert.itemName}: ",
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp
                  )
                  Text(
                    text = "${alert.currentStock} ${alert.unit} (ገደብ: ${alert.threshold})",
                    color = Color(0xFFF87171),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  IconButton(
                    onClick = { viewModel.dismissLowStockAlert(alert.id) },
                    modifier = Modifier.size(18.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Default.Close,
                      contentDescription = "Dismiss",
                      tint = Color(0xFFFCA5A5),
                      modifier = Modifier.size(12.dp)
                    )
                  }
                }
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
      }

      // Tabs Row (Screenshot 4: Daily Report, Live Queue (3), Menu (16), Monthly Graph)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        ManagerTabItem(
          title = "Daily Report",
          icon = Icons.Default.DateRange,
          isSelected = currentTab == ManagerTab.DAILY_REPORT,
          onClick = { viewModel.setManagerTab(ManagerTab.DAILY_REPORT) }
        )
        ManagerTabItem(
          title = "Live Queue ($activeOrdersCount)",
          icon = Icons.Default.Schedule,
          isSelected = currentTab == ManagerTab.LIVE_QUEUE,
          onClick = { viewModel.setManagerTab(ManagerTab.LIVE_QUEUE) }
        )
        ManagerTabItem(
          title = "Menu (${menuItems.size})",
          icon = Icons.Default.RestaurantMenu,
          isSelected = currentTab == ManagerTab.MENU,
          onClick = { viewModel.setManagerTab(ManagerTab.MENU) }
        )
        val lowOrOutCount = menuItems.count { it.isLowStock || it.isOutOfStock }
        val stockLabel = if (lowOrOutCount > 0) "Stock & Profit ($lowOrOutCount)" else "Stock & Profit"
        ManagerTabItem(
          title = stockLabel,
          icon = Icons.AutoMirrored.Filled.TrendingUp,
          isSelected = currentTab == ManagerTab.STOCK_PROFIT,
          onClick = { viewModel.setManagerTab(ManagerTab.STOCK_PROFIT) }
        )
        ManagerTabItem(
          title = "D3 & Recharts",
          icon = Icons.Default.ShowChart,
          isSelected = currentTab == ManagerTab.MONTHLY_GRAPH,
          onClick = { viewModel.setManagerTab(ManagerTab.MONTHLY_GRAPH) }
        )
        ManagerTabItem(
          title = "Security & Passwords",
          icon = Icons.Default.Lock,
          isSelected = currentTab == ManagerTab.SECURITY,
          onClick = { viewModel.setManagerTab(ManagerTab.SECURITY) }
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Tab Content Area
      when (currentTab) {
        ManagerTab.DAILY_REPORT -> {
          // SCREENSHOT 3: Daily Waiter Service Breakdown
          DailyReportTabContent(
            totalRevenue = totalRevenue,
            waiters = waiters,
            orders = orders,
            viewModel = viewModel,
            onRecognize = { waiter ->
              waiterToRecognize = waiter
            },
            onToggleStar = { waiter ->
              viewModel.toggleStarOfTheDay(waiter.id)
              val isNowStar = !waiter.isStarOfTheDay
              scope.launch {
                if (isNowStar) {
                  snackbarHostState.showSnackbar("${waiter.name} የቀኑ ምርጥ (Star of the Day) ሆነዋል!")
                } else {
                  snackbarHostState.showSnackbar("${waiter.name} የቀኑ ምርጥ ማዕረግ ተነስቷል")
                }
              }
            },
            onChangeWaiterPin = { waiter ->
              waiterToChangePin = waiter
            }
          )
        }
        ManagerTab.LIVE_QUEUE -> {
          LiveQueueTabContent(
            orders = orders,
            onUpdateStatus = { id, status -> viewModel.updateOrderStatus(id, status) }
          )
        }
        ManagerTab.MENU -> {
          // SCREENSHOT 4: Menu Catalog Management
          MenuCatalogTabContent(
            menuItems = menuItems,
            onAddNew = { showAddDialog = true },
            onEditItem = { item -> editingItem = item }
          )
        }
        ManagerTab.STOCK_PROFIT -> {
          StockAndProfitTabContent(
            viewModel = viewModel,
            menuItems = menuItems,
            orders = orders,
            snackbarHostState = snackbarHostState
          )
        }
        ManagerTab.MONTHLY_GRAPH -> {
          RevenueDashboardScreen(
            viewModel = viewModel,
            onNavigateBack = { viewModel.setManagerTab(ManagerTab.DAILY_REPORT) },
            isEmbeddedInManagerPortal = true
          )
        }
        ManagerTab.SECURITY -> {
          ManagerSecurityTabContent(
            viewModel = viewModel,
            snackbarHostState = snackbarHostState,
            onChangeWaiterPin = { waiter ->
              waiterToChangePin = waiter
            }
          )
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

  // Change Waiter PIN Dialog
  waiterToChangePin?.let { targetWaiter ->
    ChangeWaiterPinDialog(
      waiter = targetWaiter,
      onDismiss = { waiterToChangePin = null },
      onSavePin = { newPin ->
        val success = viewModel.updateWaiterPin(targetWaiter.id, newPin)
        if (success) {
          waiterToChangePin = null
          scope.launch {
            snackbarHostState.showSnackbar("የ${targetWaiter.name} PIN ወደ $newPin በተሳካ ሁኔታ ተቀይሯል!")
          }
        } else {
          scope.launch {
            snackbarHostState.showSnackbar("ስህተት: PIN መቀየር አልተቻለም። እባክዎ እንደገና ይሞክሩ።")
          }
        }
      },
      onResetPin = {
        val success = viewModel.resetWaiterPin(targetWaiter.id)
        if (success) {
          waiterToChangePin = null
          scope.launch {
            snackbarHostState.showSnackbar("የ${targetWaiter.name} PIN ወደ ነባሪ ተመልሷል!")
          }
        }
      }
    )
  }

  // Recognize Waiter Dialog
  waiterToRecognize?.let { targetWaiter ->
    RecognizeWaiterDialog(
      waiter = targetWaiter,
      onDismiss = { waiterToRecognize = null },
      onConfirm = { note ->
        viewModel.toggleRecognize(targetWaiter.id, note)
        waiterToRecognize = null
        scope.launch {
          snackbarHostState.showSnackbar("⭐ ለ${targetWaiter.name} ልዩ እውቅና ተሰጥቷል!")
        }
      },
      onRemove = {
        viewModel.toggleRecognize(targetWaiter.id, null)
        waiterToRecognize = null
        scope.launch {
          snackbarHostState.showSnackbar("ለ${targetWaiter.name} የተሰጠው እውቅና ተነስቷል")
        }
      }
    )
  }

  // Add Item Dialog
  if (showAddDialog) {
    AddMenuItemDialog(
      onDismiss = { showAddDialog = false },
      onConfirm = { name, category, price, desc ->
        viewModel.addNewMenuItem(name, category, price, desc)
        showAddDialog = false
        scope.launch {
          snackbarHostState.showSnackbar("Item added to catalog and synced!")
        }
      }
    )
  }

  // Edit Item Dialog
  editingItem?.let { item ->
    EditMenuItemDialog(
      item = item,
      onDismiss = { editingItem = null },
      onConfirm = { name, category, price, desc ->
        viewModel.updateMenuItem(item.id, name, category, price, desc)
        editingItem = null
        scope.launch {
          snackbarHostState.showSnackbar("Item updated and synced!")
        }
      }
    )
  }

  // Firebase Cloud Firestore Sync Dialog
  if (showFirebaseDialog) {
    FirebaseSyncDialog(
      viewModel = viewModel,
      syncStatus = syncStatus,
      syncMessage = syncMessage,
      connectedProjectId = connectedProjectId,
      onDismiss = { showFirebaseDialog = false },
      onShowMessage = { msg ->
        scope.launch {
          snackbarHostState.showSnackbar(msg)
        }
      }
    )
  }

  // WiFi Local Network Sync Dialog
  if (showWifiDialog) {
    WifiSyncDialog(
      viewModel = viewModel,
      onDismiss = { showWifiDialog = false },
      onOpenCloudSync = {
        showWifiDialog = false
        showFirebaseDialog = true
      }
    )
  }
}

@Composable
private fun ManagerTabItem(
  title: String,
  icon: ImageVector,
  isSelected: Boolean,
  onClick: () -> Unit
) {
  val textColor = if (isSelected) HbDarkRoast else Color(0xFF7A4A2B)
  val bottomBorderColor = if (isSelected) HbCaramel else Color.Transparent

  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = textColor,
        modifier = Modifier.size(16.dp)
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = title,
        color = textColor,
        fontSize = 13.5.sp,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    Box(
      modifier = Modifier
        .width(if (isSelected) 40.dp else 0.dp)
        .height(2.5.dp)
        .background(bottomBorderColor, RoundedCornerShape(2.dp))
    )
  }
}

// -------------------------------------------------------------
// SCREENSHOT 3: Daily Report Tab Content
// -------------------------------------------------------------
@Composable
private fun DailyReportTabContent(
  totalRevenue: Double,
  waiters: List<WaiterProfile>,
  orders: List<CafeOrder>,
  viewModel: CafeViewModel,
  onRecognize: (WaiterProfile) -> Unit,
  onToggleStar: (WaiterProfile) -> Unit,
  onChangeWaiterPin: (WaiterProfile) -> Unit
) {
  // The daily report strictly updates only after cashier verifies payments
  val verifiedOrders = orders.filter { it.cashierVerified }
  val totalOrdersVerified = verifiedOrders.size
  val unverifiedServedCount = orders.count { !it.cashierVerified && it.status == OrderStatus.SERVED }
  val topWaiter = waiters.maxByOrNull { w ->
    verifiedOrders.filter { it.waiterName.equals(w.name, ignoreCase = true) }.sumOf { it.total }
  } ?: waiters.firstOrNull() ?: waiters.first()

  // Dynamic category sales from all cashier-verified orders
  var foodRevenue = 0.0
  var coffeeRevenue = 0.0
  var juiceRevenue = 0.0
  var otherRevenue = 0.0

  verifiedOrders.forEach { order ->
    order.items.forEach { item ->
      val n = item.name.lowercase()
      val itemTotal = item.unitPrice * item.quantity
      when {
        n.contains("coffee") || n.contains("buna") || n.contains("tea") || n.contains("shai") -> coffeeRevenue += itemTotal
        n.contains("juice") || n.contains("spris") || n.contains("smoothie") -> juiceRevenue += itemTotal
        n.contains("wat") || n.contains("tibs") || n.contains("injera") || n.contains("kitfo") || n.contains("firfir") || n.contains("platter") -> foodRevenue += itemTotal
        else -> otherRevenue += itemTotal
      }
    }
  }

  val totalCatRev = (foodRevenue + coffeeRevenue + juiceRevenue + otherRevenue).coerceAtLeast(0.0)

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Optional notice when served orders are awaiting cashier payment verification
    if (unverifiedServedCount > 0) {
      item {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color(0xFF2E1C12)),
          border = BorderStroke(1.dp, Color(0xFFD97706)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.Schedule,
              contentDescription = "Pending cashier verification",
              tint = Color(0xFFFBBF24),
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "$unverifiedServedCount ትዕዛዞች በካሼር ክፍያ ማረጋገጫ በመጠባበቅ ላይ",
                color = Color(0xFFFBBF24),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "ካሼሩ ክፍያ ሲያረጋግጥ የዕለት ሪፖርትና D3 ቻርት ወዲያውኑ ይዘምናሉ። (Updates upon cashier verification)",
                color = HbWarmCream.copy(alpha = 0.85f),
                fontSize = 11.sp
              )
            }
          }
        }
      }
    }

    // 1. REVENUE HEADER CARD (#5E2A12 - Deep Roast Card)
    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = HbDarkRoast),
        border = BorderStroke(1.dp, Color(0xFF431D0C)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(22.dp)
        ) {
          Text(
            text = "TODAY'S TOTAL REVENUE (በካሼር የተረጋገጠ)",
            color = HbWarmCream,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
          )

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = "${totalRevenue.toInt()} ETB",
            color = HbFrothWhite,
            fontSize = 38.sp,
            fontWeight = FontWeight.ExtraBold
          )

          Spacer(modifier = Modifier.height(8.dp))

          Row(
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.TrendingUp,
              contentDescription = "Trending Up",
              tint = HbCaramel,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (totalOrdersVerified > 0) "በካሼር የተረጋገጡ ክፍያዎች (Updated after cashier verifies payment)" else "ካሼሩ ክፍያ እስኪያረጋግጥ ይጠብቃል (Awaiting cashier verified payments)",
              color = HbWarmCream,
              fontSize = 13.sp
            )
          }

          Spacer(modifier = Modifier.height(18.dp))

          // Operational metrics row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            DailyMetricPill(label = "VERIFIED ORDERS", value = "$totalOrdersVerified Orders")
            DailyMetricPill(label = "STAFF ON SHIFT", value = "${waiters.size} Waiters")
            val topRev = verifiedOrders.filter { it.waiterName.equals(topWaiter.name, ignoreCase = true) }.sumOf { it.total }
            DailyMetricPill(
              label = "TOP WAITER",
              value = if (topRev > 0) "${topWaiter.name} (${topRev.toInt()} ETB)" else "${topWaiter.name} (0 ETB)"
            )
          }
        }
      }
    }

    // 2. TODAY'S SALES BY CATEGORY BREAKDOWN
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Text(
            text = "TODAY'S CATEGORY SALES",
            color = GahwaTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
          )

          Spacer(modifier = Modifier.height(12.dp))

          // Multi-color segmented distribution bar
          if (totalCatRev > 0.0) {
            val fWeight = (foodRevenue / totalCatRev).toFloat().coerceAtLeast(0.01f)
            val cWeight = (coffeeRevenue / totalCatRev).toFloat().coerceAtLeast(0.01f)
            val jWeight = (juiceRevenue / totalCatRev).toFloat().coerceAtLeast(0.01f)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
            ) {
              if (foodRevenue > 0) {
                Box(
                  modifier = Modifier
                    .weight(fWeight)
                    .fillMaxSize()
                    .background(Color(0xFFE25822))
                )
                Spacer(modifier = Modifier.width(2.dp))
              }
              if (coffeeRevenue > 0) {
                Box(
                  modifier = Modifier
                    .weight(cWeight)
                    .fillMaxSize()
                    .background(GahwaGold)
                )
                Spacer(modifier = Modifier.width(2.dp))
              }
              if (juiceRevenue > 0) {
                Box(
                  modifier = Modifier
                    .weight(jWeight)
                    .fillMaxSize()
                    .background(Color(0xFF10B981))
                )
              }
            }
          } else {
            // Muted track indicating ready
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF382318))
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            CategoryLegendItem(color = Color(0xFFE25822), title = "Food & Tibs", amount = "${foodRevenue.toInt()} ETB")
            CategoryLegendItem(color = GahwaGold, title = "Buna & Coffee", amount = "${coffeeRevenue.toInt()} ETB")
            CategoryLegendItem(color = Color(0xFF10B981), title = "Juices & Spris", amount = "${juiceRevenue.toInt()} ETB")
          }
        }
      }
    }

    // 3. HOURLY SALES VELOCITY (D3 & RECHARTS) - Updates after cashier verifies payments
    item {
      val hourlyPoints = remember(orders) {
        RevenueAnalytics.calculateHourlyTrend(orders.filter { it.cashierVerified })
      }
      RechartsMiniVelocitySparkline(
        points = hourlyPoints,
        onExpandFullDashboard = {
          viewModel.setManagerTab(ManagerTab.MONTHLY_GRAPH)
        }
      )
    }

    // 4. WAITERS SERVICE BREAKDOWN LIST (Matching Screenshot 3 - Verified Payments)
    waiters.forEach { waiter ->
      val waiterVerifiedOrders = verifiedOrders.filter { it.waiterName.equals(waiter.name, ignoreCase = true) }
      val dynamicSections = waiterVerifiedOrders.map { order ->
        val methodLabel = order.cashierVerificationMethod?.amharic ?: (if (order.paymentMethod == PaymentMethod.CASH) "ጥሬ ገንዘብ" else "ባንክ/ቴሌብር")
        HistoricalServedSection(
          tableTitle = "Table ${order.tableNumber} (${order.tableLocation}) • $methodLabel ተረጋግጧል",
          amount = order.total,
          itemsSummary = order.items.map { "• ${it.quantity}x ${it.name} (${(it.unitPrice * it.quantity).toInt()} ETB)" }
        )
      }

      val liveRevenue = waiterVerifiedOrders.sumOf { it.total }
      val liveOrdersCount = waiterVerifiedOrders.size

      item(key = waiter.id) {
        WaiterServiceBreakdownCard(
          waiter = waiter.copy(revenueGenerated = liveRevenue, ordersServedToday = liveOrdersCount),
          sections = dynamicSections,
          onRecognize = { onRecognize(waiter) },
          onToggleStar = { onToggleStar(waiter) },
          onChangePin = { onChangeWaiterPin(waiter) }
        )
      }
    }

    item {
      Spacer(modifier = Modifier.height(30.dp))
    }
  }
}

@Composable
private fun DailyMetricPill(label: String, value: String) {
  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(10.dp))
      .background(Color(0xFF431D0C))
      .border(1.dp, Color(0xFF7C3818), RoundedCornerShape(10.dp))
      .padding(horizontal = 10.dp, vertical = 8.dp)
  ) {
    Text(
      text = label,
      color = HbWarmCream,
      fontSize = 9.sp,
      fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = value,
      color = HbFrothWhite,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.SemiBold
    )
  }
}

@Composable
private fun CategoryLegendItem(color: Color, title: String, amount: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(9.dp)
        .clip(CircleShape)
        .background(color)
    )
    Spacer(modifier = Modifier.width(6.dp))
    Column {
      Text(text = title, color = GahwaTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
      Text(text = amount, color = GahwaTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun WaiterServiceBreakdownCard(
  waiter: WaiterProfile,
  sections: List<HistoricalServedSection>,
  onRecognize: () -> Unit,
  onToggleStar: () -> Unit,
  onChangePin: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp)
    ) {
      // Header: Avatar, Name, Orders count, Revenue
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          // Gold Circular Avatar with Initial
          Box(
            modifier = Modifier
              .size(46.dp)
              .clip(CircleShape)
              .background(GahwaGold),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = waiter.initial,
              color = Color(0xFF1E120B),
              fontSize = 20.sp,
              fontWeight = FontWeight.Bold
            )
          }

          Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = waiter.name,
                color = GahwaTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
              )
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(GahwaGold.copy(alpha = 0.2f))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text(
                  text = waiter.section,
                  color = GahwaGold,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
            Text(
              text = "${waiter.ordersServedToday} orders served today • ክፍል: ${waiter.section}",
              color = GahwaTextSecondary,
              fontSize = 12.sp
            )
          }
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "REVENUE",
            color = GahwaTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
          )
          Text(
            text = "${waiter.revenueGenerated.toInt()} ETB",
            color = GahwaGold,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Section label: ITEMS SERVED & TABLES
      Text(
        text = "ITEMS SERVED & TABLES",
        color = GahwaTextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp
      )

      Spacer(modifier = Modifier.height(10.dp))

      // Subcards for each table served
      if (sections.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(HbWarmCream)
            .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(12.dp))
            .padding(14.dp)
        ) {
          Text(
            text = "No orders served yet today • Ready for tables",
            color = GahwaTextMuted,
            fontSize = 12.5.sp
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          sections.forEach { section ->
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(HbWarmCream)
                .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(12.dp))
                .padding(14.dp)
            ) {
              Column {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = section.tableTitle,
                    color = GahwaTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = "${section.amount.toInt()} ETB",
                    color = GahwaGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                  )
                }

                Spacer(modifier = Modifier.height(6.dp))

                section.itemsSummary.forEach { itemText ->
                  Text(
                    text = itemText,
                    color = GahwaTextSecondary,
                    fontSize = 12.5.sp
                  )
                }
              }
            }
          }
        }
      }

      // Honors status badges (if awarded)
      if (waiter.isStarOfTheDay || waiter.isRecognized) {
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          if (waiter.isStarOfTheDay) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFEF3C7))
                .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.Star,
                  contentDescription = null,
                  tint = Color(0xFFD97706),
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                  Text(
                    text = "የቀኑ ምርጥ አስተናጋጅ (Star of the Day)",
                    color = Color(0xFF92400E),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                  )
                  val starTime = waiter.formattedStarTime()
                  if (starTime.isNotEmpty()) {
                    Text(
                      text = "የተሸለመበት: $starTime",
                      color = Color(0xFFB45309),
                      fontSize = 11.sp
                    )
                  }
                }
              }
            }
          }
          if (waiter.isRecognized) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFEDE9FE))
                .border(1.dp, Color(0xFF8B5CF6), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.Star,
                  contentDescription = null,
                  tint = Color(0xFF7C3AED),
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                  Text(
                    text = "የስራ አስኪያጅ ልዩ እውቅና (Manager Recognition)",
                    color = Color(0xFF5B21B6),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                  )
                  val note = waiter.recognitionNote
                  if (!note.isNullOrBlank()) {
                    Text(
                      text = "\"$note\"",
                      color = Color(0xFF6D28D9),
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Medium
                    )
                  }
                  val recTime = waiter.formattedRecognizedTime()
                  if (recTime.isNotEmpty()) {
                    Text(
                      text = "የተሰጠበት: $recTime",
                      color = Color(0xFF7C3AED),
                      fontSize = 10.5.sp
                    )
                  }
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Action Buttons at bottom of card
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // Star of the Day button
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(if (waiter.isStarOfTheDay) Color(0xFFF59E0B) else HbWarmCream)
            .border(1.dp, if (waiter.isStarOfTheDay) Color(0xFFB45309) else Color(0xFFDEC3A6), RoundedCornerShape(20.dp))
            .clickable { onToggleStar() }
            .padding(vertical = 8.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = if (waiter.isStarOfTheDay) "Star (ንቁ)" else "Star አድርግ",
            color = if (waiter.isStarOfTheDay) HbFrothWhite else HbDarkRoast,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          )
        }

        // Recognize Button
        Box(
          modifier = Modifier
            .weight(1.1f)
            .clip(RoundedCornerShape(20.dp))
            .background(if (waiter.isRecognized) Color(0xFF7C3AED) else HbCaramel)
            .clickable { onRecognize() }
            .padding(vertical = 8.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Star,
              contentDescription = null,
              tint = HbFrothWhite,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = if (waiter.isRecognized) "እውቅና ተሰጥቷል" else "Recognize",
              color = HbFrothWhite,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }

        // Change PIN button
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(HbDarkRoast)
            .clickable { onChangePin() }
            .padding(vertical = 8.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = null,
              tint = HbWarmCream,
              modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = "PIN ቀይር",
              color = HbWarmCream,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }
  }
}

// -------------------------------------------------------------
// SCREENSHOT 4: Menu Catalog Management Tab
// -------------------------------------------------------------
@Composable
private fun MenuCatalogTabContent(
  menuItems: List<MenuItem>,
  onAddNew: () -> Unit,
  onEditItem: (MenuItem) -> Unit
) {
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Header Row: "Menu Catalog Management" and "+ Add Item" (Screenshot 4)
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Menu Catalog Management",
          color = GahwaTextPrimary,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold
        )

        Button(
          onClick = onAddNew,
          colors = ButtonDefaults.buttonColors(
            containerColor = GahwaGold,
            contentColor = Color(0xFF1E120B)
          ),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.testTag("add_item_catalog_button")
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = "Add",
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Add Item",
              fontWeight = FontWeight.Bold,
              fontSize = 13.5.sp
            )
          }
        }
      }
    }

    // List of Menu Items (Screenshot 4)
    items(menuItems) { item ->
      MenuCatalogItemCard(
        item = item,
        onEdit = { onEditItem(item) }
      )
    }

    item {
      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
private fun MenuCatalogItemCard(
  item: MenuItem,
  onEdit: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      // Food/Drink Visual Thumbnail (Screenshot 4 left)
      val iconVector = when {
        item.category.contains("Coffee", ignoreCase = true) -> Icons.Default.LocalCafe
        item.category.contains("Drink", ignoreCase = true) || item.category.contains("Beverage", ignoreCase = true) -> Icons.Default.LocalBar
        item.category.contains("Breakfast", ignoreCase = true) || item.category.contains("Snack", ignoreCase = true) -> Icons.Default.Fastfood
        else -> Icons.Default.Restaurant
      }

      Box(
        modifier = Modifier
          .size(56.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(HbWarmCream)
          .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = iconVector,
          contentDescription = null,
          tint = HbCaramel,
          modifier = Modifier.size(28.dp)
        )
      }

      Spacer(modifier = Modifier.width(14.dp))

      // Middle Column: Title, Price & Category, Description
      Column(
        modifier = Modifier.weight(1f)
      ) {
        Text(
          text = item.name,
          color = GahwaTextPrimary,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(3.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "${item.price.toInt()} ETB",
            color = HbCaramel,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = " • ${item.category}",
            color = GahwaTextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
          text = item.description,
          color = GahwaTextMuted,
          fontSize = 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Spacer(modifier = Modifier.width(10.dp))

      // Edit Button (Screenshot 4 right: clean circle with caramel pencil)
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(CircleShape)
          .background(HbWarmCream)
          .border(1.dp, Color(0xFFDEC3A6), CircleShape)
          .clickable { onEdit() }
          .testTag("edit_menu_item_${item.id}"),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Edit,
          contentDescription = "Edit Item",
          tint = HbCaramel,
          modifier = Modifier.size(18.dp)
        )
      }
    }
  }
}

// -------------------------------------------------------------
// Live Queue Tab Content
// -------------------------------------------------------------
@Composable
private fun LiveQueueTabContent(
  orders: List<CafeOrder>,
  onUpdateStatus: (String, OrderStatus) -> Unit
) {
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    items(orders) { order ->
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .background(GahwaGold),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "T${order.tableNumber}",
                  color = Color(0xFF1E120B),
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = "Order #${order.orderNumber}",
                    color = GahwaTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                  )
                  if (order.isTakeaway) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(GahwaGold.copy(alpha = 0.2f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                      Text(
                        text = "Takeaway (ፓኬጅ)",
                        color = GahwaGold,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                      )
                    }
                  }
                }
                Text(
                  text = "${order.waiterName} • ${order.tableLocation}",
                  color = GahwaTextSecondary,
                  fontSize = 12.sp
                )
              }
            }

            // Status Badge
            val statusColor = when (order.status) {
              OrderStatus.PREPARING -> GahwaGold
              OrderStatus.READY -> GahwaGreenText
              OrderStatus.SERVED -> GahwaTextMuted
            }
            Text(
              text = order.status.label,
              color = statusColor,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          order.items.forEach { item ->
            Text(
              text = "• ${item.quantity}x ${item.name} (${(item.quantity * item.unitPrice).toInt()} ETB)",
              color = GahwaTextSecondary,
              fontSize = 13.sp
            )
          }

          if (order.isTakeaway && order.takeawayFee > 0) {
            Text(
              text = "• Takeaway packaging (ፓኬጅ ክፍያ) (+${order.takeawayFee.toInt()} ETB)",
              color = GahwaGold,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.SemiBold
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Total: ${order.total.toInt()} ETB",
              color = GahwaGold,
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              if (order.status == OrderStatus.PREPARING) {
                Button(
                  onClick = { onUpdateStatus(order.id, OrderStatus.READY) },
                  colors = ButtonDefaults.buttonColors(containerColor = GahwaGold),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Text("Mark Ready", color = Color(0xFF1E120B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
              } else if (order.status == OrderStatus.READY) {
                Button(
                  onClick = { onUpdateStatus(order.id, OrderStatus.SERVED) },
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF183925)),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Text("Mark Served", color = GahwaGreenText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
// Monthly Graph & Analytics Tab Content (with Canvas Pie Chart)
// -------------------------------------------------------------
private data class AnalyticsPieSlice(
  val label: String,
  val value: Double,
  val color: Color,
  val percentageText: String,
  val subtext: String
)

@Composable
private fun MonthlyGraphTabContent(
  totalRevenue: Double,
  waiters: List<WaiterProfile>,
  orders: List<CafeOrder>,
  menuItems: List<MenuItem>
) {
  var selectedMonth by remember { mutableStateOf("Current Month") }
  var selectedChartPeriod by remember { mutableStateOf("Weekly") }
  var selectedPieMode by remember { mutableStateOf("Category") }
  var selectedPieSliceIndex by remember { mutableStateOf<Int?>(null) }
  var selectedBarIndex by remember { mutableStateOf<Int?>(3) } // default week 4 (current)

  val servedOrders = remember(orders, selectedMonth) {
    if (selectedMonth == "Previous Month") {
      emptyList()
    } else {
      orders.filter { it.cashierVerified }
    }
  }

  val monthlyRevenue = servedOrders.sumOf { it.total }
  val totalOrdersCount = servedOrders.size
  val avgCheck = if (totalOrdersCount > 0) (monthlyRevenue / totalOrdersCount).toInt() else 0

  // Category sales breakdown
  var foodRevenue = 0.0
  var coffeeRevenue = 0.0
  var juiceRevenue = 0.0
  var snackRevenue = 0.0

  servedOrders.forEach { order ->
    order.items.forEach { item ->
      val n = item.name.lowercase()
      val itemTotal = item.unitPrice * item.quantity
      when {
        n.contains("coffee") || n.contains("buna") || n.contains("tea") || n.contains("shai") -> coffeeRevenue += itemTotal
        n.contains("juice") || n.contains("spris") || n.contains("smoothie") -> juiceRevenue += itemTotal
        n.contains("wat") || n.contains("tibs") || n.contains("injera") || n.contains("kitfo") || n.contains("firfir") || n.contains("platter") -> foodRevenue += itemTotal
        else -> snackRevenue += itemTotal
      }
    }
  }

  val categorySlices = remember(monthlyRevenue, foodRevenue, coffeeRevenue, juiceRevenue, snackRevenue) {
    if (monthlyRevenue > 0.0) {
      listOf(
        AnalyticsPieSlice(
          label = "Traditional Food & Tibs",
          value = foodRevenue,
          color = Color(0xFFE25822),
          percentageText = "${((foodRevenue / monthlyRevenue) * 100).toInt()}%",
          subtext = "${foodRevenue.toInt()} ETB"
        ),
        AnalyticsPieSlice(
          label = "Buna & Traditional Coffee",
          value = coffeeRevenue,
          color = GahwaGold,
          percentageText = "${((coffeeRevenue / monthlyRevenue) * 100).toInt()}%",
          subtext = "${coffeeRevenue.toInt()} ETB"
        ),
        AnalyticsPieSlice(
          label = "Fresh Juices & Spris",
          value = juiceRevenue,
          color = Color(0xFF10B981),
          percentageText = "${((juiceRevenue / monthlyRevenue) * 100).toInt()}%",
          subtext = "${juiceRevenue.toInt()} ETB"
        ),
        AnalyticsPieSlice(
          label = "Breakfast & Snacks",
          value = snackRevenue,
          color = Color(0xFFD97706),
          percentageText = "${((snackRevenue / monthlyRevenue) * 100).toInt()}%",
          subtext = "${snackRevenue.toInt()} ETB"
        )
      )
    } else {
      listOf(
        AnalyticsPieSlice("Traditional Food & Tibs", 0.0, Color(0xFFE25822), "0%", "0 ETB"),
        AnalyticsPieSlice("Buna & Traditional Coffee", 0.0, GahwaGold, "0%", "0 ETB"),
        AnalyticsPieSlice("Fresh Juices & Spris", 0.0, Color(0xFF10B981), "0%", "0 ETB"),
        AnalyticsPieSlice("Breakfast & Snacks", 0.0, Color(0xFFD97706), "0%", "0 ETB")
      )
    }
  }

  val waiterSlices = remember(monthlyRevenue, servedOrders, waiters) {
    val waiterColors = listOf(
      GahwaGold,
      Color(0xFFE25822),
      Color(0xFF3B82F6),
      Color(0xFF10B981),
      Color(0xFFA855F7)
    )
    waiters.mapIndexed { index, waiter ->
      val wRevenue = servedOrders.filter { it.waiterName.equals(waiter.name, ignoreCase = true) }.sumOf { it.total }
      val pct = if (monthlyRevenue > 0.0) ((wRevenue / monthlyRevenue) * 100).toInt() else 0
      AnalyticsPieSlice(
        label = waiter.name,
        value = wRevenue,
        color = waiterColors.getOrElse(index) { GahwaGold },
        percentageText = "$pct%",
        subtext = "${wRevenue.toInt()} ETB"
      )
    }
  }

  val activeSlices = if (selectedPieMode == "Category") categorySlices else waiterSlices
  val currentSlice = selectedPieSliceIndex?.let { activeSlices.getOrNull(it) }

  // Mostly sold items calculations
  val mostlySoldItems: List<SoldItemMetric> = remember(servedOrders, menuItems) {
    val map = mutableMapOf<String, Pair<String, Int>>()
    val revMap = mutableMapOf<String, Double>()
    servedOrders.forEach { order ->
      order.items.forEach { item ->
        val cat = menuItems.find { it.name.equals(item.name, ignoreCase = true) }?.category ?: "Delicacy"
        val curr = map[item.name]?.second ?: 0
        map[item.name] = Pair(cat, curr + item.quantity)
        revMap[item.name] = (revMap[item.name] ?: 0.0) + (item.unitPrice * item.quantity)
      }
    }
    map.entries.map { (name, pair) ->
      SoldItemMetric(
        menuItemId = name,
        name = name,
        category = pair.first,
        quantitySold = pair.second,
        totalRevenue = revMap[name] ?: 0.0
      )
    }.sortedByDescending { it.quantitySold }
  }

  val totalUnitsSold = mostlySoldItems.sumOf { it.quantitySold }

  // Weekly data bars
  val weeklyData = listOf(
    Pair("Week 1", 0.0),
    Pair("Week 2", 0.0),
    Pair("Week 3", 0.0),
    Pair("Week 4 (Now)", monthlyRevenue)
  )

  val monthlyData = listOf(
    Pair("Jul", 0.0),
    Pair("Aug", 0.0),
    Pair("Sep (Now)", monthlyRevenue)
  )

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Month Selector Chips
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        listOf("Current Month", "Previous Month", "All-Time").forEach { monthName ->
          val isSelected = selectedMonth == monthName
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(if (isSelected) GahwaGold else Color(0xFF261810))
              .clickable {
                selectedMonth = monthName
                selectedPieSliceIndex = null
              }
              .padding(horizontal = 14.dp, vertical = 8.dp)
          ) {
            Text(
              text = monthName,
              color = if (isSelected) Color(0xFF1E120B) else GahwaTextSecondary,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }

    // 1. MONTHLY OVERVIEW KPI CARD
    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "${selectedMonth.uppercase()} REVENUE PERFORMANCE",
                color = GahwaTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "${monthlyRevenue.toInt()} ETB",
                color = GahwaGold,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold
              )
            }

            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF183925))
                .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Text(
                text = if (monthlyRevenue > 0) "Live Synced" else "Ready",
                color = Color(0xFF4ADE80),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // 3-metric row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1C110A))
                .padding(10.dp)
            ) {
              Column {
                Text("ORDERS SERVED", color = GahwaTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(3.dp))
                Text("$totalOrdersCount Orders", color = GahwaTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }

            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1C110A))
                .padding(10.dp)
            ) {
              Column {
                Text("STAFF ACTIVE", color = GahwaTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(3.dp))
                Text("${waiters.size} Waiters", color = GahwaGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }

            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1C110A))
                .padding(10.dp)
            ) {
              Column {
                Text("AVG CHECK", color = GahwaTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(3.dp))
                Text("$avgCheck ETB", color = GahwaTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }

    // 2. MONTHLY REVENUE BAR CHART
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "Revenue Trends",
                color = GahwaTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = if (selectedChartPeriod == "Weekly") "Weekly breakdown for current month" else "Historical trajectory",
                color = GahwaTextSecondary,
                fontSize = 11.5.sp
              )
            }

            // Period Toggle Pills
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1C110A))
                .padding(3.dp)
            ) {
              listOf("Weekly", "Monthly").forEach { period ->
                val isSelected = selectedChartPeriod == period
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isSelected) GahwaGold else Color.Transparent)
                    .clickable {
                      selectedChartPeriod = period
                      selectedBarIndex = if (period == "Weekly") 3 else 2
                    }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                  Text(
                    text = period,
                    color = if (isSelected) Color(0xFF1E120B) else GahwaTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(20.dp))

          // Bars display
          val activeBarData = if (selectedChartPeriod == "Weekly") weeklyData else monthlyData
          val maxVal = activeBarData.maxOf { it.second }.toFloat().coerceAtLeast(1f)

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(130.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
          ) {
            activeBarData.forEachIndexed { index, (period, amount) ->
              val barFraction = if (amount > 0) (amount.toFloat() / maxVal).coerceIn(0.25f, 1f) else 0.08f
              val isSelected = selectedBarIndex == index

              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier
                  .clickable { selectedBarIndex = index }
                  .padding(horizontal = 2.dp)
              ) {
                Box(
                  modifier = Modifier
                    .width(36.dp)
                    .height((100 * barFraction).dp)
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    .background(if (isSelected && amount > 0) GahwaGold else if (amount > 0) Color(0xFFE25822) else Color(0xFF382318))
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                  text = period,
                  color = if (isSelected) GahwaGold else GahwaTextMuted,
                  fontSize = 10.sp,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "• Tap bar to inspect period",
              color = GahwaTextMuted,
              fontSize = 11.sp
            )
            selectedBarIndex?.let { idx ->
              activeBarData.getOrNull(idx)?.let { (period, amount) ->
                Text(
                  text = "$period: ${amount.toInt()} ETB",
                  color = GahwaGold,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }
      }
    }

    // 3. PIE CHART FOR MONTHLY INCOME
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "Monthly Income Breakdown",
                color = GahwaTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Interactive revenue share pie chart",
                color = GahwaTextSecondary,
                fontSize = 11.5.sp
              )
            }

            // Category vs Waiter Toggle
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1C110A))
                .padding(3.dp)
            ) {
              listOf("Category", "Waiters").forEach { mode ->
                val isSelected = selectedPieMode == mode
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isSelected) GahwaGold else Color.Transparent)
                    .clickable {
                      selectedPieMode = mode
                      selectedPieSliceIndex = null
                    }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                  Text(
                    text = mode,
                    color = if (isSelected) Color(0xFF1E120B) else GahwaTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Donut Pie Chart Canvas
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(210.dp),
            contentAlignment = Alignment.Center
          ) {
            Canvas(modifier = Modifier.size(190.dp)) {
              val diameter = size.minDimension
              val strokeWidth = 30.dp.toPx()
              val arcSize = Size(diameter - strokeWidth, diameter - strokeWidth)
              val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

              val totalVal = activeSlices.sumOf { it.value }.toFloat()

              if (totalVal <= 0f) {
                // Empty state ring
                drawArc(
                  color = Color(0xFF382318),
                  startAngle = 0f,
                  sweepAngle = 360f,
                  useCenter = false,
                  topLeft = topLeft,
                  size = arcSize,
                  style = Stroke(width = strokeWidth)
                )
              } else {
                var startAngle = -90f
                activeSlices.forEachIndexed { index, slice ->
                  val sweepAngle = ((slice.value.toFloat() / totalVal) * 360f).coerceAtLeast(0f)
                  if (sweepAngle > 0f) {
                    val isSelected = selectedPieSliceIndex == index
                    val currentStroke = if (isSelected) strokeWidth * 1.25f else strokeWidth

                    drawArc(
                      color = slice.color,
                      startAngle = startAngle + 1f,
                      sweepAngle = (sweepAngle - 2f).coerceAtLeast(1f),
                      useCenter = false,
                      topLeft = topLeft,
                      size = arcSize,
                      style = Stroke(width = currentStroke, cap = StrokeCap.Round)
                    )
                  }
                  startAngle += sweepAngle
                }
              }
            }

            // Center Content
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
              modifier = Modifier.padding(horizontal = 30.dp)
            ) {
              Text(
                text = currentSlice?.label ?: if (selectedPieMode == "Category") "Monthly Sales" else "Staff Share",
                color = GahwaTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = currentSlice?.subtext ?: "${monthlyRevenue.toInt()} ETB",
                color = GahwaGold,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
              )
              Text(
                text = currentSlice?.percentageText ?: if (monthlyRevenue > 0) "100%" else "0 Orders",
                color = GahwaGoldLight,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Interactive Legend
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            activeSlices.forEachIndexed { index, slice ->
              val isSelected = selectedPieSliceIndex == index
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (isSelected) Color(0xFF382315) else Color(0xFF1C110A))
                  .clickable {
                    selectedPieSliceIndex = if (isSelected) null else index
                  }
                  .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f)
                ) {
                  Box(
                    modifier = Modifier
                      .size(10.dp)
                      .clip(CircleShape)
                      .background(slice.color)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = slice.label,
                    color = GahwaTextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = slice.subtext,
                    color = GahwaGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .background(Color(0xFF2E1C13))
                      .padding(horizontal = 6.dp, vertical = 2.dp)
                  ) {
                    Text(
                      text = slice.percentageText,
                      color = GahwaTextSecondary,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // 4. MOSTLY SOLD ITEMS FOR EACH MONTH (Requested Feature)
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "Top-Selling Items This Month",
                color = GahwaTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Ranked dynamically by total units sold",
                color = GahwaTextSecondary,
                fontSize = 11.5.sp
              )
            }

            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF382315))
                .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
              Text(
                text = "$totalUnitsSold items sold",
                color = GahwaGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          if (mostlySoldItems.isEmpty()) {
            // Elegant Empty state
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1C110A))
                .padding(20.dp),
              contentAlignment = Alignment.Center
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Default.RestaurantMenu,
                  contentDescription = "No Sold Items",
                  tint = GahwaGoldLight,
                  modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "No Items Sold Yet This Month",
                  color = GahwaTextPrimary,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Orders served by waiters will automatically populate this leaderboard with real-time rankings.",
                  color = GahwaTextMuted,
                  fontSize = 11.5.sp,
                  textAlign = TextAlign.Center
                )
              }
            }
          } else {
            // Top #1 Spotlight Hero Card
            val topItem = mostlySoldItems.first()
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF332014))
                .padding(14.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .size(38.dp)
                      .clip(CircleShape)
                      .background(GahwaGold),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = Icons.Default.Star,
                      contentDescription = "Most sold item",
                      tint = Color.White,
                      modifier = Modifier.size(20.dp)
                    )
                  }

                  Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text(
                        text = "MOST SOLD ITEM",
                        color = GahwaGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                      )
                    }
                    Text(
                      text = topItem.name,
                      color = GahwaTextPrimary,
                      fontSize = 14.sp,
                      fontWeight = FontWeight.Bold
                    )
                    Text(
                      text = "${topItem.category} • ${topItem.quantitySold} orders served",
                      color = GahwaTextSecondary,
                      fontSize = 11.sp
                    )
                  }
                }

                Text(
                  text = "${topItem.totalRevenue.toInt()} ETB",
                  color = GahwaGold,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.ExtraBold
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Ranked List of all sold items
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              mostlySoldItems.forEachIndexed { index, item ->
                val maxCount = topItem.quantitySold.coerceAtLeast(1)
                val progress = item.quantitySold.toFloat() / maxCount

                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1C110A))
                    .padding(12.dp)
                ) {
                  Column {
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
                          text = "#${index + 1}",
                          color = if (index == 0) GahwaGold else GahwaTextMuted,
                          fontSize = 12.sp,
                          fontWeight = FontWeight.Bold
                        )
                        Column {
                          Text(
                            text = item.name,
                            color = GahwaTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                          )
                          Text(
                            text = "${item.category} • ${item.quantitySold} served",
                            color = GahwaTextSecondary,
                            fontSize = 11.sp
                          )
                        }
                      }

                      Text(
                        text = "${item.totalRevenue.toInt()} ETB",
                        color = GahwaGold,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                      )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Popularity bar
                    LinearProgressIndicator(
                      progress = { progress },
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                      color = GahwaGold,
                      trackColor = Color(0xFF2E1C13)
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(30.dp))
    }
  }
}

// -------------------------------------------------------------
// Add & Edit Dialogs
// -------------------------------------------------------------
@Composable
private fun AddMenuItemDialog(
  onDismiss: () -> Unit,
  onConfirm: (String, String, Double, String) -> Unit
) {
  var name by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("Coffee & Drinks") }
  var priceStr by remember { mutableStateOf("") }
  var desc by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    title = {
      Text(
        text = "Add New Catalog Item",
        color = GahwaTextPrimary,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Item Name") },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GahwaTextPrimary,
            focusedBorderColor = GahwaGold,
            unfocusedBorderColor = Color(0xFF4C3020)
          ),
          modifier = Modifier.fillMaxWidth().testTag("add_item_name_input")
        )

        OutlinedTextField(
          value = category,
          onValueChange = { category = it },
          label = { Text("Category (e.g. Coffee & Drinks, Traditional Food)") },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GahwaTextPrimary,
            focusedBorderColor = GahwaGold,
            unfocusedBorderColor = Color(0xFF4C3020)
          ),
          modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
          value = priceStr,
          onValueChange = { priceStr = it },
          label = { Text("Price (ETB)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GahwaTextPrimary,
            focusedBorderColor = GahwaGold,
            unfocusedBorderColor = Color(0xFF4C3020)
          ),
          modifier = Modifier.fillMaxWidth().testTag("add_item_price_input")
        )

        OutlinedTextField(
          value = desc,
          onValueChange = { desc = it },
          label = { Text("Description") },
          maxLines = 3,
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GahwaTextPrimary,
            focusedBorderColor = GahwaGold,
            unfocusedBorderColor = Color(0xFF4C3020)
          ),
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val price = priceStr.toDoubleOrNull() ?: 0.0
          if (name.isNotBlank() && price > 0) {
            onConfirm(name, category, price, desc)
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = GahwaGold)
      ) {
        Text("Add Item", color = Color(0xFF1E120B), fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = GahwaTextSecondary)
      }
    }
  )
}

@Composable
private fun EditMenuItemDialog(
  item: MenuItem,
  onDismiss: () -> Unit,
  onConfirm: (String, String, Double, String) -> Unit
) {
  var name by remember { mutableStateOf(item.name) }
  var category by remember { mutableStateOf(item.category) }
  var priceStr by remember { mutableStateOf("${item.price.toInt()}") }
  var desc by remember { mutableStateOf(item.description) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    title = {
      Text(
        text = "Edit Catalog Item",
        color = GahwaTextPrimary,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Item Name") },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GahwaTextPrimary,
            focusedBorderColor = GahwaGold,
            unfocusedBorderColor = Color(0xFF4C3020)
          ),
          modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
          value = category,
          onValueChange = { category = it },
          label = { Text("Category") },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GahwaTextPrimary,
            focusedBorderColor = GahwaGold,
            unfocusedBorderColor = Color(0xFF4C3020)
          ),
          modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
          value = priceStr,
          onValueChange = { priceStr = it },
          label = { Text("Price (ETB)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GahwaTextPrimary,
            focusedBorderColor = GahwaGold,
            unfocusedBorderColor = Color(0xFF4C3020)
          ),
          modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
          value = desc,
          onValueChange = { desc = it },
          label = { Text("Description") },
          maxLines = 3,
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GahwaTextPrimary,
            focusedBorderColor = GahwaGold,
            unfocusedBorderColor = Color(0xFF4C3020)
          ),
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val price = priceStr.toDoubleOrNull() ?: item.price
          if (name.isNotBlank() && price > 0) {
            onConfirm(name, category, price, desc)
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = GahwaGold)
      ) {
        Text("Save Changes", color = Color(0xFF1E120B), fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = GahwaTextSecondary)
      }
    }
  )
}

// -------------------------------------------------------------
// Manager Authentication & Passcode Screen
// -------------------------------------------------------------
@Composable
private fun ManagerPasscodeScreen(
  viewModel: CafeViewModel,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  var pin by remember { mutableStateOf("") }
  var isError by remember { mutableStateOf(false) }

  BackHandler(onBack = onNavigateBack)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(GahwaCoffeeVignette)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Top Navigation Bar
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
            .testTag("manager_passcode_back_button"),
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
            .padding(horizontal = 14.dp, vertical = 5.dp)
        ) {
          Text(
            text = "የተጠበቀ ክፍል",
            color = HbFrothWhite,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      // Lock Shield Icon in clean solid container
      Box(
        modifier = Modifier
          .size(68.dp)
          .clip(CircleShape)
          .background(HbCaramel)
          .border(2.dp, HbDarkRoast, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Lock,
          contentDescription = "Manager Security Lock",
          tint = HbFrothWhite,
          modifier = Modifier.size(32.dp)
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = "የስራ አስኪያጅ ክፍል",
        color = HbDarkRoast,
        fontSize = 28.sp,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = "የስራ ሂደቶችን ለመክፈት ባለ 4-አሃዝ የሚስጥር ቁጥርዎን ያስገቡ",
        color = HbCaramel,
        fontSize = 13.5.sp,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(26.dp))

      // 4 PIN Dots
      Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        for (i in 0 until 4) {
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
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "Incorrect Passcode. Try again.",
          color = Color(0xFFEF4444),
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Medium
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Confidential badge
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .background(HbWarmCream)
          .padding(horizontal = 14.dp, vertical = 5.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = HbCaramel,
            modifier = Modifier.size(13.dp)
          )
          Text(
            text = "Authorized Personnel Only",
            color = HbDarkRoast,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
          )
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      // Numeric Keypad
      ManagerNumericKeypad(
        onDigitClick = { digit ->
          if (pin.length < 4) {
            val newPin = pin + digit
            pin = newPin
            isError = false
            if (newPin.length == 4) {
              val success = viewModel.authenticateManager(newPin)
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
  }
}

@Composable
private fun ManagerNumericKeypad(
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
    verticalArrangement = Arrangement.spacedBy(10.dp),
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
              .size(64.dp)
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
                modifier = Modifier.size(20.dp)
              )
              "C" -> Text(
                text = "C",
                color = HbCaramel,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
              )
              else -> Text(
                text = key,
                color = HbDarkRoast,
                fontSize = 22.sp,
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
// Manager Security & Password Management Tab
// -------------------------------------------------------------
@Composable
private fun ManagerSecurityTabContent(
  viewModel: CafeViewModel,
  snackbarHostState: SnackbarHostState,
  onChangeWaiterPin: (WaiterProfile) -> Unit,
  modifier: Modifier = Modifier
) {
  val cashierPassword by viewModel.cashierPassword.collectAsState()
  val managerPin by viewModel.managerPin.collectAsState()
  val cashiers by viewModel.cashiers.collectAsState()
  val waiters by viewModel.waiters.collectAsState()
  val scope = rememberCoroutineScope()

  var newCashierPass by remember { mutableStateOf("") }
  var confirmCashierPass by remember { mutableStateOf("") }
  var cashierPassVisible by remember { mutableStateOf(false) }
  var showResetConfirmDialog by remember { mutableStateOf(false) }

  var newManagerPin by remember { mutableStateOf("") }
  var confirmManagerPin by remember { mutableStateOf("") }
  var managerPinVisible by remember { mutableStateOf(false) }

  val kitchenPin by viewModel.kitchenPin.collectAsState()
  var newKitchenPin by remember { mutableStateOf("") }
  var confirmKitchenPin by remember { mutableStateOf("") }
  var kitchenPinVisible by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 80.dp)
  ) {
    item {
      // Header Banner
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = HbWarmCream),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDEC3A6)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(HbCaramel),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = null,
              tint = HbFrothWhite,
              modifier = Modifier.size(26.dp)
            )
          }
          Spacer(modifier = Modifier.width(14.dp))
          Column {
            Text(
              text = "የይለፍ ቃል እና ደህንነት አስተዳደር",
              color = HbDarkRoast,
              fontSize = 17.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "የካሼር እና የስራ አስኪያጅ የሚስጥር ቁጥሮችን መቆጣጠሪያ፣ መቀየሪያ እና ዳግም ማስጀመሪያ",
              color = HbCaramel,
              fontSize = 12.sp
            )
          }
        }
      }
    }

    // Cashier Security Card
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDEC3A6)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Payments,
                contentDescription = null,
                tint = HbCaramel,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "የካሼር ክፍል የሚስጥር ቁጥር (Cashier Password)",
                color = HbDarkRoast,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
              )
            }
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFDCFCE7))
                .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
              Text(
                text = "የተጠበቀ",
                color = Color(0xFF15803D),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Current Password display
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(HbWarmCream)
              .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(12.dp))
              .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "አሁን የሚሰራው የካሼር የሚስጥር ቁጥር:",
                color = HbCaramel,
                fontSize = 11.5.sp
              )
              Text(
                text = if (cashierPassVisible) cashierPassword else "••••••••",
                color = HbDarkRoast,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (cashierPassVisible) 2.sp else 4.sp
              )
            }
            IconButton(onClick = { cashierPassVisible = !cashierPassVisible }) {
              Icon(
                imageVector = if (cashierPassVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = "Toggle password visibility",
                tint = HbCaramel
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Change Password Inputs
          Text(
            text = "የካሼር የሚስጥር ቁጥር ይቀይሩ:",
            color = HbDarkRoast,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(6.dp))

          OutlinedTextField(
            value = newCashierPass,
            onValueChange = { newCashierPass = it },
            label = { Text("አዲስ የሚስጥር ቁጥር") },
            placeholder = { Text("ለምሳሌ 2222") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_new_cashier_password"),
            singleLine = true
          )

          Spacer(modifier = Modifier.height(8.dp))

          OutlinedTextField(
            value = confirmCashierPass,
            onValueChange = { confirmCashierPass = it },
            label = { Text("አዲሱን የሚስጥር ቁጥር ያረጋግጡ") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_confirm_cashier_password"),
            singleLine = true
          )

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            // Save New Password Button
            Button(
              onClick = {
                if (newCashierPass.trim().length < 2) {
                  scope.launch {
                    snackbarHostState.showSnackbar("የሚስጥር ቁጥር ቢያንስ 2 ቁምፊዎች መሆን አለበት!")
                  }
                  return@Button
                }
                if (newCashierPass.trim() != confirmCashierPass.trim()) {
                  scope.launch {
                    snackbarHostState.showSnackbar("የተመዘገቡት የሚስጥር ቁጥሮች አይመሳሰሉም!")
                  }
                  return@Button
                }
                val success = viewModel.updateCashierPassword(newCashierPass.trim())
                if (success) {
                  newCashierPass = ""
                  confirmCashierPass = ""
                  scope.launch {
                    snackbarHostState.showSnackbar("የካሼር የሚስጥር ቁጥር በተሳካ ሁኔታ ተቀይሯል!")
                  }
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
              modifier = Modifier
                .weight(1f)
                .testTag("save_cashier_password_button"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Text("ይቀይሩ (Save)")
            }

            // Reset Button when someone forgot the password
            OutlinedButton(
              onClick = { showResetConfirmDialog = true },
              colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
              border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFCA5A5)),
              modifier = Modifier
                .weight(1f)
                .testTag("reset_cashier_password_button"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Text("ዳግም አስጀምር (Reset)")
            }
          }
        }
      }
    }

    // Manager PIN Card
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDEC3A6)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = HbCaramel,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "የስራ አስኪያጅ PIN (Manager PIN)",
                color = HbDarkRoast,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(HbWarmCream)
              .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(12.dp))
              .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "አሁን የሚሰራው የስራ አስኪያጅ PIN:",
                color = HbCaramel,
                fontSize = 11.5.sp
              )
              Text(
                text = if (managerPinVisible) managerPin else "••••",
                color = HbDarkRoast,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (managerPinVisible) 2.sp else 4.sp
              )
            }
            IconButton(onClick = { managerPinVisible = !managerPinVisible }) {
              Icon(
                imageVector = if (managerPinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = "Toggle manager pin visibility",
                tint = HbCaramel
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          OutlinedTextField(
            value = newManagerPin,
            onValueChange = { newManagerPin = it },
            label = { Text("አዲስ የስራ አስኪያጅ PIN (4 አሃዝ)") },
            placeholder = { Text("8888") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_new_manager_pin"),
            singleLine = true
          )

          Spacer(modifier = Modifier.height(8.dp))

          OutlinedTextField(
            value = confirmManagerPin,
            onValueChange = { confirmManagerPin = it },
            label = { Text("አዲሱን PIN ያረጋግጡ") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_confirm_manager_pin"),
            singleLine = true
          )

          Spacer(modifier = Modifier.height(12.dp))

          Button(
            onClick = {
              if (newManagerPin.trim().length < 4) {
                scope.launch {
                  snackbarHostState.showSnackbar("የስራ አስኪያጅ PIN ቢያንስ 4 አሃዝ መሆን አለበት!")
                }
                return@Button
              }
              if (newManagerPin.trim() != confirmManagerPin.trim()) {
                scope.launch {
                  snackbarHostState.showSnackbar("የተመዘገቡት PIN ቁጥሮች አይመሳሰሉም!")
                }
                return@Button
              }
              val success = viewModel.updateManagerPin(newManagerPin.trim())
              if (success) {
                newManagerPin = ""
                confirmManagerPin = ""
                scope.launch {
                  snackbarHostState.showSnackbar("የስራ አስኪያጅ PIN በተሳካ ሁኔታ ተቀይሯል!")
                }
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("save_manager_pin_button"),
            shape = RoundedCornerShape(12.dp)
          ) {
            Text("የስራ አስኪያጅ PIN ቀይር")
          }
        }
      }
    }

    // Kitchen PIN Card
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDEC3A6)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Restaurant,
                contentDescription = null,
                tint = HbCaramel,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "የማብሰያ ክፍል PIN (Kitchen PIN)",
                color = HbDarkRoast,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(HbWarmCream)
              .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(12.dp))
              .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "አሁን የሚሰራው የማብሰያ ክፍል PIN:",
                color = HbCaramel,
                fontSize = 11.5.sp
              )
              Text(
                text = if (kitchenPinVisible) kitchenPin else "••••",
                color = HbDarkRoast,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (kitchenPinVisible) 2.sp else 4.sp
              )
            }
            IconButton(onClick = { kitchenPinVisible = !kitchenPinVisible }) {
              Icon(
                imageVector = if (kitchenPinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = "Toggle kitchen pin visibility",
                tint = HbCaramel
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          OutlinedTextField(
            value = newKitchenPin,
            onValueChange = { newKitchenPin = it },
            label = { Text("አዲስ የማብሰያ ክፍል PIN (4 አሃዝ)") },
            placeholder = { Text("3333") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_new_kitchen_pin"),
            singleLine = true
          )

          Spacer(modifier = Modifier.height(8.dp))

          OutlinedTextField(
            value = confirmKitchenPin,
            onValueChange = { confirmKitchenPin = it },
            label = { Text("አዲሱን PIN ያረጋግጡ") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_confirm_kitchen_pin"),
            singleLine = true
          )

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Button(
              onClick = {
                if (newKitchenPin.trim().length < 4) {
                  scope.launch {
                    snackbarHostState.showSnackbar("የማብሰያ ክፍል PIN ቢያንስ 4 አሃዝ መሆን አለበት!")
                  }
                  return@Button
                }
                if (newKitchenPin.trim() != confirmKitchenPin.trim()) {
                  scope.launch {
                    snackbarHostState.showSnackbar("የተመዘገቡት PIN ቁጥሮች አይመሳሰሉም!")
                  }
                  return@Button
                }
                val success = viewModel.updateKitchenPin(newKitchenPin.trim())
                if (success) {
                  newKitchenPin = ""
                  confirmKitchenPin = ""
                  scope.launch {
                    snackbarHostState.showSnackbar("የማብሰያ ክፍል PIN በተሳካ ሁኔታ ተቀይሯል!")
                  }
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
              modifier = Modifier
                .weight(1f)
                .testTag("save_kitchen_pin_button"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Text("PIN ቀይር (Save)")
            }

            OutlinedButton(
              onClick = {
                viewModel.resetKitchenPin()
                newKitchenPin = ""
                confirmKitchenPin = ""
                scope.launch {
                  snackbarHostState.showSnackbar("የማብሰያ ክፍል PIN ወደ ነባሪ (3333) ተመልሷል!")
                }
              },
              colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
              border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFCA5A5)),
              modifier = Modifier
                .weight(1f)
                .testTag("reset_kitchen_pin_button"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Text("ወደ ነባሪ መልስ (3333)")
            }
          }
        }
      }
    }

    // Staff Overview & System Security Note
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDEC3A6)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = "የሰራተኞች መለያዎች እና ሚናዎች",
            color = HbDarkRoast,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(8.dp))
          cashiers.forEach { cashier ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "• ${cashier.name}",
                color = HbDarkRoast,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
              )
              Text(
                text = cashier.role,
                color = HbCaramel,
                fontSize = 12.sp
              )
            }
          }
          HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFFDEC3A6))
          Text(
            text = "የሰራተኞች ሚና ማጠቃለያ",
            color = HbCaramel,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "ካሼሮች የክፍያ እና የሂሳብ አሰራር ሲመሩ፤ አስተናጋጆች ደግሞ ትዕዛዝ መቀበያ እና ጠረጴዛ አስተዳደር ላይ ተሰማርተዋል።",
            color = Color(0xFF7A4A2B),
            fontSize = 12.sp
          )
        }
      }
    }

    // Waiter PIN & Passwords Management Card
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDEC3A6)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = HbCaramel,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "የአስተናጋጆች መግቢያ PIN ቁጥር አስተዳደር",
                color = HbDarkRoast,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = "የእያንዳንዱን አስተናጋጅ መግቢያ PIN ቁጥር ይቀይሩ ወይም ወደ ነባሪው ዳግም ያስጀምሩ",
            color = HbCaramel,
            fontSize = 12.sp
          )

          Spacer(modifier = Modifier.height(14.dp))

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            waiters.forEach { waiter ->
              var showPin by remember(waiter.id) { mutableStateOf(false) }

              Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = HbWarmCream),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDEC3A6)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                      Box(
                        modifier = Modifier
                          .size(36.dp)
                          .clip(CircleShape)
                          .background(HbCaramel),
                        contentAlignment = Alignment.Center
                      ) {
                        Text(
                          text = waiter.initial,
                          color = HbFrothWhite,
                          fontSize = 16.sp,
                          fontWeight = FontWeight.Bold
                        )
                      }
                      Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                          Text(
                            text = waiter.name,
                            color = HbDarkRoast,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                          )
                          Spacer(modifier = Modifier.width(6.dp))
                          Box(
                            modifier = Modifier
                              .clip(RoundedCornerShape(6.dp))
                              .background(Color(0xFFDEC3A6))
                              .padding(horizontal = 6.dp, vertical = 2.dp)
                          ) {
                            Text(
                              text = waiter.section,
                              color = HbDarkRoast,
                              fontSize = 11.sp,
                              fontWeight = FontWeight.Bold
                            )
                          }
                        }
                        Text(
                          text = "ክፍል: ${waiter.section} • የተጠናቀቁ: ${waiter.ordersServedToday}",
                          color = Color(0xFF7A4A2B),
                          fontSize = 11.5.sp
                        )
                      }
                    }

                    // PIN display with eye toggle
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text(
                        text = if (showPin) waiter.pin else "••••",
                        color = HbDarkRoast,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = if (showPin) 1.5.sp else 3.sp
                      )
                      IconButton(
                        onClick = { showPin = !showPin },
                        modifier = Modifier.size(32.dp)
                      ) {
                        Icon(
                          imageVector = if (showPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                          contentDescription = "Toggle PIN visibility",
                          tint = HbCaramel,
                          modifier = Modifier.size(16.dp)
                        )
                      }
                    }
                  }

                  Spacer(modifier = Modifier.height(10.dp))

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Button(
                      onClick = { onChangeWaiterPin(waiter) },
                      colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
                      modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("change_pin_${waiter.id}"),
                      shape = RoundedCornerShape(8.dp),
                      contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                      Icon(imageVector = Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("PIN ቀይር", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                      onClick = {
                        val success = viewModel.resetWaiterPin(waiter.id)
                        if (success) {
                          scope.launch {
                            snackbarHostState.showSnackbar("የ${waiter.name} PIN ወደ ነባሪ ተመልሷል!")
                          }
                        }
                      },
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                      border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFCA5A5)),
                      modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("reset_pin_${waiter.id}"),
                      shape = RoundedCornerShape(8.dp),
                      contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                      Text("ወደ ነባሪ መልስ", fontSize = 11.5.sp)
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

  // Reset Confirmation Dialog
  if (showResetConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showResetConfirmDialog = false },
      containerColor = GahwaDialogBg,
      title = {
        Text("የካሼር የሚስጥር ቁጥር ዳግም ማስጀመሪያ", fontWeight = FontWeight.Bold, color = HbDarkRoast)
      },
      text = {
        Text(
          "የካሼር ክፍሉን የሚስጥር ቁጥር ወደ ነባሪው '2222' ዳግም ማስጀመር ይፈልጋሉ? ካሼሩ በ '2222' መክፈት ይችላል።",
          color = HbDarkRoast,
          fontSize = 13.sp
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.resetCashierPassword()
            showResetConfirmDialog = false
            scope.launch {
              snackbarHostState.showSnackbar("የካሼር የሚስጥር ቁጥር ወደ ነባሪው '2222' ተመልሷል!")
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White),
          modifier = Modifier.testTag("confirm_manager_reset_cashier_btn")
        ) {
          Text("አዎ ዳግም አስጀምር (2222)")
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirmDialog = false }) {
          Text("ሰርዝ", color = HbDarkRoast)
        }
      }
    )
  }
}

// -------------------------------------------------------------
// Change Waiter PIN Dialog
// -------------------------------------------------------------
@Composable
private fun ChangeWaiterPinDialog(
  waiter: WaiterProfile,
  onDismiss: () -> Unit,
  onSavePin: (String) -> Unit,
  onResetPin: () -> Unit
) {
  var newPin by remember { mutableStateOf("") }
  var confirmPin by remember { mutableStateOf("") }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var isPinVisible by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(HbCaramel),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = HbFrothWhite,
            modifier = Modifier.size(20.dp)
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = "የአስተናጋጅ PIN መቀየሪያ",
            fontWeight = FontWeight.Bold,
            color = HbDarkRoast,
            fontSize = 17.sp
          )
          Text(
            text = "${waiter.name} (${waiter.section})",
            color = HbCaramel,
            fontSize = 12.sp
          )
        }
      }
    },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "አሁን የሚሰራው PIN: ${waiter.pin}",
          color = Color(0xFF7A4A2B),
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
          value = newPin,
          onValueChange = {
            newPin = it
            errorMessage = null
          },
          label = { Text("አዲስ ባለ 4 አሃዝ PIN") },
          visualTransformation = if (isPinVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          trailingIcon = {
            IconButton(onClick = { isPinVisible = !isPinVisible }) {
              Icon(
                imageVector = if (isPinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = null,
                tint = HbCaramel
              )
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dialog_new_waiter_pin"),
          singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = confirmPin,
          onValueChange = {
            confirmPin = it
            errorMessage = null
          },
          label = { Text("አዲሱን PIN ያረጋግጡ") },
          visualTransformation = if (isPinVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dialog_confirm_waiter_pin"),
          singleLine = true
        )

        errorMessage?.let { msg ->
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = msg,
            color = Color(0xFFDC2626),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
          onClick = onResetPin,
          colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
          border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFCA5A5)),
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(10.dp)
        ) {
          Text("ወደ ነባሪ PIN መልስ (Reset)")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val clean = newPin.trim()
          if (clean.length < 4) {
            errorMessage = "PIN ቢያንስ 4 አሃዝ መሆን አለበት!"
            return@Button
          }
          if (clean != confirmPin.trim()) {
            errorMessage = "የተመዘገቡት PIN ቁጥሮች አይመሳሰሉም!"
            return@Button
          }
          onSavePin(clean)
        },
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
        modifier = Modifier.testTag("save_waiter_pin_dialog_btn")
      ) {
        Text("ቀይር (Save PIN)")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("ሰርዝ", color = HbDarkRoast)
      }
    },
    shape = RoundedCornerShape(20.dp)
  )
}

// -------------------------------------------------------------
// Recognize Waiter Dialog
// -------------------------------------------------------------
@Composable
private fun RecognizeWaiterDialog(
  waiter: WaiterProfile,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
  onRemove: () -> Unit
) {
  var noteText by remember {
    mutableStateOf(waiter.recognitionNote ?: "ምርጥ ፈጣን አገልግሎት (Fast & Courteous Service)")
  }

  val quickNotes = listOf(
    "ምርጥ ፈጣን አገልግሎት (Fast & Courteous)",
    "ከፍተኛ ሽያጭ (High Sales Performer)",
    "የጠረጴዛ እንክብካቤ (Exceptional Table Care)",
    "ትጉህ እና ታማኝ (Dedicated & Honest)"
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(GahwaGold),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = Color(0xFF1E120B),
            modifier = Modifier.size(22.dp)
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = "የአስተናጋጅ እውቅና መስጫ",
            fontWeight = FontWeight.Bold,
            color = HbDarkRoast,
            fontSize = 17.sp
          )
          Text(
            text = "${waiter.name} (${waiter.section})",
            color = HbCaramel,
            fontSize = 12.sp
          )
        }
      }
    },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "ለ${waiter.name} የስራ አስኪያጅ ልዩ እውቅና እና ምስጋና ይስጡ። አስተናጋጁ ይህን እውቅና በመግቢያው እና በስራ ገጹ ላይ ይመለከተዋል።",
          color = HbDarkRoast,
          fontSize = 12.5.sp
        )
        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = "የምስጋና መግለጫ ምረጡ ወይም ጻፉ:",
          color = HbCaramel,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))

        // Quick tags
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          quickNotes.forEach { qn ->
            val isSelected = (noteText == qn)
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(if (isSelected) Color(0xFFFEF3C7) else HbWarmCream)
                .border(1.dp, if (isSelected) GahwaGold else Color(0xFFDEC3A6), RoundedCornerShape(8.dp))
                .clickable { noteText = qn }
                .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Text(
                text = "• $qn",
                color = if (isSelected) Color(0xFF92400E) else HbDarkRoast,
                fontSize = 11.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
          value = noteText,
          onValueChange = { noteText = it },
          label = { Text("የምስጋና መልእክት (Commendation note)") },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dialog_recognition_note"),
          maxLines = 3
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(noteText.trim().ifEmpty { "ምርጥ አገልግሎትና ትጋት!" })
        },
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
        modifier = Modifier.testTag("confirm_award_recognition_btn")
      ) {
        Text(if (waiter.isRecognized) "እውቅና አድስ (Update)" else "እውቅና ስጥ (Award)")
      }
    },
    dismissButton = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        if (waiter.isRecognized) {
          TextButton(onClick = onRemove) {
            Text("እውቅና አንሳ", color = Color(0xFFDC2626), fontSize = 12.sp)
          }
        }
        TextButton(onClick = onDismiss) {
          Text("ተመለስ", color = HbDarkRoast)
        }
      }
    },
    shape = RoundedCornerShape(20.dp)
  )
}
