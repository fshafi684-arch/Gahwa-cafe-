package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ServewareBundle
import com.example.model.ServewareControlRecord
import com.example.model.ServewareStatus
import com.example.model.ServewareType
import com.example.model.WaiterProfile
import com.example.ui.CafeViewModel
import com.example.ui.theme.AdaptiveContainer
import com.example.ui.theme.GahwaAmberBg
import com.example.ui.theme.GahwaAmberBorder
import com.example.ui.theme.GahwaAmberText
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
import com.example.ui.theme.ProvideSafeTextToolbar
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun formatServewareRecordTitle(record: ServewareControlRecord): String {
  return if (record.orderNumber > 0) {
    "ትዕዛዝ #${record.orderNumber} • ጠረጴዛ ${record.tableNumber}"
  } else {
    "ተጨማሪ ዕቃ (Extra) • ጠረጴዛ ${record.tableNumber}"
  }
}

internal fun doesServewareBelongToWaiter(recordWaiterName: String, waiter: WaiterProfile): Boolean {
  val cleanRec = recordWaiterName.trim()
  val cleanWaiter = waiter.name.trim()
  if (cleanRec.equals(cleanWaiter, ignoreCase = true)) return true
  val shortWaiter = cleanWaiter.takeWhile { it != '(' }.trim()
  val shortRec = cleanRec.takeWhile { it != '(' }.trim()
  if (shortWaiter.isNotEmpty() && shortRec.isNotEmpty() && shortWaiter.equals(shortRec, ignoreCase = true)) return true
  if (shortWaiter.isNotEmpty() && cleanRec.contains(shortWaiter, ignoreCase = true)) return true
  if (shortRec.isNotEmpty() && cleanWaiter.contains(shortRec, ignoreCase = true)) return true
  return false
}

