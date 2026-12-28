package com.example.model

enum class CloudSyncStatus {
  CONNECTED,
  LOCAL_ONLY,
  CONNECTING,
  ERROR
}

enum class Portal {
  ONBOARDING,
  HOME,
  MANAGER,
  WAITER,
  CHEF,
  CASHIER,
  REVENUE_DASHBOARD
}

enum class LicenseAccessStatus {
  TRIAL_ACTIVE,
  LOCKED_EXPIRED,
  LOCKED_TAMPERED,
  LIFETIME_ACTIVATED
}

data class DeviceLicenseState(
  val deviceId: String = "",
  val status: LicenseAccessStatus = LicenseAccessStatus.TRIAL_ACTIVE,
  val trialStartMs: Long = 0L,
  val maxSeenClockMs: Long = 0L,
  val trialDurationDays: Int = 14,
  val daysElapsed: Int = 0,
  val daysRemaining: Int = 14,
  val isClockTamperDetected: Boolean = false,
  val isLifetimeActivated: Boolean = false,
  val activatedAtMs: Long? = null,
  val activatedBy: String? = null,
  val lastCloudSyncMs: Long? = null
) {
  val isLocked: Boolean
    get() = !isLifetimeActivated && (status == LicenseAccessStatus.LOCKED_EXPIRED || status == LicenseAccessStatus.LOCKED_TAMPERED)
}

const val APPROVAL_STATUS_PENDING = "pending"
const val APPROVAL_STATUS_APPROVED = "approved"
const val MSG_WAITING_FOR_ADMIN_APPROVAL = "Waiting for Admin Approval • የስራ አስኪያጅ ፈቃድ በመጠበቅ ላይ ነው"

private const val CAFE_CODE_PREFIX = "GHW-"
private const val CAFE_CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
private val CAFE_CODE_REGEX = Regex("^[a-zA-Z0-9_\\-]{4,64}$")

fun generateCafeCode(): String {
  val suffix = buildString(5) {
    repeat(5) {
      append(CAFE_CODE_ALPHABET.random())
    }
  }
  return "$CAFE_CODE_PREFIX$suffix"
}

fun normalizeCafeCode(raw: String): String =
  raw.trim().uppercase().replace(" ", "")

fun isValidCafeCode(code: String): Boolean {
  val clean = normalizeCafeCode(code)
  return clean.length in 4..64 && CAFE_CODE_REGEX.matches(clean)
}

const val INVITE_STATUS_UNUSED = "unused"
const val INVITE_STATUS_USED = "used"
private val STAFF_INVITE_CODE_REGEX = Regex("^GHW-[A-Z0-9]{4}-[A-Z0-9]{4}$")

fun generateStaffInviteCode(): String {
  val part1 = buildString(4) { repeat(4) { append(CAFE_CODE_ALPHABET.random()) } }
  val part2 = buildString(4) { repeat(4) { append(CAFE_CODE_ALPHABET.random()) } }
  return "$CAFE_CODE_PREFIX$part1-$part2"
}

fun normalizeStaffInviteCode(raw: String): String =
  raw.trim().uppercase().replace(" ", "")

fun isValidStaffInviteCode(code: String): Boolean {
  val clean = normalizeStaffInviteCode(code)
  return STAFF_INVITE_CODE_REGEX.matches(clean)
}

data class StaffInviteCode(
  val code: String,
  val cafeId: String,
  val cafeName: String = "",
  val staffName: String,
  val assignedRole: String,
  val waiterSection: String = "ውስጥ",
  val createdByUid: String = "",
  val status: String = INVITE_STATUS_UNUSED,
  val usedByUid: String = "",
  val usedByEmail: String = "",
  val createdAtMs: Long = System.currentTimeMillis()
) {
  val isUsed: Boolean get() = status.equals(INVITE_STATUS_USED, ignoreCase = true)
}

data class UserProfile(
  val fullName: String = "",
  val email: String = "",
  val phone: String = "",
  val role: String = "Waitstaff / አስተናጋጅ",
  val isLoggedIn: Boolean = false,
  val approvalStatus: String = APPROVAL_STATUS_APPROVED,
  val cafeId: String = "",
  val cafeName: String = ""
)

data class RegisteredStaffAccount(
  val id: String,
  val fullName: String,
  val email: String,
  val role: String,
  val pin: String,
  val phone: String = "",
  val approvalStatus: String = APPROVAL_STATUS_PENDING,
  val staffUid: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val lastLoginAt: Long = System.currentTimeMillis(),
  val cafeId: String = "",
  val cafeName: String = ""
) {
  val isApproved: Boolean get() = approvalStatus.equals(APPROVAL_STATUS_APPROVED, ignoreCase = true)
}

