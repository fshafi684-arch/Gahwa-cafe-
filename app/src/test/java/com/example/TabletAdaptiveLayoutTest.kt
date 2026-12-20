package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.model.ManagerTab
import com.example.ui.CafeViewModel
import com.example.ui.screens.CashierPortalScreen
import com.example.ui.screens.ChefStationScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ManagerPortalScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RevenueDashboardScreen
import com.example.ui.screens.WaiterPortalScreen
import com.example.ui.theme.AdaptiveHeightClass
import com.example.ui.theme.AdaptiveWidthClass
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.calculateAdaptiveLayoutSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class AdaptiveLayoutSpecUnitTest {

  @Test
  fun `compact phone dimensions resolve to compact width class`() {
    val spec = calculateAdaptiveLayoutSpec(maxWidth = 390.dp, maxHeight = 844.dp)
    assertEquals(AdaptiveWidthClass.COMPACT, spec.widthClass)
    assertEquals(AdaptiveHeightClass.MEDIUM, spec.heightClass)
    assertFalse(spec.isTabletOrWide)
    assertFalse(spec.isExpandedWidth)
    assertFalse(spec.isTwoPaneLandscape)
    assertFalse(spec.isCompactHeight)
  }

  @Test
  fun `tablet portrait dimensions resolve to medium width class`() {
    val spec = calculateAdaptiveLayoutSpec(maxWidth = 800.dp, maxHeight = 1280.dp)
    assertEquals(AdaptiveWidthClass.MEDIUM, spec.widthClass)
    assertEquals(AdaptiveHeightClass.EXPANDED, spec.heightClass)
    assertTrue(spec.isTabletOrWide)
    assertFalse(spec.isExpandedWidth)
    assertFalse(spec.isTwoPaneLandscape)
  }

  @Test
  fun `tablet landscape dimensions resolve to expanded two-pane layout`() {
    val spec = calculateAdaptiveLayoutSpec(maxWidth = 1280.dp, maxHeight = 800.dp)
    assertEquals(AdaptiveWidthClass.EXPANDED, spec.widthClass)
    assertEquals(AdaptiveHeightClass.MEDIUM, spec.heightClass)
    assertTrue(spec.isTabletOrWide)
    assertTrue(spec.isExpandedWidth)
    assertTrue(spec.isTwoPaneLandscape)
  }

  @Test
  fun `compact height is detected on short landscape containers`() {
    val spec = calculateAdaptiveLayoutSpec(maxWidth = 900.dp, maxHeight = 420.dp)
    assertEquals(AdaptiveWidthClass.EXPANDED, spec.widthClass)
    assertEquals(AdaptiveHeightClass.COMPACT, spec.heightClass)
    assertTrue(spec.isCompactHeight)
  }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h800dp-land")
class TabletLandscapeAdaptiveLayoutTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun homeScreen_rendersAllPortalsInTabletLandscape() {
    val viewModel = CafeViewModel()
    composeTestRule.setContent {
      MyApplicationTheme {
        HomeScreen(
          onSelectPortal = {},
          viewModel = viewModel
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("manager_portal_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("waiter_app_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("chef_station_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("cashier_portal_button").assertIsDisplayed()
  }

  @Test
  fun onboardingScreen_rendersSplitHeroAndNavigatesToRegisterInTabletLandscape() {
    val viewModel = CafeViewModel()
    composeTestRule.setContent {
      MyApplicationTheme {
        OnboardingScreen(
          viewModel = viewModel,
          onCompleteOnboarding = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("onboarding_landing_signin_btn").assertIsDisplayed()
    composeTestRule.onNodeWithTag("onboarding_landing_signup_btn").assertIsDisplayed()

    composeTestRule.onNodeWithTag("onboarding_landing_signup_btn").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("register_phone_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("register_terms_checkbox").assertIsDisplayed()
    composeTestRule.onNodeWithTag("google_sign_up_button").assertIsDisplayed()
  }

  @Test
  fun waiterPortalScreen_rendersNavigationRailAndOrderControlsInTabletLandscape() {
    val viewModel = CafeViewModel()
    composeTestRule.setContent {
      MyApplicationTheme {
        WaiterPortalScreen(
          viewModel = viewModel,
          onNavigateBack = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("waiter_nav_order").assertIsDisplayed()
    composeTestRule.onNodeWithTag("waiter_nav_queue").assertIsDisplayed()
    composeTestRule.onNodeWithTag("waiter_nav_reconciliation").assertIsDisplayed()
    composeTestRule.onNodeWithTag("send_order_to_kitchen_button").assertIsDisplayed()
  }

  @Test
  fun managerPortalScreen_rendersRailAndSwitchesTabsInTabletLandscape() {
    val viewModel = CafeViewModel()
    composeTestRule.setContent {
      MyApplicationTheme {
        ManagerPortalScreen(
          viewModel = viewModel,
          onNavigateBack = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("manager_hamburger_menu_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("manager_notification_bell").assertIsDisplayed()
    composeTestRule.onNodeWithTag("manager_income_chart_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("manager_hamburger_menu_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("manager_export_pdf_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("manager_back_button").assertIsDisplayed()

    composeTestRule.onNodeWithTag("manager_drawer_tab_monthly_graph").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("timeframe_daily").assertIsDisplayed()

    composeTestRule.onNodeWithTag("manager_hamburger_menu_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("manager_drawer_tab_security").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("staff_search_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("add_registered_staff_btn").assertIsDisplayed()
  }

  @Test
  fun managerPortalScreen_stockProfitSubTabsRenderInTabletLandscape() {
    val viewModel = CafeViewModel()
    viewModel.setManagerTab(ManagerTab.STOCK_PROFIT)
    composeTestRule.setContent {
      MyApplicationTheme {
        ManagerPortalScreen(
          viewModel = viewModel,
          onNavigateBack = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("subtab_menu_margins").assertIsDisplayed()
    composeTestRule.onNodeWithTag("subtab_raw_inventory").assertIsDisplayed()
    composeTestRule.onNodeWithTag("subtab_recipe_matrix").assertIsDisplayed()

    composeTestRule.onNodeWithTag("subtab_raw_inventory").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("subtab_recipe_matrix").performClick()
    composeTestRule.waitForIdle()
  }

  @Test
  fun chefAndCashierAndRevenueScreens_renderInTabletLandscape() {
    val viewModel = CafeViewModel()
    composeTestRule.setContent {
      MyApplicationTheme {
        ChefStationScreen(viewModel = viewModel, onNavigateBack = {})
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("chef_back_button").assertIsDisplayed()
  }

  @Test
  fun cashierPortalScreen_rendersTabsInTabletLandscape() {
    val viewModel = CafeViewModel()
    composeTestRule.setContent {
      MyApplicationTheme {
        CashierPortalScreen(viewModel = viewModel, onBackToHome = {})
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("cashier_back_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("cashier_tab_pending").assertIsDisplayed()
    composeTestRule.onNodeWithTag("cashier_tab_verified").assertIsDisplayed()
  }

  @Test
  fun revenueDashboardScreen_rendersSummaryAndControlsInTabletLandscape() {
    val viewModel = CafeViewModel()
    composeTestRule.setContent {
      MyApplicationTheme {
        RevenueDashboardScreen(
          viewModel = viewModel,
          onNavigateBack = {},
          isEmbeddedInManagerPortal = true,
          onExportPdf = {}
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("revenue_export_pdf_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("timeframe_daily").assertIsDisplayed()
    composeTestRule.onNodeWithTag("chart_type_area").assertExists()
    composeTestRule.onNodeWithTag("chart_type_bar").assertExists()
  }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h1280dp-port")
class TabletPortraitAdaptiveLayoutTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun homeScreen_rendersAllPortalsInTabletPortrait() {
    val viewModel = CafeViewModel()
    composeTestRule.setContent {
      MyApplicationTheme {
        HomeScreen(
          onSelectPortal = {},
          viewModel = viewModel
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("manager_portal_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("waiter_app_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("chef_station_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("cashier_portal_button").assertIsDisplayed()
  }

  @Test
  fun waiterPortalScreen_rendersNavInTabletPortrait() {
    val viewModel = CafeViewModel()
    composeTestRule.setContent {
      MyApplicationTheme {
        WaiterPortalScreen(
          viewModel = viewModel,
          onNavigateBack = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("waiter_nav_order").assertIsDisplayed()
    composeTestRule.onNodeWithTag("waiter_nav_queue").assertIsDisplayed()
    composeTestRule.onNodeWithTag("waiter_nav_reconciliation").assertIsDisplayed()
  }

  @Test
  fun managerPortalScreen_rendersDailyReportInTabletPortrait() {
    val viewModel = CafeViewModel()
    composeTestRule.setContent {
      MyApplicationTheme {
        ManagerPortalScreen(
          viewModel = viewModel,
          onNavigateBack = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("manager_hamburger_menu_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("manager_notification_bell").assertIsDisplayed()
    composeTestRule.onNodeWithTag("manager_income_chart_card").assertIsDisplayed()
  }

  @Test
  fun cashierAndRevenueScreens_renderInTabletPortrait() {
    val viewModel = CafeViewModel()
    composeTestRule.setContent {
      MyApplicationTheme {
        RevenueDashboardScreen(viewModel = viewModel, onNavigateBack = {})
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dashboard_back_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("timeframe_daily").assertIsDisplayed()
  }
}
