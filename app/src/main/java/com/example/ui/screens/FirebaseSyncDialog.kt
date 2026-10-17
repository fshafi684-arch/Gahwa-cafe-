package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CloudSyncStatus
import com.example.ui.CafeViewModel
import com.example.ui.theme.GahwaBgDark
import com.example.ui.theme.GahwaCardBg
import com.example.ui.theme.GahwaCardInnerBg
import com.example.ui.theme.GahwaDialogBg
import com.example.ui.theme.GahwaGold
import com.example.ui.theme.GahwaGoldLight
import com.example.ui.theme.GahwaGreen
import com.example.ui.theme.GahwaGreenBg
import com.example.ui.theme.GahwaGreenText
import com.example.ui.theme.GahwaTextPrimary
import com.example.ui.theme.GahwaTextSecondary

@Composable
fun FirebaseSyncDialog(
  viewModel: CafeViewModel,
  syncStatus: CloudSyncStatus,
  syncMessage: String,
  connectedProjectId: String?,
  onDismiss: () -> Unit,
  onShowMessage: (String) -> Unit
) {
  val context = LocalContext.current
  var projectId by remember { mutableStateOf(connectedProjectId ?: "") }
  var apiKey by remember { mutableStateOf("") }
  var appId by remember { mutableStateOf("com.aistudio.gahwacafe.rkqmve") }
  var isConnecting by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = GahwaDialogBg,
      border = BorderStroke(1.dp, Color(0x3BFFFFFF)),
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .padding(vertical = 24.dp)
        .testTag("firebase_sync_dialog")
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(24.dp)
      ) {
        // 1. Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (syncStatus == CloudSyncStatus.CONNECTED) GahwaGreenBg else Color(0xFF382315)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = if (syncStatus == CloudSyncStatus.CONNECTED) Icons.Default.CloudDone else Icons.Default.Cloud,
                contentDescription = null,
                tint = if (syncStatus == CloudSyncStatus.CONNECTED) GahwaGreenText else GahwaGold,
                modifier = Modifier.size(24.dp)
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "Cloud Firestore Sync",
                color = GahwaTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Multi-phone real-time data layer",
                color = GahwaTextSecondary,
                fontSize = 12.sp
              )
            }
          }

          // Status Badge
          val (badgeBg, badgeText, badgeTextColor) = when (syncStatus) {
            CloudSyncStatus.CONNECTED -> Triple(GahwaGreenBg, "ONLINE", GahwaGreenText)
            CloudSyncStatus.CONNECTING -> Triple(Color(0xFF382A12), "CONNECTING", Color(0xFFFBBF24))
            CloudSyncStatus.ERROR -> Triple(Color(0xFF4C1D1D), "ERROR", Color(0xFFF87171))
            CloudSyncStatus.LOCAL_ONLY -> Triple(Color(0xFF382315), "LOCAL ONLY", GahwaGoldLight)
          }

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(badgeBg)
              .padding(horizontal = 10.dp, vertical = 4.dp)
          ) {
            Text(
              text = badgeText,
              color = badgeTextColor,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 2. Status details card
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GahwaCardInnerBg)
            .border(BorderStroke(1.dp, Color(0xFF3A2418)), RoundedCornerShape(16.dp))
            .padding(14.dp)
        ) {
          Column {
            Text(
              text = "Status: $syncMessage",
              color = GahwaTextPrimary,
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium
            )
            if (!connectedProjectId.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Firestore Project: $connectedProjectId",
                color = GahwaGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "When connected, all Waiter phones, Kitchen displays, and Manager portals stay synchronized across the internet in real time.",
              color = GahwaTextSecondary,
              fontSize = 11.5.sp,
              lineHeight = 16.sp
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
        HorizontalDivider(color = Color(0xFF38251A), thickness = 1.dp)
        Spacer(modifier = Modifier.height(16.dp))

        // 3. Cloud Configuration Form
        Text(
          text = "Connect to Firebase Project",
          color = GahwaTextPrimary,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Enter your Firebase credentials or place google-services.json in the project root.",
          color = GahwaTextSecondary,
          fontSize = 11.5.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Project ID
        OutlinedTextField(
          value = projectId,
          onValueChange = { projectId = it },
          label = { Text("Firebase Project ID") },
          placeholder = { Text("e.g. gahwa-cafe-pos") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("firebase_project_id_input"),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GahwaGold,
            unfocusedBorderColor = Color(0xFF4A3022),
            focusedTextColor = GahwaTextPrimary,
            unfocusedTextColor = GahwaTextPrimary,
            focusedContainerColor = GahwaCardInnerBg,
            unfocusedContainerColor = GahwaCardInnerBg
          )
        )

        Spacer(modifier = Modifier.height(10.dp))

        // API Key
        OutlinedTextField(
          value = apiKey,
          onValueChange = { apiKey = it },
          label = { Text("Web / Android API Key") },
          placeholder = { Text("e.g. AIzaSy...") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("firebase_api_key_input"),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GahwaGold,
            unfocusedBorderColor = Color(0xFF4A3022),
            focusedTextColor = GahwaTextPrimary,
            unfocusedTextColor = GahwaTextPrimary,
            focusedContainerColor = GahwaCardInnerBg,
            unfocusedContainerColor = GahwaCardInnerBg
          )
        )

        Spacer(modifier = Modifier.height(10.dp))

        // App ID
        OutlinedTextField(
          value = appId,
          onValueChange = { appId = it },
          label = { Text("Application ID") },
          placeholder = { Text("com.aistudio.gahwacafe.rkqmve") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("firebase_app_id_input"),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GahwaGold,
            unfocusedBorderColor = Color(0xFF4A3022),
            focusedTextColor = GahwaTextPrimary,
            unfocusedTextColor = GahwaTextPrimary,
            focusedContainerColor = GahwaCardInnerBg,
            unfocusedContainerColor = GahwaCardInnerBg
          )
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Connect Button
        Button(
          onClick = {
            if (projectId.isBlank() || apiKey.isBlank()) {
              onShowMessage("Please provide both Project ID and API Key")
              return@Button
            }
            isConnecting = true
            viewModel.connectFirebase(
              context = context,
              projectId = projectId,
              apiKey = apiKey,
              appId = appId
            ) { success, message ->
              isConnecting = false
              onShowMessage(message)
            }
          },
          enabled = !isConnecting,
          colors = ButtonDefaults.buttonColors(
            containerColor = GahwaGold,
            contentColor = GahwaBgDark
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("firebase_connect_button")
        ) {
          Icon(
            imageVector = Icons.Default.Sync,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (isConnecting) "Connecting..." else "Connect Cloud Firestore",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Push All to Cloud Button
        OutlinedButton(
          onClick = {
            viewModel.syncAllToCloud()
            onShowMessage("Pushing all active orders and table states to Firestore...")
          },
          colors = ButtonDefaults.outlinedButtonColors(
            contentColor = GahwaGold
          ),
          border = BorderStroke(1.dp, GahwaGold),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("firebase_push_all_button")
        ) {
          Icon(
            imageVector = Icons.Default.CloudDone,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Push Local Orders to Cloud",
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Close Button
        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(
            containerColor = GahwaCardInnerBg,
            contentColor = GahwaTextSecondary
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("Close", fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}