@Composable
fun WaiterServewareView(
  viewModel: CafeViewModel,
  currentWaiter: WaiterProfile,
  onBack: () -> Unit
) {
  val allServeware by viewModel.servewareRecords.collectAsState()
  val myRecords = remember(allServeware, currentWaiter) {
    allServeware.filter { doesServewareBelongToWaiter(it.waiterName, currentWaiter) }
  }

  var selectedFilter by remember { mutableStateOf("ለመሰብሰብ") }
  var collectingRecord by remember { mutableStateOf<ServewareControlRecord?>(null) }
  var editingExpectedRecord by remember { mutableStateOf<ServewareControlRecord?>(null) }
  var addingExtraToRecord by remember { mutableStateOf<ServewareControlRecord?>(null) }
  var showIssueExtraDialog by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  val toCollectCount = myRecords.count { it.status == ServewareStatus.ISSUED }
  val withCashierCount = myRecords.count { it.status == ServewareStatus.WAITER_COLLECTED }
  val verifiedCount = myRecords.count { it.status == ServewareStatus.CASHIER_VERIFIED }
  val totalMissingPieces = myRecords.sumOf { it.totalMissing }

  val filteredRecords = remember(myRecords, selectedFilter) {
    when (selectedFilter) {
      "ለመሰብሰብ" -> myRecords.filter { it.status == ServewareStatus.ISSUED }
      "በካሼር እጅ" -> myRecords.filter { it.status == ServewareStatus.WAITER_COLLECTED }
      "የተረጋገጡ" -> myRecords.filter { it.status == ServewareStatus.CASHIER_VERIFIED }
      else -> myRecords
    }
  }

  AdaptiveContainer(
    modifier = Modifier
      .fillMaxSize()
      .background(HbWarmCream)
  ) { spec ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 1040.dp)
          .padding(horizontal = if (spec.isTabletOrWide) 28.dp else 16.dp, vertical = 14.dp)
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(HbFrothWhite)
                .border(1.dp, GahwaSolidCardBorder, CircleShape)
                .clickable(onClick = onBack)
                .testTag("waiter_serveware_back_button"),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "ተመለስ",
                tint = HbDarkRoast,
                modifier = Modifier.size(20.dp)
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "የዕቃዎች ቁጥጥር (Serveware Control)",
                color = HbDarkRoast,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "ሳህን፣ ኩባያ፣ ሹካ፣ ማንኪያ እና ብርጭቆ • ${currentWaiter.name}",
                color = HbCaramel,
                fontSize = 11.5.sp
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = { showIssueExtraDialog = true },
            colors = ButtonDefaults.buttonColors(
              containerColor = HbCaramel,
              contentColor = HbFrothWhite
            ),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("waiter_add_extra_serveware_button")
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "ተጨማሪ ዕቃ",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Summary Metrics Strip
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          ServewareMetricPill(
            label = "ለመሰብሰብ",
            value = "$toCollectCount",
            sub = "To Collect",
            bg = if (toCollectCount > 0) GahwaAmberBg else HbFrothWhite,
            border = if (toCollectCount > 0) GahwaAmberBorder else GahwaSolidCardBorder,
            textColor = if (toCollectCount > 0) GahwaAmberText else HbDarkRoast,
            modifier = Modifier.weight(1f)
          )
          ServewareMetricPill(
            label = "ለካሼር የቀረበ",
            value = "$withCashierCount",
            sub = "Pending Cashier",
            bg = Color(0xFFE0F2FE),
            border = Color(0xFF7DD3FC),
            textColor = Color(0xFF0369A1),
            modifier = Modifier.weight(1f)
          )
          ServewareMetricPill(
            label = "የተረጋገጠ",
            value = "$verifiedCount",
            sub = if (totalMissingPieces > 0) "⚠️ $totalMissingPieces ጎድሏል" else "Verified",
            bg = if (totalMissingPieces > 0) GahwaRedBg else GahwaGreenBg,
            border = if (totalMissingPieces > 0) GahwaRedBorder else GahwaGreenBorder,
            textColor = if (totalMissingPieces > 0) GahwaRedText else GahwaGreenText,
            modifier = Modifier.weight(1f)
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Filter Chips
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          listOf(
            "ለመሰብሰብ" to "ለመሰብሰብ ($toCollectCount)",
            "በካሼር እጅ" to "በካሼር እጅ ($withCashierCount)",
            "የተረጋገጡ" to "የተረጋገጡ ($verifiedCount)",
            "ሁሉም" to "ሁሉም (${myRecords.size})"
          ).forEach { (key, label) ->
            val selected = selectedFilter == key
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) HbCaramel else HbFrothWhite)
                .border(1.dp, if (selected) HbDarkRoast else GahwaSolidCardBorder, RoundedCornerShape(12.dp))
                .clickable { selectedFilter = key }
                .minimumInteractiveComponentSize()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("waiter_serveware_filter_$key"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = label,
                color = if (selected) HbFrothWhite else HbDarkRoast,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredRecords.isEmpty()) {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = HbFrothWhite),
            border = BorderStroke(1.dp, GahwaSolidCardBorder),
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 12.dp)
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Box(
                modifier = Modifier
                  .size(54.dp)
                  .clip(CircleShape)
                  .background(HbWarmCream),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.CleaningServices,
                  contentDescription = null,
                  tint = HbCaramel,
                  modifier = Modifier.size(28.dp)
                )
              }
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = if (myRecords.isEmpty()) {
                  "እስካሁን ለጠረጴዛ የወጣ ዕቃ የለም"
                } else {
                  "በተመረጠው ማጣሪያ ውስጥ ዕቃ የለም"
                },
                color = HbDarkRoast,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "እዚህ የሚበላ (Dine-in) ትዕዛዝ ሲመዘገብ ሳህን፣ ኩባያ፣ ሹካ፣ ማንኪያ እና ብርጭቆ በራስ-ሰር ይቆጠራሉ።",
                color = GahwaTextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
              )
            }
          }
        } else {
          LazyVerticalGrid(
            columns = if (spec.isTabletOrWide) GridCells.Adaptive(minSize = 340.dp) else GridCells.Fixed(1),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            items(filteredRecords, key = { it.id }) { record ->
              WaiterServewareCard(
                record = record,
                onCollectClick = { collectingRecord = record },
                onEditExpectedClick = { editingExpectedRecord = record },
                onAddExtraClick = { addingExtraToRecord = record }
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

  collectingRecord?.let { target ->
    CollectServewareDialog(
      record = target,
      onDismiss = { collectingRecord = null },
      onConfirm = { collectedBundle, note, expectedOverride ->
        viewModel.collectServewareByWaiter(
          recordId = target.id,
          collected = collectedBundle,
          note = note,
          expectedOverride = expectedOverride
        )
        collectingRecord = null
        scope.launch {
          val label = if (target.orderNumber > 0) "የትዕዛዝ #${target.orderNumber}" else "የጠረጴዛ ${target.tableNumber} ተጨማሪ"
          snackbarHostState.showSnackbar("$label ዕቃዎች ተሰብስበው ለካሼር ማረጋገጫ ቀርበዋል።")
        }
      }
    )
  }

  editingExpectedRecord?.let { target ->
    EditExpectedServewareDialog(
      record = target,
      onDismiss = { editingExpectedRecord = null },
      onConfirm = { updatedExpected, note ->
        viewModel.updateExpectedServeware(
          recordId = target.id,
          updatedExpected = updatedExpected,
          note = note
        )
        editingExpectedRecord = null
        scope.launch {
          snackbarHostState.showSnackbar("✓ የወጡ ዕቃዎች ብዛት (${updatedExpected.formatSummaryAm()}) ተስተካክሏል።")
        }
      }
    )
  }

  addingExtraToRecord?.let { target ->
    AddAdditionalServewareDialog(
      record = target,
      onDismiss = { addingExtraToRecord = null },
      onConfirm = { additionalBundle, note ->
        viewModel.addAdditionalServewareToRecord(
          recordId = target.id,
          additional = additionalBundle,
          note = note
        )
        addingExtraToRecord = null
        scope.launch {
          snackbarHostState.showSnackbar("✓ ተጨማሪ ዕቃ (${additionalBundle.formatSummaryAm()}) ተመዝግቧል።")
        }
      }
    )
  }

  if (showIssueExtraDialog) {
    IssueExtraServewareDialog(
      defaultWaiterName = currentWaiter.name,
      availableWaiters = emptyList(),
      onDismiss = { showIssueExtraDialog = false },
      onConfirm = { tableNumber, location, waiterName, extraBundle, reason ->
        viewModel.issueExtraServeware(
          tableNumber = tableNumber,
          tableLocation = location,
          waiterName = waiterName,
          extra = extraBundle,
          reason = reason
        )
        showIssueExtraDialog = false
        selectedFilter = "ለመሰብሰብ"
        scope.launch {
          snackbarHostState.showSnackbar("✓ ለጠረጴዛ $tableNumber ተጨማሪ ዕቃ (${extraBundle.formatSummaryAm()}) ተመዝግቧል።")
        }
      }
    )
  }
}

@Composable
private fun ServewareMetricPill(
  label: String,
  value: String,
  sub: String,
  bg: Color,
  border: Color,
  textColor: Color,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = bg),
    border = BorderStroke(1.dp, border),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
      Text(
        text = label,
        color = textColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1
      )
      Text(
        text = value,
        color = textColor,
        fontSize = 20.sp,
        fontWeight = FontWeight.ExtraBold
      )
      Text(
        text = sub,
        color = textColor.copy(alpha = 0.85f),
        fontSize = 10.sp,
        maxLines = 1
      )
    }
  }
}

