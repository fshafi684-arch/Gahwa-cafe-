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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ServewareBundle
import com.example.model.ServewareControlRecord
import com.example.model.ServewareStatus
import com.example.model.ServewareType
import com.example.model.WaiterShiftReconciliation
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CashierServewareVerificationView(
  servewareRecords: List<ServewareControlRecord>,
  waiterNames: List<String>,
  activeCashierName: String,
  isTabletOrWide: Boolean,
  onVerifyServeware: (recordId: String, verifiedCounts: ServewareBundle, note: String, expectedOverride: ServewareBundle?) -> Unit,
  onEditExpectedServeware: (recordId: String, updatedExpected: ServewareBundle, note: String) -> Unit,
  onAddAdditionalServeware: (recordId: String, additional: ServewareBundle, note: String) -> Unit,
  onIssueExtraServeware: (tableNumber: Int, tableLocation: String, waiterName: String, extra: ServewareBundle, reason: String) -> Unit
) {
  var selectedFilter by remember { mutableStateOf("RETURNED") }
  var verifyingRecord by remember { mutableStateOf<ServewareControlRecord?>(null) }
  var editingExpectedRecord by remember { mutableStateOf<ServewareControlRecord?>(null) }
  var addingExtraToRecord by remember { mutableStateOf<ServewareControlRecord?>(null) }
  var showIssueExtraDialog by remember { mutableStateOf(false) }

  val issuedCount = servewareRecords.count { it.status == ServewareStatus.ISSUED }
  val returnedCount = servewareRecords.count { it.status == ServewareStatus.WAITER_COLLECTED }
  val verifiedCount = servewareRecords.count { it.status == ServewareStatus.CASHIER_VERIFIED }
  val totalMissing = servewareRecords.sumOf { it.totalMissing }

  val filteredRecords = remember(servewareRecords, selectedFilter) {
    when (selectedFilter) {
      "RETURNED" -> servewareRecords.filter { it.status == ServewareStatus.WAITER_COLLECTED }
      "ISSUED" -> servewareRecords.filter { it.status == ServewareStatus.ISSUED }
      "VERIFIED" -> servewareRecords.filter { it.status == ServewareStatus.CASHIER_VERIFIED }
      else -> servewareRecords
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Top Summary Strip
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      CashierSummaryMiniCard(
        label = "ለማረጋገጥ ዝግጁ",
        value = "$returnedCount",
        sub = "Returned",
        bg = if (returnedCount > 0) GahwaAmberBg else HbFrothWhite,
        border = if (returnedCount > 0) GahwaAmberBorder else GahwaSolidCardBorder,
        textColor = if (returnedCount > 0) GahwaAmberText else HbDarkRoast,
        modifier = Modifier.weight(1f)
      )
      CashierSummaryMiniCard(
        label = "በአስተናጋጅ እጅ",
        value = "$issuedCount",
        sub = "With Waiters",
        bg = HbWarmCream,
        border = GahwaSolidCardBorder,
        textColor = HbDarkRoast,
        modifier = Modifier.weight(1f)
      )
      CashierSummaryMiniCard(
        label = "የተረጋገጠ / ጉድለት",
        value = "$verifiedCount / $totalMissing",
        sub = if (totalMissing > 0) "Missing pcs" else "All Returned",
        bg = if (totalMissing > 0) GahwaRedBg else GahwaGreenBg,
        border = if (totalMissing > 0) GahwaRedBorder else GahwaGreenBorder,
        textColor = if (totalMissing > 0) GahwaRedText else GahwaGreenText,
        modifier = Modifier.weight(1f)
      )
    }

    // Filter Chips + Add Extra Action
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(bottom = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Button(
        onClick = { showIssueExtraDialog = true },
        colors = ButtonDefaults.buttonColors(containerColor = HbDarkRoast, contentColor = HbFrothWhite),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("cashier_add_extra_serveware_button")
      ) {
        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("ተጨማሪ ዕቃ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
      }

      listOf(
        "RETURNED" to "ለማረጋገጥ ዝግጁ ($returnedCount)",
        "ISSUED" to "በጠረጴዛ ላይ ($issuedCount)",
        "VERIFIED" to "የተረጋገጡ ($verifiedCount)",
        "ALL" to "ሁሉም (${servewareRecords.size})"
      ).forEach { (key, label) ->
        val selected = selectedFilter == key
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) HbCaramel else HbFrothWhite)
            .border(1.dp, if (selected) HbDarkRoast else GahwaSolidCardBorder, RoundedCornerShape(12.dp))
            .clickable { selectedFilter = key }
            .minimumInteractiveComponentSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("cashier_serveware_filter_${key.lowercase()}"),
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

    if (filteredRecords.isEmpty()) {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = HbFrothWhite),
        border = BorderStroke(1.dp, GahwaSolidCardBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(28.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Icon(
            imageVector = Icons.Default.CleaningServices,
            contentDescription = null,
            tint = HbCaramel,
            modifier = Modifier.size(34.dp)
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = if (servewareRecords.isEmpty()) {
              "እስካሁን የወጣ ሳህን/ኩባያ የለም"
            } else {
              "በዚህ ማጣሪያ ውስጥ የቀረበ ዕቃ የለም"
            },
            color = HbDarkRoast,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "አስተናጋጆች ከጠረጴዛ ዕቃዎችን ሰብስበው ሲመልሱ እዚህ በካሼር ይረጋገጣሉ።",
            color = GahwaTextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
          )
        }
      }
    } else {
      LazyVerticalGrid(
        columns = if (isTabletOrWide) GridCells.Adaptive(minSize = 350.dp) else GridCells.Fixed(1),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(filteredRecords, key = { it.id }) { record ->
          CashierServewareCard(
            record = record,
            onVerifyClick = { verifyingRecord = record },
            onEditExpectedClick = { editingExpectedRecord = record },
            onAddExtraClick = { addingExtraToRecord = record }
          )
        }
      }
    }
  }

  verifyingRecord?.let { target ->
    VerifyServewareDialog(
      record = target,
      cashierName = activeCashierName,
      onDismiss = { verifyingRecord = null },
      onConfirm = { verifiedBundle, note, expectedOverride ->
        onVerifyServeware(target.id, verifiedBundle, note, expectedOverride)
        verifyingRecord = null
      }
    )
  }

  editingExpectedRecord?.let { target ->
    EditExpectedServewareDialog(
      record = target,
      onDismiss = { editingExpectedRecord = null },
      onConfirm = { updatedExpected, note ->
        onEditExpectedServeware(target.id, updatedExpected, note)
        editingExpectedRecord = null
      }
    )
  }

  addingExtraToRecord?.let { target ->
    AddAdditionalServewareDialog(
      record = target,
      onDismiss = { addingExtraToRecord = null },
      onConfirm = { additionalBundle, note ->
        onAddAdditionalServeware(target.id, additionalBundle, note)
        addingExtraToRecord = null
      }
    )
  }

  if (showIssueExtraDialog) {
    IssueExtraServewareDialog(
      defaultWaiterName = waiterNames.firstOrNull() ?: "Waiter (አስተናጋጅ)",
      availableWaiters = waiterNames,
      onDismiss = { showIssueExtraDialog = false },
      onConfirm = { tableNumber, location, waiterName, extraBundle, reason ->
        onIssueExtraServeware(tableNumber, location, waiterName, extraBundle, reason)
        showIssueExtraDialog = false
        selectedFilter = "ISSUED"
      }
    )
  }
}