enum class CashierTab(val title: String, val amharic: String) {
  PENDING("Pending", "ትዕዛዝ ማረጋገጫ"),
  VERIFIED("Verified", "የተረጋገጡ"),
  SERVEWARE("Serveware", "ዕቃዎች (ሳህን/ኩባያ)"),
  EOD_COLLECTIONS("EOD Payments", "የቀን ሂሳብ ርክክብ")
}

data class CashierProfile(
  val id: String,
  val name: String,
  val role: String = "Cashier (ካሼር)"
)

data class BankDepositRecord(
  val id: String,
  val timestamp: Long = System.currentTimeMillis(),
  val amount: Double,
  val bankName: String, // e.g. "CBE (የኢትዮጵያ ንግድ ባንክ)", "Telebirr (ቴሌብር)", "Awash Bank (አዋሽ ባንክ)"
  val accountNumber: String,
  val referenceNumber: String,
  val cashierName: String,
  val note: String? = null
)

enum class ManagerTab(val title: String) {
  DAILY_REPORT("የዕለት ሪፖርት"),
  REPORTS_CENTER("የሪፖርት ማዕከል"),
  LIVE_QUEUE("የቀጥታ ትዕዛዞች"),
  MENU("የምግብ ዝርዝር"),
  STOCK_PROFIT("ክምችት & ትርፍ"),
  MONTHLY_GRAPH("የገቢ ዳሽቦርድ"),
  SECURITY("ሰራተኞች እና ይለፍ ቃል")
}

enum class OrderStatus(val label: String) {
  PREPARING("በመዘጋጀት ላይ"),
  READY("ዝግጁ ሆኗል"),
  SERVED("ተስተናግዷል"),
  ARCHIVED("ተመዝግቦ ተጠናቋል")
}

enum class PaymentStatus(val label: String, val amharic: String) {
  PENDING("Pending", "ክፍያ ይጠበቃል"),
  PAID("Paid", "ክፍያ ተፈጽሟል")
}

enum class PaymentMethod(val code: String, val amharic: String, val brandLabel: String) {
  CASH("CASH", "ጥሬ ገንዘብ", "Cash"),
  TELEBIRR("TELEBIRR", "ቴሌብር", "Telebirr"),
  CBE_BIRR("CBE_BIRR", "ሲቢኢ ብር (CBE)", "CBE Birr")
}

enum class TableCleanliness(val label: String, val amharic: String) {
  CLEAN("Clean", "ጽዱ / ዝግጁ"),
  NEEDS_CLEANING("Needs Cleaning", "ጽዳት ይፈልጋል")
}

data class OrderItem(
  val menuItemId: String,
  val name: String,
  val quantity: Int,
  val unitPrice: Double,
  val unitCost: Double = 0.0,
  val isPackaged: Boolean = false,
  val packagedQuantity: Int = 0
) {
  val totalPrice: Double get() = quantity * unitPrice
  val totalCost: Double get() = quantity * unitCost
  val profit: Double get() = totalPrice - totalCost
}

data class CafeOrder(
  val id: String,
  val orderNumber: Int,
  val tableNumber: Int,
  val tableLocation: String,
  val waiterName: String,
  val timeAgo: String,
  val items: List<OrderItem>,
  val status: OrderStatus,
  val timestamp: Long = System.currentTimeMillis(),
  val isTakeaway: Boolean = false,
  val takeawayFee: Double = 0.0,
  val paymentStatus: PaymentStatus = PaymentStatus.PENDING,
  val paymentMethod: PaymentMethod? = null,
  val amountTendered: Double? = null,
  val changeGiven: Double? = null,
  val transactionRef: String? = null,
  val paidAt: Long? = null,
  val cashierVerified: Boolean = false,
  val cashierVerifiedBy: String? = null,
  val cashierVerifiedAt: Long? = null,
  val cashierVerificationMethod: PaymentMethod? = null,
  val cashierNote: String? = null,
  val bankTransferRef: String? = null,
  val isSyncedToCloud: Boolean = false,
  val syncPending: Boolean = false,
  val totalSalePrice: Double = 0.0,
  val cogs: Double = 0.0,
  val netProfit: Double = 0.0
) {
  val subtotal: Double get() = items.sumOf { it.totalPrice }
  val total: Double get() = if (totalSalePrice > 0.0) totalSalePrice else subtotal + (if (isTakeaway) takeawayFee else 0.0)
  val totalCost: Double get() = if (cogs > 0.0) cogs else items.sumOf { it.totalCost }
  val grossProfit: Double get() = if (netProfit != 0.0) netProfit else (total - totalCost).coerceAtLeast(0.0)
  val profitMarginPercent: Double get() = if (total > 0) (grossProfit / total) * 100.0 else 0.0
}

