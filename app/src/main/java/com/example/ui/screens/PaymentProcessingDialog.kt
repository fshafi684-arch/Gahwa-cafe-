package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CafeOrder
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.ui.theme.GahwaAmberBg
import com.example.ui.theme.GahwaAmberText
import com.example.ui.theme.GahwaGreen
import com.example.ui.theme.GahwaGreenBg
import com.example.ui.theme.GahwaGreenText
import com.example.ui.theme.GahwaTextMuted
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import com.example.ui.theme.ProvideSafeTextToolbar

@Composable
fun PaymentProcessingDialog(
  order: CafeOrder,
  onDismiss: () -> Unit,
  onPaymentConfirmed: (method: PaymentMethod, amountTendered: Double, changeGiven: Double, transactionRef: String?) -> Unit
) {
  var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
  var tenderedInput by remember { mutableStateOf(order.total.toInt().toString()) }
  var transactionRefInput by remember { mutableStateOf("") }
  var isPaymentComplete by remember { mutableStateOf(false) }

  val orderTotal = order.total
  val tenderedAmount = tenderedInput.toDoubleOrNull() ?: 0.0
  val changeAmount = (tenderedAmount - orderTotal).coerceAtLeast(0.0)
  val isCashSufficient = tenderedAmount >= orderTotal

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    ProvideSafeTextToolbar {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = HbWarmCream,
      border = BorderStroke(1.5.dp, Color(0xFFDEC3A6)),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 16.dp)
        .widthIn(max = 540.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp)
          .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        if (!isPaymentComplete) {
          // --- DIALOG HEADER ---
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(HbCaramel),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.Payments,
                  contentDescription = "Payment",
                  tint = HbFrothWhite,
                  modifier = Modifier.size(20.dp)
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "የክፍያ አሰባሰብ",
                  color = HbDarkRoast,
                  fontSize = 18.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "ትዕዛዝ #${order.orderNumber} • ${if (order.isTakeaway) "ፓኬጅ (Takeaway)" else "ጠረጴዛ ${order.tableNumber}"}",
                  color = HbCaramel,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium
                )
              }
            }

            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("close_payment_dialog")
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                tint = HbDarkRoast
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // --- ORDER BILL BREAKDOWN CARD ---
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF3DCC0)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Text(
                text = "የሂሳብ ዝርዝር (Bill Details)",
                color = HbDarkRoast,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
              Spacer(modifier = Modifier.height(6.dp))

              order.items.forEach { item ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = "${item.quantity}x ${item.name}",
                    color = Color(0xFF5E2A12),
                    fontSize = 12.5.sp
                  )
                  Text(
                    text = "${(item.quantity * item.unitPrice).toInt()} ብር",
                    color = HbDarkRoast,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                  )
                }
              }

              if (order.isTakeaway && order.takeawayFee > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = "የፓኬጅ ክፍያ (Takeaway fee)",
                    color = HbCaramel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                  )
                  Text(
                    text = "+${order.takeawayFee.toInt()} ብር",
                    color = HbCaramel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }

              HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = Color(0xFFDEC3A6)
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "የሚከፈል ጠቅላላ ሂሳብ:",
                  color = HbDarkRoast,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "${orderTotal.toInt()} ብር",
                  color = HbDarkRoast,
                  fontSize = 20.sp,
                  fontWeight = FontWeight.ExtraBold
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // --- CASHIER VERIFICATION STATUS BANNER ---
          if (order.cashierVerified) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFDCFCE7))
                .border(1.dp, Color(0xFF86EFAC), RoundedCornerShape(14.dp))
                .padding(12.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.CheckCircle,
                  contentDescription = null,
                  tint = Color(0xFF15803D),
                  modifier = Modifier.size(22.dp)
                )
                Column {
                  Text(
                    text = "ትዕዛዙ በካሼር ተረጋግጦ ወደ ኩሽና ተልኳል!",
                    color = Color(0xFF15803D),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                  )
                  Text(
                    text = "አረጋጋጭ ካሼር: ${order.cashierVerifiedBy ?: "ዋና ካሼር"} • ጠረጴዛ በማንኛውም ሰዓት ማጽዳት ይችላሉ",
                    color = Color(0xFF166534),
                    fontSize = 11.5.sp
                  )
                }
              }
            }
          } else {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFEF3C7))
                .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(14.dp))
                .padding(12.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.HourglassTop,
                  contentDescription = null,
                  tint = Color(0xFFB45309),
                  modifier = Modifier.size(22.dp)
                )
                Column {
                  Text(
                    text = "የካሼር ማረጋገጫ (ወደ ኩሽና)",
                    color = Color(0xFF92400E),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                  )
                  Text(
                    text = "ካሼሩ ትዕዛዙን አረጋግጦ ወደ ኩሽና ይልካል፤ ጠረጴዛውን ደግሞ ክፍያው ከመጠናቀቁ በፊትም ማጽዳት ይችላሉ።",
                    color = Color(0xFFB45309),
                    fontSize = 11.5.sp
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // --- PAYMENT METHOD SELECTOR ---
          Text(
            text = "የክፍያ ዘዴ ይምረጡ (Payment Method)",
            color = HbDarkRoast,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
          )

          Spacer(modifier = Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            PaymentMethod.entries.forEach { method ->
              val isSelected = (selectedMethod == method)
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (isSelected) HbCaramel else Color(0xFFEAD2B8))
                  .border(
                    1.dp,
                    if (isSelected) HbDarkRoast else Color(0xFFDEC3A6),
                    RoundedCornerShape(12.dp)
                  )
                  .clickable { selectedMethod = method }
                  .padding(vertical = 10.dp, horizontal = 6.dp)
                  .testTag("payment_method_${method.name}"),
                contentAlignment = Alignment.Center
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Icon(
                    imageVector = when (method) {
                      PaymentMethod.CASH -> Icons.Default.Payments
                      PaymentMethod.TELEBIRR -> Icons.Default.PhoneAndroid
                      PaymentMethod.CBE_BIRR -> Icons.Default.QrCode
                    },
                    contentDescription = method.brandLabel,
                    tint = if (isSelected) HbFrothWhite else HbDarkRoast,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = method.amharic,
                    color = if (isSelected) HbFrothWhite else HbDarkRoast,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // --- METHOD SPECIFIC INPUTS ---
          when (selectedMethod) {
            PaymentMethod.CASH -> {
              // Cash calculation
              Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = "የተቀበሉት ጥሬ ገንዘብ (Cash Tendered):",
                  color = HbDarkRoast,
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Quick Amount chips
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  listOf(orderTotal.toInt(), 200, 500, 1000).distinct().forEach { amt ->
                    Box(
                      modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (tenderedInput == amt.toString()) HbDarkRoast else Color(0xFFEAD2B8))
                        .clickable { tenderedInput = amt.toString() }
                        .padding(vertical = 6.dp),
                      contentAlignment = Alignment.Center
                    ) {
                      Text(
                        text = if (amt == orderTotal.toInt()) "ልክ ($amt)" else "$amt ብር",
                        color = if (tenderedInput == amt.toString()) HbFrothWhite else HbDarkRoast,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                      )
                    }
                  }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                  value = tenderedInput,
                  onValueChange = { input ->
                    if (input.all { it.isDigit() || it == '.' }) tenderedInput = input
                  },
                  label = { Text("የተከፈለ መጠን (ብር)") },
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cash_tendered_input"),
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

                // Change Box
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isCashSufficient) GahwaGreenBg else GahwaAmberBg)
                    .border(
                      1.dp,
                      if (isCashSufficient) Color(0xFF16A34A) else Color(0xFFD97706),
                      RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp)
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = if (isCashSufficient) "ለደንበኛ የሚመለስ መልስ (Change):" else "ቀሪ ያልተከፈለ (Short):",
                      color = if (isCashSufficient) GahwaGreenText else GahwaAmberText,
                      fontSize = 13.sp,
                      fontWeight = FontWeight.Bold
                    )
                    Text(
                      text = if (isCashSufficient) "${changeAmount.toInt()} ብር" else "${(orderTotal - tenderedAmount).toInt()} ብር",
                      color = if (isCashSufficient) GahwaGreenText else GahwaAmberText,
                      fontSize = 16.sp,
                      fontWeight = FontWeight.ExtraBold
                    )
                  }
                }
              }
            }
            PaymentMethod.TELEBIRR, PaymentMethod.CBE_BIRR -> {
              Column(modifier = Modifier.fillMaxWidth()) {
                // Merchant details card
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFEAD2B8))
                    .padding(12.dp)
                ) {
                  Column {
                    Text(
                      text = if (selectedMethod == PaymentMethod.TELEBIRR)
                        "የቴሌብር ነጋዴ ቲል (Telebirr Till): 482910"
                      else
                        "የኢትዮጵያ ንግድ ባንክ (CBE Birr Account): 100029384812",
                      color = HbDarkRoast,
                      fontSize = 12.5.sp,
                      fontWeight = FontWeight.Bold
                    )
                    Text(
                      text = "ተቀባይ: ጋህዋ ካፌ (Gahwa Coffee PLC)",
                      color = HbCaramel,
                      fontSize = 11.5.sp
                    )
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                  value = transactionRefInput,
                  onValueChange = { transactionRefInput = it },
                  label = { Text("የግብይት ማረጋገጫ ቁጥር (Transaction ID / Phone)") },
                  placeholder = { Text("ምሳሌ፡ TB892182") },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("digital_transaction_ref_input"),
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

          Spacer(modifier = Modifier.height(20.dp))

          // --- CONFIRM / SUBMIT BUTTON ---
          Button(
            onClick = {
              val ref = if (selectedMethod == PaymentMethod.CASH) null else transactionRefInput.ifBlank { "APP-${System.currentTimeMillis() % 10000}" }
              onPaymentConfirmed(
                selectedMethod,
                if (selectedMethod == PaymentMethod.CASH) tenderedAmount else orderTotal,
                if (selectedMethod == PaymentMethod.CASH) changeAmount else 0.0,
                ref
              )
              isPaymentComplete = true
            },
            enabled = (selectedMethod != PaymentMethod.CASH || isCashSufficient),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (order.cashierVerified) Color(0xFF15803D) else HbCaramel,
              contentColor = HbFrothWhite,
              disabledContainerColor = Color(0xFFC7B299)
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("confirm_payment_button")
          ) {
            Icon(
              imageVector = if (order.cashierVerified) Icons.Default.CheckCircle else Icons.Default.Payments,
              contentDescription = "Confirm",
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (order.cashierVerified)
                "ክፍያ አረጋግጥ & ጠረጴዛ አጽዳ • ${orderTotal.toInt()} ብር"
              else
                "የክፍያ መረጃ ለካሼር ላክ • ${orderTotal.toInt()} ብር",
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold
            )
          }
        } else {
          // --- PAYMENT RECEIPT CONFIRMATION VIEW ---
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Box(
              modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(if (order.cashierVerified) Color(0xFFDCFCE7) else Color(0xFFE0F2FE))
                .border(2.dp, if (order.cashierVerified) Color(0xFF16A34A) else Color(0xFF0284C7), CircleShape),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Paid",
                tint = if (order.cashierVerified) Color(0xFF16A34A) else Color(0xFF0284C7),
                modifier = Modifier.size(36.dp)
              )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
              text = if (order.cashierVerified) "ክፍያው በተሳካ ሁኔታ ተፈጽሟል!" else "የክፍያ መረጃ ለካሼር ተልኳል!",
              color = HbDarkRoast,
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center
            )

            Text(
              text = if (order.cashierVerified)
                "ትዕዛዝ #${order.orderNumber} ሂሳቡ ተዘግቷል • ጠረጴዛ ${order.tableNumber} ጸድቷል!"
              else
                "ትዕዛዝ #${order.orderNumber} መረጃው ተልኳል • ጠረጴዛውን በማንኛውም ሰዓት ማጽዳት ይችላሉ",
              color = HbCaramel,
              fontSize = 12.5.sp,
              textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = Color(0xFFF3DCC0)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text("የክፍያ ዘዴ:", color = Color(0xFF5E2A12), fontSize = 13.sp)
                  Text(selectedMethod.amharic, color = HbDarkRoast, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text("የተከፈለ መጠን:", color = Color(0xFF5E2A12), fontSize = 13.sp)
                  Text("${orderTotal.toInt()} ብር", color = HbDarkRoast, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                if (selectedMethod == PaymentMethod.CASH && changeAmount > 0) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text("የተመለሰ መልስ:", color = GahwaGreenText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("${changeAmount.toInt()} ብር", color = GahwaGreenText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                  }
                }
                if (!order.isTakeaway) {
                  Spacer(modifier = Modifier.height(8.dp))
                  HorizontalDivider(color = Color(0xFFDEC3A6))
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = "ጠረጴዛ ${order.tableNumber} ለጽዳት ተመዝግቧል (Needs Cleaning)",
                    color = Color(0xFFB45309),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
              onClick = onDismiss,
              colors = ButtonDefaults.buttonColors(containerColor = HbDarkRoast, contentColor = HbFrothWhite),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("dismiss_receipt_button")
            ) {
              Text("ተጠናቋል (ተመለስ)", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
    }
  }
}
