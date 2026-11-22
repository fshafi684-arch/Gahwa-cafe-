package com.example.ui.charts

import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.analytics.CategoryBreakdownSlice
import com.example.analytics.TrendPoint
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Recharts / D3 inspired Interactive Area Curve Chart with:
 * - Linear coordinate scale mapping (D3 scaleLinear)
 * - Monotone cubic Bezier curve interpolation (d3.curveMonotoneX)
 * - Gradient area fill
 * - Crosshair guideline & hover/drag scrubbing tooltip
 */
@Composable
fun RechartsAreaChart(
  points: List<TrendPoint>,
  selectedIndex: Int?,
  onSelectIndex: (Int?) -> Unit,
  modifier: Modifier = Modifier,
  primaryColor: Color = HbCaramel,
  darkColor: Color = HbDarkRoast,
  creamColor: Color = HbWarmCream
) {
  if (points.isEmpty()) {
    EmptyChartPlaceholder(modifier)
    return
  }

  // Calculate nice upper bound for D3 linear scale
  val rawMax = points.maxOfOrNull { it.totalRevenue } ?: 100.0
  val maxVal = if (rawMax <= 0.0) 1000.0 else roundUpToNiceNumber(rawMax)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(240.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(Color(0xFF23140C))
      .border(1.dp, Color(0xFF3D2314), RoundedCornerShape(16.dp))
      .padding(horizontal = 8.dp, vertical = 12.dp)
  ) {
    Canvas(
      modifier = Modifier
        .matchParentSize()
        .testTag("recharts_area_canvas")
        .pointerInput(points) {
          detectTapGestures(
            onPress = { offset ->
              val idx = computeIndexFromOffset(offset.x, size.width.toFloat(), points.size)
              onSelectIndex(idx)
            }
          )
        }
        .pointerInput(points) {
          detectDragGestures(
            onDragStart = { offset ->
              val idx = computeIndexFromOffset(offset.x, size.width.toFloat(), points.size)
              onSelectIndex(idx)
            },
            onDrag = { change, _ ->
              change.consume()
              val idx = computeIndexFromOffset(change.position.x, size.width.toFloat(), points.size)
              onSelectIndex(idx)
            }
          )
        }
    ) {
      val canvasWidth = size.width
      val canvasHeight = size.height

      val padLeft = 48.dp.toPx()
      val padRight = 18.dp.toPx()
      val padTop = 22.dp.toPx()
      val padBottom = 34.dp.toPx()

      val plotWidth = canvasWidth - padLeft - padRight
      val plotHeight = canvasHeight - padTop - padBottom

      if (plotWidth <= 0 || plotHeight <= 0) return@Canvas

      // 1. D3 Y-Axis Grid Lines & Tick Labels (4 ticks)
      val ticksCount = 4
      val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

      val textPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#9E7A60")
        textSize = 10.sp.toPx()
        isAntiAlias = true
        textAlign = Paint.Align.RIGHT
      }

      for (i in 0..ticksCount) {
        val frac = i.toFloat() / ticksCount
        val y = padTop + plotHeight * (1f - frac)
        val tickValue = maxVal * frac

        // Grid line
        drawLine(
          color = Color(0xFF382318),
          start = Offset(padLeft, y),
          end = Offset(canvasWidth - padRight, y),
          strokeWidth = 1.dp.toPx(),
          pathEffect = dashEffect
        )

        // Tick Label
        val labelStr = formatCompactCurrency(tickValue)
        drawContext.canvas.nativeCanvas.drawText(
          labelStr,
          padLeft - 6.dp.toPx(),
          y + 3.dp.toPx(),
          textPaint
        )
      }

      // Compute coordinate points
      val pointCoords = points.mapIndexed { index, point ->
        val x = if (points.size <= 1) {
          padLeft + plotWidth / 2f
        } else {
          padLeft + (index.toFloat() / (points.size - 1)) * plotWidth
        }
        val yFrac = (point.totalRevenue / maxVal).toFloat().coerceIn(0f, 1f)
        val y = padTop + plotHeight * (1f - yFrac)
        Offset(x, y)
      }

      // 2. Monotone Cubic Bezier Curve (d3.curveMonotoneX)
      val curvePath = Path()
      val areaPath = Path()

      if (pointCoords.isNotEmpty()) {
        val first = pointCoords.first()
        curvePath.moveTo(first.x, first.y)
        areaPath.moveTo(first.x, padTop + plotHeight)
        areaPath.lineTo(first.x, first.y)

        for (i in 0 until pointCoords.size - 1) {
          val p0 = pointCoords[i]
          val p1 = pointCoords[i + 1]

          val ctrl1X = p0.x + (p1.x - p0.x) / 2f
          val ctrl1Y = p0.y
          val ctrl2X = p0.x + (p1.x - p0.x) / 2f
          val ctrl2Y = p1.y

          curvePath.cubicTo(ctrl1X, ctrl1Y, ctrl2X, ctrl2Y, p1.x, p1.y)
          areaPath.cubicTo(ctrl1X, ctrl1Y, ctrl2X, ctrl2Y, p1.x, p1.y)
        }

        val last = pointCoords.last()
        areaPath.lineTo(last.x, padTop + plotHeight)
        areaPath.close()

        // Draw Gradient Area under curve
        drawPath(
          path = areaPath,
          brush = Brush.verticalGradient(
            colors = listOf(
              primaryColor.copy(alpha = 0.42f),
              primaryColor.copy(alpha = 0.12f),
              Color.Transparent
            ),
            startY = padTop,
            endY = padTop + plotHeight
          )
        )

        // Draw Smooth Line Stroke
        drawPath(
          path = curvePath,
          color = primaryColor,
          style = Stroke(
            width = 3.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
          )
        )

        // Draw subtle data dots
        pointCoords.forEachIndexed { i, pt ->
          val isSelected = selectedIndex == i
          if (!isSelected) {
            drawCircle(
              color = Color(0xFF1C110A),
              radius = 4.dp.toPx(),
              center = pt
            )
            drawCircle(
              color = primaryColor,
              radius = 2.5.dp.toPx(),
              center = pt
            )
          }
        }
      }

      // 3. X-Axis Tick Labels
      val xLabelPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#DEC3A6")
        textSize = 10.sp.toPx()
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
      }

      pointCoords.forEachIndexed { index, pt ->
        val isSelected = selectedIndex == index
        xLabelPaint.color = if (isSelected) {
          android.graphics.Color.parseColor("#FFF8EF")
        } else {
          android.graphics.Color.parseColor("#DEC3A6")
        }
        xLabelPaint.isFakeBoldText = isSelected

        drawContext.canvas.nativeCanvas.drawText(
          points[index].shortLabel,
          pt.x,
          canvasHeight - 8.dp.toPx(),
          xLabelPaint
        )
      }

      // 4. Interactive Crosshair & Scrubbing Indicator
      selectedIndex?.let { idx ->
        if (idx in pointCoords.indices) {
          val activePt = pointCoords[idx]

          // Vertical dashed guideline (Recharts cursor)
          drawLine(
            color = Color(0xFFF9E5CA).copy(alpha = 0.65f),
            start = Offset(activePt.x, padTop),
            end = Offset(activePt.x, padTop + plotHeight),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
          )

          // Glowing Outer Halo
          drawCircle(
            color = primaryColor.copy(alpha = 0.35f),
            radius = 11.dp.toPx(),
            center = activePt
          )

          // Inner Solid Point
          drawCircle(
            color = HbFrothWhite,
            radius = 5.5.dp.toPx(),
            center = activePt
          )
          drawCircle(
            color = primaryColor,
            radius = 3.5.dp.toPx(),
            center = activePt
          )
        }
      }
    }
  }
}

