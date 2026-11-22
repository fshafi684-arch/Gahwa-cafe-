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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

  LaunchedEffect(subPage) {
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
                text = "Sign in to your cafe portal or pre-register your staff account.",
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
            text = "Enter personal details to you\nemployee account",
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
  var fullName by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var selectedRole by remember { mutableStateOf("Waiter (አስተናጋጅ)") }
  var password by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var agreeTerms by remember { mutableStateOf(true) }
  var showError by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf("") }
  var pendingApprovalMessage by remember { mutableStateOf<String?>(null) }
  var isRegistering by remember { mutableStateOf(false) }

  val hasRegisteredManager by viewModel.hasRegisteredManager.collectAsState()
  val roles = listOf("Waiter (አስተናጋጅ)", "Cashier (ካሼር)", "Chef (ሼፍ)", "Manager (ስራ አስኪያጅ)")
  val scrollState = rememberScrollState()

  LaunchedEffect(hasRegisteredManager) {
    if (hasRegisteredManager && selectedRole.contains("Manager", ignoreCase = true)) {
      selectedRole = "Waiter (አስተናጋጅ)"
    }
  }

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
          // Title matching screenshot
          Text(
            text = "Get Started",
            color = ObNavyHeader,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.align(Alignment.CenterHorizontally)
          )

          Spacer(modifier = Modifier.height(4.dp))

          Text(
            text = "Pre-Register Your Profile • መገለጫዎን ይመዝግቡ",
            color = ObTextMuted,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.CenterHorizontally)
          )

          Spacer(modifier = Modifier.height(18.dp))

          // 1. Full Name Input
          Text(
            text = "Full Name",
            color = ObTextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(4.dp))
          OutlinedTextField(
            value = fullName,
            onValueChange = {
              fullName = it
              showError = false
              pendingApprovalMessage = null
            },
            placeholder = { Text("Enter Full Name", color = GahwaPlaceholder, fontSize = 13.5.sp) },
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
              .testTag("register_name_input")
          )

          Spacer(modifier = Modifier.height(12.dp))

          // 2. Phone Number Input (Required)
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

          Spacer(modifier = Modifier.height(12.dp))

          // 3. Email Address Input (Required)
          Text(
            text = "Email Address • ኢሜይል",
            color = ObTextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(4.dp))
          OutlinedTextField(
            value = email,
            onValueChange = {
              email = it
              showError = false
              pendingApprovalMessage = null
            },
            placeholder = { Text("staff@example.com", color = GahwaPlaceholder, fontSize = 13.5.sp) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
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
              .testTag("register_email_input")
          )

          Spacer(modifier = Modifier.height(12.dp))

          // 3. Staff Role Selection Chips
          Text(
            text = "Staff Position (የስራ ዘርፍ)",
            color = ObTextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(6.dp))
          val visibleRoles = if (hasRegisteredManager) {
            roles.filterNot { it.contains("Manager", ignoreCase = true) }
          } else {
            roles
          }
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
                modifier = Modifier.testTag(if (isManagerOption) "register_role_manager_chip" else "register_role_chip_${role.substringBefore(" ").lowercase()}")
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // 4. Password Input
          Text(
            text = "Password / PIN • የይለፍ ቃል / ፒን",
            color = ObTextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(4.dp))
          OutlinedTextField(
            value = password,
            onValueChange = {
              password = it
              showError = false
            },
            placeholder = { Text("Enter Password / PIN", color = GahwaPlaceholder, fontSize = 13.5.sp) },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
              IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                  imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = "Toggle password visibility",
                  tint = ObTextMuted,
                  modifier = Modifier.size(20.dp)
                )
              }
            },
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
              .testTag("register_password_input")
          )

          Spacer(modifier = Modifier.height(10.dp))

          // Checkbox matching screenshot: "I agree to the processing of Personal data"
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
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = errorMessage,
              color = Color(0xFFDC2626),
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium
            )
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
                  text = "Your account status is set to pending. Once the Manager approves your account in the dashboard, you can sign in.",
                  color = Color(0xFF78350F),
                  fontSize = 11.5.sp
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Primary "Sign up" Button
          Button(
            onClick = {
              val cleanPhone = phone.trim()
              val cleanEmail = email.trim()
              val targetPin = password.trim()
              if (fullName.isBlank()) {
                errorMessage = "እባክዎ ሙሉ ስምዎን ያስገቡ (Please enter full name)"
                showError = true
                return@Button
              }
              if (!viewModel.isLikelyPhoneNumber(cleanPhone)) {
                errorMessage = "እባክዎ ትክክለኛ ስልክ ቁጥር ያስገቡ (Valid phone number is required for registration)"
                showError = true
                return@Button
              }
              if (cleanEmail.isBlank() || viewModel.isLikelyPhoneNumber(cleanEmail) || !cleanEmail.contains("@") || !cleanEmail.substringAfter("@").contains(".")) {
                errorMessage = "እባክዎ ትክክለኛ ኢሜይል ያስገቡ (Valid Email address is required alongside phone number)"
                showError = true
                return@Button
              }
              if (targetPin.length < 4) {
                errorMessage = "የይለፍ ቃል ቢያንስ 4 ቁምፊ መሆን አለበት (Password / PIN must be at least 4 characters)"
                showError = true
                return@Button
              }
              if (!agreeTerms) {
                errorMessage = "እባክዎ ደንብና ሁኔታዎችን ይቀበሉ (Please agree to terms)"
                showError = true
                return@Button
              }
              isRegistering = true
              showError = false
              pendingApprovalMessage = null
              viewModel.registerUser(
                fullName = fullName,
                email = cleanEmail,
                phone = cleanPhone,
                role = selectedRole,
                pin = targetPin,
                context = context,
                onSuccess = {
                  isRegistering = false
                  onComplete()
                },
                onPendingApproval = { msg ->
                  isRegistering = false
                  pendingApprovalMessage = msg
                },
                onError = { msg ->
                  isRegistering = false
                  errorMessage = msg
                  showError = true
                }
              )
            },
            enabled = !isRegistering,
            colors = ButtonDefaults.buttonColors(containerColor = ObRoyalBlue),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("register_submit_button")
          ) {
            if (isRegistering) {
              CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = GahwaFrothWhite,
                strokeWidth = 2.5.dp
              )
            } else {
              Text(
                text = "Sign up",
                color = GahwaFrothWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // "Sign up with" Divider
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = GahwaCardBorder)
            Text(
              text = "  Sign up with  ",
              color = ObTextMuted,
              fontSize = 11.5.sp
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = GahwaCardBorder)
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Google Original Logo Sign-Up Button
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
              if (!agreeTerms) {
                errorMessage = "እባክዎ ደንብና ሁኔታዎችን ይቀበሉ (Please agree to terms)"
                showError = true
                return@GoogleSignInOriginalButton
              }
              val backupPin = password.trim().ifBlank { "G${(100000..999999).random()}" }
              isRegistering = true
              showError = false
              pendingApprovalMessage = null
              viewModel.registerWithGoogle(
                context = context,
                phone = cleanPhone,
                role = selectedRole,
                pin = backupPin,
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
                  errorMessage = err
                  showError = true
                }
              )
            }
          )

          Spacer(modifier = Modifier.height(16.dp))

          // Bottom link: Already have an account? Sign in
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
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var rememberMe by remember { mutableStateOf(true) }
  var showForgotDialog by remember { mutableStateOf(false) }
  var showError by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf("") }
  var isLoggingIn by remember { mutableStateOf(false) }
  val scrollState = rememberScrollState()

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
              .padding(horizontal = 24.dp, vertical = 20.dp)
          ) {
          // Title matching screenshot
          Text(
            text = "GAHWA CAFE",
            color = ObNavyHeader,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.align(Alignment.CenterHorizontally)
          )

          Spacer(modifier = Modifier.height(4.dp))

          Text(
            text = "Secure Portal Access • ደህንነቱ የተጠበቀ መግቢያ",
            color = ObTextMuted,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.CenterHorizontally)
          )

          Spacer(modifier = Modifier.height(18.dp))

          // 1. Registered Phone Number or Email Field
          Text(
            text = "Phone Number or Email • ስልክ ቁጥር ወይም ኢሜይል",
            color = ObTextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(4.dp))
          OutlinedTextField(
            value = email,
            onValueChange = {
              email = it
              showError = false
            },
            placeholder = { Text("0911223344 or staff@example.com", color = GahwaPlaceholder, fontSize = 13.5.sp) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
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
              .testTag("login_email_input")
          )

          Spacer(modifier = Modifier.height(14.dp))

          // 2. Password or PIN Field
          Text(
            text = "Password or PIN • የይለፍ ቃል / ፒን",
            color = ObTextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(4.dp))
          OutlinedTextField(
            value = password,
            onValueChange = {
              password = it
              showError = false
            },
            placeholder = { Text("••••••••••••", color = GahwaPlaceholder, fontSize = 14.sp) },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
              IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                  imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = "Toggle password visibility",
                  tint = ObTextMuted,
                  modifier = Modifier.size(20.dp)
                )
              }
            },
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
              .testTag("login_password_input")
          )

          if (showError) {
            Spacer(modifier = Modifier.height(8.dp))
            val isPendingWait = errorMessage.contains("Waiting for Admin Approval", ignoreCase = true)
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
                  text = errorMessage,
                  color = Color(0xFF92400E),
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(12.dp)
                )
              }
            } else {
              Text(
                text = errorMessage,
                color = Color(0xFFDC2626),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Row: "Remember me" on left, "Forgot password?" on right
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Checkbox(
                checked = rememberMe,
                onCheckedChange = { rememberMe = it },
                colors = CheckboxDefaults.colors(
                  checkedColor = ObRoyalBlue,
                  uncheckedColor = GahwaCardBorder
                ),
                modifier = Modifier.testTag("login_remember_checkbox")
              )
              Text(
                text = "Remember me",
                color = GahwaWarmMuted,
                fontSize = 12.5.sp
              )
            }

            Text(
              text = "Forgot password?",
              color = ObRoyalBlue,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier
                .clickable { showForgotDialog = true }
                .testTag("login_forgot_password_btn")
            )
          }

          Spacer(modifier = Modifier.height(18.dp))

          // Primary "Sign in" Button
          Button(
            onClick = {
              val cleanId = email.trim()
              val cleanPass = password.trim()
              if (cleanId.isBlank() || cleanPass.isBlank()) {
                errorMessage = "እባክዎ ስልክ ቁጥር ወይም ኢሜይል እና የይለፍ ቃል ያስገቡ (Please enter your registered Phone number or Email and Password)"
                showError = true
                return@Button
              }
              isLoggingIn = true
              showError = false
              viewModel.loginUser(
                email = cleanId,
                pin = cleanPass,
                context = if (rememberMe) context else null,
                onSuccess = {
                  isLoggingIn = false
                  onComplete()
                },
                onError = { msg ->
                  isLoggingIn = false
                  errorMessage = msg
                  showError = true
                }
              )
            },
            enabled = !isLoggingIn,
            colors = ButtonDefaults.buttonColors(containerColor = ObRoyalBlue),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("login_submit_button")
          ) {
            if (isLoggingIn) {
              CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = GahwaFrothWhite,
                strokeWidth = 2.5.dp
              )
            } else {
              Text(
                text = "Sign In",
                color = GahwaFrothWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Spacer(modifier = Modifier.height(20.dp))

          // "Sign in with" Divider
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = GahwaCardBorder)
            Text(
              text = "  Sign in with  ",
              color = ObTextMuted,
              fontSize = 11.5.sp
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = GahwaCardBorder)
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Google Original Logo Sign-In Button
          GoogleSignInOriginalButton(
            text = "Sign in with Google",
            isLoading = isLoggingIn,
            onClick = {
              isLoggingIn = true
              showError = false
              viewModel.signInWithGoogle(
                context = context,
                onSuccess = {
                  isLoggingIn = false
                  onComplete()
                },
                onError = { err ->
                  isLoggingIn = false
                  errorMessage = err
                  showError = true
                }
              )
            }
          )

          Spacer(modifier = Modifier.height(20.dp))

          // Bottom link: Don't have an account? Sign up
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

      if (showForgotDialog) {
        var resetIdentifier by remember(email) { mutableStateOf(email) }
        var resetStatusMsg by remember { mutableStateOf<String?>(null) }
        var resetIsError by remember { mutableStateOf(false) }

        AlertDialog(
          onDismissRequest = { showForgotDialog = false },
          title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Info, contentDescription = null, tint = GahwaCaramelAccent)
              Spacer(modifier = Modifier.width(8.dp))
              Text("የይለፍ ቃል ዳግም ማስጀመር (Forgot Password)", fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = GahwaRoastPrimary)
            }
          },
          text = {
            ProvideSafeTextToolbar {
            Column(
              modifier = Modifier.verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            Text(
              text = "የይለፍ ቃልዎን ወይም PIN ከረሱ ስምዎን፣ ስልክ ቁጥርዎን ወይም ኢሜይልዎን ያስገቡና ለስራ አስኪያጁ (Manager) የዳግም ማስጀመሪያ ጥያቄ ይላኩ።",
              fontSize = 13.sp,
              color = GahwaRoastPrimary,
              lineHeight = 19.sp
            )
            OutlinedTextField(
              value = resetIdentifier,
              onValueChange = {
                resetIdentifier = it
                resetStatusMsg = null
              },
              label = { Text("Phone, Email or Full Name") },
              placeholder = { Text("0911223344 or staff@example.com") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("forgot_password_identifier_input")
            )
            resetStatusMsg?.let { msg ->
              Text(
                text = msg,
                color = if (resetIsError) Color(0xFFDC2626) else Color(0xFF15803D),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
          }
            }
        },
        confirmButton = {
          Button(
            onClick = {
              viewModel.requestPasswordReset(
                identifier = resetIdentifier,
                onSuccess = { matchedName ->
                  resetIsError = false
                  resetStatusMsg = "ለ $matchedName የይለፍ ቃል መቀየሪያ ጥያቄ ለስራ አስኪያጁ ተልኳል። (Reset request sent to Manager!)"
                },
                onError = { err ->
                  resetIsError = true
                  resetStatusMsg = err
                }
              )
            },
            colors = ButtonDefaults.buttonColors(containerColor = GahwaCaramelAccent),
            modifier = Modifier.testTag("forgot_password_request_btn")
          ) {
            Text("ጥያቄ ላክ (Request Reset)", color = GahwaFrothWhite, fontSize = 12.sp)
          }
        },
        dismissButton = {
          TextButton(onClick = { showForgotDialog = false }) {
            Text("ዝጋ (Close)", color = GahwaRoastPrimary)
          }
        },
        containerColor = GahwaFrothWhite,
        shape = RoundedCornerShape(18.dp)
      )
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
