package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Addchart
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import com.example.analytics.ChartType
import com.example.analytics.RevenueAnalytics
import com.example.analytics.TrendTimeframe
import com.example.model.OrderStatus
import com.example.model.PaymentStatus
import com.example.ui.CafeViewModel
import com.example.ui.charts.RechartsAreaChart
import com.example.ui.charts.RechartsBarChart
import com.example.ui.charts.RechartsPieChart
import com.example.ui.charts.RechartsTooltipCard
import com.example.ui.theme.AdaptiveContainer
import com.example.ui.theme.GahwaCardBg
import com.example.ui.theme.GahwaSolidCardBorder
import com.example.ui.theme.GahwaTextMuted
import com.example.ui.theme.GahwaTextPrimary
import com.example.ui.theme.GahwaTextSecondary
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import com.example.ui.theme.MainAppBackground
import kotlinx.coroutines.launch

@Composable
fun RevenueDashboardScreen(
  viewModel: CafeViewModel,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
  isEmbeddedInManagerPortal: Boolean = false,
  onExportPdf: (() -> Unit)? = null
) {
  val orders by viewModel.orders.collectAsState()
  var selectedTimeframe by remember { mutableStateOf(TrendTimeframe.MONTHLY) }
  var selectedChartType by remember { mutableStateOf(ChartType.AREA_CURVE) }
  var selectedPointIndex by remember { mutableStateOf<Int?>(null) }
  var selectedSliceIndex by remember { mutableStateOf<Int?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  LaunchedEffect(Unit) {
    if (orders.isEmpty()) {
      viewModel.refreshOrdersFromCloud()
    }
  }

  // Dynamic calculation from full order history
  val points = remember(orders, selectedTimeframe) {
    when (selectedTimeframe) {
      TrendTimeframe.HOURLY -> RevenueAnalytics.calculateHourlyTrend(orders)
      TrendTimeframe.DAILY -> RevenueAnalytics.calculateDailyTrend(orders, daysCount = 7)
      TrendTimeframe.WEEKLY -> RevenueAnalytics.calculateWeeklyTrend(orders, weeksCount = 4)
      TrendTimeframe.MONTHLY -> RevenueAnalytics.calculateCurrentMonthTrend(orders)
      TrendTimeframe.YEARLY -> RevenueAnalytics.calculateCurrentYearTrend(orders)
    }
  }

  val categorySlices = remember(orders) {
    RevenueAnalytics.calculateCategoryDistribution(orders)
  }

  // Pre-select the latest data point by default for immediate tooltip inspection
  remember(points) {
    if (points.isNotEmpty() && selectedPointIndex == null) {
      selectedPointIndex = points.size - 1
    }
    true
  }

  val summary = remember(points, orders) {
    RevenueAnalytics.calculateSummary(points, orders)
  }

  val maxPointRevenue = remember(points) {
    (points.maxOfOrNull { it.totalRevenue } ?: 1.0).coerceAtLeast(1.0)
  }

  AdaptiveContainer(
    modifier = modifier
      .fillMaxSize()
      .background(MainAppBackground)
  ) { spec ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 1120.dp)
          .fillMaxWidth()
          .fillMaxHeight()
          .padding(horizontal = if (spec.isTabletOrWide) 24.dp else 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
      // 1. TOP APP BAR (Only if full screen; omitted or customized if embedded)
      if (!isEmbeddedInManagerPortal) {
        item {
          Spacer(modifier = Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(HbDarkRoast)
                .clickable(onClick = onNavigateBack)
                .testTag("dashboard_back_button"),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = HbWarmCream,
                modifier = Modifier.size(20.dp)
              )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(12.dp))
                  .background(HbCaramel)
                  .padding(horizontal = 12.dp, vertical = 4.dp)
              ) {
                Text(
                  text = "የገቢ ዳሽቦርድ • REVENUE ANALYTICS",
                  color = HbFrothWhite,
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.5.sp
                )
              }
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "የጋህዋ ካፌ ገበታ",
                color = HbDarkRoast,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
              )
            }

            // Sync Status Icon
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFFDCFCE7))
                .border(1.dp, Color(0xFF16A34A), CircleShape),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Synced",
                tint = Color(0xFF16A34A),
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
      } else {
        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(HbDarkRoast)
              .border(1.dp, Color(0xFF4A2514), RoundedCornerShape(14.dp))
              .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(
                text = "የገቢ ገበታ • Revenue Graph",
                color = HbFrothWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "ወርሃዊና ዓመታዊ ቀጥታ የገቢ ትንታኔ",
                color = HbWarmCream,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              IconButton(
                onClick = {
                  viewModel.refreshOrdersFromCloud { count ->
                    scope.launch {
                      snackbarHostState.showSnackbar("ገበታ ታድሷል • Synced $count orders")
                    }
                  }
                },
                modifier = Modifier.testTag("revenue_refresh_orders_button")
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = "Refresh orders",
                  tint = HbWarmCream,
                  modifier = Modifier.size(20.dp)
                )
              }
              onExportPdf?.let { onExport ->
                Box(
                  modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFD97706))
                    .clickable { onExport() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("revenue_export_pdf_button"),
                  contentAlignment = Alignment.Center
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Default.PictureAsPdf,
                      contentDescription = "Export PDF",
                      tint = Color.White,
                      modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "PDF",
                      color = Color.White,
                      fontSize = 11.sp,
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

      // Verification notice banner
      val unverifiedServedOrders = orders.count {
        !RevenueAnalytics.isRevenueEligible(it) && it.status == OrderStatus.SERVED
      }
      if (unverifiedServedOrders > 0) {
        item {
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
            border = BorderStroke(1.dp, Color(0xFFF59E0B)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = "Pending verification",
                tint = Color(0xFFB45309),
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  text = "$unverifiedServedOrders ትዕዛዞች በካሼር ማረጋገጫ በመጠባበቅ ላይ",
                  color = Color(0xFFB45309),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "ዳሽቦርዱ በካሼር የተረጋገጡ ክፍያዎችን ብቻ ያሳያል (Charts update once cashier verifies payments)",
                  color = Color(0xFF92400E),
                  fontSize = 11.sp
                )
              }
            }
          }
        }
      }

      // 2. TIMEFRAME SELECTOR (DAILY, WEEKLY, HOURLY)
      item {
        Column {
          Text(
            text = "የትንታኔ ጊዜ መምረጫ (TIMEFRAME)",
            color = GahwaTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
          )
          Spacer(modifier = Modifier.height(6.dp))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(HbWarmCream)
              .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(16.dp))
              .horizontalScroll(rememberScrollState())
              .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            TrendTimeframe.values().forEach { timeframe ->
              val isSelected = selectedTimeframe == timeframe
              Box(
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (isSelected) HbCaramel else Color.Transparent)
                  .clickable {
                    selectedTimeframe = timeframe
                    selectedPointIndex = null
                  }
                  .padding(horizontal = 12.dp, vertical = 8.dp)
                  .testTag("timeframe_${timeframe.name.lowercase()}"),
                contentAlignment = Alignment.Center
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = timeframe.amharic,
                    color = if (isSelected) HbFrothWhite else HbDarkRoast,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                  )
                  Text(
                    text = timeframe.label.substringBefore(" "),
                    color = if (isSelected) HbWarmCream else Color(0xFF7A4A2B),
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false
                  )
                }
              }
            }
          }
        }
      }

      // 3. EXECUTIVE KPI CARDS
      item {
        val heroCard: @Composable (Modifier) -> Unit = { cardModifier ->
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = HbCaramel),
            border = BorderStroke(1.dp, Color(0xFF8F471B)),
            modifier = cardModifier
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
              verticalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column {
                  Text(
                    text = "ጠቅላላ ገቢ (${selectedTimeframe.amharic})",
                    color = HbWarmCream,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                  )
                  Text(
                    text = "${summary.totalRevenue.toInt()} ብር",
                    color = HbFrothWhite,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold
                  )
                }

                summary.growthRatePercent?.let { growth ->
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(12.dp))
                      .background(if (growth >= 0) Color(0xFF183925) else Color(0xFF3F1916))
                      .padding(horizontal = 10.dp, vertical = 6.dp)
                  ) {
                    Text(
                      text = "${if (growth >= 0) "▲ +" else "▼ "}${growth.toInt()}%",
                      color = if (growth >= 0) Color(0xFF4ADE80) else Color(0xFFF87171),
                      fontSize = 12.5.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(12.dp))

              // 3 Mini indicators
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color(0xFF8F471B).copy(alpha = 0.5f))
                  .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceAround
              ) {
                MiniKpiStat(
                  label = "ትዕዛዞች",
                  value = "${summary.totalOrders} ትዕዛዝ",
                  icon = Icons.Default.ReceiptLong
                )
                MiniKpiStat(
                  label = "አማካይ ሂሳብ",
                  value = "${summary.avgOrderValue.toInt()} ብር",
                  icon = Icons.AutoMirrored.Filled.TrendingUp
                )
                MiniKpiStat(
                  label = "ከፍተኛ ቀን",
                  value = summary.peakPeriodLabel.take(9),
                  icon = Icons.Default.ShowChart
                )
              }
            }
          }
        }

        val dineInSubCard: @Composable (Modifier) -> Unit = { cardModifier ->
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
            border = BorderStroke(1.dp, GahwaSolidCardBorder),
            modifier = cardModifier
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(HbDarkRoast),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.Restaurant,
                    contentDescription = null,
                    tint = HbFrothWhite,
                    modifier = Modifier.size(13.dp)
                  )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "እዚህ መመገቢያ",
                  color = GahwaTextPrimary,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "${summary.dineInRevenue.toInt()} ብር",
                color = HbDarkRoast,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "${summary.dineInOrdersCount} ትዕዛዞች",
                color = GahwaTextSecondary,
                fontSize = 11.sp
              )
            }
          }
        }

        val takeawaySubCard: @Composable (Modifier) -> Unit = { cardModifier ->
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
            border = BorderStroke(1.dp, GahwaSolidCardBorder),
            modifier = cardModifier
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(HbCaramel),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.ShoppingBag,
                    contentDescription = null,
                    tint = HbFrothWhite,
                    modifier = Modifier.size(13.dp)
                  )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "ፓኬጅ (Takeaway)",
                  color = GahwaTextPrimary,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "${summary.takeawayRevenue.toInt()} ብር",
                color = HbCaramel,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "+${summary.takeawayFees.toInt()} ብር የፓኬጅ ክፍያ",
                color = Color(0xFF16A34A),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
          }
        }

        if (spec.isExpandedWidth) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            heroCard(Modifier.weight(1.4f).fillMaxHeight())
            Column(
              modifier = Modifier.weight(1f).fillMaxHeight(),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              dineInSubCard(Modifier.fillMaxWidth().weight(1f))
              takeawaySubCard(Modifier.fillMaxWidth().weight(1f))
            }
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            heroCard(Modifier.fillMaxWidth())
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              dineInSubCard(Modifier.weight(1f))
              takeawaySubCard(Modifier.weight(1f))
            }
          }
        }
      }

      // 4. CHART CARD WITH RECHARTS / D3 CONTROLS & VISUAL CANVAS
      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
          border = androidx.compose.foundation.BorderStroke(1.dp, GahwaSolidCardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp)
          ) {
            // Header & Chart Type Selector (Recharts Area vs Bar - Minimized)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(
                modifier = Modifier
                  .weight(1f, fill = false)
                  .padding(end = 8.dp)
              ) {
                Text(
                  text = "የገቢ ገበታ (REVENUE TRENDS)",
                  color = GahwaTextPrimary,
                  fontSize = 14.5.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1
                )
                Text(
                  text = "ቀጥታ የገቢ ትንታኔ • Live Revenue Trend",
                  color = GahwaTextSecondary,
                  fontSize = 10.5.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }

              // Minimized Toggle between Area Curve & Bar Chart (አምድ እና መስመር)
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(HbDarkRoast)
                  .padding(2.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                // መስመር (Line)
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selectedChartType == ChartType.AREA_CURVE) HbCaramel else Color.Transparent)
                    .clickable { selectedChartType = ChartType.AREA_CURVE }
                    .padding(horizontal = 7.dp, vertical = 4.dp)
                    .testTag("chart_type_area"),
                  contentAlignment = Alignment.Center
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                  ) {
                    Icon(
                      imageVector = Icons.Default.Timeline,
                      contentDescription = "Area Curve",
                      tint = if (selectedChartType == ChartType.AREA_CURVE) HbFrothWhite else HbWarmCream,
                      modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                      text = "መስመር",
                      color = if (selectedChartType == ChartType.AREA_CURVE) HbFrothWhite else HbWarmCream,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      softWrap = false
                    )
                  }
                }

                // አምድ (Bar)
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selectedChartType == ChartType.BAR_CHART) HbCaramel else Color.Transparent)
                    .clickable { selectedChartType = ChartType.BAR_CHART }
                    .padding(horizontal = 7.dp, vertical = 4.dp)
                    .testTag("chart_type_bar"),
                  contentAlignment = Alignment.Center
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                  ) {
                    Icon(
                      imageVector = Icons.Default.BarChart,
                      contentDescription = "Bar Chart",
                      tint = if (selectedChartType == ChartType.BAR_CHART) HbFrothWhite else HbWarmCream,
                      modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                      text = "አምድ",
                      color = if (selectedChartType == ChartType.BAR_CHART) HbFrothWhite else HbWarmCream,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      softWrap = false
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // RECHARTS / D3 CANVAS RENDERING
            when (selectedChartType) {
              ChartType.AREA_CURVE -> {
                RechartsAreaChart(
                  points = points,
                  selectedIndex = selectedPointIndex,
                  onSelectIndex = { idx -> selectedPointIndex = idx },
                  primaryColor = HbCaramel,
                  darkColor = HbDarkRoast,
                  creamColor = HbWarmCream
                )
              }
              ChartType.BAR_CHART -> {
                RechartsBarChart(
                  points = points,
                  selectedIndex = selectedPointIndex,
                  onSelectIndex = { idx -> selectedPointIndex = idx },
                  dineInColor = Color(0xFF8F471B),
                  takeawayColor = HbCaramel,
                  creamColor = HbWarmCream
                )
              }
              ChartType.PIE_CHART -> {
                RechartsPieChart(
                  slices = categorySlices,
                  selectedIndex = selectedSliceIndex,
                  onSelectSlice = { idx -> selectedSliceIndex = idx }
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Legend & Gesture Helper
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              if (selectedChartType != ChartType.PIE_CHART) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  // Dine-in dot
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF8F471B))
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "መመገቢያ (Dine-in)",
                      color = GahwaTextMuted,
                      fontSize = 11.sp
                    )
                  }

                  // Takeaway dot
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(HbCaramel)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "ፓኬጅ (+10 ብር)",
                      color = HbCaramel,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.SemiBold
                    )
                  }
                }
              } else {
                Text(
                  text = "የምድብ ገቢ ክፍፍል • Sales by Category",
                  color = HbCaramel,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }

              Text(
                text = "• ይንኩት ወይም ያንሸራትቱ",
                color = GahwaTextMuted,
                fontSize = 11.sp
              )
            }
          }
        }
      }

      // 5. INTERACTIVE TOOLTIP INSPECTION CARD
      if (selectedChartType != ChartType.PIE_CHART) {
        item {
          val activePoint = selectedPointIndex?.let { points.getOrNull(it) } ?: points.lastOrNull()
          if (activePoint != null) {
            RechartsTooltipCard(
              point = activePoint,
              onDismiss = { selectedPointIndex = null }
            )
          }
        }
      }

      // 6. ITEM-BY-ITEM DATA BREAKDOWN LIST
      item {
        Column {
          Text(
            text = "የእያንዳንዱ ወቅት ዝርዝር (PERIOD BREAKDOWN)",
            color = GahwaTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
          )
          Spacer(modifier = Modifier.height(8.dp))
        }
      }

      val indexedPoints = points.mapIndexed { idx, pt -> idx to pt }
      if (spec.isTabletOrWide) {
        itemsIndexed(indexedPoints.chunked(2)) { _, rowPairs ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            rowPairs.forEach { (index, point) ->
              val isSelected = selectedPointIndex == index
              Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                  containerColor = if (isSelected) Color(0xFFF4DEC0) else GahwaCardBg
                ),
                border = BorderStroke(
                  1.dp,
                  if (isSelected) HbCaramel else GahwaSolidCardBorder
                ),
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight()
                  .clickable { selectedPointIndex = index }
                  .testTag("data_row_$index")
              ) {
                Column(modifier = Modifier.padding(14.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = point.label,
                        color = GahwaTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                      )
                      Text(
                        text = "${point.ordersCount} ትዕዛዞች (${point.dineInCount} መመገቢያ • ${point.takeawayCount} ፓኬጅ)",
                        color = GahwaTextMuted,
                        fontSize = 11.5.sp
                      )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                      Text(
                        text = "${point.totalRevenue.toInt()} ብር",
                        color = if (point.totalRevenue > 0) HbDarkRoast else GahwaTextMuted,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                      )
                      if (point.takeawayFees > 0) {
                        Text(
                          text = "+${point.takeawayFees.toInt()} ብር ፓኬጅ",
                          color = HbCaramel,
                          fontSize = 10.5.sp,
                          fontWeight = FontWeight.Bold
                        )
                      }
                    }
                  }

                  Spacer(modifier = Modifier.height(8.dp))

                  val fraction = (point.totalRevenue / maxPointRevenue).toFloat().coerceIn(0f, 1f)
                  LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(6.dp)
                      .clip(RoundedCornerShape(3.dp)),
                    color = HbCaramel,
                    trackColor = Color(0xFFE8D1BA)
                  )
                }
              }
            }
            if (rowPairs.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      } else {
        itemsIndexed(points) { index, point ->
          val isSelected = selectedPointIndex == index
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isSelected) Color(0xFFF4DEC0) else GahwaCardBg
            ),
            border = BorderStroke(
              1.dp,
              if (isSelected) HbCaramel else GahwaSolidCardBorder
            ),
            modifier = Modifier
              .fillMaxWidth()
              .clickable { selectedPointIndex = index }
              .testTag("data_row_$index")
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                  Text(
                    text = point.label,
                    color = GahwaTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "${point.ordersCount} ትዕዛዞች (${point.dineInCount} መመገቢያ • ${point.takeawayCount} ፓኬጅ)",
                    color = GahwaTextMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }

                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = "${point.totalRevenue.toInt()} ብር",
                    color = if (point.totalRevenue > 0) HbDarkRoast else GahwaTextMuted,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                  )
                  if (point.takeawayFees > 0) {
                    Text(
                      text = "+${point.takeawayFees.toInt()} ብር ፓኬጅ",
                      color = HbCaramel,
                      fontSize = 10.5.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(8.dp))

              // Relative progress bar indicating share of peak period
              val fraction = (point.totalRevenue / maxPointRevenue).toFloat().coerceIn(0f, 1f)
              LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(3.dp)),
                color = HbCaramel,
                trackColor = Color(0xFFE8D1BA)
              )
            }
          }
        }
      }

      // 7. BOTTOM SPACING
      item {
        Spacer(modifier = Modifier.height(28.dp))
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
private fun MiniKpiStat(
  label: String,
  value: String,
  icon: ImageVector
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = HbWarmCream,
      modifier = Modifier.size(16.dp)
    )
    Spacer(modifier = Modifier.width(6.dp))
    Column {
      Text(
        text = label,
        color = HbWarmCream.copy(alpha = 0.8f),
        fontSize = 10.sp
      )
      Text(
        text = value,
        color = HbFrothWhite,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold
      )
    }
  }
}
