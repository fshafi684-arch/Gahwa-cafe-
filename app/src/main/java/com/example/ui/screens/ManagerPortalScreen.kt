package com.example.ui.screens

import android.Manifest
import android.content.Intent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Menu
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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.platform.LocalContext
import android.net.Uri
import android.provider.Settings
import com.example.util.CafeNotificationHelper
import com.example.util.CafeNotificationScheduler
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
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.model.RecipeItem
import com.example.model.RegisteredStaffAccount
import com.example.model.StaffInviteCode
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
  val recipes by viewModel.recipes.collectAsState()
  val inventory by viewModel.inventory.collectAsState()
  val totalRevenue by viewModel.totalDailyRevenue.collectAsState()
  val waiters by viewModel.waiters.collectAsState()
  val syncStatus by viewModel.syncStatus.collectAsState()
  val syncMessage by viewModel.syncMessage.collectAsState()
  val connectedProjectId by viewModel.connectedProjectId.collectAsState()
  val activeCafeId by viewModel.activeCafeId.collectAsState()
  val activeCafeName by viewModel.activeCafeName.collectAsState()

  val context = LocalContext.current
  var showAddDialog by remember { mutableStateOf(false) }
  var showExportPdfDialog by remember { mutableStateOf(false) }
  val activeLowStockAlerts by viewModel.activeLowStockAlerts.collectAsState()
  val registeredAccounts by viewModel.registeredAccounts.collectAsState()
  val shiftReconciliations by viewModel.shiftReconciliations.collectAsState()
  var showNotificationsDialog by remember { mutableStateOf(false) }
  var hasNotifPermission by remember { mutableStateOf(CafeNotificationHelper.hasNotificationPermission(context)) }
  var bgAlertsEnabled by remember { mutableStateOf(CafeNotificationHelper.isBackgroundAlertsEnabled(context)) }
  var lastNotifiedSignature by remember { mutableStateOf<String?>(null) }
  var editingItem by remember { mutableStateOf<MenuItem?>(null) }
  var recipeLinkingItem by remember { mutableStateOf<MenuItem?>(null) }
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
  val pendingEodRecons = remember(shiftReconciliations) {
    shiftReconciliations.values.filter { it.isSubmitted && !it.cashierVerified }
  }
  val totalNotificationsCount =
    activeLowStockAlerts.size + pendingApprovalAccounts.size + pendingEodRecons.size

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    hasNotifPermission = isGranted && CafeNotificationHelper.hasNotificationPermission(context)
    if (hasNotifPermission) {
      CafeNotificationScheduler.schedulePeriodicChecks(context)
      if (activeLowStockAlerts.isNotEmpty()) {
        CafeNotificationHelper.notifyLowStock(context, activeLowStockAlerts, force = true)
      }
      if (pendingApprovalAccounts.isNotEmpty()) {
        CafeNotificationHelper.notifyPendingApprovals(context, pendingApprovalAccounts.map { it.fullName }, force = true)
      }
      if (pendingEodRecons.isNotEmpty()) {
        CafeNotificationHelper.notifyPendingEodSubmissions(
          context = context,
          waiterNames = pendingEodRecons.map { "${it.waiterName} (${it.dateLabel})" },
          targetPortal = "MANAGER",
          force = true
        )
      }
    }
  }

  LaunchedEffect(Unit) {
    CafeNotificationHelper.ensureChannels(context)
    CafeNotificationScheduler.schedulePeriodicChecks(context)
    hasNotifPermission = CafeNotificationHelper.hasNotificationPermission(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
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

  LaunchedEffect(pendingApprovalAccounts) {
    CafeNotificationHelper.notifyPendingApprovals(context, pendingApprovalAccounts.map { it.fullName })
  }

  LaunchedEffect(pendingEodRecons) {
    CafeNotificationHelper.notifyPendingEodSubmissions(
      context = context,
      waiterNames = pendingEodRecons.map { "${it.waiterName} (${it.dateLabel})" },
      targetPortal = "MANAGER"
    )
  }

  val liveQueueOrders = remember(orders) { filterActiveLiveQueueToday(orders) }
  val activeOrdersCount = liveQueueOrders.size
  val lowOrOutCount = activeLowStockAlerts.size
  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

  val handleBack: () -> Unit = {
    if (drawerState.isOpen) {
      scope.launch { drawerState.close() }
    } else if (currentTab != ManagerTab.DAILY_REPORT) {
      viewModel.setManagerTab(ManagerTab.DAILY_REPORT)
    } else {
      onNavigateBack()
    }
  }

  BackHandler(onBack = handleBack)

  val currentSectionTitle = when (currentTab) {
    ManagerTab.DAILY_REPORT -> "Daily Report • የዕለት ሪፖርት"
    ManagerTab.REPORTS_CENTER -> "የሪፖርት ማዕከል • Reports"
    ManagerTab.LIVE_QUEUE -> "Live Queue • ቀጥታ ትዕዛዞች"
    ManagerTab.MENU -> "Menu Catalog • ዝርዝር"
    ManagerTab.STOCK_PROFIT -> "Stock & Profit • ክምችት እና ትርፍ"
    ManagerTab.MONTHLY_GRAPH -> "Monthly Graph • ወርሃዊ ገቢ"
    ManagerTab.SECURITY -> "Staff & Access • ሰራተኞች እና ፈቃድ"
  }

  val selectTabFromDrawer: (ManagerTab) -> Unit = { target ->
    viewModel.setManagerTab(target)
    scope.launch { drawerState.close() }
  }

  ModalNavigationDrawer(
    drawerState = drawerState,
    modifier = modifier.fillMaxSize(),
    drawerContent = {
      ModalDrawerSheet(
        drawerContainerColor = HbWarmCream,
        drawerContentColor = HbDarkRoast,
        modifier = Modifier.width(300.dp)
      ) {
        Column(
          modifier = Modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
        ) {
          // Branded Espresso Header inside Drawer
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(HbDarkRoast)
              .statusBarsPadding()
              .padding(horizontal = 18.dp, vertical = 18.dp)
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(HbCaramel)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                  Text(
                    text = if (activeCafeId.isNotBlank()) "MANAGER • $activeCafeId" else "MANAGER PORTAL",
                    color = HbFrothWhite,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("manager_header_cafe_code")
                  )
                }
                IconButton(
                  onClick = { scope.launch { drawerState.close() } },
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("manager_drawer_close_button")
                ) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close menu",
                    tint = HbWarmCream
                  )
                }
              }

              Spacer(modifier = Modifier.height(6.dp))

              Text(
                text = activeCafeName.ifBlank { "የጋህዋ ካፌ አስተዳደር" },
                color = HbFrothWhite,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )

              Spacer(modifier = Modifier.height(4.dp))

              Text(
                text = syncMessage.ifBlank {
                  when (syncStatus) {
                    CloudSyncStatus.CONNECTED -> "Cloud sync active"
                    CloudSyncStatus.CONNECTING -> "Syncing..."
                    CloudSyncStatus.ERROR -> "Sync attention needed"
                    CloudSyncStatus.LOCAL_ONLY -> "Local workspace"
                  }
                },
                color = HbWarmCream.copy(alpha = 0.8f),
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          Text(
            text = "SECTIONS • ክፍሎች",
            color = HbCaramel,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
          )

          val drawerItemColors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = HbCaramel,
            selectedIconColor = HbFrothWhite,
            selectedTextColor = HbFrothWhite,
            selectedBadgeColor = HbFrothWhite,
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = HbDarkRoast,
            unselectedTextColor = HbDarkRoast,
            unselectedBadgeColor = Color(0xFF8F471B)
          )

          val pendingAccessCount = pendingApprovalAccounts.size

          data class DrawerSectionEntry(
            val tab: ManagerTab,
            val label: String,
            val icon: ImageVector,
            val badgeCount: Int = 0
          )

          val sections = listOf(
            DrawerSectionEntry(ManagerTab.DAILY_REPORT, "Daily Report", Icons.Default.DateRange),
            DrawerSectionEntry(ManagerTab.REPORTS_CENTER, "የሪፖርት ማዕከል • Reports", Icons.Default.Assessment),
            DrawerSectionEntry(ManagerTab.LIVE_QUEUE, "Live Queue", Icons.Default.Schedule, activeOrdersCount),
            DrawerSectionEntry(ManagerTab.MENU, "Menu Catalog", Icons.Default.RestaurantMenu, menuItems.size),
            DrawerSectionEntry(ManagerTab.STOCK_PROFIT, "Stock & Profit", Icons.AutoMirrored.Filled.TrendingUp, lowOrOutCount),
            DrawerSectionEntry(ManagerTab.MONTHLY_GRAPH, "Monthly Graph", Icons.Default.ShowChart),
            DrawerSectionEntry(ManagerTab.SECURITY, "Staff & Access", Icons.Default.ManageAccounts, pendingAccessCount)
          )

          sections.forEach { entry ->
            val selected = currentTab == entry.tab
            NavigationDrawerItem(
              label = {
                Text(
                  text = entry.label,
                  fontSize = 14.sp,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                )
              },
              icon = {
                Icon(
                  imageVector = entry.icon,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp)
                )
              },
              badge = if (entry.badgeCount > 0) {
                {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(10.dp))
                      .background(if (selected) HbDarkRoast else Color(0xFFE7D3BE))
                      .padding(horizontal = 8.dp, vertical = 2.dp)
                  ) {
                    Text(
                      text = "${entry.badgeCount}",
                      color = if (selected) HbFrothWhite else HbDarkRoast,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              } else null,
              selected = selected,
              onClick = { selectTabFromDrawer(entry.tab) },
              colors = drawerItemColors,
              modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .testTag("manager_drawer_tab_${entry.tab.name.lowercase()}")
            )
          }

          HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            color = Color(0xFFDEC3A6)
          )

          Text(
            text = "TOOLS & ACTIONS • ተጨማሪ",
            color = HbCaramel,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
          )

          NavigationDrawerItem(
            label = {
              Text(
                text = "Export PDF Report",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
              )
            },
            icon = {
              Icon(
                imageVector = Icons.Default.PictureAsPdf,
                contentDescription = "Export Sales Report PDF",
                modifier = Modifier.size(20.dp)
              )
            },
            selected = false,
            onClick = {
              scope.launch { drawerState.close() }
              showExportPdfDialog = true
            },
            colors = drawerItemColors,
            modifier = Modifier
              .padding(horizontal = 12.dp, vertical = 2.dp)
              .testTag("manager_export_pdf_button")
          )

          NavigationDrawerItem(
            label = {
              Text(
                text = "Back / Exit Portal",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
              )
            },
            icon = {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                modifier = Modifier.size(20.dp)
              )
            },
            selected = false,
            onClick = {
              scope.launch { drawerState.close() }
              onNavigateBack()
            },
            colors = drawerItemColors,
            modifier = Modifier
              .padding(horizontal = 12.dp, vertical = 2.dp)
              .testTag("manager_back_button")
          )

          Spacer(modifier = Modifier.height(16.dp))
        }
      }
    }
  ) {
    AdaptiveContainer(
      modifier = Modifier
        .fillMaxSize()
        .background(GahwaCoffeeVignette)
    ) { _ ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          // Clean, minimal Top App Bar: 3-line Hamburger Menu + Active Section Title + Alerts Bell
          Row(
            modifier = Modifier
              .widthIn(max = 1280.dp)
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            // Left: 3-Line Hamburger Menu Button
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(HbDarkRoast)
                .hapticPressScale(pressedScale = 0.95f, onClick = {
                  scope.launch { drawerState.open() }
                })
                .testTag("manager_hamburger_menu_button"),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "Open Manager Menu",
                tint = HbWarmCream,
                modifier = Modifier.size(24.dp)
              )
            }

            // Center: Clean Current Section & Cafe Name
            Column(
              modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = currentSectionTitle,
                color = HbDarkRoast,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = activeCafeName.ifBlank { "የጋህዋ ካፌ አስተዳደር" },
                color = HbCaramel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }

            // Right: Notification Bell only (other tools tucked in hamburger drawer)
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
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Full-width active page content without extra tab strips or side rails
          Box(
            modifier = Modifier
              .weight(1f)
              .widthIn(max = 1280.dp)
              .fillMaxWidth()
              .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
          ) {
            when (currentTab) {
              ManagerTab.DAILY_REPORT -> {
                DailyReportTabContent(
                  totalRevenue = totalRevenue,
                  waiters = waiters,
                  orders = orders,
                  menuItems = menuItems,
                  viewModel = viewModel,
                  onOpenIncomeChart = { viewModel.setManagerTab(ManagerTab.MONTHLY_GRAPH) },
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
                  }
                )
              }
              ManagerTab.REPORTS_CENTER -> {
                ReportsCenterScreen(
                  viewModel = viewModel,
                  snackbarHostState = snackbarHostState
                )
              }
              ManagerTab.LIVE_QUEUE -> {
                LiveQueueTabContent(
                  orders = liveQueueOrders,
                  onUpdateStatus = { id, status -> viewModel.updateOrderStatus(id, status) }
                )
              }
              ManagerTab.MENU -> {
                MenuCatalogTabContent(
                  menuItems = menuItems,
                  recipes = recipes,
                  onAddNew = { showAddDialog = true },
                  onEditItem = { item -> editingItem = item },
                  onLinkRecipe = { item -> recipeLinkingItem = item }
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
        }

        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(bottom = 16.dp)
        )
      }
    }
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
        val created = viewModel.addNewMenuItem(name, category, price, desc)
        showAddDialog = false
        val alreadyLinked = viewModel.recipes.value.any { it.menuItemId == created.id }
        if (!alreadyLinked && inventory.isNotEmpty()) {
          recipeLinkingItem = created
          scope.launch {
            snackbarHostState.showSnackbar("'${created.name}' ተጨምሯል — አሁን ግብዓት ያገናኙ (Link Recipe)")
          }
        } else {
          scope.launch {
            snackbarHostState.showSnackbar("Item added to catalog and synced!")
          }
        }
      }
    )
  }

  // Edit Item Dialog
  editingItem?.let { item ->
    val itemRecipeCount = recipes.count { it.menuItemId == item.id }
    EditMenuItemDialog(
      item = item,
      recipeCount = itemRecipeCount,
      onLinkRecipe = {
        editingItem = null
        recipeLinkingItem = item
      },
      onDismiss = { editingItem = null },
      onConfirm = { name, category, price, desc ->
        viewModel.updateMenuItem(item.id, name, category, price, desc)
        editingItem = null
        scope.launch {
          snackbarHostState.showSnackbar("Item updated and synced!")
        }
      },
      onDelete = {
        viewModel.deleteMenuItem(item.id)
        editingItem = null
        scope.launch {
          snackbarHostState.showSnackbar("${item.name} ከሜኑ ተሰርዟል (Deleted from menu)")
        }
      }
    )
  }

  // Link Recipe Ingredient Dialog (shared with Recipe Matrix)
  recipeLinkingItem?.let { target ->
    LinkRecipeIngredientDialog(
      menuItem = target,
      availableIngredients = inventory,
      onDismiss = { recipeLinkingItem = null },
      onLink = { ingredientName, qty ->
        viewModel.addOrUpdateRecipe(target.id, ingredientName, qty)
        recipeLinkingItem = null
        scope.launch {
          snackbarHostState.showSnackbar("'${target.name}' ከ '$ingredientName' ($qty) ጋር ተያይዟል!")
        }
      }
    )
  }


  // Notifications Dialog (Low Stock & User Approval Alerts)
  if (showNotificationsDialog) {
    ManagerNotificationsDialog(
      alerts = activeLowStockAlerts,
      pendingApprovalAccounts = pendingApprovalAccounts,
      hasNotifPermission = hasNotifPermission,
      bgAlertsEnabled = bgAlertsEnabled,
      onToggleBgAlerts = { enabled ->
        bgAlertsEnabled = enabled
        CafeNotificationHelper.setBackgroundAlertsEnabled(context, enabled)
      },
      onRequestPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !CafeNotificationHelper.hasNotificationPermission(context)) {
          val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
          }
          try {
            context.startActivity(intent)
          } catch (_: Exception) {
            context.startActivity(
              Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            )
          }
        } else {
          hasNotifPermission = CafeNotificationHelper.hasNotificationPermission(context)
        }
      },
      onTestNotification = {
        val sent = CafeNotificationHelper.notifyTestAlert(context)
        hasNotifPermission = CafeNotificationHelper.hasNotificationPermission(context)
        scope.launch {
          snackbarHostState.showSnackbar(
            if (sent) "Test notification sent • የሙከራ ማሳወቂያ ተልኳል!"
            else "Enable notifications in Android Settings first."
          )
        }
      },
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
}