/**
 * Recharts / D3 inspired Stacked Bar Chart with:
 * - D3 scaleBand layout
 * - Stacked Dine-in vs Takeaway segments
 * - Rounded top caps
 * - Interactive bar tap selection
 */
@Composable
fun RechartsBarChart(
  points: List<TrendPoint>,
  selectedIndex: Int?,
  onSelectIndex: (Int?) -> Unit,
  modifier: Modifier = Modifier,
  dineInColor: Color = Color(0xFF8F471B),
  takeawayColor: Color = HbCaramel,
  creamColor: Color = HbWarmCream
) {
  if (points.isEmpty()) {
    EmptyChartPlaceholder(modifier)
    return
  }

  val rawMax = points.maxOfOrNull { it.totalRevenue } ?: 100.0
  val maxVal = if (rawMax <= 0.0) 1000.0 else roundUpToNiceNumber(rawMax)

  // Requirement 4: Bars grow from height 0 to target height using ease-out over 600ms
  val animProgress = remember { Animatable(0f) }
  LaunchedEffect(points) {
    animProgress.snapTo(0f)
    animProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(
        durationMillis = 600,
        easing = FastOutSlowInEasing
      )
    )
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(240.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(Color(0xFF23140C))
      .border(1.dp, Color(0xFF3D2314), RoundedCornerShape(16.dp))
      .padding(horizontal = 8.dp, vertical = 12.dp)
  ) {
    Canvas(
      modifier = Modifier
        .matchParentSize()
        .testTag("recharts_bar_canvas")
        .pointerInput(points) {
          detectTapGestures(
            onPress = { offset ->
              val idx = computeIndexFromOffset(offset.x, size.width.toFloat(), points.size)
              onSelectIndex(idx)
            }
          )
        }
        .pointerInput(points) {
          detectDragGestures(
            onDragStart = { offset ->
              val idx = computeIndexFromOffset(offset.x, size.width.toFloat(), points.size)
              onSelectIndex(idx)
            },
            onDrag = { change, _ ->
              change.consume()
              val idx = computeIndexFromOffset(change.position.x, size.width.toFloat(), points.size)
              onSelectIndex(idx)
            }
          )
        }
    ) {
      val canvasWidth = size.width
      val canvasHeight = size.height

      val padLeft = 48.dp.toPx()
      val padRight = 18.dp.toPx()
      val padTop = 22.dp.toPx()
      val padBottom = 34.dp.toPx()

      val plotWidth = canvasWidth - padLeft - padRight
      val plotHeight = canvasHeight - padTop - padBottom

      if (plotWidth <= 0 || plotHeight <= 0) return@Canvas

      // Y-Axis Ticks & Grid
      val ticksCount = 4
      val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

      val textPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#9E7A60")
        textSize = 10.sp.toPx()
        isAntiAlias = true
        textAlign = Paint.Align.RIGHT
      }

      for (i in 0..ticksCount) {
        val frac = i.toFloat() / ticksCount
        val y = padTop + plotHeight * (1f - frac)
        val tickValue = maxVal * frac

        drawLine(
          color = Color(0xFF382318),
          start = Offset(padLeft, y),
          end = Offset(canvasWidth - padRight, y),
          strokeWidth = 1.dp.toPx(),
          pathEffect = dashEffect
        )

        drawContext.canvas.nativeCanvas.drawText(
          formatCompactCurrency(tickValue),
          padLeft - 6.dp.toPx(),
          y + 3.dp.toPx(),
          textPaint
        )
      }

      // Bar Dimensions
      val bandWidth = plotWidth / points.size
      val barWidth = (bandWidth * 0.58f).coerceIn(16.dp.toPx(), 42.dp.toPx())

      val xLabelPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#DEC3A6")
        textSize = 10.sp.toPx()
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
      }

      points.forEachIndexed { index, point ->
        val centerX = padLeft + (index + 0.5f) * bandWidth
        val leftX = centerX - barWidth / 2f
        val isSelected = selectedIndex == index

        val progress = animProgress.value
        val dineInHeight = ((point.dineInRevenue / maxVal).toFloat().coerceIn(0f, 1f) * plotHeight) * progress
        val takeawayHeight = ((point.takeawayRevenue / maxVal).toFloat().coerceIn(0f, 1f) * plotHeight) * progress
        val totalHeight = dineInHeight + takeawayHeight

        val baselineY = padTop + plotHeight

        if (totalHeight > 0f) {
          // Bottom segment: Dine-in
          if (dineInHeight > 0f) {
            val dineInTop = baselineY - dineInHeight
            drawRoundRect(
              color = if (isSelected) dineInColor.copy(alpha = 0.95f) else dineInColor.copy(alpha = 0.75f),
              topLeft = Offset(leftX, dineInTop),
              size = Size(barWidth, dineInHeight),
              cornerRadius = if (takeawayHeight <= 0f) CornerRadius(6.dp.toPx(), 6.dp.toPx()) else CornerRadius(0f, 0f)
            )
          }

          // Top segment: Takeaway
          if (takeawayHeight > 0f) {
            val takeawayTop = baselineY - totalHeight
            drawRoundRect(
              color = if (isSelected) takeawayColor else takeawayColor.copy(alpha = 0.85f),
              topLeft = Offset(leftX, takeawayTop),
              size = Size(barWidth, takeawayHeight),
              cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
          }

          // Highlight halo if selected
          if (isSelected) {
            drawRoundRect(
              color = HbFrothWhite.copy(alpha = 0.9f),
              topLeft = Offset(leftX - 2.dp.toPx(), baselineY - totalHeight - 2.dp.toPx()),
              size = Size(barWidth + 4.dp.toPx(), totalHeight + 2.dp.toPx()),
              cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
              style = Stroke(width = 2.dp.toPx())
            )
          }
        } else {
          // Empty bar stub
          drawRoundRect(
            color = Color(0xFF382318),
            topLeft = Offset(leftX, baselineY - 4.dp.toPx()),
            size = Size(barWidth, 4.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
          )
        }

        // X-Axis Label
        xLabelPaint.color = if (isSelected) {
          android.graphics.Color.parseColor("#FFF8EF")
        } else {
          android.graphics.Color.parseColor("#DEC3A6")
        }
        xLabelPaint.isFakeBoldText = isSelected

        drawContext.canvas.nativeCanvas.drawText(
          point.shortLabel,
          centerX,
          canvasHeight - 8.dp.toPx(),
          xLabelPaint
        )
      }
    }
  }
}