@Composable
private fun WaiterServewareCard(
  record: ServewareControlRecord,
  onCollectClick: () -> Unit,
  onEditExpectedClick: () -> Unit,
  onAddExtraClick: () -> Unit
) {
  val statusBg = when (record.status) {
    ServewareStatus.ISSUED -> GahwaAmberBg
    ServewareStatus.WAITER_COLLECTED -> Color(0xFFE0F2FE)
    ServewareStatus.CASHIER_VERIFIED -> if (record.hasDiscrepancy) GahwaRedBg else GahwaGreenBg
  }
  val statusBorder = when (record.status) {
    ServewareStatus.ISSUED -> GahwaAmberBorder
    ServewareStatus.WAITER_COLLECTED -> Color(0xFF7DD3FC)
    ServewareStatus.CASHIER_VERIFIED -> if (record.hasDiscrepancy) GahwaRedBorder else GahwaGreenBorder
  }
  val statusTextColor = when (record.status) {
    ServewareStatus.ISSUED -> GahwaAmberText
    ServewareStatus.WAITER_COLLECTED -> Color(0xFF0369A1)
    ServewareStatus.CASHIER_VERIFIED -> if (record.hasDiscrepancy) GahwaRedText else GahwaGreenText
  }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = HbFrothWhite),
    border = BorderStroke(1.dp, statusBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = formatServewareRecordTitle(record),
            color = HbDarkRoast,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = record.tableLocation,
            color = GahwaTextMuted,
            fontSize = 11.5.sp
          )
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(statusBg)
            .border(1.dp, statusBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(
            text = record.status.labelAm,
            color = statusTextColor,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.Restaurant,
          contentDescription = null,
          tint = HbCaramel,
          modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = record.foodSummary,
          color = GahwaTextSecondary,
          fontSize = 12.sp,
          maxLines = 2
        )
      }

      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider(color = GahwaSolidCardBorder.copy(alpha = 0.6f))
      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "ለትዕዛዙ የወጡ ዕቃዎች (Expected Serveware):",
        color = HbDarkRoast,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold
      )
      Spacer(modifier = Modifier.height(6.dp))

      ServewareCountsRow(
        expected = record.expected,
        actual = when (record.status) {
          ServewareStatus.ISSUED -> null
          ServewareStatus.WAITER_COLLECTED -> record.waiterCollected
          ServewareStatus.CASHIER_VERIFIED -> record.cashierVerifiedCounts
        }
      )

      Spacer(modifier = Modifier.height(10.dp))

      when (record.status) {
        ServewareStatus.ISSUED -> {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = onCollectClick,
              colors = ButtonDefaults.buttonColors(
                containerColor = HbCaramel,
                contentColor = HbFrothWhite
              ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("waiter_collect_serveware_${record.id}")
            ) {
              Icon(
                imageVector = Icons.Default.CleaningServices,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "ዕቃዎቹን ሰብስቤ መልሻለሁ (Collect & Return)",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedButton(
                onClick = onEditExpectedClick,
                border = BorderStroke(1.dp, GahwaSolidCardBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = HbDarkRoast),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("waiter_edit_expected_serveware_${record.id}")
              ) {
                Icon(
                  imageVector = Icons.Default.Edit,
                  contentDescription = null,
                  modifier = Modifier.size(15.dp),
                  tint = HbCaramel
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "ሳህን/ዕቃ አስተካክል",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1
                )
              }

              OutlinedButton(
                onClick = onAddExtraClick,
                border = BorderStroke(1.dp, GahwaSolidCardBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = HbDarkRoast),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("waiter_add_more_serveware_${record.id}")
              ) {
                Icon(
                  imageVector = Icons.Default.Add,
                  contentDescription = null,
                  modifier = Modifier.size(15.dp),
                  tint = HbCaramel
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "+ ተጨማሪ ዕቃ",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1
                )
              }
            }
          }
        }

        ServewareStatus.WAITER_COLLECTED -> {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFE0F2FE))
                .padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.HourglassTop,
                contentDescription = null,
                tint = Color(0xFF0369A1),
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  text = "ለካሼር ቀርቧል — የካሼር ማረጋገጫ ይጠበቃል",
                  color = Color(0xFF0369A1),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "የተሰበሰበው: ${record.waiterCollected.formatSummaryAm()}",
                  color = Color(0xFF0C4A6E),
                  fontSize = 11.sp
                )
                if (record.waiterNote.isNotBlank()) {
                  Text(
                    text = "ማስታወሻ: ${record.waiterNote}",
                    color = Color(0xFF0C4A6E),
                    fontSize = 10.5.sp
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedButton(
                onClick = onEditExpectedClick,
                border = BorderStroke(1.dp, GahwaSolidCardBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = HbDarkRoast),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("waiter_edit_expected_serveware_${record.id}")
              ) {
                Icon(
                  imageVector = Icons.Default.Edit,
                  contentDescription = null,
                  modifier = Modifier.size(15.dp),
                  tint = HbCaramel
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "ሳህን/ዕቃ አስተካክል",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1
                )
              }

              OutlinedButton(
                onClick = onAddExtraClick,
                border = BorderStroke(1.dp, GahwaSolidCardBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = HbDarkRoast),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .testTag("waiter_add_more_serveware_${record.id}")
              ) {
                Icon(
                  imageVector = Icons.Default.Add,
                  contentDescription = null,
                  modifier = Modifier.size(15.dp),
                  tint = HbCaramel
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "+ ተጨማሪ ዕቃ",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1
                )
              }
            }
          }
        }

        ServewareStatus.CASHIER_VERIFIED -> {
          val verifiedTime = record.verifiedAt?.let {
            SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it))
          } ?: ""
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(if (record.hasDiscrepancy) GahwaRedBg else GahwaGreenBg)
              .border(1.dp, if (record.hasDiscrepancy) GahwaRedBorder else GahwaGreenBorder, RoundedCornerShape(10.dp))
              .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = if (record.hasDiscrepancy) Icons.Default.Warning else Icons.Default.CheckCircle,
              contentDescription = null,
              tint = if (record.hasDiscrepancy) GahwaRedText else GahwaGreenText,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = if (record.hasDiscrepancy) {
                  "⚠️ ${record.totalMissing} ዕቃ ጎድሏል • በ${record.verifiedByCashierName ?: "ካሼር"} ተረጋግጧል"
                } else {
                  "✓ ሁሉም ዕቃዎች ተመልሰው በ${record.verifiedByCashierName ?: "ካሼር"} ተረጋግጠዋል"
                },
                color = if (record.hasDiscrepancy) GahwaRedText else GahwaGreenText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "የተረጋገጠው: ${record.cashierVerifiedCounts.formatSummaryAm()}${if (verifiedTime.isNotBlank()) " • $verifiedTime" else ""}",
                color = if (record.hasDiscrepancy) GahwaRedText else Color(0xFF166534),
                fontSize = 11.sp
              )
              if (record.cashierNote.isNotBlank()) {
                Text(
                  text = "የካሼር ማስታወሻ: ${record.cashierNote}",
                  color = GahwaTextSecondary,
                  fontSize = 10.5.sp
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun ServewareCountsRow(
  expected: ServewareBundle,
  actual: ServewareBundle? = null
) {
  val activeTypes = ServewareType.values().filter {
    expected.countFor(it) > 0 || (actual?.countFor(it) ?: 0) > 0
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(6.dp)
  ) {
    activeTypes.forEach { type ->
      val exp = expected.countFor(type)
      val act = actual?.countFor(type)
      val isMissing = act != null && act < exp
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .background(if (isMissing) GahwaRedBg else HbWarmCream)
          .border(1.dp, if (isMissing) GahwaRedBorder else GahwaSolidCardBorder, RoundedCornerShape(8.dp))
          .padding(horizontal = 8.dp, vertical = 5.dp)
      ) {
        Text(
          text = if (act != null) "${type.labelAm}: $act/$exp" else "${type.labelAm}: $exp",
          color = if (isMissing) GahwaRedText else HbDarkRoast,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold
        )
      }
    }
  }
}

@Composable
private fun CollectServewareDialog(
  record: ServewareControlRecord,
  onDismiss: () -> Unit,
  onConfirm: (ServewareBundle, String, ServewareBundle?) -> Unit
) {
  var expectedBundle by remember(record) { mutableStateOf(record.expected) }
  var bundle by remember(record) { mutableStateOf(record.expected) }
  var note by remember(record) { mutableStateOf(record.waiterNote) }
  var showSharedDishAdjuster by remember(record) { mutableStateOf(false) }

  val primaryTypes = ServewareType.values().filter {
    expectedBundle.countFor(it) > 0 || bundle.countFor(it) > 0
  }
  val extraTypes = ServewareType.values().filter { it !in primaryTypes }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    title = {
      Text(
        text = if (record.orderNumber > 0) {
          "የተሰበሰቡ ዕቃዎች (#${record.orderNumber})"
        } else {
          "የተሰበሰቡ ተጨማሪ ዕቃዎች (ጠረጴዛ ${record.tableNumber})"
        },
        color = HbDarkRoast,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      ProvideSafeTextToolbar {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text(
            text = "ከጠረጴዛ ${record.tableNumber} የሰበሰቧቸውን ዕቃዎች ብዛት ያረጋግጡና ለካሼር ያስረክቡ።",
            color = GahwaTextSecondary,
            fontSize = 12.5.sp
          )

          if (expectedBundle.dishes > 0 || record.expected.dishes > 0) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(HbWarmCream)
                .border(1.dp, GahwaSolidCardBorder, RoundedCornerShape(12.dp))
                .padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { showSharedDishAdjuster = !showSharedDishAdjuster }
                  .minimumInteractiveComponentSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "ምግቦቹ በጋራ (በ1 ወይም 2 ሳህን) ከቀረቡ የወጣውን ሳህን አስተካክል",
                  color = HbDarkRoast,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.weight(1f)
                )
                Text(
                  text = if (showSharedDishAdjuster) "ደብቅ" else "አስተካክል",
                  color = HbCaramel,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold
                )
              }

              if (showSharedDishAdjuster) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  listOf(1 to "1 ሳህን (በጋራ)", 2 to "2 ሳህን").forEach { (preset, label) ->
                    val isSelected = expectedBundle.dishes == preset
                    Box(
                      modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) HbCaramel else HbFrothWhite)
                        .border(1.dp, if (isSelected) HbDarkRoast else GahwaSolidCardBorder, RoundedCornerShape(8.dp))
                        .clickable {
                          expectedBundle = expectedBundle.copy(dishes = preset)
                          bundle = bundle.copy(dishes = preset)
                        }
                        .minimumInteractiveComponentSize()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                      contentAlignment = Alignment.Center
                    ) {
                      Text(
                        text = label,
                        color = if (isSelected) HbFrothWhite else HbDarkRoast,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                      )
                    }
                  }
                }

                ServewareStepperRow(
                  label = "የወጣው ሳህን ብዛት (Expected Dishes)",
                  expectedCount = record.expected.dishes,
                  expectedLabel = "የመጀመሪያ (Initial)",
                  currentCount = expectedBundle.dishes,
                  highlightLessThanExpected = false,
                  onCountChange = { next ->
                    expectedBundle = expectedBundle.copy(dishes = next)
                    bundle = bundle.copy(dishes = next)
                  }
                )
              }
            }
          }

          primaryTypes.forEach { type ->
            val expCount = expectedBundle.countFor(type)
            val currentCount = bundle.countFor(type)
            ServewareStepperRow(
              label = "${type.labelAm} (${type.labelEn})",
              expectedCount = expCount,
              currentCount = currentCount,
              onCountChange = { next -> bundle = bundle.withCount(type, next) }
            )
          }

          if (extraTypes.isNotEmpty()) {
            Text(
              text = "ተጨማሪ / ሌሎች ዕቃዎች (Additional Utensils)",
              color = HbCaramel,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
            extraTypes.forEach { type ->
              ServewareStepperRow(
                label = "${type.labelAm} (${type.labelEn})",
                expectedCount = 0,
                currentCount = bundle.countFor(type),
                onCountChange = { next -> bundle = bundle.withCount(type, next) }
              )
            }
          }

          val missing = ServewareType.values().sumOf { type ->
            (expectedBundle.countFor(type) - bundle.countFor(type)).coerceAtLeast(0)
          }
          if (missing > 0) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(GahwaAmberBg)
                .border(1.dp, GahwaAmberBorder, RoundedCornerShape(10.dp))
                .padding(10.dp)
            ) {
              Text(
                text = "⚠️ ከተጠበቀው $missing ዕቃ ጎድሏል — ምክንያቱን ከታች መግለጽ ይችላሉ።",
                color = GahwaAmberText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
          }

          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("ማስታወሻ (Optional Note)") },
            placeholder = { Text("ምሳሌ፡ 1 ስኒ ተሰብሯል / ሁሉም ተመልሷል") },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("waiter_collect_serveware_note"),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = HbCaramel,
              unfocusedBorderColor = GahwaSolidCardBorder,
              focusedTextColor = HbDarkRoast,
              unfocusedTextColor = HbDarkRoast
            ),
            singleLine = true
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val expectedOverride = if (expectedBundle != record.expected) expectedBundle else null
          onConfirm(bundle, note, expectedOverride)
        },
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("confirm_waiter_collect_serveware")
      ) {
        Text("ሰብስቤ አስረክብ", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        border = BorderStroke(1.dp, GahwaSolidCardBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = HbDarkRoast),
        modifier = Modifier.minimumInteractiveComponentSize()
      ) {
        Text("ተመለስ")
      }
    },
    shape = RoundedCornerShape(20.dp)
  )
}

