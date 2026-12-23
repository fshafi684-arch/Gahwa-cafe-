package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.analytics.FullReportSnapshot
import com.example.analytics.MenuReportRow
import com.example.analytics.MenuSortMode
import com.example.analytics.PeakBucket
import com.example.analytics.TransactionReportRow
import com.example.model.PaymentMethod
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import com.example.ui.theme.InputInnerDark
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.TextMutedLabels
import com.example.ui.theme.TextPrimaryHeadings
import com.example.ui.theme.TextSecondaryBody
import java.util.Locale

internal fun fmtEtb(amount: Double): String {
  val rounded = if (amount % 1.0 == 0.0) {
    String.format(Locale.US, "%,.0f", amount)
  } else {
    String.format(Locale.US, "%,.2f", amount)
  }
  return "$rounded ብር"
}

internal fun fmtNum(amount: Double): String =
  if (amount % 1.0 == 0.0) String.format(Locale.US, "%,.0f", amount)
  else String.format(Locale.US, "%,.2f", amount)

internal fun fmtPct(pct: Double): String = String.format(Locale.US, "%.1f%%", pct)

@Composable
internal fun OverviewReportTab(snapshot: FullReportSnapshot) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. KPI Grid (2x3)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ReportKpiCard(
            modifier = Modifier.weight(1f),
            titleAm = "ጠቅላላ ገቢ",
            titleEn = "Revenue",
            value = fmtEtb(snapshot.totalRevenue),
            accent = HbDarkRoast,
            bg = HbWarmCream
          )
          ReportKpiCard(
            modifier = Modifier.weight(1f),
            titleAm = "የዕቃ ወጪ",
            titleEn = "Cost (COGS)",
            value = fmtEtb(snapshot.totalCost),
            accent = StatusWarning,
            bg = StatusWarningBg
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ReportKpiCard(
            modifier = Modifier.weight(1f),
            titleAm = "የተጣራ ትርፍ",
            titleEn = "Net Profit",
            value = fmtEtb(snapshot.totalProfit),
            accent = StatusSuccess,
            bg = StatusSuccessBg
          )
          ReportKpiCard(
            modifier = Modifier.weight(1f),
            titleAm = "ትርፍ መጠን",
            titleEn = "Profit Margin",
            value = fmtPct(snapshot.profitMarginPercent),
            accent = HbCaramel,
            bg = CardSurface
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ReportKpiCard(
            modifier = Modifier.weight(1f),
            titleAm = "የተረጋገጡ ትዕዛዞች",
            titleEn = "Verified Orders",
            value = "${snapshot.verifiedOrdersCount}",
            accent = HbDarkRoast,
            bg = CardSurface
          )
          ReportKpiCard(
            modifier = Modifier.weight(1f),
            titleAm = "አማካይ ትዕዛዝ",
            titleEn = "Avg Order Value",
            value = fmtEtb(snapshot.averageOrderValue),
            accent = HbCaramel,
            bg = CardSurface
          )
        }
      }
    }

    // 2. Payment Method Split
    item {
      ReportSectionCard(
        titleAm = "የክፍያ መንገዶች",
        titleEn = "Payment Method Split",
        icon = Icons.Default.Payments
      ) {
        if (snapshot.verifiedOrdersCount == 0) {
          InlineEmptyText("በተመረጠው ቀን የተረጋገጠ ክፍያ የለም • No verified payments")
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            snapshot.paymentSplit.forEach { pm ->
              val barColor = when (pm.method) {
                PaymentMethod.CASH -> StatusSuccess
                PaymentMethod.TELEBIRR -> Color(0xFF0284C7)
                PaymentMethod.CBE_BIRR -> Color(0xFF7C3AED)
                null -> TextMutedLabels
              }
              ShareProgressRow(
                labelAm = pm.labelAm,
                labelEn = "${pm.labelEn} • ${pm.ordersCount} ትዕዛዝ",
                valueText = fmtEtb(pm.revenue),
                sharePct = pm.sharePercent,
                color = barColor
              )
            }
          }
        }
      }
    }

    // 3. Dine-in vs Takeaway & Fee Revenue
    item {
      val svc = snapshot.serviceTypeSplit
      ReportSectionCard(
        titleAm = "ውስጥ መመገቢያ እና መውሰጃ",
        titleEn = "Dine-in vs Takeaway Fees",
        icon = Icons.Default.DeliveryDining
      ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ServiceSplitMiniBox(
            modifier = Modifier.weight(1f),
            titleAm = "ውስጥ",
            titleEn = "Dine-in",
            count = svc.dineInOrders,
            revenue = svc.dineInRevenue,
            profit = svc.dineInProfit,
            icon = Icons.Default.Restaurant,
            accent = HbDarkRoast
          )
          ServiceSplitMiniBox(
            modifier = Modifier.weight(1f),
            titleAm = "መውሰጃ",
            titleEn = "Takeaway",
            count = svc.takeawayOrders,
            revenue = svc.takeawayRevenue,
            profit = svc.takeawayProfit,
            icon = Icons.Default.DeliveryDining,
            accent = HbCaramel
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
          color = HbWarmCream,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, CardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "የማሸጊያ ክፍያ ገቢ • Takeaway Fee Revenue",
              color = TextPrimaryHeadings,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = fmtEtb(svc.takeawayFees),
              color = HbCaramel,
              fontSize = 13.sp,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }
    }

    // 4. Period Breakdown Table (Hourly / Daily / Monthly)
    item {
      ReportSectionCard(
        titleAm = snapshot.breakdownTitleAm,
        titleEn = snapshot.breakdownTitleEn,
        icon = Icons.Default.TrendingUp
      ) {
        if (snapshot.periodRows.isEmpty()) {
          InlineEmptyText("በዚህ ክፍለ ጊዜ ሽያጭ የለም • No sales in this period")
        } else {
          val hScroll = rememberScrollState()
          Column(modifier = Modifier.horizontalScroll(hScroll)) {
            ReportTableHeaderRow(
              columns = listOf(
                "ክፍለ ጊዜ • Period" to 116.dp,
                "ትዕዛዝ" to 58.dp,
                "ገቢ • Rev" to 96.dp,
                "ወጪ • Cost" to 92.dp,
                "ትርፍ • Profit" to 96.dp,
                "መጠን %" to 68.dp
              )
            )
            snapshot.periodRows.forEachIndexed { idx, row ->
              val bg = if (idx % 2 == 0) CardSurface else Color(0xFFFAF2E8)
              Row(
                modifier = Modifier
                  .background(bg)
                  .padding(horizontal = 8.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                TableCell(
                  text = if (row.subLabel.isNotBlank()) "${row.label} (${row.subLabel})" else row.label,
                  width = 116.dp,
                  color = TextPrimaryHeadings,
                  fontWeight = FontWeight.SemiBold,
                  align = TextAlign.Start
                )
                TableCell("${row.ordersCount}", 58.dp, TextSecondaryBody)
                TableCell(fmtNum(row.revenue), 96.dp, TextPrimaryHeadings, FontWeight.SemiBold)
                TableCell(fmtNum(row.cost), 92.dp, StatusWarning)
                TableCell(fmtNum(row.profit), 96.dp, StatusSuccess, FontWeight.Bold)
                TableCell(fmtPct(row.marginPercent), 68.dp, HbCaramel)
              }
              HorizontalDivider(color = Color(0xFFEAD9C5), thickness = 0.5.dp)
            }
          }
        }
      }
    }

    // 5. Peak Hours & Busiest Days
    item {
      ReportSectionCard(
        titleAm = "ከፍተኛ የስራ ሰዓታት እና ቀናት",
        titleEn = "Peak Hours & Busiest Days",
        icon = Icons.Default.AccessTime
      ) {
        if (snapshot.verifiedOrdersCount == 0) {
          InlineEmptyText("መረጃ የለም • No activity yet")
        } else {
          snapshot.topPeakHour?.let { topH ->
            PeakHighlightBanner(
              titleAm = "ከፍተኛ ሰዓት • Peak Hour",
              value = "${topH.labelAm} (${fmtEtb(topH.revenue)})"
            )
            Spacer(modifier = Modifier.height(8.dp))
          }
          if (snapshot.peakHours.isNotEmpty()) {
            Text(
              text = "በሰዓት • By Hour",
              color = TextSecondaryBody,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            snapshot.peakHours.take(5).forEach { bucket ->
              ShareProgressRow(
                labelAm = bucket.labelAm,
                labelEn = "${bucket.labelEn} • ${bucket.ordersCount} ትዕዛዝ",
                valueText = fmtEtb(bucket.revenue),
                sharePct = bucket.sharePercent,
                color = HbCaramel
              )
              Spacer(modifier = Modifier.height(6.dp))
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          HorizontalDivider(color = CardBorder)
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "በሳምንት ቀናት • Busiest Days",
            color = TextSecondaryBody,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(6.dp))
          snapshot.busiestDays.forEach { day ->
            ShareProgressRow(
              labelAm = day.labelAm,
              labelEn = "${day.labelEn} • ${day.ordersCount} ትዕዛዝ",
              valueText = fmtEtb(day.revenue),
              sharePct = day.sharePercent,
              color = HbDarkRoast
            )
            Spacer(modifier = Modifier.height(6.dp))
          }
        }
      }
    }
  }
}

@Composable
internal fun TransactionsReportTab(
  snapshot: FullReportSnapshot,
  onSelectTransaction: (TransactionReportRow) -> Unit
) {
  var searchQuery by remember { mutableStateOf("") }
  var paymentFilter by remember { mutableStateOf<PaymentMethod?>(null) }
  var serviceFilter by remember { mutableStateOf<String>("ALL") } // ALL, DINE_IN, TAKEAWAY

  val filtered = remember(snapshot.transactions, searchQuery, paymentFilter, serviceFilter) {
    val q = searchQuery.trim().lowercase(Locale.ROOT)
    snapshot.transactions.filter { tx ->
      val matchPay = paymentFilter == null || tx.paymentMethod == paymentFilter
      val matchSvc = when (serviceFilter) {
        "DINE_IN" -> !tx.order.isTakeaway
        "TAKEAWAY" -> tx.order.isTakeaway
        else -> true
      }
      val matchQuery = q.isEmpty() ||
        "#${tx.order.orderNumber}".contains(q) ||
        tx.order.waiterName.lowercase(Locale.ROOT).contains(q) ||
        tx.order.items.any { it.name.lowercase(Locale.ROOT).contains(q) }
      matchPay && matchSvc && matchQuery
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("reports_tx_search"),
          placeholder = {
            Text(
              "ትዕዛዝ #, አስተናጋጅ ወይም ምግብ ፈልግ • Search...",
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          },
          leadingIcon = {
            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
          },
          trailingIcon = if (searchQuery.isNotEmpty()) {
            {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
              }
            }
          } else null,
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = HbCaramel,
            unfocusedBorderColor = CardBorder,
            focusedContainerColor = CardSurface,
            unfocusedContainerColor = CardSurface
          )
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          FilterChip(
            selected = serviceFilter == "ALL",
            onClick = { serviceFilter = "ALL" },
            label = { Text("ሁሉም • All (${snapshot.transactions.size})", maxLines = 1, softWrap = false, fontSize = 11.5.sp) },
            shape = RoundedCornerShape(12.dp),
            border = FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = serviceFilter == "ALL",
              borderColor = CardBorder,
              selectedBorderColor = HbDarkRoast
            ),
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = HbDarkRoast,
              selectedLabelColor = HbFrothWhite,
              containerColor = HbWarmCream,
              labelColor = HbDarkRoast
            )
          )
          FilterChip(
            selected = serviceFilter == "DINE_IN",
            onClick = { serviceFilter = if (serviceFilter == "DINE_IN") "ALL" else "DINE_IN" },
            label = { Text("ውስጥ • Dine-in", maxLines = 1, softWrap = false, fontSize = 11.5.sp) },
            shape = RoundedCornerShape(12.dp),
            border = FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = serviceFilter == "DINE_IN",
              borderColor = CardBorder,
              selectedBorderColor = HbDarkRoast
            ),
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = HbDarkRoast,
              selectedLabelColor = HbFrothWhite,
              containerColor = HbWarmCream,
              labelColor = HbDarkRoast
            )
          )
          FilterChip(
            selected = serviceFilter == "TAKEAWAY",
            onClick = { serviceFilter = if (serviceFilter == "TAKEAWAY") "ALL" else "TAKEAWAY" },
            label = { Text("መውሰጃ • Takeaway", maxLines = 1, softWrap = false, fontSize = 11.5.sp) },
            shape = RoundedCornerShape(12.dp),
            border = FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = serviceFilter == "TAKEAWAY",
              borderColor = CardBorder,
              selectedBorderColor = HbDarkRoast
            ),
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = HbDarkRoast,
              selectedLabelColor = HbFrothWhite,
              containerColor = HbWarmCream,
              labelColor = HbDarkRoast
            )
          )
          PaymentMethod.entries.forEach { method ->
            FilterChip(
              selected = paymentFilter == method,
              onClick = { paymentFilter = if (paymentFilter == method) null else method },
              label = { Text("${method.amharic} • ${method.brandLabel}", maxLines = 1, softWrap = false, fontSize = 11.5.sp) },
              shape = RoundedCornerShape(12.dp),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = paymentFilter == method,
                borderColor = CardBorder,
                selectedBorderColor = HbCaramel
              ),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = HbCaramel,
                selectedLabelColor = HbFrothWhite,
                containerColor = CardSurface,
                labelColor = HbDarkRoast
              )
            )
          }
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        ReportsEmptyCard(
          icon = Icons.Default.ReceiptLong,
          titleAm = "ግብይት አልተገኘም",
          subtitleEn = "No transactions match the selected date range or filters."
        )
      }
    } else {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = CardSurface),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, CardBorder)
        ) {
          val hScroll = rememberScrollState()
          Column(modifier = Modifier.horizontalScroll(hScroll)) {
            ReportTableHeaderRow(
              columns = listOf(
                "#" to 56.dp,
                "ቀን/ሰዓት • Time" to 108.dp,
                "አስተናጋጅ" to 104.dp,
                "አይነት" to 72.dp,
                "ክፍያ" to 88.dp,
                "ሽያጭ" to 84.dp,
                "ወጪ" to 76.dp,
                "ትርፍ" to 84.dp,
                "ሁኔታ" to 84.dp
              )
            )
            filtered.forEachIndexed { idx, tx ->
              val bg = if (idx % 2 == 0) CardSurface else Color(0xFFFAF2E8)
              Row(
                modifier = Modifier
                  .background(bg)
                  .clickable { onSelectTransaction(tx) }
                  .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                TableCell("#${tx.order.orderNumber}", 56.dp, HbDarkRoast, FontWeight.Bold, TextAlign.Start)
                TableCell(tx.formattedDateTime, 108.dp, TextSecondaryBody, align = TextAlign.Start)
                TableCell(tx.order.waiterName.ifBlank { "-" }, 104.dp, TextPrimaryHeadings, FontWeight.Medium, TextAlign.Start)
                TableCell(tx.serviceTypeAm, 72.dp, if (tx.order.isTakeaway) HbCaramel else HbDarkRoast)
                TableCell(tx.paymentLabelAm, 88.dp, TextSecondaryBody)
                TableCell(fmtNum(tx.saleTotal), 84.dp, TextPrimaryHeadings, FontWeight.SemiBold)
                TableCell(fmtNum(tx.costTotal), 76.dp, StatusWarning)
                TableCell(fmtNum(tx.profitTotal), 84.dp, StatusSuccess, FontWeight.Bold)
                Box(modifier = Modifier.width(84.dp), contentAlignment = Alignment.Center) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .background(if (tx.isVerifiedOrPaid) StatusSuccessBg else StatusWarningBg)
                      .padding(horizontal = 6.dp, vertical = 3.dp)
                  ) {
                    Text(
                      text = if (tx.isVerifiedOrPaid) "ተረጋግጧል" else "በመጠበቅ",
                      color = if (tx.isVerifiedOrPaid) StatusSuccess else StatusWarning,
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      softWrap = false
                    )
                  }
                }
              }
              HorizontalDivider(color = Color(0xFFEAD9C5), thickness = 0.5.dp)
            }
          }
        }
      }
      item {
        Text(
          text = "ዝርዝር ለማየት ማንኛውንም ግብይት ይጫኑ • Tap any row for item details",
          color = TextMutedLabels,
          fontSize = 11.sp,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth()
        )
      }
    }
  }
}

