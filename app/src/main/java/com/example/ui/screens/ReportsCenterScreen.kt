package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.analytics.FullReportSnapshot
import com.example.analytics.ReportRangePreset
import com.example.analytics.ReportsCenterEngine
import com.example.analytics.TransactionReportRow
import com.example.model.CloudSyncStatus
import com.example.ui.CafeViewModel
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.TextMutedLabels
import com.example.ui.theme.TextPrimaryHeadings
import com.example.ui.theme.TextSecondaryBody
import com.example.util.CsvExportType
import com.example.util.CsvReportExporter
import com.example.util.PdfReportExporter
import com.example.util.ReportPeriod
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

private enum class ReportsSubTab(
  val titleAm: String,
  val titleEn: String,
  val icon: ImageVector
) {
  OVERVIEW("አጠቃላይ", "Overview", Icons.Default.Assessment),
  TRANSACTIONS("ግብይቶች", "Txns", Icons.Default.ReceiptLong),
  WAITERS("አስተናጋጆች", "Waiters", Icons.Default.Group),
  BEST_MENUS("ምናሌ", "Menus", Icons.Default.RestaurantMenu),
  STOCK_USED("ክምችት", "Stock", Icons.Default.Inventory2)
}

@Composable
fun ReportsCenterScreen(
  viewModel: CafeViewModel,
  snackbarHostState: SnackbarHostState,
  modifier: Modifier = Modifier
) {
  val orders by viewModel.orders.collectAsState()
  val waiters by viewModel.waiters.collectAsState()
  val menuItems by viewModel.menuItems.collectAsState()
  val inventory by viewModel.inventory.collectAsState()
  val recipes by viewModel.recipes.collectAsState()
  val syncStatus by viewModel.syncStatus.collectAsState()

  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var selectedPreset by remember { mutableStateOf(ReportRangePreset.DAILY) }
  var customStartMs by remember { mutableStateOf<Long?>(null) }
  var customEndMs by remember { mutableStateOf<Long?>(null) }
  var activeSubTab by remember { mutableStateOf(ReportsSubTab.OVERVIEW) }
  var isRefreshing by remember { mutableStateOf(false) }

  var showDateRangeDialog by remember { mutableStateOf(false) }
  var showExportDialog by remember { mutableStateOf(false) }
  var selectedTransaction by remember { mutableStateOf<TransactionReportRow?>(null) }

  LaunchedEffect(Unit) {
    if (orders.isEmpty()) {
      isRefreshing = true
      viewModel.refreshOrdersFromCloud {
        isRefreshing = false
      }
    }
  }

  val bounds = remember(selectedPreset, customStartMs, customEndMs) {
    ReportsCenterEngine.computeBounds(
      preset = selectedPreset,
      customStartMillis = customStartMs,
      customEndMillis = customEndMs
    )
  }

  val snapshot = remember(selectedPreset, bounds, orders, waiters, menuItems, recipes, inventory) {
    ReportsCenterEngine.buildReportSnapshot(
      preset = selectedPreset,
      bounds = bounds,
      orders = orders,
      waiters = waiters,
      menuItems = menuItems,
      recipes = recipes,
      inventory = inventory
    )
  }

  Column(modifier = modifier.fillMaxSize()) {
    // Top Period & Export Bar
    Surface(
      color = CardSurface,
      shadowElevation = 2.dp,
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(top = 8.dp)) {
        // Active date range banner + symbol-first export icons (48.dp targets)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = bounds.labelAm,
              color = TextPrimaryHeadings,
              fontSize = 13.sp,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${bounds.labelEn} • ${snapshot.verifiedOrdersCount} የተረጋገጡ",
              color = TextSecondaryBody,
              fontSize = 11.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          IconButton(
            onClick = {
              if (!isRefreshing) {
                isRefreshing = true
                viewModel.refreshOrdersFromCloud { count ->
                  isRefreshing = false
                  scope.launch {
                    snackbarHostState.showSnackbar(
                      if (count > 0) "ሪፖርቶች ታድሰዋል • Synced $count orders"
                      else "ከክላውድ አዲስ ግብይት አልተገኘም • No cloud orders found"
                    )
                  }
                }
              }
            },
            modifier = Modifier.testTag("reports_refresh_button")
          ) {
            if (isRefreshing) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = HbCaramel
              )
            } else {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "አድስ • Refresh Orders",
                tint = HbDarkRoast,
                modifier = Modifier.size(22.dp)
              )
            }
          }
          IconButton(
            onClick = { showDateRangeDialog = true },
            modifier = Modifier.testTag("reports_open_calendar_button")
          ) {
            Icon(
              imageVector = Icons.Default.CalendarMonth,
              contentDescription = "ቀን ምረጥ • Select Date Range",
              tint = HbDarkRoast,
              modifier = Modifier.size(22.dp)
            )
          }
          IconButton(
            onClick = { showExportDialog = true },
            modifier = Modifier.testTag("reports_export_button")
          ) {
            Icon(
              imageVector = Icons.Default.Share,
              contentDescription = "ሪፖርት አጋራ • Export PDF/CSV",
              tint = HbCaramel,
              modifier = Modifier.size(22.dp)
            )
          }
        }

        // Period selector chips
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          ReportRangePreset.entries.forEach { preset ->
            val isSelected = selectedPreset == preset
            FilterChip(
              selected = isSelected,
              onClick = {
                if (preset == ReportRangePreset.CUSTOM) {
                  showDateRangeDialog = true
                } else {
                  selectedPreset = preset
                }
              },
              label = {
                Text(
                  text = "${preset.titleAm} • ${preset.titleEn}",
                  fontSize = 11.5.sp,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  maxLines = 1,
                  softWrap = false
                )
              },
              leadingIcon = if (preset == ReportRangePreset.CUSTOM) {
                {
                  Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                  )
                }
              } else null,
              shape = RoundedCornerShape(12.dp),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = isSelected,
                borderColor = CardBorder,
                selectedBorderColor = HbDarkRoast
              ),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = HbDarkRoast,
                selectedLabelColor = HbFrothWhite,
                selectedLeadingIconColor = HbFrothWhite,
                containerColor = HbWarmCream,
                labelColor = HbDarkRoast
              ),
              modifier = Modifier
                .heightIn(min = 44.dp)
                .testTag("reports_preset_${preset.name.lowercase()}")
            )
          }
        }

        // Sleek horizontal-scrolling rounded pill 5-Tab Bar (Amharic + English single-line)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          ReportsSubTab.entries.forEach { tab ->
            val selected = activeSubTab == tab
            Row(
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) HbCaramel else HbWarmCream)
                .border(
                  width = 1.dp,
                  color = if (selected) HbCaramel else CardBorder,
                  shape = RoundedCornerShape(14.dp)
                )
                .clickable { activeSubTab = tab }
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("reports_tab_${tab.name.lowercase()}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = tab.icon,
                contentDescription = null,
                tint = if (selected) HbFrothWhite else HbDarkRoast,
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = "${tab.titleAm} • ${tab.titleEn}",
                color = if (selected) HbFrothWhite else HbDarkRoast,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
              )
            }
          }
        }
      }
    }

    // Helpful hint when no orders are loaded at all (distinguishes signed-out vs empty sales)
    if (orders.isEmpty()) {
      Surface(
        color = StatusWarningBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.4f)),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 8.dp)
      ) {
        Text(
          text = if (syncStatus == CloudSyncStatus.LOCAL_ONLY) {
            "የቀድሞ ሪፖርቶችን ለማምጣት ከGoogle Sync ጋር ይገናኙ ወይም አድስ ይጫኑ • Sign in or tap Refresh to load cloud history"
          } else {
            "እስካሁን የተመዘገበ ግብይት የለም • No orders loaded yet — tap Refresh to re-sync"
          },
          color = HbDarkRoast,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
      }
    }

    // Active Tab Content
    Box(modifier = Modifier.weight(1f)) {
      when (activeSubTab) {
        ReportsSubTab.OVERVIEW -> OverviewReportTab(snapshot = snapshot)
        ReportsSubTab.TRANSACTIONS -> TransactionsReportTab(
          snapshot = snapshot,
          onSelectTransaction = { selectedTransaction = it }
        )
        ReportsSubTab.WAITERS -> WaitersReportTab(snapshot = snapshot)
        ReportsSubTab.BEST_MENUS -> BestMenusReportTab(snapshot = snapshot)
        ReportsSubTab.STOCK_USED -> StockUsedReportTab(snapshot = snapshot)
      }
    }
  }

  if (showDateRangeDialog) {
    ReportsDateRangeDialog(
      initialStartMs = customStartMs ?: bounds.startMillis,
      initialEndMs = customEndMs ?: bounds.endMillis,
      onDismiss = { showDateRangeDialog = false },
      onApplyRange = { startMs, endMs ->
        customStartMs = startMs
        customEndMs = endMs
        selectedPreset = ReportRangePreset.CUSTOM
        showDateRangeDialog = false
      },
      onSelectPreset = { preset ->
        selectedPreset = preset
        showDateRangeDialog = false
      }
    )
  }

  if (showExportDialog) {
    ReportsExportDialog(
      snapshot = snapshot,
      onDismiss = { showExportDialog = false },
      onExportPdf = { share ->
        showExportDialog = false
        try {
          val pdfPeriod = when (snapshot.preset) {
            ReportRangePreset.DAILY -> ReportPeriod.DAILY
            ReportRangePreset.MONTHLY -> ReportPeriod.MONTHLY
            ReportRangePreset.YEARLY -> ReportPeriod.YEARLY
            ReportRangePreset.CUSTOM -> ReportPeriod.CUSTOM
          }
          val data = PdfReportExporter.buildReportDataForRange(
            period = pdfPeriod,
            startMillis = snapshot.bounds.startMillis,
            endMillis = snapshot.bounds.endMillis,
            customDateRangeLabel = snapshot.bounds.labelEn,
            orders = orders,
            waiters = waiters,
            menuItems = menuItems
          )
          val file = PdfReportExporter.generatePdfFile(context, data)
          if (share) {
            PdfReportExporter.sharePdf(context, file, pdfPeriod)
          } else {
            PdfReportExporter.openPdf(context, file)
          }
          scope.launch {
            snackbarHostState.showSnackbar("PDF ሪፖርት ተዘጋጅቷል • PDF report ready")
          }
        } catch (e: Exception) {
          scope.launch {
            snackbarHostState.showSnackbar("PDF መፍጠር አልተቻለም: ${e.localizedMessage ?: "Error"}")
          }
        }
      },
      onExportCsv = { type, share ->
        showExportDialog = false
        try {
          val file = CsvReportExporter.generateCsvFile(context, snapshot, type)
          if (share) {
            CsvReportExporter.shareCsv(context, file, snapshot)
          } else {
            CsvReportExporter.openCsv(context, file)
          }
          scope.launch {
            snackbarHostState.showSnackbar("CSV ሰንጠረዥ ተዘጋጅቷል • CSV ready")
          }
        } catch (e: Exception) {
          scope.launch {
            snackbarHostState.showSnackbar("CSV መፍጠር አልተቻለም: ${e.localizedMessage ?: "Error"}")
          }
        }
      }
    )
  }

  selectedTransaction?.let { tx ->
    TransactionDetailDialog(
      tx = tx,
      onDismiss = { selectedTransaction = null }
    )
  }
}