@Composable
internal fun EditExpectedServewareDialog(
  record: ServewareControlRecord,
  onDismiss: () -> Unit,
  onConfirm: (ServewareBundle, String) -> Unit
) {
  var edited by remember(record) { mutableStateOf(record.expected) }
  var note by remember(record) { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    title = {
      Text(
        text = "የወጣውን ሳህን/ዕቃ ብዛት አስተካክል (${if (record.orderNumber > 0) "#${record.orderNumber}" else "ጠረጴዛ ${record.tableNumber}"})",
        color = HbDarkRoast,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      ProvideSafeTextToolbar {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text(
            text = "ምግቦቹ በ1 ወይም በ2 ሳህን በጋራ ከቀረቡ ወይም የወጣው ዕቃ ብዛት የተለየ ከሆነ እዚህ ያስተካክሉ።",
            color = GahwaTextSecondary,
            fontSize = 12.sp
          )

          if (record.expected.dishes > 1 || edited.dishes > 0) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              listOf(1 to "1 ሳህን (በጋራ)", 2 to "2 ሳህን").forEach { (preset, label) ->
                val isSelected = edited.dishes == preset
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) HbCaramel else HbWarmCream)
                    .border(1.dp, if (isSelected) HbDarkRoast else GahwaSolidCardBorder, RoundedCornerShape(10.dp))
                    .clickable { edited = edited.copy(dishes = preset) }
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .testTag("edit_expected_preset_${preset}_dish"),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = label,
                    color = if (isSelected) HbFrothWhite else HbDarkRoast,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }

          ServewareType.values().forEach { type ->
            ServewareStepperRow(
              label = "${type.labelAm} (${type.labelEn})",
              expectedCount = record.expected.countFor(type),
              expectedLabel = "የነበረው (Previous)",
              currentCount = edited.countFor(type),
              highlightLessThanExpected = false,
              onCountChange = { next -> edited = edited.withCount(type, next) }
            )
          }

          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("ማስታወሻ (Optional Note)") },
            placeholder = { Text("ምሳሌ፡ ምግቦቹ በ1 ሳህን በጋራ ቀርበዋል") },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("edit_expected_serveware_note"),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = HbCaramel,
              unfocusedBorderColor = GahwaSolidCardBorder,
              focusedTextColor = HbDarkRoast,
              unfocusedTextColor = HbDarkRoast
            ),
            singleLine = true
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(edited, note) },
        enabled = !edited.isEmpty(),
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("confirm_edit_expected_serveware")
      ) {
        Text("አስተካክል (Save)", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        border = BorderStroke(1.dp, GahwaSolidCardBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = HbDarkRoast),
        modifier = Modifier.minimumInteractiveComponentSize()
      ) {
        Text("ተመለስ")
      }
    },
    shape = RoundedCornerShape(20.dp)
  )
}

