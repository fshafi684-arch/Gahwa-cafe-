package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.model.CafeOrder
import com.example.model.MenuItem
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.WaiterProfile
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ReportPeriod(val titleEn: String, val titleAm: String, val days: Int) {
  DAILY("Daily Sales & Profit Report", "የዕለት ሽያጭ እና ትርፍ ሪፖርት", 1),
  WEEKLY("Weekly Sales & Profit Report", "የሳምንት ሽያጭ እና ትርፍ ሪፖርት", 7),
  MONTHLY("Monthly Sales & Profit Report", "የወር ሽያጭ እና ትርፍ ሪፖርት", 30),
  YEARLY("Yearly Sales & Profit Report", "ዓመታዊ ሽያጭ እና ትርፍ ሪፖርት", 365),
  CUSTOM("Custom Date Range Report", "የተመረጠ ቀን ሪፖርት", 0)
}

data class ItemSalesSummary(
  val name: String,
  val quantity: Int,
  val revenue: Double,
  val cost: Double = 0.0,
  val profit: Double = (revenue - cost).coerceAtLeast(0.0)
)

data class StaffSalesSummary(
  val name: String,
  val ordersCount: Int,
  val revenue: Double,
  val profit: Double = 0.0,
  val dineInCount: Int = 0,
  val takeawayCount: Int = 0,
  val servedItems: List<ItemSalesSummary> = emptyList()
)

data class CategorySalesSummary(
  val category: String,
  val revenue: Double,
  val cost: Double = 0.0,
  val profit: Double = (revenue - cost).coerceAtLeast(0.0),
  val percentage: Float
)

data class SalesReportData(
  val period: ReportPeriod,
  val dateRangeLabel: String,
  val generatedAt: String,
  val totalRevenue: Double,
  val totalCogs: Double,
  val totalProfit: Double,
  val profitMarginPercent: Double,
  val verifiedOrdersCount: Int,
  val totalOrdersCount: Int,
  val dineInRevenue: Double,
  val dineInProfit: Double,
  val dineInCount: Int,
  val takeawayRevenue: Double,
  val takeawayProfit: Double,
  val takeawayCount: Int,
  val takeawayFees: Double,
  val averageOrderValue: Double,
  val averageOrderProfit: Double,
  val cashRevenue: Double,
  val cashCount: Int,
  val telebirrRevenue: Double,
  val telebirrCount: Int,
  val cbeRevenue: Double,
  val cbeCount: Int,
  val topItems: List<ItemSalesSummary>,
  val staffSummary: List<StaffSalesSummary>,
  val categorySummary: List<CategorySalesSummary>
)

object PdfReportExporter {

