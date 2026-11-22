package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CafeOrder
import com.example.model.MenuItem
import com.example.model.MenuItemStockProfit
import com.example.model.ProfitSummary
import com.example.ui.CafeViewModel
import com.example.ui.theme.AdaptiveContainer
import com.example.ui.theme.GahwaCardBg
import com.example.ui.theme.GahwaCardInnerBg
import com.example.ui.theme.GahwaDialogBg
import com.example.ui.theme.GahwaGold
import com.example.ui.theme.GahwaGreen
import com.example.ui.theme.GahwaSolidCardBorder
import com.example.ui.theme.GahwaTextMuted
import com.example.ui.theme.GahwaTextPrimary
import com.example.ui.theme.GahwaTextSecondary
import com.example.ui.theme.HbCaramel
import com.example.ui.theme.HbDarkRoast
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import com.example.ui.theme.ProvideSafeTextToolbar
import kotlinx.coroutines.launch

@Composable
fun StockAndProfitTabContent(
  viewModel: CafeViewModel,
  menuItems: List<MenuItem>,
  orders: List<CafeOrder>,
  snackbarHostState: SnackbarHostState,
  modifier: Modifier = Modifier
) {
  val scope = rememberCoroutineScope()
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf("ሁሉም (All)") }
  var selectedStockFilter by remember { mutableStateOf("All") } // "All", "LOW", "OUT", "IN"
  var editingStockItem by remember { mutableStateOf<MenuItem?>(null) }

  // Dynamically calculate profit metrics & stock profits
  val profitSummary = remember(menuItems, orders) {
    viewModel.getProfitSummary()
  }

  val stockProfitList = remember(menuItems, orders) {
    viewModel.getMenuItemStockProfits()
  }

  // Filter items
  val filteredItems = remember(stockProfitList, searchQuery, selectedCategory, selectedStockFilter) {
    stockProfitList.filter { stockProfit ->
      val item = stockProfit.item
      val matchesSearch = searchQuery.isBlank() ||
        item.name.contains(searchQuery, ignoreCase = true) ||
        item.category.contains(searchQuery, ignoreCase = true) ||
        item.description.contains(searchQuery, ignoreCase = true)

      val matchesCategory = selectedCategory == "ሁሉም (All)" || item.category == selectedCategory

      val matchesStock = when (selectedStockFilter) {
        "LOW" -> item.isLowStock
        "OUT" -> item.isOutOfStock
        "IN" -> item.trackStock && !item.isLowStock && !item.isOutOfStock
        else -> true
      }

      matchesSearch && matchesCategory && matchesStock
    }
  }

  val categories = remember(menuItems) {
    listOf("ሁሉም (All)") + menuItems.map { it.category }.distinct()
  }

  var selectedSubTab by remember { mutableIntStateOf(0) } // 0: Menu Margins, 1: Raw Inventory, 2: Recipe Matrix

  AdaptiveContainer(modifier = modifier.fillMaxSize()) { spec ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 1120.dp)
          .fillMaxWidth()
          .fillMaxHeight()
          .padding(horizontal = if (spec.isTabletOrWide) 24.dp else 16.dp)
      ) {
    // 3-Way Sub-Navigation Tabs Row
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 12.dp)
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      FilterChip(
        selected = selectedSubTab == 0,
        onClick = { selectedSubTab = 0 },
        label = { Text("ሜኑ እና ትርፍ (Menu Margins)", fontSize = 12.sp, fontWeight = if (selectedSubTab == 0) FontWeight.Bold else FontWeight.Normal) },
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp)) },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = HbCaramel,
          selectedLabelColor = HbFrothWhite,
          selectedLeadingIconColor = HbFrothWhite,
          containerColor = HbWarmCream,
          labelColor = HbDarkRoast
        ),
        border = BorderStroke(1.dp, if (selectedSubTab == 0) HbCaramel else GahwaSolidCardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("subtab_menu_margins")
      )

      FilterChip(
        selected = selectedSubTab == 1,
        onClick = { selectedSubTab = 1 },
        label = { Text("የጥሬ ዕቃ ክምችት (Inventory Table)", fontSize = 12.sp, fontWeight = if (selectedSubTab == 1) FontWeight.Bold else FontWeight.Normal) },
        leadingIcon = { Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(16.dp)) },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = HbCaramel,
          selectedLabelColor = HbFrothWhite,
          selectedLeadingIconColor = HbFrothWhite,
          containerColor = HbWarmCream,
          labelColor = HbDarkRoast
        ),
        border = BorderStroke(1.dp, if (selectedSubTab == 1) HbCaramel else GahwaSolidCardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("subtab_raw_inventory")
      )

      FilterChip(
        selected = selectedSubTab == 2,
        onClick = { selectedSubTab = 2 },
        label = { Text("የአዘገጃጀት ማትሪክስ (Recipe Matrix)", fontSize = 12.sp, fontWeight = if (selectedSubTab == 2) FontWeight.Bold else FontWeight.Normal) },
        leadingIcon = { Icon(Icons.Default.RestaurantMenu, contentDescription = null, modifier = Modifier.size(16.dp)) },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = HbCaramel,
          selectedLabelColor = HbFrothWhite,
          selectedLeadingIconColor = HbFrothWhite,
          containerColor = HbWarmCream,
          labelColor = HbDarkRoast
        ),
        border = BorderStroke(1.dp, if (selectedSubTab == 2) HbCaramel else GahwaSolidCardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("subtab_recipe_matrix")
      )
    }

    when (selectedSubTab) {
      1 -> {
        RawInventoryTabContent(
          viewModel = viewModel,
          snackbarHostState = snackbarHostState,
          modifier = Modifier.weight(1f)
        )
      }
      2 -> {
        RecipeMatrixTabContent(
          viewModel = viewModel,
          menuItems = menuItems,
          snackbarHostState = snackbarHostState,
          modifier = Modifier.weight(1f)
        )
      }
      else -> {
        LazyColumn(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
    // 1. Header Banner & Quick Insights
    item {
      StockProfitHeaderBanner(
        profitSummary = profitSummary,
        totalItemsCount = menuItems.size
      )
    }

    // 2. Financial & Inventory KPI Cards Grid
    item {
      FinancialMetricsGrid(
        profitSummary = profitSummary,
        isExpandedWidth = spec.isExpandedWidth
      )
    }

    // 3. Search and Filter Bar
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Search Input
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("ሜኑ ወይም ምድብ በስም ይፈልጉ (Search Menu Item)...", color = GahwaTextMuted, fontSize = 13.sp) },
          leadingIcon = {
            Icon(Icons.Default.Search, contentDescription = "Search", tint = HbCaramel)
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Default.Close, contentDescription = "Clear Search", tint = GahwaTextMuted)
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GahwaTextPrimary,
            unfocusedTextColor = GahwaTextPrimary,
            focusedContainerColor = HbFrothWhite,
            unfocusedContainerColor = HbFrothWhite,
            focusedBorderColor = HbCaramel,
            unfocusedBorderColor = GahwaSolidCardBorder
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("stock_search_input")
        )

        // Stock Health Status Filter Chips
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          StockFilterChip(
            label = "ሁሉም (${stockProfitList.size})",
            isSelected = selectedStockFilter == "All",
            onClick = { selectedStockFilter = "All" }
          )
          StockFilterChip(
            label = "ዝቅተኛ ክምችት (${profitSummary.lowStockCount})",
            isSelected = selectedStockFilter == "LOW",
            highlightColor = Color(0xFFD97706),
            onClick = { selectedStockFilter = "LOW" }
          )
          StockFilterChip(
            label = "ያለቀ (${profitSummary.outOfStockCount})",
            isSelected = selectedStockFilter == "OUT",
            highlightColor = Color(0xFFDC2626),
            onClick = { selectedStockFilter = "OUT" }
          )
          StockFilterChip(
            label = "በቂ ክምችት",
            isSelected = selectedStockFilter == "IN",
            highlightColor = GahwaGreen,
            onClick = { selectedStockFilter = "IN" }
          )
        }

        // Category Filter Chips
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          categories.forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = cat },
              label = { Text(cat, fontSize = 12.sp, fontWeight = if (selectedCategory == cat) FontWeight.Bold else FontWeight.Normal) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = HbCaramel,
                selectedLabelColor = HbFrothWhite,
                containerColor = HbWarmCream,
                labelColor = HbDarkRoast
              ),
              border = BorderStroke(1.dp, if (selectedCategory == cat) HbCaramel else GahwaSolidCardBorder),
              shape = RoundedCornerShape(12.dp)
            )
          }
        }
      }
    }

    // 4. Items List Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "የእያንዳንዱ ሜኑ ክምችትና ትርፍ (${filteredItems.size})",
          color = GahwaTextPrimary,
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold
        )

        Text(
          text = "በአንድ ንክኪ ይሙሉ / ያስተካክሉ",
          color = GahwaTextSecondary,
          fontSize = 12.sp
        )
      }
    }

    // 5. Item Cards
    if (filteredItems.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
          border = BorderStroke(1.dp, GahwaSolidCardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
          ) {
            Icon(
              imageVector = Icons.Default.Search,
              contentDescription = null,
              tint = HbCaramel,
              modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "የተፈለገው ሜኑ በክምችት ዝርዝር ውስጥ አልተገኘም",
              color = GahwaTextPrimary,
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp,
              textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "የፍለጋ ቃሉን ወይም የማጣሪያ ምርጫውን ይቀይሩ",
              color = GahwaTextSecondary,
              fontSize = 12.sp
            )
          }
        }
      }
    } else if (spec.isTabletOrWide) {
      items(filteredItems.chunked(2), key = { row -> row.joinToString("-") { it.item.id } }) { rowItems ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          rowItems.forEach { stockProfit ->
            MenuItemStockCard(
              stockProfit = stockProfit,
              onQuickRestock = { addQty ->
                viewModel.restockMenuItem(stockProfit.item.id, addQty)
                scope.launch {
                  snackbarHostState.showSnackbar("የ${stockProfit.item.name} ክምችት +$addQty ተጨምሯል!")
                }
              },
              onToggleAvailability = {
                viewModel.toggleMenuItemAvailability(stockProfit.item.id)
              },
              onEditStock = {
                editingStockItem = stockProfit.item
              },
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
            )
          }
          if (rowItems.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    } else {
      items(filteredItems, key = { it.item.id }) { stockProfit ->
        MenuItemStockCard(
          stockProfit = stockProfit,
          onQuickRestock = { addQty ->
            viewModel.restockMenuItem(stockProfit.item.id, addQty)
            scope.launch {
              snackbarHostState.showSnackbar("የ${stockProfit.item.name} ክምችት +$addQty ተጨምሯል!")
            }
          },
          onToggleAvailability = {
            viewModel.toggleMenuItemAvailability(stockProfit.item.id)
          },
          onEditStock = {
            editingStockItem = stockProfit.item
          }
        )
      }
    }

    // Quick shortcut under the menu stock list to switch to raw inventory table
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = HbWarmCream),
        border = BorderStroke(1.dp, Color(0xFFDEC3A6)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "የጥሬ ዕቃ ክምችት ሰንጠረዥ (Inventory Table)",
              color = HbDarkRoast,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "ጥሬ ዕቃዎችን (ቡና፣ ወተት፣ ስኳር ወዘተ) ለመጨመር እና ለማስተካከል",
              color = HbCaramel,
              fontSize = 11.5.sp
            )
          }
          Button(
            onClick = { selectedSubTab = 1 },
            colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
            shape = RoundedCornerShape(10.dp)
          ) {
            Text("ወደ ሰንጠረዥ ሂድ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(40.dp))
  }
  }
  }
    }
  }
  }
}

  // Stock & Cost Management Dialog
  editingStockItem?.let { targetItem ->
    ManageStockAndCostDialog(
      item = targetItem,
      onDismiss = { editingStockItem = null },
      onSave = { newStock, newCost, trackStock, threshold ->
        viewModel.updateMenuItemStockDetails(
          itemId = targetItem.id,
          stockQuantity = newStock,
          costPrice = newCost,
          trackStock = trackStock,
          lowStockThreshold = threshold
        )
        editingStockItem = null
        scope.launch {
          snackbarHostState.showSnackbar("የ${targetItem.name} ክምችትና ወጪ በተሳካ ሁኔታ ተስተካክሏል!")
        }
      }
    )
  }
}

