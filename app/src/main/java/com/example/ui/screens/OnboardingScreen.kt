package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.isValidStaffInviteCode
import com.example.model.normalizeStaffInviteCode
import com.example.ui.CafeViewModel
import com.example.ui.theme.AdaptiveContainer
import com.example.ui.theme.GahwaCanvasBg
import com.example.ui.theme.GahwaSolidCardBorder
import com.example.ui.theme.GahwaTextMuted
import com.example.ui.theme.GahwaTextPrimary
import com.example.ui.theme.GahwaTextSecondary
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import com.example.ui.theme.ProvideSafeTextToolbar

// ==============================================================================
// Gahwa Cafe Ethiopian Warm Coffee Palette
// Matched to the signature Gahwa palette (#5E2A12, #AF6332, #F9E5CA, #FFF8EF)
// ==============================================================================
private val GahwaEspressoDeep = Color(0xFF230F06) // Deep roasted coffee base
private val GahwaRoastPrimary = HbDarkRoast      // #5E2A12 - Deep espresso brown
private val GahwaCaramelAccent = HbCaramel       // #AF6332 - Roasted terracotta caramel
private val GahwaCreamSurface = HbWarmCream      // #F9E5CA - Warm almond cream
private val GahwaFrothWhite = HbFrothWhite       // #FFF8EF - Pure milk froth canvas
private val GahwaCardBorder = GahwaSolidCardBorder // #DEC3A6 - Golden almond border
private val GahwaWarmInputBg = Color(0xFFFAF2E8) // Soft creamy froth input container
private val GahwaWarmMuted = GahwaTextMuted      // #7A4A2B - Rich coffee brown secondary text
private val GahwaPlaceholder = Color(0xFFA67B5B) // Warm coffee bean placeholder

// Backward-compatible token mappings for internal references
private val ObRoyalBlue = GahwaCaramelAccent
private val ObNavyDark = GahwaRoastPrimary
private val ObNavyHeader = GahwaRoastPrimary
private val ObPeriwinkleLight = GahwaCreamSurface
private val ObInputBg = GahwaWarmInputBg
private val ObInputBorder = GahwaCardBorder
private val ObTextMuted = GahwaWarmMuted

enum class OnboardingSubPage {
  WELCOME,
  REGISTER,
  LOGIN
}

