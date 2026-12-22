package com.example.analytics

import com.example.model.CafeOrder
import com.example.model.InventoryItem
import com.example.model.MenuItem
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.RecipeItem
import com.example.model.WaiterProfile
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class ReportRangePreset(
  val titleAm: String,
  val titleEn: String
) {
  DAILY("ዕለታዊ", "Daily"),
  MONTHLY("ወርሃዊ", "Monthly"),
  YEARLY("ዓመታዊ", "Yearly"),
  CUSTOM("ከዚህ እስከዚህ", "Date Range")
}

enum class MenuSortMode(val titleAm: String, val titleEn: String) {
  QUANTITY("ብዛት", "Qty"),
  REVENUE("ገቢ", "Revenue"),
  PROFIT("ትርፍ", "Profit")
}

data class ReportDateBounds(
  val startMillis: Long,
  val endMillis: Long,
  val labelAm: String,
  val labelEn: String
)

data class ReportBreakdownRow(
  val key: String,
  val label: String,
  val subLabel: String = "",
  val ordersCount: Int,
  val revenue: Double,
  val cost: Double,
  val profit: Double,
  val marginPercent: Double
)

data class PaymentSplitRow(
  val method: PaymentMethod?,
  val labelAm: String,
  val labelEn: String,
  val ordersCount: Int,
  val revenue: Double,
  val profit: Double,
  val sharePercent: Double
)

data class ServiceTypeSplit(
  val dineInOrders: Int,
  val dineInRevenue: Double,
  val dineInProfit: Double,
  val takeawayOrders: Int,
  val takeawayRevenue: Double,
  val takeawayProfit: Double,
  val takeawayFees: Double
)

data class PeakBucket(
  val key: String,
  val labelAm: String,
  val labelEn: String,
  val ordersCount: Int,
  val revenue: Double,
  val sharePercent: Double
)

data class TransactionReportRow(
  val order: CafeOrder,
  val formattedDateTime: String,
  val dateOnly: String,
  val timeOnly: String,
  val serviceTypeAm: String,
  val serviceTypeEn: String,
  val paymentMethod: PaymentMethod?,
  val paymentLabelAm: String,
  val paymentLabelEn: String,
  val saleTotal: Double,
  val costTotal: Double,
  val profitTotal: Double,
  val marginPercent: Double,
  val isVerifiedOrPaid: Boolean
)

data class WaiterReportRow(
  val name: String,
  val ordersCount: Int,
  val dineInCount: Int,
  val takeawayCount: Int,
  val revenue: Double,
  val cost: Double,
  val profit: Double,
  val averageOrderValue: Double,
  val sharePercent: Double
)

data class MenuReportRow(
  val menuItemId: String,
  val name: String,
  val category: String,
  val quantitySold: Int,
  val revenue: Double,
  val cost: Double,
  val profit: Double,
  val marginPercent: Double,
  val revenueSharePercent: Double
)

data class StockUsageReportRow(
  val itemName: String,
  val quantityUsed: Double,
  val unit: String,
  val unitCost: Double,
  val estimatedUsageCost: Double,
  val remainingStock: Double?,
  val lowStockThreshold: Double?,
  val isLowStock: Boolean,
  val isOutOfStock: Boolean,
  val linkedOrderCount: Int
)