  private val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)
  private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
  private val timestampFileFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)

  /**
   * Aggregates sales and profit data for the chosen [ReportPeriod].
   */
  fun buildReportData(
    period: ReportPeriod,
    orders: List<CafeOrder>,
    waiters: List<WaiterProfile>,
    menuItems: List<MenuItem> = emptyList()
  ): SalesReportData {
    val now = Calendar.getInstance()
    val endMillis = now.timeInMillis

    val startCal = Calendar.getInstance().apply {
      when (period) {
        ReportPeriod.DAILY -> {
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        ReportPeriod.WEEKLY -> {
          add(Calendar.DAY_OF_YEAR, -7)
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        ReportPeriod.MONTHLY -> {
          add(Calendar.DAY_OF_YEAR, -30)
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        ReportPeriod.YEARLY -> {
          set(Calendar.DAY_OF_YEAR, 1)
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        ReportPeriod.CUSTOM -> {
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
      }
    }
    val startMillis = startCal.timeInMillis
    return buildReportDataForRange(
      period = period,
      startMillis = startMillis,
      endMillis = endMillis,
      customDateRangeLabel = null,
      orders = orders,
      waiters = waiters,
      menuItems = menuItems
    )
  }

  /**
   * Aggregates sales and profit data for an explicit inclusive [startMillis]..[endMillis] window.
   */
  fun buildReportDataForRange(
    period: ReportPeriod,
    startMillis: Long,
    endMillis: Long,
    customDateRangeLabel: String? = null,
    orders: List<CafeOrder>,
    waiters: List<WaiterProfile>,
    menuItems: List<MenuItem> = emptyList()
  ): SalesReportData {

    val menuById = menuItems.associateBy { it.id }
    val menuByName = menuItems.associateBy { it.name.lowercase() }

    fun resolveItemUnitCost(itemName: String, menuItemId: String, unitPrice: Double, explicitUnitCost: Double): Double {
      if (explicitUnitCost > 0.0) return explicitUnitCost
      return menuById[menuItemId]?.costPrice
        ?: menuByName[itemName.lowercase()]?.costPrice
        ?: (unitPrice * 0.45)
    }

    fun resolveOrderCost(order: CafeOrder): Double {
      if (order.cogs > 0.0) return order.cogs
      return order.items.sumOf { item ->
        val unitCost = resolveItemUnitCost(item.name, item.menuItemId, item.unitPrice, item.unitCost)
        unitCost * item.quantity
      }
    }

    fun resolveOrderProfit(order: CafeOrder): Double {
      if (order.netProfit != 0.0) return order.netProfit
      val cost = resolveOrderCost(order)
      return (order.total - cost).coerceAtLeast(0.0)
    }

    fun resolveCategoryName(itemName: String, menuItemId: String): String {
      val mapped = menuById[menuItemId]?.category ?: menuByName[itemName.lowercase()]?.category
      if (!mapped.isNullOrBlank()) return mapped
      val n = itemName.lowercase()
      return when {
        n.contains("coffee") || n.contains("buna") || n.contains("ቡና") ||
          n.contains("tea") || n.contains("shai") || n.contains("ሻይ") ||
          n.contains("espresso") || n.contains("macchiato") || n.contains("ማኪያቶ") ||
          n.contains("milk") || n.contains("ወተት") -> "ትኩስ መጠጦች"
        n.contains("juice") || n.contains("ጁስ") || n.contains("spris") || n.contains("ስፕሪስ") ||
          n.contains("smoothie") || n.contains("drink") || n.contains("water") || n.contains("ውሃ") ||
          n.contains("ለስላሳ") -> "ትኩስ ጁስ እና ለስላሳ መጠጦች"
        n.contains("fish") || n.contains("አሳ") || n.contains("ዓሳ") -> "የዓሳ ምግቦች"
        n.contains("breakfast") || n.contains("egg") || n.contains("እንቁላል") ||
          n.contains("firfir") || n.contains("ፍርፍር") || n.contains("sandwich") ||
          n.contains("omelet") || n.contains("chechebsa") || n.contains("ጨጨብሳ") -> "ቁርስ እና ፈጣን ምግብ"
        else -> "ባህላዊ እና ዋና ምግቦች"
      }
    }

    // Orders falling within target time window
    val windowOrders = orders.filter { it.timestamp in startMillis..endMillis }
    val verifiedOrders = windowOrders.filter { it.cashierVerified || it.paymentStatus == PaymentStatus.PAID }
    val servedCandidateOrders = windowOrders.filter {
      it.status == OrderStatus.SERVED || it.status == OrderStatus.ARCHIVED || it.cashierVerified || it.paymentStatus == PaymentStatus.PAID
    }

    val totalRev = verifiedOrders.sumOf { it.total }
    val totalCogs = verifiedOrders.sumOf { resolveOrderCost(it) }
    val totalProfit = verifiedOrders.sumOf { resolveOrderProfit(it) }
    val profitMarginPercent = if (totalRev > 0.0) (totalProfit / totalRev) * 100.0 else 0.0

    val verifiedCount = verifiedOrders.size
    val totalCount = windowOrders.size

    val dineInOrders = verifiedOrders.filter { !it.isTakeaway }
    val takeawayOrders = verifiedOrders.filter { it.isTakeaway }

    val dineInRev = dineInOrders.sumOf { it.total }
    val dineInProfit = dineInOrders.sumOf { resolveOrderProfit(it) }
    val takeawayRev = takeawayOrders.sumOf { it.total }
    val takeawayProfit = takeawayOrders.sumOf { resolveOrderProfit(it) }
    val takeawayFees = takeawayOrders.sumOf { it.takeawayFee }
    val aov = if (verifiedCount > 0) totalRev / verifiedCount else 0.0
    val aop = if (verifiedCount > 0) totalProfit / verifiedCount else 0.0

    // Payment methods breakdown
    val cashOrders = verifiedOrders.filter { (it.cashierVerificationMethod ?: it.paymentMethod) == PaymentMethod.CASH }
    val telebirrOrders = verifiedOrders.filter { (it.cashierVerificationMethod ?: it.paymentMethod) == PaymentMethod.TELEBIRR }
    val cbeOrders = verifiedOrders.filter { (it.cashierVerificationMethod ?: it.paymentMethod) == PaymentMethod.CBE_BIRR }

    val cashRev = cashOrders.sumOf { it.total }
    val telebirrRev = telebirrOrders.sumOf { it.total }
    val cbeRev = cbeOrders.sumOf { it.total }

    // Top selling items (with cost and profit)
    // Triple(qty, revenue, cost)
    val itemMap = mutableMapOf<String, Triple<Int, Double, Double>>()
    verifiedOrders.forEach { order ->
      order.items.forEach { item ->
        val existing = itemMap.getOrDefault(item.name, Triple(0, 0.0, 0.0))
        val unitCost = resolveItemUnitCost(item.name, item.menuItemId, item.unitPrice, item.unitCost)
        val itemRev = item.unitPrice * item.quantity
        val itemCost = unitCost * item.quantity
        itemMap[item.name] = Triple(
          existing.first + item.quantity,
          existing.second + itemRev,
          existing.third + itemCost
        )
      }
    }
    val topItems = itemMap.map { (name, stats) ->
      val profit = (stats.second - stats.third).coerceAtLeast(0.0)
      ItemSalesSummary(
        name = name,
        quantity = stats.first,
        revenue = stats.second,
        cost = stats.third,
        profit = profit
      )
    }.sortedByDescending { it.profit }.take(5)

    // Staff summary (including profit contribution & per-waiter served items breakdown)
    val waiterNames = linkedSetOf<String>()
    waiters.forEach { if (it.name.isNotBlank()) waiterNames.add(it.name) }
    servedCandidateOrders.forEach { order ->
      if (order.waiterName.isNotBlank() && waiterNames.none { it.equals(order.waiterName, ignoreCase = true) }) {
        waiterNames.add(order.waiterName)
      }
    }

    val staffSummary = waiterNames.map { staffName ->
      val staffVerifiedOrders = verifiedOrders.filter { it.waiterName.equals(staffName, ignoreCase = true) }
      val staffServedOrders = servedCandidateOrders.filter { it.waiterName.equals(staffName, ignoreCase = true) }

      val waiterItemsMap = linkedMapOf<String, Triple<Int, Double, Double>>()
      staffServedOrders.forEach { order ->
        order.items.forEach { item ->
          val prev = waiterItemsMap[item.name] ?: Triple(0, 0.0, 0.0)
          val unitCost = resolveItemUnitCost(item.name, item.menuItemId, item.unitPrice, item.unitCost)
          val itemRev = item.unitPrice * item.quantity
          val itemCost = unitCost * item.quantity
          waiterItemsMap[item.name] = Triple(
            prev.first + item.quantity,
            prev.second + itemRev,
            prev.third + itemCost
          )
        }
      }
      val waiterServedItems = waiterItemsMap.map { (itemName, stats) ->
        ItemSalesSummary(
          name = itemName,
          quantity = stats.first,
          revenue = stats.second,
          cost = stats.third,
          profit = (stats.second - stats.third).coerceAtLeast(0.0)
        )
      }.sortedWith(compareByDescending<ItemSalesSummary> { it.quantity }.thenByDescending { it.revenue })

      StaffSalesSummary(
        name = staffName,
        ordersCount = if (staffVerifiedOrders.isNotEmpty()) staffVerifiedOrders.size else staffServedOrders.size,
        revenue = staffVerifiedOrders.sumOf { it.total },
        profit = staffVerifiedOrders.sumOf { resolveOrderProfit(it) },
        dineInCount = staffServedOrders.count { !it.isTakeaway },
        takeawayCount = staffServedOrders.count { it.isTakeaway },
        servedItems = waiterServedItems
      )
    }.filter {
      it.ordersCount > 0 || it.servedItems.isNotEmpty() || waiters.any { w -> w.name.equals(it.name, ignoreCase = true) }
    }.sortedWith(compareByDescending<StaffSalesSummary> { it.revenue }.thenByDescending { it.ordersCount })

    // Category revenue & profit breakdown
    // Pair(revenue, cost)
    val categoryTotals = linkedMapOf<String, Pair<Double, Double>>()
    verifiedOrders.forEach { order ->
      order.items.forEach { item ->
        val category = resolveCategoryName(item.name, item.menuItemId)
        val unitCost = resolveItemUnitCost(item.name, item.menuItemId, item.unitPrice, item.unitCost)
        val itemRev = item.unitPrice * item.quantity
        val itemCost = unitCost * item.quantity
        val prev = categoryTotals[category] ?: Pair(0.0, 0.0)
        categoryTotals[category] = Pair(prev.first + itemRev, prev.second + itemCost)
      }
      if (order.isTakeaway && order.takeawayFee > 0.0) {
        val prev = categoryTotals["Takeaway Packaging"] ?: Pair(0.0, 0.0)
        categoryTotals["Takeaway Packaging"] = Pair(prev.first + order.takeawayFee, prev.second)
      }
    }

    val totalCatProfitBase = categoryTotals.values
      .sumOf { (rev, cost) -> (rev - cost).coerceAtLeast(0.0) }
      .coerceAtLeast(1.0)
    val totalCatRevBase = categoryTotals.values.sumOf { it.first }.coerceAtLeast(1.0)

    val catList = categoryTotals.map { (catName, totals) ->
      val rev = totals.first
      val cost = totals.second
      val profit = (rev - cost).coerceAtLeast(0.0)
      val pct = if (totalProfit > 0.0) {
        ((profit / totalCatProfitBase) * 100.0).toFloat()
      } else {
        ((rev / totalCatRevBase) * 100.0).toFloat()
      }
      CategorySalesSummary(
        category = catName,
        revenue = rev,
        cost = cost,
        profit = profit,
        percentage = pct
      )
    }.sortedByDescending { it.profit }

    val dateRangeLabel = customDateRangeLabel?.takeIf { it.isNotBlank() }
      ?: "${dateFormat.format(Date(startMillis))} – ${dateFormat.format(Date(endMillis))}"
    val generatedAt = "${dateFormat.format(Date())} at ${timeFormat.format(Date())}"

    return SalesReportData(
      period = period,
      dateRangeLabel = dateRangeLabel,
      generatedAt = generatedAt,
      totalRevenue = totalRev,
      totalCogs = totalCogs,
      totalProfit = totalProfit,
      profitMarginPercent = profitMarginPercent,
      verifiedOrdersCount = verifiedCount,
      totalOrdersCount = totalCount,
      dineInRevenue = dineInRev,
      dineInProfit = dineInProfit,
      dineInCount = dineInOrders.size,
      takeawayRevenue = takeawayRev,
      takeawayProfit = takeawayProfit,
      takeawayCount = takeawayOrders.size,
      takeawayFees = takeawayFees,
      averageOrderValue = aov,
      averageOrderProfit = aop,
      cashRevenue = cashRev,
      cashCount = cashOrders.size,
      telebirrRevenue = telebirrRev,
      telebirrCount = telebirrOrders.size,
      cbeRevenue = cbeRev,
      cbeCount = cbeOrders.size,
      topItems = topItems,
      staffSummary = staffSummary,
      categorySummary = catList
    )
  }

  /**
   * Generates a polished multi-page PDF Document using Android's native PdfDocument.
   * Standard A4 page size: 595 x 842 points.
   */
  fun generatePdfFile(
    context: Context,
    reportData: SalesReportData
  ): File {
    val pdfDocument = PdfDocument()
    drawPaginatedReport(pdfDocument, reportData)

    val reportsDir = File(context.cacheDir, "reports").apply { if (!exists()) mkdirs() }
    val periodPrefix = reportData.period.name.lowercase()
    val timestamp = timestampFileFormat.format(Date())
    val fileName = "Gahwa_${periodPrefix}_sales_profit_report_$timestamp.pdf"
    val file = File(reportsDir, fileName)

    FileOutputStream(file).use { out ->
      pdfDocument.writeTo(out)
    }
    pdfDocument.close()

    return file
  }

  private fun drawPaginatedReport(pdfDocument: PdfDocument, data: SalesReportData) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val pageW = 595f
    val pageH = 842f
    val margin = 28f
    val contentW = pageW - (margin * 2)
    val footerReserved = 48f
    val bottomLimit = pageH - margin - footerReserved

    var pageNumber = 0
    var currentPage: PdfDocument.Page? = null
    var canvas: Canvas? = null
    var currentY = margin

    fun drawPageFooter(c: Canvas, pageNum: Int, includeSignatureLine: Boolean) {
      val footerY = pageH - margin - 40f
      paint.color = Color.parseColor("#C4A482")
      paint.strokeWidth = 1f
      c.drawLine(margin, footerY, margin + contentW, footerY, paint)

      if (includeSignatureLine) {
        paint.color = Color.parseColor("#5E2A12")
        paint.textSize = 8.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        c.drawText("Verified & Approved By Manager: _______________________________", margin, footerY + 18f, paint)
        c.drawText("Signature / Seal: ___________________", margin + 360f, footerY + 18f, paint)
      }

      paint.color = Color.GRAY
      paint.textSize = 7.5f
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
      c.drawText(
        "Confidential internal document generated by Gahwa Cafe POS & Cloud System • Page $pageNum",
        margin,
        footerY + 34f,
        paint
      )
    }

    fun startNewPage(isContinuation: Boolean) {
      currentPage?.let { prevPage ->
        canvas?.let { drawPageFooter(it, pageNumber, includeSignatureLine = false) }
        pdfDocument.finishPage(prevPage)
      }
      pageNumber += 1
      val pageInfo = PdfDocument.PageInfo.Builder(pageW.toInt(), pageH.toInt(), pageNumber).create()
      val newPage = pdfDocument.startPage(pageInfo)
      currentPage = newPage
      val c = newPage.canvas
      canvas = c

      // Background fill
      paint.color = Color.parseColor("#FAF7F2")
      c.drawRect(0f, 0f, pageW, pageH, paint)

      if (!isContinuation) {
        // 1. BRAND HEADER BANNER (Espresso Deep Roast)
        paint.color = Color.parseColor("#38170B")
        val headerRect = RectF(margin, margin, margin + contentW, margin + 68f)
        c.drawRoundRect(headerRect, 14f, 14f, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.2f
        paint.color = Color.parseColor("#E8B878")
        c.drawRoundRect(headerRect, 14f, 14f, paint)
        paint.style = Paint.Style.FILL

        paint.color = Color.parseColor("#F9E5CA")
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 16f
        c.drawText("GAHWA CAFE & ROASTERY • የጋህዋ ካፌ", margin + 16f, margin + 25f, paint)

        paint.color = Color.WHITE
        paint.textSize = 11.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText(
          "${data.period.titleEn.uppercase()} • ${data.period.titleAm}",
          margin + 16f,
          margin + 43f,
          paint
        )

        paint.color = Color.parseColor("#D4B08C")
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        c.drawText(
          "Period: ${data.dateRangeLabel}  |  Generated: ${data.generatedAt}",
          margin + 16f,
          margin + 58f,
          paint
        )
        currentY = margin + 78f
      } else {
        paint.color = Color.parseColor("#38170B")
        val miniHeaderRect = RectF(margin, margin, margin + contentW, margin + 30f)
        c.drawRoundRect(miniHeaderRect, 8f, 8f, paint)

        paint.color = Color.parseColor("#F9E5CA")
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText(
          "GAHWA CAFE • ${data.period.titleEn} (${data.dateRangeLabel}) — Continued",
          margin + 12f,
          margin + 19f,
          paint
        )
        currentY = margin + 40f
      }
    }

    fun ensureSpace(requiredHeight: Float): Canvas {
      if (currentPage == null) {
        startNewPage(isContinuation = false)
      } else if (currentY + requiredHeight > bottomLimit) {
        startNewPage(isContinuation = true)
      }
      return canvas!!
    }

    startNewPage(isContinuation = false)
    var activeCanvas = canvas!!

    // 2. 4 EXECUTIVE SALES & PROFIT KPI CARDS
    val cardSpacing = 8f
    val cardW = (contentW - (cardSpacing * 3)) / 4f
    val cardH = 50f

    val kpis = listOf(
      Triple("TOTAL REVENUE", "${data.totalRevenue.toInt()} ETB", "#5E2A12"),
      Triple("COST (COGS)", "${data.totalCogs.toInt()} ETB", "#7A391A"),
      Triple("TOTAL PROFIT MADE", "${data.totalProfit.toInt()} ETB", "#15803D"),
      Triple("PROFIT MARGIN", String.format(Locale.US, "%.1f%%", data.profitMarginPercent), "#0F766E")
    )

    kpis.forEachIndexed { idx, (label, value, colorHex) ->
      val left = margin + idx * (cardW + cardSpacing)
      val cardRect = RectF(left, currentY, left + cardW, currentY + cardH)

      paint.color = Color.parseColor(colorHex)
      activeCanvas.drawRoundRect(cardRect, 10f, 10f, paint)

      paint.color = Color.parseColor("#FDE68A")
      paint.textSize = 7.2f
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      activeCanvas.drawText(label, left + 10f, currentY + 17f, paint)

      paint.color = Color.WHITE
      paint.textSize = 13f
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      activeCanvas.drawText(value, left + 10f, currentY + 37f, paint)
    }

    currentY += cardH + 10f

    // 2B. PERIOD PROFIT REPORT SUMMARY BOX
    val profitBoxH = 52f
    val profitBoxRect = RectF(margin, currentY, margin + contentW, currentY + profitBoxH)
    paint.color = Color.parseColor("#ECFDF5")
    activeCanvas.drawRoundRect(profitBoxRect, 10f, 10f, paint)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 1f
    paint.color = Color.parseColor("#86EFAC")
    activeCanvas.drawRoundRect(profitBoxRect, 10f, 10f, paint)
    paint.style = Paint.Style.FILL

    paint.color = Color.parseColor("#166534")
    paint.textSize = 9.5f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    activeCanvas.drawText(
      "PROFIT REPORT (${data.period.name}) • የ${data.period.titleAm} ዝርዝር መግለጫ",
      margin + 12f,
      currentY + 16f,
      paint
    )

    paint.color = Color.parseColor("#1E293B")
    paint.textSize = 8.2f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    activeCanvas.drawText(
      "Verified Orders: ${data.verifiedOrdersCount}/${data.totalOrdersCount}   |   Avg Order: ${data.averageOrderValue.toInt()} ETB   |   Avg Profit/Order: ${data.averageOrderProfit.toInt()} ETB",
      margin + 12f,
      currentY + 31f,
      paint
    )
    activeCanvas.drawText(
      "Dine-In: ${data.dineInRevenue.toInt()} ETB (Profit: ${data.dineInProfit.toInt()} ETB, ${data.dineInCount} orders)   |   Takeaway: ${data.takeawayRevenue.toInt()} ETB (Profit: ${data.takeawayProfit.toInt()} ETB, ${data.takeawayCount} orders)",
      margin + 12f,
      currentY + 44f,
      paint
    )

    currentY += profitBoxH + 10f

    val tableW = contentW
    val tableHeaderH = 18f
    val rowH = 16f

    // 3. PAYMENT CHANNELS AUDIT TABLE
    activeCanvas = ensureSpace(16f + tableHeaderH + 2f + rowH * 3 + 10f)
    paint.color = Color.parseColor("#38170B")
    paint.textSize = 10.5f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    activeCanvas.drawText("1. PAYMENT CHANNELS & SETTLEMENT AUDIT (የክፍያ ዘዴዎች ማጠቃለያ)", margin, currentY + 11f, paint)
    currentY += 16f

    paint.color = Color.parseColor("#EAD8C7")
    activeCanvas.drawRoundRect(RectF(margin, currentY, margin + tableW, currentY + tableHeaderH), 6f, 6f, paint)

    paint.color = Color.parseColor("#38170B")
    paint.textSize = 8.2f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    activeCanvas.drawText("PAYMENT METHOD", margin + 10f, currentY + 12f, paint)
    activeCanvas.drawText("TRANSACTIONS", margin + 200f, currentY + 12f, paint)
    activeCanvas.drawText("TOTAL AMOUNT (ETB)", margin + 330f, currentY + 12f, paint)
    activeCanvas.drawText("SHARE (%)", margin + 470f, currentY + 12f, paint)
    currentY += tableHeaderH + 2f

    val totalVerified = data.totalRevenue.coerceAtLeast(1.0)
    val payments = listOf(
      Quad("ጥሬ ገንዘብ (Cash)", "${data.cashCount}", "${data.cashRevenue.toInt()} ETB", String.format(Locale.US, "%.1f%%", (data.cashRevenue / totalVerified) * 100)),
      Quad("ቴሌብር (Telebirr)", "${data.telebirrCount}", "${data.telebirrRevenue.toInt()} ETB", String.format(Locale.US, "%.1f%%", (data.telebirrRevenue / totalVerified) * 100)),
      Quad("ሲቢኢ ብር (CBE Birr)", "${data.cbeCount}", "${data.cbeRevenue.toInt()} ETB", String.format(Locale.US, "%.1f%%", (data.cbeRevenue / totalVerified) * 100))
    )

    payments.forEachIndexed { i, p ->
      activeCanvas = ensureSpace(rowH)
      paint.color = if (i % 2 == 0) Color.WHITE else Color.parseColor("#F5EBE1")
      activeCanvas.drawRect(margin, currentY, margin + tableW, currentY + rowH, paint)

      paint.color = Color.parseColor("#261107")
      paint.textSize = 8.2f
      paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
      activeCanvas.drawText(p.first, margin + 10f, currentY + 11.5f, paint)
      activeCanvas.drawText(p.second, margin + 200f, currentY + 11.5f, paint)
      activeCanvas.drawText(p.third, margin + 330f, currentY + 11.5f, paint)
      activeCanvas.drawText(p.fourth, margin + 470f, currentY + 11.5f, paint)
      currentY += rowH
    }

    currentY += 10f

    // 4. TOP PROFITABLE MENU ITEMS
    activeCanvas = ensureSpace(16f + tableHeaderH + 2f + rowH)
    paint.color = Color.parseColor("#38170B")
    paint.textSize = 10.5f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    activeCanvas.drawText("2. TOP SELLING ITEMS & PROFIT (ከፍተኛ ሽያጭ እና ትርፍ ያስገኙ ምግቦች)", margin, currentY + 11f, paint)
    currentY += 16f

    paint.color = Color.parseColor("#EAD8C7")
    activeCanvas.drawRoundRect(RectF(margin, currentY, margin + tableW, currentY + tableHeaderH), 6f, 6f, paint)

    paint.color = Color.parseColor("#38170B")
    paint.textSize = 8.2f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    activeCanvas.drawText("#", margin + 8f, currentY + 12f, paint)
    activeCanvas.drawText("ITEM NAME", margin + 28f, currentY + 12f, paint)
    activeCanvas.drawText("QTY", margin + 235f, currentY + 12f, paint)
    activeCanvas.drawText("REVENUE", margin + 295f, currentY + 12f, paint)
    activeCanvas.drawText("COGS", margin + 375f, currentY + 12f, paint)
    activeCanvas.drawText("PROFIT (ETB)", margin + 450f, currentY + 12f, paint)
    currentY += tableHeaderH + 2f

    if (data.topItems.isEmpty()) {
      activeCanvas = ensureSpace(rowH)
      paint.color = Color.WHITE
      activeCanvas.drawRect(margin, currentY, margin + tableW, currentY + rowH, paint)
      paint.color = Color.GRAY
      paint.textSize = 8.2f
      activeCanvas.drawText("No verified sales recorded for this period yet.", margin + 10f, currentY + 11.5f, paint)
      currentY += rowH
    } else {
      data.topItems.forEachIndexed { i, item ->
        activeCanvas = ensureSpace(rowH)
        paint.color = if (i % 2 == 0) Color.WHITE else Color.parseColor("#F5EBE1")
        activeCanvas.drawRect(margin, currentY, margin + tableW, currentY + rowH, paint)

        paint.color = Color.parseColor("#261107")
        paint.textSize = 8.2f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val displayItemName = if (item.name.length > 34) item.name.take(31) + "..." else item.name
        activeCanvas.drawText("${i + 1}", margin + 8f, currentY + 11.5f, paint)
        activeCanvas.drawText(displayItemName, margin + 28f, currentY + 11.5f, paint)
        activeCanvas.drawText("${item.quantity}", margin + 235f, currentY + 11.5f, paint)
        activeCanvas.drawText("${item.revenue.toInt()} ETB", margin + 295f, currentY + 11.5f, paint)
        activeCanvas.drawText("${item.cost.toInt()} ETB", margin + 375f, currentY + 11.5f, paint)

        paint.color = Color.parseColor("#15803D")
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        activeCanvas.drawText("${item.profit.toInt()} ETB", margin + 450f, currentY + 11.5f, paint)
        currentY += rowH
      }
    }

    currentY += 10f

    // 5. STAFF SHIFT PERFORMANCE & PROFIT CONTRIBUTION
    activeCanvas = ensureSpace(16f + tableHeaderH + 2f + rowH)
    paint.color = Color.parseColor("#38170B")
    paint.textSize = 10.5f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    activeCanvas.drawText("3. STAFF PERFORMANCE & PROFIT CONTRIBUTION (የአስተናጋጆች አፈፃፀም እና ትርፍ)", margin, currentY + 11f, paint)
    currentY += 16f

    paint.color = Color.parseColor("#EAD8C7")
    activeCanvas.drawRoundRect(RectF(margin, currentY, margin + tableW, currentY + tableHeaderH), 6f, 6f, paint)

    paint.color = Color.parseColor("#38170B")
    paint.textSize = 8.2f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    activeCanvas.drawText("STAFF MEMBER", margin + 10f, currentY + 12f, paint)
    activeCanvas.drawText("ORDERS SERVED", margin + 210f, currentY + 12f, paint)
    activeCanvas.drawText("REVENUE (ETB)", margin + 325f, currentY + 12f, paint)
    activeCanvas.drawText("PROFIT GENERATED", margin + 440f, currentY + 12f, paint)
    currentY += tableHeaderH + 2f

    if (data.staffSummary.isEmpty()) {
      activeCanvas = ensureSpace(rowH)
      paint.color = Color.WHITE
      activeCanvas.drawRect(margin, currentY, margin + tableW, currentY + rowH, paint)
      paint.color = Color.GRAY
      paint.textSize = 8.2f
      activeCanvas.drawText("No staff assignments active.", margin + 10f, currentY + 11.5f, paint)
      currentY += rowH
    } else {
      data.staffSummary.forEachIndexed { i, staff ->
        activeCanvas = ensureSpace(rowH)
        paint.color = if (i % 2 == 0) Color.WHITE else Color.parseColor("#F5EBE1")
        activeCanvas.drawRect(margin, currentY, margin + tableW, currentY + rowH, paint)

        paint.color = Color.parseColor("#261107")
        paint.textSize = 8.2f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val displayStaffName = if (staff.name.length > 30) staff.name.take(27) + "..." else staff.name
        activeCanvas.drawText(displayStaffName, margin + 10f, currentY + 11.5f, paint)
        activeCanvas.drawText("${staff.ordersCount} orders", margin + 210f, currentY + 11.5f, paint)
        activeCanvas.drawText("${staff.revenue.toInt()} ETB", margin + 325f, currentY + 11.5f, paint)

        paint.color = Color.parseColor("#15803D")
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        activeCanvas.drawText("${staff.profit.toInt()} ETB", margin + 440f, currentY + 11.5f, paint)
        currentY += rowH
      }
    }

    currentY += 10f

    // 6. CATEGORY REVENUE & PROFIT DISTRIBUTION
    activeCanvas = ensureSpace(16f + tableHeaderH + 2f + rowH)
    paint.color = Color.parseColor("#38170B")
    paint.textSize = 10.5f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    activeCanvas.drawText("4. CATEGORY SALES & PROFIT BREAKDOWN (የምርት ምድቦች ሽያጭና ትርፍ)", margin, currentY + 11f, paint)
    currentY += 16f

    paint.color = Color.parseColor("#EAD8C7")
    activeCanvas.drawRoundRect(RectF(margin, currentY, margin + tableW, currentY + tableHeaderH), 6f, 6f, paint)

    paint.color = Color.parseColor("#38170B")
    paint.textSize = 8.2f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    activeCanvas.drawText("CATEGORY", margin + 10f, currentY + 12f, paint)
    activeCanvas.drawText("REVENUE", margin + 235f, currentY + 12f, paint)
    activeCanvas.drawText("COGS", margin + 320f, currentY + 12f, paint)
    activeCanvas.drawText("PROFIT (ETB)", margin + 395f, currentY + 12f, paint)
    activeCanvas.drawText("SHARE", margin + 485f, currentY + 12f, paint)
    currentY += tableHeaderH + 2f

    if (data.categorySummary.isEmpty()) {
      activeCanvas = ensureSpace(rowH)
      paint.color = Color.WHITE
      activeCanvas.drawRect(margin, currentY, margin + tableW, currentY + rowH, paint)
      paint.color = Color.GRAY
      paint.textSize = 8.2f
      activeCanvas.drawText("No category sales data for this period yet.", margin + 10f, currentY + 11.5f, paint)
      currentY += rowH
    } else {
      data.categorySummary.take(6).forEachIndexed { i, cat ->
        activeCanvas = ensureSpace(rowH)
        paint.color = if (i % 2 == 0) Color.WHITE else Color.parseColor("#F5EBE1")
        activeCanvas.drawRect(margin, currentY, margin + tableW, currentY + rowH, paint)

        paint.color = Color.parseColor("#261107")
        paint.textSize = 8.2f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val catLabel = if (cat.category.length > 32) cat.category.take(29) + "..." else cat.category
        activeCanvas.drawText(catLabel, margin + 10f, currentY + 11.5f, paint)
        activeCanvas.drawText("${cat.revenue.toInt()} ETB", margin + 235f, currentY + 11.5f, paint)
        activeCanvas.drawText("${cat.cost.toInt()} ETB", margin + 320f, currentY + 11.5f, paint)

        paint.color = Color.parseColor("#15803D")
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        activeCanvas.drawText("${cat.profit.toInt()} ETB", margin + 395f, currentY + 11.5f, paint)

        paint.color = Color.parseColor("#261107")
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        activeCanvas.drawText(String.format(Locale.US, "%.1f%%", cat.percentage), margin + 485f, currentY + 11.5f, paint)
        currentY += rowH
      }
    }

    currentY += 12f

    // 7. WAITERS DAILY SERVED ITEMS BREAKDOWN
    activeCanvas = ensureSpace(20f + rowH)
    paint.color = Color.parseColor("#38170B")
    paint.textSize = 10.5f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    activeCanvas.drawText(
      "5. WAITERS DAILY SERVED ITEMS BREAKDOWN (እያንዳንዱ አስተናጋጅ ያቀረባቸው ምግቦች እና መጠጦች)",
      margin,
      currentY + 11f,
      paint
    )
    currentY += 18f

    if (data.staffSummary.isEmpty()) {
      activeCanvas = ensureSpace(rowH)
      paint.color = Color.WHITE
      activeCanvas.drawRect(margin, currentY, margin + tableW, currentY + rowH, paint)
      paint.color = Color.GRAY
      paint.textSize = 8.2f
      activeCanvas.drawText("No waiter service records found for this period.", margin + 10f, currentY + 11.5f, paint)
      currentY += rowH
    } else {
      data.staffSummary.forEach { staff ->
        val waiterBlockHeaderH = 22f
        val itemTableHeaderH = 16f
        activeCanvas = ensureSpace(waiterBlockHeaderH + itemTableHeaderH + rowH)

        fun drawWaiterSectionBanner(c: Canvas, isContinued: Boolean) {
          paint.color = Color.parseColor("#5E2A12")
          c.drawRoundRect(RectF(margin, currentY, margin + tableW, currentY + waiterBlockHeaderH), 6f, 6f, paint)

          paint.color = Color.parseColor("#F9E5CA")
          paint.textSize = 8.8f
          paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          val titlePrefix = if (isContinued) "${staff.name} (Continued)" else staff.name
          val totalQty = staff.servedItems.sumOf { it.quantity }
          c.drawText(
            "$titlePrefix  •  ${staff.ordersCount} Orders (In: ${staff.dineInCount}, Out: ${staff.takeawayCount})  •  $totalQty Items  •  ${staff.revenue.toInt()} ETB",
            margin + 10f,
            currentY + 14.5f,
            paint
          )
          currentY += waiterBlockHeaderH + 2f

          paint.color = Color.parseColor("#EAD8C7")
          c.drawRect(margin, currentY, margin + tableW, currentY + itemTableHeaderH, paint)
          paint.color = Color.parseColor("#38170B")
          paint.textSize = 7.8f
          paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          c.drawText("SERVED ITEM (ምግብ / መጠጥ)", margin + 10f, currentY + 11f, paint)
          c.drawText("QTY", margin + 275f, currentY + 11f, paint)
          c.drawText("REVENUE (ETB)", margin + 350f, currentY + 11f, paint)
          c.drawText("PROFIT (ETB)", margin + 455f, currentY + 11f, paint)
          currentY += itemTableHeaderH
        }

        drawWaiterSectionBanner(activeCanvas, isContinued = false)

        if (staff.servedItems.isEmpty()) {
          activeCanvas = ensureSpace(rowH)
          paint.color = Color.WHITE
          activeCanvas.drawRect(margin, currentY, margin + tableW, currentY + rowH, paint)
          paint.color = Color.GRAY
          paint.textSize = 8f
          paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
          activeCanvas.drawText("No served dishes or drinks recorded for this period.", margin + 10f, currentY + 11.5f, paint)
          currentY += rowH
        } else {
          staff.servedItems.forEachIndexed { idx, item ->
            if (currentY + rowH > bottomLimit) {
              startNewPage(isContinuation = true)
              activeCanvas = canvas!!
              drawWaiterSectionBanner(activeCanvas, isContinued = true)
            }
            paint.color = if (idx % 2 == 0) Color.WHITE else Color.parseColor("#F5EBE1")
            activeCanvas.drawRect(margin, currentY, margin + tableW, currentY + rowH, paint)

            paint.color = Color.parseColor("#261107")
            paint.textSize = 8.2f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            val itemLabel = if (item.name.length > 38) item.name.take(35) + "..." else item.name
            activeCanvas.drawText(itemLabel, margin + 10f, currentY + 11.5f, paint)
            activeCanvas.drawText("${item.quantity}", margin + 275f, currentY + 11.5f, paint)
            activeCanvas.drawText("${item.revenue.toInt()} ETB", margin + 350f, currentY + 11.5f, paint)

            paint.color = Color.parseColor("#15803D")
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            activeCanvas.drawText("${item.profit.toInt()} ETB", margin + 455f, currentY + 11.5f, paint)
            currentY += rowH
          }
        }
        currentY += 8f
      }
    }

    // Finish final page with manager verification footer
    currentPage?.let { lastPage ->
      canvas?.let { drawPageFooter(it, pageNumber, includeSignatureLine = true) }
      pdfDocument.finishPage(lastPage)
    }
  }

  /**
   * Opens the generated PDF in any installed PDF viewer on device.
   */
  fun openPdf(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, "application/pdf")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(Intent.createChooser(intent, "Open Sales & Profit Report PDF (ሪፖርቱን ክፈት)"))
  }

  /**
   * Shares the generated PDF through Android Sharesheet (Email, Telegram, WhatsApp, etc.).
   */
  fun sharePdf(context: Context, file: File, period: ReportPeriod) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "application/pdf"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, "Gahwa Cafe - ${period.titleEn} (${period.titleAm})")
      putExtra(Intent.EXTRA_TEXT, "Attached is the official ${period.titleEn} from Gahwa Cafe Management System.")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(Intent.createChooser(intent, "Share Sales & Profit Report (ሪፖርቱን አጋራ)"))
  }
}

private data class Quad(
  val first: String,
  val second: String,
  val third: String,
  val fourth: String
)
