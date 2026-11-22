package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.platform.LocalContext
import com.example.util.CafeNotificationHelper
import com.example.util.PdfReportExporter
import com.example.util.ReportPeriod
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.example.model.CloudSyncStatus
import com.example.model.CafeOrder
import com.example.model.HistoricalServedSection
import com.example.model.LowStockAlert
import com.example.model.ManagerTab
import com.example.model.MenuItem
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.RegisteredStaffAccount
import com.example.model.WaiterProfile
import com.example.ui.CafeViewModel
import com.example.ui.SoldItemMetric
import com.example.ui.charts.RechartsMiniVelocitySparkline
import com.example.ui.theme.AdaptiveContainer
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
import com.example.ui.theme.OrderStatusBadge
import com.example.ui.theme.ProvideSafeTextToolbar
import com.example.ui.theme.hapticPressScale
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

  // Manager passcode requirement removed per user request - opens directly

  val context = LocalContext.current
  var showAddDialog by remember { mutableStateOf(false) }
  var showExportPdfDialog by remember { mutableStateOf(false) }
  var showIncomeChartDialog by remember { mutableStateOf(false) }
  val activeLowStockAlerts by viewModel.activeLowStockAlerts.collectAsState()
  val passwordResetRequests by viewModel.passwordResetRequests.collectAsState()
  val registeredAccounts by viewModel.registeredAccounts.collectAsState()
  var showNotificationsDialog by remember { mutableStateOf(false) }
  var lastNotifiedSignature by remember { mutableStateOf<String?>(null) }
  var editingItem by remember { mutableStateOf<MenuItem?>(null) }
  var waiterToChangePin by remember { mutableStateOf<WaiterProfile?>(null) }
  var waiterToRecognize by remember { mutableStateOf<WaiterProfile?>(null) }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  val pendingApprovalAccounts = remember(registeredAccounts) {
    registeredAccounts.filter { acc ->
      val roleLower = acc.role.lowercase()
      val isMgr = roleLower.contains("manager") || acc.role.contains("ስራ አስኪያጅ")
      !isMgr && !acc.isApproved
    }
  }
  val totalNotificationsCount =
    activeLowStockAlerts.size + passwordResetRequests.size + pendingApprovalAccounts.size

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    if (isGranted && activeLowStockAlerts.isNotEmpty()) {
      CafeNotificationHelper.notifyLowStock(context, activeLowStockAlerts)
    }
  }

  LaunchedEffect(Unit) {
    CafeNotificationHelper.ensureChannels(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      !CafeNotificationHelper.hasNotificationPermission(context)
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    viewModel.realtimeLowStockAlerts.collect { alert ->
      val combined = (listOf(alert) + viewModel.activeLowStockAlerts.value).distinctBy { it.itemName }
      CafeNotificationHelper.notifyLowStock(context, combined)
    }
  }

  LaunchedEffect(activeLowStockAlerts) {
    if (activeLowStockAlerts.isNotEmpty()) {
      val signature = activeLowStockAlerts.joinToString("|") { "${it.itemName}:${it.currentStock}" }
      if (signature != lastNotifiedSignature) {
        lastNotifiedSignature = signature
        CafeNotificationHelper.notifyLowStock(context, activeLowStockAlerts)
      }
    } else {
      lastNotifiedSignature = null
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

  AdaptiveContainer(
    modifier = modifier
      .fillMaxSize()
      .background(GahwaCoffeeVignette)
  ) { spec ->
    Box(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
      // Top Navigation Bar
      Row(
        modifier = Modifier
          .widthIn(max = 1280.dp)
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
            .hapticPressScale(pressedScale = 0.95f, onClick = handleBack)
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
          // Notifications Bell Button (Low Stock & Staff Requests)
          Box(
            modifier = Modifier
              .size(48.dp)
              .hapticPressScale(pressedScale = 0.95f, onClick = {
                showNotificationsDialog = true
              })
              .testTag("manager_notification_bell"),
            contentAlignment = Alignment.Center
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (totalNotificationsCount > 0) Color(0xFFFEF2F2) else HbWarmCream)
                .border(
                  1.dp,
                  if (totalNotificationsCount > 0) Color(0xFFEF4444) else Color(0xFFDEC3A6),
                  CircleShape
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = if (totalNotificationsCount > 0) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                contentDescription = "Notifications",
                tint = if (totalNotificationsCount > 0) Color(0xFFDC2626) else HbCaramel,
                modifier = Modifier.size(21.dp)
              )
            }
            if (totalNotificationsCount > 0) {
              Box(
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .offset(x = (-1).dp, y = 1.dp)
                  .clip(CircleShape)
                  .background(Color(0xFFDC2626))
                  .border(1.5.dp, Color.White, CircleShape)
                  .padding(horizontal = 5.dp, vertical = 1.dp)
                  .testTag("manager_notification_badge"),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = if (totalNotificationsCount > 99) "99+" else "$totalNotificationsCount",
                  color = Color.White,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.ExtraBold
                )
              }
            }
          }

          // PDF Sales Report Export Button
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(Color(0xFFFEF3C7))
              .border(1.dp, Color(0xFFD97706), CircleShape)
              .hapticPressScale(pressedScale = 0.95f, onClick = {
                showExportPdfDialog = true
              })
              .testTag("manager_export_pdf_button"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.PictureAsPdf,
              contentDescription = "Export Sales Report PDF",
              tint = Color(0xFFB45309),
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
              .hapticPressScale(pressedScale = 0.95f, onClick = {
                viewModel.lockManagerPortal()
              })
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

      val lowOrOutCount = menuItems.count { it.isLowStock || it.isOutOfStock }
      val stockLabel = if (lowOrOutCount > 0) "Stock & Profit ($lowOrOutCount)" else "Stock & Profit"

      val tabContent: @Composable () -> Unit = {
        when (currentTab) {
          ManagerTab.DAILY_REPORT -> {
            DailyReportTabContent(
              totalRevenue = totalRevenue,
              waiters = waiters,
              orders = orders,
              menuItems = menuItems,
              viewModel = viewModel,
              snackbarHostState = snackbarHostState,
              onOpenExportPdf = { showExportPdfDialog = true },
              onOpenIncomeChart = { showIncomeChartDialog = true },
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
              isEmbeddedInManagerPortal = true,
              onExportPdf = { showExportPdfDialog = true }
            )
          }
          ManagerTab.SECURITY -> {
            ManagerStaffManagementTabContent(
              viewModel = viewModel,
              orders = orders,
              waiters = waiters,
              snackbarHostState = snackbarHostState
            )
          }
        }
      }

      if (spec.isExpandedWidth) {
        Row(
          modifier = Modifier
            .weight(1f)
            .widthIn(max = 1280.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          // Tablet Navigation Rail
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = HbWarmCream),
            border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
            modifier = Modifier
              .width(172.dp)
              .fillMaxHeight()
              .padding(bottom = 16.dp)
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              ManagerRailItem(
                title = "Daily Report",
                icon = Icons.Default.DateRange,
                isSelected = currentTab == ManagerTab.DAILY_REPORT,
                onClick = { viewModel.setManagerTab(ManagerTab.DAILY_REPORT) }
              )
              ManagerRailItem(
                title = "Live Queue ($activeOrdersCount)",
                icon = Icons.Default.Schedule,
                isSelected = currentTab == ManagerTab.LIVE_QUEUE,
                onClick = { viewModel.setManagerTab(ManagerTab.LIVE_QUEUE) }
              )
              ManagerRailItem(
                title = "Menu (${menuItems.size})",
                icon = Icons.Default.RestaurantMenu,
                isSelected = currentTab == ManagerTab.MENU,
                onClick = { viewModel.setManagerTab(ManagerTab.MENU) }
              )
              ManagerRailItem(
                title = stockLabel,
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                isSelected = currentTab == ManagerTab.STOCK_PROFIT,
                onClick = { viewModel.setManagerTab(ManagerTab.STOCK_PROFIT) }
              )
              ManagerRailItem(
                title = "Monthly Graph",
                icon = Icons.Default.ShowChart,
                isSelected = currentTab == ManagerTab.MONTHLY_GRAPH,
                onClick = { viewModel.setManagerTab(ManagerTab.MONTHLY_GRAPH) }
              )
              ManagerRailItem(
                title = "Staff & Passwords",
                icon = Icons.Default.ManageAccounts,
                isSelected = currentTab == ManagerTab.SECURITY,
                onClick = { viewModel.setManagerTab(ManagerTab.SECURITY) }
              )
            }
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
          ) {
            tabContent()
          }
        }
      } else {
        // Modern Tabs Row with clean native scroll
        Row(
          modifier = Modifier
            .widthIn(max = 1200.dp)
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
          ManagerTabItem(
            title = stockLabel,
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            isSelected = currentTab == ManagerTab.STOCK_PROFIT,
            onClick = { viewModel.setManagerTab(ManagerTab.STOCK_PROFIT) }
          )
          ManagerTabItem(
            title = "Monthly Graph",
            icon = Icons.Default.ShowChart,
            isSelected = currentTab == ManagerTab.MONTHLY_GRAPH,
            onClick = { viewModel.setManagerTab(ManagerTab.MONTHLY_GRAPH) }
          )
          ManagerTabItem(
            title = "Staff & Passwords",
            icon = Icons.Default.ManageAccounts,
            isSelected = currentTab == ManagerTab.SECURITY,
            onClick = { viewModel.setManagerTab(ManagerTab.SECURITY) }
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
          contentAlignment = Alignment.TopCenter
        ) {
          tabContent()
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


  // Notifications Dialog (Low Stock, User Approvals & Password Reset Alerts)
  if (showNotificationsDialog) {
    val resetAccounts = registeredAccounts.filter { it.id in passwordResetRequests }
    ManagerNotificationsDialog(
      alerts = activeLowStockAlerts,
      pendingApprovalAccounts = pendingApprovalAccounts,
      resetRequestAccounts = resetAccounts,
      onDismiss = { showNotificationsDialog = false },
      onRestockClick = {
        showNotificationsDialog = false
        viewModel.setManagerTab(ManagerTab.STOCK_PROFIT)
      },
      onDismissAlert = { alertId ->
        viewModel.dismissLowStockAlert(alertId)
      },
      onDismissAllAlerts = {
        activeLowStockAlerts.forEach { viewModel.dismissLowStockAlert(it.id) }
      },
      onGoToPasswordReset = {
        showNotificationsDialog = false
        viewModel.setManagerTab(ManagerTab.SECURITY)
      },
      onApproveStaff = { account ->
        viewModel.toggleStaffApproval(
          userId = account.id,
          approve = true,
          onSuccess = {
            scope.launch {
              snackbarHostState.showSnackbar("${account.fullName} approved • መግቢያ ፈቃድ ተሰጥቷል!")
            }
          },
          onError = { msg ->
            scope.launch {
              snackbarHostState.showSnackbar(msg)
            }
          }
        )
      }
    )
  }

  // Export Sales & Profit Report to PDF Dialog
  if (showExportPdfDialog) {
    ExportPdfReportDialog(
      orders = orders,
      waiters = waiters,
      menuItems = menuItems,
      onDismiss = { showExportPdfDialog = false },
      onOpenPdf = { file, period ->
        showExportPdfDialog = false
        try {
          PdfReportExporter.openPdf(context, file)
          scope.launch {
            snackbarHostState.showSnackbar("የ${period.titleAm} PDF በተሳካ ሁኔታ ተከፍቷል!")
          }
        } catch (e: Exception) {
          scope.launch {
            snackbarHostState.showSnackbar("PDF ለመክፈት አልተቻለም: ${e.localizedMessage}")
          }
        }
      },
      onSharePdf = { file, period ->
        showExportPdfDialog = false
        try {
          PdfReportExporter.sharePdf(context, file, period)
          scope.launch {
            snackbarHostState.showSnackbar("የ${period.titleAm} PDF ለማጋራት ዝግጁ ሆኗል!")
          }
        } catch (e: Exception) {
          scope.launch {
            snackbarHostState.showSnackbar("PDF ማጋራት አልተቻለም: ${e.localizedMessage}")
          }
        }
      }
    )
  }

  // Animated Income Chart Dialog (Daily, Monthly, Yearly)
  if (showIncomeChartDialog) {
    IncomeChartDialog(
      orders = orders,
      menuItems = menuItems,
      onDismiss = { showIncomeChartDialog = false }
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
  val animatedBg by animateColorAsState(
    targetValue = if (isSelected) HbCaramel else HbWarmCream,
    animationSpec = tween(durationMillis = 200),
    label = "manager_tab_bg"
  )
  val animatedContentColor by animateColorAsState(
    targetValue = if (isSelected) HbFrothWhite else HbDarkRoast,
    animationSpec = tween(durationMillis = 200),
    label = "manager_tab_content"
  )
  val borderColor = if (isSelected) Color(0xFF8F471B) else Color(0xFFDEC3A6)

  Row(
    modifier = Modifier
      .clip(RoundedCornerShape(20.dp))
      .background(animatedBg)
      .border(1.dp, borderColor, RoundedCornerShape(20.dp))
      .hapticPressScale(pressedScale = 0.97f, onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = animatedContentColor,
      modifier = Modifier.size(16.dp)
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = title,
      color = animatedContentColor,
      fontSize = 13.sp,
      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
    )
  }
}

@Composable
private fun ManagerRailItem(
  title: String,
  icon: ImageVector,
  isSelected: Boolean,
  onClick: () -> Unit
) {
  val animatedBg by animateColorAsState(
    targetValue = if (isSelected) HbCaramel else HbFrothWhite,
    animationSpec = tween(durationMillis = 200),
    label = "manager_rail_bg"
  )
  val animatedContentColor by animateColorAsState(
    targetValue = if (isSelected) HbFrothWhite else HbDarkRoast,
    animationSpec = tween(durationMillis = 200),
    label = "manager_rail_content"
  )
  val borderColor = if (isSelected) Color(0xFF8F471B) else Color(0xFFE7D3BE)

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(animatedBg)
      .border(1.dp, borderColor, RoundedCornerShape(14.dp))
      .hapticPressScale(pressedScale = 0.97f, onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = animatedContentColor,
      modifier = Modifier.size(18.dp)
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = title,
      color = animatedContentColor,
      fontSize = 12.5.sp,
      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis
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
  menuItems: List<MenuItem>,
  viewModel: CafeViewModel,
  snackbarHostState: SnackbarHostState,
  onOpenExportPdf: () -> Unit,
  onOpenIncomeChart: () -> Unit = {},
  onRecognize: (WaiterProfile) -> Unit,
  onToggleStar: (WaiterProfile) -> Unit,
  onChangeWaiterPin: (WaiterProfile) -> Unit
) {
  val registeredAccounts by viewModel.registeredAccounts.collectAsState()
  val dashScope = rememberCoroutineScope()
  // The daily report strictly updates only after cashier verifies payments
  val verifiedOrders = orders.filter { it.cashierVerified }
  val totalOrdersVerified = verifiedOrders.size
  val unverifiedServedCount = orders.count { !it.cashierVerified && it.status == OrderStatus.SERVED }
  val topWaiter = waiters.maxByOrNull { w ->
    verifiedOrders.filter { it.waiterName.equals(w.name, ignoreCase = true) }.sumOf { it.total }
  } ?: waiters.firstOrNull()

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

  AdaptiveContainer(modifier = Modifier.fillMaxSize()) { paneSpec ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 1200.dp)
          .fillMaxWidth()
          .fillMaxHeight()
          .padding(horizontal = if (paneSpec.isTabletOrWide) 12.dp else 20.dp),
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
            val topRev = topWaiter?.let { tw ->
              verifiedOrders.filter { it.waiterName.equals(tw.name, ignoreCase = true) }.sumOf { it.total }
            } ?: 0.0
            DailyMetricPill(
              label = "TOP WAITER",
              value = if (topWaiter != null) {
                if (topRev > 0) "${topWaiter.name} (${topRev.toInt()} ETB)" else "${topWaiter.name} (0 ETB)"
              } else {
                "No Waiters"
              }
            )
          }
        }
      }
    }

    // 1.5. EXPORT SALES REPORT TO PDF CARD (Daily, Weekly, Monthly)
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = HbDarkRoast),
        border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.7f)),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onOpenExportPdf() }
          .testTag("export_pdf_report_banner")
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            Box(
              modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color(0xFFD97706)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.PictureAsPdf,
                contentDescription = "PDF Export",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "የሽያጭ ሪፖርት በ PDF አውርድ (Export PDF)",
                color = HbFrothWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "ዕለታዊ፣ ሳምንታዊና ወርሃዊ ሪፖርት • Daily, Weekly, Monthly",
                color = HbWarmCream.copy(alpha = 0.9f),
                fontSize = 11.5.sp
              )
            }
          }

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(HbCaramel)
              .padding(horizontal = 12.dp, vertical = 7.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.PictureAsPdf,
                contentDescription = null,
                tint = HbFrothWhite,
                modifier = Modifier.size(13.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "EXPORT",
                color = HbFrothWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    }

    // 2 & 3. ANIMATED INCOME DONUT CHART & HOURLY SALES VELOCITY
    item {
      val hourlyPoints = remember(orders) {
        RevenueAnalytics.calculateHourlyTrend(orders.filter { it.cashierVerified })
      }
      val donutCard: @Composable (Modifier) -> Unit = { cardModifier ->
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White),
          elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
          border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
          modifier = cardModifier.testTag("manager_income_chart_card")
        ) {
          Box(modifier = Modifier.padding(18.dp)) {
            IncomeDonutChartView(
              orders = orders,
              menuItems = menuItems,
              initialTimeframe = IncomeTimeframe.DAILY,
              isDialog = false,
              onExpand = onOpenIncomeChart
            )
          }
        }
      }

      if (paneSpec.maxWidth >= 780.dp) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
          horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          donutCard(Modifier.weight(1.15f).fillMaxHeight())
          RechartsMiniVelocitySparkline(
            points = hourlyPoints,
            onExpandFullDashboard = {
              viewModel.setManagerTab(ManagerTab.MONTHLY_GRAPH)
            },
            modifier = Modifier
              .weight(0.85f)
              .fillMaxHeight()
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
          donutCard(Modifier.fillMaxWidth())
          RechartsMiniVelocitySparkline(
            points = hourlyPoints,
            onExpandFullDashboard = {
              viewModel.setManagerTab(ManagerTab.MONTHLY_GRAPH)
            }
          )
        }
      }
    }

    // 3.5. STAFF ACCESS & USER APPROVALS DASHBOARD CARD
    item {
      val staffToManage = remember(registeredAccounts) {
        registeredAccounts
          .filterNot { acc ->
            val rl = acc.role.lowercase()
            rl.contains("manager") || acc.role.contains("ስራ አስኪያጅ")
          }
          .sortedWith(
            compareBy<RegisteredStaffAccount> { it.isApproved }
              .thenBy { it.fullName }
          )
      }
      val pendingCount = staffToManage.count { !it.isApproved }

      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        border = BorderStroke(
          1.dp,
          if (pendingCount > 0) Color(0xFFD97706) else Color(0xFFDEC3A6)
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("manager_dashboard_approvals_card")
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f)
            ) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(if (pendingCount > 0) Color(0xFFFEF3C7) else Color(0xFFDCFCE7)),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.AdminPanelSettings,
                  contentDescription = "User Approvals",
                  tint = if (pendingCount > 0) Color(0xFFB45309) else Color(0xFF15803D),
                  modifier = Modifier.size(20.dp)
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "User Approvals • የሰራተኞች መግቢያ ፈቃድ",
                  color = HbDarkRoast,
                  fontSize = 14.5.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "Toggle staff status between Pending and Approved",
                  color = HbCaramel,
                  fontSize = 11.sp
                )
              }
            }

            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (pendingCount > 0) Color(0xFFD97706) else Color(0xFF15803D))
                .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
              Text(
                text = if (pendingCount > 0) "$pendingCount Pending" else "${staffToManage.size} Approved",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          if (staffToManage.isEmpty()) {
            Text(
              text = "No staff accounts awaiting approval yet. New staff registrations default to Pending.",
              color = GahwaTextSecondary,
              fontSize = 12.sp
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              staffToManage.forEach { acc ->
                val isApproved = acc.isApproved
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isApproved) Color(0xFFF0FDF4) else Color(0xFFFFFBEB))
                    .border(
                      1.dp,
                      if (isApproved) Color(0xFFBBF7D0) else Color(0xFFFDE68A),
                      RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = acc.fullName,
                      color = HbDarkRoast,
                      fontWeight = FontWeight.Bold,
                      fontSize = 13.5.sp
                    )
                    Text(
                      text = "${acc.role} • ${acc.phone.ifBlank { acc.email }}",
                      color = GahwaTextSecondary,
                      fontSize = 11.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = if (isApproved) "Approved" else "Pending",
                      color = if (isApproved) Color(0xFF15803D) else Color(0xFFB45309),
                      fontWeight = FontWeight.Bold,
                      fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                      checked = isApproved,
                      onCheckedChange = { nextApproved ->
                        viewModel.toggleStaffApproval(
                          userId = acc.id,
                          approve = nextApproved,
                          onSuccess = {
                            dashScope.launch {
                              snackbarHostState.showSnackbar(
                                if (nextApproved) {
                                  "${acc.fullName} approved • ፈቃድ ተሰጥቷል!"
                                } else {
                                  "${acc.fullName} set to Pending"
                                }
                              )
                            }
                          },
                          onError = { err ->
                            dashScope.launch {
                              snackbarHostState.showSnackbar(err)
                            }
                          }
                        )
                      },
                      colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF16A34A),
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFD97706)
                      ),
                      modifier = Modifier.testTag("dashboard_approval_switch_${acc.id}")
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // 4. WAITERS SERVICE BREAKDOWN LIST (Matching Screenshot 3 - Verified Payments)
    if (paneSpec.maxWidth >= 720.dp) {
      items(waiters.chunked(2), key = { row -> row.joinToString("-") { it.id } }) { rowWaiters ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
          horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          rowWaiters.forEach { waiter ->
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

            WaiterServiceBreakdownCard(
              waiter = waiter.copy(revenueGenerated = liveRevenue, ordersServedToday = liveOrdersCount),
              sections = dynamicSections,
              onRecognize = { onRecognize(waiter) },
              onToggleStar = { onToggleStar(waiter) },
              onChangePin = { onChangeWaiterPin(waiter) },
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
            )
          }
          if (rowWaiters.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    } else {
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
    }

    item {
      Spacer(modifier = Modifier.height(30.dp))
    }
  }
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
  onChangePin: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
    modifier = modifier.fillMaxWidth()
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
  AdaptiveContainer(modifier = Modifier.fillMaxSize()) { paneSpec ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 1200.dp)
          .fillMaxWidth()
          .fillMaxHeight()
          .padding(horizontal = if (paneSpec.isTabletOrWide) 12.dp else 20.dp),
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

        // List/Grid of Menu Items
        if (paneSpec.maxWidth >= 680.dp) {
          items(menuItems.chunked(2), key = { row -> row.joinToString("-") { it.id } }) { rowItems ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              rowItems.forEach { item ->
                MenuCatalogItemCard(
                  item = item,
                  onEdit = { onEditItem(item) },
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                )
              }
              if (rowItems.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        } else {
          items(menuItems, key = { it.id }) { item ->
            MenuCatalogItemCard(
              item = item,
              onEdit = { onEditItem(item) }
            )
          }
        }

        item {
          Spacer(modifier = Modifier.height(24.dp))
        }
      }
    }
  }
}