data class InventoryItem(
  val itemName: String,
  val currentStock: Double,
  val unitCost: Double,
  val lowStockThreshold: Double,
  val unit: String = "units",
  val updatedAt: Long = 0L
) {
  val isLowStock: Boolean get() = currentStock <= lowStockThreshold && currentStock > 0.0
  val isOutOfStock: Boolean get() = currentStock <= 0.0
  val totalValuation: Double get() = currentStock * unitCost
}

data class RecipeItem(
  val menuItemId: String,
  val inventoryItemName: String,
  val quantityNeeded: Double
)

data class LowStockAlert(
  val id: String = java.util.UUID.randomUUID().toString(),
  val itemName: String,
  val currentStock: Double,
  val threshold: Double,
  val unit: String = "units",
  val timestamp: Long = System.currentTimeMillis()
)

sealed class OrderPlacementResult {
  data class Success(
    val order: CafeOrder,
    val lowStockAlerts: List<LowStockAlert> = emptyList()
  ) : OrderPlacementResult()

  data class InsufficientStock(
    val itemName: String,
    val required: Double,
    val available: Double,
    val message: String
  ) : OrderPlacementResult()

  data class Error(val message: String) : OrderPlacementResult()
}

fun parseSafeStockNumber(raw: String): Double? {
  val normalized = raw.trim().replace(',', '.')
  if (normalized.isEmpty()) return null
  val parsed = normalized.toDoubleOrNull() ?: return null
  if (!parsed.isFinite() || parsed < 0.0) return null
  return parsed
}

data class MenuItem(
  val id: String,
  val name: String,
  val category: String,
  val price: Double,
  val description: String,
  val isAvailable: Boolean = true,
  val imageRes: String = "",
  val costPrice: Double = price * 0.45,
  val stockQuantity: Int = 50,
  val trackStock: Boolean = false,
  val lowStockThreshold: Int = 10,
  val updatedAt: Long = 0L
) {
  val unitProfit: Double get() = (price - costPrice).coerceAtLeast(0.0)
  val profitMarginPercent: Double get() = if (price > 0) ((price - costPrice) / price) * 100.0 else 0.0
  val isLowStock: Boolean get() = trackStock && stockQuantity <= lowStockThreshold && stockQuantity > 0
  val isOutOfStock: Boolean get() = trackStock && stockQuantity <= 0
  val totalInventoryCostValue: Double get() = stockQuantity * costPrice
  val potentialRevenue: Double get() = stockQuantity * price
  val potentialProfit: Double get() = stockQuantity * unitProfit
}

data class ProfitSummary(
  val totalRevenue: Double,
  val totalCostOfGoodsSold: Double,
  val grossProfit: Double,
  val profitMarginPercent: Double,
  val totalOrdersCount: Int,
  val totalItemsSold: Int,
  val totalInventoryValue: Double,
  val potentialInventoryRevenue: Double,
  val potentialInventoryProfit: Double,
  val lowStockCount: Int,
  val outOfStockCount: Int
)

data class MenuItemStockProfit(
  val item: MenuItem,
  val quantitySold: Int,
  val revenueGenerated: Double,
  val costOfGoodsSold: Double,
  val realizedProfit: Double,
  val profitMarginPercent: Double
)

data class WaiterProfile(
  val id: String,
  val name: String,
  val initial: String,
  val section: String = "ውስጥ", // "ውስጥ" (Main room) or "ውጪ" (Open Space)
  val pin: String = "1111",
  val phone: String = "",
  val ordersServedToday: Int = 0,
  val revenueGenerated: Double = 0.0,
  val isStarOfTheDay: Boolean = false,
  val starAwardedAt: Long? = null,
  val isRecognized: Boolean = false,
  val recognizedAt: Long? = null,
  val recognitionNote: String? = null
) {
  fun formattedStarTime(): String {
    val t = starAwardedAt ?: return ""
    val sdf = java.text.SimpleDateFormat("hh:mm a, MMM dd", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(t))
  }

  fun formattedRecognizedTime(): String {
    val t = recognizedAt ?: return ""
    val sdf = java.text.SimpleDateFormat("hh:mm a, MMM dd", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(t))
  }
}

data class CafeTable(
  val id: String,
  val number: Int,
  val room: String, // "Main room" or "Open Space"
  val isOccupied: Boolean = false,
  val cleanliness: TableCleanliness = TableCleanliness.CLEAN,
  val assignedWaiter: String? = null,
  val activeOrderId: String? = null
)

data class HistoricalServedSection(
  val tableTitle: String,
  val amount: Double,
  val itemsSummary: List<String>
)

