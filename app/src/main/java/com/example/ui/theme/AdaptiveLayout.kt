package com.example.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class AdaptiveWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

enum class AdaptiveHeightClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

data class AdaptiveLayoutSpec(
    val maxWidth: Dp,
    val maxHeight: Dp,
    val widthClass: AdaptiveWidthClass,
    val heightClass: AdaptiveHeightClass
) {
    val isTabletOrWide: Boolean
        get() = widthClass != AdaptiveWidthClass.COMPACT

    val isExpandedWidth: Boolean
        get() = widthClass == AdaptiveWidthClass.EXPANDED

    val isCompactHeight: Boolean
        get() = heightClass == AdaptiveHeightClass.COMPACT

    val isTwoPaneLandscape: Boolean
        get() = widthClass != AdaptiveWidthClass.COMPACT && maxWidth > maxHeight
}

fun calculateAdaptiveLayoutSpec(maxWidth: Dp, maxHeight: Dp): AdaptiveLayoutSpec {
    val widthClass = when {
        maxWidth < 600.dp -> AdaptiveWidthClass.COMPACT
        maxWidth < 840.dp -> AdaptiveWidthClass.MEDIUM
        else -> AdaptiveWidthClass.EXPANDED
    }
    val heightClass = when {
        maxHeight < 480.dp -> AdaptiveHeightClass.COMPACT
        maxHeight < 900.dp -> AdaptiveHeightClass.MEDIUM
        else -> AdaptiveHeightClass.EXPANDED
    }
    return AdaptiveLayoutSpec(
        maxWidth = maxWidth,
        maxHeight = maxHeight,
        widthClass = widthClass,
        heightClass = heightClass
    )
}

@Composable
fun AdaptiveContainer(
    modifier: Modifier = Modifier,
    content: @Composable (AdaptiveLayoutSpec) -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val spec = calculateAdaptiveLayoutSpec(maxWidth = maxWidth, maxHeight = maxHeight)
        content(spec)
    }
}
