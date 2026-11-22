package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

// Solid uniform coffeehouse background
val GahwaCoffeeVignette = GahwaUploadedBg

// Spec Easing: cubic-bezier(0.4, 0, 0.2, 1)
val GahwaSpecEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

/**
 * Clean card modifier - #3d2415 surface with rgba(245,166,35,0.1) border
 */
fun Modifier.glassmorphism(
  shape: Shape = RoundedCornerShape(20.dp),
  borderWidth: Dp = 1.dp,
  elevation: Dp = 0.dp
): Modifier = this
  .clip(shape)
  .background(CardSurface)
  .border(
    border = BorderStroke(borderWidth, CardBorder),
    shape = shape
  )

/**
 * Clean pill capsule modifier using active surface #4a2e1a and gold border.
 */
fun Modifier.glassCapsule(
  borderWidth: Dp = 1.dp
): Modifier = this
  .clip(CircleShape)
  .background(ActiveHoverSurface)
  .border(
    border = BorderStroke(borderWidth, CardBorder),
    shape = CircleShape
  )

/**
 * Spec: Scale Press - scale(0.97) on :active, Duration 150ms with light haptic tap.
 */
@Composable
fun Modifier.scalePress(
  onClick: () -> Unit,
  enabled: Boolean = true,
  scaleDown: Float = 0.97f
): Modifier {
  val haptic = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) scaleDown else 1f,
    animationSpec = tween(durationMillis = 150, easing = GahwaSpecEasing),
    label = "scale_press"
  )
  return this
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
    .clickable(
      interactionSource = interactionSource,
      indication = null,
      enabled = enabled
    ) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      onClick()
    }
}

/**
 * Spec: Slide Up - translateY(20px) -> 0, Opacity 0 -> 1, Duration 400ms, Ease cubic-bezier(0.4, 0, 0.2, 1)
 * Supports staggered entry delays (0ms, 100ms, 200ms, 300ms).
 */
@Composable
fun Modifier.staggeredSlideUp(
  delayMillis: Int = 0,
  initialOffsetY: Dp = 20.dp
): Modifier {
  var visible by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    if (delayMillis > 0) delay(delayMillis.toLong())
    visible = true
  }
  val density = LocalDensity.current
  val targetOffsetPx = with(density) { initialOffsetY.toPx() }
  val offsetY by animateFloatAsState(
    targetValue = if (visible) 0f else targetOffsetPx,
    animationSpec = tween(durationMillis = 400, easing = GahwaSpecEasing),
    label = "slide_up_offset"
  )
  val opacity by animateFloatAsState(
    targetValue = if (visible) 1f else 0f,
    animationSpec = tween(durationMillis = 400, easing = GahwaSpecEasing),
    label = "slide_up_opacity"
  )
  return this.graphicsLayer {
    translationY = offsetY
    alpha = opacity
  }
}

/**
 * Spec: Pulse - Subtle scale 1.0 -> 1.05 -> 1.0 on notification badges.
 */
@Composable
fun Modifier.pulseBadge(): Modifier {
  val infiniteTransition = rememberInfiniteTransition(label = "badge_pulse")
  val scale by infiniteTransition.animateFloat(
    initialValue = 1.0f,
    targetValue = 1.05f,
    animationSpec = infiniteRepeatable(
      animation = tween(900, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulse_scale"
  )
  return this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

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
      .background(GoldMain),
    contentAlignment = Alignment.Center
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = iconDescription,
        tint = MainAppBackground,
        modifier = Modifier.size(28.dp)
      )
    }
  }
}