// -------------------------------------------------------------
// Daily Report Tab Content (Strictly Today's Transactions — Modern & Neat)
// -------------------------------------------------------------
@Composable
private fun DailyReportTabContent(
  totalRevenue: Double,
  waiters: List<WaiterProfile>,
  orders: List<CafeOrder>,
  menuItems: List<MenuItem>,
  viewModel: CafeViewModel,
  onOpenIncomeChart: () -> Unit = {},
  onRecognize: (WaiterProfile) -> Unit,
  onToggleStar: (WaiterProfile) -> Unit
) {
  val registeredAccounts by viewModel.registeredAccounts.collectAsState()
  val todayLabel = remember { SimpleDateFormat("EEE, MMM d", Locale.US).format(Date()) }

  // Strictly scope ALL daily metrics, charts, and waiter lists to TODAY's local day window
  val todayOrders = remember(orders) {
    val now = System.currentTimeMillis()
    val startOfToday = com.example.analytics.ReportsCenterEngine.startOfDay(now)
    val endOfToday = com.example.analytics.ReportsCenterEngine.endOfDay(now)
    orders.filter { it.timestamp in startOfToday..endOfToday }
  }
  val verifiedTodayOrders = remember(todayOrders) {
    todayOrders.filter { it.cashierVerified }
  }
  val todayRevenueValue = remember(verifiedTodayOrders) {
    verifiedTodayOrders.sumOf { it.total }
  }
  val todayCashRevenue = remember(verifiedTodayOrders) {
    verifiedTodayOrders
      .filter { (it.cashierVerificationMethod ?: it.paymentMethod) == PaymentMethod.CASH }
      .sumOf { it.total }
  }
  val todayDigitalRevenue = remember(verifiedTodayOrders) {
    verifiedTodayOrders
      .filter {
        val m = it.cashierVerificationMethod ?: it.paymentMethod
        m == PaymentMethod.TELEBIRR || m == PaymentMethod.CBE_BIRR
      }
      .sumOf { it.total }
  }
  val totalOrdersVerified = verifiedTodayOrders.size
  val avgOrderValue = if (totalOrdersVerified > 0) todayRevenueValue / totalOrdersVerified else 0.0
  val unverifiedServedCount = remember(todayOrders) {
    todayOrders.count { !it.cashierVerified && (it.status == OrderStatus.SERVED || it.status == OrderStatus.ARCHIVED) }
  }

  val pendingApprovalCount = remember(registeredAccounts) {
    registeredAccounts.count { acc ->
      val rl = acc.role.lowercase()
      !rl.contains("manager") && !acc.role.contains("ስራ አስኪያጅ") && !acc.isApproved
    }
  }

  val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }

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
          .padding(horizontal = if (paneSpec.isTabletOrWide) 14.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        item { Spacer(modifier = Modifier.height(2.dp)) }

        // 1. MODERN DAILY REVENUE HERO CARD (Today Only)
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
                .padding(20.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "የዛሬ ጠቅላላ ገቢ • TODAY'S REVENUE",
                  color = HbWarmCream,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f)
                )
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF431D0C))
                    .border(1.dp, Color(0xFF7C3818), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                  Text(
                    text = todayLabel,
                    color = HbFrothWhite,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                  )
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              Text(
                text = "${fmtEtb(todayRevenueValue)}",
                color = HbFrothWhite,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
              )

              Spacer(modifier = Modifier.height(4.dp))

              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                  contentDescription = null,
                  tint = HbCaramel,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (totalOrdersVerified > 0) {
                    "ዛሬ በካሼር የተረጋገጡ ግብይቶች ብቻ"
                  } else {
                    "ዛሬ የተረጋገጠ ሽያጭ ገና የለም • No sales yet today"
                  },
                  color = HbWarmCream.copy(alpha = 0.9f),
                  fontSize = 12.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }

              Spacer(modifier = Modifier.height(16.dp))

              // Spacious 2x2 horizontal-safe KPI grid (no cramped 3-column wrapping)
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  DailyMetricPill(
                    label = "ትዕዛዞች • ORDERS",
                    value = "$totalOrdersVerified",
                    modifier = Modifier.weight(1f)
                  )
                  DailyMetricPill(
                    label = "አማካይ • AVG ORDER",
                    value = fmtEtb(avgOrderValue),
                    modifier = Modifier.weight(1f)
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  DailyMetricPill(
                    label = "ጥሬ ገንዘብ • CASH",
                    value = fmtEtb(todayCashRevenue),
                    modifier = Modifier.weight(1f)
                  )
                  DailyMetricPill(
                    label = "ዲጂታል • TELEBIRR / CBE",
                    value = fmtEtb(todayDigitalRevenue),
                    modifier = Modifier.weight(1f)
                  )
                }
              }
            }
          }
        }

        // Shortcut to full historical Reports Center (Daily / Monthly / Yearly / Custom Range)
        item {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 52.dp)
              .clickable { viewModel.setManagerTab(ManagerTab.REPORTS_CENTER) }
              .testTag("daily_open_reports_center_button")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(34.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(HbWarmCream),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.Assessment,
                  contentDescription = "Reports Center",
                  tint = HbCaramel,
                  modifier = Modifier.size(18.dp)
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "የሪፖርት ማዕከል • Reports Center",
                  color = HbDarkRoast,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.ExtraBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "ወርሃዊ እና ዓመታዊ ሪፖርቶችን ይመልከቱ",
                  color = GahwaTextSecondary,
                  fontSize = 11.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Text(
                text = "ክፈት →",
                color = HbCaramel,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }

        // Compact notice ONLY when TODAY has served orders awaiting cashier verification
        if (unverifiedServedCount > 0) {
          item {
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
              border = BorderStroke(1.dp, Color(0xFFD97706)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Default.Schedule,
                  contentDescription = "Pending verification",
                  tint = Color(0xFFB45309),
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "ዛሬ $unverifiedServedCount ትዕዛዞች የካሼር ማረጋገጫ ይጠብቃሉ",
                  color = HbDarkRoast,
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f)
                )
              }
            }
          }
        }

        // Compact shortcut pill ONLY when staff accounts are waiting for approval
        if (pendingApprovalCount > 0) {
          item {
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
              border = BorderStroke(1.dp, Color(0xFFD97706)),
              modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.setManagerTab(ManagerTab.SECURITY) }
                .testTag("manager_dashboard_approvals_card")
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.AdminPanelSettings,
                  contentDescription = "Pending Staff Approvals",
                  tint = Color(0xFFB45309),
                  modifier = Modifier.size(20.dp)
                )
                Text(
                  text = "$pendingApprovalCount ሰራተኞች ማረጋገጫ ይጠብቃሉ",
                  color = HbDarkRoast,
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f)
                )
                Text(
                  text = "ክፈት →",
                  color = Color(0xFFB45309),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.ExtraBold,
                  maxLines = 1,
                  softWrap = false
                )
              }
            }
          }
        }

        // 2 & 3. TODAY'S PROFIT DONUT & HOURLY SALES (Today Only!)
        item {
          val hourlyPoints = remember(verifiedTodayOrders) {
            RevenueAnalytics.calculateHourlyTrend(verifiedTodayOrders)
          }
          val donutCard: @Composable (Modifier) -> Unit = { cardModifier ->
            Card(
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = Color.White),
              elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
              border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
              modifier = cardModifier.testTag("manager_income_chart_card")
            ) {
              Box(modifier = Modifier.padding(16.dp)) {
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
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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

        // Section Header: Today's Waiter Breakdown
        if (waiters.isNotEmpty()) {
          item {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "የዛሬ አስተናጋጆች ሪፖርት",
                color = GahwaTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "${waiters.size} ሰራተኞች",
                color = GahwaTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }

        // 4. WAITERS SERVICE BREAKDOWN LIST (Today's Verified Orders Only)
        val sortedWaiters = waiters.sortedByDescending { w ->
          verifiedTodayOrders.filter { it.waiterName.equals(w.name, ignoreCase = true) }.sumOf { it.total }
        }
        if (paneSpec.maxWidth >= 720.dp) {
          items(sortedWaiters.chunked(2), key = { row -> row.joinToString("-") { it.id } }) { rowWaiters ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
              horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              rowWaiters.forEach { waiter ->
                val waiterTodayOrders = verifiedTodayOrders
                  .filter { it.waiterName.equals(waiter.name, ignoreCase = true) }
                  .sortedByDescending { it.timestamp }
                val dynamicSections = waiterTodayOrders.map { order ->
                  val methodLabel = order.cashierVerificationMethod?.amharic
                    ?: order.paymentMethod?.amharic
                    ?: "ክፍያ"
                  val whereLabel = if (order.isTakeaway) "መውሰጃ" else "ጠረጴዛ ${order.tableNumber}"
                  HistoricalServedSection(
                    tableTitle = "#${order.orderNumber} • $whereLabel • ${timeFmt.format(Date(order.timestamp))} • $methodLabel",
                    amount = order.total,
                    itemsSummary = listOf(order.items.joinToString(" · ") { "${it.quantity}x ${it.name}" })
                  )
                }
                val liveRevenue = waiterTodayOrders.sumOf { it.total }
                val liveOrdersCount = waiterTodayOrders.size

                WaiterServiceBreakdownCard(
                  waiter = waiter.copy(revenueGenerated = liveRevenue, ordersServedToday = liveOrdersCount),
                  sections = dynamicSections,
                  onRecognize = { onRecognize(waiter) },
                  onToggleStar = { onToggleStar(waiter) },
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
          items(sortedWaiters, key = { it.id }) { waiter ->
            val waiterTodayOrders = verifiedTodayOrders
              .filter { it.waiterName.equals(waiter.name, ignoreCase = true) }
              .sortedByDescending { it.timestamp }
            val dynamicSections = waiterTodayOrders.map { order ->
              val methodLabel = order.cashierVerificationMethod?.amharic
                ?: order.paymentMethod?.amharic
                ?: "ክፍያ"
              val whereLabel = if (order.isTakeaway) "መውሰጃ" else "ጠረጴዛ ${order.tableNumber}"
              HistoricalServedSection(
                tableTitle = "#${order.orderNumber} • $whereLabel • ${timeFmt.format(Date(order.timestamp))} • $methodLabel",
                amount = order.total,
                itemsSummary = listOf(order.items.joinToString(" · ") { "${it.quantity}x ${it.name}" })
              )
            }
            val liveRevenue = waiterTodayOrders.sumOf { it.total }
            val liveOrdersCount = waiterTodayOrders.size

            WaiterServiceBreakdownCard(
              waiter = waiter.copy(revenueGenerated = liveRevenue, ordersServedToday = liveOrdersCount),
              sections = dynamicSections,
              onRecognize = { onRecognize(waiter) },
              onToggleStar = { onToggleStar(waiter) }
            )
          }
        }

        item { Spacer(modifier = Modifier.height(28.dp)) }
      }
    }
  }
}

@Composable
private fun DailyMetricPill(
  label: String,
  value: String,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(Color(0xFF431D0C))
      .border(1.dp, Color(0xFF7C3818), RoundedCornerShape(12.dp))
      .padding(horizontal = 12.dp, vertical = 10.dp)
  ) {
    Text(
      text = label,
      color = HbWarmCream.copy(alpha = 0.85f),
      fontSize = 9.5.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
    Spacer(modifier = Modifier.height(3.dp))
    Text(
      text = value,
      color = HbFrothWhite,
      fontSize = 14.sp,
      fontWeight = FontWeight.ExtraBold,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
private fun WaiterServiceBreakdownCard(
  waiter: WaiterProfile,
  sections: List<HistoricalServedSection>,
  onRecognize: () -> Unit,
  onToggleStar: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
    border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
    ) {
      // Header: Avatar, weighted Name/Meta column, right-aligned Revenue (never wraps vertically)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(HbCaramel),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = waiter.initial,
            color = HbFrothWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = waiter.name,
              color = GahwaTextPrimary,
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false)
            )
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(HbWarmCream)
                .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                text = waiter.section,
                color = HbDarkRoast,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
              )
            }
          }
          Text(
            text = "${waiter.ordersServedToday} የዛሬ ትዕዛዞች",
            color = GahwaTextSecondary,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "የዛሬ ገቢ",
            color = GahwaTextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
          )
          Text(
            text = fmtEtb(waiter.revenueGenerated),
            color = HbDarkRoast,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false
          )
        }
      }

      // Honors pills (compact, single-line)
      if (waiter.isStarOfTheDay || waiter.isRecognized) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          if (waiter.isStarOfTheDay) {
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFFEF3C7))
                .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(13.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "የቀኑ ምርጥ",
                color = Color(0xFF92400E),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
              )
            }
          }
          if (waiter.isRecognized) {
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFEDE9FE))
                .border(1.dp, Color(0xFF8B5CF6), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFF7C3AED), modifier = Modifier.size(13.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "ልዩ እውቅና",
                color = Color(0xFF5B21B6),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Today's verified transactions list
      if (sections.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFFAF2E8))
            .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
          Text(
            text = "ዛሬ የተረጋገጠ ግብይት የለም • No verified sales today",
            color = GahwaTextMuted,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          sections.forEach { section ->
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFFAF2E8))
                .border(1.dp, Color(0xFFEAD9C5), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = section.tableTitle,
                  color = GahwaTextPrimary,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f)
                )
                Text(
                  text = fmtEtb(section.amount),
                  color = HbCaramel,
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.ExtraBold,
                  maxLines = 1,
                  softWrap = false
                )
              }
              section.itemsSummary.forEach { itemText ->
                if (itemText.isNotBlank()) {
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = itemText,
                    color = GahwaTextSecondary,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Clean 48.dp touch-target action buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Box(
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (waiter.isStarOfTheDay) Color(0xFFF59E0B) else HbWarmCream)
            .border(1.dp, if (waiter.isStarOfTheDay) Color(0xFFB45309) else Color(0xFFDEC3A6), RoundedCornerShape(12.dp))
            .clickable { onToggleStar() }
            .padding(horizontal = 8.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Star,
              contentDescription = null,
              tint = if (waiter.isStarOfTheDay) HbFrothWhite else HbDarkRoast,
              modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (waiter.isStarOfTheDay) "ንቁ ኮከብ" else "ኮከብ",
              color = if (waiter.isStarOfTheDay) HbFrothWhite else HbDarkRoast,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false
            )
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (waiter.isRecognized) Color(0xFF7C3AED) else HbCaramel)
            .clickable { onRecognize() }
            .padding(horizontal = 8.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = if (waiter.isRecognized) "እውቅና አለ" else "እውቅና ስጥ",
            color = HbFrothWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
          )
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
  recipes: List<RecipeItem>,
  onAddNew: () -> Unit,
  onEditItem: (MenuItem) -> Unit,
  onLinkRecipe: (MenuItem) -> Unit
) {
  val recipeCountsByMenu = remember(recipes) {
    recipes.groupingBy { it.menuItemId }.eachCount()
  }
  val linkedCount = remember(menuItems, recipeCountsByMenu) {
    menuItems.count { (recipeCountsByMenu[it.id] ?: 0) > 0 }
  }
  val allLinked = menuItems.isNotEmpty() && linkedCount == menuItems.size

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
        // Header Row: "Menu Catalog Management" and "+ Add Item"
        item {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Menu Catalog Management",
                color = GahwaTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )

              Spacer(modifier = Modifier.width(8.dp))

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
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    softWrap = false
                  )
                }
              }
            }

            // Recipe matrix coverage pill
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (allLinked) GahwaGreenText.copy(alpha = 0.14f) else Color(0xFFD97706).copy(alpha = 0.14f),
              border = BorderStroke(
                1.dp,
                if (allLinked) GahwaGreenText.copy(alpha = 0.4f) else Color(0xFFD97706).copy(alpha = 0.4f)
              )
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
              ) {
                Icon(
                  imageVector = if (allLinked) Icons.Default.CheckCircle else Icons.Default.Warning,
                  contentDescription = null,
                  tint = if (allLinked) GahwaGreenText else Color(0xFFD97706),
                  modifier = Modifier.size(13.dp)
                )
                Text(
                  text = "$linkedCount/${menuItems.size} Linked • ከአዘገጃጀት ጋር የተያያዘ",
                  color = if (allLinked) GahwaGreenText else Color(0xFFD97706),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false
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
                  recipeCount = recipeCountsByMenu[item.id] ?: 0,
                  onEdit = { onEditItem(item) },
                  onLinkRecipe = { onLinkRecipe(item) },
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
              recipeCount = recipeCountsByMenu[item.id] ?: 0,
              onEdit = { onEditItem(item) },
              onLinkRecipe = { onLinkRecipe(item) }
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
  recipeCount: Int,
  onEdit: () -> Unit,
  onLinkRecipe: () -> Unit,
  modifier: Modifier = Modifier
) {
  val isLinked = recipeCount > 0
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
      // Food/Drink Visual Thumbnail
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

      // Middle Column: Title, Price & Category, Description, Recipe Link Pill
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
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
          )
          Text(
            text = " • ${item.category}",
            color = GahwaTextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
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

        Spacer(modifier = Modifier.height(6.dp))

        Box(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onLinkRecipe)
            .testTag("menu_item_recipe_badge_${item.id}"),
          contentAlignment = Alignment.CenterStart
        ) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isLinked) GahwaGreenText.copy(alpha = 0.14f) else Color(0xFFD97706).copy(alpha = 0.14f),
            border = BorderStroke(
              1.dp,
              if (isLinked) GahwaGreenText.copy(alpha = 0.45f) else Color(0xFFD97706).copy(alpha = 0.55f)
            )
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                imageVector = if (isLinked) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = if (isLinked) "Recipe linked" else "Link recipe ingredient",
                tint = if (isLinked) GahwaGreenText else Color(0xFFD97706),
                modifier = Modifier.size(12.dp)
              )
              Text(
                text = if (isLinked) "$recipeCount ግብዓቶች • Recipe" else "ግብዓት አገናኝ • Link Recipe",
                color = if (isLinked) GahwaGreenText else Color(0xFFD97706),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.width(6.dp))

      // Edit Button (clean circle symbol with full 48.dp touch target)
      IconButton(
        onClick = { onEdit() },
        modifier = Modifier.testTag("edit_menu_item_${item.id}")
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(HbWarmCream)
            .border(1.dp, Color(0xFFDEC3A6), CircleShape),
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
}

