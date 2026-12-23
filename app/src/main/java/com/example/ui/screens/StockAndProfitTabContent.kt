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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.collectAsState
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
import com.example.model.InventoryItem
import com.example.model.MenuItem
import com.example.model.MenuItemStockProfit
import com.example.model.ProfitSummary
import com.example.model.RecipeItem
import com.example.model.parseSafeStockNumber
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

  val inventory by viewModel.inventory.collectAsState()
  val recipes by viewModel.recipes.collectAsState()

  val invByKey = remember(inventory) {
    inventory.associateBy { it.itemName.trim().lowercase() }
  }
  val recipesByMenuId = remember(recipes) {
    recipes.groupBy { it.menuItemId }
  }

  // Dynamically calculate profit metrics & stock profits (KPIs strictly from Inventory Table)
  val profitSummary = remember(menuItems, orders, inventory) {
    viewModel.getProfitSummary()
  }

  val stockProfitList = remember(menuItems, orders) {
    viewModel.getMenuItemStockProfits()
  }

  // Helper computing linked Inventory status for a menu item
  val linkedStatusById = remember(menuItems, recipesByMenuId, invByKey) {
    menuItems.associate { item ->
      val linked = recipesByMenuId[item.id].orEmpty().mapNotNull { rec ->
        invByKey[rec.inventoryItemName.trim().lowercase()]
      }
      val status = when {
        linked.any { it.isOutOfStock } -> "OUT"
        linked.any { it.isLowStock } -> "LOW"
        else -> "IN"
      }
      item.id to Pair(status, linked)
    }
  }

  // Filter items
  val filteredItems = remember(stockProfitList, searchQuery, selectedCategory, selectedStockFilter, linkedStatusById) {
    stockProfitList.filter { stockProfit ->
      val item = stockProfit.item
      val matchesSearch = searchQuery.isBlank() ||
        item.name.contains(searchQuery, ignoreCase = true) ||
        item.category.contains(searchQuery, ignoreCase = true) ||
        item.description.contains(searchQuery, ignoreCase = true)

      val matchesCategory = selectedCategory == "ሁሉም (All)" || item.category == selectedCategory

      val linkedStatus = linkedStatusById[item.id]?.first ?: "IN"
      val matchesStock = when (selectedStockFilter) {
        "LOW" -> linkedStatus == "LOW"
        "OUT" -> !item.isAvailable || linkedStatus == "OUT"
        "IN" -> item.isAvailable && linkedStatus == "IN"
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
        label = {
          Text(
            "ሜኑ እና ትርፍ • Menu Margins",
            fontSize = 12.sp,
            fontWeight = if (selectedSubTab == 0) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false
          )
        },
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp)) },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = HbCaramel,
          selectedLabelColor = HbFrothWhite,
          selectedLeadingIconColor = HbFrothWhite,
          containerColor = HbWarmCream,
          labelColor = HbDarkRoast
        ),
        border = FilterChipDefaults.filterChipBorder(
          enabled = true,
          selected = selectedSubTab == 0,
          borderColor = GahwaSolidCardBorder,
          selectedBorderColor = HbCaramel,
          borderWidth = 1.dp,
          selectedBorderWidth = 1.dp
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .heightIn(min = 44.dp)
          .testTag("subtab_menu_margins")
      )

      FilterChip(
        selected = selectedSubTab == 1,
        onClick = { selectedSubTab = 1 },
        label = {
          Text(
            "የጥሬ ዕቃ ክምችት • Inventory",
            fontSize = 12.sp,
            fontWeight = if (selectedSubTab == 1) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false
          )
        },
        leadingIcon = { Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(16.dp)) },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = HbCaramel,
          selectedLabelColor = HbFrothWhite,
          selectedLeadingIconColor = HbFrothWhite,
          containerColor = HbWarmCream,
          labelColor = HbDarkRoast
        ),
        border = FilterChipDefaults.filterChipBorder(
          enabled = true,
          selected = selectedSubTab == 1,
          borderColor = GahwaSolidCardBorder,
          selectedBorderColor = HbCaramel,
          borderWidth = 1.dp,
          selectedBorderWidth = 1.dp
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .heightIn(min = 44.dp)
          .testTag("subtab_raw_inventory")
      )

      FilterChip(
        selected = selectedSubTab == 2,
        onClick = { selectedSubTab = 2 },
        label = {
          Text(
            "የአዘገጃጀት ማትሪክስ • Recipes",
            fontSize = 12.sp,
            fontWeight = if (selectedSubTab == 2) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false
          )
        },
        leadingIcon = { Icon(Icons.Default.RestaurantMenu, contentDescription = null, modifier = Modifier.size(16.dp)) },
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = HbCaramel,
          selectedLabelColor = HbFrothWhite,
          selectedLeadingIconColor = HbFrothWhite,
          containerColor = HbWarmCream,
          labelColor = HbDarkRoast
        ),
        border = FilterChipDefaults.filterChipBorder(
          enabled = true,
          selected = selectedSubTab == 2,
          borderColor = GahwaSolidCardBorder,
          selectedBorderColor = HbCaramel,
          borderWidth = 1.dp,
          selectedBorderWidth = 1.dp
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .heightIn(min = 44.dp)
          .testTag("subtab_recipe_matrix")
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
              label = {
                Text(
                  cat,
                  fontSize = 12.sp,
                  fontWeight = if (selectedCategory == cat) FontWeight.Bold else FontWeight.Normal,
                  maxLines = 1,
                  softWrap = false
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = HbCaramel,
                selectedLabelColor = HbFrothWhite,
                containerColor = HbWarmCream,
                labelColor = HbDarkRoast
              ),
              border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = selectedCategory == cat,
                borderColor = GahwaSolidCardBorder,
                selectedBorderColor = HbCaramel,
                borderWidth = 1.dp,
                selectedBorderWidth = 1.dp
              ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.heightIn(min = 44.dp)
            )
          }
        }
      }
    }

    // 4. Items List Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "የእያንዳንዱ ሜኑ ክምችትና ትርፍ (${filteredItems.size})",
          color = GahwaTextPrimary,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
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
            val linkedPair = linkedStatusById[stockProfit.item.id]
            MenuItemStockCard(
              stockProfit = stockProfit,
              linkedIngredients = linkedPair?.second.orEmpty(),
              linkedStatus = linkedPair?.first ?: "IN",
              onOpenStockTable = { selectedSubTab = 1 },
              onToggleAvailability = {
                viewModel.toggleMenuItemAvailability(stockProfit.item.id)
              },
              onEditCost = {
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
        val linkedPair = linkedStatusById[stockProfit.item.id]
        MenuItemStockCard(
          stockProfit = stockProfit,
          linkedIngredients = linkedPair?.second.orEmpty(),
          linkedStatus = linkedPair?.first ?: "IN",
          onOpenStockTable = { selectedSubTab = 1 },
          onToggleAvailability = {
            viewModel.toggleMenuItemAvailability(stockProfit.item.id)
          },
          onEditCost = {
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
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "የጥሬ ዕቃ ክምችት ሰንጠረዥ",
              color = HbDarkRoast,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "ጥሬ ዕቃዎችን (ቡና፣ ወተት፣ ስኳር ወዘተ) ያስተዳድሩ",
              color = HbCaramel,
              fontSize = 11.5.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          IconButton(onClick = { selectedSubTab = 1 }) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(HbCaramel),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                Icons.Default.Inventory,
                contentDescription = "Open Inventory Table",
                tint = HbFrothWhite,
                modifier = Modifier.size(19.dp)
              )
            }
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

  // Cost & Availability Dialog (Stock counts are managed exclusively in Inventory Table)
  editingStockItem?.let { targetItem ->
    ManageStockAndCostDialog(
      item = targetItem,
      onDismiss = { editingStockItem = null },
      onOpenStockTable = {
        editingStockItem = null
        selectedSubTab = 1
      },
      onSave = { newCost, available ->
        viewModel.updateMenuItemCost(targetItem.id, newCost)
        if (available != targetItem.isAvailable) {
          viewModel.toggleMenuItemAvailability(targetItem.id)
        }
        editingStockItem = null
        scope.launch {
          snackbarHostState.showSnackbar("የ${targetItem.name} ወጪና አቅርቦት ተስተካክሏል!")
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
          value = "${profitSummary.lowStockCount} ዕቃ",
          color = if (profitSummary.lowStockCount > 0) Color(0xFFFBBF24) else Color(0xFF4ADE80)
        )
        QuickStatMiniBadge(
          label = "ያለቀ ክምችት",
          value = "${profitSummary.outOfStockCount} ዕቃ",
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
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "የተገኘ ጠቅላላ ትርፍ",
            color = GahwaTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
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
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              softWrap = false
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "${profitSummary.grossProfit.toInt()} ETB",
          color = Color(0xFF15803D),
          fontSize = 19.sp,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = "የትርፍ ምጣኔ ከሽያጭ ገቢ",
          color = GahwaTextMuted,
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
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
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "የሽያጭ ገቢ",
            color = GahwaTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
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
          fontSize = 19.sp,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = "ወጪ (COGS): ${profitSummary.totalCostOfGoodsSold.toInt()} ETB",
          color = Color(0xFFB91C1C),
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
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
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "${profitSummary.totalInventoryValue.toInt()} ETB",
          color = HbCaramel,
          fontSize = 18.sp,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = "የሚጠበቅ ትርፍ: +${profitSummary.potentialInventoryProfit.toInt()} ETB",
          color = GahwaTextMuted,
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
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
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "${profitSummary.potentialInventoryRevenue.toInt()} ETB",
          color = HbDarkRoast,
          fontSize = 18.sp,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = "ጠቅላላ የተሸጡ: ${profitSummary.totalItemsSold} ዕቃዎች",
          color = GahwaTextMuted,
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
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
  linkedIngredients: List<InventoryItem>,
  linkedStatus: String,
  onOpenStockTable: () -> Unit,
  onToggleAvailability: () -> Unit,
  onEditCost: () -> Unit,
  modifier: Modifier = Modifier
) {
  val item = stockProfit.item

  val iconVector = when {
    item.category.contains("Coffee", ignoreCase = true) || item.category.contains("ትኩስ", ignoreCase = true) -> Icons.Default.LocalCafe
    item.category.contains("Drink", ignoreCase = true) || item.category.contains("መጠጥ", ignoreCase = true) -> Icons.Default.LocalBar
    item.category.contains("Breakfast", ignoreCase = true) || item.category.contains("ቁርስ", ignoreCase = true) -> Icons.Default.Fastfood
    else -> Icons.Default.Restaurant
  }

  // Availability / linked Inventory Table status styling (no competing menu counter)
  val (statusLabel, statusBg, statusTextColor) = when {
    !item.isAvailable -> Triple("⏸ አይገኝም (Paused)", Color(0xFFFEE2E2), Color(0xFFDC2626))
    linkedIngredients.isEmpty() -> Triple("📋 ማዘዣ ብቻ (Catalog)", Color(0xFFF3F4F6), Color(0xFF4B5563))
    linkedStatus == "OUT" -> Triple("❌ ግብዓት አልቋል", Color(0xFFFEE2E2), Color(0xFFDC2626))
    linkedStatus == "LOW" -> Triple("⚠️ ግብዓት ዝቅተኛ", Color(0xFFFEF3C7), Color(0xFFD97706))
    else -> Triple("✅ በቂ ክምችት አለ", Color(0xFFDCFCE7), Color(0xFF15803D))
  }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
    border = BorderStroke(
      1.dp,
      if (!item.isAvailable || linkedStatus == "OUT") Color(0xFFFCA5A5) else if (linkedStatus == "LOW") Color(0xFFFCD34D) else GahwaSolidCardBorder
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
      // Top Row: Icon, Title & Category, Status Badge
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

        Spacer(modifier = Modifier.width(8.dp))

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
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
          )
        }
      }

      if (linkedIngredients.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "የተገናኙ ክምችቶች: " + linkedIngredients.joinToString(" • ") { inv ->
            val stockText = if (inv.currentStock % 1.0 == 0.0) inv.currentStock.toInt().toString() else String.format(java.util.Locale.US, "%.1f", inv.currentStock)
            "${inv.itemName}: $stockText ${inv.unit}"
          },
          color = GahwaTextMuted,
          fontSize = 11.sp,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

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
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            FinancialStatCell(
              label = "ዋጋ",
              value = "${item.price.toInt()} ETB",
              valueColor = HbDarkRoast,
              modifier = Modifier.weight(1f)
            )
            FinancialStatCell(
              label = "ወጪ",
              value = "${item.costPrice.toInt()} ETB",
              valueColor = Color(0xFFB91C1C),
              modifier = Modifier.weight(1f)
            )
            FinancialStatCell(
              label = "ትርፍ",
              value = "+${item.unitProfit.toInt()}",
              valueColor = Color(0xFF15803D),
              modifier = Modifier.weight(1f)
            )
            FinancialStatCell(
              label = "ምጣኔ",
              value = "${item.profitMarginPercent.toInt()}%",
              valueColor = Color(0xFF15803D),
              modifier = Modifier.weight(1f)
            )
          }

          HorizontalDivider(color = GahwaSolidCardBorder.copy(alpha = 0.6f))

          // Realized Sales & Profit
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "የተሸጠ: ${stockProfit.quantitySold} • ${stockProfit.revenueGenerated.toInt()} ETB",
              color = GahwaTextMuted,
              fontSize = 11.5.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )

            Text(
              text = "+${stockProfit.realizedProfit.toInt()} ETB",
              color = Color(0xFF15803D),
              fontSize = 12.5.sp,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Bottom Row: Crisp symbol-only actions (Stock Table shortcut & Edit Cost/Availability)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onOpenStockTable,
          modifier = Modifier.testTag("open_stock_table_${item.id}")
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(HbWarmCream)
              .border(1.dp, GahwaSolidCardBorder, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Inventory,
              contentDescription = "Open Inventory Table",
              tint = HbDarkRoast,
              modifier = Modifier.size(18.dp)
            )
          }
        }

        Spacer(modifier = Modifier.width(6.dp))

        IconButton(
          onClick = onEditCost,
          modifier = Modifier.testTag("manage_stock_${item.id}")
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(HbCaramel),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Edit,
              contentDescription = "Edit ${item.name} cost and availability",
              tint = HbFrothWhite,
              modifier = Modifier.size(18.dp)
            )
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
  valueColor: Color,
  modifier: Modifier = Modifier
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
    Text(
      text = label,
      color = GahwaTextMuted,
      fontSize = 10.5.sp,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis
    )
    Text(
      text = value,
      color = valueColor,
      fontSize = 12.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis
    )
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
      .heightIn(min = 40.dp)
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
      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
      maxLines = 1,
      softWrap = false
    )
  }
}