data class WaiterReportEntry(
  val waiter: WaiterProfile,
  val servedSections: List<HistoricalServedSection>
)

fun todayDateLabel(timestampMs: Long = System.currentTimeMillis()): String {
  return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(timestampMs))
}

fun isTimestampOnDate(timestampMs: Long, dateLabel: String): Boolean {
  if (dateLabel.isBlank()) return true
  return todayDateLabel(timestampMs) == dateLabel.trim()
}

fun normalizeWaiterKey(waiterName: String): String {
  val stripped = waiterName.takeWhile { it != '(' }.trim()
  return stripped.ifBlank { waiterName.trim() }
    .replace(Regex("\\s+"), " ")
    .lowercase(java.util.Locale.ROOT)
}

fun doesWaiterMatch(first: String, second: String): Boolean {
  val fFull = first.trim().replace(Regex("\\s+"), " ").lowercase(java.util.Locale.ROOT)
  val sFull = second.trim().replace(Regex("\\s+"), " ").lowercase(java.util.Locale.ROOT)
  if (fFull.isEmpty() || sFull.isEmpty()) return false
  if (fFull == sFull) return true
  val fKey = normalizeWaiterKey(first)
  val sKey = normalizeWaiterKey(second)
  return fKey.isNotEmpty() && sKey.isNotEmpty() && fKey == sKey
}

fun effectivePaymentMethod(order: CafeOrder): PaymentMethod? {
  return order.cashierVerificationMethod ?: order.paymentMethod
}

fun formatEtbAmount(amount: Double): String {
  val rounded = kotlin.math.round(amount * 100.0) / 100.0
  return if (kotlin.math.abs(rounded - rounded.toLong().toDouble()) < 0.005) {
    rounded.toLong().toString()
  } else {
    String.format(java.util.Locale.US, "%.2f", rounded)
  }
}

enum class ShiftReconciliationSyncState {
  IDLE,
  SYNCING,
  SYNCED,
  PENDING_RETRY,
  ERROR
}

sealed interface ShiftSubmitResult {
  data class Submitted(val reconciliation: WaiterShiftReconciliation) : ShiftSubmitResult
  data class BlockedUnpaidOrders(val unpaidCount: Int, val unpaidAmount: Double) : ShiftSubmitResult
}

fun buildReconciliationId(dateLabel: String, waiterName: String): String {
  val safeDate = dateLabel.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
  val baseName = normalizeWaiterKey(waiterName).ifBlank { waiterName.trim().lowercase(java.util.Locale.ROOT) }
  val asciiName = baseName.replace(Regex("[^a-z0-9]+"), "_").trim('_')
  val suffix = asciiName.ifBlank { baseName.hashCode().toUInt().toString(16) }
  return "recon_${safeDate}_${suffix}".take(120)
}

data class WaiterShiftReconciliation(
  val waiterId: String,
  val waiterName: String,
  val dateLabel: String,
  val totalOrders: Int,
  val totalRevenue: Double,
  val cashOrdersCount: Int,
  val cashRevenue: Double,
  val telebirrOrdersCount: Int,
  val telebirrRevenue: Double,
  val cbeOrdersCount: Int,
  val cbeRevenue: Double,
  val takeawayFees: Double,
  val unpaidOrdersCount: Int,
  val unpaidRevenue: Double,
  val countedCash: Double = 0.0,
  val discrepancy: Double = 0.0,
  val isSubmitted: Boolean = false,
  val submittedTimestamp: Long? = null,
  val note: String = "",
  val id: String = buildReconciliationId(dateLabel, waiterName),
  val cashierVerified: Boolean = false,
  val cashierVerifiedBy: String? = null,
  val cashierVerifiedAt: Long? = null,
  val collectedCashByCashier: Double = 0.0,
  val verifiedDigitalAmount: Double = 0.0,
  val cashierNote: String = ""
) {
  val paidOrdersCount: Int get() = (totalOrders - unpaidOrdersCount).coerceAtLeast(0)
  val digitalRevenue: Double get() = telebirrRevenue + cbeRevenue
  val unspecifiedPaidRevenue: Double get() = (totalRevenue - (cashRevenue + digitalRevenue)).coerceAtLeast(0.0)
  val expectedCollectedTotal: Double get() = totalRevenue
  val cashierCashVariance: Double get() = collectedCashByCashier - cashRevenue
}

enum class ServewareType(val labelEn: String, val labelAm: String) {
  DISH("Dish / Plate", "ሳህን"),
  CUP("Cup", "ኩባያ / ስኒ"),
  FORK("Fork", "ሹካ"),
  SPOON("Spoon", "ማንኪያ"),
  JUICE_GLASS("Juice Glass", "የጁስ ብርጭቆ")
}

