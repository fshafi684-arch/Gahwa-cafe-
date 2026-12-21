package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.Portal
import com.example.ui.CafeViewModel
import com.example.ui.screens.ChefStationScreen
import com.example.ui.screens.CashierPortalScreen
import com.example.ui.screens.ManagerPortalScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PaymentLockScreen
import com.example.ui.screens.RevenueDashboardScreen
import com.example.ui.screens.WaiterPortalScreen
import com.example.ui.theme.GahwaUploadedBg
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ProvideSafeTextToolbar

import com.example.model.ManagerTab
import com.example.util.CafeNotificationHelper
import com.example.util.CafeNotificationScheduler

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    CafeNotificationHelper.ensureChannels(this)
    CafeNotificationScheduler.schedulePeriodicChecks(this)
    val initialManagerTab = intent?.getStringExtra(CafeNotificationHelper.EXTRA_TARGET_MANAGER_TAB)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        ProvideSafeTextToolbar {
          Scaffold(
            containerColor = GahwaUploadedBg,
            modifier = Modifier.fillMaxSize()
          ) { innerPadding ->
            GahwaCafeApp(
              initialManagerTab = initialManagerTab,
              modifier = Modifier.padding(innerPadding)
            )
          }
        }
      }
    }
  }
}

@Composable
fun GahwaCafeApp(
  viewModel: CafeViewModel = viewModel(),
  initialManagerTab: String? = null,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  LaunchedEffect(Unit) {
    viewModel.initializeAsync(context)
    CafeNotificationHelper.ensureChannels(context)
    CafeNotificationScheduler.schedulePeriodicChecks(context)
    if (!initialManagerTab.isNullOrBlank()) {
      ManagerTab.entries.firstOrNull { it.name == initialManagerTab }?.let { tab ->
        viewModel.setManagerTab(tab)
      }
    }
  }

  val currentPortal by viewModel.currentPortal.collectAsState()
  val licenseState by viewModel.deviceLicenseState.collectAsState()
  val cloudAuthEmail by viewModel.cloudAuthEmail.collectAsState()

  val focusManager = LocalFocusManager.current
  val textToolbar = LocalTextToolbar.current
  val keyboardController = LocalSoftwareKeyboardController.current
  var hasInitializedFocusReset by remember { mutableStateOf(false) }
  LaunchedEffect(currentPortal, licenseState.isLocked) {
    if (!hasInitializedFocusReset) {
      hasInitializedFocusReset = true
      return@LaunchedEffect
    }
    textToolbar.hide()
    focusManager.clearFocus(force = true)
    keyboardController?.hide()
  }

  // Tamper-proof 14-day paywall lock: blocks all cafe screens once Day 15 starts or clock rollback tampering is detected
  if (licenseState.isLocked) {
    PaymentLockScreen(
      licenseState = licenseState,
      cloudAuthEmail = cloudAuthEmail,
      viewModel = viewModel,
      modifier = modifier
    )
    return
  }

  BackHandler(enabled = currentPortal != Portal.ONBOARDING) {
    if (currentPortal == Portal.REVENUE_DASHBOARD) {
      viewModel.navigateTo(Portal.MANAGER)
    } else {
      viewModel.logoutUser()
    }
  }

  // Spec: Screen Transition - New screen slides from right translateX(100%)->0,
  // Old screen fades/scales back opacity:1->0.5, Duration 350ms
  AnimatedContent(
    targetState = currentPortal,
    transitionSpec = {
      val easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
      (slideInHorizontally(
        initialOffsetX = { it },
        animationSpec = tween(durationMillis = 350, easing = easing)
      ) + fadeIn(animationSpec = tween(durationMillis = 350))).togetherWith(
        slideOutHorizontally(
          targetOffsetX = { -it / 3 },
          animationSpec = tween(durationMillis = 350, easing = easing)
        ) + fadeOut(animationSpec = tween(durationMillis = 350))
      )
    },
    label = "portal_screen_transition"
  ) { portal ->
    when (portal) {
      Portal.ONBOARDING -> {
        OnboardingScreen(
          viewModel = viewModel,
          onCompleteOnboarding = {
            val user = viewModel.currentUser.value
            if (!user.isLoggedIn) {
              viewModel.navigateTo(Portal.ONBOARDING)
              return@OnboardingScreen
            }
            val role = user.role.lowercase()
            when {
              role.contains("manager") || role.contains("ስራ አስኪያጅ") -> viewModel.navigateTo(Portal.MANAGER)
              role.contains("cashier") || role.contains("ካሼር") -> viewModel.navigateTo(Portal.CASHIER)
              role.contains("chef") || role.contains("ሼፍ") || role.contains("kitchen") -> viewModel.navigateTo(Portal.CHEF)
              else -> {
                viewModel.autoClockInWaiterForUser(user)
                viewModel.navigateTo(Portal.WAITER)
              }
            }
          },
          modifier = modifier
        )
      }
      Portal.HOME -> {
        LaunchedEffect(portal) {
          val user = viewModel.currentUser.value
          if (!user.isLoggedIn) {
            viewModel.navigateTo(Portal.ONBOARDING)
          } else {
            val role = user.role.lowercase()
            when {
              role.contains("manager") || role.contains("ስራ አስኪያጅ") -> viewModel.navigateTo(Portal.MANAGER)
              role.contains("cashier") || role.contains("ካሼር") -> viewModel.navigateTo(Portal.CASHIER)
              role.contains("chef") || role.contains("ሼፍ") || role.contains("kitchen") -> viewModel.navigateTo(Portal.CHEF)
              else -> {
                viewModel.autoClockInWaiterForUser(user)
                viewModel.navigateTo(Portal.WAITER)
              }
            }
          }
        }
      }
      Portal.MANAGER -> {
        ManagerPortalScreen(
          viewModel = viewModel,
          onNavigateBack = { viewModel.logoutUser() },
          modifier = modifier
        )
      }
      Portal.WAITER -> {
        WaiterPortalScreen(
          viewModel = viewModel,
          onNavigateBack = { viewModel.logoutUser() },
          modifier = modifier
        )
      }
      Portal.CHEF -> {
        ChefStationScreen(
          viewModel = viewModel,
          onNavigateBack = { viewModel.logoutUser() },
          modifier = modifier
        )
      }
      Portal.CASHIER -> {
        CashierPortalScreen(
          viewModel = viewModel,
          onBackToHome = { viewModel.logoutUser() },
          modifier = modifier
        )
      }
      Portal.REVENUE_DASHBOARD -> {
        RevenueDashboardScreen(
          viewModel = viewModel,
          onNavigateBack = { viewModel.navigateTo(Portal.MANAGER) },
          modifier = modifier
        )
      }
    }
  }
}
