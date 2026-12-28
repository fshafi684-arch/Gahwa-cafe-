package com.example.ui.theme

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.OrderStatus

/**
 * Modifier that pairs a scale(0.97) press animation with a light tactile haptic tap
 * (impactLight / KEYBOARD_TAP) upon touch-down.
 */
fun Modifier.hapticPressScale(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val view = LocalView.current

    LaunchedEffect(isPressed) {
        if (isPressed) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "haptic_press_scale"
    )

    val modifierWithScale = this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }

    if (onClick != null) {
        modifierWithScale.clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
    } else {
        modifierWithScale
    }
}

/**
 * Order Status Badge with 200ms crossfade animation for both background
 * and text color across transitions: Preparing -> Ready -> Served.
 */
@Composable
fun OrderStatusBadge(
    status: OrderStatus,
    modifier: Modifier = Modifier
) {
    val (targetBg, targetTextColor, text) = when (status) {
        OrderStatus.PREPARING -> Triple(
            Color(0xFFFEF3C7), // Warm amber background
            Color(0xFFB45309), // Amber text
            "በመዘጋጀት ላይ"
        )
        OrderStatus.READY -> Triple(
            Color(0xFFDCFCE7), // Fresh mint/green background
            Color(0xFF15803D), // Deep green text
            "ዝግጁ ሆኗል"
        )
        OrderStatus.SERVED -> Triple(
            Color(0xFFF3E8DF), // Warm cream/caramel tint
            Color(0xFF5E2A12), // Deep roast text
            "ተስተናግዷል"
        )
        OrderStatus.ARCHIVED -> Triple(
            Color(0xFFE0F2FE), // Soft archive blue background
            Color(0xFF0369A1), // Deep slate blue text
            "ተመዝግቦ ተጠናቋል"
        )
    }

    // 200ms crossfade animation for background color
    val animatedBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "status_badge_bg"
    )

    // 200ms crossfade animation for text color
    val animatedTextColor by animateColorAsState(
        targetValue = targetTextColor,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "status_badge_text_color"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(animatedBg)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = animatedTextColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