enum class ServewareStatus(val labelEn: String, val labelAm: String) {
  ISSUED("With Waiter / Table", "በአስተናጋጅ / ጠረጴዛ ላይ"),
  WAITER_COLLECTED("Collected by Waiter", "በአስተናጋጅ ተሰብስቧል"),
  CASHIER_VERIFIED("Verified by Cashier", "በካሼር ተረጋግጧል")
}

data class ServewareBundle(
  val dishes: Int = 0,
  val cups: Int = 0,
  val forks: Int = 0,
  val spoons: Int = 0,
  val juiceGlasses: Int = 0
) {
  val totalPieces: Int get() = dishes + cups + forks + spoons + juiceGlasses
  fun isEmpty(): Boolean = totalPieces <= 0

  fun countFor(type: ServewareType): Int = when (type) {
    ServewareType.DISH -> dishes
    ServewareType.CUP -> cups
    ServewareType.FORK -> forks
    ServewareType.SPOON -> spoons
    ServewareType.JUICE_GLASS -> juiceGlasses
  }

  fun withCount(type: ServewareType, value: Int): ServewareBundle {
    val safe = value.coerceAtLeast(0)
    return when (type) {
      ServewareType.DISH -> copy(dishes = safe)
      ServewareType.CUP -> copy(cups = safe)
      ServewareType.FORK -> copy(forks = safe)
      ServewareType.SPOON -> copy(spoons = safe)
      ServewareType.JUICE_GLASS -> copy(juiceGlasses = safe)
    }
  }

  operator fun plus(other: ServewareBundle): ServewareBundle = ServewareBundle(
    dishes = (dishes + other.dishes).coerceAtLeast(0),
    cups = (cups + other.cups).coerceAtLeast(0),
    forks = (forks + other.forks).coerceAtLeast(0),
    spoons = (spoons + other.spoons).coerceAtLeast(0),
    juiceGlasses = (juiceGlasses + other.juiceGlasses).coerceAtLeast(0)
  )

  fun formatSummaryAm(): String {
    val parts = mutableListOf<String>()
    if (dishes > 0) parts.add("$dishes ሳህን")
    if (cups > 0) parts.add("$cups ኩባያ")
    if (forks > 0) parts.add("$forks ሹካ")
    if (spoons > 0) parts.add("$spoons ማንኪያ")
    if (juiceGlasses > 0) parts.add("$juiceGlasses ብርጭቆ")
    return if (parts.isEmpty()) "ምንም ዕቃ የለም" else parts.joinToString(" • ")
  }
}

data class ServewareControlRecord(
  val id: String,
  val orderId: String,
  val orderNumber: Int,
  val tableNumber: Int,
  val tableLocation: String,
  val waiterName: String,
  val foodSummary: String,
  val expected: ServewareBundle,
  val waiterCollected: ServewareBundle = ServewareBundle(),
  val cashierVerifiedCounts: ServewareBundle = ServewareBundle(),
  val status: ServewareStatus = ServewareStatus.ISSUED,
  val createdAt: Long = System.currentTimeMillis(),
  val collectedByWaiterAt: Long? = null,
  val waiterNote: String = "",
  val verifiedByCashierName: String? = null,
  val verifiedAt: Long? = null,
  val cashierNote: String = ""
) {
  val missingDishes: Int get() = if (status == ServewareStatus.CASHIER_VERIFIED) (expected.dishes - cashierVerifiedCounts.dishes).coerceAtLeast(0) else 0
  val missingCups: Int get() = if (status == ServewareStatus.CASHIER_VERIFIED) (expected.cups - cashierVerifiedCounts.cups).coerceAtLeast(0) else 0
  val missingForks: Int get() = if (status == ServewareStatus.CASHIER_VERIFIED) (expected.forks - cashierVerifiedCounts.forks).coerceAtLeast(0) else 0
  val missingSpoons: Int get() = if (status == ServewareStatus.CASHIER_VERIFIED) (expected.spoons - cashierVerifiedCounts.spoons).coerceAtLeast(0) else 0
  val missingJuiceGlasses: Int get() = if (status == ServewareStatus.CASHIER_VERIFIED) (expected.juiceGlasses - cashierVerifiedCounts.juiceGlasses).coerceAtLeast(0) else 0
  val totalMissing: Int get() = missingDishes + missingCups + missingForks + missingSpoons + missingJuiceGlasses
  val hasDiscrepancy: Boolean get() = totalMissing > 0
}

const val CURRENCY_CODE = "ETB"
fun formatPrice(amount: Double): String = "${amount.toInt()} ብር"

fun getRoomAmharic(room: String): String = when (room) {
  "Main room", "ውስጥ" -> "ውስጥ (ዋና አዳራሽ)"
  "Open Space", "ውጪ" -> "ውጪ (ክፍት ቦታ)"
  else -> room
}

