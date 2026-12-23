package com.example.analytics

import com.example.model.CafeOrder
import com.example.model.OrderStatus
import com.example.model.PaymentStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Data point for D3 / Recharts coordinate mapping and chart rendering.
 */
data class TrendPoint(
  val id: String,
  val label: String,             // e.g. "Mon 09/15", "Week 3"
  val shortLabel: String,        // e.g. "Mon", "W3", "12:00"
  val fullDate: String,          // e.g. "Monday, Sep 15, 2026"
  val totalRevenue: Double,
  val dineInRevenue: Double,
  val takeawayRevenue: Double,
  val takeawayFees: Double,
  val ordersCount: Int,
  val dineInCount: Int,
  val takeawayCount: Int,
  val avgOrderValue: Double
)

enum class TrendTimeframe(val label: String, val amharic: String) {
  HOURLY("Hourly (Today)", "የዛሬ ሰዓት"),
  DAILY("7 Days", "የ7 ቀን ገበታ"),
  WEEKLY("4 Weeks", "የ4 ሳምንት"),
  MONTHLY("Month (Calendar)", "ወርሃዊ ገበታ"),
  YEARLY("Year (Calendar)", "ዓመታዊ ገበታ")
}

enum class ChartType(val label: String, val amharic: String) {
  AREA_CURVE("Smooth Curve", "የመስመር ገበታ"),
  BAR_CHART("Stacked Bars", "የአምድ ገበታ"),
  PIE_CHART("Category Donut", "የክፍልፋይ ገበታ")
}

data class CategoryBreakdownSlice(
  val id: String,
  val label: String,
  val amharicLabel: String,
  val revenue: Double,
  val percentage: Float,
  val itemsCount: Int,
  val colorHex: Long
)

data class RevenueDashboardSummary(
  val totalRevenue: Double,
  val totalOrders: Int,
  val avgOrderValue: Double,
  val takeawayRevenue: Double,
  val takeawayFees: Double,
  val takeawayOrdersCount: Int,
  val dineInRevenue: Double,
  val dineInOrdersCount: Int,
  val peakPeriodLabel: String,
  val peakPeriodRevenue: Double,
  val growthRatePercent: Double? = null
)

/**
 * Mathematical aggregation engine for order database analytics.
 */
object RevenueAnalytics {

