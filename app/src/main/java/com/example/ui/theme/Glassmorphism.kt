package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Solid uniform coffeehouse background
val GahwaCoffeeVignette = GahwaBgDark

/**
 * Clean solid card modifier - crisp Material 3 bright solid surface.
 */
fun Modifier.glassmorphism(
  shape: Shape = RoundedCornerShape(20.dp),
  borderWidth: Dp = 1.dp,
  elevation: Dp = 0.dp
): Modifier = this
  .clip(shape)
  .background(GahwaCardBg)
  .border(
    border = BorderStroke(borderWidth, GahwaSolidCardBorder),
    shape = shape
  )

/**
 * Clean solid pill capsule modifier.
 */
fun Modifier.glassCapsule(
  borderWidth: Dp = 1.dp
): Modifier = this
  .clip(CircleShape)
  .background(HbWarmCream)
  .border(
    border = BorderStroke(borderWidth, GahwaSolidCardBorder),
    shape = CircleShape
  )

/**
 * Clean circular or rounded icon badge using the reference palette.
 */
@Composable
fun ImageGlassCapsule(
  modifier: Modifier = Modifier,
  width: Dp = 56.dp,
  height: Dp = 56.dp,
  creamDiscSize: Dp = 48.dp,
  amberDiscSize: Dp = 36.dp,
  icon: ImageVector? = null,
  iconDescription: String? = null
) {
  Box(
    modifier = modifier
      .size(width = width, height = height)
      .clip(RoundedCornerShape(16.dp))
      .background(HbCaramel),
    contentAlignment = Alignment.Center
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = iconDescription,
        tint = HbFrothWhite,
        modifier = Modifier.size(28.dp)
      )
    }
  }
}