/**
 * Takeaway packaging fee per drink in Ethiopian Birr (ETB).
 * Each takeaway drink (coffee, tea, juice, soft drink) is charged 10 Birr.
 */
const val TAKEAWAY_DRINK_FEE_RATE: Double = 10.0

/**
 * Identifies whether a menu item or order item is a drink.
 */
fun isDrinkItem(menuItemId: String, name: String, category: String? = null): Boolean {
  val cat = category?.lowercase() ?: ""
  if (cat.contains("መጠጥ") || cat.contains("ጁስ") || cat.contains("drink") ||
      cat.contains("beverage") || cat.contains("coffee") || cat.contains("tea") || cat.contains("juice")) {
    return true
  }

  // Catalog item IDs in Gahwa Cafe:
  // m1..m10: Hot drinks (ቡና፣ ማኪያቶ፣ ሻይ፣ ወተት፣ ቀሽር፣ ለውዝ...)
  // m59..m71: Fresh juices and soft drinks (አቮካዶ፣ ማንጎ፣ ስፕሪስ፣ ውሃ፣ ለስላሳ...)
  val idNum = menuItemId.removePrefix("m").toIntOrNull()
  if (idNum != null && ((idNum in 1..10) || (idNum in 59..71))) {
    return true
  }

  val n = name.lowercase()
  return n.contains("coffee") || n.contains("buna") || n.contains("ቡና") ||
      n.contains("tea") || n.contains("shai") || n.contains("ሻይ") ||
      n.contains("macchiato") || n.contains("ማኪያቶ") ||
      n.contains("milk") || n.contains("ወተት") ||
      n.contains("kashir") || n.contains("ቀሽር") ||
      n.contains("pent") || n.contains("ለውዝ") ||
      n.contains("juice") || n.contains("ጁስ") ||
      n.contains("water") || n.contains("ውሃ") ||
      n.contains("drink") || n.contains("መጠጥ") ||
      n.contains("ለስላሳ") || n.contains("sprice") || n.contains("spris") ||
      n.contains("ስፕሪስ") || n.contains("እስፐርስ") || n.contains("አስፐሪስ") ||
      n.contains("telba") || n.contains("ተልባ") ||
      n.contains("punch") || n.contains("ፑንች") ||
      n.contains("mango") || n.contains("ማንጎ") ||
      n.contains("avocado") || n.contains("አቮካዶ") ||
      n.contains("habhab") || n.contains("ሀብሀብ") ||
      n.contains("pineapple") || n.contains("አናናስ")
}

fun isDrinkItem(item: MenuItem): Boolean {
  return isDrinkItem(item.id, item.name, item.category)
}

fun isDrinkItem(item: OrderItem, category: String? = null): Boolean {
  return isDrinkItem(item.menuItemId, item.name, category)
}

/**
 * Counts how many total drinks are in the item list.
 */
fun calculateTakeawayDrinkCount(items: List<OrderItem>, menuCatalog: List<MenuItem>? = null): Int {
  val menuMap = menuCatalog?.associateBy { it.id } ?: emptyMap()
  return items.sumOf { orderItem ->
    val menuItem = menuMap[orderItem.menuItemId]
    val isDrink = if (menuItem != null) {
      isDrinkItem(menuItem)
    } else {
      isDrinkItem(orderItem)
    }
    if (isDrink) orderItem.quantity else 0
  }
}

/**
 * Calculates takeaway fee: 10 Birr for each takeaway drink.
 */
fun calculateTakeawayFee(items: List<OrderItem>, menuCatalog: List<MenuItem>? = null): Double {
  return calculateTakeawayDrinkCount(items, menuCatalog) * TAKEAWAY_DRINK_FEE_RATE
}

/**
 * Automatically derives expected dine-in serveware (dishes, cups, forks, spoons, juice glasses)
 * based on the ordered food/drink items and quantities. Takeaway orders/packaged units require
 * zero returnable serveware.
 */
