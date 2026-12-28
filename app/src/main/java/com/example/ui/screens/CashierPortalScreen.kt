package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.sp
import com.example.model.CafeOrder
import com.example.model.OrderStatus
import com.example.model.CashierTab
import com.example.model.CloudSyncStatus
import com.example.model.ServewareStatus
import com.example.model.formatEtbAmount
import com.example.model.todayDateLabel
import com.example.ui.CafeViewModel
import com.example.ui.theme.AdaptiveContainer
import com.example.ui.theme.GahwaAmberBg
import com.example.ui.theme.GahwaAmberBorder
import com.example.ui.theme.GahwaAmberText
import com.example.ui.theme.GahwaCardInnerBg
import com.example.ui.theme.GahwaCoffeeVignette
import com.example.ui.theme.GahwaDialogBg
import com.example.ui.theme.GahwaGreenBg
import com.example.ui.theme.GahwaGreenBorder
import com.example.ui.theme.GahwaGreenText
import com.example.ui.theme.GahwaRedBg
import com.example.ui.theme.GahwaRedBorder
import com.example.ui.theme.GahwaRedText
import com.example.ui.theme.GahwaSolidCardBorder
import com.example.ui.theme.GahwaTextMuted
import com.example.ui.theme.GahwaTextSecondary
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import kotlinx.coroutines.launch