@Composable
private fun CashierServewareCard(
  record: ServewareControlRecord,
  onVerifyClick: () -> Unit,
  onEditExpectedClick: () -> Unit,
  onAddExtraClick: () -> Unit
) {
  val statusBg = when (record.status) {
    ServewareStatus.ISSUED -> HbWarmCream
    ServewareStatus.WAITER_COLLECTED -> GahwaAmberBg
    ServewareStatus.CASHIER_VERIFIED -> if (record.hasDiscrepancy) GahwaRedBg else GahwaGreenBg
  }
  val statusBorder = when (record.status) {
    ServewareStatus.ISSUED -> GahwaSolidCardBorder
    ServewareStatus.WAITER_COLLECTED -> GahwaAmberBorder
    ServewareStatus.CASHIER_VERIFIED -> if (record.hasDiscrepancy) GahwaRedBorder else GahwaGreenBorder
  }
  val statusColor = when (record.status) {
    ServewareStatus.ISSUED -> HbDarkRoast
    ServewareStatus.WAITER_COLLECTED -> GahwaAmberText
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
            text = "አስተናጋጅ: ${record.waiterName} • ${record.tableLocation}",
            color = HbCaramel,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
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
            text = when {
              record.status == ServewareStatus.CASHIER_VERIFIED && record.hasDiscrepancy ->
                "⚠️ ${record.totalMissing} ጎድሏል"
              record.status == ServewareStatus.WAITER_COLLECTED -> "ለማረጋገጥ ዝግጁ"
              else -> record.status.labelAm
            },
            color = statusColor,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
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
          fontSize = 11.5.sp,
          maxLines = 2
        )
      }

      Spacer(modifier = Modifier.height(8.dp))
      HorizontalDivider(color = GahwaSolidCardBorder.copy(alpha = 0.6f))
      Spacer(modifier = Modifier.height(8.dp))

      ServewareCountsRow(
        expected = record.expected,
        actual = when (record.status) {
          ServewareStatus.ISSUED -> null
          ServewareStatus.WAITER_COLLECTED -> record.waiterCollected
          ServewareStatus.CASHIER_VERIFIED -> record.cashierVerifiedCounts
        }
      )

      if (record.waiterNote.isNotBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "የአስተናጋጅ ማስታወሻ: ${record.waiterNote}",
          color = GahwaTextSecondary,
          fontSize = 11.sp
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      if (record.status != ServewareStatus.CASHIER_VERIFIED) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = onVerifyClick,
            colors = ButtonDefaults.buttonColors(
              containerColor = if (record.status == ServewareStatus.WAITER_COLLECTED) HbCaramel else HbDarkRoast,
              contentColor = HbFrothWhite
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("cashier_verify_serveware_${record.id}")
          ) {
            Icon(
              imageVector = Icons.Default.VerifiedUser,
              contentDescription = null,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "ዕቃ መረከብና ማረጋገጥ (Verify Returned Serveware)",
              fontSize = 12.sp,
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
                .testTag("cashier_edit_expected_serveware_${record.id}")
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
                .testTag("cashier_add_more_serveware_${record.id}")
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
      } else {
        val verifiedTime = record.verifiedAt?.let {
          SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it))
        } ?: ""
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (record.hasDiscrepancy) GahwaRedBg else GahwaGreenBg)
            .padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "✓ በ${record.verifiedByCashierName ?: "ካሼር"} ተረጋግጧል${if (verifiedTime.isNotBlank()) " • $verifiedTime" else ""}",
              color = if (record.hasDiscrepancy) GahwaRedText else GahwaGreenText,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
            if (record.cashierNote.isNotBlank()) {
              Text(
                text = "ማስታወሻ: ${record.cashierNote}",
                color = GahwaTextSecondary,
                fontSize = 10.5.sp
              )
            }
          }
          OutlinedButton(
            onClick = onVerifyClick,
            border = BorderStroke(1.dp, GahwaSolidCardBorder),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Text("አስተካክል", fontSize = 11.sp, color = HbDarkRoast)
          }
        }
      }
    }
  }
}

