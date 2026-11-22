package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.CafeRepository
import com.example.model.APPROVAL_STATUS_APPROVED
import com.example.model.APPROVAL_STATUS_PENDING
import com.example.model.MSG_WAITING_FOR_ADMIN_APPROVAL
import com.example.model.Portal
import com.example.ui.CafeViewModel
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthSecurityTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `dual registration requires both phone and email, staff defaults to pending, and approved staff can login with phone or email plus password`() = runBlocking {
    val repo = CafeRepository()

    // Missing phone or missing email must fail registration
    assertTrue(
      repo.registerUser(
        fullName = "Missing Phone",
        email = "nophone@gahwacafe.com",
        role = "Waitstaff / አስተናጋጅ",
        pin = "1234",
        phone = ""
      ).isFailure
    )
    assertTrue(
      repo.registerUser(
        fullName = "Missing Email",
        email = "0911001122",
        role = "Waitstaff / አስተናጋጅ",
        pin = "1234",
        phone = "0911001122"
      ).isFailure
    )

    // Register one Manager -> sole Manager starts 'approved'
    val mgr = repo.registerUser(
      fullName = "Dawit Tadesse",
      email = "dawit.mgr@gahwacafe.com",
      role = "Manager (ስራ አስኪያጅ)",
      pin = "7890",
      phone = "0911112222"
    )
    assertTrue(mgr.isSuccess)
    assertEquals(APPROVAL_STATUS_APPROVED, mgr.getOrNull()?.approvalStatus)

    // Register Waiter with both email + phone -> defaults to 'pending'
    val waiter = repo.registerUser(
      fullName = "Mekdes Alemu",
      email = "mekdes@gahwacafe.com",
      role = "Waitstaff / አስተናጋጅ",
      pin = "5678",
      phone = "0922223333"
    )
    assertTrue(waiter.isSuccess)
    assertEquals(APPROVAL_STATUS_PENDING, waiter.getOrNull()?.approvalStatus)
    assertFalse(waiter.getOrNull()?.isLoggedIn ?: true)

    // Pending staff CANNOT log in yet (either by email or by phone) -> Waiting for Admin Approval
    val pendingEmailLogin = repo.authenticateUser("mekdes@gahwacafe.com", "5678")
    assertTrue(pendingEmailLogin.isFailure)
    assertEquals(MSG_WAITING_FOR_ADMIN_APPROVAL, pendingEmailLogin.exceptionOrNull()?.message)

    val pendingPhoneLogin = repo.authenticateUser("0922223333", "5678")
    assertTrue(pendingPhoneLogin.isFailure)
    assertEquals(MSG_WAITING_FOR_ADMIN_APPROVAL, pendingPhoneLogin.exceptionOrNull()?.message)

    // Unregistered attempts and partial name matching MUST ALL fail
    assertTrue(repo.authenticateUser("unregistered@cafe.com", "5678").isFailure)
    assertTrue(repo.authenticateUser("Unknown Guest", "1111").isFailure)
    assertTrue(repo.authenticateUser("0944556677", "1111").isFailure)
    assertTrue(repo.authenticateUser("Dawit", "7890").isFailure)
    assertEquals(2, repo.registeredAccounts.value.size)

    // Blank PIN and hardcoded PINs 8888 / 2026 must fail
    assertTrue(repo.authenticateUser("dawit.mgr@gahwacafe.com", "").isFailure)
    assertTrue(repo.authenticateUser("dawit.mgr@gahwacafe.com", "8888").isFailure)
    assertTrue(repo.authenticateUser("dawit.mgr@gahwacafe.com", "2026").isFailure)

    // Manager approves Mekdes
    val mekdesAcc = repo.registeredAccounts.value.first { it.email == "mekdes@gahwacafe.com" }
    assertTrue(repo.setUserApprovalStatus(mekdesAcc.id, APPROVAL_STATUS_APPROVED).isSuccess)

    // Approved staff can now sign in with EITHER Email+Password OR Phone+Password
    val approvedEmailLogin = repo.authenticateUser("mekdes@gahwacafe.com", "5678")
    assertTrue(approvedEmailLogin.isSuccess)
    val approvedPhoneLogin = repo.authenticateUser("0922223333", "5678")
    assertTrue(approvedPhoneLogin.isSuccess)

    // Approved waiter with wrong password still fails
    assertTrue(repo.authenticateUser("0922223333", "9999").isFailure)

    // Verify saved session rejects unregistered, invalid, or revoked pending users
    assertNull(repo.verifySavedSession("unregistered@cafe.com"))
    assertNull(repo.verifySavedSession("0911112222"))
    assertEquals("dawit.mgr@gahwacafe.com", repo.verifySavedSession("dawit.mgr@gahwacafe.com")?.email)

    assertTrue(repo.setUserApprovalStatus(mekdesAcc.id, APPROVAL_STATUS_PENDING).isSuccess)
    assertNull(repo.verifySavedSession("mekdes@gahwacafe.com"))
  }

  @Test
  fun `role-scoped portal flags only authorize user's own role after manager approval`() {
    val repo = CafeRepository()
    runBlocking {
      repo.registerUser(
        fullName = "Selam Waiter",
        email = "selam@gahwacafe.com",
        role = "Waitstaff / አስተናጋጅ",
        pin = "4545",
        phone = "0933445566"
      )
      val selam = repo.registeredAccounts.value.first { it.email == "selam@gahwacafe.com" }
      repo.setUserApprovalStatus(selam.id, APPROVAL_STATUS_APPROVED)
    }
    val vm = CafeViewModel(repo)
    var loginSucceeded = false
    vm.loginUser(
      email = "0933445566",
      pin = "4545",
      onSuccess = { loginSucceeded = true },
      onError = {}
    )
    composeTestRule.waitForIdle()
    assertTrue(loginSucceeded)
    assertEquals(Portal.WAITER, vm.currentPortal.value)
    assertFalse("Waiter must not receive manager authentication", vm.isManagerAuthenticated.value)
    assertFalse("Waiter must not receive cashier authentication", vm.isCashierAuthenticated.value)
    assertFalse("Waiter must not receive kitchen authentication", vm.isKitchenAuthenticated.value)
  }

  @Test
  fun `onboarding login UI blocks pending user with Waiting for Admin Approval message`() {
    val repo = CafeRepository()
    runBlocking {
      repo.registerUser(
        fullName = "Pending Waiter",
        email = "pending@gahwacafe.com",
        role = "Waitstaff / አስተናጋጅ",
        pin = "1234",
        phone = "0911223344"
      )
    }
    val viewModel = CafeViewModel(repo)
    var completed = false
    composeTestRule.setContent {
      MyApplicationTheme {
        OnboardingScreen(
          viewModel = viewModel,
          onCompleteOnboarding = { completed = true }
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("onboarding_landing_signin_btn").performClick()
    composeTestRule.waitForIdle()

    // Try logging in with registered phone number and password while status is pending
    composeTestRule.onNodeWithTag("login_email_input").performScrollTo().performTextInput("0911223344")
    composeTestRule.onNodeWithTag("login_password_input").performScrollTo().performTextInput("1234")
    composeTestRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    assertFalse("Pending staff must not complete onboarding", completed)
    composeTestRule.onNodeWithTag("waiting_for_admin_approval_banner")
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithText("Waiting for Admin Approval", substring = true)
      .performScrollTo()
      .assertIsDisplayed()
  }

  @Test
  fun `onboarding register UI requires both phone and email and displays pending approval message for new staff`() {
    val repo = CafeRepository()
    runBlocking {
      repo.registerUser(
        fullName = "First Manager",
        email = "manager@gahwacafe.com",
        role = "Manager (ስራ አስኪያጅ)",
        pin = "5555",
        phone = "0911000011"
      )
    }
    val viewModel = CafeViewModel(repo)
    var completed = false

    composeTestRule.setContent {
      MyApplicationTheme {
        OnboardingScreen(
          viewModel = viewModel,
          onCompleteOnboarding = { completed = true }
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("onboarding_landing_signup_btn").performClick()
    composeTestRule.waitForIdle()

    // Manager role chip is hidden once the single Manager is registered
    composeTestRule.onNodeWithTag("register_role_manager_chip").assertDoesNotExist()

    // Attempt signup without phone -> blocked
    composeTestRule.onNodeWithTag("register_name_input").performScrollTo().performTextInput("Waiter Two")
    composeTestRule.onNodeWithTag("register_email_input").performScrollTo().performTextInput("waiter2@gahwacafe.com")
    composeTestRule.onNodeWithTag("register_password_input").performScrollTo().performTextInput("4321")
    composeTestRule.onNodeWithTag("register_submit_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertFalse("Missing phone must block registration", completed)

    // Provide valid phone + email -> registers as pending and shows Waiting for Admin Approval banner
    composeTestRule.onNodeWithTag("register_phone_input").performScrollTo().performTextInput("0944556677")
    composeTestRule.onNodeWithTag("register_submit_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    assertFalse("New pending staff must not enter portal directly before Manager approval", completed)
    composeTestRule.onNodeWithTag("waiting_for_admin_approval_banner")
      .performScrollTo()
      .assertIsDisplayed()
    assertEquals(
      APPROVAL_STATUS_PENDING,
      repo.registeredAccounts.value.first { it.email == "waiter2@gahwacafe.com" }.approvalStatus
    )
  }
}