// -------------------------------------------------------------
// Header Banner
// -------------------------------------------------------------
@Composable
private fun StockProfitHeaderBanner(
  profitSummary: ProfitSummary,
  totalItemsCount: Int
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = HbDarkRoast),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(20.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "የዕቃዎች ክምችት እና ትርፍ ማስተዳደሪያ",
            color = HbFrothWhite,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "የእያንዳንዱ ሜኑ ክምችት ቁጥጥር፣ የተሸጡ ዕቃዎች ወጪ (COGS) እና የተጣራ ትርፍ ስሌት",
            color = HbWarmCream,
            fontSize = 12.sp,
            lineHeight = 16.sp
          )
        }

        Box(
          modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(HbCaramel),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
            contentDescription = "Stock & Profit",
            tint = HbFrothWhite,
            modifier = Modifier.size(26.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      HorizontalDivider(color = Color(0xFF7A4A2B))
      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        QuickStatMiniBadge(
          label = "ጠቅላላ ሜኑ",
          value = "$totalItemsCount አይነቶች",
          color = HbFrothWhite
        )
        QuickStatMiniBadge(
          label = "ዝቅተኛ ክምችት",
          value = "${profitSummary.lowStockCount} ሜኑ",
          color = if (profitSummary.lowStockCount > 0) Color(0xFFFBBF24) else Color(0xFF4ADE80)
        )
        QuickStatMiniBadge(
          label = "ያለቀ ክምችት",
          value = "${profitSummary.outOfStockCount} ሜኑ",
          color = if (profitSummary.outOfStockCount > 0) Color(0xFFF87171) else Color(0xFF4ADE80)
        )
      }
    }
  }
}