@Composable
internal fun WaitersReportTab(snapshot: FullReportSnapshot) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    if (snapshot.waiterRows.isEmpty()) {
      item {
        ReportsEmptyCard(
          icon = Icons.Default.Restaurant,
          titleAm = "የአስተናጋጅ መረጃ የለም",
          subtitleEn = "No waiter activity recorded for this period."
        )
      }
    } else {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = CardSurface),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, CardBorder)
        ) {
          val hScroll = rememberScrollState()
          Column(modifier = Modifier.horizontalScroll(hScroll)) {
            ReportTableHeaderRow(
              columns = listOf(
                "#" to 34.dp,
                "አስተናጋጅ • Waiter" to 124.dp,
                "ትዕዛዝ" to 58.dp,
                "ው/መ" to 64.dp,
                "ገቢ • Rev" to 92.dp,
                "ትርፍ • Profit" to 92.dp,
                "አማካይ" to 82.dp,
                "ድርሻ %" to 68.dp
              )
            )
            snapshot.waiterRows.forEachIndexed { idx, w ->
              val bg = if (idx % 2 == 0) CardSurface else Color(0xFFFAF2E8)
              Row(
                modifier = Modifier
                  .background(bg)
                  .padding(horizontal = 8.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                TableCell("${idx + 1}", 34.dp, HbCaramel, FontWeight.ExtraBold)
                TableCell(w.name, 124.dp, TextPrimaryHeadings, FontWeight.Bold, TextAlign.Start)
                TableCell("${w.ordersCount}", 58.dp, TextPrimaryHeadings, FontWeight.SemiBold)
                TableCell("${w.dineInCount}/${w.takeawayCount}", 64.dp, TextSecondaryBody)
                TableCell(fmtNum(w.revenue), 92.dp, TextPrimaryHeadings, FontWeight.SemiBold)
                TableCell(fmtNum(w.profit), 92.dp, StatusSuccess, FontWeight.Bold)
                TableCell(fmtNum(w.averageOrderValue), 82.dp, TextSecondaryBody)
                TableCell(fmtPct(w.sharePercent), 68.dp, HbCaramel, FontWeight.Bold)
              }
              HorizontalDivider(color = Color(0xFFEAD9C5), thickness = 0.5.dp)
            }
          }
        }
      }
      items(snapshot.waiterRows.take(10), key = { "w_${it.name}" }) { w ->
        Card(
          colors = CardDefaults.cardColors(containerColor = CardSurface),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, CardBorder)
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            ShareProgressRow(
              labelAm = w.name,
              labelEn = "${w.ordersCount} ትዕዛዝ • ውስጥ ${w.dineInCount} / መውሰጃ ${w.takeawayCount}",
              valueText = fmtEtb(w.revenue),
              sharePct = w.sharePercent,
              color = HbCaramel
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun BestMenusReportTab(snapshot: FullReportSnapshot) {
  var sortMode by remember { mutableStateOf(MenuSortMode.QUANTITY) }
  val sortedMenus: List<MenuReportRow> = remember(snapshot.menuRows, sortMode) {
    when (sortMode) {
      MenuSortMode.QUANTITY -> snapshot.menuRows.sortedWith(compareByDescending<MenuReportRow> { it.quantitySold }.thenByDescending { it.revenue })
      MenuSortMode.REVENUE -> snapshot.menuRows.sortedWith(compareByDescending<MenuReportRow> { it.revenue }.thenByDescending { it.quantitySold })
      MenuSortMode.PROFIT -> snapshot.menuRows.sortedWith(compareByDescending<MenuReportRow> { it.profit }.thenByDescending { it.revenue })
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "ደርድር • Sort:",
          color = TextSecondaryBody,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          softWrap = false
        )
        MenuSortMode.entries.forEach { mode ->
          val selected = sortMode == mode
          FilterChip(
            selected = selected,
            onClick = { sortMode = mode },
            label = {
              Text(
                text = "${mode.titleAm} • ${mode.titleEn}",
                maxLines = 1,
                softWrap = false,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
              )
            },
            shape = RoundedCornerShape(12.dp),
            border = FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = selected,
              borderColor = CardBorder,
              selectedBorderColor = HbCaramel
            ),
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = HbCaramel,
              selectedLabelColor = HbFrothWhite,
              containerColor = HbWarmCream,
              labelColor = HbDarkRoast
            )
          )
        }
      }
    }

    if (sortedMenus.isEmpty()) {
      item {
        ReportsEmptyCard(
          icon = Icons.Default.RestaurantMenu,
          titleAm = "የተሸጠ ምናሌ የለም",
          subtitleEn = "No verified menu sales recorded for this period."
        )
      }
    } else {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = CardSurface),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, CardBorder)
        ) {
          val hScroll = rememberScrollState()
          Column(modifier = Modifier.horizontalScroll(hScroll)) {
            ReportTableHeaderRow(
              columns = listOf(
                "#" to 34.dp,
                "ምናሌ • Menu Item" to 146.dp,
                "ብዛት" to 54.dp,
                "ገቢ • Rev" to 88.dp,
                "ወጪ • Cost" to 84.dp,
                "ትርፍ • Profit" to 88.dp,
                "መጠን %" to 68.dp
              )
            )
            sortedMenus.forEachIndexed { idx, m ->
              val bg = if (idx % 2 == 0) CardSurface else Color(0xFFFAF2E8)
              Row(
                modifier = Modifier
                  .background(bg)
                  .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                TableCell("${idx + 1}", 34.dp, HbCaramel, FontWeight.ExtraBold)
                TableCell(m.name, 146.dp, TextPrimaryHeadings, FontWeight.SemiBold, TextAlign.Start)
                TableCell("${m.quantitySold}", 54.dp, HbDarkRoast, FontWeight.Bold)
                TableCell(fmtNum(m.revenue), 88.dp, TextPrimaryHeadings, FontWeight.SemiBold)
                TableCell(fmtNum(m.cost), 84.dp, StatusWarning)
                TableCell(fmtNum(m.profit), 88.dp, StatusSuccess, FontWeight.Bold)
                TableCell(fmtPct(m.marginPercent), 68.dp, HbCaramel)
              }
              HorizontalDivider(color = Color(0xFFEAD9C5), thickness = 0.5.dp)
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun StockUsedReportTab(snapshot: FullReportSnapshot) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = HbWarmCream),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CardBorder)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(HbDarkRoast),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Default.Inventory2, contentDescription = null, tint = HbFrothWhite, modifier = Modifier.size(20.dp))
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "ጠቅላላ የተጠቀመ ክምችት ወጪ",
              color = TextPrimaryHeadings,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Estimated Inventory Usage Cost (${snapshot.stockUsageRows.size} ዓይነት)",
              color = TextSecondaryBody,
              fontSize = 11.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = fmtEtb(snapshot.totalStockUsageCost),
            color = HbDarkRoast,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false
          )
        }
      }
    }

    if (snapshot.unlinkedSoldMenuCount > 0) {
      item {
        Surface(
          color = StatusWarningBg,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, Color(0xFFFCD34D)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "${snapshot.unlinkedSoldMenuCount} የተሸጡ ምናሌዎች ከዝግጅት ቀመር (Recipe Matrix) ጋር አልተገናኙም • Link recipes for complete stock tracking.",
              color = Color(0xFF92400E),
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium
            )
          }
        }
      }
    }

    if (snapshot.stockUsageRows.isEmpty()) {
      item {
        ReportsEmptyCard(
          icon = Icons.Default.Inventory2,
          titleAm = "የክምችት አጠቃቀም መረጃ የለም",
          subtitleEn = "Link ingredients in the Preparation Matrix to automatically track stock usage from sales."
        )
      }
    } else {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = CardSurface),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, CardBorder)
        ) {
          val hScroll = rememberScrollState()
          Column(modifier = Modifier.horizontalScroll(hScroll)) {
            ReportTableHeaderRow(
              columns = listOf(
                "#" to 34.dp,
                "ጥሬ ዕቃ • Stock Item" to 150.dp,
                "የተጠቀመ" to 82.dp,
                "መለኪያ" to 62.dp,
                "ወጪ • Cost" to 88.dp,
                "ቀሪ • Left" to 80.dp,
                "ሁኔታ" to 80.dp
              )
            )
            snapshot.stockUsageRows.forEachIndexed { idx, s ->
              val bg = if (idx % 2 == 0) CardSurface else Color(0xFFFAF2E8)
              val (statusAm, statusFg, statusBg) = when {
                s.remainingStock == null -> Triple("ያልተመዘገበ", TextMutedLabels, InputInnerDark)
                s.isOutOfStock -> Triple("አልቋል", StatusError, StatusErrorBg)
                s.isLowStock -> Triple("አነስተኛ", StatusWarning, StatusWarningBg)
                else -> Triple("በቂ", StatusSuccess, StatusSuccessBg)
              }
              Row(
                modifier = Modifier
                  .background(bg)
                  .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                TableCell("${idx + 1}", 34.dp, HbCaramel, FontWeight.ExtraBold)
                TableCell(s.itemName, 150.dp, TextPrimaryHeadings, FontWeight.SemiBold, TextAlign.Start)
                TableCell(fmtNum(s.quantityUsed), 82.dp, HbDarkRoast, FontWeight.Bold)
                TableCell(s.unit, 62.dp, TextSecondaryBody)
                TableCell(fmtNum(s.estimatedUsageCost), 88.dp, StatusWarning, FontWeight.SemiBold)
                TableCell(s.remainingStock?.let { fmtNum(it) } ?: "-", 80.dp, TextPrimaryHeadings)
                Box(modifier = Modifier.width(80.dp), contentAlignment = Alignment.Center) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .background(statusBg)
                      .padding(horizontal = 6.dp, vertical = 3.dp)
                  ) {
                    Text(
                      text = statusAm,
                      color = statusFg,
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      softWrap = false
                    )
                  }
                }
              }
              HorizontalDivider(color = Color(0xFFEAD9C5), thickness = 0.5.dp)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ReportKpiCard(
  modifier: Modifier = Modifier,
  titleAm: String,
  titleEn: String,
  value: String,
  accent: Color,
  bg: Color
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = bg),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, CardBorder)
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Text(
        text = titleAm,
        color = TextPrimaryHeadings,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = titleEn,
        color = TextMutedLabels,
        fontSize = 10.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = value,
        color = accent,
        fontSize = 16.sp,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun ReportSectionCard(
  titleAm: String,
  titleEn: String,
  icon: ImageVector,
  content: @Composable () -> Unit
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = CardSurface),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, CardBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = HbCaramel, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = titleAm,
            color = TextPrimaryHeadings,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = titleEn,
            color = TextMutedLabels,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
      content()
    }
  }
}