/**
 * Floating / Embedded Recharts Tooltip showing rich point details.
 */
@Composable
fun RechartsTooltipCard(
  point: TrendPoint,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = Color(0xFF2B180E)),
    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF5E2A12)),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = point.fullDate,
            color = HbFrothWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "${point.ordersCount} total orders served",
            color = HbWarmCream.copy(alpha = 0.85f),
            fontSize = 11.5.sp
          )
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "REVENUE",
            color = Color(0xFFDEC3A6),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
          )
          Text(
            text = "${point.totalRevenue.toInt()} ETB",
            color = HbCaramel,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Breakdown row: Dine-in vs Takeaway
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(Color(0xFF1C110A))
          .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Dine-In Info
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(24.dp)
              .clip(CircleShape)
              .background(Color(0xFF8F471B)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Restaurant,
              contentDescription = null,
              tint = HbFrothWhite,
              modifier = Modifier.size(13.dp)
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "Dine-in (${point.dineInCount})",
              color = HbFrothWhite,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold
            )
            Text(
              text = "${point.dineInRevenue.toInt()} ETB",
              color = Color(0xFFDEC3A6),
              fontSize = 11.sp
            )
          }
        }

        // Takeaway Info
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(24.dp)
              .clip(CircleShape)
              .background(HbCaramel),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.ShoppingBag,
              contentDescription = null,
              tint = HbFrothWhite,
              modifier = Modifier.size(13.dp)
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = "Takeaway (${point.takeawayCount})",
              color = HbFrothWhite,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold
            )
            Text(
              text = "${point.takeawayRevenue.toInt()} ETB (+${point.takeawayFees.toInt()} fee)",
              color = HbCaramel,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      if (point.ordersCount > 0) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "Average Check / Check Average:",
            color = Color(0xFF9E7A60),
            fontSize = 11.sp
          )
          Text(
            text = "${point.avgOrderValue.toInt()} ETB",
            color = HbFrothWhite,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}