@Composable
private fun QuickStatMiniBadge(
  label: String,
  value: String,
  color: Color
) {
  Column {
    Text(text = label, color = HbWarmCream, fontSize = 11.sp)
    Text(text = value, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
  }
}

// -------------------------------------------------------------
// Financial Metrics Grid (4 Key Metric Cards)
// -------------------------------------------------------------
@Composable
private fun FinancialMetricsGrid(
  profitSummary: ProfitSummary,
  isExpandedWidth: Boolean = false
) {
  val card1: @Composable (Modifier) -> Unit = { cardModifier ->
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = HbWarmCream),
      border = BorderStroke(1.dp, GahwaSolidCardBorder),
      modifier = cardModifier
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "የተገኘ ጠቅላላ ትርፍ",
            color = GahwaTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          )
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(Color(0xFFDCFCE7))
              .padding(horizontal = 6.dp, vertical = 2.dp)
          ) {
            Text(
              text = "+${String.format(java.util.Locale.US, "%.1f", profitSummary.profitMarginPercent)}%",
              color = Color(0xFF15803D),
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "${profitSummary.grossProfit.toInt()} ETB",
          color = Color(0xFF15803D),
          fontSize = 20.sp,
          fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = "የትርፍ ምጣኔ ከሽያጭ ገቢ",
          color = GahwaTextMuted,
          fontSize = 11.sp
        )
      }
    }
  }

  val card2: @Composable (Modifier) -> Unit = { cardModifier ->
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = HbWarmCream),
      border = BorderStroke(1.dp, GahwaSolidCardBorder),
      modifier = cardModifier
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "የሽያጭ ገቢ",
            color = GahwaTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          )
          Icon(
            imageVector = Icons.Default.Payments,
            contentDescription = null,
            tint = HbCaramel,
            modifier = Modifier.size(18.dp)
          )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "${profitSummary.totalRevenue.toInt()} ETB",
          color = HbDarkRoast,
          fontSize = 20.sp,
          fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = "ወጪ (COGS): ${profitSummary.totalCostOfGoodsSold.toInt()} ETB",
          color = Color(0xFFB91C1C),
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium
        )
      }
    }
  }

  val card3: @Composable (Modifier) -> Unit = { cardModifier ->
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = HbWarmCream),
      border = BorderStroke(1.dp, GahwaSolidCardBorder),
      modifier = cardModifier
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = "በክምችት ያለ ሀብት (በወጪ)",
          color = GahwaTextPrimary,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "${profitSummary.totalInventoryValue.toInt()} ETB",
          color = HbCaramel,
          fontSize = 18.sp,
          fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = "የሚጠበቅ ትርፍ: +${profitSummary.potentialInventoryProfit.toInt()} ETB",
          color = GahwaTextMuted,
          fontSize = 11.sp
        )
      }
    }
  }

  val card4: @Composable (Modifier) -> Unit = { cardModifier ->
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = HbWarmCream),
      border = BorderStroke(1.dp, GahwaSolidCardBorder),
      modifier = cardModifier
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = "የሙሉ ክምችት የመሸጫ ዋጋ",
          color = GahwaTextPrimary,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "${profitSummary.potentialInventoryRevenue.toInt()} ETB",
          color = HbDarkRoast,
          fontSize = 18.sp,
          fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = "ጠቅላላ የተሸጡ: ${profitSummary.totalItemsSold} ዕቃዎች",
          color = GahwaTextMuted,
          fontSize = 11.sp
        )
      }
    }
  }

  if (isExpandedWidth) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(IntrinsicSize.Max),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      card1(Modifier.weight(1f).fillMaxHeight())
      card2(Modifier.weight(1f).fillMaxHeight())
      card3(Modifier.weight(1f).fillMaxHeight())
      card4(Modifier.weight(1f).fillMaxHeight())
    }
  } else {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        card1(Modifier.weight(1f).fillMaxHeight())
        card2(Modifier.weight(1f).fillMaxHeight())
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        card3(Modifier.weight(1f).fillMaxHeight())
        card4(Modifier.weight(1f).fillMaxHeight())
      }
    }
  }
}