data class FullReportSnapshot(
  val preset: ReportRangePreset,
  val bounds: ReportDateBounds,
  val breakdownTitleAm: String,
  val breakdownTitleEn: String,
  val generatedAt: String,
  val totalOrdersInRange: Int,
  val verifiedOrdersCount: Int,
  val totalRevenue: Double,
  val totalCost: Double,
  val totalProfit: Double,
  val profitMarginPercent: Double,
  val averageOrderValue: Double,
  val averageOrderProfit: Double,
  val periodRows: List<ReportBreakdownRow>,
  val paymentSplit: List<PaymentSplitRow>,
  val serviceTypeSplit: ServiceTypeSplit,
  val peakHours: List<PeakBucket>,
  val busiestDays: List<PeakBucket>,
  val transactions: List<TransactionReportRow>,
  val waiterRows: List<WaiterReportRow>,
  val menuRows: List<MenuReportRow>,
  val stockUsageRows: List<StockUsageReportRow>,
  val unlinkedSoldMenuCount: Int
) {
  val totalStockUsageCost: Double get() = stockUsageRows.sumOf { it.estimatedUsageCost }
  val topPeakHour: PeakBucket? get() = peakHours.maxByOrNull { it.revenue }?.takeIf { it.ordersCount > 0 }
  val topBusiestDay: PeakBucket? get() = busiestDays.maxByOrNull { it.revenue }?.takeIf { it.ordersCount > 0 }
}

object ReportsCenterEngine {

