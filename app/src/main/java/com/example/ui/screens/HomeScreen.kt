package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.widthIn
import com.example.ui.theme.AdaptiveContainer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Portal
import com.example.ui.CafeViewModel
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import com.example.ui.theme.hapticPressScale

@Composable
fun HomeScreen(
    onSelectPortal: (Portal) -> Unit,
    viewModel: CafeViewModel? = null,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    // Staggered Entry Trigger: triggers sequential appearance on first load
    var isLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isLoaded = true
    }

    AdaptiveContainer(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) { spec ->
        val isWide = spec.isTabletOrWide
        val horizontalPadding = if (isWide) 32.dp else 22.dp
        val verticalPadding = if (spec.isCompactHeight) 12.dp else 20.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 960.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isWide) 18.dp else 14.dp)
            ) {
                val currentUser by viewModel?.currentUser?.collectAsState() ?: remember { mutableStateOf(null) }

                // ---------------------------------------------------------
                // STAGGERED STEP 1 (0ms Delay): Welcome Badge & App Logo & Staff Profile
                // ---------------------------------------------------------
                AnimatedVisibility(
                    visible = isLoaded,
                    enter = fadeIn(
                        animationSpec = tween(durationMillis = 350, delayMillis = 0, easing = FastOutSlowInEasing)
                    ) + slideInVertically(
                        animationSpec = tween(durationMillis = 400, delayMillis = 0, easing = FastOutSlowInEasing),
                        initialOffsetY = { -it / 3 }
                    )
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Active Staff Profile Badge & Sign Out Button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(HbWarmCream)
                                .border(1.dp, Color(0xFFDEC3A6), RoundedCornerShape(18.dp))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF3B52DE)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = currentUser?.fullName?.take(1)?.uppercase()?.ifBlank { "G" } ?: "G",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                                Column {
                                    Text(
                                        text = currentUser?.fullName?.ifBlank { "የጋህዋ ሰራተኛ (Staff)" } ?: "የጋህዋ ሰራተኛ (Staff)",
                                        color = HbDarkRoast,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                    Text(
                                        text = currentUser?.role ?: "Staff Access",
                                        color = Color(0xFF7A4A2B),
                                        fontSize = 11.5.sp
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF3B52DE).copy(alpha = 0.12f))
                                    .hapticPressScale(onClick = { viewModel?.logoutUser() })
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("home_logout_btn")
                            ) {
                                Text(
                                    text = "መውጫ (Log Out)",
                                    color = Color(0xFF3B52DE),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // App Logo Icon
                        Box(
                            modifier = Modifier
                                .size(if (isWide) 84.dp else 76.dp)
                                .clip(CircleShape)
                                .background(HbCaramel)
                                .border(2.dp, HbWarmCream, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Coffee,
                                contentDescription = "Gahwa Cafe",
                                tint = HbFrothWhite,
                                modifier = Modifier.size(if (isWide) 46.dp else 42.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Welcome Badge Pill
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
                    }
                }

                // ---------------------------------------------------------
                // STAGGERED STEP 2 (100ms Delay): Title & Subtitle
                // ---------------------------------------------------------
                AnimatedVisibility(
                    visible = isLoaded,
                    enter = fadeIn(
                        animationSpec = tween(durationMillis = 350, delayMillis = 100, easing = FastOutSlowInEasing)
                    ) + slideInVertically(
                        animationSpec = tween(durationMillis = 400, delayMillis = 100, easing = FastOutSlowInEasing),
                        initialOffsetY = { it / 3 }
                    )
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "ጋህዋ ካፌ",
                            color = HbDarkRoast,
                            fontSize = if (isWide) 42.sp else 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "ቀንዎን በቡና ይጀምሩ • Gahwa Cafe Premium",
                            color = HbCaramel,
                            fontSize = if (isWide) 15.5.sp else 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // ---------------------------------------------------------
                // STAGGERED STEP 3 & 4: 2x2 Grid on Tablet / Stack on Phone
                // ---------------------------------------------------------
                AnimatedVisibility(
                    visible = isLoaded,
                    enter = fadeIn(
                        animationSpec = tween(durationMillis = 350, delayMillis = 200, easing = FastOutSlowInEasing)
                    ) + slideInVertically(
                        animationSpec = tween(durationMillis = 400, delayMillis = 200, easing = FastOutSlowInEasing),
                        initialOffsetY = { it / 2 }
                    )
                ) {
                    if (isWide) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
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
                                }
                                Box(modifier = Modifier.weight(1f)) {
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
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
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
                                }
                                Box(modifier = Modifier.weight(1f)) {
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
                            }
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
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
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Footer Pill
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(HbWarmCream)
                        .border(1.dp, Color(0xFFDEC3A6), CircleShape)
                        .padding(horizontal = 20.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "ልዩ ፕሪሚየም ቡና • ጋህዋ ካፌ (Gahwa Cafe) • አዲስ አበባ",
                        color = HbDarkRoast,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * PortalCard equipped with scale(0.97) press animation and tactile haptic tap
 */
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
            .hapticPressScale(pressedScale = 0.97f, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor)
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
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconColor,
                    modifier = Modifier.size(26.dp)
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
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = subtitleColor,
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Arrow indicator
            Box(
                modifier = Modifier
                    .size(32.dp)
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