@Composable
fun CashierPortalScreen(
  viewModel: CafeViewModel,
  onBackToHome: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler {
    onBackToHome()
  }

  val orders by viewModel.orders.collectAsState()
  val waiters by viewModel.waiters.collectAsState()
  val servewareRecords by viewModel.servewareRecords.collectAsState()
  val shiftReconciliations by viewModel.shiftReconciliations.collectAsState()
  val currentUser by viewModel.currentUser.collectAsState()
  val activeCashierName = currentUser.fullName.ifBlank { "Cashier (ካሼር)" }
  val syncStatus by viewModel.syncStatus.collectAsState()

  var currentTab by remember { mutableStateOf(CashierTab.PENDING) }
  var orderPendingDelete by remember { mutableStateOf<CafeOrder?>(null) }
  var orderPendingArchive by remember { mutableStateOf<CafeOrder?>(null) }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  // Calculations - Active Order Verification Pipeline (Archived orders stay intact in Reports & EOD)
  val pendingOrders = orders.filter { !it.cashierVerified && it.status != OrderStatus.ARCHIVED }
  val verifiedOrders = orders.filter { it.cashierVerified && it.status != OrderStatus.ARCHIVED }
  val activeOrders = pendingOrders + verifiedOrders
  val totalPendingAmount = pendingOrders.sumOf { it.total }
  val totalVerifiedAmount = verifiedOrders.sumOf { it.total }
  val totalOrdersAmount = activeOrders.sumOf { it.total }
  val pendingServewareCount = servewareRecords.count { it.status != ServewareStatus.CASHIER_VERIFIED }
  val todayLabel = remember { todayDateLabel() }
  val eodReconciliations = remember(orders, waiters, shiftReconciliations, todayLabel) {
    viewModel.getAllWaitersShiftReconciliations(todayLabel)
  }
  val pendingEodCount = eodReconciliations.count { !it.cashierVerified && (it.totalOrders > 0 || it.isSubmitted) }

  AdaptiveContainer(
    modifier = modifier
      .fillMaxSize()
      .background(GahwaCoffeeVignette)
  ) { _ ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize(),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
      // Slim Elevated Top Navigation Header (full width)
      CashierHeader(
        activeCashierName = activeCashierName,
        syncStatus = syncStatus,
        onBack = onBackToHome
      )

      // Sleek Horizontal-Scrolling Bilingual Pill Tab Bar (Zero vertical wrapping)
      M3Surface(
        color = HbWarmCream,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
      ) {
        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.Center
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .widthIn(max = 960.dp)
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            CashierTab.entries.forEach { tab ->
              val selected = currentTab == tab
              val badgeCount = when (tab) {
                CashierTab.PENDING -> pendingOrders.size
                CashierTab.VERIFIED -> verifiedOrders.size
                CashierTab.SERVEWARE -> pendingServewareCount
                CashierTab.EOD_COLLECTIONS -> pendingEodCount
              }
              val tabLabel = when (tab) {
                CashierTab.PENDING -> "ማረጋገጫ • Pending"
                CashierTab.VERIFIED -> "የተረጋገጡ • Verified"
                CashierTab.SERVEWARE -> "ዕቃዎች • Serveware"
                CashierTab.EOD_COLLECTIONS -> "የቀን ሂሳብ • EOD"
              }
              val isAlertBadge = (tab == CashierTab.PENDING || tab == CashierTab.SERVEWARE || tab == CashierTab.EOD_COLLECTIONS)
              Row(
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(if (selected) HbDarkRoast else HbFrothWhite)
                  .border(
                    width = 1.dp,
                    color = if (selected) HbDarkRoast else GahwaSolidCardBorder,
                    shape = RoundedCornerShape(14.dp)
                  )
                  .clickable { currentTab = tab }
                  .padding(horizontal = 14.dp, vertical = 10.dp)
                  .testTag("cashier_tab_${tab.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = tabLabel,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                  fontSize = 12.sp,
                  maxLines = 1,
                  softWrap = false,
                  color = if (selected) HbFrothWhite else HbDarkRoast
                )
                if (badgeCount > 0) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(10.dp))
                      .background(
                        if (isAlertBadge) GahwaRedText
                        else if (selected) HbCaramel
                        else GahwaSolidCardBorder
                      )
                      .padding(horizontal = 7.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = "$badgeCount",
                      color = if (isAlertBadge || selected) HbFrothWhite else HbDarkRoast,
                      fontSize = 10.5.sp,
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
      }

      // Full-height top-anchored Tab Content with centered full-width cards
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
      ) {
        when (currentTab) {
          CashierTab.PENDING -> {
            PendingOrdersView(
              orders = pendingOrders,
              metricsHeader = {
                CashierMetricsBar(
                  pendingCount = pendingOrders.size,
                  pendingAmount = totalPendingAmount,
                  verifiedCount = verifiedOrders.size,
                  verifiedAmount = totalVerifiedAmount,
                  totalCount = activeOrders.size,
                  totalAmount = totalOrdersAmount
                )
              },
              onVerifyOrderToKitchen = { order ->
                viewModel.verifyOrderByCashier(order.id, activeCashierName)
                scope.launch {
                  snackbarHostState.showSnackbar("ትዕዛዝ #${order.orderNumber} ተረጋገጠ! በቀጥታ ወደ ሼፍ ክፍል ተልኳል።")
                }
              },
              onDeleteOrder = { order -> orderPendingDelete = order }
            )
          }

          CashierTab.VERIFIED -> {
            VerifiedOrdersView(
              orders = verifiedOrders,
              metricsHeader = {
                CashierMetricsBar(
                  pendingCount = pendingOrders.size,
                  pendingAmount = totalPendingAmount,
                  verifiedCount = verifiedOrders.size,
                  verifiedAmount = totalVerifiedAmount,
                  totalCount = activeOrders.size,
                  totalAmount = totalOrdersAmount
                )
              },
              onArchiveOrder = { order -> orderPendingArchive = order }
            )
          }

          CashierTab.SERVEWARE -> {
            CashierServewareVerificationView(
              servewareRecords = servewareRecords,
              activeCashierName = activeCashierName,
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
              }
            )
          }

          CashierTab.EOD_COLLECTIONS -> {
            CashierEodCollectionsView(
              reconciliations = eodReconciliations,
              servewareRecords = servewareRecords,
              activeCashierName = activeCashierName,
              todayLabel = todayLabel,
              onVerifyWaiterShift = { waiterName, collectedCash, verifiedDigitalAmount, note ->
                viewModel.verifyWaiterShiftByCashier(
                  waiterName = waiterName,
                  cashierName = activeCashierName,
                  collectedCash = collectedCash,
                  verifiedDigitalAmount = verifiedDigitalAmount,
                  note = note,
                  dateLabel = todayLabel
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

      orderPendingDelete?.let { target ->
        AlertDialog(
          onDismissRequest = { orderPendingDelete = null },
          containerColor = GahwaDialogBg,
          shape = RoundedCornerShape(20.dp),
          title = {
            Text(
              text = "ትዕዛዝ #${target.orderNumber} ይሰረዝ?",
              color = HbDarkRoast,
              fontWeight = FontWeight.Bold,
              fontSize = 18.sp
            )
          },
          text = {
            Text(
              text = "ይህ ትዕዛዝ (አስተናጋጅ: ${target.waiterName} • ${"%,.2f".format(target.total)} ብር) በካሼር ይሰረዛል፣ ክምችቱም ይመለሳል። እርግጠኛ ነዎት?",
              color = GahwaTextSecondary,
              fontSize = 13.5.sp
            )
          },
          confirmButton = {
            Button(
              onClick = {
                val toDelete = target
                orderPendingDelete = null
                val deleted = viewModel.deleteOrder(toDelete.id)
                scope.launch {
                  if (deleted != null) {
                    val res = snackbarHostState.showSnackbar(
                      message = "ትዕዛዝ #${toDelete.orderNumber} በካሼር ተሰርዟል",
                      actionLabel = "መልስ (UNDO)",
                      duration = SnackbarDuration.Short
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                      viewModel.restoreOrder(deleted)
                    }
                  } else {
                    snackbarHostState.showSnackbar("ትዕዛዝ መሰረዝ የሚችለው የካሼር መለያ ብቻ ነው")
                  }
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = GahwaRedText, contentColor = Color.White),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("confirm_cashier_delete_order_btn")
            ) {
              Text("ሰርዝ (Delete)", fontWeight = FontWeight.Bold)
            }
          },
          dismissButton = {
            TextButton(onClick = { orderPendingDelete = null }) {
              Text("ተመለስ (Cancel)", color = HbDarkRoast)
            }
          }
        )
      }

      orderPendingArchive?.let { target ->
        AlertDialog(
          onDismissRequest = { orderPendingArchive = null },
          containerColor = GahwaDialogBg,
          shape = RoundedCornerShape(20.dp),
          title = {
            Text(
              text = "ትዕዛዝ #${target.orderNumber} ይጠናቀቅ እና ይመዝገብ?",
              color = HbDarkRoast,
              fontWeight = FontWeight.Bold,
              fontSize = 17.sp
            )
          },
          text = {
            Text(
              text = "ይህ የተረጋገጠ ትዕዛዝ (${"%,.2f".format(target.total)} ብር) ከካሼር ንቁ ዝርዝር ይነሳል፣ ነገር ግን ሙሉ የገንዘብ መረጃው ለዕለት፣ ወርሃዊ እና ዓመታዊ ሪፖርቶች በአስተማማኝ ሁኔታ ተመዝግቦ ይቆያል።",
              color = GahwaTextSecondary,
              fontSize = 13.5.sp
            )
          },
          confirmButton = {
            Button(
              onClick = {
                val toArchive = target
                val previousStatus = toArchive.status
                orderPendingArchive = null
                val archived = viewModel.archiveOrderByCashier(toArchive.id, activeCashierName)
                scope.launch {
                  if (archived != null) {
                    val res = snackbarHostState.showSnackbar(
                      message = "ትዕዛዝ #${toArchive.orderNumber} በታሪክ መዝገብ ተቀምጧል (Archived)",
                      actionLabel = "መልስ (UNDO)",
                      duration = SnackbarDuration.Short
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                      viewModel.restoreArchivedOrder(toArchive.id, previousStatus)
                    }
                  } else {
                    snackbarHostState.showSnackbar("ትዕዛዝ ማጠናቀቅ የሚችለው የካሼር መለያ ብቻ ነው")
                  }
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0369A1), contentColor = Color.White),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("confirm_cashier_archive_order_btn")
            ) {
              Text("አጠናቅቅ • Archive", fontWeight = FontWeight.Bold)
            }
          },
          dismissButton = {
            TextButton(onClick = { orderPendingArchive = null }) {
              Text("ተመለስ (Cancel)", color = HbDarkRoast)
            }
          }
        )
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
  activeCashierName: String,
  syncStatus: CloudSyncStatus,
  onBack: () -> Unit
) {
  M3Surface(
    modifier = Modifier.fillMaxWidth(),
    color = HbFrothWhite,
    shadowElevation = 2.dp
  ) {
    Box(
      modifier = Modifier.fillMaxWidth(),
      contentAlignment = Alignment.Center
    ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 960.dp)
        .padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f)
      ) {
        Box(
          modifier = Modifier
            .size(48.dp)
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
        Text(
          text = "የካሼር ክፍል",
          fontSize = 17.5.sp,
          fontWeight = FontWeight.Bold,
          color = HbDarkRoast,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(GahwaGreenBg)
            .border(BorderStroke(1.dp, GahwaGreenBorder), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
          Text(
            text = "CASHIER",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = GahwaGreenText,
            maxLines = 1,
            softWrap = false
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        // Read-only signed-in cashier pill
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(HbWarmCream)
            .border(1.dp, GahwaSolidCardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            tint = HbCaramel,
            modifier = Modifier.size(15.dp)
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = activeCashierName.takeWhile { it != '(' }.trim().ifBlank { "Cashier" },
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = HbDarkRoast,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
        }

        // Compact cloud sync indicator
        val syncBg = when (syncStatus) {
          CloudSyncStatus.CONNECTED -> GahwaGreenBg
          CloudSyncStatus.CONNECTING -> GahwaAmberBg
          CloudSyncStatus.LOCAL_ONLY -> HbWarmCream
          CloudSyncStatus.ERROR -> GahwaRedBg
        }
        val syncColor = when (syncStatus) {
          CloudSyncStatus.CONNECTED -> GahwaGreenText
          CloudSyncStatus.CONNECTING -> GahwaAmberText
          CloudSyncStatus.LOCAL_ONLY -> HbCaramel
          CloudSyncStatus.ERROR -> GahwaRedText
        }
        val syncIcon = when (syncStatus) {
          CloudSyncStatus.CONNECTED -> Icons.Default.CloudDone
          CloudSyncStatus.CONNECTING -> Icons.Default.CloudSync
          CloudSyncStatus.LOCAL_ONLY,
          CloudSyncStatus.ERROR -> Icons.Default.CloudOff
        }
        val syncLabel = when (syncStatus) {
          CloudSyncStatus.CONNECTED -> "Cloud Synced"
          CloudSyncStatus.CONNECTING -> "Syncing"
          CloudSyncStatus.LOCAL_ONLY -> "Local Only"
          CloudSyncStatus.ERROR -> "Sync Error"
        }
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(syncBg)
            .border(1.dp, syncColor.copy(alpha = 0.35f), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = syncIcon,
            contentDescription = syncLabel,
            tint = syncColor,
            modifier = Modifier.size(17.dp)
          )
        }
      }
    }
    }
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
      .padding(bottom = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    MetricItemCard(
      title = "በመጠባበቅ ላይ",
      subtitle = "$pendingCount ትዕዛዝ",
      amount = pendingAmount,
      icon = Icons.Default.HourglassTop,
      containerColor = if (pendingCount > 0) GahwaAmberBg else HbWarmCream,
      accentColor = if (pendingCount > 0) GahwaAmberText else HbCaramel,
      modifier = Modifier.weight(1f)
    )

    MetricItemCard(
      title = "የተረጋገጡ",
      subtitle = "$verifiedCount ትዕዛዝ",
      amount = verifiedAmount,
      icon = Icons.Default.Restaurant,
      containerColor = GahwaGreenBg,
      accentColor = GahwaGreenText,
      modifier = Modifier.weight(1f)
    )

    MetricItemCard(
      title = "ጠቅላላ",
      subtitle = "$totalCount ትዕዛዝ",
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
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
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
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(14.dp)
        )
      }
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = "${formatEtbAmount(amount)} ብር",
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Bold,
        color = accentColor,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = subtitle,
        fontSize = 10.sp,
        color = GahwaTextMuted,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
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
  metricsHeader: @Composable () -> Unit,
  onVerifyOrderToKitchen: (CafeOrder) -> Unit,
  onDeleteOrder: (CafeOrder) -> Unit
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Top),
    horizontalAlignment = Alignment.CenterHorizontally,
    contentPadding = PaddingValues(bottom = 24.dp)
  ) {
    item {
      Box(modifier = Modifier.widthIn(max = 780.dp).fillMaxWidth()) {
        metricsHeader()
      }
    }
    if (orders.isEmpty()) {
      item {
        Box(modifier = Modifier.widthIn(max = 780.dp).fillMaxWidth()) {
          PendingOrdersEmptyCard()
        }
      }
    } else {
      items(orders, key = { it.id }) { order ->
        Box(modifier = Modifier.widthIn(max = 780.dp).fillMaxWidth()) {
          PendingOrderCard(
            order = order,
            onVerifyOrderToKitchen = { onVerifyOrderToKitchen(order) },
            onDelete = { onDeleteOrder(order) }
          )
        }
      }
    }
  }
}

@Composable
private fun PendingOrdersEmptyCard() {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 8.dp),
    colors = CardDefaults.cardColors(containerColor = HbWarmCream),
    border = BorderStroke(1.dp, GahwaSolidCardBorder),
    shape = RoundedCornerShape(20.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(28.dp),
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

@Composable
private fun PendingOrderCard(
  order: CafeOrder,
  onVerifyOrderToKitchen: () -> Unit,
  onDelete: () -> Unit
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
      // Top info row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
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
              fontSize = 13.5.sp,
              maxLines = 1,
              softWrap = false
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          if (order.isTakeaway) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(GahwaAmberBg)
                .border(1.dp, GahwaAmberBorder, RoundedCornerShape(6.dp))
                .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
              Text(
                text = "የታሸገ • Takeaway",
                color = GahwaAmberText,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
              )
            }
          } else {
            Text(
              text = "ጠረጴዛ ${order.tableNumber} • ${order.tableLocation}",
              color = HbDarkRoast,
              fontWeight = FontWeight.Bold,
              fontSize = 13.5.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          if (order.syncPending) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(GahwaAmberBg)
                .border(BorderStroke(1.dp, GahwaAmberBorder), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                text = "በስልክ",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = GahwaAmberText,
                maxLines = 1,
                softWrap = false
              )
            }
          } else if (order.isSyncedToCloud) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(GahwaGreenBg)
                .border(BorderStroke(1.dp, GahwaGreenBorder), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                text = "ተገናኝቷል",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = GahwaGreenText,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "አስተናጋጅ: ${order.waiterName}",
        color = HbCaramel,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )

      Spacer(modifier = Modifier.height(8.dp))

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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "${item.quantity}x ${item.name}",
              fontSize = 13.sp,
              color = HbDarkRoast,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Text(
              text = "${"%,.2f".format(item.totalPrice)} ብር",
              fontSize = 13.sp,
              color = HbCaramel,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              softWrap = false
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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "የማሸጊያ ክፍያ (10 ብር/መጠጥ)",
              fontSize = 12.sp,
              color = GahwaAmberText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Text(
              text = "+${"%,.2f".format(order.takeawayFee)} ብር",
              fontSize = 12.sp,
              color = GahwaAmberText,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false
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
            .padding(horizontal = 8.dp, vertical = 6.dp),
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
            color = HbDarkRoast,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
      }

      // Total & Action Verification Button
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "ጠቅላላ ሂሳብ",
            fontSize = 11.sp,
            color = GahwaTextMuted,
            maxLines = 1,
            softWrap = false
          )
          Text(
            text = "${"%,.2f".format(order.total)} ብር",
            fontSize = 16.5.sp,
            fontWeight = FontWeight.Bold,
            color = HbDarkRoast,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(GahwaRedBg)
              .border(BorderStroke(1.dp, GahwaRedBorder), RoundedCornerShape(10.dp))
              .clickable(onClick = onDelete)
              .testTag("cashier_delete_order_btn_${order.id}"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Delete Order",
              tint = GahwaRedText,
              modifier = Modifier.size(20.dp)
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
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("verify_kitchen_btn_${order.id}")
          ) {
            Icon(
              imageVector = Icons.Default.Restaurant,
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "አረጋግጥ • Send",
              fontSize = 12.5.sp,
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

// -----------------------------------------------------------------------------------------
// Tab 2: Verified Orders View
// -----------------------------------------------------------------------------------------
@Composable
private fun VerifiedOrdersView(
  orders: List<CafeOrder>,
  metricsHeader: @Composable () -> Unit,
  onArchiveOrder: (CafeOrder) -> Unit
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Top),
    horizontalAlignment = Alignment.CenterHorizontally,
    contentPadding = PaddingValues(bottom = 24.dp)
  ) {
    item {
      Box(modifier = Modifier.widthIn(max = 780.dp).fillMaxWidth()) {
        metricsHeader()
      }
    }
    if (orders.isEmpty()) {
      item {
        Box(modifier = Modifier.widthIn(max = 780.dp).fillMaxWidth()) {
          VerifiedOrdersEmptyCard()
        }
      }
    } else {
      items(orders, key = { it.id }) { order ->
        Box(modifier = Modifier.widthIn(max = 780.dp).fillMaxWidth()) {
          VerifiedOrderCard(order = order, onArchiveOrder = onArchiveOrder)
        }
      }
    }
  }
}

@Composable
private fun VerifiedOrdersEmptyCard() {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 8.dp),
    colors = CardDefaults.cardColors(containerColor = HbWarmCream),
    border = BorderStroke(1.dp, GahwaSolidCardBorder),
    shape = RoundedCornerShape(16.dp)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(28.dp),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = "እስካሁን የተረጋገጠ ትዕዛዝ የለም።",
        color = GahwaTextMuted,
        fontSize = 14.sp
      )
    }
  }
}

@Composable
private fun VerifiedOrderCard(
  order: CafeOrder,
  onArchiveOrder: (CafeOrder) -> Unit
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = HbWarmCream),
    border = BorderStroke(1.dp, GahwaGreenBorder)
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Text(
            text = "ትዕዛዝ #${order.orderNumber}",
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            color = HbDarkRoast,
            maxLines = 1,
            softWrap = false
          )
          Spacer(modifier = Modifier.width(6.dp))
          if (order.isTakeaway) {
            Text(
              text = "(የታሸገ)",
              fontSize = 11.5.sp,
              color = GahwaAmberText,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              softWrap = false
            )
          } else {
            Text(
              text = "(ጠረጴዛ ${order.tableNumber})",
              fontSize = 11.5.sp,
              color = GahwaTextMuted,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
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
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Bold,
              color = GahwaGreenText,
              maxLines = 1,
              softWrap = false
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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "${item.quantity}x ${item.name}",
              fontSize = 12.sp,
              color = HbDarkRoast,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Text(
              text = "${"%,.2f".format(item.totalPrice)} ብር",
              fontSize = 12.sp,
              color = GahwaTextMuted,
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "አረጋጋጭ: ${order.cashierVerifiedBy ?: "ዋና ካሼር"} • ${order.waiterName}",
          fontSize = 11.sp,
          color = GahwaTextMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        Text(
          text = "${"%,.2f".format(order.total)} ብር",
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          color = HbDarkRoast,
          maxLines = 1,
          softWrap = false
        )
        Button(
          onClick = { onArchiveOrder(order) },
          colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFE0F2FE),
            contentColor = Color(0xFF0369A1)
          ),
          border = BorderStroke(1.dp, Color(0xFF7DD3FC)),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("cashier_archive_order_btn_${order.id}")
        ) {
          Icon(
            imageVector = Icons.Default.Archive,
            contentDescription = "Archive Completed Order",
            tint = Color(0xFF0369A1),
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "አጠናቅቅ • Archive",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
          )
        }
      }
    }
  }
}
