package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RoomService
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.model.Portal
import com.example.ui.CafeViewModel
import com.example.ui.theme.GahwaBgDark
import com.example.ui.theme.GahwaCardBg
import com.example.ui.theme.GahwaSolidCardBorder
import com.example.ui.theme.GahwaTextMuted
import com.example.ui.theme.GahwaTextPrimary
import com.example.ui.theme.GahwaTextSecondary
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream

@Composable
fun HomeScreen(
  onSelectPortal: (Portal) -> Unit,
  viewModel: CafeViewModel? = null,
  modifier: Modifier = Modifier
) {
  val scrollState = rememberScrollState()

  Box(
    modifier = modifier.fillMaxSize()
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(horizontal = 22.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Spacer(modifier = Modifier.height(4.dp))

      // Top Header Section
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
      ) {
        // App Logo Icon
        Box(
          modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .background(HbCaramel)
            .border(2.dp, HbWarmCream, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Coffee,
            contentDescription = "Gahwa Cafe",
            tint = HbFrothWhite,
            modifier = Modifier.size(42.dp)
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Welcome Pill on bright background
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(HbWarmCream)
            .border(1.dp, Color(0xFFDEC3A6), CircleShape)
            .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
          Text(
            text = "እንኳን ደህና መጡ! • ጋህዋ ካፌ",
            color = HbDarkRoast,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Main Title in high contrast dark roast
        Text(
          text = "ጋህዋ ካፌ",
          color = HbDarkRoast,
          fontSize = 40.sp,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = 1.sp,
          textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Subtitle in rich warm caramel
        Text(
          text = "ቀንዎን በቡና ይጀምሩ • Gahwa Cafe Premium",
          color = HbCaramel,
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          textAlign = TextAlign.Center
        )

        // WiFi Sync Quick Pill
        if (viewModel != null) {
          val wifiSyncState by viewModel.wifiSyncState.collectAsState()
          var showWifiDialog by remember { mutableStateOf(false) }

          Spacer(modifier = Modifier.height(14.dp))

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(16.dp))
              .background(if (wifiSyncState.isConnected) Color(0xFFDCFCE7) else HbWarmCream)
              .border(
                1.dp,
                if (wifiSyncState.isConnected) Color(0xFF16A34A) else Color(0xFFDEC3A6),
                RoundedCornerShape(16.dp)
              )
              .clickable { showWifiDialog = true }
              .padding(horizontal = 16.dp, vertical = 8.dp)
              .testTag("home_wifi_sync_pill"),
            contentAlignment = Alignment.Center
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = if (wifiSyncState.isConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                contentDescription = "WiFi Sync",
                tint = if (wifiSyncState.isConnected) Color(0xFF16A34A) else HbCaramel,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = when {
                  wifiSyncState.isConnected -> if (wifiSyncState.role == com.example.data.wifi.WifiSyncRole.HOST) "WiFi ማመሳሰያ፡ ዋና ሰርቨር (${wifiSyncState.localIp})" else "WiFi ማመሳሰያ፡ ተገናኝቷል (${wifiSyncState.hostIp})"
                  wifiSyncState.isSearching -> "WiFi ማመሳሰያ፡ በመፈለግ ላይ..."
                  else -> "WiFi ማመሳሰያ፡ ለማገናኘት ይጫኑ"
                },
                color = if (wifiSyncState.isConnected) Color(0xFF15803D) else HbDarkRoast,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
          }

          if (showWifiDialog) {
            WifiSyncDialog(
              viewModel = viewModel,
              onDismiss = { showWifiDialog = false }
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Portal Selection Cards - The 3 explicit colors: #AF6332, #F9E5CA, #5E2A12
      Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        // Manager Portal: Warm Caramel Card (#AF6332)
        PortalCard(
          title = "የስራ አስኪያጅ ክፍል",
          subtitle = "የዕለት ገቢ፣ የምግብ ዝርዝር እና የአስተናጋጆች የስራ ሪፖርት",
          icon = Icons.AutoMirrored.Filled.TrendingUp,
          containerColor = HbCaramel,
          titleColor = HbFrothWhite,
          subtitleColor = HbWarmCream,
          iconBgColor = HbWarmCream,
          iconColor = HbDarkRoast,
          borderColor = Color(0xFF8F471B),
          testTag = "manager_portal_button",
          onClick = { onSelectPortal(Portal.MANAGER) }
        )

        // Waiter App: Warm Almond Cream Card (#F9E5CA)
        PortalCard(
          title = "የአስተናጋጅ መተግበሪያ",
          subtitle = "አስተናጋጅ ይምረጡ እና የጠረጴዛ ትዕዛዝ ይቀበሉ",
          icon = Icons.Default.RoomService,
          containerColor = HbWarmCream,
          titleColor = HbDarkRoast,
          subtitleColor = Color(0xFF6E3E1F),
          iconBgColor = HbCaramel,
          iconColor = HbFrothWhite,
          borderColor = Color(0xFFDEC3A6),
          testTag = "waiter_app_button",
          onClick = { onSelectPortal(Portal.WAITER) }
        )

        // Chef Station: Deep Rich Roast Card (#5E2A12)
        PortalCard(
          title = "የማብሰያ / ሼፍ ክፍል",
          subtitle = "የቀጥታ ትዕዛዞች ወረፋ፣ ዝግጅት እና የተስተናገዱ ምግቦች",
          icon = Icons.Default.Restaurant,
          containerColor = HbDarkRoast,
          titleColor = HbFrothWhite,
          subtitleColor = HbWarmCream,
          iconBgColor = HbCaramel,
          iconColor = HbFrothWhite,
          borderColor = Color(0xFF431D0C),
          testTag = "chef_station_button",
          onClick = { onSelectPortal(Portal.CHEF) }
        )

        // Cashier Portal: Gahwa Coffee Palette Card
        PortalCard(
          title = "የካሼር ክፍል",
          subtitle = "የጥሬ ገንዘብ እና የባንክ ዝውውር ማረጋገጫ • ወደ ባንክ ማስተላለፊያ",
          icon = Icons.Default.Payments,
          containerColor = HbCaramel,
          titleColor = HbFrothWhite,
          subtitleColor = HbWarmCream,
          iconBgColor = HbWarmCream,
          iconColor = HbDarkRoast,
          borderColor = Color(0xFF8F471B),
          testTag = "cashier_portal_button",
          onClick = { onSelectPortal(Portal.CASHIER) }
        )
      }

      Spacer(modifier = Modifier.weight(1f, fill = false))

      // Footer
      Box(
        modifier = Modifier
          .clip(CircleShape)
          .background(HbWarmCream)
          .border(1.dp, Color(0xFFDEC3A6), CircleShape)
          .padding(horizontal = 20.dp, vertical = 8.dp)
      ) {
        Text(
          text = "ልዩ ፕሪሚየም ቡና • ጋህዋ ካፌ (Gahwa Cafe) • አዲስ አበባ",
          color = HbDarkRoast,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Medium,
          textAlign = TextAlign.Center
        )
      }
    }
  }
}

@Composable
private fun PortalCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  containerColor: Color,
  titleColor: Color,
  subtitleColor: Color,
  iconBgColor: Color,
  iconColor: Color,
  borderColor: Color,
  testTag: String,
  onClick: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag(testTag),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp, vertical = 18.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      // Solid icon container
      Box(
        modifier = Modifier
          .size(54.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(iconBgColor),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = iconColor,
          modifier = Modifier.size(28.dp)
        )
      }

      Spacer(modifier = Modifier.width(16.dp))

      // Center Title & Subtitle
      Column(
        modifier = Modifier.weight(1f)
      ) {
        Text(
          text = title,
          color = titleColor,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = subtitle,
          color = subtitleColor,
          fontSize = 12.5.sp,
          lineHeight = 17.sp
        )
      }

      Spacer(modifier = Modifier.width(10.dp))

      // Arrow indicator
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(iconBgColor),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
          contentDescription = "Navigate to $title",
          tint = iconColor,
          modifier = Modifier.size(13.dp)
        )
      }
    }
  }
}