  private val dayFormat = SimpleDateFormat("EEE", Locale.US)
  private val monthDayFormat = SimpleDateFormat("MMM d", Locale.US)
  private val monthShortFormat = SimpleDateFormat("MMM", Locale.US)
  private val monthYearFormat = SimpleDateFormat("MMM yyyy", Locale.US)
  private val fullDateFormat = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.US)
  private val hourFormat = SimpleDateFormat("HH:mm", Locale.US)

  /**
   * Shared revenue eligibility rule across all reporting views and charts.
   */
  fun isRevenueEligible(order: CafeOrder): Boolean =
    order.cashierVerified || order.paymentStatus == PaymentStatus.PAID

  /**
   * Daily trend for the past [daysCount] days (default 7 days).
   */
  fun calculateDailyTrend(orders: List<CafeOrder>, daysCount: Int = 7): List<TrendPoint> {
    val verifiedOrders = orders.filter(::isRevenueEligible)
    val calendar = Calendar.getInstance()
    // Reset to end of current day (23:59:59.999)
    calendar.set(Calendar.HOUR_OF_DAY, 23)
    calendar.set(Calendar.MINUTE, 59)
    calendar.set(Calendar.SECOND, 59)
    calendar.set(Calendar.MILLISECOND, 999)

    val points = mutableListOf<TrendPoint>()

    for (i in (daysCount - 1) downTo 0) {
      val dayCal = Calendar.getInstance()
      dayCal.add(Calendar.DAY_OF_YEAR, -i)

      // Start of this day
      dayCal.set(Calendar.HOUR_OF_DAY, 0)
      dayCal.set(Calendar.MINUTE, 0)
      dayCal.set(Calendar.SECOND, 0)
      dayCal.set(Calendar.MILLISECOND, 0)
      val startMillis = dayCal.timeInMillis

      // End of this day
      dayCal.set(Calendar.HOUR_OF_DAY, 23)
      dayCal.set(Calendar.MINUTE, 59)
      dayCal.set(Calendar.SECOND, 59)
      dayCal.set(Calendar.MILLISECOND, 999)
      val endMillis = dayCal.timeInMillis

      val date = Date(startMillis)
      val shortLabel = if (i == 0) "Today" else dayFormat.format(date)
      val label = if (i == 0) "Today (${monthDayFormat.format(date)})" else "${dayFormat.format(date)} ${monthDayFormat.format(date)}"
      val fullDate = fullDateFormat.format(date)

      val dayOrders = verifiedOrders.filter { it.timestamp in startMillis..endMillis }

      val totalRev = dayOrders.sumOf { it.total }
      val dineInOrders = dayOrders.filter { !it.isTakeaway }
      val takeawayOrders = dayOrders.filter { it.isTakeaway }

      val dineInRev = dineInOrders.sumOf { it.total }
      val takeawayRev = takeawayOrders.sumOf { it.total }
      val takeawayFees = takeawayOrders.sumOf { it.takeawayFee }
      val count = dayOrders.size
      val avgVal = if (count > 0) totalRev / count else 0.0

      points.add(
        TrendPoint(
          id = "day_$i",
          label = label,
          shortLabel = shortLabel,
          fullDate = fullDate,
          totalRevenue = totalRev,
          dineInRevenue = dineInRev,
          takeawayRevenue = takeawayRev,
          takeawayFees = takeawayFees,
          ordersCount = count,
          dineInCount = dineInOrders.size,
          takeawayCount = takeawayOrders.size,
          avgOrderValue = avgVal
        )
      )
    }

    return points
  }

  /**
   * Weekly trend for the past [weeksCount] weeks (default 4 weeks).
   */
  fun calculateWeeklyTrend(orders: List<CafeOrder>, weeksCount: Int = 4): List<TrendPoint> {
    val verifiedOrders = orders.filter(::isRevenueEligible)
    val points = mutableListOf<TrendPoint>()

    for (w in (weeksCount - 1) downTo 0) {
      val calEnd = Calendar.getInstance()
      calEnd.add(Calendar.DAY_OF_YEAR, -(w * 7))
      calEnd.set(Calendar.HOUR_OF_DAY, 23)
      calEnd.set(Calendar.MINUTE, 59)
      calEnd.set(Calendar.SECOND, 59)
      calEnd.set(Calendar.MILLISECOND, 999)
      val endMillis = calEnd.timeInMillis

      val calStart = Calendar.getInstance()
      calStart.add(Calendar.DAY_OF_YEAR, -(w * 7 + 6))
      calStart.set(Calendar.HOUR_OF_DAY, 0)
      calStart.set(Calendar.MINUTE, 0)
      calStart.set(Calendar.SECOND, 0)
      calStart.set(Calendar.MILLISECOND, 0)
      val startMillis = calStart.timeInMillis

      val weekNumber = weeksCount - w
      val shortLabel = if (w == 0) "W$weekNumber (Now)" else "W$weekNumber"
      val dateRange = "${monthDayFormat.format(Date(startMillis))} - ${monthDayFormat.format(Date(endMillis))}"
      val label = "Week $weekNumber ($dateRange)"
      val fullDate = "$dateRange (${if (w == 0) "Current Week" else "Week $weekNumber"})"

      val weekOrders = verifiedOrders.filter { it.timestamp in startMillis..endMillis }

      val totalRev = weekOrders.sumOf { it.total }
      val dineInOrders = weekOrders.filter { !it.isTakeaway }
      val takeawayOrders = weekOrders.filter { it.isTakeaway }

      val dineInRev = dineInOrders.sumOf { it.total }
      val takeawayRev = takeawayOrders.sumOf { it.total }
      val takeawayFees = takeawayOrders.sumOf { it.takeawayFee }
      val count = weekOrders.size
      val avgVal = if (count > 0) totalRev / count else 0.0

      points.add(
        TrendPoint(
          id = "week_$w",
          label = label,
          shortLabel = shortLabel,
          fullDate = fullDate,
          totalRevenue = totalRev,
          dineInRevenue = dineInRev,
          takeawayRevenue = takeawayRev,
          takeawayFees = takeawayFees,
          ordersCount = count,
          dineInCount = dineInOrders.size,
          takeawayCount = takeawayOrders.size,
          avgOrderValue = avgVal
        )
      )
    }

    return points
  }

  /**
   * Hourly trend for today's orders grouped into 2-hour segments.
   */
  fun calculateHourlyTrend(orders: List<CafeOrder>): List<TrendPoint> {
    val verifiedOrders = orders.filter(::isRevenueEligible)
    val todayCal = Calendar.getInstance()
    todayCal.set(Calendar.HOUR_OF_DAY, 0)
    todayCal.set(Calendar.MINUTE, 0)
    todayCal.set(Calendar.SECOND, 0)
    todayCal.set(Calendar.MILLISECOND, 0)
    val todayStartMillis = todayCal.timeInMillis

    val todayEndCal = Calendar.getInstance()
    todayEndCal.set(Calendar.HOUR_OF_DAY, 23)
    todayEndCal.set(Calendar.MINUTE, 59)
    todayEndCal.set(Calendar.SECOND, 59)
    todayEndCal.set(Calendar.MILLISECOND, 999)
    val todayEndMillis = todayEndCal.timeInMillis

    val todayOrders = verifiedOrders.filter { it.timestamp in todayStartMillis..todayEndMillis }

    // 8 time slots: 08:00, 10:00, 12:00, 14:00, 16:00, 18:00, 20:00, 22:00
    val timeSlots = listOf(
      8 to "08:00 - 10:00 (ጠዋት ቡና)",
      10 to "10:00 - 12:00 (ረፋድ)",
      12 to "12:00 - 14:00 (ምሳ ሰዓት)",
      14 to "14:00 - 16:00 (ከሰዓት)",
      16 to "16:00 - 18:00 (ሻይና ቡና)",
      18 to "18:00 - 20:00 (የእራት ሰዓት)",
      20 to "20:00 - 22:00 (ምሽት)"
    )

    val points = mutableListOf<TrendPoint>()

    for ((hourStart, slotName) in timeSlots) {
      val slotOrders = todayOrders.filter { order ->
        val cal = Calendar.getInstance().apply { timeInMillis = order.timestamp }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        hour in hourStart until (hourStart + 2)
      }

      val totalRev = slotOrders.sumOf { it.total }
      val dineInOrders = slotOrders.filter { !it.isTakeaway }
      val takeawayOrders = slotOrders.filter { it.isTakeaway }

      val dineInRev = dineInOrders.sumOf { it.total }
      val takeawayRev = takeawayOrders.sumOf { it.total }
      val takeawayFees = takeawayOrders.sumOf { it.takeawayFee }
      val count = slotOrders.size
      val avgVal = if (count > 0) totalRev / count else 0.0

      points.add(
        TrendPoint(
          id = "hour_$hourStart",
          label = slotName,
          shortLabel = "${hourStart}:00",
          fullDate = "Today, $slotName",
          totalRevenue = totalRev,
          dineInRevenue = dineInRev,
          takeawayRevenue = takeawayRev,
          takeawayFees = takeawayFees,
          ordersCount = count,
          dineInCount = dineInOrders.size,
          takeawayCount = takeawayOrders.size,
          avgOrderValue = avgVal
        )
      )
    }

    return points
  }

  /**
   * Daily trend for the exact current calendar month (1st of month -> end of today).
   */
  fun calculateCurrentMonthTrend(
    orders: List<CafeOrder>,
    nowMillis: Long = System.currentTimeMillis()
  ): List<TrendPoint> {
    val verifiedOrders = orders.filter(::isRevenueEligible)
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val year = nowCal.get(Calendar.YEAR)
    val month = nowCal.get(Calendar.MONTH)
    val todayDayOfMonth = nowCal.get(Calendar.DAY_OF_MONTH)

    val points = mutableListOf<TrendPoint>()
    for (day in 1..todayDayOfMonth) {
      val dayCal = Calendar.getInstance().apply {
        set(year, month, day, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }
      val startMillis = dayCal.timeInMillis
      dayCal.set(Calendar.HOUR_OF_DAY, 23)
      dayCal.set(Calendar.MINUTE, 59)
      dayCal.set(Calendar.SECOND, 59)
      dayCal.set(Calendar.MILLISECOND, 999)
      val endMillis = dayCal.timeInMillis

      val date = Date(startMillis)
      val shortLabel = if (day == todayDayOfMonth) "Today" else "$day"
      val label = if (day == todayDayOfMonth) {
        "Today (${monthDayFormat.format(date)})"
      } else {
        "${dayFormat.format(date)} ${monthDayFormat.format(date)}"
      }
      val dayOrders = verifiedOrders.filter { it.timestamp in startMillis..endMillis }
      val totalRev = dayOrders.sumOf { it.total }
      val dineInOrders = dayOrders.filter { !it.isTakeaway }
      val takeawayOrders = dayOrders.filter { it.isTakeaway }
      val count = dayOrders.size

      points.add(
        TrendPoint(
          id = "cal_day_$day",
          label = label,
          shortLabel = shortLabel,
          fullDate = fullDateFormat.format(date),
          totalRevenue = totalRev,
          dineInRevenue = dineInOrders.sumOf { it.total },
          takeawayRevenue = takeawayOrders.sumOf { it.total },
          takeawayFees = takeawayOrders.sumOf { it.takeawayFee },
          ordersCount = count,
          dineInCount = dineInOrders.size,
          takeawayCount = takeawayOrders.size,
          avgOrderValue = if (count > 0) totalRev / count else 0.0
        )
      )
    }
    return points
  }

  /**
   * Monthly trend for the exact current calendar year (Jan -> current month).
   */
  fun calculateCurrentYearTrend(
    orders: List<CafeOrder>,
    nowMillis: Long = System.currentTimeMillis()
  ): List<TrendPoint> {
    val verifiedOrders = orders.filter(::isRevenueEligible)
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val year = nowCal.get(Calendar.YEAR)
    val currentMonth = nowCal.get(Calendar.MONTH)
    val todayEndMillis = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, 23)
      set(Calendar.MINUTE, 59)
      set(Calendar.SECOND, 59)
      set(Calendar.MILLISECOND, 999)
    }.timeInMillis

    val points = mutableListOf<TrendPoint>()
    for (m in Calendar.JANUARY..currentMonth) {
      val monthCal = Calendar.getInstance().apply {
        set(year, m, 1, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }
      val startMillis = monthCal.timeInMillis
      val maxDay = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
      monthCal.set(Calendar.DAY_OF_MONTH, maxDay)
      monthCal.set(Calendar.HOUR_OF_DAY, 23)
      monthCal.set(Calendar.MINUTE, 59)
      monthCal.set(Calendar.SECOND, 59)
      monthCal.set(Calendar.MILLISECOND, 999)
      val endMillis = minOf(monthCal.timeInMillis, todayEndMillis)

      val date = Date(startMillis)
      val shortLabel = monthShortFormat.format(date)
      val label = monthYearFormat.format(date)
      val monthOrders = verifiedOrders.filter { it.timestamp in startMillis..endMillis }
      val totalRev = monthOrders.sumOf { it.total }
      val dineInOrders = monthOrders.filter { !it.isTakeaway }
      val takeawayOrders = monthOrders.filter { it.isTakeaway }
      val count = monthOrders.size

      points.add(
        TrendPoint(
          id = "cal_month_${year}_$m",
          label = label,
          shortLabel = shortLabel,
          fullDate = if (m == currentMonth) "$label (Month to Date)" else label,
          totalRevenue = totalRev,
          dineInRevenue = dineInOrders.sumOf { it.total },
          takeawayRevenue = takeawayOrders.sumOf { it.total },
          takeawayFees = takeawayOrders.sumOf { it.takeawayFee },
          ordersCount = count,
          dineInCount = dineInOrders.size,
          takeawayCount = takeawayOrders.size,
          avgOrderValue = if (count > 0) totalRev / count else 0.0
        )
      )
    }
    return points
  }

  /**
   * Computes executive KPI summary across the selected points.
   */
  fun calculateSummary(points: List<TrendPoint>, allOrders: List<CafeOrder>): RevenueDashboardSummary {
    val totalRevenue = points.sumOf { it.totalRevenue }
    val totalOrders = points.sumOf { it.ordersCount }
    val avgOrderValue = if (totalOrders > 0) totalRevenue / totalOrders else 0.0

    val takeawayRevenue = points.sumOf { it.takeawayRevenue }
    val takeawayFees = points.sumOf { it.takeawayFees }
    val takeawayOrdersCount = points.sumOf { it.takeawayCount }

    val dineInRevenue = points.sumOf { it.dineInRevenue }
    val dineInOrdersCount = points.sumOf { it.dineInCount }

    val peakPoint = points.maxByOrNull { it.totalRevenue }
    val peakLabel = peakPoint?.label ?: "N/A"
    val peakRevenue = peakPoint?.totalRevenue ?: 0.0

    // Compare first half vs second half for growth
    val growthRate = if (points.size >= 4) {
      val mid = points.size / 2
      val firstHalf = points.take(mid).sumOf { it.totalRevenue }
      val secondHalf = points.drop(mid).sumOf { it.totalRevenue }
      if (firstHalf > 0) {
        ((secondHalf - firstHalf) / firstHalf) * 100.0
      } else if (secondHalf > 0) {
        100.0
      } else {
        0.0
      }
    } else null

    return RevenueDashboardSummary(
      totalRevenue = totalRevenue,
      totalOrders = totalOrders,
      avgOrderValue = avgOrderValue,
      takeawayRevenue = takeawayRevenue,
      takeawayFees = takeawayFees,
      takeawayOrdersCount = takeawayOrdersCount,
      dineInRevenue = dineInRevenue,
      dineInOrdersCount = dineInOrdersCount,
      peakPeriodLabel = peakLabel,
      peakPeriodRevenue = peakRevenue,
      growthRatePercent = growthRate
    )
  }

  /**
   * Computes category sales distribution for D3/Recharts pie/donut rendering.
   */
  fun calculateCategoryDistribution(orders: List<CafeOrder>): List<CategoryBreakdownSlice> {
    val verifiedOrders = orders.filter(::isRevenueEligible)
    var coffeeRev = 0.0
    var coffeeCount = 0
    var foodRev = 0.0
    var foodCount = 0
    var juiceRev = 0.0
    var juiceCount = 0
    var pastryRev = 0.0
    var pastryCount = 0

    verifiedOrders.forEach { order ->
      order.items.forEach { item ->
        val n = item.name.lowercase()
        val total = item.unitPrice * item.quantity
        when {
          n.contains("coffee") || n.contains("buna") || n.contains("tea") || n.contains("shai") || n.contains("espresso") || n.contains("macchiato") -> {
            coffeeRev += total
            coffeeCount += item.quantity
          }
          n.contains("wat") || n.contains("tibs") || n.contains("injera") || n.contains("kitfo") || n.contains("firfir") || n.contains("platter") || n.contains("shiro") -> {
            foodRev += total
            foodCount += item.quantity
          }
          n.contains("juice") || n.contains("spris") || n.contains("smoothie") || n.contains("mango") || n.contains("avocado") -> {
            juiceRev += total
            juiceCount += item.quantity
          }
          else -> {
            pastryRev += total
            pastryCount += item.quantity
          }
        }
      }
    }

    val grandTotal = (coffeeRev + foodRev + juiceRev + pastryRev).coerceAtLeast(1.0)

    val slices = mutableListOf<CategoryBreakdownSlice>()
    if (coffeeRev > 0) {
      slices.add(
        CategoryBreakdownSlice(
          id = "coffee",
          label = "Buna & Coffee",
          amharicLabel = "ቡናና ሙቅ መጠጦች",
          revenue = coffeeRev,
          percentage = ((coffeeRev / grandTotal) * 100f).toFloat(),
          itemsCount = coffeeCount,
          colorHex = 0xFFD97706 // Caramel Amber
        )
      )
    }
    if (foodRev > 0) {
      slices.add(
        CategoryBreakdownSlice(
          id = "food",
          label = "Traditional Food",
          amharicLabel = "ባህላዊ ምግቦች",
          revenue = foodRev,
          percentage = ((foodRev / grandTotal) * 100f).toFloat(),
          itemsCount = foodCount,
          colorHex = 0xFFE25822 // Terracotta
        )
      )
    }
    if (juiceRev > 0) {
      slices.add(
        CategoryBreakdownSlice(
          id = "juice",
          label = "Fresh Juices",
          amharicLabel = "የተፈጥሮ ጁስ",
          revenue = juiceRev,
          percentage = ((juiceRev / grandTotal) * 100f).toFloat(),
          itemsCount = juiceCount,
          colorHex = 0xFF10B981 // Emerald Green
        )
      )
    }
    if (pastryRev > 0) {
      slices.add(
        CategoryBreakdownSlice(
          id = "pastry",
          label = "Pastries & Snacks",
          amharicLabel = "መክሰስና ኬኮች",
          revenue = pastryRev,
          percentage = ((pastryRev / grandTotal) * 100f).toFloat(),
          itemsCount = pastryCount,
          colorHex = 0xFF8B5CF6 // Royal Purple
        )
      )
    }
    return slices
  }
}