@Composable
fun OnboardingScreen(
  viewModel: CafeViewModel,
  onCompleteOnboarding: () -> Unit,
  modifier: Modifier = Modifier
) {
  var subPage by remember { mutableStateOf(OnboardingSubPage.WELCOME) }
  val focusManager = LocalFocusManager.current
  val textToolbar = LocalTextToolbar.current
  val keyboardController = LocalSoftwareKeyboardController.current

  var hasInitializedSubPage by remember { mutableStateOf(false) }
  LaunchedEffect(subPage) {
    if (!hasInitializedSubPage) {
      hasInitializedSubPage = true
      return@LaunchedEffect
    }
    textToolbar.hide()
    focusManager.clearFocus(force = true)
    keyboardController?.hide()
  }

  BackHandler(enabled = subPage != OnboardingSubPage.WELCOME) {
    subPage = OnboardingSubPage.WELCOME
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(GahwaEspressoDeep)
  ) {
    AnimatedContent(
      targetState = subPage,
      transitionSpec = {
        if (targetState == OnboardingSubPage.WELCOME) {
          (slideInHorizontally { -it } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
        } else {
          (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut())
        }
      },
      label = "onboarding_subpage_animation"
    ) { currentSubPage ->
      when (currentSubPage) {
        OnboardingSubPage.WELCOME -> {
          OnboardingWelcomeView(
            viewModel = viewModel,
            onNavigateToLogin = { subPage = OnboardingSubPage.LOGIN },
            onNavigateToRegister = { subPage = OnboardingSubPage.REGISTER }
          )
        }
        OnboardingSubPage.REGISTER -> {
          OnboardingRegisterView(
            viewModel = viewModel,
            onBack = { subPage = OnboardingSubPage.WELCOME },
            onNavigateToLogin = { subPage = OnboardingSubPage.LOGIN },
            onComplete = onCompleteOnboarding
          )
        }
        OnboardingSubPage.LOGIN -> {
          OnboardingLoginView(
            viewModel = viewModel,
            onBack = { subPage = OnboardingSubPage.WELCOME },
            onNavigateToRegister = { subPage = OnboardingSubPage.REGISTER },
            onComplete = onCompleteOnboarding
          )
        }
      }
    }
  }
}

// ==============================================================================
// Screen 1: Welcome & Landing Flow (Left Screen in Screenshot)
// ==============================================================================
@Composable
private fun OnboardingWelcomeView(
  viewModel: CafeViewModel,
  onNavigateToLogin: () -> Unit,
  onNavigateToRegister: () -> Unit
) {
  val context = LocalContext.current
  val licenseState by viewModel.deviceLicenseState.collectAsState()
  var errorMessage by remember { mutableStateOf<String?>(null) }

  AdaptiveContainer(modifier = Modifier.fillMaxSize()) { spec ->
    Box(modifier = Modifier.fillMaxSize()) {
      // Fullscreen Fluid Art Background
      FluidArtCanvas(
        modifier = Modifier.fillMaxSize(),
        isFullPage = true
      )

      // Subtle Top Bar: Trial / License Status Pill
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 16.dp)
          .align(Alignment.TopCenter),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Surface(
          shape = CircleShape,
          color = Color(0xFF38170B).copy(alpha = 0.72f),
          border = BorderStroke(1.dp, Color(0x55F9E5CA))
        ) {
          Text(
            text = if (licenseState.isLifetimeActivated) {
              "Lifetime Licensed"
            } else {
              "14-Day Trial: ${licenseState.daysRemaining}d left"
            },
            color = GahwaCreamSurface,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
          )
        }
      }

      if (spec.isTwoPaneLandscape) {
        // Tablet Landscape: Hero copy on the left, elevated action card on the right
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp, vertical = 32.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(40.dp)
        ) {
          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center
          ) {
            Text(
              text = "GAHWA CAFE",
              color = Color.White,
              fontSize = 44.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Enter personal details to your\nemployee account",
              color = Color.White.copy(alpha = 0.90f),
              fontSize = 18.sp,
              fontWeight = FontWeight.Medium,
              lineHeight = 26.sp
            )
            Spacer(modifier = Modifier.height(20.dp))
            Surface(
              shape = CircleShape,
              color = Color(0xFF38170B).copy(alpha = 0.72f),
              border = BorderStroke(1.dp, Color(0x55F9E5CA))
            ) {
              Text(
                text = "ጋህዋ ካፌ • የሰራተኞች እና የስራ አስኪያጅ ፖርታል",
                color = GahwaCreamSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
              )
            }
          }

          Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = GahwaFrothWhite),
            border = BorderStroke(1.dp, GahwaCardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(0.46f)
          ) {
            Column(
              modifier = Modifier.padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
              Text(
                text = "እንኳን ደህና መጡ • Welcome",
                color = GahwaRoastPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
              )
              Text(
                text = "Sign in with Google to open your portal, or register your phone & role.",
                color = GahwaWarmMuted,
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center
              )
              errorMessage?.let { error ->
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = Color(0xFFFEE2E2),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Text(
                    text = error,
                    color = Color(0xFFDC2626),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(10.dp),
                    textAlign = TextAlign.Center
                  )
                }
              }
              Card(
                shape = RoundedCornerShape(36.dp),
                colors = CardDefaults.cardColors(containerColor = GahwaRoastPrimary),
                border = BorderStroke(1.5.dp, GahwaCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(64.dp)
                  .testTag("onboarding_landing_nav_bar")
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxHeight()
                      .clip(RoundedCornerShape(30.dp))
                      .clickable(onClick = onNavigateToLogin)
                      .testTag("onboarding_landing_signin_btn"),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = "Sign in",
                      color = GahwaFrothWhite,
                      fontSize = 15.sp,
                      fontWeight = FontWeight.SemiBold
                    )
                  }
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxHeight()
                      .clip(RoundedCornerShape(30.dp))
                      .background(GahwaCreamSurface)
                      .clickable(onClick = onNavigateToRegister)
                      .testTag("onboarding_landing_signup_btn"),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = "Sign up",
                      color = GahwaRoastPrimary,
                      fontSize = 15.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              }
            }
          }
        }
      } else {
        // Center Message & Headlines (Phone & Tablet Portrait)
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center
        ) {
          Spacer(modifier = Modifier.weight(1f))

          Text(
            text = "GAHWA CAFE",
            color = Color.White,
            fontSize = if (spec.isTabletOrWide) 42.sp else 34.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            letterSpacing = (-0.5).sp
          )

          Spacer(modifier = Modifier.height(12.dp))

          Text(
            text = "Enter personal details to your\nemployee account",
            color = Color.White.copy(alpha = 0.88f),
            fontSize = if (spec.isTabletOrWide) 17.sp else 15.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
          )

          Spacer(modifier = Modifier.height(18.dp))

          Surface(
            shape = CircleShape,
            color = Color(0xFF38170B).copy(alpha = 0.65f),
            border = BorderStroke(1.dp, Color(0x55F9E5CA))
          ) {
            Text(
              text = "ጋህዋ ካፌ • የሰራተኞች እና የስራ አስኪያጅ ፖርታል",
              color = GahwaCreamSurface,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
          }

          Spacer(modifier = Modifier.weight(1f))

          errorMessage?.let { error ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = Color(0xFFFEE2E2),
              modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(bottom = 12.dp)
            ) {
              Text(
                text = error,
                color = Color(0xFFDC2626),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(10.dp),
                textAlign = TextAlign.Center
              )
            }
          }

          Card(
            shape = RoundedCornerShape(36.dp),
            colors = CardDefaults.cardColors(containerColor = GahwaRoastPrimary),
            border = BorderStroke(1.5.dp, GahwaCardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
            modifier = Modifier
              .widthIn(max = 460.dp)
              .fillMaxWidth()
              .height(64.dp)
              .testTag("onboarding_landing_nav_bar")
          ) {
            Row(
              modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight()
                  .clip(RoundedCornerShape(30.dp))
                  .clickable(onClick = onNavigateToLogin)
                  .testTag("onboarding_landing_signin_btn"),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "Sign in",
                  color = GahwaFrothWhite,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.SemiBold
                )
              }

              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight()
                  .clip(RoundedCornerShape(30.dp))
                  .background(GahwaCreamSurface)
                  .clickable(onClick = onNavigateToRegister)
                  .testTag("onboarding_landing_signup_btn"),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "Sign up",
                  color = GahwaRoastPrimary,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(28.dp))
        }
      }
    }
  }
}