@Composable
internal fun AddAdditionalServewareDialog(
  record: ServewareControlRecord,
  onDismiss: () -> Unit,
  onConfirm: (ServewareBundle, String) -> Unit
) {
  var additional by remember(record) { mutableStateOf(ServewareBundle()) }
  var note by remember(record) { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    title = {
      Text(
        text = "ተጨማሪ ዕቃ ጨምር (${if (record.orderNumber > 0) "#${record.orderNumber}" else "ጠረጴዛ ${record.tableNumber}"})",
        color = HbDarkRoast,
        fontSize = 16.5.sp,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      ProvideSafeTextToolbar {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text(
            text = "አሁን ያለው: ${record.expected.formatSummaryAm()}\nለጠረጴዛ ${record.tableNumber} በተጨማሪ የወጡትን ዕቃዎች ብዛት ይምረጡ።",
            color = GahwaTextSecondary,
            fontSize = 12.sp
          )

          ServewareType.values().forEach { type ->
            val currentExpected = record.expected.countFor(type)
            ServewareStepperRow(
              label = "${type.labelAm} (${type.labelEn})",
              expectedCount = currentExpected,
              expectedLabel = "አሁን ያለው (Current)",
              currentCount = additional.countFor(type),
              highlightLessThanExpected = false,
              onCountChange = { next -> additional = additional.withCount(type, next) }
            )
          }

          if (!additional.isEmpty()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(GahwaGreenBg)
                .border(1.dp, GahwaGreenBorder, RoundedCornerShape(10.dp))
                .padding(10.dp)
            ) {
              Text(
                text = "+ ተጨማሪ: ${additional.formatSummaryAm()}",
                color = GahwaGreenText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("ምክንያት / ማስታወሻ (Optional Reason)") },
            placeholder = { Text("ምሳሌ፡ ለተጨማሪ ሰው ሳህን / ተቀይሮ የወጣ") },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("add_additional_serveware_note"),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = HbCaramel,
              unfocusedBorderColor = GahwaSolidCardBorder,
              focusedTextColor = HbDarkRoast,
              unfocusedTextColor = HbDarkRoast
            ),
            singleLine = true
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(additional, note) },
        enabled = !additional.isEmpty(),
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("confirm_add_additional_serveware")
      ) {
        Text("ተጨማሪ ጨምር", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        border = BorderStroke(1.dp, GahwaSolidCardBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = HbDarkRoast),
        modifier = Modifier.minimumInteractiveComponentSize()
      ) {
        Text("ተመለስ")
      }
    },
    shape = RoundedCornerShape(20.dp)
  )
}

@Composable
internal fun IssueExtraServewareDialog(
  defaultWaiterName: String,
  availableWaiters: List<String>,
  onDismiss: () -> Unit,
  onConfirm: (tableNumber: Int, tableLocation: String, waiterName: String, extra: ServewareBundle, reason: String) -> Unit
) {
  var tableNumber by remember { mutableIntStateOf(1) }
  var tableLocation by remember { mutableStateOf("In (እዚህ የሚበላ)") }
  val waiterChoices = remember(availableWaiters, defaultWaiterName) {
    (availableWaiters + defaultWaiterName).map { it.trim() }.filter { it.isNotBlank() }.distinct()
  }
  var selectedWaiter by remember(waiterChoices) {
    mutableStateOf(waiterChoices.firstOrNull() ?: defaultWaiterName)
  }
  var extra by remember { mutableStateOf(ServewareBundle()) }
  var reason by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    title = {
      Text(
        text = "ተጨማሪ ዕቃ መዝግብ (Extra Serveware)",
        color = HbDarkRoast,
        fontSize = 16.5.sp,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      ProvideSafeTextToolbar {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text(
            text = "ከትዕዛዝ ውጪ ለጠረጴዛ የሚወጡ ተጨማሪ ሳህን፣ ኩባያ፣ ሹካ፣ ማንኪያ ወይም ብርጭቆ ይመዝግቡ።",
            color = GahwaTextSecondary,
            fontSize = 12.sp
          )

          // Table number stepper + location toggle
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(HbWarmCream)
              .border(1.dp, GahwaSolidCardBorder, RoundedCornerShape(12.dp))
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column {
              Text("ጠረጴዛ ቁጥር (Table #)", color = HbDarkRoast, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              Text(tableLocation, color = GahwaTextMuted, fontSize = 10.5.sp)
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              IconButton(
                onClick = { if (tableNumber > 1) tableNumber-- },
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(HbFrothWhite)
                  .border(1.dp, GahwaSolidCardBorder, CircleShape)
              ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease table", tint = HbDarkRoast, modifier = Modifier.size(18.dp))
              }
              Text(
                text = "$tableNumber",
                color = HbDarkRoast,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.width(28.dp),
                textAlign = TextAlign.Center
              )
              IconButton(
                onClick = { if (tableNumber < 30) tableNumber++ },
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(HbCaramel)
              ) {
                Icon(Icons.Default.Add, contentDescription = "Increase table", tint = HbFrothWhite, modifier = Modifier.size(18.dp))
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf("In (እዚህ የሚበላ)", "ውጪ (Open Space)").forEach { loc ->
              val isSelected = tableLocation == loc
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (isSelected) HbCaramel else HbFrothWhite)
                  .border(1.dp, if (isSelected) HbDarkRoast else GahwaSolidCardBorder, RoundedCornerShape(10.dp))
                  .clickable { tableLocation = loc }
                  .minimumInteractiveComponentSize()
                  .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = loc,
                  color = if (isSelected) HbFrothWhite else HbDarkRoast,
                  fontSize = 11.sp,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  maxLines = 1
                )
              }
            }
          }

          if (availableWaiters.isNotEmpty() && waiterChoices.isNotEmpty()) {
            Text("አስተናጋጅ (Waiter):", color = HbDarkRoast, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              waiterChoices.forEach { wName ->
                val isSelected = selectedWaiter == wName
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) HbCaramel else HbFrothWhite)
                    .border(1.dp, if (isSelected) HbDarkRoast else GahwaSolidCardBorder, RoundedCornerShape(10.dp))
                    .clickable { selectedWaiter = wName }
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = wName.takeWhile { it != '(' }.trim(),
                    color = if (isSelected) HbFrothWhite else HbDarkRoast,
                    fontSize = 11.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                  )
                }
              }
            }
          }

          ServewareType.values().forEach { type ->
            ServewareStepperRow(
              label = "${type.labelAm} (${type.labelEn})",
              expectedCount = 0,
              expectedLabel = "የወጣ ብዛት (Extra Qty)",
              currentCount = extra.countFor(type),
              highlightLessThanExpected = false,
              onCountChange = { next -> extra = extra.withCount(type, next) }
            )
          }

          OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text("ምክንያት (Optional Reason)") },
            placeholder = { Text("ምሳሌ፡ ለውሃ / ለተጋራ ምግብ / ተቀይሮ የወጣ") },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("issue_extra_serveware_reason"),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = HbCaramel,
              unfocusedBorderColor = GahwaSolidCardBorder,
              focusedTextColor = HbDarkRoast,
              unfocusedTextColor = HbDarkRoast
            ),
            singleLine = true
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(tableNumber, tableLocation, selectedWaiter, extra, reason) },
        enabled = !extra.isEmpty(),
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("confirm_issue_extra_serveware")
      ) {
        Text("ዕቃ መዝግብ", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        border = BorderStroke(1.dp, GahwaSolidCardBorder),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = HbDarkRoast),
        modifier = Modifier.minimumInteractiveComponentSize()
      ) {
        Text("ተመለስ")
      }
    },
    shape = RoundedCornerShape(20.dp)
  )
}