@Composable
private fun ShareProgressRow(
  labelAm: String,
  labelEn: String,
  valueText: String,
  sharePct: Double,
  color: Color
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = labelAm,
          color = TextPrimaryHeadings,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = labelEn,
          color = TextMutedLabels,
          fontSize = 10.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = valueText,
        color = TextPrimaryHeadings,
        fontSize = 12.sp,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        softWrap = false
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = fmtPct(sharePct),
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        softWrap = false
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    LinearProgressIndicator(
      progress = { (sharePct.toFloat() / 100f).coerceIn(0f, 1f) },
      modifier = Modifier
        .fillMaxWidth()
        .height(7.dp)
        .clip(RoundedCornerShape(4.dp)),
      color = color,
      trackColor = Color(0xFFF1E3D2),
      strokeCap = StrokeCap.Round
    )
  }
}

@Composable
private fun ServiceSplitMiniBox(
  modifier: Modifier = Modifier,
  titleAm: String,
  titleEn: String,
  count: Int,
  revenue: Double,
  profit: Double,
  icon: ImageVector,
  accent: Color
) {
  Surface(
    modifier = modifier,
    color = Color(0xFFFAF2E8),
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, CardBorder)
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "$titleAm • $titleEn",
          color = TextPrimaryHeadings,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = fmtEtb(revenue),
        color = accent,
        fontSize = 14.sp,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        softWrap = false
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = "$count ትዕዛዝ • ትርፍ ${fmtNum(profit)}",
        color = TextSecondaryBody,
        fontSize = 10.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun PeakHighlightBanner(titleAm: String, value: String) {
  Surface(
    color = HbWarmCream,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.dp, CardBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = titleAm,
        color = TextSecondaryBody,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = value,
        color = HbDarkRoast,
        fontSize = 12.sp,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        softWrap = false
      )
    }
  }
}