@Composable
private fun MenuCatalogItemCard(
  item: MenuItem,
  onEdit: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
    modifier = modifier.fillMaxWidth()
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
  val renderOrderCard: @Composable (CafeOrder, Modifier) -> Unit = { order, cardModifier ->
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
      modifier = cardModifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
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

          OrderStatusBadge(status = order.status)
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
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.hapticPressScale(onClick = { onUpdateStatus(order.id, OrderStatus.READY) })
              ) {
                Text("Mark Ready", color = Color(0xFF1E120B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            } else if (order.status == OrderStatus.READY) {
              Button(
                onClick = { onUpdateStatus(order.id, OrderStatus.SERVED) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF183925)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.hapticPressScale(onClick = { onUpdateStatus(order.id, OrderStatus.SERVED) })
              ) {
                Text("Mark Served", color = GahwaGreenText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  }

  AdaptiveContainer(modifier = Modifier.fillMaxSize()) { paneSpec ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 1200.dp)
          .fillMaxWidth()
          .fillMaxHeight()
          .padding(horizontal = if (paneSpec.isTabletOrWide) 12.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        if (paneSpec.maxWidth >= 700.dp) {
          items(orders.chunked(2), key = { row -> row.joinToString("-") { it.id } }) { rowOrders ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              rowOrders.forEach { order ->
                renderOrderCard(
                  order,
                  Modifier
                    .weight(1f)
                    .fillMaxHeight()
                )
              }
              if (rowOrders.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        } else {
          items(orders, key = { it.id }) { order ->
            renderOrderCard(order, Modifier)
          }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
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
      ProvideSafeTextToolbar {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.verticalScroll(rememberScrollState())
      ) {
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
      ProvideSafeTextToolbar {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.verticalScroll(rememberScrollState())
      ) {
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
// Animated Income Donut Chart (Matching User Screenshot)
// -------------------------------------------------------------
enum class IncomeTimeframe(val labelEn: String, val labelAm: String, val centerLabel: String) {
  DAILY("Daily", "ዕለታዊ", "Daily Profit"),
  MONTHLY("Monthly", "ወርሃዊ", "Monthly Profit"),
  YEARLY("Yearly", "ዓመታዊ", "Yearly Profit")
}

data class IncomeChartSlice(
  val label: String,
  val value: Double,
  val color: Color,
  val revenue: Double = 0.0,
  val cost: Double = 0.0
)

data class CafeProfitChartData(
  val slices: List<IncomeChartSlice>,
  val totalRevenue: Double,
  val totalCost: Double,
  val totalProfit: Double,
  val ordersCount: Int
) {
  val profitMarginPercent: Double
    get() = if (totalRevenue > 0.0) (totalProfit / totalRevenue) * 100.0 else 0.0
}

private data class CafeCategoryMeta(
  val key: String,
  val label: String,
  val color: Color
)

private fun resolveCafeCategoryMeta(categoryRaw: String?, itemName: String): CafeCategoryMeta {
  val cat = categoryRaw?.trim().orEmpty()
  val n = itemName.lowercase()
  return when {
    cat == "ትኩስ መጠጦች" ||
      (cat.isEmpty() && (n.contains("coffee") || n.contains("buna") || n.contains("tea") || n.contains("shai") ||
        n.contains("macchiato") || n.contains("milk") || n.contains("kashir") || n.contains("pent") || n.contains("sprice"))) ->
      CafeCategoryMeta("hot_drinks", "Hot Drinks (ትኩስ መጠጦች)", Color(0xFFD97706))

    cat == "ቁርስ እና ፈጣን ምግብ" ||
      (cat.isEmpty() && (n.contains("firfir") || n.contains("enkulal") || n.contains("ful") || n.contains("chechebsa") ||
        n.contains("chachabsa") || n.contains("fatira") || n.contains("sandwich") || n.contains("cake") || n.contains("bred") || n.contains("enjara"))) ->
      CafeCategoryMeta("breakfast", "Breakfast & Snacks (ቁርስ)", Color(0xFF2563EB))

    cat == "ባህላዊ እና ዋና ምግቦች" ||
      (cat.isEmpty() && (n.contains("tegabino") || n.contains("shiro") || n.contains("wat") || n.contains("wot") ||
        n.contains("pasta") || n.contains("rice") || n.contains("gomen") || n.contains("misir") || n.contains("mahberawi") ||
        n.contains("agelegle") || n.contains("ergo") || n.contains("tibs") || n.contains("kitfo") || n.contains("special"))) ->
      CafeCategoryMeta("main_dishes", "Main Dishes (ዋና ምግቦች)", Color(0xFF0D9488))

    cat == "የዓሳ ምግቦች" ||
      (cat.isEmpty() && n.contains("asa")) ->
      CafeCategoryMeta("fish_dishes", "Fish Dishes (የዓሳ ምግቦች)", Color(0xFFEA580C))

    cat == "ትኩስ ጁስ እና ለስላሳ መጠጦች" ||
      (cat.isEmpty() && (n.contains("juice") || n.contains("avocado") || n.contains("mango") || n.contains("telba") ||
        n.contains("pineapple") || n.contains("habhab") || n.contains("punch") || n.contains("water") || n.contains("soft"))) ->
      CafeCategoryMeta("cold_drinks", "Juices & Cold (ጁስ እና ለስላሳ)", Color(0xFF16A34A))

    cat.isNotEmpty() ->
      CafeCategoryMeta(cat, cat, Color(0xFF64748B))

    else ->
      CafeCategoryMeta("other", "Other Cafe Items (ሌሎች)", Color(0xFF64748B))
  }
}

fun calculateCafeProfitChartData(
  orders: List<CafeOrder>,
  menuItems: List<MenuItem>,
  timeframe: IncomeTimeframe
): CafeProfitChartData {
  val startCalendar = Calendar.getInstance()
  when (timeframe) {
    IncomeTimeframe.DAILY -> {
      startCalendar.set(Calendar.HOUR_OF_DAY, 0)
      startCalendar.set(Calendar.MINUTE, 0)
      startCalendar.set(Calendar.SECOND, 0)
      startCalendar.set(Calendar.MILLISECOND, 0)
    }
    IncomeTimeframe.MONTHLY -> {
      startCalendar.set(Calendar.DAY_OF_MONTH, 1)
      startCalendar.set(Calendar.HOUR_OF_DAY, 0)
      startCalendar.set(Calendar.MINUTE, 0)
      startCalendar.set(Calendar.SECOND, 0)
      startCalendar.set(Calendar.MILLISECOND, 0)
    }
    IncomeTimeframe.YEARLY -> {
      startCalendar.set(Calendar.DAY_OF_YEAR, 1)
      startCalendar.set(Calendar.HOUR_OF_DAY, 0)
      startCalendar.set(Calendar.MINUTE, 0)
      startCalendar.set(Calendar.SECOND, 0)
      startCalendar.set(Calendar.MILLISECOND, 0)
    }
  }
  val startMillis = startCalendar.timeInMillis

  val periodOrders = orders.filter { order ->
    (order.cashierVerified || order.paymentStatus == PaymentStatus.PAID) &&
      order.timestamp >= startMillis
  }

  if (periodOrders.isEmpty()) {
    return CafeProfitChartData(
      slices = emptyList(),
      totalRevenue = 0.0,
      totalCost = 0.0,
      totalProfit = 0.0,
      ordersCount = 0
    )
  }

  val menuMap = menuItems.associateBy { it.id }

  data class CategoryAccumulator(
    val meta: CafeCategoryMeta,
    var revenue: Double = 0.0,
    var cost: Double = 0.0,
    var profit: Double = 0.0
  )

  val accumulators = linkedMapOf<String, CategoryAccumulator>()
  var grandRevenue = 0.0
  var grandCost = 0.0
  var grandProfit = 0.0

  periodOrders.forEach { order ->
    val itemBaseCosts = order.items.map { item ->
      val unitCost = if (item.unitCost > 0.0) {
        item.unitCost
      } else {
        menuMap[item.menuItemId]?.costPrice ?: (item.unitPrice * 0.45)
      }
      unitCost * item.quantity
    }
    val totalItemBaseCost = itemBaseCosts.sum()
    val orderCost = if (order.cogs > 0.0) order.cogs else totalItemBaseCost
    val orderRev = order.total
    val orderProfit = (orderRev - orderCost).coerceAtLeast(0.0)

    grandRevenue += orderRev
    grandCost += orderCost
    grandProfit += orderProfit

    val rawItemRevs = order.items.map { it.unitPrice * it.quantity }
    val totalItemRev = rawItemRevs.sum()

    order.items.forEachIndexed { idx, item ->
      val itemRev = rawItemRevs[idx]
      val baseCost = itemBaseCosts[idx]
      val apportionedCost = when {
        totalItemBaseCost > 0.0 -> orderCost * (baseCost / totalItemBaseCost)
        totalItemRev > 0.0 -> orderCost * (itemRev / totalItemRev)
        else -> 0.0
      }
      val itemProfit = (itemRev - apportionedCost).coerceAtLeast(0.0)
      val meta = resolveCafeCategoryMeta(menuMap[item.menuItemId]?.category, item.name)
      val acc = accumulators.getOrPut(meta.key) { CategoryAccumulator(meta) }
      acc.revenue += itemRev
      acc.cost += apportionedCost
      acc.profit += itemProfit
    }

    if (order.isTakeaway && order.takeawayFee > 0.0) {
      val takeawayMeta = CafeCategoryMeta("takeaway_fee", "Takeaway Packaging (ማሸጊያ)", Color(0xFF7C3AED))
      val acc = accumulators.getOrPut(takeawayMeta.key) { CategoryAccumulator(takeawayMeta) }
      acc.revenue += order.takeawayFee
      acc.profit += order.takeawayFee
    }
  }

  // Ensure slice profit sums stay aligned with grandProfit
  val rawSliceProfitSum = accumulators.values.sumOf { it.profit }
  val slices = accumulators.values
    .filter { it.profit > 0.0 || it.revenue > 0.0 }
    .map { acc ->
      val normalizedProfit = if (rawSliceProfitSum > 0.0 && grandProfit > 0.0) {
        acc.profit * (grandProfit / rawSliceProfitSum)
      } else {
        acc.profit
      }
      IncomeChartSlice(
        label = acc.meta.label,
        value = normalizedProfit,
        color = acc.meta.color,
        revenue = acc.revenue,
        cost = acc.cost
      )
    }
    .sortedByDescending { it.value }

  return CafeProfitChartData(
    slices = slices,
    totalRevenue = grandRevenue,
    totalCost = grandCost,
    totalProfit = grandProfit,
    ordersCount = periodOrders.size
  )
}

fun calculateIncomeSlicesForTimeframe(
  orders: List<CafeOrder>,
  timeframe: IncomeTimeframe,
  menuItems: List<MenuItem> = emptyList()
): Pair<List<IncomeChartSlice>, Double> {
  val data = calculateCafeProfitChartData(orders, menuItems, timeframe)
  return Pair(data.slices, data.totalProfit)
}

fun calculateIncomeSlices(verifiedOrders: List<CafeOrder>): List<IncomeChartSlice> {
  return calculateCafeProfitChartData(verifiedOrders, emptyList(), IncomeTimeframe.DAILY).slices
}

@Composable
fun IncomeDonutChartView(
  orders: List<CafeOrder>,
  menuItems: List<MenuItem> = emptyList(),
  initialTimeframe: IncomeTimeframe = IncomeTimeframe.DAILY,
  isDialog: Boolean = false,
  onClose: (() -> Unit)? = null,
  onExpand: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  var selectedTimeframe by remember { mutableStateOf(initialTimeframe) }

  val chartData = remember(orders, menuItems, selectedTimeframe) {
    calculateCafeProfitChartData(orders, menuItems, selectedTimeframe)
  }

  val effectiveSlices = chartData.slices
  val effectiveProfitTotal = chartData.totalProfit
  val hasRealData = effectiveSlices.isNotEmpty() && effectiveProfitTotal > 0.0

  val progress = remember { Animatable(0f) }
  val scaleAnim = remember { Animatable(0.92f) }

  LaunchedEffect(selectedTimeframe, effectiveProfitTotal, effectiveSlices.size) {
    progress.snapTo(0f)
    scaleAnim.snapTo(0.92f)
    launch {
      progress.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
      )
    }
    launch {
      scaleAnim.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
      )
    }
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    // Header Row with Title and optional Expand button
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      if (isDialog) {
        Spacer(modifier = Modifier.width(36.dp))
      }
      Column(
        modifier = if (isDialog) Modifier.weight(1f) else Modifier.weight(1f, fill = false),
        horizontalAlignment = if (isDialog) Alignment.CenterHorizontally else Alignment.Start
      ) {
        Text(
          text = "Cafe Profit Chart",
          color = Color(0xFF1E293B),
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          textAlign = if (isDialog) TextAlign.Center else TextAlign.Start
        )
        Text(
          text = "የካፌው ትክክለኛ ትርፍ እና የምግብ/መጠጥ ሽያጭ",
          color = Color(0xFF64748B),
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          textAlign = if (isDialog) TextAlign.Center else TextAlign.Start
        )
      }
      if (!isDialog && onExpand != null) {
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFF1F5F9))
            .clickable { onExpand() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag("expand_income_chart_btn"),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.PieChart,
            contentDescription = "Expand Chart",
            tint = Color(0xFF3B82F6),
            modifier = Modifier.size(15.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Expand",
            color = Color(0xFF334155),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
      if (isDialog) {
        Spacer(modifier = Modifier.width(36.dp))
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Timeframe selector: Daily, Monthly, Yearly
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(Color(0xFFF1F5F9))
        .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      IncomeTimeframe.values().forEach { tf ->
        val isSelected = tf == selectedTimeframe
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(9.dp))
            .background(if (isSelected) Color(0xFF0F172A) else Color.Transparent)
            .clickable { selectedTimeframe = tf }
            .padding(vertical = 7.dp)
            .testTag("timeframe_${tf.name.lowercase()}_tab"),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "${tf.labelEn} (${tf.labelAm})",
            fontSize = 11.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color.White else Color(0xFF64748B),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(18.dp))

    // Donut + Legend Layout
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceEvenly
    ) {
      // Animated Donut Chart with Center Hole showing Total Profit Made
      Box(
        modifier = Modifier
          .size(170.dp)
          .graphicsLayer(scaleX = scaleAnim.value, scaleY = scaleAnim.value),
        contentAlignment = Alignment.Center
      ) {
        Canvas(modifier = Modifier.size(170.dp)) {
          val strokeWidthPx = 32.dp.toPx()
          val arcSize = Size(size.width - strokeWidthPx, size.height - strokeWidthPx)
          val topLeft = Offset(strokeWidthPx / 2f, strokeWidthPx / 2f)

          // Background track ring
          drawArc(
            color = Color(0xFFE2E8F0),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt)
          )

          if (hasRealData) {
            var currentStartAngle = -90f
            effectiveSlices.forEach { slice ->
              val sweepFraction = (slice.value / effectiveProfitTotal).toFloat()
              val sweepAngle = sweepFraction * 360f * progress.value
              if (sweepAngle > 0f) {
                drawArc(
                  color = slice.color,
                  startAngle = currentStartAngle,
                  sweepAngle = sweepAngle,
                  useCenter = false,
                  topLeft = topLeft,
                  size = arcSize,
                  style = Stroke(width = strokeWidthPx, cap = StrokeCap.Butt)
                )
              }
              currentStartAngle += sweepAngle
            }
          }
        }

        // Center text in hole of donut: Total Profits Made
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
          modifier = Modifier.padding(horizontal = 14.dp)
        ) {
          Text(
            text = selectedTimeframe.centerLabel,
            fontSize = 10.sp,
            color = Color(0xFF64748B),
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
          )
          Text(
            text = String.format(Locale.US, "%,d ETB", (effectiveProfitTotal * progress.value).toInt()),
            fontSize = 15.sp,
            color = if (hasRealData) Color(0xFF15803D) else Color(0xFF0F172A),
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
          )
          if (hasRealData) {
            Text(
              text = "+${String.format(Locale.US, "%.0f", chartData.profitMarginPercent)}% margin",
              fontSize = 9.5.sp,
              color = Color(0xFF16A34A),
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center
            )
          }
        }
      }

      // Legend items with horizontal colored pills for real cafe categories
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
          .weight(1f)
          .padding(start = 14.dp)
      ) {
        if (hasRealData) {
          effectiveSlices.forEach { slice ->
            val pct = if (effectiveProfitTotal > 0.0) ((slice.value / effectiveProfitTotal) * 100).toInt() else 0
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(width = 20.dp, height = 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(slice.color)
                )
                Text(
                  text = slice.label,
                  fontSize = 12.sp,
                  color = Color(0xFF334155),
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Text(
                text = "+${String.format(Locale.US, "%,d ETB", (slice.value * progress.value).toInt())} profit ($pct%)",
                fontSize = 10.5.sp,
                color = Color(0xFF15803D),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 28.dp)
              )
              Text(
                text = "Sales: ${String.format(Locale.US, "%,d ETB", (slice.revenue * progress.value).toInt())}",
                fontSize = 10.sp,
                color = Color(0xFF64748B),
                modifier = Modifier.padding(start = 28.dp)
              )
            }
          }
        } else {
          Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xFFF8FAFC))
              .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
              .padding(12.dp)
          ) {
            Text(
              text = "No verified orders yet",
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF334155)
            )
            Text(
              text = "በካሼር የተረጋገጠ ሽያጭ ሲኖር የካፌው ትክክለኛ ትርፍ እዚህ ይታያል",
              fontSize = 11.sp,
              color = Color(0xFF64748B),
              lineHeight = 15.sp
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Total Sales, Cost, and Total Profit Made Summary Strip
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(Color(0xFFF8FAFC))
        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
        .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Text(
          text = "Total Sales (ሽያጭ)",
          fontSize = 10.sp,
          color = Color(0xFF64748B),
          fontWeight = FontWeight.Medium
        )
        Text(
          text = String.format(Locale.US, "%,d ETB", (chartData.totalRevenue * progress.value).toInt()),
          fontSize = 13.sp,
          color = Color(0xFF0F172A),
          fontWeight = FontWeight.Bold
        )
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "Cost / COGS (ወጪ)",
          fontSize = 10.sp,
          color = Color(0xFF64748B),
          fontWeight = FontWeight.Medium
        )
        Text(
          text = String.format(Locale.US, "%,d ETB", (chartData.totalCost * progress.value).toInt()),
          fontSize = 13.sp,
          color = Color(0xFF475569),
          fontWeight = FontWeight.Bold
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "Total Profit (ጠቅላላ ትርፍ)",
          fontSize = 10.sp,
          color = Color(0xFF15803D),
          fontWeight = FontWeight.Bold
        )
        Text(
          text = "+${String.format(Locale.US, "%,d ETB", (chartData.totalProfit * progress.value).toInt())}",
          fontSize = 13.5.sp,
          color = Color(0xFF15803D),
          fontWeight = FontWeight.ExtraBold
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Footer Area
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "${chartData.ordersCount} Verified Orders • ${effectiveSlices.size} Categories",
        color = Color(0xFF94A3B8),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium
      )
      if (isDialog) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF1F5F9))
            .clickable { onClose?.invoke() }
            .testTag("income_chart_close_btn")
            .padding(horizontal = 24.dp, vertical = 9.dp)
        ) {
          Text(
            text = "Close",
            color = Color(0xFF334155),
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }
    }
  }
}

@Composable
fun IncomeChartDialog(
  orders: List<CafeOrder>,
  menuItems: List<MenuItem> = emptyList(),
  onDismiss: () -> Unit
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = Color.White),
      elevation = CardDefaults.cardElevation(defaultElevation = 20.dp),
      modifier = Modifier
        .widthIn(max = 640.dp)
        .fillMaxWidth(0.94f)
        .padding(vertical = 16.dp)
        .testTag("income_chart_modal_card")
    ) {
      Box(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(20.dp)
      ) {
        IncomeDonutChartView(
          orders = orders,
          menuItems = menuItems,
          initialTimeframe = IncomeTimeframe.DAILY,
          isDialog = true,
          onClose = onDismiss
        )
      }
    }
  }
}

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
      .background(GahwaCoffeeVignette),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 480.dp)
        .fillMaxWidth()
        .fillMaxHeight()
        .verticalScroll(rememberScrollState())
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
// Manager Staff Registration, Work Control & Password Reset Tab
// -------------------------------------------------------------
@Composable
private fun ManagerStaffManagementTabContent(
  viewModel: CafeViewModel,
  orders: List<CafeOrder>,
  waiters: List<WaiterProfile>,
  snackbarHostState: SnackbarHostState,
  modifier: Modifier = Modifier
) {
  val registeredAccounts by viewModel.registeredAccounts.collectAsState()
  val hasRegisteredManager by viewModel.hasRegisteredManager.collectAsState()
  val resetRequests by viewModel.passwordResetRequests.collectAsState()
  val scope = rememberCoroutineScope()

  var searchQuery by remember { mutableStateOf("") }
  var selectedRoleFilter by remember { mutableStateOf("All") }
  var showAddStaffDialog by remember { mutableStateOf(false) }
  var accountForPasswordReset by remember { mutableStateOf<RegisteredStaffAccount?>(null) }
  var accountForWorkEdit by remember { mutableStateOf<RegisteredStaffAccount?>(null) }
  var accountToDelete by remember { mutableStateOf<RegisteredStaffAccount?>(null) }

  val filteredAccounts = remember(registeredAccounts, searchQuery, selectedRoleFilter) {
    registeredAccounts.filter { acc ->
      val matchesSearch = searchQuery.isBlank() ||
        acc.fullName.contains(searchQuery, ignoreCase = true) ||
        acc.phone.contains(searchQuery, ignoreCase = true) ||
        acc.email.contains(searchQuery, ignoreCase = true) ||
        acc.role.contains(searchQuery, ignoreCase = true)

      val roleLower = acc.role.lowercase()
      val matchesFilter = when (selectedRoleFilter) {
        "Manager" -> roleLower.contains("manager") || roleLower.contains("ስራ አስኪያጅ")
        "Waiter" -> roleLower.contains("wait") || roleLower.contains("አስተናጋጅ")
        "Cashier" -> roleLower.contains("cashier") || roleLower.contains("ገንዘብ") || roleLower.contains("ካሼር")
        "Chef" -> roleLower.contains("chef") || roleLower.contains("kitchen") || roleLower.contains("ማብሰያ") || roleLower.contains("ሼፍ")
        else -> true
      }
      matchesSearch && matchesFilter
    }.sortedWith(
      compareByDescending<RegisteredStaffAccount> {
        !it.isApproved && !(it.role.lowercase().contains("manager") || it.role.contains("ስራ አስኪያጅ"))
      }
        .thenByDescending { it.id in resetRequests }
        .thenByDescending { it.role.lowercase().contains("manager") || it.role.contains("ስራ አስኪያጅ") }
        .thenBy { it.fullName }
    )
  }

  val roleFilters = listOf("All", "Manager", "Waiter", "Cashier", "Chef")
  val dateTimeFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }

  AdaptiveContainer(modifier = modifier.fillMaxSize()) { paneSpec ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 1200.dp)
          .fillMaxWidth()
          .fillMaxHeight()
          .padding(horizontal = if (paneSpec.isTabletOrWide) 12.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 88.dp)
      ) {
    // 1. Header Banner with Registered Count & Single-Manager Rule Badge
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = HbWarmCream),
        border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
          ) {
            Box(
              modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(HbCaramel),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.ManageAccounts,
                contentDescription = null,
                tint = HbFrothWhite,
                modifier = Modifier.size(25.dp)
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "የተመዘገቡ ሰራተኞች እና የስራ ቁጥጥር",
                color = HbDarkRoast,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Control registered accounts, work roles & forgotten password resets",
                color = HbCaramel,
                fontSize = 11.5.sp
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          val pendingStaffCount = registeredAccounts.count { acc ->
            val rl = acc.role.lowercase()
            !(rl.contains("manager") || acc.role.contains("ስራ አስኪያጅ")) && !acc.isApproved
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF5E2A12))
                .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
              Text(
                text = "${registeredAccounts.size} Registered • ተመዝግበዋል",
                color = HbFrothWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }

            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (hasRegisteredManager) Color(0xFFDCFCE7) else Color(0xFFFEF3C7))
                .border(
                  1.dp,
                  if (hasRegisteredManager) Color(0xFF86EFAC) else Color(0xFFFCD34D),
                  RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
              Text(
                text = if (hasRegisteredManager) "Manager: Active" else "Manager: Slot Open",
                color = if (hasRegisteredManager) Color(0xFF15803D) else Color(0xFFB45309),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }

            if (pendingStaffCount > 0) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(10.dp))
                  .background(Color(0xFFFFEDD5))
                  .border(1.dp, Color(0xFFFB923C), RoundedCornerShape(10.dp))
                  .padding(horizontal = 10.dp, vertical = 5.dp)
                  .testTag("staff_pending_approvals_badge")
              ) {
                Text(
                  text = "$pendingStaffCount Pending Approval",
                  color = Color(0xFF9A3412),
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }

          if (resetRequests.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFEDD5))
                .border(1.dp, Color(0xFFFB923C), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
              Text(
                text = "⚠️ ${resetRequests.size} ሰራተኛ የይለፍ ቃል ዳግም ማስጀመር ጠይቋል (Password reset requested)",
                color = Color(0xFF9A3412),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
          }
        }
      }
    }

    // 2. Search + Register Staff Button + Filter Chips
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search name, phone or role...", fontSize = 13.sp) },
            leadingIcon = {
              Icon(Icons.Default.Search, contentDescription = "Search staff", tint = HbCaramel)
            },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Default.Close, contentDescription = "Clear search", tint = HbCaramel)
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = GahwaCardBg,
              unfocusedContainerColor = GahwaCardBg,
              focusedBorderColor = HbCaramel,
              unfocusedBorderColor = Color(0xFFDEC3A6)
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("staff_search_input")
          )

          Button(
            onClick = { showAddStaffDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            modifier = Modifier.testTag("add_registered_staff_btn")
          ) {
            Icon(Icons.Default.PersonAdd, contentDescription = "Register Staff", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add", fontWeight = FontWeight.Bold, fontSize = 13.sp)
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          roleFilters.forEach { filter ->
            val isSelected = selectedRoleFilter == filter
            FilterChip(
              selected = isSelected,
              onClick = { selectedRoleFilter = filter },
              label = {
                Text(
                  text = filter,
                  fontSize = 12.sp,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = HbDarkRoast,
                selectedLabelColor = HbFrothWhite,
                containerColor = GahwaCardBg,
                labelColor = HbDarkRoast
              ),
              border = BorderStroke(1.dp, if (isSelected) HbDarkRoast else Color(0xFFDEC3A6)),
              shape = RoundedCornerShape(10.dp)
            )
          }
        }
      }
    }

    // 3. Registered Users List
    if (filteredAccounts.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
          border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Icon(
              imageVector = Icons.Default.Group,
              contentDescription = null,
              tint = HbCaramel,
              modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "ምንም የተመዘገበ ሰራተኛ አልተገኘም",
              color = HbDarkRoast,
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp
            )
            Text(
              text = "No matching registered accounts found. Tap 'Add' to register a staff member.",
              color = HbCaramel,
              fontSize = 12.sp,
              textAlign = TextAlign.Center
            )
          }
        }
      }
    } else {
      val renderStaffCard: @Composable (RegisteredStaffAccount, Modifier) -> Unit = { account, cardModifier ->
        var showPassword by remember(account.id) { mutableStateOf(false) }
        val roleLower = account.role.lowercase()
        val isManager = roleLower.contains("manager") || roleLower.contains("ስራ አስኪያጅ")
        val isWaiter = roleLower.contains("wait") || roleLower.contains("አስተናጋጅ")
        val isCashier = roleLower.contains("cashier") || roleLower.contains("ገንዘብ") || roleLower.contains("ካሼር")
        val isChef = roleLower.contains("chef") || roleLower.contains("kitchen") || roleLower.contains("ማብሰያ") || roleLower.contains("ሼፍ")
        val hasResetRequest = account.id in resetRequests

        val matchedWaiter = waiters.find { w ->
          w.name.equals(account.fullName, ignoreCase = true) ||
            (account.phone.isNotBlank() && w.phone.filter { it.isDigit() }.takeLast(8) == account.phone.filter { it.isDigit() }.takeLast(8) && w.phone.isNotBlank())
        }
        val waiterOrders = orders.filter {
          it.waiterName.equals(account.fullName, ignoreCase = true) ||
            it.waiterName.contains(account.fullName.substringBefore(" "), ignoreCase = true)
        }
        val verifiedByCashierOrders = orders.filter {
          it.cashierVerified && (it.cashierVerifiedBy?.contains(account.fullName.substringBefore(" "), ignoreCase = true) == true)
        }
        val kitchenReadyOrServed = orders.count { it.status == OrderStatus.READY || it.status == OrderStatus.SERVED }

        val workSummaryText = when {
          isManager -> "Cafe Operations & Full Portal Control • ሙሉ ስራ አስኪያጅ ቁጥጥር"
          isWaiter -> {
            val sec = matchedWaiter?.section ?: "ውስጥ"
            val ordCount = waiterOrders.size
            val rev = waiterOrders.filter { it.cashierVerified || it.paymentStatus == PaymentStatus.PAID }.sumOf { it.total }.toInt()
            "ክፍል: $sec  •  $ordCount Orders  •  $rev ETB Verified Sales"
          }
          isCashier -> {
            val verCount = verifiedByCashierOrders.size
            val verTotal = verifiedByCashierOrders.sumOf { it.total }.toInt()
            "Verified Payments: $verCount Orders ($verTotal ETB)"
          }
          isChef -> "Kitchen Prep • $kitchenReadyOrServed Orders Prepared/Ready"
          else -> account.role
        }

        val roleBadgeBg = when {
          isManager -> Color(0xFF5E2A12)
          isCashier -> Color(0xFF15803D)
          isChef -> Color(0xFFB45309)
          else -> HbCaramel
        }

        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
          border = BorderStroke(
            if (hasResetRequest) 1.5.dp else 1.dp,
            if (hasResetRequest) Color(0xFFF97316) else Color(0xFFDEC3A6)
          ),
          modifier = cardModifier
            .fillMaxWidth()
            .testTag("staff_account_card_${account.id}")
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            if (hasResetRequest) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(bottom = 8.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .background(Color(0xFFFFEDD5))
                  .padding(horizontal = 10.dp, vertical = 5.dp)
              ) {
                Text(
                  text = "🔑 Forgot Password Requested • ይለፍ ቃል እንዲቀየርላቸው ጠይቀዋል",
                  color = Color(0xFF9A3412),
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(roleBadgeBg),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = account.fullName.firstOrNull()?.uppercase() ?: "S",
                  color = HbFrothWhite,
                  fontSize = 18.sp,
                  fontWeight = FontWeight.ExtraBold
                )
              }

              Spacer(modifier = Modifier.width(12.dp))

              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Text(
                    text = account.fullName,
                    color = HbDarkRoast,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                  )
                  if (isManager) {
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFFEF3C7))
                        .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                      Text(
                        text = "Sole Manager",
                        color = Color(0xFFB45309),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                      )
                    }
                  }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .background(roleBadgeBg.copy(alpha = 0.14f))
                      .padding(horizontal = 7.dp, vertical = 2.dp)
                  ) {
                    Text(
                      text = account.role,
                      color = roleBadgeBg,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.SemiBold
                    )
                  }

                  val isAccApproved = account.isApproved || isManager
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .background(if (isAccApproved) Color(0xFFDCFCE7) else Color(0xFFFEF3C7))
                      .border(
                        1.dp,
                        if (isAccApproved) Color(0xFF86EFAC) else Color(0xFFFCD34D),
                        RoundedCornerShape(6.dp)
                      )
                      .padding(horizontal = 7.dp, vertical = 2.dp)
                      .testTag("approval_badge_${account.id}")
                  ) {
                    Text(
                      text = if (isAccApproved) "Approved" else "Pending",
                      color = if (isAccApproved) Color(0xFF15803D) else Color(0xFFB45309),
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(HbWarmCream)
                .padding(horizontal = 10.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (account.phone.isNotBlank()) "📞 ${account.phone}  •  ${account.email}" else "✉️ ${account.email}",
                  color = HbDarkRoast,
                  fontSize = 11.5.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "💼 $workSummaryText",
                  color = Color(0xFF7A4A2B),
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "Last login: ${dateTimeFmt.format(Date(account.lastLoginAt))}",
                  color = HbCaramel,
                  fontSize = 10.5.sp
                )
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(GahwaCardBg)
                  .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(8.dp))
                  .padding(start = 8.dp, end = 2.dp)
              ) {
                Text(
                  text = if (showPassword) account.pin else "••••",
                  color = HbDarkRoast,
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Bold
                )
                IconButton(
                  onClick = { showPassword = !showPassword },
                  modifier = Modifier.size(30.dp)
                ) {
                  Icon(
                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = "Toggle user password visibility",
                    tint = HbCaramel,
                    modifier = Modifier.size(16.dp)
                  )
                }
              }
            }

            if (!isManager) {
              Spacer(modifier = Modifier.height(10.dp))
              val isAccApproved = account.isApproved
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (isAccApproved) Color(0xFFF0FDF4) else Color(0xFFFFFBEB))
                  .border(
                    1.dp,
                    if (isAccApproved) Color(0xFF86EFAC) else Color(0xFFFCD34D),
                    RoundedCornerShape(10.dp)
                  )
                  .padding(horizontal = 12.dp, vertical = 6.dp)
                  .testTag("approval_status_row_${account.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isAccApproved) "Access Approved • መግቢያ ተፈቅዷል" else "Pending Admin Approval • ፈቃድ በመጠበቅ ላይ",
                    color = if (isAccApproved) Color(0xFF15803D) else Color(0xFFB45309),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = if (isAccApproved) "Switch off to revoke access" else "Toggle switch to grant app access",
                    color = GahwaTextSecondary,
                    fontSize = 10.5.sp
                  )
                }
                Switch(
                  checked = isAccApproved,
                  onCheckedChange = { checked ->
                    viewModel.toggleStaffApproval(
                      userId = account.id,
                      approve = checked,
                      onSuccess = {
                        scope.launch {
                          snackbarHostState.showSnackbar(
                            if (checked) {
                              "${account.fullName} approved • መግቢያ ተፈቅዷል!"
                            } else {
                              "${account.fullName} set to Pending"
                            }
                          )
                        }
                      },
                      onError = { err ->
                        scope.launch {
                          snackbarHostState.showSnackbar(err)
                        }
                      }
                    )
                  },
                  colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF16A34A),
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color(0xFFD97706)
                  ),
                  modifier = Modifier.testTag("approval_toggle_${account.id}")
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedButton(
                onClick = { accountForWorkEdit = account },
                border = BorderStroke(1.dp, HbCaramel),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(38.dp)
                  .testTag("edit_work_btn_${account.id}")
              ) {
                Icon(Icons.Default.Work, contentDescription = null, tint = HbCaramel, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Work / Role", color = HbDarkRoast, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
              }

              Button(
                onClick = { accountForPasswordReset = account },
                colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(38.dp)
                  .testTag("reset_pw_btn_${account.id}")
              ) {
                Icon(Icons.Default.LockReset, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset Pass", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
              }

              IconButton(
                onClick = { accountToDelete = account },
                modifier = Modifier
                  .size(38.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(Color(0xFFFEE2E2))
                  .testTag("delete_user_btn_${account.id}")
              ) {
                Icon(
                  imageVector = Icons.Default.Delete,
                  contentDescription = "Remove user",
                  tint = Color(0xFFDC2626),
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }
        }
      }

      if (paneSpec.maxWidth >= 700.dp) {
        items(filteredAccounts.chunked(2), key = { row -> row.joinToString("-") { it.id } }) { rowAccounts ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            rowAccounts.forEach { account ->
              renderStaffCard(
                account,
                Modifier
                  .weight(1f)
                  .fillMaxHeight()
              )
            }
            if (rowAccounts.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      } else {
        items(filteredAccounts, key = { it.id }) { account ->
          renderStaffCard(account, Modifier)
        }
      }
    }
  }
  }
  }

  // Dialog 1: Reset Forgotten Password for Registered User
  accountForPasswordReset?.let { target ->
    var newPassword by remember(target.id) { mutableStateOf("") }
    var confirmPassword by remember(target.id) { mutableStateOf("") }
    var pwVisible by remember(target.id) { mutableStateOf(false) }
    var errMsg by remember(target.id) { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { accountForPasswordReset = null },
      containerColor = GahwaDialogBg,
      shape = RoundedCornerShape(20.dp),
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(HbCaramel),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Default.LockReset, contentDescription = null, tint = HbFrothWhite, modifier = Modifier.size(20.dp))
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text("Reset Password • የይለፍ ቃል ቀይር", fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = HbDarkRoast)
            Text(target.fullName, fontSize = 12.sp, color = HbCaramel)
          }
        }
      },
      text = {
        ProvideSafeTextToolbar {
        Column(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
          Text(
            text = "ለ ${target.fullName} (${target.role}) አዲስ የይለፍ ቃል ወይም PIN ያዘጋጁ:",
            fontSize = 12.5.sp,
            color = HbDarkRoast
          )
          OutlinedTextField(
            value = newPassword,
            onValueChange = {
              newPassword = it
              errMsg = null
            },
            label = { Text("New Password / PIN (ቢያንስ 4)") },
            visualTransformation = if (pwVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
              IconButton(onClick = { pwVisible = !pwVisible }) {
                Icon(
                  imageVector = if (pwVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = "Toggle password visibility",
                  tint = HbCaramel
                )
              }
            },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("dialog_reset_new_pw_input")
          )
          OutlinedTextField(
            value = confirmPassword,
            onValueChange = {
              confirmPassword = it
              errMsg = null
            },
            label = { Text("Confirm Password / PIN") },
            visualTransformation = if (pwVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("dialog_reset_confirm_pw_input")
          )
          errMsg?.let {
            Text(text = it, color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          }
        }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (newPassword.trim().length < 4) {
              errMsg = "ቢያንስ 4 ቁምፊዎች ያስገቡ (Minimum 4 characters)"
              return@Button
            }
            if (newPassword.trim() != confirmPassword.trim()) {
              errMsg = "የተመዘገቡት የይለፍ ቃሎች አይመሳሰሉም (Passwords do not match)"
              return@Button
            }
            viewModel.resetRegisteredUserPassword(
              userId = target.id,
              newPassword = newPassword.trim(),
              onSuccess = {
                val targetName = target.fullName
                accountForPasswordReset = null
                scope.launch {
                  snackbarHostState.showSnackbar("የ $targetName የይለፍ ቃል በተሳካ ሁኔታ ተቀይሯል!")
                }
              },
              onError = { errMsg = it }
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
          modifier = Modifier.testTag("dialog_confirm_reset_pw_btn")
        ) {
          Text("Save Password")
        }
      },
      dismissButton = {
        TextButton(onClick = { accountForPasswordReset = null }) {
          Text("Cancel", color = HbDarkRoast)
        }
      }
    )
  }

  // Dialog 2: Edit Registered User's Work / Role & Section
  accountForWorkEdit?.let { target ->
    val availableRoles = listOf(
      "Waitstaff / አስተናጋጅ",
      "Cashier / ገንዘብ ያዥ",
      "Chef / Barista / ማብሰያ",
      "Manager / ስራ አስኪያጅ"
    )
    var editName by remember(target.id) { mutableStateOf(target.fullName) }
    var editPhone by remember(target.id) { mutableStateOf(target.phone) }
    var editRole by remember(target.id) { mutableStateOf(target.role) }
    val currentWaiterSection = waiters.find { it.name.equals(target.fullName, ignoreCase = true) }?.section ?: "ውስጥ"
    var editSection by remember(target.id) { mutableStateOf(currentWaiterSection) }
    var errMsg by remember(target.id) { mutableStateOf<String?>(null) }

    val targetIsAlreadyManager = target.role.lowercase().contains("manager") || target.role.contains("ስራ አስኪያጅ")

    AlertDialog(
      onDismissRequest = { accountForWorkEdit = null },
      containerColor = GahwaDialogBg,
      shape = RoundedCornerShape(20.dp),
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Work, contentDescription = null, tint = HbCaramel)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Control Staff Work • ስራ መደብ", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = HbDarkRoast)
        }
      },
      text = {
        ProvideSafeTextToolbar {
        Column(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
          OutlinedTextField(
            value = editName,
            onValueChange = { editName = it; errMsg = null },
            label = { Text("Full Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = editPhone,
            onValueChange = { editPhone = it; errMsg = null },
            label = { Text("Phone Number") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          Text(
            text = "Assigned Work Role (የስራ ድርሻ):",
            color = HbDarkRoast,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
          )
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            availableRoles.forEach { roleOpt ->
              val isManagerOpt = roleOpt.lowercase().contains("manager")
              val isLockedManager = isManagerOpt && hasRegisteredManager && !targetIsAlreadyManager
              val isSelected = editRole.equals(roleOpt, ignoreCase = true) ||
                (isManagerOpt && editRole.lowercase().contains("manager")) ||
                (roleOpt.contains("Waitstaff") && (editRole.lowercase().contains("wait") || editRole.contains("አስተናጋጅ"))) ||
                (roleOpt.contains("Cashier") && (editRole.lowercase().contains("cashier") || editRole.contains("ካሼር"))) ||
                (roleOpt.contains("Chef") && (editRole.lowercase().contains("chef") || editRole.contains("ሼፍ") || editRole.contains("ማብሰያ")))

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(
                    when {
                      isSelected -> HbCaramel.copy(alpha = 0.16f)
                      isLockedManager -> Color(0xFFF3EFEA)
                      else -> HbWarmCream
                    }
                  )
                  .border(
                    1.dp,
                    if (isSelected) HbCaramel else Color(0xFFDEC3A6),
                    RoundedCornerShape(10.dp)
                  )
                  .clickable {
                    if (isLockedManager) {
                      errMsg = "አንድ ስራ አስኪያጅ ብቻ ይፈቀዳል (Only 1 Manager allowed)"
                    } else {
                      editRole = roleOpt
                      errMsg = null
                    }
                  }
                  .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = if (isLockedManager) "$roleOpt (Locked • 1 Max)" else roleOpt,
                  color = if (isLockedManager) Color.Gray else HbDarkRoast,
                  fontSize = 12.5.sp,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
                if (isSelected) {
                  Icon(Icons.Default.Check, contentDescription = null, tint = HbCaramel, modifier = Modifier.size(18.dp))
                } else if (isLockedManager) {
                  Icon(Icons.Default.Lock, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                }
              }
            }
          }

          if (editRole.lowercase().contains("wait") || editRole.contains("አስተናጋጅ")) {
            Text(
              text = "Waiter Section (የሚያገለግሉበት ክፍል):",
              color = HbDarkRoast,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("ውስጥ", "ውጪ").forEach { sec ->
                FilterChip(
                  selected = editSection == sec,
                  onClick = { editSection = sec },
                  label = { Text(if (sec == "ውስጥ") "ውስጥ (Main Room)" else "ውጪ (Open Space)", fontSize = 11.5.sp) }
                )
              }
            }
          }

          errMsg?.let {
            Text(text = it, color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          }
        }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.updateRegisteredUserWork(
              userId = target.id,
              newFullName = editName,
              newPhone = editPhone,
              newRole = editRole,
              waiterSection = editSection,
              onSuccess = {
                accountForWorkEdit = null
                scope.launch {
                  snackbarHostState.showSnackbar("የ $editName የስራ መደብ ተዘምኗል!")
                }
              },
              onError = { errMsg = it }
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
          modifier = Modifier.testTag("dialog_confirm_work_btn")
        ) {
          Text("Save Work")
        }
      },
      dismissButton = {
        TextButton(onClick = { accountForWorkEdit = null }) {
          Text("Cancel", color = HbDarkRoast)
        }
      }
    )
  }

  // Dialog 3: Register New Staff Member Directly from Manager Portal
  if (showAddStaffDialog) {
    var newName by remember { mutableStateOf("") }
    var newContact by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var newRole by remember { mutableStateOf("Waitstaff / አስተናጋጅ") }
    var newSection by remember { mutableStateOf("ውስጥ") }
    var errMsg by remember { mutableStateOf<String?>(null) }

    val roleOptions = listOf(
      "Waitstaff / አስተናጋጅ",
      "Cashier / ገንዘብ ያዥ",
      "Chef / Barista / ማብሰያ",
      "Manager / ስራ አስኪያጅ"
    )

    AlertDialog(
      onDismissRequest = { showAddStaffDialog = false },
      containerColor = GahwaDialogBg,
      shape = RoundedCornerShape(20.dp),
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.PersonAdd, contentDescription = null, tint = HbCaramel)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Register Staff • ሰራተኛ መዝግብ", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = HbDarkRoast)
        }
      },
      text = {
        ProvideSafeTextToolbar {
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
          OutlinedTextField(
            value = newName,
            onValueChange = { newName = it; errMsg = null },
            label = { Text("Full Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("manager_add_staff_name")
          )
          OutlinedTextField(
            value = newPhone,
            onValueChange = { newPhone = it; errMsg = null },
            label = { Text("Phone Number • ስልክ ቁጥር") },
            placeholder = { Text("0911 22 33 44") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("manager_add_staff_phone")
          )
          OutlinedTextField(
            value = newContact,
            onValueChange = { newContact = it; errMsg = null },
            label = { Text("Email Address • ኢሜይል") },
            placeholder = { Text("staff@cafe.com") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("manager_add_staff_contact")
          )
          OutlinedTextField(
            value = newPassword,
            onValueChange = { newPassword = it; errMsg = null },
            label = { Text("Password / PIN (Min 4)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("manager_add_staff_password")
          )
          Text("Work Position (የስራ ዘርፍ):", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = HbDarkRoast)
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            roleOptions.forEach { roleOpt ->
              val isManagerOpt = roleOpt.lowercase().contains("manager")
              val isLockedManager = isManagerOpt && hasRegisteredManager
              val shortLabel = when {
                isManagerOpt -> if (isLockedManager) "Manager (Taken)" else "Manager"
                roleOpt.contains("Waitstaff") -> "Waiter"
                roleOpt.contains("Cashier") -> "Cashier"
                else -> "Chef"
              }
              FilterChip(
                selected = newRole == roleOpt && !isLockedManager,
                onClick = {
                  if (isLockedManager) {
                    errMsg = "አንድ ስራ አስኪያጅ ብቻ መመዝገብ ይችላል (Only 1 Manager allowed)"
                  } else {
                    newRole = roleOpt
                    errMsg = null
                  }
                },
                label = { Text(shortLabel, fontSize = 11.5.sp) }
              )
            }
          }
          if (newRole.lowercase().contains("wait") || newRole.contains("አስተናጋጅ")) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("ውስጥ", "ውጪ").forEach { sec ->
                FilterChip(
                  selected = newSection == sec,
                  onClick = { newSection = sec },
                  label = { Text(sec, fontSize = 11.5.sp) }
                )
              }
            }
          }
          errMsg?.let {
            Text(text = it, color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          }
        }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (newPassword.trim().length < 4) {
              errMsg = "Password / PIN must be at least 4 characters"
              return@Button
            }
            viewModel.registerStaffByManager(
              fullName = newName,
              email = newContact,
              phone = newPhone,
              role = newRole,
              pin = newPassword,
              waiterSection = newSection,
              onSuccess = { profile ->
                showAddStaffDialog = false
                scope.launch {
                  val approvalHint = if (profile.approvalStatus == "approved") {
                    "${profile.fullName} በተሳካ ሁኔታ ተመዝግቧል!"
                  } else {
                    "${profile.fullName} registered (Pending) — toggle switch to approve."
                  }
                  snackbarHostState.showSnackbar(approvalHint)
                }
              },
              onError = { errMsg = it }
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
          modifier = Modifier.testTag("manager_confirm_add_staff_btn")
        ) {
          Text("Register")
        }
      },
      dismissButton = {
        TextButton(onClick = { showAddStaffDialog = false }) {
          Text("Cancel", color = HbDarkRoast)
        }
      }
    )
  }

  // Dialog 4: Remove Registered Staff Confirmation
  accountToDelete?.let { target ->
    val isManager = target.role.lowercase().contains("manager") || target.role.contains("ስራ አስኪያጅ")
    AlertDialog(
      onDismissRequest = { accountToDelete = null },
      containerColor = GahwaDialogBg,
      shape = RoundedCornerShape(20.dp),
      title = {
        Text(
          text = if (isManager) "Remove Sole Manager?" else "Remove Registered Staff?",
          fontWeight = FontWeight.Bold,
          color = Color(0xFFDC2626)
        )
      },
      text = {
        Text(
          text = if (isManager) {
            "Removing ${target.fullName} will remove the sole Manager account and open the 1-Manager registration slot again. Continue?"
          } else {
            "Are you sure you want to remove ${target.fullName} (${target.role}) from the registered users list?"
          },
          color = HbDarkRoast,
          fontSize = 13.sp
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteRegisteredUser(
              userId = target.id,
              onSuccess = {
                val removedName = target.fullName
                accountToDelete = null
                scope.launch {
                  snackbarHostState.showSnackbar("$removedName ከዝርዝሩ ተሰርዟል።")
                }
              },
              onError = { err ->
                accountToDelete = null
                scope.launch { snackbarHostState.showSnackbar(err) }
              }
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White),
          modifier = Modifier.testTag("confirm_delete_user_btn")
        ) {
          Text("Remove")
        }
      },
      dismissButton = {
        TextButton(onClick = { accountToDelete = null }) {
          Text("Cancel", color = HbDarkRoast)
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
      ProvideSafeTextToolbar {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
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
      ProvideSafeTextToolbar {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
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

@Composable
private fun ExportPdfReportDialog(
  orders: List<CafeOrder>,
  waiters: List<WaiterProfile>,
  menuItems: List<MenuItem>,
  onDismiss: () -> Unit,
  onOpenPdf: (java.io.File, ReportPeriod) -> Unit,
  onSharePdf: (java.io.File, ReportPeriod) -> Unit
) {
  val context = LocalContext.current
  var selectedPeriod by remember { mutableStateOf(ReportPeriod.DAILY) }
  var isGenerating by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = { if (!isGenerating) onDismiss() },
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Color(0xFFFEF3C7)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.PictureAsPdf,
            contentDescription = null,
            tint = Color(0xFFB45309),
            modifier = Modifier.size(20.dp)
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = "የሽያጭ እና ትርፍ ሪፖርት (PDF)",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = GahwaTextPrimary
          )
          Text(
            text = "Export Sales & Profit Report (PDF)",
            fontSize = 11.5.sp,
            color = GahwaTextSecondary
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "ሪፖርት የሚፈልጉበትን የጊዜ ገደብ ይምረጡ (Select Period):",
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Medium,
          color = GahwaTextPrimary
        )

        val periods = listOf(
          Triple(
            ReportPeriod.DAILY,
            "የዕለት ሽያጭ እና ትርፍ (Daily Report)",
            "የዛሬ የተረጋገጡ ትዕዛዞች፣ ወጪ (COGS)፣ የተጣራ ትርፍ (Profit) እና የአስተናጋጆች አፈፃፀም"
          ),
          Triple(
            ReportPeriod.WEEKLY,
            "የሳምንት ሽያጭ እና ትርፍ (Weekly Report)",
            "የባለፉት 7 ቀናት ሽያጭ፣ ወጪ እና የተጣራ ትርፍ ሪፖርት ከምግብና መጠጥ ዝርዝር ጋር"
          ),
          Triple(
            ReportPeriod.MONTHLY,
            "የወር ሽያጭ እና ትርፍ (Monthly Report)",
            "የባለፉት 30 ቀናት ጠቅላላ ገቢ፣ የወጪና ትርፍ መጠን (Margin %) እና የምድቦች ድርሻ"
          )
        )

        periods.forEach { (period, title, description) ->
          val isSelected = selectedPeriod == period
          Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isSelected) Color(0xFFFAF3EC) else GahwaCardInnerBg
            ),
            border = BorderStroke(
              if (isSelected) 1.5.dp else 1.dp,
              if (isSelected) HbCaramel else Color(0xFFDEC3A6)
            ),
            modifier = Modifier
              .fillMaxWidth()
              .clickable(enabled = !isGenerating) { selectedPeriod = period }
              .testTag("report_period_${period.name.lowercase()}")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(20.dp)
                  .clip(CircleShape)
                  .background(if (isSelected) HbCaramel else Color.Transparent)
                  .border(2.dp, if (isSelected) HbCaramel else Color(0xFFDEC3A6), CircleShape),
                contentAlignment = Alignment.Center
              ) {
                if (isSelected) {
                  Box(
                    modifier = Modifier
                      .size(8.dp)
                      .clip(CircleShape)
                      .background(Color.White)
                  )
                }
              }

              Spacer(modifier = Modifier.width(12.dp))

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = title,
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp,
                  color = if (isSelected) HbDarkRoast else GahwaTextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = description,
                  fontSize = 10.5.sp,
                  color = GahwaTextSecondary,
                  lineHeight = 14.sp
                )
              }
            }
          }
        }

        if (isGenerating) {
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            LinearProgressIndicator(
              modifier = Modifier.fillMaxWidth(0.8f),
              color = HbCaramel
            )
          }
          Text(
            text = "PDF እየተዘጋጀ ነው... (Generating PDF)",
            fontSize = 11.sp,
            color = HbCaramel,
            modifier = Modifier.align(Alignment.CenterHorizontally)
          )
        }
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // Share PDF Button
        OutlinedButton(
          enabled = !isGenerating,
          onClick = {
            isGenerating = true
            try {
              val data = PdfReportExporter.buildReportData(selectedPeriod, orders, waiters, menuItems)
              val file = PdfReportExporter.generatePdfFile(context, data)
              isGenerating = false
              onSharePdf(file, selectedPeriod)
            } catch (e: Exception) {
              isGenerating = false
            }
          },
          border = BorderStroke(1.dp, HbCaramel),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.testTag("dialog_share_pdf_button")
        ) {
          Icon(
            imageVector = Icons.Default.Share,
            contentDescription = null,
            tint = HbCaramel,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("አጋራ (Share)", color = HbCaramel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        // Open PDF Button
        Button(
          enabled = !isGenerating,
          onClick = {
            isGenerating = true
            try {
              val data = PdfReportExporter.buildReportData(selectedPeriod, orders, waiters, menuItems)
              val file = PdfReportExporter.generatePdfFile(context, data)
              isGenerating = false
              onOpenPdf(file, selectedPeriod)
            } catch (e: Exception) {
              isGenerating = false
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = HbCaramel),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.testTag("dialog_open_pdf_button")
        ) {
          Icon(
            imageVector = Icons.Default.PictureAsPdf,
            contentDescription = null,
            tint = HbFrothWhite,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("PDF ክፈት (Open)", color = HbFrothWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
      }
    },
    dismissButton = {
      TextButton(
        enabled = !isGenerating,
        onClick = onDismiss,
        modifier = Modifier.testTag("dialog_dismiss_pdf_button")
      ) {
        Text("ተመለስ (Cancel)", color = GahwaTextSecondary)
      }
    },
    containerColor = GahwaDialogBg,
    shape = RoundedCornerShape(20.dp)
  )
}

@Composable
private fun ManagerNotificationsDialog(
  alerts: List<LowStockAlert>,
  pendingApprovalAccounts: List<RegisteredStaffAccount>,
  resetRequestAccounts: List<RegisteredStaffAccount>,
  onDismiss: () -> Unit,
  onRestockClick: () -> Unit,
  onDismissAlert: (String) -> Unit,
  onDismissAllAlerts: () -> Unit,
  onGoToPasswordReset: () -> Unit,
  onApproveStaff: (RegisteredStaffAccount) -> Unit
) {
  val sortedAlerts = remember(alerts) {
    alerts.sortedWith(
      compareBy<LowStockAlert> { it.currentStock > 0.0 }
        .thenBy { it.currentStock }
    )
  }

  val hasAnyNotifications = alerts.isNotEmpty() || pendingApprovalAccounts.isNotEmpty() || resetRequestAccounts.isNotEmpty()

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    shape = RoundedCornerShape(20.dp),
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(if (hasAnyNotifications) Color(0xFFFEE2E2) else HbWarmCream),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = if (hasAnyNotifications) Icons.Default.NotificationsActive else Icons.Default.Notifications,
              contentDescription = "Notifications",
              tint = if (hasAnyNotifications) Color(0xFFDC2626) else HbCaramel,
              modifier = Modifier.size(20.dp)
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "ማሳወቂያዎች • Notifications",
              fontWeight = FontWeight.Bold,
              fontSize = 15.5.sp,
              color = HbDarkRoast
            )
            val summaryParts = buildList {
              if (alerts.isNotEmpty()) add("${alerts.size} stock")
              if (pendingApprovalAccounts.isNotEmpty()) add("${pendingApprovalAccounts.size} approval")
              if (resetRequestAccounts.isNotEmpty()) add("${resetRequestAccounts.size} reset")
            }
            Text(
              text = if (summaryParts.isEmpty()) "All clear" else summaryParts.joinToString(" • "),
              fontSize = 11.5.sp,
              color = GahwaTextSecondary
            )
          }
        }
      }
    },
    text = {
      if (!hasAnyNotifications) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Icon(
            imageVector = Icons.Default.NotificationsNone,
            contentDescription = null,
            tint = HbCaramel,
            modifier = Modifier.size(44.dp)
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "ምንም አዲስ ማሳወቂያ የለም",
            color = HbDarkRoast,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "ክምችት ዝቅ ሲል እዚህ ማሳወቂያ ይደርስዎታል።",
            color = GahwaTextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .height(340.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          if (sortedAlerts.isNotEmpty()) {
            item {
              Text(
                text = "የክምችት ማንቂያዎች (Low Stock Alerts)",
                color = Color(0xFF991B1B),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          items(sortedAlerts, key = { it.id }) { alert ->
            val isOut = alert.currentStock <= 0.0
            val stockText = if (alert.currentStock % 1.0 == 0.0) {
              alert.currentStock.toInt().toString()
            } else {
              String.format(Locale.US, "%.1f", alert.currentStock)
            }
            val thresholdText = if (alert.threshold % 1.0 == 0.0) {
              alert.threshold.toInt().toString()
            } else {
              String.format(Locale.US, "%.1f", alert.threshold)
            }

            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(
                containerColor = if (isOut) Color(0xFFFEF2F2) else Color(0xFFFFFBEB)
              ),
              border = BorderStroke(
                1.dp,
                if (isOut) Color(0xFFFCA5A5) else Color(0xFFFCD34D)
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("notification_low_stock_${alert.id}")
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .background(if (isOut) Color(0xFFDC2626) else Color(0xFFD97706))
                      .padding(horizontal = 7.dp, vertical = 2.dp)
                  ) {
                    Text(
                      text = if (isOut) "አልቋል • OUT OF STOCK" else "ዝቅተኛ ክምችት • LOW STOCK",
                      color = Color.White,
                      fontSize = 9.5.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                  IconButton(
                    onClick = { onDismissAlert(alert.id) },
                    modifier = Modifier
                      .size(28.dp)
                      .testTag("dismiss_notification_${alert.id}")
                  ) {
                    Icon(
                      imageVector = Icons.Default.Close,
                      contentDescription = "Dismiss notification",
                      tint = GahwaTextSecondary,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                  text = alert.itemName,
                  color = HbDarkRoast,
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.5.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "ቀሪ ክምችት: $stockText ${alert.unit} (ማንቂያ: <= $thresholdText ${alert.unit})",
                  color = if (isOut) Color(0xFF991B1B) else Color(0xFF92400E),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.End
                ) {
                  Button(
                    onClick = onRestockClick,
                    colors = ButtonDefaults.buttonColors(
                      containerColor = if (isOut) Color(0xFFDC2626) else HbCaramel,
                      contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                      .height(34.dp)
                      .testTag("notification_restock_btn_${alert.id}")
                  ) {
                    Text("ሙላ (Restock)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }

          if (pendingApprovalAccounts.isNotEmpty()) {
            item {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "ፈቃድ የሚጠብቁ ሰራተኞች (Pending User Approvals)",
                color = Color(0xFFB45309),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
            }

            items(pendingApprovalAccounts, key = { "approve_${it.id}" }) { account ->
              Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
                border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("notification_pending_approval_${account.id}")
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = account.fullName,
                      color = HbDarkRoast,
                      fontWeight = FontWeight.Bold,
                      fontSize = 13.sp
                    )
                    Text(
                      text = "${account.role} • ${account.phone.ifBlank { account.email }}",
                      color = Color(0xFFB45309),
                      fontSize = 11.sp
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Button(
                    onClick = { onApproveStaff(account) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                      .height(34.dp)
                      .testTag("notification_approve_btn_${account.id}")
                  ) {
                    Text("Approve", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }

          if (resetRequestAccounts.isNotEmpty()) {
            item {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "የይለፍ ቃል ዳግም ማስጀመሪያ ጥያቄዎች (Password Resets)",
                color = Color(0xFF9A3412),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
            }

            items(resetRequestAccounts, key = { "pw_${it.id}" }) { account ->
              Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7ED)),
                border = BorderStroke(1.dp, Color(0xFFFDBA74)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = account.fullName,
                      color = HbDarkRoast,
                      fontWeight = FontWeight.Bold,
                      fontSize = 13.sp
                    )
                    Text(
                      text = "${account.role} • Password reset requested",
                      color = Color(0xFF9A3412),
                      fontSize = 11.sp
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Button(
                    onClick = onGoToPasswordReset,
                    colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                  ) {
                    Text("Reset", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (alerts.isNotEmpty()) {
          OutlinedButton(
            onClick = onDismissAllAlerts,
            border = BorderStroke(1.dp, HbCaramel),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("notifications_dismiss_all_btn")
          ) {
            Text("አጽዳ (Clear)", color = HbCaramel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = onRestockClick,
            colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("notifications_go_stock_btn")
          ) {
            Text("Stock & Profit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
        } else {
          Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("notifications_close_btn")
          ) {
            Text("እሺ (OK)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
    },
    dismissButton = if (alerts.isNotEmpty()) {
      {
        TextButton(onClick = onDismiss) {
          Text("ዝጋ (Close)", color = GahwaTextSecondary)
        }
      }
    } else null
  )
}


