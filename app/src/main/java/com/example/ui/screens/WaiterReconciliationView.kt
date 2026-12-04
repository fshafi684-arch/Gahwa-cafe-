package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CafeOrder
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.ServewareStatus
import com.example.model.WaiterProfile
import com.example.model.WaiterShiftReconciliation
import com.example.ui.CafeViewModel
import com.example.ui.theme.AdaptiveContainer
import com.example.ui.theme.GahwaAmberBg
import com.example.ui.theme.GahwaAmberBorder
import com.example.ui.theme.GahwaAmberText
import com.example.ui.theme.GahwaGreen
import com.example.ui.theme.GahwaGreenBg
import com.example.ui.theme.GahwaGreenText
import com.example.ui.theme.GahwaRedBg
import com.example.ui.theme.GahwaRedText
import com.example.ui.theme.GahwaTextMuted
import com.example.ui.theme.GahwaTextSecondary
import com.example.ui.theme.GahwaGreen
import com.example.ui.theme.GahwaGreenBg
import com.example.ui.theme.GahwaGreenText
import com.example.ui.theme.GahwaRedBg
import com.example.ui.theme.GahwaRedText
import com.example.ui.theme.GahwaTextMuted
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WaiterReconciliationView(
  viewModel: CafeViewModel,
  currentWaiter: WaiterProfile,
  onBack: () -> Unit,
  onProcessPayment: (CafeOrder) -> Unit
) {
  val orders by viewModel.orders.collectAsState()
  val reconciliations by viewModel.shiftReconciliations.collectAsState()
  val allServeware by viewModel.servewareRecords.collectAsState()
  val coroutineScope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val waiterServeware = remember(allServeware, currentWaiter) {
    allServeware.filter { doesServewareBelongToWaiter(it.waiterName, currentWaiter) }
  }

  // Clean waiter name comparison
  val cleanName = currentWaiter.name.takeWhile { it != '(' }.trim()
  val waiterOrders = remember(orders, currentWaiter) {
    orders.filter {
      it.waiterName.equals(currentWaiter.name, ignoreCase = true) ||
        it.waiterName.contains(cleanName, ignoreCase = true) ||
        currentWaiter.name.contains(it.waiterName, ignoreCase = true)
    }
  }

  val paidOrders = waiterOrders.filter { it.paymentStatus == PaymentStatus.PAID }
  val unpaidOrders = waiterOrders.filter { it.paymentStatus != PaymentStatus.PAID }

  val cashOrders = paidOrders.filter { it.paymentMethod == PaymentMethod.CASH }
  val telebirrOrders = paidOrders.filter { it.paymentMethod == PaymentMethod.TELEBIRR }
  val cbeOrders = paidOrders.filter { it.paymentMethod == PaymentMethod.CBE_BIRR }

  val totalRevenue = paidOrders.sumOf { it.total }
  val cashRevenue = cashOrders.sumOf { it.total }
  val telebirrRevenue = telebirrOrders.sumOf { it.total }
  val cbeRevenue = cbeOrders.sumOf { it.total }
  val takeawayFees = paidOrders.filter { it.isTakeaway }.sumOf { it.takeawayFee }
  val unpaidRevenue = unpaidOrders.sumOf { it.total }

  val savedRecon = reconciliations[currentWaiter.name]
  val isSubmitted = savedRecon?.isSubmitted == true

  var countedCashInput by remember(savedRecon, cashRevenue) {
    mutableStateOf(
      if (savedRecon != null) savedRecon.countedCash.toInt().toString()
      else cashRevenue.toInt().toString()
    )
  }
  var notesInput by remember(savedRecon) { mutableStateOf(savedRecon?.note ?: "") }

  val countedCash = countedCashInput.toDoubleOrNull() ?: 0.0
  val discrepancy = countedCash - cashRevenue

  AdaptiveContainer(
    modifier = Modifier
      .fillMaxSize()
      .background(HbWarmCream)
  ) { spec ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 920.dp)
          .padding(horizontal = if (spec.isTabletOrWide) 28.dp else 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
      // --- TOP HEADER ---
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onBack,
              modifier = Modifier.testTag("reconciliation_back_button")
            ) {
              Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Back",
                tint = HbDarkRoast
              )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column {
              Text(
                text = "የፈረቃ ማጠቃለያ ሂሳብ",
                color = HbDarkRoast,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "End-of-Day Shift Reconciliation",
                color = HbCaramel,
                fontSize = 12.sp
              )
            }
          }

          // Shift Status Pill
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(if (isSubmitted) GahwaGreenBg else Color(0xFFFDE68A))
              .border(
                1.dp,
                if (isSubmitted) Color(0xFF16A34A) else Color(0xFFD97706),
                RoundedCornerShape(12.dp)
              )
              .padding(horizontal = 10.dp, vertical = 6.dp)
          ) {
            Text(
              text = if (isSubmitted) "ፈረቃው ተዘግቷል" else "ንቁ ፈረቃ",
              color = if (isSubmitted) GahwaGreenText else Color(0xFF92400E),
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      // --- WAITER PROFILE CARD ---
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = HbDarkRoast),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(HbCaramel),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = currentWaiter.initial,
                color = HbFrothWhite,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
              )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = currentWaiter.name,
                color = HbFrothWhite,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "የተመደበው ክፍል: ${currentWaiter.section} • ዛሬ ቀን: ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())}",
                color = Color(0xFFD3BBA2),
                fontSize = 12.sp
              )
            }
          }
        }
      }

      // --- UNPAID ORDERS ALERT BANNER (If Any) ---
      if (unpaidOrders.isNotEmpty()) {
        item {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = GahwaRedBg),
            border = BorderStroke(1.dp, Color(0xFFDC2626)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.Warning,
                  contentDescription = "Warning",
                  tint = GahwaRedText,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "ያልተከፈሉ ትዕዛዞች አሉ (${unpaidOrders.size} ትዕዛዝ)",
                  color = GahwaRedText,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "ጠቅላላ ያልተሰበሰበ ሂሳብ: ${unpaidRevenue.toInt()} ብር። ፈረቃ ከመዘጋቱ በፊት ሂሳቡ መሰብሰብ አለበት።",
                color = Color(0xFF7F1D1D),
                fontSize = 12.sp
              )

              Spacer(modifier = Modifier.height(10.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                unpaidOrders.take(3).forEach { order ->
                  Button(
                    onClick = { onProcessPayment(order) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                  ) {
                    Text(
                      text = "#${order.orderNumber} (${order.total.toInt()} ብር)",
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      color = Color.White
                    )
                  }
                }
              }
            }
          }
        }
      }

      // --- SERVEWARE SUMMARY BANNER (If Any) ---
      if (waiterServeware.isNotEmpty()) {
        item {
          val uncollected = waiterServeware.count { it.status == ServewareStatus.ISSUED }
          val waitingCashier = waiterServeware.count { it.status == ServewareStatus.WAITER_COLLECTED }
          val verifiedSw = waiterServeware.count { it.status == ServewareStatus.CASHIER_VERIFIED }
          val missingSw = waiterServeware.sumOf { it.totalMissing }
          val hasIssue = uncollected > 0 || missingSw > 0
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
              containerColor = when {
                missingSw > 0 -> GahwaRedBg
                uncollected > 0 -> GahwaAmberBg
                else -> GahwaGreenBg
              }
            ),
            border = BorderStroke(
              1.dp,
              when {
                missingSw > 0 -> Color(0xFFDC2626)
                uncollected > 0 -> GahwaAmberBorder
                else -> Color(0xFF16A34A)
              }
            ),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Text(
                text = "🍽️ የዕለቱ ዕቃዎች ማጠቃለያ (Serveware Status Today)",
                color = when {
                  missingSw > 0 -> GahwaRedText
                  hasIssue -> GahwaAmberText
                  else -> GahwaGreenText
                },
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "ያልተሰበሰበ: $uncollected • ለካሼር የቀረበ: $waitingCashier • በካሼር የተረጋገጠ: $verifiedSw" +
                  if (missingSw > 0) " • ⚠️ $missingSw ጎድሏል" else "",
                color = GahwaTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
              )
            }
          }
        }
      }

      // --- 4 SUMMARY METRIC CARDS ---
      item {
        if (spec.isExpandedWidth) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            ReconMetricCard(
              title = "ጠቅላላ የፈረቃ ገቢ",
              value = "${totalRevenue.toInt()} ብር",
              subtitle = "${paidOrders.size} የተከፈሉ ትዕዛዞች",
              icon = Icons.Default.Payments,
              iconBg = HbCaramel,
              modifier = Modifier.weight(1f)
            )
            ReconMetricCard(
              title = "የሚጠበቅ ጥሬ ገንዘብ",
              value = "${cashRevenue.toInt()} ብር",
              subtitle = "${cashOrders.size} የካሽ ደረሰኞች",
              icon = Icons.Default.Receipt,
              iconBg = Color(0xFF2E7D32),
              modifier = Modifier.weight(1f)
            )
            ReconMetricCard(
              title = "ቴሌብር ክፍያ",
              value = "${telebirrRevenue.toInt()} ብር",
              subtitle = "${telebirrOrders.size} ዲጂታል ግብይቶች",
              icon = Icons.Default.PhoneAndroid,
              iconBg = Color(0xFF0284C7),
              modifier = Modifier.weight(1f)
            )
            ReconMetricCard(
              title = "ሲቢኢ ብር / ባንክ",
              value = "${cbeRevenue.toInt()} ብር",
              subtitle = "${cbeOrders.size} የባንክ ግብይቶች",
              icon = Icons.Default.QrCode,
              iconBg = Color(0xFF7C3AED),
              modifier = Modifier.weight(1f)
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              ReconMetricCard(
                title = "ጠቅላላ የፈረቃ ገቢ",
                value = "${totalRevenue.toInt()} ብር",
                subtitle = "${paidOrders.size} የተከፈሉ ትዕዛዞች",
                icon = Icons.Default.Payments,
                iconBg = HbCaramel,
                modifier = Modifier.weight(1f)
              )

              ReconMetricCard(
                title = "የሚጠበቅ ጥሬ ገንዘብ",
                value = "${cashRevenue.toInt()} ብር",
                subtitle = "${cashOrders.size} የካሽ ደረሰኞች",
                icon = Icons.Default.Receipt,
                iconBg = Color(0xFF2E7D32),
                modifier = Modifier.weight(1f)
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              ReconMetricCard(
                title = "ቴሌብር ክፍያ",
                value = "${telebirrRevenue.toInt()} ብር",
                subtitle = "${telebirrOrders.size} ዲጂታል ግብይቶች",
                icon = Icons.Default.PhoneAndroid,
                iconBg = Color(0xFF0284C7),
                modifier = Modifier.weight(1f)
              )

              ReconMetricCard(
                title = "ሲቢኢ ብር / ባንክ",
                value = "${cbeRevenue.toInt()} ብር",
                subtitle = "${cbeOrders.size} የባንክ ግብይቶች",
                icon = Icons.Default.QrCode,
                iconBg = Color(0xFF7C3AED),
                modifier = Modifier.weight(1f)
              )
            }
          }
        }
      }

      // --- CASH DRAWER RECONCILIATION CARD ---
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = Color(0xFFF3DCC0)),
          border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = "የጥሬ ገንዘብ ቆጠራ እና ማረጋገጫ (Cash Drawer)",
              color = HbDarkRoast,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "በእጅዎ ያለውን ትክክለኛ ጥሬ ገንዘብ ቆጥረው ያስገቡ",
              color = Color(0xFF5E2A12),
              fontSize = 11.5.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "ሲስተሙ የሚጠብቀው ካሽ:",
                color = HbDarkRoast,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
              )
              Text(
                text = "${cashRevenue.toInt()} ብር",
                color = HbDarkRoast,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Counted Cash Input
            OutlinedTextField(
              value = countedCashInput,
              onValueChange = { input ->
                if (input.all { it.isDigit() || it == '.' }) countedCashInput = input
              },
              label = { Text("የተቆጠረ ጥሬ ገንዘብ (Counted Cash)") },
              enabled = !isSubmitted,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("counted_cash_input"),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HbCaramel,
                unfocusedBorderColor = Color(0xFFDEC3A6),
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedTextColor = HbDarkRoast,
                unfocusedTextColor = HbDarkRoast
              ),
              singleLine = true
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Variance / Discrepancy Display
            val isBalanced = discrepancy == 0.0
            val isOverage = discrepancy > 0.0
            val isShortage = discrepancy < 0.0

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                  when {
                    isBalanced -> GahwaGreenBg
                    isOverage -> Color(0xFFE0F2FE)
                    else -> GahwaRedBg
                  }
                )
                .border(
                  1.dp,
                  when {
                    isBalanced -> Color(0xFF16A34A)
                    isOverage -> Color(0xFF0284C7)
                    else -> Color(0xFFDC2626)
                  },
                  RoundedCornerShape(12.dp)
                )
                .padding(12.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = when {
                      isBalanced -> Icons.Default.CheckCircle
                      isOverage -> Icons.Default.CheckCircle
                      else -> Icons.Default.ErrorOutline
                    },
                    contentDescription = "Status",
                    tint = when {
                      isBalanced -> GahwaGreenText
                      isOverage -> Color(0xFF0369A1)
                      else -> GahwaRedText
                    },
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = when {
                      isBalanced -> "ሂሳቡ ትክክል ነው (Balanced)"
                      isOverage -> "ትርፍ ጥሬ ገንዘብ (Overage)"
                      else -> "ጉድለት ጥሬ ገንዘብ (Shortage)"
                    },
                    color = when {
                      isBalanced -> GahwaGreenText
                      isOverage -> Color(0xFF0369A1)
                      else -> GahwaRedText
                    },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                  )
                }

                Text(
                  text = when {
                    isBalanced -> "0 ብር"
                    isOverage -> "+${discrepancy.toInt()} ብር"
                    else -> "${discrepancy.toInt()} ብር"
                  },
                  color = when {
                    isBalanced -> GahwaGreenText
                    isOverage -> Color(0xFF0369A1)
                    else -> GahwaRedText
                  },
                  fontSize = 15.sp,
                  fontWeight = FontWeight.ExtraBold
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Notes field
            OutlinedTextField(
              value = notesInput,
              onValueChange = { notesInput = it },
              label = { Text("ማስታወሻ / አስተያየት (Optional Note)") },
              placeholder = { Text("ምሳሌ፡ 20 ብር ዝርዝር ሳንቲም እጥረት") },
              enabled = !isSubmitted,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("reconciliation_notes_input"),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HbCaramel,
                unfocusedBorderColor = Color(0xFFDEC3A6),
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedTextColor = HbDarkRoast,
                unfocusedTextColor = HbDarkRoast
              ),
              singleLine = true
            )
          }
        }
      }

      // --- SHIFT ORDERS ITEMIZED LIST ---
      item {
        Text(
          text = "የፈረቃው ትዕዛዞች ዝርዝር (${waiterOrders.size} ትዕዛዞች)",
          color = HbDarkRoast,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold
        )
      }

      if (waiterOrders.isEmpty()) {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFFEAD2B8))
              .padding(24.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "ዛሬ በዚህ አስተናጋጅ የተመዘገበ ትዕዛዝ የለም",
              color = Color(0xFF5E2A12),
              fontSize = 13.sp
            )
          }
        }
      } else if (spec.maxWidth >= 720.dp) {
        items(waiterOrders.chunked(2)) { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Box(modifier = Modifier.weight(1f)) {
              ShiftOrderRow(
                order = pair[0],
                onSettleClick = { onProcessPayment(pair[0]) }
              )
            }
            if (pair.size > 1) {
              Box(modifier = Modifier.weight(1f)) {
                ShiftOrderRow(
                  order = pair[1],
                  onSettleClick = { onProcessPayment(pair[1]) }
                )
              }
            } else {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      } else {
        items(waiterOrders) { order ->
          ShiftOrderRow(
            order = order,
            onSettleClick = { onProcessPayment(order) }
          )
        }
      }

      // --- CLOSE SHIFT & SUBMIT BUTTON ---
      item {
        Spacer(modifier = Modifier.height(8.dp))

        if (!isSubmitted) {
          Button(
            onClick = {
              val recon = WaiterShiftReconciliation(
                waiterId = currentWaiter.name,
                waiterName = currentWaiter.name,
                dateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
                totalOrders = waiterOrders.size,
                totalRevenue = totalRevenue,
                cashOrdersCount = cashOrders.size,
                cashRevenue = cashRevenue,
                telebirrOrdersCount = telebirrOrders.size,
                telebirrRevenue = telebirrRevenue,
                cbeOrdersCount = cbeOrders.size,
                cbeRevenue = cbeRevenue,
                takeawayFees = takeawayFees,
                unpaidOrdersCount = unpaidOrders.size,
                unpaidRevenue = unpaidRevenue,
                countedCash = countedCash,
                discrepancy = discrepancy,
                isSubmitted = true,
                submittedTimestamp = System.currentTimeMillis(),
                note = notesInput
              )
              viewModel.submitShiftReconciliation(recon)
              coroutineScope.launch {
                snackbarHostState.showSnackbar("የፈረቃ ሂሳብ ማጠቃለያ ለኃላፊ ተልኳል!")
              }
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = HbDarkRoast,
              contentColor = HbFrothWhite
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("submit_shift_reconciliation_button")
          ) {
            Icon(
              imageVector = Icons.Default.AssignmentTurnedIn,
              contentDescription = "Submit",
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "ፈረቃ ዝጋ እና ሂሳብ አስረክብ (Close Shift & Submit)",
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold
            )
          }
        } else if (savedRecon?.cashierVerified == true) {
          val cashierTime = savedRecon.cashierVerifiedAt?.let {
            SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it))
          } ?: "ዛሬ"
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = GahwaGreenBg),
            border = BorderStroke(1.dp, Color(0xFF16A34A)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("waiter_eod_cashier_verified_card")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Cashier Verified",
                tint = GahwaGreenText,
                modifier = Modifier.size(28.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "✓ በካሼር ተረክቦ ተረጋግጧል (Collected & Verified by Cashier)",
                  color = GahwaGreenText,
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "ተረካቢ ካሼር: ${savedRecon.cashierVerifiedBy ?: "Cashier"} • $cashierTime",
                  color = Color(0xFF166534),
                  fontSize = 12.sp
                )
                Text(
                  text = "የተሰበሰበ ካሽ: ${savedRecon.collectedCashByCashier.toInt()} ብር • ዲጂታል: ${savedRecon.verifiedDigitalAmount.toInt()} ብር" +
                    if (savedRecon.cashierCashVariance != 0.0) " • ልዩነት: ${savedRecon.cashierCashVariance.toInt()} ብር" else "",
                  color = Color(0xFF166534),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.SemiBold
                )
                if (savedRecon.cashierNote.isNotBlank()) {
                  Text(
                    text = "የካሼር ማስታወሻ: ${savedRecon.cashierNote}",
                    color = GahwaTextSecondary,
                    fontSize = 11.sp
                  )
                }
              }
            }
          }
        } else {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = GahwaAmberBg),
            border = BorderStroke(1.dp, GahwaAmberBorder),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("waiter_eod_pending_cashier_card")
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Submitted",
                tint = GahwaAmberText,
                modifier = Modifier.size(26.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "⏳ ለካሼር ቀርቧል — የካሼር የቀን ሂሳብ ርክክብ ይጠበቃል",
                  color = GahwaAmberText,
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "Submitted — Pending Cashier Collection • የቀረበበት ሰዓት: ${savedRecon?.submittedTimestamp?.let { SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it)) } ?: "ዛሬ"}",
                  color = Color(0xFF92400E),
                  fontSize = 11.5.sp
                )
              }
            }
          }
        }
      }
    }

    SnackbarHost(
      hostState = snackbarHostState,
      modifier = Modifier.align(Alignment.BottomCenter)
    )
    }
  }
}

