package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GahwaColorScheme =
  lightColorScheme(
    primary = HbCaramel,
    onPrimary = HbFrothWhite,
    primaryContainer = HbWarmCream,
    onPrimaryContainer = HbDarkRoast,
    secondary = HbDarkRoast,
    onSecondary = HbFrothWhite,
    background = HbFrothWhite,
    onBackground = HbDarkRoast,
    surface = GahwaCardBg,
    onSurface = HbDarkRoast,
    surfaceVariant = GahwaCardInnerBg,
    onSurfaceVariant = HbDarkRoast,
    outline = Color(0xFFDEC3A6),
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = GahwaColorScheme,
    typography = Typography,
    content = content,
  )
}