@Composable
private fun EmptyChartPlaceholder(modifier: Modifier) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(210.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(Color(0xFF23140C))
      .border(1.dp, Color(0xFF3D2314), RoundedCornerShape(16.dp))
      .padding(16.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(Color(0xFF331C10)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Info,
          contentDescription = null,
          tint = Color(0xFFC48658),
          modifier = Modifier.size(24.dp)
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = "ምንም የተመዘገበ የሽያጭ እንቅስቃሴ የለም",
        color = HbWarmCream,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Bold
      )
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = "ትዕዛዞች ሲስተናገዱ ገበታው ወዲያውኑ ይሞላል • Ready for live orders",
        color = Color(0xFF9E7A60),
        fontSize = 11.sp
      )
    }
  }
}

private fun computeIndexFromOffset(touchX: Float, totalWidth: Float, count: Int): Int {
  if (count <= 1) return 0
  val padLeft = 48f
  val padRight = 18f
  val plotWidth = totalWidth - padLeft - padRight
  val relX = (touchX - padLeft).coerceIn(0f, plotWidth)
  val frac = relX / plotWidth
  return (frac * (count - 1)).roundToInt().coerceIn(0, count - 1)
}

private fun roundUpToNiceNumber(value: Double): Double {
  if (value <= 0.0) return 500.0
  val magnitude = Math.pow(10.0, Math.floor(Math.log10(value)))
  val normalized = value / magnitude
  val niceFactor = when {
    normalized <= 1.0 -> 1.0
    normalized <= 2.0 -> 2.0
    normalized <= 2.5 -> 2.5
    normalized <= 5.0 -> 5.0
    else -> 10.0
  }
  return ceil(niceFactor * magnitude)
}

