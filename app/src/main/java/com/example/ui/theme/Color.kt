package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// -------------------------------------------------------------
// Exact 4 Color Palette from Reference Image (GAHWA CAFE / ጋህዋ ካፌ)
// #5E2A12 | #AF6332 | #F9E5CA | #FFF8EF
// -------------------------------------------------------------
val HbDarkRoast = Color(0xFF5E2A12)   // #5E2A12 - Deep rich roast brown (Primary Dark Accent & Typography)
val HbCaramel = Color(0xFFAF6332)     // #AF6332 - Warm caramel / roasted terracotta accent
val HbWarmCream = Color(0xFFF9E5CA)   // #F9E5CA - Warm almond cream / soft latte surface (Warm card color)
val HbFrothWhite = Color(0xFFFFF8EF)  // #FFF8EF - Pure milk froth / bright warm text & highlight

// Coffeehouse Canvas Background - Bright creamy milk froth outside of the cards (#FFF8EF & #F9E5CA)
val GahwaCanvasBg = HbFrothWhite          // #FFF8EF - Bright creamy milk froth canvas outside cards
val GahwaBgDark = HbFrothWhite            // Mapped to bright froth white for global canvas
val GahwaUploadedBg = HbFrothWhite
val GahwaBgMid = Color(0xFFFAF0E3)        // Soft warm cream highlight
val GahwaBgTop = HbFrothWhite

// The 3 Explicit Card Colors from User (#5E2A12, #AF6332, #F9E5CA)
val GahwaCardDarkRoast = HbDarkRoast      // #5E2A12 - Deep rich espresso roast card
val GahwaCardCaramel = HbCaramel          // #AF6332 - Warm caramel / roasted terracotta card
val GahwaCardCream = HbWarmCream          // #F9E5CA - Warm almond cream card
val GahwaCardBg = HbWarmCream             // Default card background (#F9E5CA)
val GahwaCardMocha = HbDarkRoast          // #5E2A12
val GahwaCardInnerBg = Color(0xFFF0D6B6)  // Inner container warm cream
val GahwaCardHover = Color(0xFFF4DEC0)    // Soft cream active hover
val GahwaDialogBg = HbFrothWhite          // Clean bright dialog container
val GahwaSurfaceBg = HbWarmCream          // Warm cream surface container

// Solid card borders
val GahwaSolidCardBorder = Color(0xFFDEC3A6)
val GahwaDarkCardBorder = HbDarkRoast

// Accent & Disc references
val GahwaCreamDisc = HbWarmCream  // #F9E5CA
val GahwaAmberDisc = HbCaramel    // #AF6332

val GahwaGold = HbCaramel         // #AF6332
val GahwaGoldLight = HbWarmCream  // #F9E5CA
val GahwaGoldDark = HbDarkRoast   // #5E2A12
val GahwaGoldPillBg = HbWarmCream // #F9E5CA

// Primary Text Tokens (High contrast)
val GahwaTextPrimary = HbDarkRoast      // Deep dark espresso (#5E2A12) on cream cards
val GahwaTextSecondary = HbCaramel     // Warm caramel (#AF6332) on cream cards
val GahwaTextMuted = Color(0xFF7A4A2B) // Readable coffee brown
val GahwaTextDark = HbDarkRoast

// Text outside the cards (On bright #FFF8EF background)
val GahwaTitleOnBright = HbDarkRoast   // #5E2A12 - Bold dark roast title on bright background
val GahwaSubtitleOnBright = HbCaramel // #AF6332 - Warm caramel subtitle on bright background

// Text inside dark cards (#5E2A12 & #AF6332)
val GahwaTitleOnDark = HbFrothWhite    // #FFF8EF - Bright milk froth on dark roast cards
val GahwaSubtitleOnDark = HbWarmCream  // #F9E5CA - Warm cream on dark roast cards

// Status Colors
val GahwaGreen = Color(0xFF16A34A)
val GahwaGreenBg = Color(0xFFDCFCE7)
val GahwaGreenBorder = Color(0xFF86EFAC)
val GahwaGreenText = Color(0xFF15803D)

val GahwaRedBg = Color(0xFFFEE2E2)
val GahwaRedBorder = Color(0xFFFCA5A5)
val GahwaRedText = Color(0xFFB91C1C)

val GahwaAmberBg = Color(0xFFFEF3C7)
val GahwaAmberBorder = Color(0xFFFDE68A)
val GahwaAmberText = Color(0xFFB45309)


