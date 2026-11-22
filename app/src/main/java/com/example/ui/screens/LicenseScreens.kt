package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeviceLicenseManager
import com.example.model.DeviceLicenseState
import com.example.ui.CafeViewModel
import com.example.ui.theme.CardBorder
import com.example.ui.theme.GahwaGreenText
import com.example.ui.theme.GahwaRedBg
import com.example.ui.theme.GahwaRedText
import com.example.ui.theme.GahwaTextMuted
import com.example.ui.theme.GahwaTextSecondary
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import kotlinx.coroutines.launch

@Composable
fun PaymentLockScreen(
  licenseState: DeviceLicenseState,
  cloudAuthEmail: String?,
  viewModel: CafeViewModel,
  modifier: Modifier = Modifier
) {
  // Strictly block hardware Back navigation when locked
  BackHandler(enabled = true) { }

  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  val espressoGradient = remember {
    Brush.verticalGradient(
      colors = listOf(Color(0xFF230F06), HbDarkRoast, Color(0xFF3E1B0C))
    )
  }

  Scaffold(
    containerColor = Color(0xFF230F06),
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    modifier = modifier.fillMaxSize()
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(espressoGradient)
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 560.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Lock / Tamper Badge Header
        Box(
          modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(
              if (licenseState.isClockTamperDetected) GahwaRedBg else HbWarmCream
            )
            .border(
              2.dp,
              if (licenseState.isClockTamperDetected) GahwaRedText else HbCaramel,
              CircleShape
            ),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = if (licenseState.isClockTamperDetected) Icons.Default.Warning else Icons.Default.Lock,
            contentDescription = "Activation Lock",
            tint = if (licenseState.isClockTamperDetected) GahwaRedText else HbDarkRoast,
            modifier = Modifier.size(34.dp)
          )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = if (licenseState.isClockTamperDetected) {
              "የደህንነት እገዳ (Anti-Tamper Lock)"
            } else {
              "የ14 ቀን ነጻ ሙከራ ጊዜ አልቋል"
            },
            color = HbFrothWhite,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = if (licenseState.isClockTamperDetected) {
              "የስልኩ ሰዓት/ቀን ወደ ኋላ ተመልሷል። አፑን መጠቀም ለመቀጠል እባክዎ የህይወት ዘመን ክፍያ ይፈጽሙ።\n(Clock rollback detected against previous sales records.)"
            } else {
              "የ14 ቀን ሙከራ ተጠናቋል (ቀን ${licenseState.daysElapsed.coerceAtLeast(15)})። መተግበሪያውን ለህይወት ዘመን (Lifetime) ለመክፈት ከታች ባሉት ሂሳቦች ክፍያ ይፈጽሙ።"
            },
            color = HbWarmCream.copy(alpha = 0.9f),
            fontSize = 13.5.sp,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
          )
        }

        // Card 1: Company Bank / Telebirr Payment Accounts
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = HbFrothWhite),
          border = BorderStroke(1.dp, CardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.AccountBalance,
                contentDescription = "Bank Accounts",
                tint = HbCaramel,
                modifier = Modifier.size(22.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "የድርጅቱ የክፍያ ሂሳቦች (Payment Accounts)",
                color = HbDarkRoast,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
              )
            }

            PaymentAccountRow(
              label = "CBE (የኢትዮጵያ ንግድ ባንክ)",
              account = DeviceLicenseManager.OWNER_CBE_ACCOUNT,
              testTag = "copy_cbe_btn",
              onCopy = {
                clipboard.setText(AnnotatedString(DeviceLicenseManager.OWNER_CBE_ACCOUNT))
                scope.launch { snackbarHostState.showSnackbar("CBE ቁጥር ተቀድቷል: ${DeviceLicenseManager.OWNER_CBE_ACCOUNT}") }
              }
            )

            HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))

            PaymentAccountRow(
              label = "Telebirr (ቴሌብር)",
              account = DeviceLicenseManager.OWNER_TELEBIRR_NUMBER,
              testTag = "copy_telebirr_btn",
              onCopy = {
                clipboard.setText(AnnotatedString(DeviceLicenseManager.OWNER_TELEBIRR_NUMBER))
                scope.launch { snackbarHostState.showSnackbar("Telebirr ቁጥር ተቀድቷል: ${DeviceLicenseManager.OWNER_TELEBIRR_NUMBER}") }
              }
            )
          }
        }

        // Card 2: Unique Device ID + Telegram/SMS Share
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = HbFrothWhite),
          border = BorderStroke(1.dp, CardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text(
              text = "የስልክዎ መለያ ቁጥር (Unique Device ID)",
              color = GahwaTextSecondary,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold
            )

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = HbWarmCream,
              border = BorderStroke(1.5.dp, HbCaramel),
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = licenseState.deviceId.ifBlank { "DEV-PENDING" },
                fontFamily = FontFamily.Monospace,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = HbDarkRoast,
                textAlign = TextAlign.Center,
                modifier = Modifier
                  .padding(vertical = 14.dp, horizontal = 12.dp)
                  .testTag("lock_screen_device_id_text")
              )
            }

            Text(
              text = "ክፍያ ከፈጸሙ በኋላ ይህንን መለያ ቁጥር (Device ID) በቴሌግራም ወይም በኤስኤምኤስ ይላኩ።",
              color = GahwaTextMuted,
              fontSize = 12.sp,
              textAlign = TextAlign.Center,
              lineHeight = 17.sp
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              OutlinedButton(
                onClick = {
                  clipboard.setText(AnnotatedString(licenseState.deviceId))
                  scope.launch { snackbarHostState.showSnackbar("Device ID ተቀድቷል: ${licenseState.deviceId}") }
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HbCaramel),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("copy_device_id_btn")
              ) {
                Icon(
                  imageVector = Icons.Default.ContentCopy,
                  contentDescription = "Copy Device ID",
                  tint = HbDarkRoast,
                  modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy ID", color = HbDarkRoast, fontWeight = FontWeight.Bold)
              }

              Button(
                onClick = {
                  val message = "ሰላም! የጋህዋ ካፌ (Gahwa Cafe) ክፍያ ፈጽሜያለሁ።\nDevice ID: ${licenseState.deviceId}"
                  val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                  }
                  context.startActivity(Intent.createChooser(shareIntent, "Send Device ID (Telegram / SMS)"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("share_device_id_btn")
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Send,
                  contentDescription = "Share Device ID",
                  modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Send ID", fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        // Card 3: Cloud Real-Time Auto Unlock Status
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = HbWarmCream),
          border = BorderStroke(1.dp, CardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = if (cloudAuthEmail != null) Icons.Default.CloudDone else Icons.Default.CloudSync,
                contentDescription = "Cloud Activation Sync",
                tint = if (cloudAuthEmail != null) GahwaGreenText else HbDarkRoast,
                modifier = Modifier.size(22.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (cloudAuthEmail != null) {
                  "በቀጥታ መክፈቻ ዝግጁ ነው (Auto-Unlock Active)"
                } else {
                  "የበይነመረብ ፈቃድ ማረጋገጫ (Cloud Auto-Unlock)"
                },
                color = HbDarkRoast,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
              )
            }

            if (cloudAuthEmail != null) {
              Text(
                text = "ክፍያዎ በባለቤቱ ሲፈቀድ ($cloudAuthEmail) ይህ ስክሪን በራሱ ይጠፋል — ምንም ኮድ መተየብ አያስፈልግም።",
                color = GahwaTextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
              )
              OutlinedButton(
                onClick = {
                  viewModel.refreshCloudLicenseNow { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                  }
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HbDarkRoast),
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .testTag("refresh_license_status_btn")
              ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = HbDarkRoast, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Check Activation Status • ሁኔታውን አረጋግጥ", color = HbDarkRoast, fontWeight = FontWeight.Bold)
              }
            } else {
              Text(
                text = "ክፍያዎ ከተረጋገጠ በኋላ በራሱ እንዲከፈት የGoogle Sync ያገናኙ — ምንም ኮድ መተየብ አያስፈልግም።",
                color = GahwaTextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
              )
              Button(
                onClick = {
                  viewModel.connectCloudLicenseWithGoogle(
                    context = context,
                    onSuccess = {
                      scope.launch { snackbarHostState.showSnackbar("Cloud sync connected! Listening for lifetime unlock...") }
                    },
                    onError = { err ->
                      scope.launch { snackbarHostState.showSnackbar(err) }
                    }
                  )
                },
                colors = ButtonDefaults.buttonColors(containerColor = HbDarkRoast, contentColor = HbFrothWhite),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .testTag("connect_cloud_license_btn")
              ) {
                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Connect Cloud Unlock (Google Sign-In)", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PaymentAccountRow(
  label: String,
  account: String,
  testTag: String,
  onCopy: () -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(label, color = GahwaTextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
      Text(
        text = account,
        color = HbDarkRoast,
        fontSize = 17.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.ExtraBold
      )
    }
    OutlinedButton(
      onClick = onCopy,
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, CardBorder),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
      modifier = Modifier
        .heightIn(min = 48.dp)
        .testTag(testTag)
    ) {
      Icon(
        imageVector = Icons.Default.ContentCopy,
        contentDescription = "Copy $label",
        tint = HbCaramel,
        modifier = Modifier.size(16.dp)
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text("Copy", color = HbDarkRoast, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
  }
}