// -------------------------------------------------------------
// Manage Unit Cost & Manual Availability Dialog
// (Stock counts are edited exclusively in the Inventory Table)
// -------------------------------------------------------------
@Composable
private fun ManageStockAndCostDialog(
  item: MenuItem,
  onDismiss: () -> Unit,
  onOpenStockTable: () -> Unit,
  onSave: (newCost: Double, isAvailable: Boolean) -> Unit
) {
  var costPriceStr by remember(item.id) { mutableStateOf(if (item.costPrice % 1.0 == 0.0) item.costPrice.toInt().toString() else item.costPrice.toString()) }
  var isAvailable by remember(item.id) { mutableStateOf(item.isAvailable) }
  var errorMessage by remember(item.id) { mutableStateOf<String?>(null) }

  val parsedCost = parseSafeStockNumber(costPriceStr)
  val costDouble = parsedCost ?: item.costPrice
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
            text = "ወጪና አቅርቦት ማስተካከያ",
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
          // Info note directing stock edits to the Inventory Table
          Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = HbWarmCream),
            border = BorderStroke(1.dp, GahwaSolidCardBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "የክምችት ብዛት (Stock) የሚስተካከለው በጥሬ ዕቃ ክምችት ሰንጠረዥ ውስጥ ብቻ ነው።",
                color = HbDarkRoast,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
              )
              TextButton(onClick = onOpenStockTable) {
                Text("ወደ የጥሬ ዕቃ ክምችት ሂድ", color = HbCaramel, fontWeight = FontWeight.Bold)
              }
            }
          }

          // Unit Cost Price Input (ወጪ)
          OutlinedTextField(
            value = costPriceStr,
            onValueChange = {
              costPriceStr = it
              errorMessage = null
            },
            label = { Text("የአንዱ እቃ ወጪ በብር (Cost Price)") },
            placeholder = { Text("ምሳሌ: 25.0") },
            singleLine = true,
            isError = errorMessage != null,
            supportingText = errorMessage?.let { msg -> { Text(msg, color = Color(0xFFDC2626)) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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

          // Manual Availability Toggle
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "ለትዕዛዝ ይገኛል (Available on Menu)",
                color = GahwaTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "አስተናጋጆች ይህንን ምግብ ማዘዝ እንዲችሉ",
                color = GahwaTextMuted,
                fontSize = 11.sp
              )
            }

            Switch(
              checked = isAvailable,
              onCheckedChange = { isAvailable = it },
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
          val validCost = parseSafeStockNumber(costPriceStr)
          if (validCost == null) {
            errorMessage = "እባክዎ ትክክለኛ የወጪ ቁጥር ያስገቡ (Enter a valid non-negative cost)"
          } else {
            onSave(validCost, isAvailable)
          }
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