@Composable
private fun VerifyServewareDialog(
  record: ServewareControlRecord,
  cashierName: String,
  onDismiss: () -> Unit,
  onConfirm: (ServewareBundle, String, ServewareBundle?) -> Unit
) {
  val initialBundle = when {
    record.status == ServewareStatus.CASHIER_VERIFIED -> record.cashierVerifiedCounts
    !record.waiterCollected.isEmpty() -> record.waiterCollected
    else -> record.expected
  }
  var expectedBundle by remember(record) { mutableStateOf(record.expected) }
  var verifiedBundle by remember(record) { mutableStateOf(initialBundle) }
  var note by remember(record) { mutableStateOf(record.cashierNote) }
  var showSharedDishAdjuster by remember(record) { mutableStateOf(false) }

  val missingTotal = ServewareType.values().sumOf { type ->
    (expectedBundle.countFor(type) - verifiedBundle.countFor(type)).coerceAtLeast(0)
  }
  val extraReturnedTotal = ServewareType.values().sumOf { type ->
    (verifiedBundle.countFor(type) - expectedBundle.countFor(type)).coerceAtLeast(0)
  }
  val primaryTypes = ServewareType.values().filter {
    expectedBundle.countFor(it) > 0 || verifiedBundle.countFor(it) > 0
  }
  val otherTypes = ServewareType.values().filter { it !in primaryTypes }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    title = {
      Text(
        text = if (record.orderNumber > 0) {
          "የተመለሱ ዕቃዎች ማረጋገጫ (#${record.orderNumber})"
        } else {
          "የተመለሱ ተጨማሪ ዕቃዎች ማረጋገጫ (ጠረጴዛ ${record.tableNumber})"
        },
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
            text = "አስተናጋጅ: ${record.waiterName} • ጠረጴዛ ${record.tableNumber}\nአረጋጋጭ ካሼር: $cashierName",
            color = GahwaTextSecondary,
            fontSize = 12.sp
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
                          verifiedBundle = verifiedBundle.copy(dishes = preset)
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
                    verifiedBundle = verifiedBundle.copy(dishes = next)
                  }
                )
              }
            }
          }

          primaryTypes.forEach { type ->
            val expCount = expectedBundle.countFor(type)
            val currentCount = verifiedBundle.countFor(type)
            ServewareStepperRow(
              label = "${type.labelAm} (${type.labelEn})",
              expectedCount = expCount,
              currentCount = currentCount,
              onCountChange = { next -> verifiedBundle = verifiedBundle.withCount(type, next) }
            )
          }

          if (otherTypes.isNotEmpty()) {
            Text(
              text = "ተጨማሪ የተመለሱ ዕቃዎች (Extra Returned Utensils)",
              color = HbCaramel,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
            otherTypes.forEach { type ->
              ServewareStepperRow(
                label = "${type.labelAm} (${type.labelEn})",
                expectedCount = 0,
                currentCount = verifiedBundle.countFor(type),
                onCountChange = { next -> verifiedBundle = verifiedBundle.withCount(type, next) }
              )
            }
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(if (missingTotal > 0) GahwaRedBg else GahwaGreenBg)
              .border(1.dp, if (missingTotal > 0) GahwaRedBorder else GahwaGreenBorder, RoundedCornerShape(10.dp))
              .padding(10.dp)
          ) {
            Text(
              text = when {
                missingTotal > 0 ->
                  "⚠️ $missingTotal ዕቃ ጎድሏል (Expected ${expectedBundle.totalPieces}, Returned ${verifiedBundle.totalPieces})"
                extraReturnedTotal > 0 ->
                  "✓ ሁሉም ${expectedBundle.totalPieces} + $extraReturnedTotal ተጨማሪ ዕቃዎች ተመልሰዋል"
                else ->
                  "✓ ሁሉም ${expectedBundle.totalPieces} ዕቃዎች በትክክል ተመልሰዋል"
              },
              color = if (missingTotal > 0) GahwaRedText else GahwaGreenText,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
          }

          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("የካሼር ማስታወሻ (Note)") },
            placeholder = { Text("ምሳሌ፡ 1 ኩባያ ተሰብሯል / ሁሉም ሙሉ ነው") },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("cashier_verify_serveware_note"),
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
          onConfirm(verifiedBundle, note, expectedOverride)
        },
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("confirm_cashier_verify_serveware")
      ) {
        Text("አረጋግጥ (Verify)", fontWeight = FontWeight.Bold)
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
fun CashierEodCollectionsView(
  reconciliations: List<WaiterShiftReconciliation>,
  servewareRecords: List<ServewareControlRecord>,
  activeCashierName: String,
  isTabletOrWide: Boolean,
  onVerifyWaiterShift: (waiterName: String, collectedCash: Double, verifiedDigitalAmount: Double, note: String) -> Unit
) {
  var verifyingShift by remember { mutableStateOf<WaiterShiftReconciliation?>(null) }

  val totalExpectedCash = reconciliations.sumOf { it.cashRevenue }
  val totalCollectedCash = reconciliations.filter { it.cashierVerified }.sumOf { it.collectedCashByCashier }
  val totalDigital = reconciliations.sumOf { it.digitalRevenue }
  val totalUnpaidCount = reconciliations.sumOf { it.unpaidOrdersCount }
  val verifiedWaiters = reconciliations.count { it.cashierVerified }

  Column(modifier = Modifier.fillMaxSize()) {
    // Top EOD Summary Banner
    Card(
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = HbDarkRoast),
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 10.dp)
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = "የቀን መጨረሻ የአስተናጋጆች ሂሳብ መሰብሰቢያ",
              color = HbFrothWhite,
              fontSize = 14.5.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "End-of-Day Waiter Payment Collection & Verification",
              color = HbWarmCream,
              fontSize = 11.sp
            )
          }
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(HbCaramel)
              .padding(horizontal = 10.dp, vertical = 4.dp)
          ) {
            Text(
              text = "$verifiedWaiters / ${reconciliations.size} የተረጋገጡ",
              color = HbFrothWhite,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Column(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(Color.White.copy(alpha = 0.1f))
              .padding(8.dp)
          ) {
            Text("የሚጠበቅ ካሽ / የተሰበሰበ", color = HbWarmCream, fontSize = 10.sp)
            Text(
              text = "${totalExpectedCash.toInt()} / ${totalCollectedCash.toInt()} ብር",
              color = Color.White,
              fontSize = 13.sp,
              fontWeight = FontWeight.ExtraBold
            )
          }
          Column(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(Color.White.copy(alpha = 0.1f))
              .padding(8.dp)
          ) {
            Text("ቴሌብር + ሲቢኢ ብር", color = HbWarmCream, fontSize = 10.sp)
            Text(
              text = "${totalDigital.toInt()} ብር",
              color = Color.White,
              fontSize = 13.sp,
              fontWeight = FontWeight.ExtraBold
            )
          }
        }

        if (totalUnpaidCount > 0) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "⚠️ $totalUnpaidCount ያልተከፈሉ ትዕዛዞች አሉ (ከርክክብ በፊት መከፈላቸውን ያረጋግጡ)",
            color = Color(0xFFFDE68A),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }
    }

    if (reconciliations.isEmpty()) {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = HbFrothWhite),
        border = BorderStroke(1.dp, GahwaSolidCardBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(28.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Icon(
            imageVector = Icons.Default.AccountBalanceWallet,
            contentDescription = null,
            tint = HbCaramel,
            modifier = Modifier.size(34.dp)
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "ዛሬ የሰራ አስተናጋጅ ወይም ትዕዛዝ የለም",
            color = HbDarkRoast,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "አስተናጋጆች ትዕዛዝ ሲመዘግቡና ፈረቃ ሲዘጉ የቀን ሂሳብ ርክክብ እዚህ ይታያል።",
            color = GahwaTextSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
          )
        }
      }
    } else {
      LazyVerticalGrid(
        columns = if (isTabletOrWide) GridCells.Adaptive(minSize = 360.dp) else GridCells.Fixed(1),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(reconciliations, key = { it.id }) { recon ->
          val waiterServeware = servewareRecords.filter {
            it.waiterName.equals(recon.waiterName, ignoreCase = true) ||
              it.waiterName.contains(recon.waiterName.takeWhile { ch -> ch != '(' }.trim(), ignoreCase = true)
          }
          val unreturnedServeware = waiterServeware.count { it.status == ServewareStatus.ISSUED }
          val unverifiedServeware = waiterServeware.count { it.status == ServewareStatus.WAITER_COLLECTED }
          val missingServeware = waiterServeware.sumOf { it.totalMissing }

          CashierWaiterEodCard(
            recon = recon,
            unreturnedServeware = unreturnedServeware,
            unverifiedServeware = unverifiedServeware,
            missingServeware = missingServeware,
            onVerifyClick = { verifyingShift = recon }
          )
        }
      }
    }
  }

  verifyingShift?.let { target ->
    VerifyWaiterEodDialog(
      recon = target,
      cashierName = activeCashierName,
      onDismiss = { verifyingShift = null },
      onConfirm = { collectedCash, verifiedDigital, note ->
        onVerifyWaiterShift(target.waiterName, collectedCash, verifiedDigital, note)
        verifyingShift = null
      }
    )
  }
}