// -------------------------------------------------------------
// Individual Menu Item Stock & Profit Card
// -------------------------------------------------------------
@Composable
private fun MenuItemStockCard(
  stockProfit: MenuItemStockProfit,
  onQuickRestock: (Int) -> Unit,
  onToggleAvailability: () -> Unit,
  onEditStock: () -> Unit,
  modifier: Modifier = Modifier
) {
  val item = stockProfit.item

  val iconVector = when {
    item.category.contains("Coffee", ignoreCase = true) || item.category.contains("ትኩስ", ignoreCase = true) -> Icons.Default.LocalCafe
    item.category.contains("Drink", ignoreCase = true) || item.category.contains("መጠጥ", ignoreCase = true) -> Icons.Default.LocalBar
    item.category.contains("Breakfast", ignoreCase = true) || item.category.contains("ቁርስ", ignoreCase = true) -> Icons.Default.Fastfood
    else -> Icons.Default.Restaurant
  }

  // Stock status styling
  val (statusLabel, statusBg, statusTextColor) = when {
    !item.trackStock -> Triple("ክምችት አይቆጠርም", Color(0xFFF3F4F6), Color(0xFF4B5563))
    item.isOutOfStock -> Triple("❌ ክምችት አልቋል (0)", Color(0xFFFEE2E2), Color(0xFFDC2626))
    item.isLowStock -> Triple("⚠️ አነስተኛ (${item.stockQuantity} ቀርቷል)", Color(0xFFFEF3C7), Color(0xFFD97706))
    else -> Triple("✅ በቂ ክምችት (${item.stockQuantity} አለ)", Color(0xFFDCFCE7), Color(0xFF15803D))
  }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
    border = BorderStroke(
      1.dp,
      if (item.isOutOfStock) Color(0xFFFCA5A5) else if (item.isLowStock) Color(0xFFFCD34D) else GahwaSolidCardBorder
    ),
    modifier = modifier
      .fillMaxWidth()
      .testTag("stock_item_${item.id}")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
    ) {
      // Top Row: Icon, Title & Category, Status Badge & Availability Switch
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(HbFrothWhite)
            .border(1.dp, GahwaSolidCardBorder, RoundedCornerShape(12.dp)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = iconVector,
            contentDescription = null,
            tint = HbCaramel,
            modifier = Modifier.size(24.dp)
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.name,
            color = GahwaTextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = item.category,
            color = GahwaTextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        // Status Badge
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(statusBg)
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(
            text = statusLabel,
            color = statusTextColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Stock Level Visual Progress Bar (if tracked)
      if (item.trackStock) {
        val normalCapacity = (item.lowStockThreshold * 3).coerceAtLeast(50)
        val progressFraction = (item.stockQuantity.toFloat() / normalCapacity).coerceIn(0f, 1f)

        Column {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "የክምችት መጠን: ${item.stockQuantity} እቃዎች ቀርተዋል",
              color = GahwaTextMuted,
              fontSize = 11.sp
            )
            Text(
              text = "ማንቂያ: <= ${item.lowStockThreshold}",
              color = GahwaTextMuted,
              fontSize = 11.sp
            )
          }

          Spacer(modifier = Modifier.height(4.dp))

          LinearProgressIndicator(
            progress = { progressFraction },
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(3.dp)),
            color = if (item.isOutOfStock) Color(0xFFEF4444) else if (item.isLowStock) Color(0xFFF59E0B) else Color(0xFF10B981),
            trackColor = Color(0xFFE5D5C5)
          )
        }

        Spacer(modifier = Modifier.height(12.dp))
      }

      // Financial Matrix Container (Cost, Price, Profit per unit, and Total Realized Profit)
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(GahwaCardInnerBg)
          .padding(12.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            FinancialStatCell(
              label = "የመሸጫ ዋጋ",
              value = "${item.price.toInt()} ETB",
              valueColor = HbDarkRoast
            )
            FinancialStatCell(
              label = "የአንዱ ወጪ (Cost)",
              value = "${item.costPrice.toInt()} ETB",
              valueColor = Color(0xFFB91C1C)
            )
            FinancialStatCell(
              label = "የአንዱ ትርፍ",
              value = "+${item.unitProfit.toInt()} ETB",
              valueColor = Color(0xFF15803D)
            )
            FinancialStatCell(
              label = "የትርፍ ምጣኔ",
              value = "${item.profitMarginPercent.toInt()}%",
              valueColor = Color(0xFF15803D)
            )
          }

          HorizontalDivider(color = GahwaSolidCardBorder.copy(alpha = 0.6f))

          // Realized Sales & Profit
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "የተሸጠው: ${stockProfit.quantitySold} እቃዎች (ገቢ: ${stockProfit.revenueGenerated.toInt()} ETB)",
              color = GahwaTextMuted,
              fontSize = 11.5.sp
            )

            Text(
              text = "የተገኘ ትርፍ: +${stockProfit.realizedProfit.toInt()} ETB",
              color = Color(0xFF15803D),
              fontSize = 12.5.sp,
              fontWeight = FontWeight.ExtraBold
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Bottom Row: Quick Restock Chips & Detailed Edit Button
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Quick Restock Buttons
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(text = "ፈጣን ጭማሪ:", color = GahwaTextMuted, fontSize = 11.sp)
          QuickAddChip(label = "+10", onClick = { onQuickRestock(10) })
          QuickAddChip(label = "+25", onClick = { onQuickRestock(25) })
          QuickAddChip(label = "+50", onClick = { onQuickRestock(50) })
        }

        // Manage Button
        Button(
          onClick = onEditStock,
          colors = ButtonDefaults.buttonColors(
            containerColor = HbCaramel,
            contentColor = HbFrothWhite
          ),
          shape = RoundedCornerShape(10.dp),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.testTag("manage_stock_${item.id}")
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = "አስተካክል", fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun FinancialStatCell(
  label: String,
  value: String,
  valueColor: Color
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(text = label, color = GahwaTextMuted, fontSize = 10.5.sp)
    Text(text = value, color = valueColor, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun QuickAddChip(
  label: String,
  onClick: () -> Unit
) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(HbFrothWhite)
      .border(1.dp, GahwaSolidCardBorder, RoundedCornerShape(8.dp))
      .clickable { onClick() }
      .padding(horizontal = 8.dp, vertical = 4.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      color = HbDarkRoast,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.Bold
    )
  }
}

@Composable
private fun StockFilterChip(
  label: String,
  isSelected: Boolean,
  highlightColor: Color = HbCaramel,
  onClick: () -> Unit
) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(12.dp))
      .background(if (isSelected) highlightColor else HbWarmCream)
      .border(1.dp, if (isSelected) highlightColor else GahwaSolidCardBorder, RoundedCornerShape(12.dp))
      .clickable { onClick() }
      .padding(horizontal = 12.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      color = if (isSelected) HbFrothWhite else HbDarkRoast,
      fontSize = 12.sp,
      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
    )
  }
}

