package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CafeOrder
import com.example.model.OrderStatus
import com.example.ui.CafeViewModel
import com.example.ui.theme.GahwaAmberBg
import com.example.ui.theme.GahwaAmberDisc
import com.example.ui.theme.GahwaAmberText
import com.example.ui.theme.GahwaBgDark
import com.example.ui.theme.GahwaCardBg
import com.example.ui.theme.GahwaCardInnerBg
import com.example.ui.theme.GahwaCoffeeVignette
import com.example.ui.theme.GahwaCreamDisc
import com.example.ui.theme.GahwaGold
import com.example.ui.theme.GahwaGreenBg
import com.example.ui.theme.GahwaGreenText
import com.example.ui.theme.GahwaSolidCardBorder
import com.example.ui.theme.GahwaTextPrimary
import com.example.ui.theme.GahwaTextSecondary
import com.example.ui.theme.GahwaTitleOnDark
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ChefGold = HbCaramel
private val ChefCardBg = HbWarmCream
private val ChefDarkBg = Color(0xFF22130B)
private val ChefWaiterPillBg = Color(0xFFF1D8B8)
private val ChefDivider = Color(0xFFDEC3A6)
private val ChefGreenAction = Color(0xFF16A34A)

enum class KitchenQueueSort(val label: String) {
  PRIORITY_OLDEST("በቆይታ ቅድሚያ"),
  NEWEST("አዳዲስ")
}

enum class KitchenStatusFilter(val label: String) {
  ALL("ሁሉም"),
  PREPARING("በመዘጋጀት ላይ"),
  READY("ዝግጁ ሆኗል")
}

private enum class KitchenPriorityLevel {
  URGENT,
  ATTENTION,
  NORMAL
}

private data class KitchenPriorityInfo(
  val level: KitchenPriorityLevel,
  val label: String,
  val formattedDuration: String,
  val timePlacedFormatted: String,
  val containerColor: Color,
  val textColor: Color,
  val borderColor: Color,
  val icon: ImageVector
)

private fun formatKitchenDuration(elapsedMillis: Long): String {
  val totalSeconds = (elapsedMillis / 1000).coerceAtLeast(0)
  val hours = totalSeconds / 3600
  val minutes = (totalSeconds % 3600) / 60
  val seconds = totalSeconds % 60

  return if (hours > 0) {
    String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
  }
}

private fun getOrderPriorityInfo(
  order: CafeOrder,
  currentTimeMillis: Long
): KitchenPriorityInfo {
  val elapsedMillis = maxOf(0L, currentTimeMillis - order.timestamp)
  val elapsedMinutes = elapsedMillis / 60000
  val durationStr = formatKitchenDuration(elapsedMillis)

  val timePlacedStr = try {
    SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(order.timestamp))
  } catch (e: Exception) {
    "አሁን"
  }

  return if (order.status == OrderStatus.SERVED) {
    KitchenPriorityInfo(
      level = KitchenPriorityLevel.NORMAL,
      label = "ተስተናግዷል",
      formattedDuration = durationStr,
      timePlacedFormatted = timePlacedStr,
      containerColor = Color(0xFFF3F4F6),
      textColor = Color(0xFF4B5563),
      borderColor = Color(0xFFE5E7EB),
      icon = Icons.Default.Schedule
    )
  } else if (elapsedMinutes >= 10) {
    KitchenPriorityInfo(
      level = KitchenPriorityLevel.URGENT,
      label = "አስቸኳይ ቅድሚያ (+10 ደቂቃ)",
      formattedDuration = durationStr,
      timePlacedFormatted = timePlacedStr,
      containerColor = Color(0xFFFEE2E2),
      textColor = Color(0xFFB91C1C),
      borderColor = Color(0xFFEF4444),
      icon = Icons.Default.Warning
    )
  } else if (elapsedMinutes >= 5) {
    KitchenPriorityInfo(
      level = KitchenPriorityLevel.ATTENTION,
      label = "ትኩረት (5-10 ደቂቃ)",
      formattedDuration = durationStr,
      timePlacedFormatted = timePlacedStr,
      containerColor = Color(0xFFFEF3C7),
      textColor = Color(0xFFB45309),
      borderColor = Color(0xFFF59E0B),
      icon = Icons.Default.HourglassTop
    )
  } else {
    KitchenPriorityInfo(
      level = KitchenPriorityLevel.NORMAL,
      label = "መደበኛ (<5 ደቂቃ)",
      formattedDuration = durationStr,
      timePlacedFormatted = timePlacedStr,
      containerColor = Color(0xFFDCFCE7),
      textColor = Color(0xFF15803D),
      borderColor = Color(0xFF86EFAC),
      icon = Icons.Default.Schedule
    )
  }
}

