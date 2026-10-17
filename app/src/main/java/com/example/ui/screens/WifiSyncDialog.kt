package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.wifi.WifiSyncRole
import com.example.data.wifi.WifiSyncState
import com.example.ui.CafeViewModel
import com.example.ui.theme.GahwaBgDark
import com.example.ui.theme.GahwaCardBg
import com.example.ui.theme.GahwaCardInnerBg
import com.example.ui.theme.GahwaDialogBg
import com.example.ui.theme.GahwaGold
import com.example.ui.theme.GahwaGoldLight
import com.example.ui.theme.GahwaGreen
import com.example.ui.theme.GahwaGreenBg
import com.example.ui.theme.GahwaGreenBorder
import com.example.ui.theme.GahwaGreenText
import com.example.ui.theme.GahwaTextMuted
import com.example.ui.theme.GahwaTextPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WifiSyncDialog(
  viewModel: CafeViewModel,
  onDismiss: () -> Unit,
  onOpenCloudSync: () -> Unit = {}
) {
  val context = LocalContext.current
  val syncState by viewModel.wifiSyncState.collectAsState()
  var hostIpInput by remember { mutableStateOf(syncState.hostIp.ifBlank { syncState.localIp.substringBeforeLast(".") + ".1" }) }
  var selectedTab by remember {
    mutableIntStateOf(if (syncState.role == WifiSyncRole.HOST) 1 else 0)
  }
  var searchMessage by remember { mutableStateOf<String?>(null) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .clip(RoundedCornerShape(20.dp))
        .border(1.dp, GahwaGold.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
        .testTag("wifi_sync_dialog"),
      color = GahwaDialogBg,
      tonalElevation = 8.dp
    ) {
      Column(
        modifier = Modifier
          .padding(24.dp)
          .verticalScroll(rememberScrollState())
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                  if (syncState.isConnected) GahwaGreenBg else Color(0xFF382315)
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = if (syncState.isConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                contentDescription = "WiFi Sync",
                tint = if (syncState.isConnected) GahwaGreenText else GahwaGold,
                modifier = Modifier.size(24.dp)
              )
            }
            Column {
              Text(
                text = "የዋይፋይ ማመሳሰያ (WiFi Sync)",
                color = GahwaTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
              )
              Text(
                text = "በአካባቢው WiFi/Hotspot ያለ ኢንተርኔት ማመሳሰያ",
                color = GahwaTextMuted,
                fontSize = 12.sp
              )
            }
          }

          // Role Badge
          val (badgeBg, badgeText, badgeColor) = when {
            syncState.role == WifiSyncRole.HOST -> Triple(GahwaGreenBg, "ዋና ሰርቨር (HOST)", GahwaGreenText)
            syncState.role == WifiSyncRole.CLIENT && syncState.isConnected -> Triple(Color(0xFF1E3A8A).copy(alpha = 0.4f), "ተገናኝቷል (CLIENT)", Color(0xFF60A5FA))
            syncState.isSearching -> Triple(Color(0xFF78350F).copy(alpha = 0.4f), "በመፈለግ ላይ...", GahwaGoldLight)
            else -> Triple(Color(0xFF374151), "አልተገናኘም", Color(0xFF9CA3AF))
          }

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(badgeBg)
              .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
              .padding(horizontal = 10.dp, vertical = 4.dp)
          ) {
            Text(
              text = badgeText,
              color = badgeColor,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Device Local WiFi Info Bar
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = GahwaCardBg,
          border = BorderStroke(1.dp, Color(0xFF382315))
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "የዚህ መሳሪያ የዋይፋይ አድራሻ (My IP)",
                color = GahwaTextMuted,
                fontSize = 11.sp
              )
              Text(
                text = "${syncState.localIp}:${syncState.port}",
                color = GahwaGoldLight,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                fontSize = 15.sp
              )
            }

            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "ኔትወርክ (Network)",
                color = GahwaTextMuted,
                fontSize = 11.sp
              )
              Text(
                text = syncState.wifiSsid,
                color = GahwaTextPrimary,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Role Switcher Tabs (Client vs Host)
        TabRow(
          selectedTabIndex = selectedTab,
          containerColor = GahwaCardBg,
          contentColor = GahwaGold,
          indicator = { tabPositions ->
            TabRowDefaults.SecondaryIndicator(
              modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
              color = GahwaGold
            )
          },
          divider = {}
        ) {
          Tab(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            text = {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Smartphone, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("ተቀባይ ሁን (Client)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
              }
            },
            selectedContentColor = GahwaGold,
            unselectedContentColor = GahwaTextMuted
          )
          Tab(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            text = {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Dns, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("ዋና ሰርቨር (Host)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
              }
            },
            selectedContentColor = GahwaGold,
            unselectedContentColor = GahwaTextMuted
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Tab 0: Client Mode (Connect to Host on WiFi)
        if (selectedTab == 0) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = "የአስተናጋጆች ስልክ ወይም የወጥ ቤት ስክሪን ከዋናው ካፌ ሰርቨር ጋር ለማገናኘት፡",
              color = GahwaTextMuted,
              fontSize = 12.sp
            )

            // Auto-Discovery Button
            Button(
              onClick = {
                searchMessage = "በአካባቢው WiFi ላይ ሰርቨር በመፈለግ ላይ..."
                viewModel.autoDiscoverWifiHost(
                  context = context,
                  onFound = { foundIp ->
                    searchMessage = "ዋና ሰርቨር ተገኝቷል፡ $foundIp"
                    hostIpInput = foundIp
                  },
                  onNotFound = {
                    searchMessage = "በራስ-ሰር አልተገኘም። እባክዎ IP በእጅ ያስገቡ።"
                  }
                )
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("wifi_auto_discover_button"),
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E3A8A)),
              shape = RoundedCornerShape(10.dp)
            ) {
              if (syncState.isSearching) {
                CircularProgressIndicator(
                  color = Color.White,
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("በመፈለግ ላይ...", color = Color.White, fontWeight = FontWeight.Bold)
              } else {
                Icon(Icons.Default.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("በWiFi ላይ ሰርቨር በራስ-ሰር ፈልግ (Auto-Find)", color = Color.White, fontWeight = FontWeight.Bold)
              }
            }

            if (searchMessage != null) {
              Text(
                text = searchMessage!!,
                color = if (syncState.isConnected) GahwaGreenText else GahwaGoldLight,
                fontSize = 12.sp
              )
            }

            // Manual IP Input
            OutlinedTextField(
              value = hostIpInput,
              onValueChange = { hostIpInput = it },
              label = { Text("የዋናው ሰርቨር IP (Host IP)") },
              placeholder = { Text("ምሳሌ፡ 192.168.1.5") },
              leadingIcon = {
                Icon(Icons.Default.Podcasts, contentDescription = null, tint = GahwaGold)
              },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("wifi_host_ip_input"),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GahwaGold,
                unfocusedBorderColor = Color(0xFF382315),
                focusedTextColor = GahwaTextPrimary,
                unfocusedTextColor = GahwaTextPrimary,
                cursorColor = GahwaGold
              ),
              shape = RoundedCornerShape(10.dp)
            )

            // Connect Client Button
            Button(
              onClick = {
                if (hostIpInput.isNotBlank()) {
                  viewModel.startWifiClient(context, hostIpInput)
                }
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("wifi_connect_client_button"),
              colors = ButtonDefaults.buttonColors(containerColor = GahwaGold),
              shape = RoundedCornerShape(10.dp)
            ) {
              Icon(Icons.Default.Wifi, contentDescription = null, tint = GahwaBgDark, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("ከዚህ IP ጋር አገናኝ (Connect)", color = GahwaBgDark, fontWeight = FontWeight.Bold)
            }
          }
        } else {
          // Tab 1: Host Mode (Be the Server)
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = "ይህን መሳሪያ እንደ ዋና የካፌ ሰርቨር (Host) በማድረግ ትዕዛዞችን በWiFi ይቀበሉ፡",
              color = GahwaTextMuted,
              fontSize = 12.sp
            )

            Surface(
              shape = RoundedCornerShape(10.dp),
              color = GahwaCardInnerBg,
              border = BorderStroke(1.dp, Color(0xFF382315))
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = "• አስተናጋጆች (Zehara, Jamila, Yacin) ከዚህ መሳሪያ ጋር ይገናኛሉ።",
                  color = GahwaTextPrimary,
                  fontSize = 12.sp
                )
                Text(
                  text = "• የወጥ ቤት (Kitchen) ማሳያ ትዕዛዞችን ወዲያውኑ ይቀበላል።",
                  color = GahwaTextPrimary,
                  fontSize = 12.sp
                )
                Text(
                  text = "• ሁሉም መሳሪያዎች በአንድ WiFi ወይም Hotspot መሆን አለባቸው።",
                  color = GahwaGoldLight,
                  fontSize = 12.sp
                )
              }
            }

            if (syncState.role == WifiSyncRole.HOST) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(GahwaGreenBg)
                  .border(1.dp, GahwaGreenBorder, RoundedCornerShape(10.dp))
                  .padding(14.dp)
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Icon(Icons.Default.CheckCircle, contentDescription = null, tint = GahwaGreenText)
                  Column {
                    Text("ዋና ሰርቨር በርቷል (Server Active)", color = GahwaGreenText, fontWeight = FontWeight.Bold)
                    Text("ሌሎች ስልኮች ወደ http://${syncState.localIp}:${syncState.port} ይገናኙ", color = GahwaTextPrimary, fontSize = 12.sp)
                  }
                }
              }
            } else {
              Button(
                onClick = {
                  viewModel.startWifiHost(context)
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("wifi_start_host_button"),
                colors = ButtonDefaults.buttonColors(containerColor = GahwaGreen),
                shape = RoundedCornerShape(10.dp)
              ) {
                Icon(Icons.Default.Dns, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("ዋና ሰርቨር ጀምር (Start WiFi Host)", color = Color.White, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = Color(0xFF382315))
        Spacer(modifier = Modifier.height(14.dp))

        // Status Message & Diagnostics
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
          ) {
            Icon(
              imageVector = Icons.Default.Info,
              contentDescription = null,
              tint = if (syncState.isConnected) GahwaGreenText else GahwaGoldLight,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = syncState.syncMessage,
              color = GahwaTextPrimary,
              fontSize = 12.sp
            )
          }

          if (syncState.lastSyncTimestamp != null) {
            val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(syncState.lastSyncTimestamp!!))
            Text(
              text = "የመጨረሻ: $timeStr",
              color = GahwaTextMuted,
              fontSize = 11.sp
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Action Buttons Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedButton(
            onClick = {
              viewModel.syncWifiNow(context)
            },
            modifier = Modifier
              .weight(1f)
              .testTag("wifi_sync_now_button"),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = GahwaGold),
            border = BorderStroke(1.dp, GahwaGold),
            shape = RoundedCornerShape(10.dp)
          ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("አሁን አመሳስል", fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }

          if (syncState.role != WifiSyncRole.STANDALONE) {
            OutlinedButton(
              onClick = {
                viewModel.stopWifiSync()
              },
              modifier = Modifier
                .weight(1f)
                .testTag("wifi_disconnect_button"),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
              border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
              shape = RoundedCornerShape(10.dp)
            ) {
              Icon(Icons.Default.WifiOff, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("ግንኙነት አቋርጥ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Cloud sync switch link
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedButton(
            onClick = {
              onDismiss()
              onOpenCloudSync()
            },
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = GahwaTextMuted),
            border = BorderStroke(1.dp, Color(0xFF382315))
          ) {
            Icon(Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(14.dp), tint = GahwaTextMuted)
            Spacer(modifier = Modifier.width(6.dp))
            Text("የኢንተርኔት ክላውድ ማመሳሰያ (Cloud)", fontSize = 11.sp, color = GahwaTextMuted)
          }

          Button(
            onClick = onDismiss,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF26180E))
          ) {
            Text("ዝጋ (Close)", color = GahwaTextPrimary, fontSize = 12.sp)
          }
        }
      }
    }
  }
}