// -------------------------------------------------------------
// Live Queue Tab Content (Strictly Today's Active Orders Only)
// -------------------------------------------------------------
fun filterActiveLiveQueueToday(
  orders: List<CafeOrder>,
  nowMillis: Long = System.currentTimeMillis()
): List<CafeOrder> {
  val startOfToday = com.example.analytics.ReportsCenterEngine.startOfDay(nowMillis)
  val endOfToday = com.example.analytics.ReportsCenterEngine.endOfDay(nowMillis)
  return orders
    .filter {
      it.timestamp in startOfToday..endOfToday &&
        (it.status == OrderStatus.PREPARING || it.status == OrderStatus.READY)
    }
    .sortedWith(
      compareBy<CafeOrder> { it.status == OrderStatus.PREPARING }
        .thenBy { it.timestamp }
    )
}

@Composable
private fun LiveQueueTabContent(
  orders: List<CafeOrder>,
  onUpdateStatus: (String, OrderStatus) -> Unit
) {
  val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }

  val renderOrderCard: @Composable (CafeOrder, Modifier) -> Unit = { order, cardModifier ->
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
      border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
      modifier = cardModifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(GahwaGold),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = if (order.isTakeaway) "TK" else "T${order.tableNumber}",
                color = Color(0xFF1E120B),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                maxLines = 1,
                softWrap = false
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = "Order #${order.orderNumber}",
                  color = GahwaTextPrimary,
                  fontWeight = FontWeight.Bold,
                  fontSize = 15.sp,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis
                )
                if (order.isTakeaway) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .background(GahwaGold.copy(alpha = 0.2f))
                      .padding(horizontal = 6.dp, vertical = 2.dp)
                  ) {
                    Text(
                      text = "ፓኬጅ",
                      color = GahwaGold,
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      softWrap = false
                    )
                  }
                }
              }
              Text(
                text = "${order.waiterName} • ${order.tableLocation} • ${timeFmt.format(Date(order.timestamp))}",
                color = GahwaTextSecondary,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          OrderStatusBadge(status = order.status)
        }

        Spacer(modifier = Modifier.height(10.dp))

        order.items.forEach { item ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 1.5.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "• ${item.quantity}x ${item.name}",
              color = GahwaTextSecondary,
              fontSize = 13.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Text(
              text = "${(item.quantity * item.unitPrice).toInt()} ብር",
              color = GahwaTextPrimary,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              softWrap = false
            )
          }
        }

        if (order.isTakeaway && order.takeawayFee > 0) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "• የማሸጊያ ክፍያ • Takeaway fee",
              color = GahwaGold,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Text(
              text = "+${order.takeawayFee.toInt()} ብር",
              color = GahwaGold,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "ጠቅላላ: ${order.total.toInt()} ብር",
            color = GahwaGold,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.5.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )

          if (order.status == OrderStatus.PREPARING) {
            Button(
              onClick = { onUpdateStatus(order.id, OrderStatus.READY) },
              colors = ButtonDefaults.buttonColors(containerColor = GahwaGold),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .hapticPressScale(onClick = { onUpdateStatus(order.id, OrderStatus.READY) })
            ) {
              Text(
                text = "ዝግጁ • Ready",
                color = Color(0xFF1E120B),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
              )
            }
          } else if (order.status == OrderStatus.READY) {
            Button(
              onClick = { onUpdateStatus(order.id, OrderStatus.SERVED) },
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF183925)),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .hapticPressScale(onClick = { onUpdateStatus(order.id, OrderStatus.SERVED) })
            ) {
              Text(
                text = "ቀርቧል • Served",
                color = GahwaGreenText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
              )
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
          .padding(horizontal = if (paneSpec.isTabletOrWide) 12.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        item { Spacer(modifier = Modifier.height(2.dp)) }

        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(HbWarmCream)
              .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(12.dp))
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Schedule,
              contentDescription = null,
              tint = HbCaramel,
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = "የዛሬ ቀጥታ ትዕዛዞች ብቻ • Active Today",
              color = HbDarkRoast,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(HbDarkRoast)
                .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
              Text(
                text = "${orders.size}",
                color = HbFrothWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }

        if (orders.isEmpty()) {
          item {
            Card(
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
              border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 36.dp, horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Box(
                  modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(HbWarmCream),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF16A34A),
                    modifier = Modifier.size(30.dp)
                  )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                  text = "አሁን በመዘጋጀት ላይ ያለ ትዕዛዝ የለም",
                  color = HbDarkRoast,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.ExtraBold,
                  textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "No active Preparing or Ready orders right now. Completed orders are saved in Daily Report and Reports Center.",
                  color = GahwaTextSecondary,
                  fontSize = 12.sp,
                  textAlign = TextAlign.Center
                )
              }
            }
          }
        } else if (paneSpec.maxWidth >= 700.dp) {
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
// Add & Edit Dialogs
// -------------------------------------------------------------
@Composable
internal fun AddMenuItemDialog(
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
  recipeCount: Int = 0,
  onLinkRecipe: (() -> Unit)? = null,
  onDismiss: () -> Unit,
  onConfirm: (String, String, Double, String) -> Unit,
  onDelete: () -> Unit
) {
  var name by remember { mutableStateOf(item.name) }
  var category by remember { mutableStateOf(item.category) }
  var priceStr by remember { mutableStateOf("${item.price.toInt()}") }
  var desc by remember { mutableStateOf(item.description) }
  var confirmDelete by remember { mutableStateOf(false) }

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

        HorizontalDivider(
          modifier = Modifier.padding(top = 4.dp),
          color = Color(0xFFDEC3A6)
        )

        if (onLinkRecipe != null) {
          OutlinedButton(
            onClick = onLinkRecipe,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, HbCaramel.copy(alpha = 0.7f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = HbCaramel),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("edit_dialog_link_recipe_button")
          ) {
            Icon(
              imageVector = Icons.Default.Link,
              contentDescription = "Link Recipe Ingredients",
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "ግብዓቶችን አገናኝ • Recipe ($recipeCount)",
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp,
              maxLines = 1,
              softWrap = false
            )
          }
        }

        if (!confirmDelete) {
          OutlinedButton(
            onClick = { confirmDelete = true },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = GahwaRedText),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("delete_menu_item_button")
          ) {
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Delete Menu Item",
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Delete Menu Item • ሜኑ ሰርዝ",
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp
            )
          }
        } else {
          Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
            border = BorderStroke(1.dp, Color(0xFFEF4444)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = "'${item.name}' ከሜኑ ዝርዝር እስከመጨረሻው ይሰረዝ? (Delete permanently?)",
                color = GahwaRedText,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                OutlinedButton(
                  onClick = { confirmDelete = false },
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                ) {
                  Text("ተው (Keep)", color = GahwaTextPrimary, fontWeight = FontWeight.SemiBold)
                }
                Button(
                  onClick = onDelete,
                  colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFDC2626),
                    contentColor = Color.White
                  ),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("confirm_delete_menu_item_button")
                ) {
                  Text("አዎ ሰርዝ", fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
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
        n.contains("macchiato") || n.contains("milk") || n.contains("kashir") || n.contains("pent") || n.contains("አስፐሪስ"))) ->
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
        n.contains("spris") || n.contains("sprice") ||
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
  val endMillis = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 23)
    set(Calendar.MINUTE, 59)
    set(Calendar.SECOND, 59)
    set(Calendar.MILLISECOND, 999)
  }.timeInMillis

  val periodOrders = orders.filter { order ->
    (order.cashierVerified || order.paymentStatus == PaymentStatus.PAID) &&
      order.timestamp in startMillis..endMillis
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
        modifier = Modifier.weight(1f),
        horizontalAlignment = if (isDialog) Alignment.CenterHorizontally else Alignment.Start
      ) {
        Text(
          text = "የትርፍ ክፍፍል • Profit",
          color = Color(0xFF1E293B),
          fontSize = 17.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = if (isDialog) TextAlign.Center else TextAlign.Start
        )
        Text(
          text = "በምግብና መጠጥ ምድብ",
          color = Color(0xFF64748B),
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = if (isDialog) TextAlign.Center else TextAlign.Start
        )
      }
      if (!isDialog && onExpand != null) {
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(HbWarmCream)
            .clickable { onExpand() }
            .padding(horizontal = 10.dp, vertical = 12.dp)
            .testTag("expand_income_chart_btn"),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.PieChart,
            contentDescription = "Expand Chart",
            tint = HbCaramel,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "ሰፋ",
            color = HbDarkRoast,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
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
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (isSelected) Color(0xFF0F172A) else Color.Transparent)
            .clickable { selectedTimeframe = tf }
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .testTag("timeframe_${tf.name.lowercase()}_tab"),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "${tf.labelEn} (${tf.labelAm})",
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color.White else Color(0xFF64748B),
            maxLines = 1,
            softWrap = false,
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

