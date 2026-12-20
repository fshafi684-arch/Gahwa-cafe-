package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.CafeRepository
import com.example.data.RemoteStaffAccount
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
  fun `onboarding login UI uses Google Sign-In and blocks pending user with Waiting for Admin Approval message`() {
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

    composeTestRule.onNodeWithTag("google_sign_in_button")
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("login_goto_register_btn")
      .performScrollTo()
      .assertIsDisplayed()

    // Pending account verification sets Waiting for Admin Approval banner on Login screen
    viewModel.loginUser(
      email = "0911223344",
      pin = "1234",
      onSuccess = { completed = true },
      onError = {}
    )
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
  fun `onboarding register UI captures phone, role, and cafe code or name and blocks Google Sign-Up until valid`() {
    val repo = CafeRepository()
    runBlocking {
      repo.registerUser(
        fullName = "First Manager",
        email = "manager@gahwacafe.com",
        role = "Manager (ስራ አስኪያጅ)",
        pin = "5555",
        phone = "0911000011",
        cafeId = "GHW-CAFE1",
        cafeName = "First Cafe",
        createNewCafe = true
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

    // Scroll vertical form to bring role & section rows into viewport before testing horizontal role chip
    composeTestRule.onNodeWithTag("register_waiter_section_ውስጥ").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("register_waiter_section_ውጪ").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("register_role_manager_chip").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("register_cafe_code_input").performScrollTo().assertIsDisplayed()

    // Attempt Google Sign-Up without phone -> blocked with validation banner
    composeTestRule.onNodeWithTag("google_sign_up_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertFalse("Missing phone must block registration", completed)
    composeTestRule.onNodeWithTag("register_error_banner")
      .performScrollTo()
      .assertIsDisplayed()

    // Provide valid phone without Cafe Join Code -> blocks with error banner
    composeTestRule.onNodeWithTag("register_phone_input").performScrollTo().performTextInput("0944556677")
    composeTestRule.onNodeWithTag("google_sign_up_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertFalse("Missing cafe join code must block staff self-registration", completed)
    composeTestRule.onNodeWithTag("register_error_banner")
      .performScrollTo()
      .assertIsDisplayed()

    // Scroll back up to the role chips row before clicking Manager chip
    composeTestRule.onNodeWithTag("register_phone_input").performScrollTo()
    composeTestRule.onNodeWithTag("register_role_manager_chip").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("register_cafe_name_input").performScrollTo().assertIsDisplayed()

    // Provide Cafe Name + uncheck terms -> still blocks with error banner
    composeTestRule.onNodeWithTag("register_cafe_name_input").performScrollTo().performTextInput("Second Cafe")
    composeTestRule.onNodeWithTag("register_terms_checkbox").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("google_sign_up_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertFalse("Unchecked terms must block registration", completed)
    composeTestRule.onNodeWithTag("register_error_banner")
      .performScrollTo()
      .assertIsDisplayed()
  }

  @Test
  fun `remote staff merge syncs multi-device accounts and preserves unsynced local manager approval`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    val repo = CafeRepository()
    repo.initDatabase(context)

    // Remote staff registered on another device arrives via Firestore sync
    val remoteWaiter = RemoteStaffAccount(
      id = "acc_remote_waiter",
      staffUid = "uid_remote_waiter",
      fullName = "Blen Remote",
      email = "blen.remote@gahwacafe.com",
      phone = "0955667788",
      role = "Waitstaff / አስተናጋጅ",
      isManager = false,
      approvalStatus = APPROVAL_STATUS_PENDING
    )
    repo.mergeRemoteStaffAccounts(listOf(remoteWaiter))

    val imported = repo.registeredAccounts.value.firstOrNull { it.email == "blen.remote@gahwacafe.com" }
    assertTrue("Remote staff account should appear in Manager dashboard list", imported != null)
    assertEquals(APPROVAL_STATUS_PENDING, imported?.approvalStatus)

    // Manager approves locally while signed in via Phone/Email + Password (without Google auth)
    assertTrue(repo.setUserApprovalStatus(imported!!.id, APPROVAL_STATUS_APPROVED).isSuccess)
    assertEquals(
      APPROVAL_STATUS_APPROVED,
      repo.registeredAccounts.value.first { it.email == "blen.remote@gahwacafe.com" }.approvalStatus
    )

    // Even if a stale 'pending' snapshot arrives before cloud sync flushes, local Manager approval is preserved
    repo.mergeRemoteStaffAccounts(listOf(remoteWaiter))
    assertEquals(
      APPROVAL_STATUS_APPROVED,
      repo.registeredAccounts.value.first { it.email == "blen.remote@gahwacafe.com" }.approvalStatus
    )
  }

  @Test
  fun `multi-cafe isolation pre-approves manager-added staff and clears old tenant data on cafe switch while preserving license vault`() {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    val licensePrefs = context.getSharedPreferences("gahwa_license_vault", android.content.Context.MODE_PRIVATE)
    licensePrefs.edit().putString("test_license_marker", "keep_me").commit()

    val repo = CafeRepository()
    repo.initDatabase(context)

    val mgrOne = runBlocking {
      repo.registerUser(
        fullName = "Bole Owner",
        email = "bole.owner@gahwacafe.com",
        role = "Manager (ስራ አስኪያጅ)",
        pin = "4444",
        phone = "0911110001",
        cafeId = "GHW-BOLE1",
        cafeName = "Bole Brew",
        createNewCafe = true
      )
    }
    assertTrue(mgrOne.isSuccess)
    assertEquals("GHW-BOLE1", repo.activeCafeId.value)
    assertEquals("Bole Brew", repo.activeCafeName.value)

    // Registering a second Manager inside the SAME cafe must fail
    val secondMgrSameCafe = runBlocking {
      repo.registerUser(
        fullName = "Duplicate Owner",
        email = "dup@gahwacafe.com",
        role = "Manager (ስራ አስኪያጅ)",
        pin = "5555",
        phone = "0911110002",
        cafeId = "GHW-BOLE1",
        cafeName = "Bole Brew",
        createNewCafe = false
      )
    }
    assertTrue(secondMgrSameCafe.isFailure)

    // Manager pre-adds a Waiter -> immediately approved and tagged with Cafe 1's ID
    val vm = CafeViewModel(repo)
    var addedProfile: com.example.model.UserProfile? = null
    var addError: String? = null
    vm.registerStaffByManager(
      fullName = "Hanna Waiter",
      email = "hanna@gahwacafe.com",
      phone = "0922220001",
      role = "Waitstaff / አስተናጋጅ",
      pin = "7777",
      onSuccess = { addedProfile = it },
      onError = { addError = it }
    )
    val deadline = System.currentTimeMillis() + 5_000L
    while (addedProfile == null && addError == null && System.currentTimeMillis() < deadline) {
      org.robolectric.shadows.ShadowLooper.idleMainLooper()
      Thread.sleep(25)
    }
    assertNull("Manager add staff failed: $addError", addError)
    assertEquals(APPROVAL_STATUS_APPROVED, addedProfile?.approvalStatus)
    assertEquals("GHW-BOLE1", addedProfile?.cafeId)
    assertTrue(repo.registeredAccounts.value.any { it.email == "hanna@gahwacafe.com" && it.isApproved })

    // Switching to a separate Cafe 2 creates a clean isolated workspace without deleting the license vault
    val mgrTwo = runBlocking {
      repo.registerUser(
        fullName = "Piassa Owner",
        email = "piassa.owner@gahwacafe.com",
        role = "Manager (ስራ አስኪያጅ)",
        pin = "6666",
        phone = "0933330001",
        cafeId = "GHW-PIAS2",
        cafeName = "Piassa Coffee",
        createNewCafe = true
      )
    }
    assertTrue(mgrTwo.isSuccess)
    assertEquals("GHW-PIAS2", repo.activeCafeId.value)
    assertEquals("Piassa Coffee", repo.activeCafeName.value)
    assertFalse("Cafe 1 accounts must be isolated out after switching to Cafe 2", repo.registeredAccounts.value.any { it.email == "hanna@gahwacafe.com" })
    assertEquals("keep_me", licensePrefs.getString("test_license_marker", null))
  }

  @Test
  fun `google sign-in resolves email and displayName from providerData, credentialId, or JWT when FirebaseUser email is null`() {
    val header = android.util.Base64.encodeToString(
      """{"alg":"RS256","typ":"JWT"}""".toByteArray(),
      android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP
    )
    val payload = android.util.Base64.encodeToString(
      """{"email":"jwt.manager@gmail.com","name":"Merkato Owner"}""".toByteArray(),
      android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP
    )
    val fakeJwt = "$header.$payload.sig"

    // 1. FirebaseUser.email is null, providerData has email
    assertEquals(
      "provider.user@gmail.com",
      com.example.data.FirebaseSyncService.resolveGoogleAccountEmail(
        firebaseUserEmail = null,
        providerEmails = listOf(null, "  provider.user@gmail.com  "),
        additionalProfileEmail = "other@gmail.com",
        credentialId = "cred@gmail.com",
        idToken = fakeJwt
      )
    )

    // 2. FirebaseUser.email and providerData are null, falls back to credentialId or JWT claim
    assertEquals(
      "cred.user@gmail.com",
      com.example.data.FirebaseSyncService.resolveGoogleAccountEmail(
        firebaseUserEmail = "",
        providerEmails = listOf(null, ""),
        additionalProfileEmail = null,
        credentialId = "cred.user@gmail.com",
        idToken = fakeJwt
      )
    )
    assertEquals(
      "jwt.manager@gmail.com",
      com.example.data.FirebaseSyncService.resolveGoogleAccountEmail(
        firebaseUserEmail = null,
        providerEmails = emptyList(),
        additionalProfileEmail = null,
        credentialId = "non-email-subject-id",
        idToken = fakeJwt
      )
    )
    assertEquals(
      "Merkato Owner",
      com.example.data.FirebaseSyncService.resolveGoogleDisplayName(
        firebaseDisplayName = null,
        providerNames = emptyList(),
        additionalProfileName = null,
        credentialDisplayName = null,
        idToken = fakeJwt
      )
    )
  }
}