@Composable
private fun ReconMetricCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  iconBg: Color,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = Color(0xFFF3DCC0)),
    border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
    modifier = modifier
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = title,
          color = Color(0xFF5E2A12),
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Medium
        )
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(iconBg),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = value,
        color = HbDarkRoast,
        fontSize = 18.sp,
        fontWeight = FontWeight.ExtraBold
      )

      Text(
        text = subtitle,
        color = HbCaramel,
        fontSize = 11.sp
      )
    }
  }
}

@Composable
private fun ShiftOrderRow(
  order: CafeOrder,
  onSettleClick: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = Color.White),
    border = BorderStroke(1.dp, Color(0xFFE5D5C5)),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "#${order.orderNumber}",
            color = HbDarkRoast,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (order.isTakeaway) "ፓኬጅ" else "ጠረጴዛ ${order.tableNumber}",
            color = HbCaramel,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
          )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = order.items.joinToString(", ") { "${it.quantity}x ${it.name}" },
          color = Color.Gray,
          fontSize = 11.5.sp,
          maxLines = 1
        )
      }

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "${order.total.toInt()} ብር",
          color = HbDarkRoast,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(4.dp))

        if (order.paymentStatus == PaymentStatus.PAID) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(GahwaGreenBg)
              .padding(horizontal = 6.dp, vertical = 2.dp)
          ) {
            Text(
              text = "የተከፈለ (${order.paymentMethod?.amharic ?: "ጥሬ"})",
              color = GahwaGreenText,
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        } else {
          Button(
            onClick = onSettleClick,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
            shape = RoundedCornerShape(6.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            modifier = Modifier.height(26.dp)
          ) {
            Text(
              text = "ክፍያ ሰብስብ",
              color = Color.White,
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }
  }
}