@Composable
fun ChefStationScreen(
  viewModel: CafeViewModel,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val isKitchenAuthenticated by viewModel.isKitchenAuthenticated.collectAsState()

  if (!isKitchenAuthenticated) {
    KitchenPasscodeScreen(
      viewModel = viewModel,
      onNavigateBack = onNavigateBack,
      modifier = modifier
    )
    return
  }

  val orders by viewModel.orders.collectAsState()
  val syncStatus by viewModel.syncStatus.collectAsState()
  val syncMessage by viewModel.syncMessage.collectAsState()
  val wifiSyncState by viewModel.wifiSyncState.collectAsState()
  var showWifiDialog by remember { mutableStateOf(false) }
  var orderPendingDelete by remember { mutableStateOf<CafeOrder?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  // Continuous 1-second live timer ticker
  var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(Unit) {
    while (true) {
      delay(1000)
      currentTimeMillis = System.currentTimeMillis()
    }
  }

  var selectedFilter by remember { mutableStateOf(KitchenStatusFilter.ALL) }
  var selectedSort by remember { mutableStateOf(KitchenQueueSort.PRIORITY_OLDEST) }

  // ONLY display orders verified by cashier before displaying on kitchen portal
  val verifiedKitchenOrders = remember(orders) {
    orders.filter { it.cashierVerified }
  }
  val unverifiedOrdersCount = remember(orders) {
    orders.count { !it.cashierVerified }
  }

  val activeOrders = verifiedKitchenOrders.filter { it.status != OrderStatus.SERVED }
  val activeCount = activeOrders.size
  val urgentCount = activeOrders.count { (currentTimeMillis - it.timestamp) >= 10 * 60 * 1000L }
  val attentionCount = activeOrders.count {
    val diff = currentTimeMillis - it.timestamp
    diff >= 5 * 60 * 1000L && diff < 10 * 60 * 1000L
  }
  val freshCount = activeOrders.count { (currentTimeMillis - it.timestamp) < 5 * 60 * 1000L }

  val filteredOrders = remember(verifiedKitchenOrders, selectedFilter, selectedSort, currentTimeMillis) {
    val filtered = when (selectedFilter) {
      KitchenStatusFilter.ALL -> verifiedKitchenOrders
      KitchenStatusFilter.PREPARING -> verifiedKitchenOrders.filter { it.status == OrderStatus.PREPARING }
      KitchenStatusFilter.READY -> verifiedKitchenOrders.filter { it.status == OrderStatus.READY }
    }
    when (selectedSort) {
      KitchenQueueSort.PRIORITY_OLDEST -> {
        filtered.sortedWith(
          compareBy<CafeOrder> { it.status == OrderStatus.SERVED }
            .thenBy { it.timestamp }
        )
      }
      KitchenQueueSort.NEWEST -> {
        filtered.sortedWith(
          compareBy<CafeOrder> { it.status == OrderStatus.SERVED }
            .thenByDescending { it.timestamp }
        )
      }
    }
  }

  BackHandler(onBack = {
    viewModel.lockKitchenPortal()
    onNavigateBack()
  })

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
      // 1. TOP BAR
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
            .background(HbWarmCream)
            .border(1.dp, Color(0xFFDEC3A6), CircleShape)
            .clickable(onClick = {
              viewModel.lockKitchenPortal()
              onNavigateBack()
            })
            .testTag("chef_back_button"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = HbDarkRoast,
            modifier = Modifier.size(20.dp)
          )
        }

        // Center Title: CHEF MODE / Kitchen Queue
        Column(
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = "የሼፍ ክፍል",
            color = HbCaramel,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "የወጥ ቤት ትዕዛዞች",
            color = HbDarkRoast,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
          )
        }

        // Right Buttons: Lock Kitchen & WiFi Sync
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          // Lock Kitchen Button
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(HbWarmCream)
              .border(1.dp, Color(0xFFDEC3A6), CircleShape)
              .clickable {
                viewModel.lockKitchenPortal()
              }
              .testTag("chef_lock_button"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = "Lock Kitchen",
              tint = HbCaramel,
              modifier = Modifier.size(20.dp)
            )
          }

          // WiFi Sync status button
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(if (wifiSyncState.isConnected) Color(0xFFDCFCE7) else HbWarmCream)
              .border(1.5.dp, if (wifiSyncState.isConnected) Color(0xFF16A34A) else Color(0xFFDEC3A6), CircleShape)
              .clickable {
                showWifiDialog = true
              }
              .testTag("chef_wifi_button"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = if (wifiSyncState.isConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
              contentDescription = "WiFi Sync",
              tint = if (wifiSyncState.isConnected) Color(0xFF16A34A) else HbCaramel,
              modifier = Modifier.size(20.dp)
            )

            // Live sync indicator dot
            Box(
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-2).dp, y = (-2).dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(
                  if (wifiSyncState.isConnected) Color(0xFF16A34A)
                  else if (wifiSyncState.isSearching) Color(0xFFEAB308)
                  else Color(0xFF9CA3AF)
                )
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Unverified Orders Waiting For Cashier Approval Banner
      if (unverifiedOrdersCount > 0) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFFEF3C7))
            .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Default.HourglassTop,
              contentDescription = null,
              tint = Color(0xFFB45309),
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = "$unverifiedOrdersCount አዲስ ትዕዛዞች በካሼር ማረጋገጫ በመጠባበቅ ላይ ናቸው (ካሼሩ ሲያረጋግጥ ኩሽና ይደርሳል)",
              color = Color(0xFF92400E),
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium
            )
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
      }

      // 2. KITCHEN URGENCY SUMMARY BAR
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // Urgent Count Pill (>10 min)
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(if (urgentCount > 0) Color(0xFFFEE2E2) else HbWarmCream)
            .border(
              1.dp,
              if (urgentCount > 0) Color(0xFFEF4444) else Color(0xFFDEC3A6),
              RoundedCornerShape(12.dp)
            )
            .padding(vertical = 8.dp, horizontal = 6.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Warning,
              contentDescription = null,
              tint = if (urgentCount > 0) Color(0xFFB91C1C) else Color(0xFF9CA3AF),
              modifier = Modifier.size(14.dp)
            )
            Text(
              text = "$urgentCount አስቸኳይ",
              color = if (urgentCount > 0) Color(0xFFB91C1C) else HbDarkRoast,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }

        // Attention Count Pill (5-10 min)
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(if (attentionCount > 0) Color(0xFFFEF3C7) else HbWarmCream)
            .border(
              1.dp,
              if (attentionCount > 0) Color(0xFFF59E0B) else Color(0xFFDEC3A6),
              RoundedCornerShape(12.dp)
            )
            .padding(vertical = 8.dp, horizontal = 6.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              imageVector = Icons.Default.HourglassTop,
              contentDescription = null,
              tint = if (attentionCount > 0) Color(0xFFB45309) else Color(0xFF9CA3AF),
              modifier = Modifier.size(14.dp)
            )
            Text(
              text = "$attentionCount ትኩረት",
              color = if (attentionCount > 0) Color(0xFFB45309) else HbDarkRoast,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }

        // Normal/Fresh Count Pill (<5 min)
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(if (freshCount > 0) Color(0xFFDCFCE7) else HbWarmCream)
            .border(
              1.dp,
              if (freshCount > 0) Color(0xFF16A34A) else Color(0xFFDEC3A6),
              RoundedCornerShape(12.dp)
            )
            .padding(vertical = 8.dp, horizontal = 6.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Schedule,
              contentDescription = null,
              tint = if (freshCount > 0) Color(0xFF15803D) else Color(0xFF9CA3AF),
              modifier = Modifier.size(14.dp)
            )
            Text(
              text = "$freshCount አዲስ",
              color = if (freshCount > 0) Color(0xFF15803D) else HbDarkRoast,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // 3. PRIORITIZATION & FILTERING CONTROLS
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Status Filter Chips
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          KitchenStatusFilter.values().forEach { filter ->
            val isSelected = selectedFilter == filter
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (isSelected) HbCaramel else HbWarmCream)
                .border(
                  1.dp,
                  if (isSelected) HbCaramel else Color(0xFFDEC3A6),
                  RoundedCornerShape(16.dp)
                )
                .clickable { selectedFilter = filter }
                .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
              Text(
                text = filter.label,
                color = if (isSelected) HbFrothWhite else HbDarkRoast,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
              )
            }
          }
        }

        // Sort Toggle (Priority vs Newest)
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selectedSort == KitchenQueueSort.PRIORITY_OLDEST) Color(0xFFFEE2E2) else HbWarmCream)
            .border(
              1.dp,
              if (selectedSort == KitchenQueueSort.PRIORITY_OLDEST) Color(0xFFEF4444) else Color(0xFFDEC3A6),
              RoundedCornerShape(16.dp)
            )
            .clickable {
              selectedSort = if (selectedSort == KitchenQueueSort.PRIORITY_OLDEST) {
                KitchenQueueSort.NEWEST
              } else {
                KitchenQueueSort.PRIORITY_OLDEST
              }
            }
            .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Sort,
              contentDescription = "Sort Queue",
              tint = if (selectedSort == KitchenQueueSort.PRIORITY_OLDEST) Color(0xFFB91C1C) else HbCaramel,
              modifier = Modifier.size(14.dp)
            )
            Text(
              text = selectedSort.label,
              color = if (selectedSort == KitchenQueueSort.PRIORITY_OLDEST) Color(0xFFB91C1C) else HbDarkRoast,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // 4. ORDERS QUEUE (Or Empty State if no orders match)
      if (filteredOrders.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(ChefCardBg)
            .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(22.dp))
            .padding(32.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
          ) {
            Box(
              modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(HbCaramel),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Restaurant,
                contentDescription = "Kitchen Empty",
                tint = HbFrothWhite,
                modifier = Modifier.size(32.dp)
              )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
              text = "ምንም ንቁ የወጥ ቤት ትዕዛዝ የለም",
              color = HbDarkRoast,
              fontSize = 17.sp,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = if (unverifiedOrdersCount > 0)
                "$unverifiedOrdersCount ትዕዛዞች በካሼር ማረጋገጫ በመጠባበቅ ላይ ናቸው። ካሼሩ ሲያረጋግጥ ለዝግጅት እዚህ ይደርሳሉ።"
              else
                "በካሼር የተረጋገጡ ትዕዛዞች በቀጥታ እዚህ ለዝግጅት ይደርሳሉ።",
              color = Color(0xFF6E3E1F),
              fontSize = 13.sp,
              textAlign = TextAlign.Center
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          items(filteredOrders, key = { it.id }) { order ->
            ChefOrderCard(
              order = order,
              currentTimeMillis = currentTimeMillis,
              onMarkReady = {
                viewModel.updateOrderStatus(order.id, OrderStatus.READY)
                scope.launch {
                  snackbarHostState.showSnackbar("ትዕዛዝ #${order.orderNumber} ለ${order.waiterName} ዝግጁ ሆኗል!")
                }
              },
              onMarkServed = {
                viewModel.updateOrderStatus(order.id, OrderStatus.SERVED)
                scope.launch {
                  snackbarHostState.showSnackbar("ትዕዛዝ #${order.orderNumber} ተስተናግዷል ተብሎ ተመዝግቧል!")
                }
              },
              onDelete = {
                orderPendingDelete = order
              }
            )
          }

          item {
            Spacer(modifier = Modifier.height(30.dp))
          }
        }
      }
    }

    if (showWifiDialog) {
      WifiSyncDialog(
        viewModel = viewModel,
        onDismiss = { showWifiDialog = false }
      )
    }

    if (orderPendingDelete != null) {
      val target = orderPendingDelete!!
      AlertDialog(
        onDismissRequest = { orderPendingDelete = null },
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
            text = "ይህ ትዕዛዝ (ጠረጴዛ ${target.tableNumber} - ${target.waiterName}) ከወጥ ቤት ክፍል እና ከጠረጴዛው ይሰረዛል። እርግጠኛ ነዎት?",
            color = Color(0xFF6E3E1F),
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
                val result = snackbarHostState.showSnackbar(
                  message = "ትዕዛዝ #${toDelete.orderNumber} ተሰርዟል",
                  actionLabel = "መልስ (UNDO)",
                  duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed && deleted != null) {
                  viewModel.restoreOrder(deleted)
                }
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
            shape = RoundedCornerShape(12.dp)
          ) {
            Text("ሰርዝ (Delete)", color = Color.White, fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { orderPendingDelete = null }) {
            Text("ተመለስ (Cancel)", color = HbDarkRoast, fontWeight = FontWeight.Medium)
          }
        },
        containerColor = HbWarmCream,
        shape = RoundedCornerShape(20.dp)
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

@Composable
private fun ChefOrderCard(
  order: CafeOrder,
  currentTimeMillis: Long,
  onMarkReady: () -> Unit,
  onMarkServed: () -> Unit,
  onDelete: () -> Unit
) {
  val priorityInfo = remember(order.id, order.timestamp, order.status, currentTimeMillis) {
    getOrderPriorityInfo(order, currentTimeMillis)
  }

  val cardBorderWidth = if (priorityInfo.level == KitchenPriorityLevel.URGENT && order.status != OrderStatus.SERVED) 2.dp else 1.dp
  val cardBorderColor = if (order.status != OrderStatus.SERVED) priorityInfo.borderColor else Color(0xFFDEC3A6)

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .background(ChefCardBg)
      .border(cardBorderWidth, cardBorderColor, RoundedCornerShape(24.dp))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp)
    ) {
      // 1. CARD TOP ROW: Table Badge, Order #, Waiter Chip, and Status Pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          // Table Badge in clean solid pill
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(HbCaramel),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "T${order.tableNumber}",
              color = HbFrothWhite,
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp
            )
          }

          Column {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = "ትዕዛዝ #${order.orderNumber}",
                color = HbDarkRoast,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
              )

              // Waiter Pill (👤 waiterName)
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(ChefWaiterPillBg)
                  .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(6.dp))
                  .padding(horizontal = 7.dp, vertical = 3.dp)
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = HbCaramel,
                    modifier = Modifier.size(13.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = order.waiterName,
                    color = HbDarkRoast,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }

              if (order.isTakeaway) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(HbCaramel)
                    .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                  Text(
                    text = "ፓኬጅ",
                    color = HbFrothWhite,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(3.dp))

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = com.example.model.getRoomAmharic(order.tableLocation),
                color = Color(0xFF6E3E1F),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
              )
              if (order.cashierVerified) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFDCFCE7))
                    .border(1.dp, Color(0xFF86EFAC), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                  Text(
                    text = "በካሼር የተረጋገጠ",
                    color = Color(0xFF15803D),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }
        }

        // Status Badge (Preparing, Ready, Served)
        val (statusBg, statusTextColor, statusText) = when (order.status) {
          OrderStatus.PREPARING -> Triple(GahwaAmberBg, GahwaAmberText, "በመዘጋጀት ላይ")
          OrderStatus.READY -> Triple(GahwaGreenBg, GahwaGreenText, "ዝግጁ ሆኗል")
          OrderStatus.SERVED -> Triple(HbWarmCream, HbDarkRoast, "ተስተናግዷል")
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(statusBg)
            .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
          Text(
            text = statusText,
            color = statusTextColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      // 2. LIVE DURATION & PRIORITY STRIP
      Spacer(modifier = Modifier.height(12.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(priorityInfo.containerColor)
          .border(1.dp, priorityInfo.borderColor, RoundedCornerShape(12.dp))
          .padding(horizontal = 12.dp, vertical = 7.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = priorityInfo.icon,
              contentDescription = null,
              tint = priorityInfo.textColor,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = "የቆየበት: ${priorityInfo.formattedDuration}",
              color = priorityInfo.textColor,
              fontWeight = FontWeight.Bold,
              fontSize = 13.5.sp
            )
            Text(
              text = "(${priorityInfo.label})",
              color = priorityInfo.textColor.copy(alpha = 0.85f),
              fontWeight = FontWeight.SemiBold,
              fontSize = 11.5.sp
            )
          }

          Text(
            text = "የታዘዘበት: ${priorityInfo.timePlacedFormatted}",
            color = priorityInfo.textColor.copy(alpha = 0.85f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }

      // 3. HORIZONTAL DIVIDER
      Spacer(modifier = Modifier.height(14.dp))
      HorizontalDivider(color = ChefDivider, thickness = 1.dp)
      Spacer(modifier = Modifier.height(12.dp))

      // 4. ORDER ITEMS BREAKDOWN
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        order.items.forEach { item ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "${item.quantity}× ${item.name}",
              color = HbDarkRoast,
              fontSize = 14.5.sp,
              fontWeight = FontWeight.Normal
            )
            Text(
              text = "${(item.quantity * item.unitPrice).toInt()} ብር",
              color = Color(0xFF5E2A12),
              fontSize = 14.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }

        if (order.isTakeaway && order.takeawayFee > 0) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "• የፓኬጅ ክፍያ (Takeaway fee)",
              color = HbCaramel,
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold
            )
            Text(
              text = "+${order.takeawayFee.toInt()} ብር",
              color = HbCaramel,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      // 5. BOTTOM ROW: Total & Actions (Swipe cue, Delete, Complete)
      Spacer(modifier = Modifier.height(16.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = "ጠቅላላ: ${order.total.toInt()} ብር",
            color = HbDarkRoast,
            fontWeight = FontWeight.Bold,
            fontSize = 15.5.sp
          )
          Text(
            text = "👉 ያጠናቅቁ • 👈 ይሰርዙ",
            color = Color(0xFF9C6A48),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          // Delete icon button
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xFFFEE2E2))
              .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(10.dp))
              .clickable(onClick = onDelete)
              .testTag("delete_order_btn_${order.id}"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Delete Order",
              tint = Color(0xFFDC2626),
              modifier = Modifier.size(18.dp)
            )
          }

          when (order.status) {
            OrderStatus.PREPARING -> {
              Button(
                onClick = onMarkReady,
                colors = ButtonDefaults.buttonColors(
                  containerColor = HbCaramel,
                  contentColor = HbFrothWhite
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.testTag("mark_ready_btn_${order.id}")
              ) {
                Text(
                  text = "ዝግጁ ሆኗል",
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp
                )
              }
            }
            OrderStatus.READY -> {
              Button(
                onClick = onMarkServed,
                colors = ButtonDefaults.buttonColors(
                  containerColor = ChefGreenAction,
                  contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.testTag("mark_served_btn_${order.id}")
              ) {
                Text(
                  text = "ተስተናግዷል",
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp
                )
              }
            }
            OrderStatus.SERVED -> {
              // Completed orders
            }
          }
        }
      }
    }
  }
}