@Composable
private fun CashierWaiterEodCard(
  recon: WaiterShiftReconciliation,
  unreturnedServeware: Int,
  unverifiedServeware: Int,
  missingServeware: Int,
  onVerifyClick: () -> Unit
) {
  val statusBg = when {
    recon.cashierVerified -> GahwaGreenBg
    recon.isSubmitted -> GahwaAmberBg
    else -> HbWarmCream
  }
  val statusBorder = when {
    recon.cashierVerified -> GahwaGreenBorder
    recon.isSubmitted -> GahwaAmberBorder
    else -> GahwaSolidCardBorder
  }
  val statusText = when {
    recon.cashierVerified -> "በካሼር ተረክቧል ✓"
    recon.isSubmitted -> "ፈረቃ ተዘግቷል • ለመረከብ ዝግጁ"
    else -> "ፈረቃ ክፍት ነው"
  }
  val statusTextColor = when {
    recon.cashierVerified -> GahwaGreenText
    recon.isSubmitted -> GahwaAmberText
    else -> HbDarkRoast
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
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(HbDarkRoast),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Person,
              contentDescription = null,
              tint = HbFrothWhite,
              modifier = Modifier.size(20.dp)
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = recon.waiterName,
              color = HbDarkRoast,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "${recon.totalOrders} ትዕዛዞች • ጠቅላላ: ${recon.totalRevenue.toInt()} ብር",
              color = HbCaramel,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(statusBg)
            .border(1.dp, statusBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(
            text = statusText,
            color = statusTextColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider(color = GahwaSolidCardBorder.copy(alpha = 0.6f))
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        EodAmountChip("ጥሬ ገንዘብ", "${recon.cashRevenue.toInt()} ብር", "${recon.cashOrdersCount} ትዕዛዝ", Modifier.weight(1f))
        EodAmountChip("ቴሌብር", "${recon.telebirrRevenue.toInt()} ብር", "${recon.telebirrOrdersCount} ትዕዛዝ", Modifier.weight(1f))
        EodAmountChip("ሲቢኢ ብር", "${recon.cbeRevenue.toInt()} ብር", "${recon.cbeOrdersCount} ትዕዛዝ", Modifier.weight(1f))
      }

      if (recon.isSubmitted) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(HbWarmCream)
            .padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "አስተናጋጁ የቆጠረው ካሽ: ${recon.countedCash.toInt()} ብር",
            color = HbDarkRoast,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
          )
          val discLabel = when {
            recon.discrepancy == 0.0 -> "ትክክል (0)"
            recon.discrepancy > 0 -> "+${recon.discrepancy.toInt()} ብር"
            else -> "${recon.discrepancy.toInt()} ብር"
          }
          Text(
            text = discLabel,
            color = if (recon.discrepancy < 0) GahwaRedText else GahwaGreenText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      if (recon.unpaidOrdersCount > 0 || unreturnedServeware > 0 || unverifiedServeware > 0 || missingServeware > 0) {
        Spacer(modifier = Modifier.height(8.dp))
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(GahwaAmberBg)
            .border(1.dp, GahwaAmberBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          if (recon.unpaidOrdersCount > 0) {
            Text(
              text = "⚠️ ${recon.unpaidOrdersCount} ያልተከፈሉ ትዕዛዞች (${recon.unpaidRevenue.toInt()} ብር)",
              color = GahwaAmberText,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
          if (unreturnedServeware > 0 || unverifiedServeware > 0) {
            Text(
              text = "🍽️ ያልተረጋገጠ ዕቃ: $unreturnedServeware በጠረጴዛ ላይ • $unverifiedServeware ለካሼር የቀረበ",
              color = GahwaAmberText,
              fontSize = 11.sp
            )
          }
          if (missingServeware > 0) {
            Text(
              text = "⚠️ የጎደለ ዕቃ: $missingServeware ቁራጭ ተመዝግቧል",
              color = GahwaRedText,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      if (!recon.cashierVerified) {
        Button(
          onClick = onVerifyClick,
          colors = ButtonDefaults.buttonColors(
            containerColor = HbCaramel,
            contentColor = HbFrothWhite
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("cashier_verify_eod_${recon.waiterName}")
        ) {
          Icon(
            imageVector = Icons.Default.Payments,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "የቀን ሂሳብ ሰብስብ እና አረጋግጥ (Collect & Verify EOD Payment)",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
          )
        }
      } else {
        val verifiedTime = recon.cashierVerifiedAt?.let {
          SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it))
        } ?: ""
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(GahwaGreenBg)
            .border(1.dp, GahwaGreenBorder, RoundedCornerShape(10.dp))
            .padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "✓ በ${recon.cashierVerifiedBy ?: "ካሼር"} ተሰብስቦ ተረጋግጧል${if (verifiedTime.isNotBlank()) " • $verifiedTime" else ""}",
              color = GahwaGreenText,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "የተሰበሰበ ካሽ: ${recon.collectedCashByCashier.toInt()} ብር • ዲጂታል: ${recon.verifiedDigitalAmount.toInt()} ብር",
              color = Color(0xFF166534),
              fontSize = 11.sp
            )
            if (recon.cashierCashVariance != 0.0) {
              Text(
                text = "ልዩነት (Variance): ${recon.cashierCashVariance.toInt()} ብር",
                color = if (recon.cashierCashVariance < 0) GahwaRedText else GahwaGreenText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }
            if (recon.cashierNote.isNotBlank()) {
              Text(
                text = "ማስታወሻ: ${recon.cashierNote}",
                color = GahwaTextSecondary,
                fontSize = 10.5.sp
              )
            }
          }
          OutlinedButton(
            onClick = onVerifyClick,
            border = BorderStroke(1.dp, GahwaSolidCardBorder),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Text("አስተካክል", fontSize = 11.sp, color = HbDarkRoast)
          }
        }
      }
    }
  }
}

@Composable
private fun EodAmountChip(
  label: String,
  amount: String,
  countText: String,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(HbWarmCream)
      .border(1.dp, GahwaSolidCardBorder, RoundedCornerShape(10.dp))
      .padding(8.dp)
  ) {
    Text(label, color = GahwaTextMuted, fontSize = 10.sp)
    Text(amount, color = HbDarkRoast, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
    Text(countText, color = HbCaramel, fontSize = 10.sp)
  }
}

@Composable
private fun VerifyWaiterEodDialog(
  recon: WaiterShiftReconciliation,
  cashierName: String,
  onDismiss: () -> Unit,
  onConfirm: (collectedCash: Double, verifiedDigitalAmount: Double, note: String) -> Unit
) {
  var cashInput by remember(recon) {
    val defaultCash = when {
      recon.cashierVerified -> recon.collectedCashByCashier
      recon.isSubmitted && recon.countedCash > 0.0 -> recon.countedCash
      else -> recon.cashRevenue
    }
    mutableStateOf(defaultCash.toInt().toString())
  }
  var digitalInput by remember(recon) {
    val defaultDigital = if (recon.cashierVerified) recon.verifiedDigitalAmount else recon.digitalRevenue
    mutableStateOf(defaultDigital.toInt().toString())
  }
  var note by remember(recon) { mutableStateOf(recon.cashierNote) }

  val collectedCash = cashInput.toDoubleOrNull() ?: 0.0
  val verifiedDigital = digitalInput.toDoubleOrNull() ?: 0.0
  val cashVariance = collectedCash - recon.cashRevenue

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    title = {
      Text(
        text = "የቀን ሂሳብ ርክክብ (${recon.waiterName})",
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
            text = "ተረካቢ ካሼር: $cashierName\nየሚጠበቅ ጥሬ ገንዘብ: ${recon.cashRevenue.toInt()} ብር • ዲጂታል: ${recon.digitalRevenue.toInt()} ብር",
            color = GahwaTextSecondary,
            fontSize = 12.sp
          )

          OutlinedTextField(
            value = cashInput,
            onValueChange = { input -> if (input.all { it.isDigit() || it == '.' }) cashInput = input },
            label = { Text("ከአስተናጋጅ የተሰበሰበ ጥሬ ገንዘብ (Collected Cash)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("cashier_eod_cash_input"),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = HbCaramel,
              unfocusedBorderColor = GahwaSolidCardBorder,
              focusedTextColor = HbDarkRoast,
              unfocusedTextColor = HbDarkRoast
            ),
            singleLine = true
          )

          OutlinedTextField(
            value = digitalInput,
            onValueChange = { input -> if (input.all { it.isDigit() || it == '.' }) digitalInput = input },
            label = { Text("የተረጋገጠ ቴሌብር/ሲቢኢ ብር (Verified Digital)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("cashier_eod_digital_input"),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = HbCaramel,
              unfocusedBorderColor = GahwaSolidCardBorder,
              focusedTextColor = HbDarkRoast,
              unfocusedTextColor = HbDarkRoast
            ),
            singleLine = true
          )

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(
                when {
                  cashVariance == 0.0 -> GahwaGreenBg
                  cashVariance > 0.0 -> Color(0xFFE0F2FE)
                  else -> GahwaRedBg
                }
              )
              .border(
                1.dp,
                when {
                  cashVariance == 0.0 -> GahwaGreenBorder
                  cashVariance > 0.0 -> Color(0xFF7DD3FC)
                  else -> GahwaRedBorder
                },
                RoundedCornerShape(10.dp)
              )
              .padding(10.dp)
          ) {
            Text(
              text = when {
                cashVariance == 0.0 -> "✓ የጥሬ ገንዘብ ርክክብ ትክክል ነው (0 ብር ልዩነት)"
                cashVariance > 0.0 -> "ትርፍ ጥሬ ገንዘብ: +${cashVariance.toInt()} ብር"
                else -> "⚠️ የጥሬ ገንዘብ ጉድለት: ${cashVariance.toInt()} ብር"
              },
              color = when {
                cashVariance == 0.0 -> GahwaGreenText
                cashVariance > 0.0 -> Color(0xFF0369A1)
                else -> GahwaRedText
              },
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
          }

          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("የካሼር ማስታወሻ (Optional Note)") },
            placeholder = { Text("ምሳሌ፡ ሙሉ ገንዘብ በትክክል ተረክቤያለሁ") },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("cashier_eod_note_input"),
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
        onClick = { onConfirm(collectedCash, verifiedDigital, note) },
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("confirm_cashier_verify_eod")
      ) {
        Text("ተረክቤ አረጋግጥ", fontWeight = FontWeight.Bold)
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
private fun CashierSummaryMiniCard(
  label: String,
  value: String,
  sub: String,
  bg: Color,
  border: Color,
  textColor: Color,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(containerColor = bg),
    border = BorderStroke(1.dp, border),
    modifier = modifier
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
      Text(text = label, color = textColor, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
      Text(text = value, color = textColor, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
      Text(text = sub, color = textColor.copy(alpha = 0.8f), fontSize = 10.sp, maxLines = 1)
    }
  }
}
