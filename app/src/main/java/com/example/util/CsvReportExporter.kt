package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.analytics.FullReportSnapshot
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CsvExportType(val titleAm: String, val titleEn: String) {
  FULL_REPORT("ሙሉ ማጠቃለያ CSV", "Full Summary & Tables"),
  TRANSACTIONS_ONLY("ግብይቶች ብቻ CSV", "Transactions Ledger")
}

object CsvReportExporter {

  private const val UTF8_BOM = "\uFEFF"
  private val timestampFileFormat get() = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)

  /**
   * Builds UTF-8 CSV content (with BOM for Excel/Sheets Amharic compatibility).
   */
  fun buildCsvContent(
    snapshot: FullReportSnapshot,
    exportType: CsvExportType = CsvExportType.FULL_REPORT
  ): String {
    val sb = StringBuilder()
    sb.append(UTF8_BOM)

    fun row(vararg cells: Any?) {
      sb.append(cells.joinToString(",") { escapeCell(it?.toString().orEmpty()) })
      sb.append("\r\n")
    }

    fun fmt(value: Double): String = String.format(Locale.US, "%.2f", value)

    if (exportType == CsvExportType.TRANSACTIONS_ONLY) {
      row("Order #", "Date", "Time", "Waiter", "Service Type", "Table", "Payment Method", "Status", "Sale Total (ETB)", "Takeaway Fee (ETB)", "Cost COGS (ETB)", "Net Profit (ETB)", "Margin %", "Items")
      snapshot.transactions.forEach { tx ->
        val itemsText = tx.order.items.joinToString(" | ") { "${it.quantity}x ${it.name}" }
        val statusText = if (tx.isVerifiedOrPaid) "Verified/Paid" else "Pending"
        row(
          "#${tx.order.orderNumber}",
          tx.dateOnly,
          tx.timeOnly,
          tx.order.waiterName,
          "${tx.serviceTypeAm} (${tx.serviceTypeEn})",
          if (tx.order.isTakeaway) "Takeaway" else "Table ${tx.order.tableNumber}",
          "${tx.paymentLabelAm} (${tx.paymentLabelEn})",
          statusText,
          fmt(tx.saleTotal),
          fmt(if (tx.order.isTakeaway) tx.order.takeawayFee else 0.0),
          fmt(tx.costTotal),
          fmt(tx.profitTotal),
          fmt(tx.marginPercent),
          itemsText
        )
      }
      return sb.toString()
    }

    // Section 1: Header & KPI Summary
    row("Gahwa Cafe Reports Center / የጋህዋ ካፌ ሪፖርት ማዕከል")
    row("Period", "${snapshot.preset.titleAm} (${snapshot.preset.titleEn})")
    row("Date Range", snapshot.bounds.labelEn)
    row("Generated At", snapshot.generatedAt)
    row()
    row("KPI SUMMARY / ዋና አሃዞች", "Value")
    row("Total Revenue (ETB) / ጠቅላላ ገቢ", fmt(snapshot.totalRevenue))
    row("Total Cost COGS (ETB) / የዕቃ ወጪ", fmt(snapshot.totalCost))
    row("Net Profit (ETB) / የተጣራ ትርፍ", fmt(snapshot.totalProfit))
    row("Profit Margin % / ትርፍ መጠን", fmt(snapshot.profitMarginPercent))
    row("Verified Orders / የተረጋገጡ ትዕዛዞች", snapshot.verifiedOrdersCount)
    row("Total Orders in Range / ጠቅላላ ትዕዛዞች", snapshot.totalOrdersInRange)
    row("Avg Order Value (ETB) / አማካይ ትዕዛዝ", fmt(snapshot.averageOrderValue))
    row("Avg Order Profit (ETB) / አማካይ ትርፍ", fmt(snapshot.averageOrderProfit))
    row()

    // Section 2: Period Breakdown
    row("${snapshot.breakdownTitleAm} / ${snapshot.breakdownTitleEn}")
    row("Period Label", "Orders", "Revenue (ETB)", "Cost (ETB)", "Profit (ETB)", "Margin %")
    snapshot.periodRows.forEach { p ->
      val label = if (p.subLabel.isNotBlank()) "${p.label} (${p.subLabel})" else p.label
      row(label, p.ordersCount, fmt(p.revenue), fmt(p.cost), fmt(p.profit), fmt(p.marginPercent))
    }
    row()

    // Section 3: Payment Split
    row("Payment Method Split / የክፍያ መንገዶች")
    row("Method", "Orders", "Revenue (ETB)", "Profit (ETB)", "Share %")
    snapshot.paymentSplit.forEach { pm ->
      row("${pm.labelAm} (${pm.labelEn})", pm.ordersCount, fmt(pm.revenue), fmt(pm.profit), fmt(pm.sharePercent))
    }
    row()

    // Section 4: Service Type & Takeaway Fees
    val svc = snapshot.serviceTypeSplit
    row("Dine-in vs Takeaway / ውስጥ መመገቢያ እና መውሰጃ")
    row("Type", "Orders", "Revenue (ETB)", "Profit (ETB)", "Packaging Fees (ETB)")
    row("Dine-in (ውስጥ)", svc.dineInOrders, fmt(svc.dineInRevenue), fmt(svc.dineInProfit), "0.00")
    row("Takeaway (መውሰጃ)", svc.takeawayOrders, fmt(svc.takeawayRevenue), fmt(svc.takeawayProfit), fmt(svc.takeawayFees))
    row()

    // Section 5: Peak Hours & Busiest Days
    row("Peak Hours / ከፍተኛ የስራ ሰዓታት")
    row("Hour", "Orders", "Revenue (ETB)", "Share %")
    snapshot.peakHours.forEach { h ->
      row("${h.labelAm} (${h.labelEn})", h.ordersCount, fmt(h.revenue), fmt(h.sharePercent))
    }
    row()
    row("Busiest Days / ከፍተኛ የስራ ቀናት")
    row("Day", "Orders", "Revenue (ETB)", "Share %")
    snapshot.busiestDays.forEach { d ->
      row("${d.labelAm} (${d.labelEn})", d.ordersCount, fmt(d.revenue), fmt(d.sharePercent))
    }
    row()

    // Section 6: Waiter Performance
    row("Waiter Performance / የአስተናጋጆች አፈጻጸም")
    row("Waiter", "Orders", "Dine-in", "Takeaway", "Revenue (ETB)", "Cost (ETB)", "Profit (ETB)", "Avg Order (ETB)", "Share %")
    snapshot.waiterRows.forEach { w ->
      row(w.name, w.ordersCount, w.dineInCount, w.takeawayCount, fmt(w.revenue), fmt(w.cost), fmt(w.profit), fmt(w.averageOrderValue), fmt(w.sharePercent))
    }
    row()

    // Section 7: Best-Selling Menus
    row("Best-Selling Menus / በብዛት የተሸጡ ምናሌዎች")
    row("Menu Item", "Category", "Qty Sold", "Revenue (ETB)", "Cost (ETB)", "Profit (ETB)", "Margin %", "Share %")
    snapshot.menuRows.forEach { m ->
      row(m.name, m.category, m.quantitySold, fmt(m.revenue), fmt(m.cost), fmt(m.profit), fmt(m.marginPercent), fmt(m.revenueSharePercent))
    }
    row()

    // Section 8: Most-Used Inventory Stock
    row("Most-Used Stock / በብዛት የተጠቀሙ ክምችቶች")
    row("Stock Item", "Qty Used", "Unit", "Unit Cost (ETB)", "Usage Cost (ETB)", "Remaining Stock", "Status", "Orders Count")
    snapshot.stockUsageRows.forEach { s ->
      val status = when {
        s.remainingStock == null -> "Unlisted"
        s.isOutOfStock -> "Out of Stock"
        s.isLowStock -> "Low Stock"
        else -> "Healthy"
      }
      row(s.itemName, fmt(s.quantityUsed), s.unit, fmt(s.unitCost), fmt(s.estimatedUsageCost), s.remainingStock?.let { fmt(it) } ?: "-", status, s.linkedOrderCount)
    }
    row()

    // Section 9: Detailed Transactions
    row("Transactions / ዝርዝር ግብይቶች")
    row("Order #", "Date", "Time", "Waiter", "Type", "Payment", "Status", "Sale (ETB)", "Cost (ETB)", "Profit (ETB)", "Margin %")
    snapshot.transactions.forEach { tx ->
      row(
        "#${tx.order.orderNumber}",
        tx.dateOnly,
        tx.timeOnly,
        tx.order.waiterName,
        tx.serviceTypeEn,
        tx.paymentLabelEn,
        if (tx.isVerifiedOrPaid) "Verified" else "Pending",
        fmt(tx.saleTotal),
        fmt(tx.costTotal),
        fmt(tx.profitTotal),
        fmt(tx.marginPercent)
      )
    }

    return sb.toString()
  }

  fun escapeCell(raw: String): String {
    val needsQuotes = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
    return if (needsQuotes) {
      "\"${raw.replace("\"", "\"\"")}\""
    } else {
      raw
    }
  }

  fun generateCsvFile(
    context: Context,
    snapshot: FullReportSnapshot,
    exportType: CsvExportType = CsvExportType.FULL_REPORT
  ): File {
    val reportsDir = File(context.cacheDir, "reports").apply { if (!exists()) mkdirs() }
    val prefix = snapshot.preset.name.lowercase(Locale.US)
    val suffix = if (exportType == CsvExportType.TRANSACTIONS_ONLY) "transactions" else "full_report"
    val file = File(reportsDir, "Gahwa_${prefix}_${suffix}_${timestampFileFormat.format(Date())}.csv")
    FileOutputStream(file).use { out ->
      out.write(buildCsvContent(snapshot, exportType).toByteArray(Charsets.UTF_8))
      out.flush()
    }
    return file
  }

  fun openCsv(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, "text/csv")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(Intent.createChooser(intent, "Open CSV Report (ፋይሉን ክፈት)"))
  }

  fun shareCsv(context: Context, file: File, snapshot: FullReportSnapshot) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/csv"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, "Gahwa Cafe - ${snapshot.bounds.labelAm} (${snapshot.bounds.labelEn})")
      putExtra(Intent.EXTRA_TEXT, "Attached is the CSV report from Gahwa Cafe Reports Center (${snapshot.bounds.labelEn}).")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(Intent.createChooser(intent, "Share CSV Report (ፋይሉን አጋራ)"))
  }
}