fun calculateExpectedServeware(
  items: List<OrderItem>,
  menuCatalog: List<MenuItem>? = null,
  isTakeaway: Boolean = false
): ServewareBundle {
  if (isTakeaway) return ServewareBundle()

  val menuMap = menuCatalog?.associateBy { it.id } ?: emptyMap()
  var dishes = 0
  var cups = 0
  var forks = 0
  var spoons = 0
  var juiceGlasses = 0

  for (item in items) {
    val qty = (item.quantity - item.packagedQuantity).coerceAtLeast(0)
    if (qty <= 0) continue

    val menuItem = menuMap[item.menuItemId]
    val idNum = item.menuItemId.removePrefix("m").toIntOrNull()
    val nameLower = item.name.lowercase()
    val catLower = menuItem?.category?.lowercase().orEmpty()

    when {
      // Standalone bread, injera, or takeaway fee packaging -> no extra serveware plate
      idNum in listOf(27, 28, 29) ||
        nameLower.contains("take away") ||
        nameLower == "bred (ዳቦ)" ||
        nameLower == "enjara (እንጀራ)" -> Unit

      // Hot Drinks (coffee, macchiato, milk, tea, kashir, pent, sprice) -> Cup + Spoon
      (idNum != null && idNum in 1..10) ||
        catLower.contains("ትኩስ መጠጦች") ||
        nameLower.contains("coffee") || nameLower.contains("buna") || nameLower.contains("ቡና") ||
        nameLower.contains("macchiato") || nameLower.contains("ማኪያቶ") ||
        nameLower.contains("tea") || nameLower.contains("ሻይ") ||
        nameLower.contains("milk") || nameLower.contains("ወተት") ||
        nameLower.contains("kashir") || nameLower.contains("ቀሽር") ||
        nameLower.contains("pent") || nameLower.contains("ለውዝ") ||
        nameLower.contains("አስፐሪስ") -> {
        cups += qty
        spoons += qty
      }

      // Fresh Juices (avocado, mango, spris, telba, pineapple, habhab, fruit punch) -> Juice Glass + Spoon
      (idNum != null && idNum in 59..67) ||
        nameLower.contains("juice") || nameLower.contains("ጁስ") ||
        nameLower.contains("avocado") || nameLower.contains("አቮካዶ") ||
        nameLower.contains("mango") || nameLower.contains("ማንጎ") ||
        nameLower.contains("sprice") || nameLower.contains("spris") || nameLower.contains("እስፐርስ") || nameLower.contains("ስፕሪስ") ||
        nameLower.contains("telba") || nameLower.contains("ተልባ") ||
        nameLower.contains("pineapple") || nameLower.contains("አናናስ") ||
        nameLower.contains("habhab") || nameLower.contains("ሀብሀብ") ||
        nameLower.contains("punch") || nameLower.contains("ፑንች") -> {
        juiceGlasses += qty
        spoons += qty
      }

      // Bottled Water & Soft Drinks (dine-in) -> Glass
      (idNum != null && idNum in 68..71) ||
        nameLower.contains("water") || nameLower.contains("ውሃ") ||
        nameLower.contains("soft drink") || nameLower.contains("ለስላሳ") -> {
        juiceGlasses += qty
      }

      // Pasta -> Dish + Fork
      idNum in listOf(18, 35, 36, 37, 51) ||
        nameLower.contains("pasta") || nameLower.contains("ፓስታ") -> {
        dishes += qty
        forks += qty
      }

      // Rice -> Dish + Fork + Spoon
      idNum in listOf(38, 39, 40) ||
        nameLower.contains("rice") || nameLower.contains("ሩዝ") -> {
        dishes += qty
        forks += qty
        spoons += qty
      }

      // Stews, Shiro, Tegabino, Ful, Misir, Ergo -> Dish + Spoon
      idNum in listOf(13, 14, 19, 30, 31, 32, 33, 34, 46, 50) ||
        nameLower.contains("ful") || nameLower.contains("ፉል") ||
        nameLower.contains("shiro") || nameLower.contains("ሽሮ") ||
        nameLower.contains("tegabino") || nameLower.contains("ተጋቢኖ") ||
        nameLower.contains("misir") || nameLower.contains("ምስር") ||
        nameLower.contains("ergo") || nameLower.contains("እርጎ") -> {
        dishes += qty
        spoons += qty
      }

      // All other food (Eggs, Firfir, Chechebsa, Fatira, Sandwich, Cake, Specials, Fish) -> Dish + Fork
      else -> {
        dishes += qty
        forks += qty
      }
    }
  }

  return ServewareBundle(
    dishes = dishes,
    cups = cups,
    forks = forks,
    spoons = spoons,
    juiceGlasses = juiceGlasses
  )
}

data class MenuItemStockAvailability(
  val isAvailable: Boolean,
  val maxAddableQty: Int,
  val blockingReason: String? = null,
  val missingIngredient: String? = null
)

/**
 * Evaluates whether each [MenuItem] can be added to the active [cart] (and how many more units),
 * validating BOTH [MenuItem.isAvailable] / [MenuItem.stockQuantity] AND all recipe ingredients
 * against [inventory] after subtracting quantities already reserved by items in [cart].
 */