  private val shortDateFormat get() = SimpleDateFormat("MMM d, yyyy", Locale.US)
  private val dayMonthFormat get() = SimpleDateFormat("MMM d", Locale.US)
  private val dayShortFormat get() = SimpleDateFormat("EEE", Locale.US)
  private val monthYearFormat get() = SimpleDateFormat("MMM yyyy", Locale.US)
  private val dateTimeFormat get() = SimpleDateFormat("MMM d, HH:mm", Locale.US)
  private val timeOnlyFormat get() = SimpleDateFormat("HH:mm", Locale.US)
  private val generatedFormat get() = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US)

  fun startOfDay(millis: Long): Long {
    return Calendar.getInstance().apply {
      timeInMillis = millis
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }

  fun endOfDay(millis: Long): Long {
    return Calendar.getInstance().apply {
      timeInMillis = millis
      set(Calendar.HOUR_OF_DAY, 23)
      set(Calendar.MINUTE, 59)
      set(Calendar.SECOND, 59)
      set(Calendar.MILLISECOND, 999)
    }.timeInMillis
  }

  /**
   * Computes inclusive local-timezone bounds for a selected preset or custom calendar range.
   */
  fun computeBounds(
    preset: ReportRangePreset,
    nowMillis: Long = System.currentTimeMillis(),
    customStartMillis: Long? = null,
    customEndMillis: Long? = null
  ): ReportDateBounds {
    val todayStart = startOfDay(nowMillis)
    val todayEnd = endOfDay(nowMillis)

    return when (preset) {
      ReportRangePreset.DAILY -> {
        val dateStr = shortDateFormat.format(Date(todayStart))
        ReportDateBounds(
          startMillis = todayStart,
          endMillis = todayEnd,
          labelAm = "ዛሬ • $dateStr",
          labelEn = "Today ($dateStr)"
        )
      }
      ReportRangePreset.MONTHLY -> {
        val monthStart = Calendar.getInstance().apply {
          timeInMillis = nowMillis
          set(Calendar.DAY_OF_MONTH, 1)
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val monthLabel = monthYearFormat.format(Date(monthStart))
        ReportDateBounds(
          startMillis = monthStart,
          endMillis = todayEnd,
          labelAm = "ወርሃዊ • $monthLabel",
          labelEn = "$monthLabel (${dayMonthFormat.format(Date(monthStart))} – ${dayMonthFormat.format(Date(todayEnd))})"
        )
      }
      ReportRangePreset.YEARLY -> {
        val cal = Calendar.getInstance().apply {
          timeInMillis = nowMillis
          set(Calendar.DAY_OF_YEAR, 1)
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        val yearStr = cal.get(Calendar.YEAR).toString()
        ReportDateBounds(
          startMillis = cal.timeInMillis,
          endMillis = todayEnd,
          labelAm = "ዓመታዊ • $yearStr",
          labelEn = "Year $yearStr"
        )
      }
      ReportRangePreset.CUSTOM -> {
        val rawStart = customStartMillis ?: todayStart
        val rawEnd = customEndMillis ?: rawStart
        val orderedStart = minOf(rawStart, rawEnd)
        val orderedEnd = maxOf(rawStart, rawEnd)
        val normStart = startOfDay(orderedStart)
        val normEnd = endOfDay(orderedEnd)
        val startStr = shortDateFormat.format(Date(normStart))
        val endStr = shortDateFormat.format(Date(normEnd))
        val label = if (startStr == endStr) startStr else "$startStr – $endStr"
        ReportDateBounds(
          startMillis = normStart,
          endMillis = normEnd,
          labelAm = "የተመረጠ ቀን • $label",
          labelEn = label
        )
      }
    }
  }

  /**
   * Builds one unified report snapshot consumed by all Reports Center tabs, PDF export, and CSV export.
   */
  fun buildReportSnapshot(
    preset: ReportRangePreset,
    bounds: ReportDateBounds,
    orders: List<CafeOrder>,
    waiters: List<WaiterProfile>,
    menuItems: List<MenuItem>,
    recipes: List<RecipeItem>,
    inventory: List<InventoryItem>
  ): FullReportSnapshot {
    val menuById = menuItems.associateBy { it.id }
    val menuByName = menuItems.associateBy { it.name.trim().lowercase(Locale.ROOT) }
    val invByName = inventory.associateBy { it.itemName.trim().lowercase(Locale.ROOT) }
    val recipesByMenuId = recipes.groupBy { it.menuItemId }

    fun resolveItemUnitCost(itemName: String, menuItemId: String, unitPrice: Double, explicitUnitCost: Double): Double {
      if (explicitUnitCost > 0.0) return explicitUnitCost
      return menuById[menuItemId]?.costPrice
        ?: menuByName[itemName.trim().lowercase(Locale.ROOT)]?.costPrice
        ?: (unitPrice * 0.45)
    }

    fun resolveOrderCost(order: CafeOrder): Double {
      if (order.cogs > 0.0) return order.cogs
      return order.items.sumOf { item ->
        resolveItemUnitCost(item.name, item.menuItemId, item.unitPrice, item.unitCost) * item.quantity
      }
    }

    fun resolveOrderProfit(order: CafeOrder): Double {
      if (order.netProfit != 0.0) return order.netProfit
      return (order.total - resolveOrderCost(order)).coerceAtLeast(0.0)
    }

    fun resolveCategory(itemName: String, menuItemId: String): String {
      val found = menuById[menuItemId]?.category ?: menuByName[itemName.trim().lowercase(Locale.ROOT)]?.category
      if (!found.isNullOrBlank()) return found
      val lower = itemName.lowercase(Locale.ROOT)
      return when {
        lower.contains("coffee") || lower.contains("buna") || lower.contains("ቡና") ||
          lower.contains("tea") || lower.contains("ሻይ") || lower.contains("macchiato") ||
          lower.contains("ማኪያቶ") || lower.contains("espresso") || lower.contains("milk") -> "ትኩስ መጠጦች"
        lower.contains("juice") || lower.contains("ጁስ") || lower.contains("water") ||
          lower.contains("ውሃ") || lower.contains("drink") || lower.contains("ለስላሳ") -> "ጁስ እና ለስላሳ"
        lower.contains("fish") || lower.contains("አሳ") || lower.contains("ዓሳ") -> "የዓሳ ምግቦች"
        lower.contains("egg") || lower.contains("firfir") || lower.contains("ፍርፍር") ||
          lower.contains("chechebsa") || lower.contains("ጨጨብሳ") || lower.contains("cake") ||
          lower.contains("ኬክ") -> "ቁርስ እና ፈጣን ምግብ"
        else -> "ዋና ምግቦች"
      }
    }

    val windowOrders = orders
      .filter { it.timestamp in bounds.startMillis..bounds.endMillis }
      .sortedByDescending { it.timestamp }
    val verifiedOrders = windowOrders.filter { it.cashierVerified || it.paymentStatus == PaymentStatus.PAID }

    val totalRevenue = verifiedOrders.sumOf { it.total }
    val totalCost = verifiedOrders.sumOf { resolveOrderCost(it) }
    val totalProfit = verifiedOrders.sumOf { resolveOrderProfit(it) }
    val profitMarginPercent = if (totalRevenue > 0.0) (totalProfit / totalRevenue) * 100.0 else 0.0
    val aov = if (verifiedOrders.isNotEmpty()) totalRevenue / verifiedOrders.size else 0.0
    val aop = if (verifiedOrders.isNotEmpty()) totalProfit / verifiedOrders.size else 0.0

    // 1. Period breakdown (hourly for single day, daily for <= 62 days, monthly for larger / yearly)
    val spanDays = ((bounds.endMillis - bounds.startMillis) / 86_400_000L).toInt() + 1
    val breakdownTitleAm: String
    val breakdownTitleEn: String
    val periodRows: List<ReportBreakdownRow> = when {
      preset == ReportRangePreset.YEARLY || spanDays > 62 -> {
        breakdownTitleAm = "ወርሃዊ ማጠቃለያ"
        breakdownTitleEn = "Monthly Breakdown"
        buildMonthlyBreakdown(verifiedOrders, bounds, ::resolveOrderCost, ::resolveOrderProfit)
      }
      preset == ReportRangePreset.DAILY || spanDays <= 1 -> {
        breakdownTitleAm = "የሰዓት ማጠቃለያ"
        breakdownTitleEn = "Hourly Breakdown"
        buildHourlyBreakdown(verifiedOrders, ::resolveOrderCost, ::resolveOrderProfit)
      }
      else -> {
        breakdownTitleAm = "ዕለታዊ ማጠቃለያ"
        breakdownTitleEn = "Daily Breakdown"
        buildDailyBreakdown(verifiedOrders, bounds, ::resolveOrderCost, ::resolveOrderProfit)
      }
    }

    // 2. Payment split (Cash, Telebirr, CBE Birr, Unspecified if any)
    val cashOrders = verifiedOrders.filter { (it.cashierVerificationMethod ?: it.paymentMethod) == PaymentMethod.CASH }
    val telebirrOrders = verifiedOrders.filter { (it.cashierVerificationMethod ?: it.paymentMethod) == PaymentMethod.TELEBIRR }
    val cbeOrders = verifiedOrders.filter { (it.cashierVerificationMethod ?: it.paymentMethod) == PaymentMethod.CBE_BIRR }
    val otherOrders = verifiedOrders.filter { (it.cashierVerificationMethod ?: it.paymentMethod) == null }

    val paymentSplit = buildList {
      add(makePaymentRow(PaymentMethod.CASH, "ጥሬ ገንዘብ", "Cash", cashOrders, totalRevenue, ::resolveOrderProfit))
      add(makePaymentRow(PaymentMethod.TELEBIRR, "ቴሌብር", "Telebirr", telebirrOrders, totalRevenue, ::resolveOrderProfit))
      add(makePaymentRow(PaymentMethod.CBE_BIRR, "ሲቢኢ ብር", "CBE Birr", cbeOrders, totalRevenue, ::resolveOrderProfit))
      if (otherOrders.isNotEmpty()) {
        add(makePaymentRow(null, "ሌላ / ያልተገለጸ", "Other", otherOrders, totalRevenue, ::resolveOrderProfit))
      }
    }

    // 3. Dine-in vs Takeaway & fee revenue
    val dineIn = verifiedOrders.filter { !it.isTakeaway }
    val takeaway = verifiedOrders.filter { it.isTakeaway }
    val serviceTypeSplit = ServiceTypeSplit(
      dineInOrders = dineIn.size,
      dineInRevenue = dineIn.sumOf { it.total },
      dineInProfit = dineIn.sumOf { resolveOrderProfit(it) },
      takeawayOrders = takeaway.size,
      takeawayRevenue = takeaway.sumOf { it.total },
      takeawayProfit = takeaway.sumOf { resolveOrderProfit(it) },
      takeawayFees = takeaway.sumOf { it.takeawayFee }
    )

    // 4. Peak hours & busiest days of week
    val hourBuckets = mutableMapOf<Int, MutableList<CafeOrder>>()
    val dowBuckets = mutableMapOf<Int, MutableList<CafeOrder>>()
    val cal = Calendar.getInstance()
    verifiedOrders.forEach { order ->
      cal.timeInMillis = order.timestamp
      val hour = cal.get(Calendar.HOUR_OF_DAY)
      val dow = cal.get(Calendar.DAY_OF_WEEK)
      hourBuckets.getOrPut(hour) { mutableListOf() }.add(order)
      dowBuckets.getOrPut(dow) { mutableListOf() }.add(order)
    }

    val peakHours = hourBuckets.entries
      .sortedByDescending { entry -> entry.value.sumOf { it.total } }
      .take(8)
      .map { (hour, list) ->
        val rev = list.sumOf { it.total }
        val hLabel = String.format(Locale.US, "%02d:00", hour)
        PeakBucket(
          key = "h_$hour",
          labelAm = "$hLabel – ${String.format(Locale.US, "%02d:59", hour)}",
          labelEn = formatHourRange12h(hour),
          ordersCount = list.size,
          revenue = rev,
          sharePercent = if (totalRevenue > 0.0) (rev / totalRevenue) * 100.0 else 0.0
        )
      }

    val dayOrder = listOf(
      Calendar.MONDAY to ("ሰኞ" to "Mon"),
      Calendar.TUESDAY to ("ማክሰኞ" to "Tue"),
      Calendar.WEDNESDAY to ("ረቡዕ" to "Wed"),
      Calendar.THURSDAY to ("ሐሙስ" to "Thu"),
      Calendar.FRIDAY to ("አርብ" to "Fri"),
      Calendar.SATURDAY to ("ቅዳሜ" to "Sat"),
      Calendar.SUNDAY to ("እሁድ" to "Sun")
    )
    val busiestDays = dayOrder.map { (dow, names) ->
      val list = dowBuckets[dow].orEmpty()
      val rev = list.sumOf { it.total }
      PeakBucket(
        key = "d_$dow",
        labelAm = names.first,
        labelEn = names.second,
        ordersCount = list.size,
        revenue = rev,
        sharePercent = if (totalRevenue > 0.0) (rev / totalRevenue) * 100.0 else 0.0
      )
    }

    // 5. All transactions in the window (for transparency, with clear verified badge)
    val transactions = windowOrders.map { order ->
      val sale = order.total
      val cost = resolveOrderCost(order)
      val profit = resolveOrderProfit(order)
      val margin = if (sale > 0.0) (profit / sale) * 100.0 else 0.0
      val method = order.cashierVerificationMethod ?: order.paymentMethod
      val payAm = when (method) {
        PaymentMethod.CASH -> "ጥሬ ገንዘብ"
        PaymentMethod.TELEBIRR -> "ቴሌብር"
        PaymentMethod.CBE_BIRR -> "ሲቢኢ ብር"
        null -> "ያልተከፈለ"
      }
      val payEn = when (method) {
        PaymentMethod.CASH -> "Cash"
        PaymentMethod.TELEBIRR -> "Telebirr"
        PaymentMethod.CBE_BIRR -> "CBE Birr"
        null -> "Pending"
      }
      val dt = Date(order.timestamp)
      TransactionReportRow(
        order = order,
        formattedDateTime = dateTimeFormat.format(dt),
        dateOnly = shortDateFormat.format(dt),
        timeOnly = timeOnlyFormat.format(dt),
        serviceTypeAm = if (order.isTakeaway) "መውሰጃ" else "ውስጥ",
        serviceTypeEn = if (order.isTakeaway) "Takeaway" else "Dine-in",
        paymentMethod = method,
        paymentLabelAm = payAm,
        paymentLabelEn = payEn,
        saleTotal = sale,
        costTotal = cost,
        profitTotal = profit,
        marginPercent = margin,
        isVerifiedOrPaid = order.cashierVerified || order.paymentStatus == PaymentStatus.PAID
      )
    }

    // 6. Waiter performance rankings
    val waiterNames = linkedSetOf<String>()
    waiters.forEach { if (it.name.isNotBlank()) waiterNames.add(it.name.trim()) }
    verifiedOrders.forEach { order ->
      val wName = order.waiterName.trim()
      if (wName.isNotBlank() && waiterNames.none { it.equals(wName, ignoreCase = true) }) {
        waiterNames.add(wName)
      }
    }
    val waiterRows = waiterNames.mapNotNull { wName ->
      val wOrders = verifiedOrders.filter { it.waiterName.trim().equals(wName, ignoreCase = true) }
      if (wOrders.isEmpty() && waiters.none { it.name.trim().equals(wName, ignoreCase = true) }) return@mapNotNull null
      val rev = wOrders.sumOf { it.total }
      val cost = wOrders.sumOf { resolveOrderCost(it) }
      val profit = wOrders.sumOf { resolveOrderProfit(it) }
      WaiterReportRow(
        name = wName,
        ordersCount = wOrders.size,
        dineInCount = wOrders.count { !it.isTakeaway },
        takeawayCount = wOrders.count { it.isTakeaway },
        revenue = rev,
        cost = cost,
        profit = profit,
        averageOrderValue = if (wOrders.isNotEmpty()) rev / wOrders.size else 0.0,
        sharePercent = if (totalRevenue > 0.0) (rev / totalRevenue) * 100.0 else 0.0
      )
    }.sortedWith(compareByDescending<WaiterReportRow> { it.revenue }.thenByDescending { it.ordersCount })

    // 7. Best-selling menu items (all sold items in range)
    data class MenuAcc(
      val id: String,
      val name: String,
      val category: String,
      var qty: Int = 0,
      var rev: Double = 0.0,
      var cost: Double = 0.0
    )
    val menuAccMap = linkedMapOf<String, MenuAcc>()
    val unlinkedMenuKeys = mutableSetOf<String>()

    // 8. Most-used inventory stock derived from linked Preparation Matrix recipes
    data class StockAcc(
      val displayName: String,
      var qtyUsed: Double = 0.0,
      val orderIds: MutableSet<String> = mutableSetOf()
    )
    val stockAccMap = linkedMapOf<String, StockAcc>()

    verifiedOrders.forEach { order ->
      order.items.forEach { item ->
        val menuKey = item.menuItemId.ifBlank { item.name.trim().lowercase(Locale.ROOT) }
        val unitCost = resolveItemUnitCost(item.name, item.menuItemId, item.unitPrice, item.unitCost)
        val cat = resolveCategory(item.name, item.menuItemId)
        val acc = menuAccMap.getOrPut(menuKey) { MenuAcc(id = item.menuItemId, name = item.name, category = cat) }
        acc.qty += item.quantity
        acc.rev += item.unitPrice * item.quantity
        acc.cost += unitCost * item.quantity

        val matchedRecipes = recipesByMenuId[item.menuItemId].orEmpty()
          .ifEmpty {
            val byNameId = menuByName[item.name.trim().lowercase(Locale.ROOT)]?.id
            if (byNameId != null) recipesByMenuId[byNameId].orEmpty() else emptyList()
          }
        if (matchedRecipes.isEmpty()) {
          unlinkedMenuKeys.add(menuKey)
        } else {
          matchedRecipes.forEach { rec ->
            val ingKey = rec.inventoryItemName.trim().lowercase(Locale.ROOT)
            val display = invByName[ingKey]?.itemName ?: rec.inventoryItemName.trim()
            val sAcc = stockAccMap.getOrPut(ingKey) { StockAcc(displayName = display) }
            sAcc.qtyUsed += rec.quantityNeeded * item.quantity
            sAcc.orderIds.add(order.id)
          }
        }
      }
    }

    val menuRows = menuAccMap.values.map { acc ->
      val profit = (acc.rev - acc.cost).coerceAtLeast(0.0)
      MenuReportRow(
        menuItemId = acc.id,
        name = acc.name,
        category = acc.category,
        quantitySold = acc.qty,
        revenue = acc.rev,
        cost = acc.cost,
        profit = profit,
        marginPercent = if (acc.rev > 0.0) (profit / acc.rev) * 100.0 else 0.0,
        revenueSharePercent = if (totalRevenue > 0.0) (acc.rev / totalRevenue) * 100.0 else 0.0
      )
    }.sortedWith(compareByDescending<MenuReportRow> { it.quantitySold }.thenByDescending { it.revenue })

    val stockUsageRows = stockAccMap.entries.map { (ingKey, acc) ->
      val invItem = invByName[ingKey]
      val unitCost = invItem?.unitCost ?: 0.0
      StockUsageReportRow(
        itemName = acc.displayName,
        quantityUsed = acc.qtyUsed,
        unit = invItem?.unit ?: "units",
        unitCost = unitCost,
        estimatedUsageCost = acc.qtyUsed * unitCost,
        remainingStock = invItem?.currentStock,
        lowStockThreshold = invItem?.lowStockThreshold,
        isLowStock = invItem?.isLowStock ?: false,
        isOutOfStock = invItem?.isOutOfStock ?: false,
        linkedOrderCount = acc.orderIds.size
      )
    }.sortedWith(compareByDescending<StockUsageReportRow> { it.estimatedUsageCost }.thenByDescending { it.quantityUsed })

    return FullReportSnapshot(
      preset = preset,
      bounds = bounds,
      breakdownTitleAm = breakdownTitleAm,
      breakdownTitleEn = breakdownTitleEn,
      generatedAt = generatedFormat.format(Date()),
      totalOrdersInRange = windowOrders.size,
      verifiedOrdersCount = verifiedOrders.size,
      totalRevenue = totalRevenue,
      totalCost = totalCost,
      totalProfit = totalProfit,
      profitMarginPercent = profitMarginPercent,
      averageOrderValue = aov,
      averageOrderProfit = aop,
      periodRows = periodRows,
      paymentSplit = paymentSplit,
      serviceTypeSplit = serviceTypeSplit,
      peakHours = peakHours,
      busiestDays = busiestDays,
      transactions = transactions,
      waiterRows = waiterRows,
      menuRows = menuRows,
      stockUsageRows = stockUsageRows,
      unlinkedSoldMenuCount = unlinkedMenuKeys.size
    )
  }

  private fun makePaymentRow(
    method: PaymentMethod?,
    labelAm: String,
    labelEn: String,
    orders: List<CafeOrder>,
    totalRevenue: Double,
    resolveProfit: (CafeOrder) -> Double
  ): PaymentSplitRow {
    val rev = orders.sumOf { it.total }
    return PaymentSplitRow(
      method = method,
      labelAm = labelAm,
      labelEn = labelEn,
      ordersCount = orders.size,
      revenue = rev,
      profit = orders.sumOf { resolveProfit(it) },
      sharePercent = if (totalRevenue > 0.0) (rev / totalRevenue) * 100.0 else 0.0
    )
  }

  private fun buildHourlyBreakdown(
    orders: List<CafeOrder>,
    resolveCost: (CafeOrder) -> Double,
    resolveProfit: (CafeOrder) -> Double
  ): List<ReportBreakdownRow> {
    if (orders.isEmpty()) return emptyList()
    val cal = Calendar.getInstance()
    val grouped = orders.groupBy {
      cal.timeInMillis = it.timestamp
      cal.get(Calendar.HOUR_OF_DAY)
    }
    return grouped.keys.sorted().map { hour ->
      val list = grouped[hour].orEmpty()
      val rev = list.sumOf { it.total }
      val cost = list.sumOf { resolveCost(it) }
      val profit = list.sumOf { resolveProfit(it) }
      ReportBreakdownRow(
        key = "hr_$hour",
        label = String.format(Locale.US, "%02d:00", hour),
        subLabel = formatHourRange12h(hour),
        ordersCount = list.size,
        revenue = rev,
        cost = cost,
        profit = profit,
        marginPercent = if (rev > 0.0) (profit / rev) * 100.0 else 0.0
      )
    }
  }

  private fun buildDailyBreakdown(
    orders: List<CafeOrder>,
    bounds: ReportDateBounds,
    resolveCost: (CafeOrder) -> Double,
    resolveProfit: (CafeOrder) -> Double
  ): List<ReportBreakdownRow> {
    val dayKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val grouped = orders.groupBy { dayKeyFmt.format(Date(it.timestamp)) }
    val cal = Calendar.getInstance().apply { timeInMillis = bounds.startMillis }
    val endCal = Calendar.getInstance().apply { timeInMillis = bounds.endMillis }
    val rows = mutableListOf<ReportBreakdownRow>()
    while (cal.timeInMillis <= endCal.timeInMillis) {
      val dt = cal.time
      val key = dayKeyFmt.format(dt)
      val list = grouped[key].orEmpty()
      val rev = list.sumOf { it.total }
      val cost = list.sumOf { resolveCost(it) }
      val profit = list.sumOf { resolveProfit(it) }
      if (list.isNotEmpty() || abs(endCal.timeInMillis - bounds.startMillis) <= 31L * 86_400_000L) {
        rows.add(
          ReportBreakdownRow(
            key = key,
            label = dayMonthFormat.format(dt),
            subLabel = dayShortFormat.format(dt),
            ordersCount = list.size,
            revenue = rev,
            cost = cost,
            profit = profit,
            marginPercent = if (rev > 0.0) (profit / rev) * 100.0 else 0.0
          )
        )
      }
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return rows.sortedByDescending { it.key }
  }

  private fun buildMonthlyBreakdown(
    orders: List<CafeOrder>,
    bounds: ReportDateBounds,
    resolveCost: (CafeOrder) -> Double,
    resolveProfit: (CafeOrder) -> Double
  ): List<ReportBreakdownRow> {
    val monthKeyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val grouped = orders.groupBy { monthKeyFmt.format(Date(it.timestamp)) }
    val cal = Calendar.getInstance().apply {
      timeInMillis = bounds.startMillis
      set(Calendar.DAY_OF_MONTH, 1)
    }
    val endCal = Calendar.getInstance().apply { timeInMillis = bounds.endMillis }
    val rows = mutableListOf<ReportBreakdownRow>()
    while (cal.timeInMillis <= endCal.timeInMillis) {
      val dt = cal.time
      val key = monthKeyFmt.format(dt)
      val list = grouped[key].orEmpty()
      val rev = list.sumOf { it.total }
      val cost = list.sumOf { resolveCost(it) }
      val profit = list.sumOf { resolveProfit(it) }
      rows.add(
        ReportBreakdownRow(
          key = key,
          label = monthYearFormat.format(dt),
          ordersCount = list.size,
          revenue = rev,
          cost = cost,
          profit = profit,
          marginPercent = if (rev > 0.0) (profit / rev) * 100.0 else 0.0
        )
      )
      cal.add(Calendar.MONTH, 1)
    }
    return rows.sortedByDescending { it.key }
  }

  private fun formatHourRange12h(hour24: Int): String {
    val suffix = if (hour24 < 12) "AM" else "PM"
    val h12 = when {
      hour24 == 0 -> 12
      hour24 > 12 -> hour24 - 12
      else -> hour24
    }
    return "$h12 $suffix"
  }
}