// ==============================================================================
// Screen 2: Pre-Register Your Profile / Get Started (Middle Screen)
// ==============================================================================
@Composable
private fun OnboardingRegisterView(
  viewModel: CafeViewModel,
  onBack: () -> Unit,
  onNavigateToLogin: () -> Unit,
  onComplete: () -> Unit
) {
  val context = LocalContext.current
  var phone by remember { mutableStateOf("") }
  var selectedRole by remember { mutableStateOf("Waiter (አስተናጋጅ)") }
  var selectedWaiterSection by remember { mutableStateOf("ውስጥ") }
  var cafeNameInput by remember { mutableStateOf("") }
  var cafeCodeInput by remember { mutableStateOf("") }
  var agreeTerms by remember { mutableStateOf(true) }
  var showError by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf("") }
  var pendingApprovalMessage by remember { mutableStateOf<String?>(null) }
  var isRegistering by remember { mutableStateOf(false) }

  val isManagerSelected = selectedRole.contains("Manager", ignoreCase = true)
  val roles = listOf("Waiter (አስተናጋጅ)", "Cashier (ካሼር)", "Chef (ሼፍ)", "Manager (ስራ አስኪያጅ)")
  val scrollState = rememberScrollState()

  AdaptiveContainer(modifier = Modifier.fillMaxSize()) { spec ->
    val formContent: @Composable () -> Unit = {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 520.dp)
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
          Text(
            text = "Get Started",
            color = ObNavyHeader,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.align(Alignment.CenterHorizontally)
          )

          Spacer(modifier = Modifier.height(4.dp))

          Text(
            text = "Register with Google • በጉግል ይመዝገቡ",
            color = ObTextMuted,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.CenterHorizontally)
          )

          Spacer(modifier = Modifier.height(16.dp))

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = ObInputBg,
            border = BorderStroke(1.dp, ObInputBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = "Managers create a private cafe workspace & Join Code. Staff join using their Manager's Cafe Code — or if your Manager already added your Google email, tap 'Sign in' below for instant access.",
              color = GahwaWarmMuted,
              fontSize = 12.sp,
              lineHeight = 17.sp,
              modifier = Modifier.padding(12.dp)
            )
          }

          Spacer(modifier = Modifier.height(16.dp))

          // 1. Phone Number Input (Required)
          Text(
            text = "Phone Number • ስልክ ቁጥር",
            color = ObTextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(4.dp))
          OutlinedTextField(
            value = phone,
            onValueChange = {
              phone = it
              showError = false
              pendingApprovalMessage = null
            },
            placeholder = { Text("0911223344", color = GahwaPlaceholder, fontSize = 13.5.sp) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = ObInputBg,
              unfocusedContainerColor = ObInputBg,
              focusedBorderColor = ObRoyalBlue,
              unfocusedBorderColor = ObInputBorder
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("register_phone_input")
          )

          Spacer(modifier = Modifier.height(14.dp))

          // 2. Staff Role Selection Chips (all 4 roles available so each independent cafe can onboard)
          Text(
            text = "Staff Position (የስራ ዘርፍ)",
            color = ObTextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(6.dp))
          val visibleRoles = roles
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            visibleRoles.forEach { role ->
              val isManagerOption = role.contains("Manager", ignoreCase = true)
              val isSelected = selectedRole == role
              FilterChip(
                selected = isSelected,
                onClick = {
                  selectedRole = role
                  showError = false
                },
                label = {
                  Text(
                    text = role,
                    fontSize = 11.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = ObRoyalBlue,
                  selectedLabelColor = GahwaFrothWhite,
                  containerColor = ObInputBg,
                  labelColor = ObNavyHeader
                ),
                border = BorderStroke(
                  1.dp,
                  if (isSelected) ObRoyalBlue else ObInputBorder
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag(
                  if (isManagerOption) "register_role_manager_chip"
                  else "register_role_chip_${role.substringBefore(" ").lowercase()}"
                )
              )
            }
          }

          if (selectedRole.contains("Waiter", ignoreCase = true)) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Service Area (የሚያገለግሉበት ክፍል)",
              color = ObTextMuted,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("ውስጥ" to "ውስጥ (Main Room)", "ውጪ" to "ውጪ (Open Space)").forEach { (secValue, secLabel) ->
                val isSelected = selectedWaiterSection == secValue
                FilterChip(
                  selected = isSelected,
                  onClick = { selectedWaiterSection = secValue },
                  label = {
                    Text(
                      text = secLabel,
                      fontSize = 11.5.sp,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                  },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ObRoyalBlue,
                    selectedLabelColor = GahwaFrothWhite,
                    containerColor = ObInputBg,
                    labelColor = ObNavyHeader
                  ),
                  border = BorderStroke(1.dp, if (isSelected) ObRoyalBlue else ObInputBorder),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("register_waiter_section_$secValue")
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          if (isManagerSelected) {
            Text(
              text = "Cafe / Business Name • የካፌዎ ስም",
              color = ObTextMuted,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
              value = cafeNameInput,
              onValueChange = {
                cafeNameInput = it
                showError = false
                pendingApprovalMessage = null
              },
              placeholder = { Text("e.g. Gahwa Bole Cafe", color = GahwaPlaceholder, fontSize = 13.5.sp) },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ObInputBg,
                unfocusedContainerColor = ObInputBg,
                focusedBorderColor = ObRoyalBlue,
                unfocusedBorderColor = ObInputBorder
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("register_cafe_name_input")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Creates an isolated cloud workspace for your cafe. Generate unique single-use invite codes for each staff member inside Manager Staff Management.",
              color = GahwaWarmMuted,
              fontSize = 11.5.sp,
              lineHeight = 16.sp
            )
          } else {
            Text(
              text = "Personal Invite Code • የግል መጋበዣ ኮድ",
              color = ObTextMuted,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
              value = cafeCodeInput,
              onValueChange = {
                cafeCodeInput = it.uppercase()
                showError = false
                pendingApprovalMessage = null
              },
              placeholder = { Text("e.g. GHW-8K2M-9P4Q", color = GahwaPlaceholder, fontSize = 13.5.sp) },
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ObInputBg,
                unfocusedContainerColor = ObInputBg,
                focusedBorderColor = ObRoyalBlue,
                unfocusedBorderColor = ObInputBorder
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("register_cafe_code_input")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Enter the unique 1-time code generated for you by your Manager (cannot be shared with others). If your Manager added your Google email directly, tap Sign in instead.",
              color = GahwaWarmMuted,
              fontSize = 11.5.sp,
              lineHeight = 16.sp
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
          ) {
            Checkbox(
              checked = agreeTerms,
              onCheckedChange = { agreeTerms = it },
              colors = CheckboxDefaults.colors(
                checkedColor = ObRoyalBlue,
                uncheckedColor = GahwaCardBorder
              ),
              modifier = Modifier.testTag("register_terms_checkbox")
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "I agree to the processing of ",
              color = GahwaWarmMuted,
              fontSize = 12.sp
            )
            Text(
              text = "Personal data",
              color = ObRoyalBlue,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              textDecoration = TextDecoration.Underline
            )
          }

          if (showError) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = Color(0xFFFEE2E2),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("register_error_banner")
            ) {
              Text(
                text = errorMessage,
                color = Color(0xFFDC2626),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(10.dp)
              )
            }
          }

          pendingApprovalMessage?.let { pendingMsg ->
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = Color(0xFFFFFBEB),
              border = BorderStroke(1.dp, Color(0xFFF59E0B)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("waiting_for_admin_approval_banner")
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Text(
                  text = pendingMsg,
                  color = Color(0xFF92400E),
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "Your account status is set to pending. Once the Manager approves your account in the dashboard, tap Sign in with Google.",
                  color = Color(0xFF78350F),
                  fontSize = 11.5.sp
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Single Registration Method: Google Sign-Up
          GoogleSignInOriginalButton(
            text = "Sign up with Google",
            isLoading = isRegistering,
            onClick = {
              val cleanPhone = phone.trim()
              if (!viewModel.isLikelyPhoneNumber(cleanPhone)) {
                errorMessage = "እባክዎ መጀመሪያ ትክክለኛ ስልክ ቁጥር ያስገቡ (Enter a valid phone number before Google Sign-Up)"
                showError = true
                return@GoogleSignInOriginalButton
              }
              val cleanCafeName = cafeNameInput.trim()
              val normCafeCode = normalizeStaffInviteCode(cafeCodeInput)
              if (isManagerSelected && cleanCafeName.isBlank()) {
                errorMessage = "እባክዎ የካፌዎን ስም ያስገቡ (Enter your Cafe / Business Name)"
                showError = true
                return@GoogleSignInOriginalButton
              }
              if (!isManagerSelected && !isValidStaffInviteCode(normCafeCode)) {
                errorMessage = "እባክዎ ከስራ አስኪያጅ የተሰጠዎትን የግል ኮድ (GHW-XXXX-XXXX) ያስገቡ (Enter your unique 1-time invite code like GHW-8K2M-9P4Q)"
                showError = true
                return@GoogleSignInOriginalButton
              }
              if (!agreeTerms) {
                errorMessage = "እባክዎ ደንብና ሁኔታዎችን ይቀበሉ (Please agree to terms)"
                showError = true
                return@GoogleSignInOriginalButton
              }
              val backupPin = "G${(100000..999999).random()}"
              isRegistering = true
              showError = false
              pendingApprovalMessage = null
              viewModel.registerWithGoogle(
                context = context,
                phone = cleanPhone,
                role = selectedRole,
                pin = backupPin,
                waiterSection = selectedWaiterSection,
                cafeName = cleanCafeName,
                cafeCode = normCafeCode,
                onSuccess = {
                  isRegistering = false
                  onComplete()
                },
                onPendingApproval = { msg ->
                  isRegistering = false
                  pendingApprovalMessage = msg
                },
                onError = { err ->
                  isRegistering = false
                  errorMessage = formatFriendlyAuthError(err)
                  showError = true
                }
              )
            }
          )

          Spacer(modifier = Modifier.height(18.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Already have an account? ",
              color = GahwaWarmMuted,
              fontSize = 13.sp
            )
            Text(
              text = "Sign in",
              color = ObRoyalBlue,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier
                .clickable(onClick = onNavigateToLogin)
                .testTag("register_goto_login_btn")
            )
          }

          Spacer(modifier = Modifier.height(16.dp))
        }
      }
    }

    if (spec.isTabletOrWide) {
      Row(modifier = Modifier.fillMaxSize()) {
        Box(
          modifier = Modifier
            .fillMaxHeight()
            .weight(0.40f)
        ) {
          FluidArtCanvas(
            modifier = Modifier.fillMaxSize(),
            isFullPage = true
          )
          Row(
            modifier = Modifier
              .padding(start = 24.dp, top = 24.dp)
              .clip(CircleShape)
              .background(GahwaEspressoDeep.copy(alpha = 0.55f))
              .border(1.dp, Color(0x40DEC3A6), CircleShape)
              .clickable(onClick = onBack)
              .padding(horizontal = 14.dp, vertical = 8.dp)
              .testTag("register_back_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = GahwaFrothWhite,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = "Back",
              color = GahwaFrothWhite,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
          Column(
            modifier = Modifier
              .align(Alignment.Center)
              .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.Start
          ) {
            Text(
              text = "GAHWA CAFE",
              color = Color.White,
              fontSize = 32.sp,
              fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "ጋህዋ ካፌ • የሰራተኞች ምዝገባ",
              color = GahwaCreamSurface,
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        }
        Card(
          shape = RoundedCornerShape(topStart = 34.dp, bottomStart = 34.dp),
          colors = CardDefaults.cardColors(containerColor = GahwaFrothWhite),
          border = BorderStroke(1.dp, GahwaCardBorder),
          elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
          modifier = Modifier
            .fillMaxHeight()
            .weight(0.60f)
        ) {
          formContent()
        }
      }
    } else {
      Column(modifier = Modifier.fillMaxSize()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(0.30f)
        ) {
          FluidArtCanvas(
            modifier = Modifier.fillMaxSize(),
            isFullPage = false
          )
          Row(
            modifier = Modifier
              .padding(start = 20.dp, top = 24.dp)
              .clip(CircleShape)
              .background(GahwaEspressoDeep.copy(alpha = 0.55f))
              .border(1.dp, Color(0x40DEC3A6), CircleShape)
              .clickable(onClick = onBack)
              .padding(horizontal = 14.dp, vertical = 8.dp)
              .testTag("register_back_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = GahwaFrothWhite,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = "Back",
              color = GahwaFrothWhite,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        }
        Card(
          shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
          colors = CardDefaults.cardColors(containerColor = GahwaFrothWhite),
          border = BorderStroke(1.dp, GahwaCardBorder),
          elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .weight(0.70f)
        ) {
          formContent()
        }
      }
    }
  }
}

// ==============================================================================
// Screen 3: Secure Portal Access / Welcome Back (Right Screen)
// ==============================================================================
@Composable
private fun OnboardingLoginView(
  viewModel: CafeViewModel,
  onBack: () -> Unit,
  onNavigateToRegister: () -> Unit,
  onComplete: () -> Unit
) {
  val context = LocalContext.current
  val authErrorState by viewModel.authError.collectAsState()
  var showError by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf("") }
  var isLoggingIn by remember { mutableStateOf(false) }
  val scrollState = rememberScrollState()

  val displayError = when {
    showError && errorMessage.isNotBlank() -> formatFriendlyAuthError(errorMessage)
    !authErrorState.isNullOrBlank() -> formatFriendlyAuthError(authErrorState!!)
    else -> ""
  }

  AdaptiveContainer(modifier = Modifier.fillMaxSize()) { spec ->
    Box(modifier = Modifier.fillMaxSize()) {
      val loginFormContent: @Composable () -> Unit = {
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.TopCenter
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .widthIn(max = 520.dp)
              .verticalScroll(scrollState)
              .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text(
              text = "GAHWA CAFE",
              color = ObNavyHeader,
              fontSize = 26.sp,
              fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
              text = "Secure Portal Access • ደህንነቱ የተጠበቀ መግቢያ",
              color = ObTextMuted,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(22.dp))

            Surface(
              shape = RoundedCornerShape(16.dp),
              color = ObInputBg,
              border = BorderStroke(1.dp, ObInputBorder),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Text(
                  text = "One-Tap Google Access • ቀጥታ የጉግል መግቢያ",
                  color = ObNavyHeader,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "Sign in with your Google account to open your cafe's portal immediately — whether your Manager pre-added your email or approved your Join Code request. All data syncs privately to your cafe only.",
                  color = GahwaWarmMuted,
                  fontSize = 12.5.sp,
                  lineHeight = 18.sp
                )
              }
            }

            if (displayError.isNotBlank()) {
              Spacer(modifier = Modifier.height(14.dp))
              val isPendingWait = displayError.contains("Waiting for Admin Approval", ignoreCase = true)
              if (isPendingWait) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = Color(0xFFFFFBEB),
                  border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("waiting_for_admin_approval_banner")
                ) {
                  Text(
                    text = displayError,
                    color = Color(0xFF92400E),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(12.dp)
                  )
                }
              } else {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = Color(0xFFFEE2E2),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_error_banner")
                ) {
                  Text(
                    text = displayError,
                    color = Color(0xFFDC2626),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(10.dp)
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Single Sign-In Method: Google Sign-In
            GoogleSignInOriginalButton(
              text = "Sign in with Google",
              isLoading = isLoggingIn,
              onClick = {
                isLoggingIn = true
                showError = false
                viewModel.clearAuthError()
                viewModel.signInWithGoogle(
                  context = context,
                  onSuccess = {
                    isLoggingIn = false
                    onComplete()
                  },
                  onError = { err ->
                    isLoggingIn = false
                    errorMessage = formatFriendlyAuthError(err)
                    showError = true
                  }
                )
              }
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Don't have an account? ",
                color = GahwaWarmMuted,
                fontSize = 13.sp
              )
              Text(
                text = "Sign up",
                color = ObRoyalBlue,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                  .clickable(onClick = onNavigateToRegister)
                  .testTag("login_goto_register_btn")
              )
            }

            Spacer(modifier = Modifier.height(16.dp))
          }
        }
      }

      if (spec.isTabletOrWide) {
        Row(modifier = Modifier.fillMaxSize()) {
          Box(
            modifier = Modifier
              .fillMaxHeight()
              .weight(0.40f)
          ) {
            FluidArtCanvas(
              modifier = Modifier.fillMaxSize(),
              isFullPage = true
            )
            Row(
              modifier = Modifier
                .padding(start = 24.dp, top = 24.dp)
                .clip(CircleShape)
                .background(GahwaEspressoDeep.copy(alpha = 0.55f))
                .border(1.dp, Color(0x40DEC3A6), CircleShape)
                .clickable(onClick = onBack)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("login_back_button"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = GahwaFrothWhite,
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = "Back",
                color = GahwaFrothWhite,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
            Column(
              modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 28.dp),
              horizontalAlignment = Alignment.Start
            ) {
              Text(
                text = "GAHWA CAFE",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "ደህንነቱ የተጠበቀ መግቢያ",
                color = GahwaCreamSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
          }
          Card(
            shape = RoundedCornerShape(topStart = 34.dp, bottomStart = 34.dp),
            colors = CardDefaults.cardColors(containerColor = GahwaFrothWhite),
            border = BorderStroke(1.dp, GahwaCardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
            modifier = Modifier
              .fillMaxHeight()
              .weight(0.60f)
          ) {
            loginFormContent()
          }
        }
      } else {
        Column(modifier = Modifier.fillMaxSize()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(0.30f)
          ) {
            FluidArtCanvas(
              modifier = Modifier.fillMaxSize(),
              isFullPage = false
            )
            Row(
              modifier = Modifier
                .padding(start = 20.dp, top = 24.dp)
                .clip(CircleShape)
                .background(GahwaEspressoDeep.copy(alpha = 0.55f))
                .border(1.dp, Color(0x40DEC3A6), CircleShape)
                .clickable(onClick = onBack)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("login_back_button"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = GahwaFrothWhite,
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = "Back",
                color = GahwaFrothWhite,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
          }
          Card(
            shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
            colors = CardDefaults.cardColors(containerColor = GahwaFrothWhite),
            border = BorderStroke(1.dp, GahwaCardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .weight(0.70f)
          ) {
            loginFormContent()
          }
        }
      }
    }
  }
}


// ==============================================================================
// Google Original Logo Sign-In / Sign-Up Button
// ==============================================================================
@Composable
private fun GoogleSignInOriginalButton(
  text: String,
  isLoading: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(52.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(Color.White)
      .border(1.dp, Color(0xFFDADCE0), RoundedCornerShape(14.dp))
      .clickable(enabled = !isLoading, onClick = onClick)
      .testTag(if (text.contains("up", ignoreCase = true)) "google_sign_up_button" else "google_sign_in_button"),
    contentAlignment = Alignment.Center
  ) {
    if (isLoading) {
      CircularProgressIndicator(
        modifier = Modifier.size(24.dp),
        color = Color(0xFF4285F4),
        strokeWidth = 2.5.dp
      )
    } else {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        Image(
          painter = painterResource(id = R.drawable.ic_google_logo),
          contentDescription = "Google",
          modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = text,
          color = Color(0xFF3C4043),
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold
        )
      }
    }
  }
}

// ==============================================================================
// Custom Canvas: Fluid Coffee Wave Art & 3D Glowing Floating Coffee Orbs
// Matches the signature Gahwa Ethiopian dark roast, caramel, and milk froth aesthetic
// ==============================================================================
@Composable
private fun FluidArtCanvas(
  modifier: Modifier = Modifier,
  isFullPage: Boolean = false
) {
  Canvas(modifier = modifier) {
    val width = size.width
    val height = size.height

    // 1. Deep Ethiopian espresso gradient base
    drawRect(
      brush = Brush.verticalGradient(
        colors = listOf(
          Color(0xFF230F06), // Deepest dark roast espresso
          Color(0xFF38170B), // Rich coffee brew
          Color(0xFF5E2A12), // HbDarkRoast
          Color(0xFF8C461F)  // Warm roasted bean terracotta
        ),
        startY = 0f,
        endY = height
      )
    )

    // 2. Translucent milk froth wave (Upper Right to Center)
    val lightWave = Path().apply {
      moveTo(width * 0.35f, 0f)
      cubicTo(
        width * 0.45f, height * 0.22f,
        width * 0.95f, height * 0.12f,
        width, height * 0.38f
      )
      lineTo(width, 0f)
      close()
    }
    drawPath(
      path = lightWave,
      brush = Brush.linearGradient(
        colors = listOf(Color(0x35F9E5CA), Color(0x18DEC3A6)),
        start = Offset(width * 0.5f, 0f),
        end = Offset(width, height * 0.4f)
      )
    )

    // 3. Fluid mid-layer undulating roasted caramel wave ribbon
    val midWave = Path().apply {
      moveTo(0f, height * 0.25f)
      cubicTo(
        width * 0.35f, height * 0.15f,
        width * 0.30f, height * 0.55f,
        width * 0.70f, height * 0.45f
      )
      cubicTo(
        width * 0.95f, height * 0.40f,
        width * 0.85f, height * 0.75f,
        width, height * 0.85f
      )
      lineTo(width, height)
      lineTo(0f, height)
      close()
    }
    drawPath(
      path = midWave,
      brush = Brush.verticalGradient(
        colors = listOf(Color(0x38AF6332), Color(0x6538170B)),
        startY = height * 0.2f,
        endY = height
      )
    )

    // 4. Floating 3D Shaded Coffee Orbs

    // Sphere A: Top-Left Dark Espresso Bean Sphere
    val sphereACenter = Offset(width * 0.16f, height * 0.12f)
    val sphereARadius = width * 0.12f
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0xFF5E2A12), Color(0xFF230F06)),
        center = sphereACenter - Offset(sphereARadius * 0.25f, sphereARadius * 0.25f),
        radius = sphereARadius * 1.1f
      ),
      radius = sphereARadius,
      center = sphereACenter
    )

    // Sphere B: Large Glowing Golden Amber Caramel Sphere (Signature glowing orb on the right)
    val sphereBCenter = Offset(width * 0.80f, height * 0.24f)
    val sphereBRadius = width * 0.15f
    // Soft outer warm glow
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0x55AF6332), Color.Transparent),
        center = sphereBCenter,
        radius = sphereBRadius * 1.35f
      ),
      radius = sphereBRadius * 1.35f,
      center = sphereBCenter
    )
    // 3D Sphere body with creamy froth highlight
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          Color(0xFFFFF8EF), // Milk froth highlight
          Color(0xFFF9E5CA), // Almond cream
          Color(0xFFD89B66), // Golden caramel
          Color(0xFFAF6332)  // Roasted terracotta caramel
        ),
        center = sphereBCenter - Offset(sphereBRadius * 0.32f, sphereBRadius * 0.32f),
        radius = sphereBRadius * 1.15f
      ),
      radius = sphereBRadius,
      center = sphereBCenter
    )

    if (isFullPage) {
      // Sphere C: Mid-Left Soft Frosted Crema Orb
      val sphereCCenter = Offset(width * 0.18f, height * 0.60f)
      val sphereCRadius = width * 0.07f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            Color(0xFFFFF8EF),
            Color(0xFFF9E5CA),
            Color(0xFFDEBA8E)
          ),
          center = sphereCCenter - Offset(sphereCRadius * 0.3f, sphereCRadius * 0.3f),
          radius = sphereCRadius * 1.2f
        ),
        radius = sphereCRadius,
        center = sphereCCenter
      )

      // Sphere D: Bottom-Left Large Roasted Caramel & Espresso Orb
      val sphereDCenter = Offset(width * 0.34f, height * 0.72f)
      val sphereDRadius = width * 0.16f
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            Color(0xFFAF6332),
            Color(0xFF5E2A12),
            Color(0xFF230F06)
          ),
          center = sphereDCenter - Offset(sphereDRadius * 0.3f, sphereDRadius * 0.3f),
          radius = sphereDRadius * 1.15f
        ),
        radius = sphereDRadius,
        center = sphereDCenter
      )
    }
  }
}