@Composable
internal fun ServewareStepperRow(
  label: String,
  expectedCount: Int,
  currentCount: Int,
  expectedLabel: String = "የተጠበቀ (Expected)",
  highlightLessThanExpected: Boolean = true,
  onCountChange: (Int) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(HbWarmCream)
      .border(1.dp, GahwaSolidCardBorder, RoundedCornerShape(12.dp))
      .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        color = HbDarkRoast,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = "$expectedLabel: $expectedCount",
        color = GahwaTextMuted,
        fontSize = 11.sp
      )
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      IconButton(
        onClick = { onCountChange((currentCount - 1).coerceAtLeast(0)) },
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(HbFrothWhite)
          .border(1.dp, GahwaSolidCardBorder, CircleShape)
      ) {
        Icon(
          imageVector = Icons.Default.Remove,
          contentDescription = "Decrease",
          tint = HbDarkRoast,
          modifier = Modifier.size(18.dp)
        )
      }

      Text(
        text = "$currentCount",
        color = if (highlightLessThanExpected && currentCount < expectedCount) GahwaRedText else HbDarkRoast,
        fontSize = 16.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.width(26.dp),
        textAlign = TextAlign.Center
      )

      IconButton(
        onClick = { onCountChange(currentCount + 1) },
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(HbCaramel)
      ) {
        Icon(
          imageVector = Icons.Default.Add,
          contentDescription = "Increase",
          tint = HbFrothWhite,
          modifier = Modifier.size(18.dp)
        )
      }
    }
  }
}
