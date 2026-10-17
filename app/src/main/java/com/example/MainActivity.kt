package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.Portal
import com.example.ui.CafeViewModel
import com.example.ui.screens.ChefStationScreen
import com.example.ui.screens.CashierPortalScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ManagerPortalScreen
import com.example.ui.screens.RevenueDashboardScreen
import com.example.ui.screens.WaiterPortalScreen
import com.example.ui.theme.GahwaUploadedBg
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        Scaffold(
          containerColor = GahwaUploadedBg,
          modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
          GahwaCafeApp(modifier = Modifier.padding(innerPadding))
        }
      }
    }
  }
}

@Composable
fun GahwaCafeApp(
  viewModel: CafeViewModel = viewModel(),
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  LaunchedEffect(Unit) {
    viewModel.initDatabase(context)
    viewModel.initializeFirebase(context)
    viewModel.initWifiSync(context)
  }

  val currentPortal by viewModel.currentPortal.collectAsState()

  BackHandler(enabled = currentPortal != Portal.HOME) {
    viewModel.navigateTo(Portal.HOME)
  }

  Crossfade(targetState = currentPortal, label = "portal_crossfade") { portal ->
    when (portal) {
      Portal.HOME -> {
        HomeScreen(
          onSelectPortal = { viewModel.navigateTo(it) },
          viewModel = viewModel,
          modifier = modifier
        )
      }
      Portal.MANAGER -> {
        ManagerPortalScreen(
          viewModel = viewModel,
          onNavigateBack = { viewModel.navigateTo(Portal.HOME) },
          modifier = modifier
        )
      }
      Portal.WAITER -> {
        WaiterPortalScreen(
          viewModel = viewModel,
          onNavigateBack = { viewModel.navigateTo(Portal.HOME) },
          modifier = modifier
        )
      }
      Portal.CHEF -> {
        ChefStationScreen(
          viewModel = viewModel,
          onNavigateBack = { viewModel.navigateTo(Portal.HOME) },
          modifier = modifier
        )
      }
      Portal.CASHIER -> {
        CashierPortalScreen(
          viewModel = viewModel,
          onBackToHome = { viewModel.navigateTo(Portal.HOME) }
        )
      }
      Portal.REVENUE_DASHBOARD -> {
        RevenueDashboardScreen(
          viewModel = viewModel,
          onNavigateBack = { viewModel.navigateTo(Portal.HOME) },
          modifier = modifier
        )
      }
    }
  }
}