// ==============================================================================
// Secured Kitchen Passcode Screen
// ==============================================================================
@Composable
fun KitchenPasscodeScreen(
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
            .testTag("kitchen_passcode_back_button"),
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

      // Chef / Restaurant Icon in solid container
      Box(
        modifier = Modifier
          .size(68.dp)
          .clip(CircleShape)
          .background(HbCaramel)
          .border(2.dp, HbDarkRoast, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Restaurant,
          contentDescription = "Kitchen Lock",
          tint = HbFrothWhite,
          modifier = Modifier.size(32.dp)
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = "የማብሰያ / ሼፍ ክፍል",
        color = HbDarkRoast,
        fontSize = 28.sp,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = "የቀጥታ ትዕዛዞች ወረፋ ለመክፈት ባለ 4-አሃዝ PIN ያስገቡ",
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
              .testTag("kitchen_pin_dot_$i")
          )
        }
      }

      if (isError) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "የተሳሳተ PIN ቁጥር ነው። እባክዎ እንደገና ይሞክሩ።",
          color = Color(0xFFEF4444),
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Medium
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Staff badge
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
            text = "Authorized Kitchen Staff Only",
            color = HbDarkRoast,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Numeric Keypad
      KitchenNumericKeypad(
        onDigitClick = { digit ->
          if (pin.length < 4) {
            val newPin = pin + digit
            pin = newPin
            isError = false
            if (newPin.length == 4) {
              val success = viewModel.authenticateKitchen(newPin)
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
private fun KitchenNumericKeypad(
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
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    for (row in rows) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        for (key in row) {
          Box(
            modifier = Modifier
              .weight(1f)
              .height(56.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(
                when (key) {
                  "C" -> Color(0xFFFEE2E2)
                  "⌫" -> HbWarmCream
                  else -> HbWarmCream
                }
              )
              .border(
                1.dp,
                when (key) {
                  "C" -> Color(0xFFFCA5A5)
                  "⌫" -> Color(0xFFDEC3A6)
                  else -> Color(0xFFDEC3A6)
                },
                RoundedCornerShape(16.dp)
              )
              .clickable {
                when (key) {
                  "C" -> onClearClick()
                  "⌫" -> onBackspaceClick()
                  else -> onDigitClick(key)
                }
              }
              .testTag("kitchen_keypad_$key"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = key,
              color = when (key) {
                "C" -> Color(0xFFDC2626)
                "⌫" -> HbDarkRoast
                else -> HbDarkRoast
              },
              fontSize = 20.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }
  }
}