// -------------------------------------------------------------
// Manager Staff Registration, Work Control & Approvals Tab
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
  val staffInvites by viewModel.staffInvites.collectAsState()
  val hasRegisteredManager by viewModel.hasRegisteredManager.collectAsState()
  val activeCafeId by viewModel.activeCafeId.collectAsState()
  val activeCafeName by viewModel.activeCafeName.collectAsState()
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val scope = rememberCoroutineScope()

  var searchQuery by remember { mutableStateOf("") }
  var selectedRoleFilter by remember { mutableStateOf("All") }
  var showAddStaffDialog by remember { mutableStateOf(false) }
  var showCreateInviteDialog by remember { mutableStateOf(false) }
  var accountForWorkEdit by remember { mutableStateOf<RegisteredStaffAccount?>(null) }
  var accountToDelete by remember { mutableStateOf<RegisteredStaffAccount?>(null) }

  val staffOnlyAccounts = remember(registeredAccounts) {
    registeredAccounts.filter { acc ->
      val rl = acc.role.lowercase()
      !rl.contains("manager") && !acc.role.contains("ስራ አስኪያጅ")
    }
  }

  val filteredAccounts = remember(staffOnlyAccounts, searchQuery, selectedRoleFilter) {
    staffOnlyAccounts.filter { acc ->
      val matchesSearch = searchQuery.isBlank() ||
        acc.fullName.contains(searchQuery, ignoreCase = true) ||
        acc.phone.contains(searchQuery, ignoreCase = true) ||
        acc.email.contains(searchQuery, ignoreCase = true) ||
        acc.role.contains(searchQuery, ignoreCase = true)

      val roleLower = acc.role.lowercase()
      val matchesFilter = when (selectedRoleFilter) {
        "Waiter" -> roleLower.contains("wait") || roleLower.contains("አስተናጋጅ")
        "Cashier" -> roleLower.contains("cashier") || roleLower.contains("ገንዘብ") || roleLower.contains("ካሼር")
        "Chef" -> roleLower.contains("chef") || roleLower.contains("kitchen") || roleLower.contains("ማብሰያ") || roleLower.contains("ሼፍ")
        else -> true
      }
      matchesSearch && matchesFilter
    }.sortedWith(
      compareByDescending<RegisteredStaffAccount> { !it.isApproved }
        .thenBy { it.fullName }
    )
  }

  val roleFilters = listOf("All", "Waiter", "Cashier", "Chef")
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
                text = "Control Google-linked staff accounts, approvals & work roles",
                color = HbCaramel,
                fontSize = 11.5.sp
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          val pendingStaffCount = staffOnlyAccounts.count { !it.isApproved }
          val approvedStaffCount = staffOnlyAccounts.count { it.isApproved }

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
                text = "${staffOnlyAccounts.size} Staff • ሰራተኞች",
                color = HbFrothWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }

            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFDCFCE7))
                .border(1.dp, Color(0xFF86EFAC), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
              Text(
                text = "$approvedStaffCount Approved",
                color = Color(0xFF15803D),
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
        }
      }
    }

    // 1b. Cafe Workspace & Unique Personal Single-Use Staff Invite Codes
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("manager_cafe_code_card")
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Personal Single-Use Staff Codes • ለእያንዳንዱ ሰራተኛ የተለየ ኮድ",
                color = HbCaramel,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = activeCafeName.ifBlank { "Gahwa Cafe Workspace" },
                color = HbDarkRoast,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
              )
            }
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(HbDarkRoast)
                .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Text(
                text = "ID: ${activeCafeId.ifBlank { "PENDING" }}",
                color = HbWarmCream,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("manager_cafe_code_text")
              )
            }
          }

          Text(
            text = "Shared team codes are disabled. Create a unique 1-time invite code per staff member (or add them directly with '+ Add' below).",
            color = GahwaTextSecondary,
            fontSize = 11.5.sp,
            lineHeight = 16.sp
          )

          Button(
            onClick = { showCreateInviteDialog = true },
            enabled = activeCafeId.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("generate_staff_invite_btn")
          ) {
            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Generate Personal Invite Code • የተለየ ኮድ ፍጠር", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
          }

          if (staffInvites.isNotEmpty()) {
            HorizontalDivider(color = Color(0xFFDEC3A6))
            Text(
              text = "Generated Invites (${staffInvites.size})",
              color = HbDarkRoast,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              staffInvites.forEach { invite ->
                val isUsed = invite.isUsed
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isUsed) Color(0xFFF3F4F6) else HbWarmCream)
                    .border(
                      1.dp,
                      if (isUsed) Color(0xFFD1D5DB) else Color(0xFFDEC3A6),
                      RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("staff_invite_row_${invite.code}"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      Text(
                        text = invite.code,
                        color = if (isUsed) Color(0xFF6B7280) else HbDarkRoast,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                      )
                      Box(
                        modifier = Modifier
                          .clip(RoundedCornerShape(6.dp))
                          .background(if (isUsed) Color(0xFFE5E7EB) else Color(0xFFDCFCE7))
                          .padding(horizontal = 6.dp, vertical = 2.dp)
                      ) {
                        Text(
                          text = if (isUsed) "Used" else "1-Time Active",
                          color = if (isUsed) Color(0xFF4B5563) else Color(0xFF15803D),
                          fontSize = 10.sp,
                          fontWeight = FontWeight.Bold
                        )
                      }
                    }
                    Text(
                      text = "${invite.staffName} • ${invite.assignedRole}",
                      color = GahwaTextSecondary,
                      fontSize = 11.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    if (isUsed && invite.usedByEmail.isNotBlank()) {
                      Text(
                        text = "Redeemed by ${invite.usedByEmail}",
                        color = Color(0xFF6B7280),
                        fontSize = 10.sp
                      )
                    }
                  }

                  if (!isUsed) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      IconButton(
                        onClick = {
                          clipboardManager.setText(AnnotatedString(invite.code))
                          scope.launch {
                            snackbarHostState.showSnackbar("Copied ${invite.staffName}'s code: ${invite.code}")
                          }
                        },
                        modifier = Modifier
                          .size(40.dp)
                          .testTag("copy_invite_btn_${invite.code}")
                      ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy invite code", tint = HbCaramel, modifier = Modifier.size(18.dp))
                      }
                      IconButton(
                        onClick = {
                          val cafeTitle = activeCafeName.ifBlank { "Gahwa Cafe" }
                          val shareText = "Hi ${invite.staffName}, join $cafeTitle (${invite.assignedRole}).\n\nYour personal 1-time Invite Code: ${invite.code}\n\nOpen Gahwa Cafe -> Sign up -> select ${invite.assignedRole} -> enter this code and sign up with Google."
                          val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "$cafeTitle Personal Invite Code")
                            putExtra(Intent.EXTRA_TEXT, shareText)
                          }
                          runCatching {
                            context.startActivity(Intent.createChooser(intent, "Share Personal Invite Code"))
                          }
                        },
                        modifier = Modifier
                          .size(40.dp)
                          .testTag("share_invite_btn_${invite.code}")
                      ) {
                        Icon(Icons.Default.Share, contentDescription = "Share invite code", tint = HbDarkRoast, modifier = Modifier.size(18.dp))
                      }
                      IconButton(
                        onClick = {
                          viewModel.revokeStaffInvite(invite.code)
                          scope.launch {
                            snackbarHostState.showSnackbar("Revoked invite ${invite.code}")
                          }
                        },
                        modifier = Modifier
                          .size(40.dp)
                          .testTag("revoke_invite_btn_${invite.code}")
                      ) {
                        Icon(Icons.Default.Delete, contentDescription = "Revoke invite code", tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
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
        val roleLower = account.role.lowercase()
        val isManager = roleLower.contains("manager") || roleLower.contains("ስራ አስኪያጅ")
        val isWaiter = roleLower.contains("wait") || roleLower.contains("አስተናጋጅ")
        val isCashier = roleLower.contains("cashier") || roleLower.contains("ገንዘብ") || roleLower.contains("ካሼር")
        val isChef = roleLower.contains("chef") || roleLower.contains("kitchen") || roleLower.contains("ማብሰያ") || roleLower.contains("ሼፍ")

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
          isChef -> "Kitchen Prep & Barista Station • የወጥ ቤት ዝግጅት"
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
          border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
          modifier = cardModifier
            .fillMaxWidth()
            .testTag("staff_account_card_${account.id}")
        ) {
          Column(modifier = Modifier.padding(14.dp)) {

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

              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(Color(0xFFEFF6FF))
                  .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(8.dp))
                  .padding(horizontal = 8.dp, vertical = 4.dp)
              ) {
                Text(
                  text = "Google",
                  color = Color(0xFF1D4ED8),
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold
                )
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

            if (!isManager) {
              Spacer(modifier = Modifier.height(10.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                OutlinedButton(
                  onClick = { accountForWorkEdit = account },
                  border = BorderStroke(1.dp, HbCaramel),
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("edit_work_btn_${account.id}")
                ) {
                  Icon(Icons.Default.Work, contentDescription = null, tint = HbCaramel, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Work / Role", color = HbDarkRoast, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }

                IconButton(
                  onClick = { accountToDelete = account },
                  modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFEE2E2))
                    .testTag("delete_user_btn_${account.id}")
                ) {
                  Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remove user",
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(20.dp)
                  )
                }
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

  // Dialog 1: Edit Registered User's Work / Role & Section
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
    var newRole by remember { mutableStateOf("Waitstaff / አስተናጋጅ") }
    var newSection by remember { mutableStateOf("ውስጥ") }
    var errMsg by remember { mutableStateOf<String?>(null) }

    val roleOptions = listOf(
      "Waitstaff / አስተናጋጅ",
      "Cashier / ገንዘብ ያዥ",
      "Chef / Barista / ማብሰያ"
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
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xFFF0FDF4))
              .border(1.dp, Color(0xFF86EFAC), RoundedCornerShape(10.dp))
              .padding(10.dp)
          ) {
            Text(
              text = "Pre-Approved Instant Access: Staff added here are approved automatically — they just tap Sign in with Google without waiting or needing a Cafe Code.",
              color = Color(0xFF15803D),
              fontSize = 11.5.sp,
              lineHeight = 16.sp,
              fontWeight = FontWeight.Medium
            )
          }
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
            label = { Text("Google Email Address • የጉግል ኢሜይል") },
            placeholder = { Text("staff@gmail.com") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("manager_add_staff_contact")
          )
          Text("Work Position (የስራ ዘርፍ):", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = HbDarkRoast)
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            roleOptions.forEach { roleOpt ->
              val shortLabel = when {
                roleOpt.contains("Waitstaff") -> "Waiter"
                roleOpt.contains("Cashier") -> "Cashier"
                else -> "Chef"
              }
              FilterChip(
                selected = newRole == roleOpt,
                onClick = {
                  newRole = roleOpt
                  errMsg = null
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
            val autoGoogleLinkPin = "G${(100000..999999).random()}"
            viewModel.registerStaffByManager(
              fullName = newName,
              email = newContact.trim().lowercase(),
              phone = newPhone,
              role = newRole,
              pin = autoGoogleLinkPin,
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

  // Dialog 5: Generate Unique Personal Single-Use Staff Invite Code
  if (showCreateInviteDialog) {
    var inviteStaffName by remember { mutableStateOf("") }
    var inviteRole by remember { mutableStateOf("Waitstaff / አስተናጋጅ") }
    var inviteSection by remember { mutableStateOf("ውስጥ") }
    var inviteError by remember { mutableStateOf<String?>(null) }

    val inviteRoles = listOf(
      "Waitstaff / አስተናጋጅ",
      "Cashier / ገንዘብ ያዥ",
      "Chef / Barista / ማብሰያ"
    )

    AlertDialog(
      onDismissRequest = { showCreateInviteDialog = false },
      containerColor = GahwaDialogBg,
      shape = RoundedCornerShape(20.dp),
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Security, contentDescription = null, tint = HbCaramel)
          Spacer(modifier = Modifier.width(8.dp))
          Text("New Personal Code • የተለየ ኮድ", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = HbDarkRoast)
        }
      },
      text = {
        ProvideSafeTextToolbar {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Generates a unique single-use code (GHW-XXXX-XXXX) locked to one person & role. Once used, it cannot be reused.",
              color = GahwaTextSecondary,
              fontSize = 11.5.sp,
              lineHeight = 16.sp
            )
            OutlinedTextField(
              value = inviteStaffName,
              onValueChange = { inviteStaffName = it; inviteError = null },
              label = { Text("Staff Member Name • የሰራተኛ ስም") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("invite_staff_name_input")
            )
            Text("Assigned Role (የስራ ዘርፍ):", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = HbDarkRoast)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              inviteRoles.forEach { rOpt ->
                val shortLabel = when {
                  rOpt.contains("Waitstaff") -> "Waiter"
                  rOpt.contains("Cashier") -> "Cashier"
                  else -> "Chef"
                }
                FilterChip(
                  selected = inviteRole == rOpt,
                  onClick = { inviteRole = rOpt },
                  label = { Text(shortLabel, fontSize = 11.5.sp) }
                )
              }
            }
            if (inviteRole.contains("Waitstaff")) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ውስጥ", "ውጪ").forEach { sec ->
                  FilterChip(
                    selected = inviteSection == sec,
                    onClick = { inviteSection = sec },
                    label = { Text(sec, fontSize = 11.5.sp) }
                  )
                }
              }
            }
            inviteError?.let {
              Text(text = it, color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.createStaffInvite(
              staffName = inviteStaffName,
              assignedRole = inviteRole,
              waiterSection = inviteSection,
              onSuccess = { created ->
                showCreateInviteDialog = false
                clipboardManager.setText(AnnotatedString(created.code))
                scope.launch {
                  snackbarHostState.showSnackbar("Created & copied code ${created.code} for ${created.staffName}")
                }
              },
              onError = { err -> inviteError = err }
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
          modifier = Modifier.testTag("confirm_create_invite_btn")
        ) {
          Text("Create Code")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCreateInviteDialog = false }) {
          Text("Cancel", color = HbDarkRoast)
        }
      }
    )
  }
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
  hasNotifPermission: Boolean,
  bgAlertsEnabled: Boolean,
  onToggleBgAlerts: (Boolean) -> Unit,
  onRequestPermission: () -> Unit,
  onTestNotification: () -> Unit,
  onDismiss: () -> Unit,
  onRestockClick: () -> Unit,
  onDismissAlert: (String) -> Unit,
  onDismissAllAlerts: () -> Unit,
  onApproveStaff: (RegisteredStaffAccount) -> Unit
) {
  val sortedAlerts = remember(alerts) {
    alerts.sortedWith(
      compareBy<LowStockAlert> { it.currentStock > 0.0 }
        .thenBy { it.currentStock }
    )
  }

  val hasAnyNotifications = alerts.isNotEmpty() || pendingApprovalAccounts.isNotEmpty()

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
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Card(
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (hasNotifPermission && bgAlertsEnabled) Color(0xFFF0FDF4) else Color(0xFFFFFBEB)
          ),
          border = BorderStroke(
            1.dp,
            if (hasNotifPermission && bgAlertsEnabled) Color(0xFF86EFAC) else Color(0xFFFCD34D)
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Background Alerts (መተግበሪያ ሲዘጋ)",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = HbDarkRoast
                )
                Text(
                  text = if (!hasNotifPermission) {
                    "Permission off — tap Settings to allow alerts"
                  } else if (bgAlertsEnabled) {
                    "Checks stock, approvals & EOD every 15 min"
                  } else {
                    "Paused while app is closed"
                  },
                  fontSize = 10.5.sp,
                  color = GahwaTextSecondary
                )
              }
              Switch(
                checked = bgAlertsEnabled,
                onCheckedChange = onToggleBgAlerts,
                modifier = Modifier.testTag("background_alerts_switch")
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              if (!hasNotifPermission) {
                OutlinedButton(
                  onClick = onRequestPermission,
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier
                    .height(48.dp)
                    .weight(1f)
                    .testTag("enable_notifications_settings_btn")
                ) {
                  Text("Settings", fontSize = 11.5.sp, color = HbCaramel, fontWeight = FontWeight.Bold)
                }
              }
              OutlinedButton(
                onClick = onTestNotification,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                  .height(48.dp)
                  .weight(1f)
                  .testTag("test_notification_btn")
              ) {
                Text("Test Alert", fontSize = 11.5.sp, color = HbDarkRoast, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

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


