package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GahwaColorScheme =
  lightColorScheme(
    primary = HbCaramel,
    onPrimary = Color.White,
    primaryContainer = HbWarmCream,
    onPrimaryContainer = HbDarkRoast,
    secondary = HbDarkRoast,
    onSecondary = HbFrothWhite,
    background = GahwaUploadedBg,
    onBackground = HbDarkRoast,
    surface = Color.White,
    onSurface = HbDarkRoast,
    surfaceVariant = HbWarmCream,
    onSurfaceVariant = GahwaTextSecondary,
    outline = GahwaSolidCardBorder,
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = false,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = GahwaColorScheme,
    typography = Typography,
    content = content,
  )
}
