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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CafeOrder
import com.example.model.OrderStatus
import com.example.ui.CafeViewModel
import com.example.ui.theme.AdaptiveContainer
import com.example.ui.theme.OrderStatusBadge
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
  val orders by viewModel.orders.collectAsState()
  val menuItems by viewModel.menuItems.collectAsState()
  val recipes by viewModel.recipes.collectAsState()
  val inventory by viewModel.inventory.collectAsState()
  var kitchenStockBlockError by remember { mutableStateOf<String?>(null) }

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

  // ONLY display active (non-archived) orders verified by cashier before displaying on kitchen portal
  val verifiedKitchenOrders = remember(orders) {
    orders.filter { it.cashierVerified && it.status != OrderStatus.ARCHIVED }
  }

  val activeOrders = verifiedKitchenOrders.filter { it.status != OrderStatus.SERVED && it.status != OrderStatus.ARCHIVED }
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

  BackHandler(onBack = onNavigateBack)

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
            .clickable(onClick = onNavigateBack)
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

        Spacer(modifier = Modifier.size(44.dp))
      }

      Spacer(modifier = Modifier.height(16.dp))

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
              text = "በካሼር የተረጋገጡ ትዕዛዞች በቀጥታ እዚህ ለዝግጅት ይደርሳሉ።",
              color = Color(0xFF6E3E1F),
              fontSize = 13.sp,
              textAlign = TextAlign.Center
            )
          }
        }
      } else {
        if (spec.isTabletOrWide) {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 310.dp),
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 30.dp)
          ) {
            items(filteredOrders, key = { it.id }) { order ->
              val (canPrepare, blockReason) = remember(order.id, order.items, menuItems, recipes, inventory) {
                viewModel.canKitchenPrepareOrder(order.id)
              }
              ChefOrderCard(
                order = order,
                currentTimeMillis = currentTimeMillis,
                kitchenStockWarning = if (!canPrepare) blockReason else null,
                onMarkReady = {
                  val (ok, err) = viewModel.tryAdvanceKitchenOrderStatus(order.id, OrderStatus.READY)
                  if (ok) {
                    scope.launch {
                      snackbarHostState.showSnackbar("ትዕዛዝ #${order.orderNumber} ለ${order.waiterName} ዝግጁ ሆኗል!")
                    }
                  } else {
                    kitchenStockBlockError = err ?: "በቂ ክምችት ወይም የምግብ ግብዓት የለም"
                  }
                },
                onMarkServed = {
                  val (ok, err) = viewModel.tryAdvanceKitchenOrderStatus(order.id, OrderStatus.SERVED)
                  if (ok) {
                    scope.launch {
                      snackbarHostState.showSnackbar("ትዕዛዝ #${order.orderNumber} ተስተናግዷል ተብሎ ተመዝግቧል!")
                    }
                  } else {
                    kitchenStockBlockError = err ?: "በቂ ክምችት ወይም የምግብ ግብዓት የለም"
                  }
                }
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
              val (canPrepare, blockReason) = remember(order.id, order.items, menuItems, recipes, inventory) {
                viewModel.canKitchenPrepareOrder(order.id)
              }
              ChefOrderCard(
                order = order,
                currentTimeMillis = currentTimeMillis,
                kitchenStockWarning = if (!canPrepare) blockReason else null,
                onMarkReady = {
                  val (ok, err) = viewModel.tryAdvanceKitchenOrderStatus(order.id, OrderStatus.READY)
                  if (ok) {
                    scope.launch {
                      snackbarHostState.showSnackbar("ትዕዛዝ #${order.orderNumber} ለ${order.waiterName} ዝግጁ ሆኗል!")
                    }
                  } else {
                    kitchenStockBlockError = err ?: "በቂ ክምችት ወይም የምግብ ግብዓት የለም"
                  }
                },
                onMarkServed = {
                  val (ok, err) = viewModel.tryAdvanceKitchenOrderStatus(order.id, OrderStatus.SERVED)
                  if (ok) {
                    scope.launch {
                      snackbarHostState.showSnackbar("ትዕዛዝ #${order.orderNumber} ተስተናግዷል ተብሎ ተመዝግቧል!")
                    }
                  } else {
                    kitchenStockBlockError = err ?: "በቂ ክምችት ወይም የምግብ ግብዓት የለም"
                  }
                }
              )
            }

            item {
              Spacer(modifier = Modifier.height(30.dp))
            }
          }
        }
      }
    }

    kitchenStockBlockError?.let { errMsg ->
      AlertDialog(
        onDismissRequest = { kitchenStockBlockError = null },
        icon = {
          Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = "Insufficient Stock",
            tint = Color(0xFFDC2626),
            modifier = Modifier.size(34.dp)
          )
        },
        title = {
          Text(
            text = "ዝግጅት ታግዷል • በቂ ግብዓት የለም",
            color = HbDarkRoast,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp
          )
        },
        text = {
          Text(
            text = "$errMsg\n\nመጀመሪያ ክምችቱን (Stock / Recipe) ከስራ አስኪያጅ ክፍል ያስተካክሉ።",
            color = Color(0xFF6E3E1F),
            fontSize = 13.5.sp
          )
        },
        confirmButton = {
          Button(
            onClick = { kitchenStockBlockError = null },
            colors = ButtonDefaults.buttonColors(containerColor = HbCaramel),
            shape = RoundedCornerShape(12.dp)
          ) {
            Text("እሺ (OK)", color = Color.White, fontWeight = FontWeight.Bold)
          }
        },
        containerColor = HbWarmCream,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.testTag("kitchen_stock_block_dialog")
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
private fun ChefOrderCard(
  order: CafeOrder,
  currentTimeMillis: Long,
  kitchenStockWarning: String? = null,
  onMarkReady: () -> Unit,
  onMarkServed: () -> Unit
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

        // Status Badge with 200ms crossfade (Preparing -> Ready -> Served)
        OrderStatusBadge(status = order.status)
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

      // 4. ORDER ITEMS BREAKDOWN (Prep-focused, no financial prices shown to Kitchen)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        order.items.forEach { item ->
          Text(
            text = "${item.quantity}× ${item.name}",
            color = HbDarkRoast,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
          )
        }

        if (order.isTakeaway) {
          Text(
            text = "• የታሸገ ትዕዛዝ (Takeaway packaging)",
            color = HbCaramel,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }

      if (!kitchenStockWarning.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFEE2E2))
            .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("chef_stock_warning_${order.id}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            tint = Color(0xFFDC2626),
            modifier = Modifier.size(16.dp)
          )
          Text(
            text = kitchenStockWarning,
            color = Color(0xFF991B1B),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      // 5. BOTTOM ROW: Prep Item Count & Complete Actions
      Spacer(modifier = Modifier.height(16.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        val totalItemCount = remember(order.items) { order.items.sumOf { it.quantity } }
        Text(
          text = "$totalItemCount ዕቃዎች • በካሼር የተረጋገጠ",
          color = Color(0xFF6E3E1F),
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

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
            OrderStatus.SERVED, OrderStatus.ARCHIVED -> {
              // Completed / archived orders
            }
          }
        }
      }
    }
  }
}