// -------------------------------------------------------------
// Manage Stock and Cost Price Dialog
// -------------------------------------------------------------
@Composable
private fun ManageStockAndCostDialog(
  item: MenuItem,
  onDismiss: () -> Unit,
  onSave: (newStock: Int, newCost: Double, trackStock: Boolean, threshold: Int) -> Unit
) {
  var stockQty by remember { mutableIntStateOf(item.stockQuantity) }
  var costPriceStr by remember { mutableStateOf("${item.costPrice.toInt()}") }
  var trackStock by remember { mutableStateOf(item.trackStock) }
  var thresholdStr by remember { mutableStateOf("${item.lowStockThreshold}") }

  val costDouble = costPriceStr.toDoubleOrNull() ?: item.costPrice
  val dynamicProfit = (item.price - costDouble).coerceAtLeast(0.0)
  val dynamicMargin = if (item.price > 0) (dynamicProfit / item.price) * 100.0 else 0.0

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(HbCaramel),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Edit,
            contentDescription = null,
            tint = HbFrothWhite,
            modifier = Modifier.size(20.dp)
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = "ክምችትና ወጪ ማስተካከያ",
            color = GahwaTextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = item.name,
            color = GahwaTextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
          )
        }
      }
    },
    text = {
      ProvideSafeTextToolbar {
      Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
        // Stock Count with Incrementor
        Card(
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(containerColor = HbWarmCream),
          border = BorderStroke(1.dp, GahwaSolidCardBorder),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = "የአሁን የክምችት ብዛት (Stock Quantity):",
              color = GahwaTextPrimary,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              IconButton(
                onClick = { if (stockQty > 0) stockQty-- },
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(HbFrothWhite)
                  .border(1.dp, GahwaSolidCardBorder, CircleShape)
              ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = HbDarkRoast)
              }

              Text(
                text = "$stockQty",
                color = HbDarkRoast,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
              )

              IconButton(
                onClick = { stockQty++ },
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(HbFrothWhite)
                  .border(1.dp, GahwaSolidCardBorder, CircleShape)
              ) {
                Icon(Icons.Default.Add, contentDescription = "Increase", tint = HbDarkRoast)
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick add buttons (+5, +10, +25, +50, +100)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              listOf(5, 10, 25, 50, 100).forEach { add ->
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(HbFrothWhite)
                    .border(1.dp, GahwaSolidCardBorder, RoundedCornerShape(6.dp))
                    .clickable { stockQty += add }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                  Text(text = "+$add", color = HbCaramel, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }

        // Unit Cost Price Input (ወጪ)
        OutlinedTextField(
          value = costPriceStr,
          onValueChange = { costPriceStr = it },
          label = { Text("የአንዱ እቃ ወጪ በብር (Cost Price)") },
          placeholder = { Text("ምሳሌ: 25.0") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GahwaTextPrimary,
            unfocusedTextColor = GahwaTextPrimary,
            focusedBorderColor = HbCaramel,
            unfocusedBorderColor = GahwaSolidCardBorder,
            focusedContainerColor = HbFrothWhite,
            unfocusedContainerColor = HbFrothWhite
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dialog_cost_price_input")
        )

        // Profit Preview Box
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(GahwaCardInnerBg)
            .padding(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "የመሸጫ ዋጋ: ${item.price.toInt()} ETB",
                color = GahwaTextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
              )
              Text(
                text = "የአንዱ ትርፍ: +${dynamicProfit.toInt()} ETB",
                color = Color(0xFF15803D),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
            }

            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFDCFCE7))
                .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
              Text(
                text = "${dynamicMargin.toInt()}% Margin",
                color = Color(0xFF15803D),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        // Low Stock Alert Threshold
        OutlinedTextField(
          value = thresholdStr,
          onValueChange = { thresholdStr = it },
          label = { Text("ዝቅተኛ ክምችት ማንቂያ መጠን (Alert Threshold)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GahwaTextPrimary,
            unfocusedTextColor = GahwaTextPrimary,
            focusedBorderColor = HbCaramel,
            unfocusedBorderColor = GahwaSolidCardBorder,
            focusedContainerColor = HbFrothWhite,
            unfocusedContainerColor = HbFrothWhite
          ),
          modifier = Modifier.fillMaxWidth()
        )

        // Track Stock Switch
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = "ክምችት ክትትል ይኑረው (Track Stock)",
              color = GahwaTextPrimary,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "ትዕዛዝ ሲገባ በራስ-ሰር ይቀንሳል",
              color = GahwaTextMuted,
              fontSize = 11.sp
            )
          }

          Switch(
            checked = trackStock,
            onCheckedChange = { trackStock = it },
            colors = SwitchDefaults.colors(
              checkedThumbColor = HbFrothWhite,
              checkedTrackColor = HbCaramel
            )
          )
        }
      }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val finalCost = costPriceStr.toDoubleOrNull() ?: item.costPrice
          val finalThreshold = thresholdStr.toIntOrNull() ?: item.lowStockThreshold
          onSave(stockQty, finalCost, trackStock, finalThreshold)
        },
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel, contentColor = HbFrothWhite),
        modifier = Modifier.testTag("save_stock_settings_btn")
      ) {
        Text("አስቀምጥ (Save)")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("ሰርዝ", color = HbDarkRoast)
      }
    },
    shape = RoundedCornerShape(20.dp)
  )
}