private fun formatCompactCurrency(value: Double): String {
  val intVal = value.toInt()
  return when {
    intVal >= 1000 -> "${(intVal / 1000)}k"
    else -> "$intVal"
  }
}

/**
 * Recharts / D3 inspired Interactive Donut / Pie Chart:
 * - d3.pie calculation for angular proportion
 * - d3.arc rendering with inner radius (donut hole) and outer radius
 * - Interactive slice touch selection with radial expansion
 * - Center readout displaying category name, revenue, and percentage
 * - Categorical color legend
 */
@Composable
fun RechartsPieChart(
  slices: List<CategoryBreakdownSlice>,
  selectedIndex: Int?,
  onSelectSlice: (Int?) -> Unit,
  modifier: Modifier = Modifier
) {
  if (slices.isEmpty()) {
    EmptyChartPlaceholder(modifier)
    return
  }

  val totalRevenue = slices.sumOf { it.revenue }.coerceAtLeast(1.0)
  val activeSlice = selectedIndex?.let { slices.getOrNull(it) }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(Color(0xFF23140C))
      .border(1.dp, Color(0xFF3D2314), RoundedCornerShape(16.dp))
      .padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    // Donut Canvas with Center Readout
    Box(
      modifier = Modifier
        .size(220.dp),
      contentAlignment = Alignment.Center
    ) {
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .testTag("recharts_pie_canvas")
          .pointerInput(slices) {
            detectTapGestures { offset ->
              val center = Offset(size.width / 2f, size.height / 2f)
              val dx = offset.x - center.x
              val dy = offset.y - center.y
              val dist = Math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
              val outerR = (minOf(size.width, size.height) / 2f) * 0.92f
              val innerR = outerR * 0.58f

              if (dist in (innerR * 0.7f)..outerR * 1.15f) {
                var deg = Math.toDegrees(Math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
                // Convert from [-180..180] relative to 3 o'clock to [0..360] relative to 12 o'clock (-90 deg)
                val shifted = (deg + 90f + 360f) % 360f

                var accum = 0f
                var clickedIndex: Int? = null
                for ((idx, s) in slices.withIndex()) {
                  val sweep = (s.revenue / totalRevenue).toFloat() * 360f
                  if (shifted in accum..(accum + sweep)) {
                    clickedIndex = idx
                    break
                  }
                  accum += sweep
                }
                onSelectSlice(if (clickedIndex == selectedIndex) null else clickedIndex)
              } else {
                onSelectSlice(null)
              }
            }
          }
      ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = (size.minDimension / 2f) * 0.88f
        val strokeWidth = baseRadius * 0.38f

        var currentStartAngle = -90f

        slices.forEachIndexed { index, slice ->
          val sweepAngle = ((slice.revenue / totalRevenue).toFloat() * 360f).coerceAtLeast(1.5f)
          val isSelected = selectedIndex == index
          val sliceColor = Color(slice.colorHex)

          // If selected, expand outer radius slightly (d3 pop-out arc effect)
          val effectiveStroke = if (isSelected) strokeWidth * 1.18f else strokeWidth
          val radius = if (isSelected) baseRadius + 3.dp.toPx() else baseRadius

          drawArc(
            color = if (isSelected) sliceColor else sliceColor.copy(alpha = 0.9f),
            startAngle = currentStartAngle + 1f, // 1 degree separation gap
            sweepAngle = (sweepAngle - 2f).coerceAtLeast(1f),
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(
              width = effectiveStroke,
              cap = StrokeCap.Round
            )
          )

          if (isSelected) {
            // Highlight ring around selected slice
            drawArc(
              color = HbFrothWhite,
              startAngle = currentStartAngle + 1f,
              sweepAngle = (sweepAngle - 2f).coerceAtLeast(1f),
              useCenter = false,
              topLeft = Offset(center.x - radius - effectiveStroke / 2f, center.y - radius - effectiveStroke / 2f),
              size = Size((radius + effectiveStroke / 2f) * 2, (radius + effectiveStroke / 2f) * 2),
              style = Stroke(width = 2.dp.toPx())
            )
          }

          currentStartAngle += sweepAngle
        }
      }

      // Center Information Overlay
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(12.dp)
      ) {
        if (activeSlice != null) {
          Text(
            text = activeSlice.amharicLabel,
            color = Color(activeSlice.colorHex),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "${activeSlice.revenue.toInt()} ETB",
            color = HbFrothWhite,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold
          )
          Text(
            text = "${activeSlice.percentage.toInt()}% (${activeSlice.itemsCount} pcs)",
            color = HbWarmCream,
            fontSize = 11.sp
          )
        } else {
          Text(
            text = "TOTAL SALES",
            color = Color(0xFFDEC3A6),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "${totalRevenue.toInt()} ETB",
            color = HbCaramel,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold
          )
          Text(
            text = "Tap slice to inspect",
            color = Color(0xFF9E7A60),
            fontSize = 10.5.sp
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Interactive Legend Grid
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      slices.chunked(2).forEach { rowSlices ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          rowSlices.forEach { slice ->
            val sliceIdx = slices.indexOf(slice)
            val isSelected = selectedIndex == sliceIdx
            val sliceColor = Color(slice.colorHex)

            Row(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isSelected) Color(0xFF382318) else Color(0xFF1C110A))
                .border(
                  width = 1.dp,
                  color = if (isSelected) sliceColor else Color(0xFF2E190E),
                  shape = RoundedCornerShape(10.dp)
                )
                .clickable {
                  onSelectSlice(if (isSelected) null else sliceIdx)
                }
                .padding(horizontal = 8.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(sliceColor)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = slice.label,
                  color = if (isSelected) HbFrothWhite else Color(0xFFDEC3A6),
                  fontSize = 10.5.sp,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                  maxLines = 1
                )
                Text(
                  text = "${slice.revenue.toInt()} ETB (${slice.percentage.toInt()}%)",
                  color = if (isSelected) sliceColor else Color(0xFF9E7A60),
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }
          }
          if (rowSlices.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    }
  }
}

/**
 * Compact D3/Recharts Velocity Sparkline for the Manager Daily Report.
 * Features:
 * - Real-time hourly trend curve with d3.curveMonotoneX
 * - Scrubbable point inspection
 * - Dine-in vs takeaway badge
 */
@Composable
fun RechartsMiniVelocitySparkline(
  points: List<TrendPoint>,
  onExpandFullDashboard: () -> Unit,
  modifier: Modifier = Modifier
) {
  var selectedIndex by remember { mutableStateOf<Int?>(null) }
  val activePoint = selectedIndex?.let { points.getOrNull(it) } ?: points.lastOrNull()
  val maxVal = (points.maxOfOrNull { it.totalRevenue } ?: 100.0).coerceAtLeast(10.0)

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = HbDarkRoast),
    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF4A2514)),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      // Header row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(HbCaramel)
                .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                text = "D3 / RECHARTS",
                color = HbFrothWhite,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "የዛሬ የሰዓት ሽያጭ ፍጥነት",
              color = HbFrothWhite,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
          Text(
            text = "Hourly Velocity & Realtime Rhythm",
            color = HbWarmCream,
            fontSize = 11.sp
          )
        }

        Text(
          text = "ዳሽቦርድ ክፈት →",
          color = HbCaramel,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onExpandFullDashboard)
            .padding(horizontal = 8.dp, vertical = 4.dp)
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Sparkline Canvas (height = 110dp)
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(110.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(Color(0xFF1E110A))
          .border(1.dp, Color(0xFF331C10), RoundedCornerShape(12.dp))
          .padding(horizontal = 6.dp, vertical = 8.dp)
      ) {
        Canvas(
          modifier = Modifier
            .fillMaxSize()
            .pointerInput(points) {
              detectTapGestures { offset ->
                val idx = computeIndexFromOffset(offset.x, size.width.toFloat(), points.size)
                selectedIndex = idx
              }
            }
            .pointerInput(points) {
              detectDragGestures(
                onDragStart = { offset ->
                  val idx = computeIndexFromOffset(offset.x, size.width.toFloat(), points.size)
                  selectedIndex = idx
                },
                onDrag = { change, _ ->
                  change.consume()
                  val idx = computeIndexFromOffset(change.position.x, size.width.toFloat(), points.size)
                  selectedIndex = idx
                }
              )
            }
        ) {
          val canvasWidth = size.width
          val canvasHeight = size.height
          val padLeft = 12.dp.toPx()
          val padRight = 12.dp.toPx()
          val padTop = 10.dp.toPx()
          val padBottom = 22.dp.toPx()
          val plotW = canvasWidth - padLeft - padRight
          val plotH = canvasHeight - padTop - padBottom

          if (plotW <= 0 || plotH <= 0 || points.isEmpty()) return@Canvas

          val coords = points.mapIndexed { idx, pt ->
            val x = if (points.size <= 1) padLeft + plotW / 2f else padLeft + (idx.toFloat() / (points.size - 1)) * plotW
            val yFrac = (pt.totalRevenue / maxVal).toFloat().coerceIn(0f, 1f)
            val y = padTop + plotH * (1f - yFrac)
            Offset(x, y)
          }

          // Bezier path
          val curvePath = Path()
          val areaPath = Path()
          val first = coords.first()
          curvePath.moveTo(first.x, first.y)
          areaPath.moveTo(first.x, padTop + plotH)
          areaPath.lineTo(first.x, first.y)

          for (i in 0 until coords.size - 1) {
            val p0 = coords[i]
            val p1 = coords[i + 1]
            val cx = p0.x + (p1.x - p0.x) / 2f
            curvePath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            areaPath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
          }
          val last = coords.last()
          areaPath.lineTo(last.x, padTop + plotH)
          areaPath.close()

          // Area gradient
          drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
              colors = listOf(HbCaramel.copy(alpha = 0.4f), Color.Transparent),
              startY = padTop,
              endY = padTop + plotH
            )
          )

          // Stroke line
          drawPath(
            path = curvePath,
            color = HbCaramel,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
          )

          // Ticks / labels
          val tickPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#9E7A60")
            textSize = 9.sp.toPx()
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
          }
          coords.forEachIndexed { i, pt ->
            val isSel = (selectedIndex == i) || (selectedIndex == null && i == coords.size - 1)
            tickPaint.color = if (isSel) android.graphics.Color.parseColor("#FFF8EF") else android.graphics.Color.parseColor("#9E7A60")
            tickPaint.isFakeBoldText = isSel
            drawContext.canvas.nativeCanvas.drawText(
              points[i].shortLabel,
              pt.x,
              canvasHeight - 4.dp.toPx(),
              tickPaint
            )

            if (isSel) {
              // Cursor line
              drawLine(
                color = HbFrothWhite.copy(alpha = 0.7f),
                start = Offset(pt.x, padTop),
                end = Offset(pt.x, padTop + plotH),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
              )
              drawCircle(color = HbFrothWhite, radius = 4.dp.toPx(), center = pt)
              drawCircle(color = HbCaramel, radius = 2.5.dp.toPx(), center = pt)
            }
          }
        }
      }

      // Live Scrubber Status Pill
      activePoint?.let { pt ->
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1E110A))
            .padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = pt.shortLabel,
              color = HbFrothWhite,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "(${pt.ordersCount} orders)",
              color = HbWarmCream,
              fontSize = 11.sp
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "${pt.totalRevenue.toInt()} ETB",
              color = HbCaramel,
              fontSize = 13.sp,
              fontWeight = FontWeight.ExtraBold
            )
            if (pt.takeawayRevenue > 0) {
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "• ${pt.takeawayRevenue.toInt()} parcel",
                color = Color(0xFFDEC3A6),
                fontSize = 10.5.sp
              )
            }
          }
        }
      }
    }
  }
}