fun calculateMenuItemAvailability(
  menuItems: List<MenuItem>,
  recipes: List<RecipeItem>,
  inventory: List<InventoryItem>,
  cart: Map<String, Int> = emptyMap()
): Map<String, MenuItemStockAvailability> {
  val invByName = inventory.associateBy { it.itemName.trim().lowercase() }
  val recipesByMenuId = recipes.groupBy { it.menuItemId }

  // Reserve ingredients already in the current cart
  val reservedByInvKey = mutableMapOf<String, Double>()
  for ((cartMenuId, cartQty) in cart) {
    if (cartQty <= 0) continue
    val itemRecipes = recipesByMenuId[cartMenuId].orEmpty()
    if (itemRecipes.isNotEmpty()) {
      for (rec in itemRecipes) {
        val key = rec.inventoryItemName.trim().lowercase()
        reservedByInvKey[key] = (reservedByInvKey[key] ?: 0.0) + (rec.quantityNeeded * cartQty)
      }
    } else {
      val menuNameKey = menuItems.find { it.id == cartMenuId }?.name?.trim()?.lowercase()
      if (menuNameKey != null && invByName.containsKey(menuNameKey)) {
        reservedByInvKey[menuNameKey] = (reservedByInvKey[menuNameKey] ?: 0.0) + cartQty.toDouble()
      }
    }
  }

  return menuItems.associate { item ->
    val inCart = cart[item.id] ?: 0
    if (!item.isAvailable) {
      return@associate item.id to MenuItemStockAvailability(
        isAvailable = false,
        maxAddableQty = 0,
        blockingReason = "${item.name} አልቋል / በአሁኑ ጊዜ አይገኝም (Item is currently unavailable)"
      )
    }

    var maxAddable = Int.MAX_VALUE
    var reason: String? = null
    var missingIng: String? = null

    if (item.trackStock) {
      val remainingDirect = (item.stockQuantity - inCart).coerceAtLeast(0)
      if (remainingDirect <= 0) {
        return@associate item.id to MenuItemStockAvailability(
          isAvailable = false,
          maxAddableQty = 0,
          blockingReason = "${item.name} ክምችት አልቋል (Out of stock: 0 remaining)"
        )
      }
      maxAddable = minOf(maxAddable, remainingDirect)
    }

    val itemRecipes = recipesByMenuId[item.id].orEmpty()
    if (itemRecipes.isNotEmpty() && invByName.isNotEmpty()) {
      for (rec in itemRecipes) {
        if (rec.quantityNeeded <= 0.0) continue
        val inv = invByName[rec.inventoryItemName.trim().lowercase()] ?: continue
        val reserved = reservedByInvKey[inv.itemName.trim().lowercase()] ?: 0.0
        val remainingStock = (inv.currentStock - reserved).coerceAtLeast(0.0)
        val possibleUnits = kotlin.math.floor((remainingStock + 1e-6) / rec.quantityNeeded).toInt()
        if (possibleUnits <= 0) {
          return@associate item.id to MenuItemStockAvailability(
            isAvailable = false,
            maxAddableQty = 0,
            blockingReason = "የምግብ ግብዓት አልቋል: ${inv.itemName} (Insufficient ${inv.itemName}: ${remainingStock} ${inv.unit} left)",
            missingIngredient = inv.itemName
          )
        }
        if (possibleUnits < maxAddable) {
          maxAddable = possibleUnits
          reason = "የ${inv.itemName} ክምችት የቀረው ለ$possibleUnits ብቻ ነው"
          missingIng = inv.itemName
        }
      }
    } else if (invByName.isNotEmpty()) {
      val fallbackInv = invByName[item.name.trim().lowercase()]
      if (fallbackInv != null) {
        val reserved = reservedByInvKey[fallbackInv.itemName.trim().lowercase()] ?: 0.0
        val remainingStock = (fallbackInv.currentStock - reserved).coerceAtLeast(0.0)
        val possibleUnits = kotlin.math.floor(remainingStock + 1e-6).toInt()
        if (possibleUnits <= 0) {
          return@associate item.id to MenuItemStockAvailability(
            isAvailable = false,
            maxAddableQty = 0,
            blockingReason = "የክምችት እቃ አልቋል: ${fallbackInv.itemName} (Out of stock)",
            missingIngredient = fallbackInv.itemName
          )
        }
        maxAddable = minOf(maxAddable, possibleUnits)
      }
    }

    val normalizedMax = if (maxAddable == Int.MAX_VALUE) 999 else maxAddable.coerceAtLeast(0)
    item.id to MenuItemStockAvailability(
      isAvailable = normalizedMax > 0,
      maxAddableQty = normalizedMax,
      blockingReason = if (normalizedMax <= 0) reason ?: "${item.name} ክምችት አልቋል" else null,
      missingIngredient = missingIng
    )
  }
}