private fun formatFriendlyAuthError(raw: String): String {
  val trimmed = raw.trim()
  if (trimmed.isEmpty()) {
    return "መግባት አልተሳካም። እባክዎ እንደገና ይሞክሩ • Could not sign in. Please try again."
  }
  // Keep already-bilingual messages and pending approval notices intact
  if (trimmed.any { it in '\u1200'..'\u137F' } ||
    trimmed.contains("Waiting for Admin Approval", ignoreCase = true)
  ) {
    return trimmed
  }
  val lower = trimmed.lowercase()
  return when {
    lower.contains("cancel") ->
      "መግቢያው ተሰርዟል። እንደገና ለመቀጠል ይጫኑ • Sign-in was canceled. Tap the button to try again."
    lower.contains("network") || lower.contains("offline") || lower.contains("unable to resolve host") || lower.contains("failed to connect") ->
      "የኢንተርኔት ግንኙነት የለም። እባክዎ ግንኙነትዎን ያረጋግጡ • No internet connection. Please check your connection and try again."
    lower.contains("timeout") || lower.contains("timed out") ->
      "ግንኙነቱ ጊዜ ወስዷል። እባክዎ እንደገና ይሞክሩ • Connection timed out. Please try again."
    lower.contains("permission") || lower.contains("insufficient") ->
      "ፍቃድ የለዎትም። እባክዎ የካፌ ስራ አስኪያጅዎን ያነጋግሩ • Access denied. Please contact your cafe manager."
    lower.contains("invite") || lower.contains("already used") || lower.contains("invalid code") || lower.contains("expired") ->
      "የመጋበዣ ኮዱ ልክ አይደለም ወይም ተጠቅመውበታል • This invite code is invalid or already used. Ask your manager for a new code."
    lower.contains("credential") || lower.contains("no google") || lower.contains("account") ->
      "የጉግል አካውንት መምረጥ አልተቻለም። እባክዎ በስልክዎ የጉግል አካውንት መኖሩን ያረጋግጡ • Could not access a Google account on this device. Check device accounts and try again."
    else ->
      "ችግር ተፈጥሯል፦ እባክዎ እንደገና ይሞክሩ • Something went wrong. Please try again."
  }
}