@Composable
private fun ReportTableHeaderRow(columns: List<Pair<String, Dp>>) {
  Row(
    modifier = Modifier
      .background(HbDarkRoast)
      .padding(horizontal = 8.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    columns.forEachIndexed { idx, (label, width) ->
      Text(
        text = label,
        color = HbFrothWhite,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        textAlign = if (idx == 0 || label.contains("•")) TextAlign.Start else TextAlign.End,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
          .width(width)
          .padding(horizontal = 3.dp)
      )
    }
  }
}

@Composable
private fun TableCell(
  text: String,
  width: Dp,
  color: Color,
  fontWeight: FontWeight = FontWeight.Normal,
  align: TextAlign = TextAlign.End
) {
  Text(
    text = text,
    color = color,
    fontSize = 11.5.sp,
    fontWeight = fontWeight,
    textAlign = align,
    maxLines = 1,
    softWrap = false,
    overflow = TextOverflow.Ellipsis,
    modifier = Modifier
      .width(width)
      .padding(horizontal = 3.dp)
  )
}

@Composable
private fun InlineEmptyText(message: String) {
  Text(
    text = message,
    color = TextMutedLabels,
    fontSize = 12.sp,
    textAlign = TextAlign.Center,
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 12.dp)
  )
}

@Composable
private fun ReportsEmptyCard(
  icon: ImageVector,
  titleAm: String,
  subtitleEn: String
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = CardSurface),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, CardBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 32.dp, horizontal = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Box(
        modifier = Modifier
          .size(52.dp)
          .clip(CircleShape)
          .background(HbWarmCream),
        contentAlignment = Alignment.Center
      ) {
        Icon(icon, contentDescription = null, tint = HbCaramel, modifier = Modifier.size(26.dp))
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = titleAm,
        color = TextPrimaryHeadings,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = subtitleEn,
        color = TextSecondaryBody,
        fontSize = 12.sp,
        textAlign = TextAlign.Center
      )
    }
  }
}