private fun utcDateMillisToLocalStartOfDay(utcMillis: Long): Long {
  val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
  return Calendar.getInstance().apply {
    set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis
}

private fun localMillisToUtcMidnight(localMillis: Long): Long {
  val local = Calendar.getInstance().apply { timeInMillis = localMillis }
  return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportsDateRangeDialog(
  initialStartMs: Long,
  initialEndMs: Long,
  onDismiss: () -> Unit,
  onApplyRange: (Long, Long) -> Unit,
  onSelectPreset: (ReportRangePreset) -> Unit
) {
  val pickerState = rememberDateRangePickerState(
    initialSelectedStartDateMillis = localMillisToUtcMidnight(initialStartMs),
    initialSelectedEndDateMillis = localMillisToUtcMidnight(initialEndMs)
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Card(
      modifier = Modifier
        .fillMaxWidth(0.95f)
        .heightIn(max = 680.dp),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = CardSurface),
      border = BorderStroke(1.dp, CardBorder)
    ) {
      Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "ቀን ይምረጡ (ከዚህ እስከዚህ)",
              color = TextPrimaryHeadings,
              fontSize = 15.sp,
              fontWeight = FontWeight.ExtraBold
            )
            Text(
              text = "Select start and end date",
              color = TextSecondaryBody,
              fontSize = 11.sp
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "ዝጋ • Close", tint = HbDarkRoast)
          }
        }

        // Quick preset buttons
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          FilterChip(
            selected = false,
            onClick = { onSelectPreset(ReportRangePreset.DAILY) },
            label = { Text("ዛሬ • Today", maxLines = 1, softWrap = false, fontSize = 11.sp) }
          )
          FilterChip(
            selected = false,
            onClick = {
              val end = ReportsCenterEngine.endOfDay(System.currentTimeMillis())
              val start = ReportsCenterEngine.startOfDay(end - 6L * 86_400_000L)
              onApplyRange(start, end)
            },
            label = { Text("7 ቀናት • 7D", maxLines = 1, softWrap = false, fontSize = 11.sp) }
          )
          FilterChip(
            selected = false,
            onClick = {
              val end = ReportsCenterEngine.endOfDay(System.currentTimeMillis())
              val start = ReportsCenterEngine.startOfDay(end - 29L * 86_400_000L)
              onApplyRange(start, end)
            },
            label = { Text("30 ቀናት • 30D", maxLines = 1, softWrap = false, fontSize = 11.sp) }
          )
          FilterChip(
            selected = false,
            onClick = { onSelectPreset(ReportRangePreset.YEARLY) },
            label = { Text("ይህ ዓመት • Year", maxLines = 1, softWrap = false, fontSize = 11.sp) }
          )
        }

        Box(modifier = Modifier.weight(1f)) {
          DateRangePicker(
            state = pickerState,
            showModeToggle = false,
            colors = DatePickerDefaults.colors(
              containerColor = CardSurface,
              titleContentColor = TextPrimaryHeadings,
              headlineContentColor = HbDarkRoast,
              selectedDayContainerColor = HbCaramel,
              selectedDayContentColor = HbFrothWhite,
              dayInSelectionRangeContainerColor = HbWarmCream,
              dayInSelectionRangeContentColor = HbDarkRoast,
              todayDateBorderColor = HbCaramel,
              todayContentColor = HbDarkRoast
            )
          )
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.End
        ) {
          TextButton(onClick = onDismiss) {
            Text("ሰርዝ • Cancel", color = TextSecondaryBody, fontWeight = FontWeight.SemiBold)
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              val sUtc = pickerState.selectedStartDateMillis
              val eUtc = pickerState.selectedEndDateMillis ?: sUtc
              if (sUtc != null && eUtc != null) {
                val startLocal = utcDateMillisToLocalStartOfDay(sUtc)
                val endLocal = ReportsCenterEngine.endOfDay(utcDateMillisToLocalStartOfDay(eUtc))
                onApplyRange(startLocal, endLocal)
              }
            },
            enabled = pickerState.selectedStartDateMillis != null,
            colors = ButtonDefaults.buttonColors(containerColor = HbDarkRoast, contentColor = HbFrothWhite),
            modifier = Modifier.testTag("reports_apply_date_range")
          ) {
            Text("ተግብር • Apply", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun ReportsExportDialog(
  snapshot: FullReportSnapshot,
  onDismiss: () -> Unit,
  onExportPdf: (share: Boolean) -> Unit,
  onExportCsv: (CsvExportType, share: Boolean) -> Unit
) {
  Dialog(onDismissRequest = onDismiss) {
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = CardSurface),
      border = BorderStroke(1.dp, CardBorder)
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "ሪፖርት አውጣ • Export Report",
              color = TextPrimaryHeadings,
              fontSize = 15.sp,
              fontWeight = FontWeight.ExtraBold
            )
            Text(
              text = snapshot.bounds.labelEn,
              color = TextSecondaryBody,
              fontSize = 11.sp
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = HbDarkRoast)
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = CardBorder)
        Spacer(modifier = Modifier.height(12.dp))

        // PDF section
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color(0xFFB91C1C), modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("PDF ሪፖርት • PDF Report", color = TextPrimaryHeadings, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(
            onClick = { onExportPdf(false) },
            modifier = Modifier
              .weight(1f)
              .testTag("export_pdf_open"),
            border = BorderStroke(1.dp, CardBorder)
          ) {
            Text("ክፈት • Open", color = HbDarkRoast, fontSize = 12.sp, maxLines = 1, softWrap = false)
          }
          Button(
            onClick = { onExportPdf(true) },
            modifier = Modifier
              .weight(1f)
              .testTag("export_pdf_share"),
            colors = ButtonDefaults.buttonColors(containerColor = HbDarkRoast, contentColor = HbFrothWhite)
          ) {
            Text("አጋራ • Share", fontSize = 12.sp, maxLines = 1, softWrap = false)
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = CardBorder)
        Spacer(modifier = Modifier.height(12.dp))

        // CSV section (Full & Transactions)
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.TableChart, contentDescription = null, tint = StatusSuccess, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("CSV ሰንጠረዥ • Spreadsheet (Excel/Sheets)", color = TextPrimaryHeadings, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        CsvExportType.entries.forEach { type ->
          Text(
            text = "${type.titleAm} • ${type.titleEn}",
            color = TextSecondaryBody,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = { onExportCsv(type, false) },
              modifier = Modifier
                .weight(1f)
                .testTag("export_csv_open_${type.name.lowercase()}"),
              border = BorderStroke(1.dp, CardBorder)
            ) {
              Text("ክፈት • Open", color = HbDarkRoast, fontSize = 12.sp, maxLines = 1, softWrap = false)
            }
            Button(
              onClick = { onExportCsv(type, true) },
              modifier = Modifier
                .weight(1f)
                .testTag("export_csv_share_${type.name.lowercase()}"),
              colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite)
            ) {
              Text("አጋራ • Share", fontSize = 12.sp, maxLines = 1, softWrap = false)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TransactionDetailDialog(
  tx: TransactionReportRow,
  onDismiss: () -> Unit
) {
  Dialog(onDismissRequest = onDismiss) {
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = CardSurface),
      border = BorderStroke(1.dp, CardBorder)
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "ትዕዛዝ #${tx.order.orderNumber} • Order Detail",
              color = TextPrimaryHeadings,
              fontSize = 16.sp,
              fontWeight = FontWeight.ExtraBold
            )
            Text(
              text = "${tx.dateOnly} • ${tx.timeOnly} • ${tx.order.waiterName}",
              color = TextSecondaryBody,
              fontSize = 11.sp
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = HbDarkRoast)
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(color = HbWarmCream, shape = RoundedCornerShape(8.dp)) {
            Text(
              text = "${tx.serviceTypeAm} (${tx.serviceTypeEn})",
              color = HbDarkRoast,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
          Surface(
            color = if (tx.isVerifiedOrPaid) StatusSuccessBg else StatusWarningBg,
            shape = RoundedCornerShape(8.dp)
          ) {
            Text(
              text = "${tx.paymentLabelAm} • ${if (tx.isVerifiedOrPaid) "ተረጋግጧል" else "በመጠበቅ"}",
              color = if (tx.isVerifiedOrPaid) StatusSuccess else StatusWarning,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = CardBorder)
        Spacer(modifier = Modifier.height(8.dp))

        tx.order.items.forEach { item ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "${item.quantity}x ${item.name}",
              color = TextPrimaryHeadings,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = fmtEtb(item.totalPrice),
              color = TextPrimaryHeadings,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false
            )
          }
        }
        if (tx.order.isTakeaway && tx.order.takeawayFee > 0.0) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "የማሸጊያ ክፍያ • Takeaway Fee",
              color = TextSecondaryBody,
              fontSize = 12.sp,
              modifier = Modifier.weight(1f)
            )
            Text(
              text = fmtEtb(tx.order.takeawayFee),
              color = HbCaramel,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = CardBorder)
        Spacer(modifier = Modifier.height(8.dp))

        DetailMoneyLine("ጠቅላላ ሽያጭ • Sale", fmtEtb(tx.saleTotal), HbDarkRoast)
        DetailMoneyLine("የዕቃ ወጪ • Cost", fmtEtb(tx.costTotal), StatusWarning)
        DetailMoneyLine("የተጣራ ትርፍ • Net Profit", "${fmtEtb(tx.profitTotal)} (${fmtPct(tx.marginPercent)})", StatusSuccess)

        Spacer(modifier = Modifier.height(10.dp))
        Button(
          onClick = onDismiss,
          modifier = Modifier.fillMaxWidth(),
          colors = ButtonDefaults.buttonColors(containerColor = HbDarkRoast, contentColor = HbFrothWhite)
        ) {
          Text("ዝጋ • Close", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun DetailMoneyLine(label: String, value: String, color: Color) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 3.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(text = label, color = TextSecondaryBody, fontSize = 12.sp, modifier = Modifier.weight(1f))
    Text(text = value, color = color, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
  }
}
