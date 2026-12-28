package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.InventoryItem
import com.example.model.MenuItem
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
import com.example.ui.theme.ProvideSafeTextToolbar
import com.example.ui.theme.HbFrothWhite
import com.example.ui.theme.HbWarmCream
import kotlinx.coroutines.launch

/**
 * Tab Content displaying the exact 'Inventory' model/table
 * (item_name, current_stock, unit_cost, low_stock_threshold, unit)
 */
@Composable
fun RawInventoryTabContent(
  viewModel: CafeViewModel,
  snackbarHostState: SnackbarHostState,
  modifier: Modifier = Modifier
) {
  val inventory by viewModel.inventory.collectAsState()
  val scope = rememberCoroutineScope()

  var searchQuery by remember { mutableStateOf("") }
  var showAddDialog by remember { mutableStateOf(false) }
  var restockTarget by remember { mutableStateOf<InventoryItem?>(null) }
  var editTarget by remember { mutableStateOf<InventoryItem?>(null) }
  var deleteTarget by remember { mutableStateOf<InventoryItem?>(null) }

  val filteredInventory = remember(inventory, searchQuery) {
    if (searchQuery.isBlank()) {
      inventory
    } else {
      inventory.filter {
        it.itemName.contains(searchQuery, ignoreCase = true) ||
          it.unit.contains(searchQuery, ignoreCase = true)
      }
    }
  }

  val totalValuation = remember(inventory) {
    inventory.sumOf { it.totalValuation }
  }
  val lowStockCount = remember(inventory) {
    inventory.count { it.isLowStock || it.isOutOfStock }
  }

  AdaptiveContainer(modifier = modifier.fillMaxSize()) { spec ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 1120.dp)
          .fillMaxWidth()
          .fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
    // Inventory Valuation & Alert Summary Banner
    item {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("raw_inventory_summary_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        border = BorderStroke(1.dp, GahwaSolidCardBorder)
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "የጥሬ ዕቃ ክምችት ሰንጠረዥ (Inventory)",
                color = GahwaTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "ጠቅላላ: ${inventory.size} ዓይነቶች",
                color = GahwaTextMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(HbWarmCream),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                Icons.Default.Inventory,
                contentDescription = null,
                tint = HbCaramel,
                modifier = Modifier.size(20.dp)
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            // Valuation Card
            Card(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
              colors = CardDefaults.cardColors(containerColor = GahwaCardInnerBg),
              border = BorderStroke(1.dp, GahwaSolidCardBorder)
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Payments, contentDescription = null, tint = GahwaGold, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "የክምችት ዋጋ",
                    color = GahwaTextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "${"%,.2f".format(totalValuation)} ETB",
                  color = GahwaTextPrimary,
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }

            // Low Stock Warning Card
            Card(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
              colors = CardDefaults.cardColors(containerColor = if (lowStockCount > 0) Color(0xFF3B1818) else GahwaCardInnerBg),
              border = BorderStroke(1.dp, if (lowStockCount > 0) Color(0xFFDC2626) else GahwaSolidCardBorder)
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (lowStockCount > 0) Color(0xFFEF4444) else GahwaGreen,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "ማንቂያዎች",
                    color = if (lowStockCount > 0) Color(0xFFFCA5A5) else GahwaTextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = if (lowStockCount > 0) "$lowStockCount ዝቅተኛ / ያለቀ" else "ክምችት ሙሉ ነው",
                  color = if (lowStockCount > 0) Color(0xFFF87171) else GahwaGreen,
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }
      }
    }

    // Search bar
    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("ጥሬ ዕቃ በስም ይፈልጉ (Search Inventory)...", color = GahwaTextMuted, fontSize = 13.sp) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = HbCaramel) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Default.Close, contentDescription = "Clear", tint = GahwaTextMuted)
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
          .testTag("inventory_search_input")
      )
    }

    // Items count label
    item {
      Text(
        text = "የተዘረዘሩ ጥሬ ዕቃዎች (${filteredInventory.size})",
        color = GahwaTextSecondary,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp
      )
    }

    // Inventory Cards List
    if (spec.isTabletOrWide) {
      items(filteredInventory.chunked(2), key = { row -> row.joinToString("-") { it.itemName } }) { rowItems ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          rowItems.forEach { item ->
            InventoryItemRowCard(
              item = item,
              onRestock = { restockTarget = item },
              onEdit = { editTarget = item },
              onDelete = { deleteTarget = item },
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
      items(filteredInventory, key = { it.itemName }) { item ->
        InventoryItemRowCard(
          item = item,
          onRestock = { restockTarget = item },
          onEdit = { editTarget = item },
          onDelete = { deleteTarget = item }
        )
      }
    }

    item {
      Spacer(modifier = Modifier.height(92.dp))
    }
  }

      // Floating '+' button to add a new Inventory item
      FloatingActionButton(
        onClick = { showAddDialog = true },
        containerColor = HbCaramel,
        contentColor = HbFrothWhite,
        shape = CircleShape,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .navigationBarsPadding()
          .padding(end = 4.dp, bottom = 16.dp)
          .testTag("add_inventory_item_button")
      ) {
        Icon(
          imageVector = Icons.Default.Add,
          contentDescription = "Add Inventory Item",
          modifier = Modifier.size(26.dp)
        )
      }
  }
  }

  // Dialogs
  if (showAddDialog) {
    AddInventoryItemDialog(
      onDismiss = { showAddDialog = false },
      onConfirm = { name, stock, cost, threshold, unit ->
        viewModel.addInventoryItem(name, stock, cost, threshold, unit)
        showAddDialog = false
        scope.launch {
          snackbarHostState.showSnackbar("ጥሬ ዕቃ '$name' በተሳካ ሁኔታ ተመዝግቧል!")
        }
      }
    )
  }

  restockTarget?.let { target ->
    QuickRestockDialog(
      item = target,
      onDismiss = { restockTarget = null },
      onRestock = { amount ->
        viewModel.restockInventoryItem(target.itemName, amount)
        restockTarget = null
        scope.launch {
          snackbarHostState.showSnackbar("${target.itemName} በ $amount ${target.unit} ጨምሯል!")
        }
      }
    )
  }

  editTarget?.let { target ->
    EditInventoryItemDialog(
      item = target,
      onDismiss = { editTarget = null },
      onSave = { newName, stock, cost, threshold, unit ->
        viewModel.updateInventoryItem(
          oldName = target.itemName,
          newName = newName,
          currentStock = stock,
          unitCost = cost,
          threshold = threshold,
          unit = unit
        )
        editTarget = null
        scope.launch {
          snackbarHostState.showSnackbar(
            if (newName != target.itemName) "'${target.itemName}' ወደ '$newName' ተቀይሮ መረጃው ተስተካክሏል!"
            else "'${target.itemName}' መረጃ ተስተካክሏል!"
          )
        }
      }
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      containerColor = GahwaDialogBg,
      shape = RoundedCornerShape(20.dp),
      title = { Text("ጥሬ ዕቃ ሰርዝ (Delete Item)", color = GahwaTextPrimary, fontWeight = FontWeight.Bold) },
      text = { Text("'${target.itemName}' ከክምችት ሰንጠረዥ መሰረዝ ይፈልጋሉ?", color = GahwaTextSecondary) },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteInventoryItem(target.itemName)
            deleteTarget = null
            scope.launch {
              snackbarHostState.showSnackbar("ጥሬ ዕቃ '${target.itemName}' ተሰርዟል")
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
        ) {
          Text("ሰርዝ", color = Color.White)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) {
          Text("ተመለስ", color = GahwaTextPrimary)
        }
      }
    )
  }
}

@Composable
private fun InventoryItemRowCard(
  item: InventoryItem,
  onRestock: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier
) {
  val isLow = item.isLowStock
  val isOut = item.isOutOfStock

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onEdit)
      .testTag("inventory_item_${item.itemName}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
    border = BorderStroke(
      1.dp,
      when {
        isOut -> Color(0xFFDC2626)
        isLow -> Color(0xFFD97706)
        else -> GahwaSolidCardBorder
      }
    )
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.itemName,
            color = GahwaTextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "${item.unitCost} ETB/${item.unit} • ${"%,.2f".format(item.totalValuation)} ETB",
            color = GahwaTextMuted,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        // Status Badge
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
              when {
                isOut -> Color(0xFFDC2626).copy(alpha = 0.15f)
                isLow -> Color(0xFFD97706).copy(alpha = 0.15f)
                else -> GahwaGreen.copy(alpha = 0.15f)
              }
            )
            .border(
              1.dp,
              when {
                isOut -> Color(0xFFDC2626)
                isLow -> Color(0xFFD97706)
                else -> GahwaGreen
              },
              RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(
            text = when {
              isOut -> "ያለቀ (0 ${item.unit})"
              isLow -> "ዝቅተኛ (${item.currentStock} ${item.unit})"
              else -> "በቂ (${item.currentStock} ${item.unit})"
            },
            color = when {
              isOut -> Color(0xFFEF4444)
              isLow -> Color(0xFFF59E0B)
              else -> GahwaGreen
            },
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 1,
            softWrap = false
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Progress bar relative to threshold
      val safeThreshold = if (item.lowStockThreshold <= 0) 10.0 else item.lowStockThreshold
      val progress = (item.currentStock / (safeThreshold * 3.0)).toFloat().coerceIn(0f, 1f)
      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(CircleShape),
        color = when {
          isOut -> Color(0xFFEF4444)
          isLow -> Color(0xFFF59E0B)
          else -> GahwaGreen
        },
        trackColor = GahwaCardInnerBg
      )

      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "ገደብ: ${item.lowStockThreshold} ${item.unit}",
          color = GahwaTextMuted,
          fontSize = 11.5.sp,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )

        // Symbol-only Quick Restock (+) with full 48.dp touch target
        IconButton(
          onClick = onRestock,
          modifier = Modifier.testTag("restock_inventory_btn_${item.itemName}")
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(HbCaramel),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = "Restock ${item.itemName}",
              tint = HbFrothWhite,
              modifier = Modifier.size(18.dp)
            )
          }
        }

        // Symbol-only Edit (Pencil) with full 48.dp touch target
        IconButton(
          onClick = onEdit,
          modifier = Modifier.testTag("edit_inventory_btn_${item.itemName}")
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(HbWarmCream)
              .border(1.dp, HbCaramel.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Edit,
              contentDescription = "Edit ${item.itemName}",
              tint = HbCaramel,
              modifier = Modifier.size(17.dp)
            )
          }
        }

        // Symbol-only Delete (Trash) — always visible with full 48.dp touch target
        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("delete_inventory_btn_${item.itemName}")
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xFFDC2626).copy(alpha = 0.14f))
              .border(1.dp, Color(0xFFDC2626).copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Delete ${item.itemName}",
              tint = Color(0xFFEF4444),
              modifier = Modifier.size(17.dp)
            )
          }
        }
      }
    }
  }
}

/**
 * Tab Content displaying the exact 'Recipe' linking matrix:
 * Linking Menu Items -> Inventory ingredients with quantity needed,
 * calculating COGS = Sum(ingredient costs used), and Net Profit margin.
 */
@Composable
fun RecipeMatrixTabContent(
  viewModel: CafeViewModel,
  menuItems: List<MenuItem>,
  snackbarHostState: SnackbarHostState,
  modifier: Modifier = Modifier
) {
  val recipes by viewModel.recipes.collectAsState()
  val inventory by viewModel.inventory.collectAsState()
  val scope = rememberCoroutineScope()

  var searchQuery by remember { mutableStateOf("") }
  var filterMode by remember { mutableStateOf("ALL") } // ALL, UNLINKED, LINKED
  var linkingMenuItem by remember { mutableStateOf<MenuItem?>(null) }
  var showFabChoiceDialog by remember { mutableStateOf(false) }
  var showAddMenuDialog by remember { mutableStateOf(false) }
  var showPickMenuForLinkDialog by remember { mutableStateOf(false) }

  val inventoryMap = remember(inventory) {
    inventory.associateBy { it.itemName.trim().lowercase() }
  }

  val recipesByMenuItem = remember(recipes) {
    recipes.groupBy { it.menuItemId }
  }

  val totalCount = menuItems.size
  val linkedCount = remember(menuItems, recipesByMenuItem) {
    menuItems.count { !recipesByMenuItem[it.id].isNullOrEmpty() }
  }
  val unlinkedCount = (totalCount - linkedCount).coerceAtLeast(0)
  val linkProgress = if (totalCount > 0) linkedCount.toFloat() / totalCount.toFloat() else 1f

  val filteredMenuItems = remember(menuItems, recipesByMenuItem, searchQuery, filterMode) {
    val bySearch = if (searchQuery.isBlank()) {
      menuItems
    } else {
      menuItems.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
          it.category.contains(searchQuery, ignoreCase = true)
      }
    }
    val byStatus = when (filterMode) {
      "UNLINKED" -> bySearch.filter { recipesByMenuItem[it.id].isNullOrEmpty() }
      "LINKED" -> bySearch.filter { !recipesByMenuItem[it.id].isNullOrEmpty() }
      else -> bySearch.sortedBy { if (recipesByMenuItem[it.id].isNullOrEmpty()) 0 else 1 }
    }
    byStatus
  }

  AdaptiveContainer(modifier = modifier.fillMaxSize()) { spec ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 1120.dp)
          .fillMaxWidth()
          .fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
    // Header Banner
    item {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("recipe_matrix_header_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
        border = BorderStroke(1.dp, GahwaSolidCardBorder)
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "የምግብ አዘገጃጀት ማትሪክስ (Recipe Matrix)",
                color = GahwaTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "እያንዳንዱ ሜኑ ከጥሬ ዕቃዎች ጋር ተያይዞ ወጪ እና ትርፍ ይሰላል።",
                color = GahwaTextMuted,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
            Icon(Icons.Default.MenuBook, contentDescription = null, tint = HbCaramel, modifier = Modifier.size(28.dp))
          }

          // Connection Coverage Bar & Auto-Connect Action
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "$linkedCount / $totalCount ሜኑዎች ተያይዘዋል • Connected",
                color = if (unlinkedCount == 0 && totalCount > 0) GahwaGreen else Color(0xFFD97706),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
              Text(
                text = "${(linkProgress * 100).toInt()}%",
                color = if (unlinkedCount == 0 && totalCount > 0) GahwaGreen else Color(0xFFD97706),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false
              )
            }
            LinearProgressIndicator(
              progress = { linkProgress },
              color = if (unlinkedCount == 0 && totalCount > 0) GahwaGreen else HbCaramel,
              trackColor = GahwaCardInnerBg,
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
            )

            if (unlinkedCount > 0 && inventory.isNotEmpty()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "$unlinkedCount ሜኑዎች ግብዓት አልተያያዙም",
                  color = GahwaTextSecondary,
                  fontSize = 11.5.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                  onClick = {
                    val linkedNow = viewModel.autoConnectMatchingMenuItemsToRecipes()
                    scope.launch {
                      if (linkedNow > 0) {
                        snackbarHostState.showSnackbar("$linkedNow ሜኑዎች ከተዛማጅ ጥሬ ዕቃ ጋር ተያይዘዋል!")
                      } else {
                        snackbarHostState.showSnackbar("ቀጥታ የሚዛመድ ጥሬ ዕቃ አልተገኘም — '+' በመጫን በእጅ ያገናኙ")
                      }
                    }
                  },
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, HbCaramel.copy(alpha = 0.7f)),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = HbCaramel),
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("recipe_auto_connect_button")
                ) {
                  Icon(
                    imageVector = Icons.Default.Link,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "አዛምድ • Auto-Connect",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false
                  )
                }
              }
            }
          }
        }
      }
    }

    // Filter Chips (Horizontal scrolling to avoid vertical wrapping on phones)
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        val filterOptions = listOf(
          Triple("ALL", "ሁሉም • All ($totalCount)", GahwaTextPrimary),
          Triple("UNLINKED", "ያልተያያዘ • Unlinked ($unlinkedCount)", Color(0xFFD97706)),
          Triple("LINKED", "የተያያዘ • Linked ($linkedCount)", GahwaGreen)
        )
        filterOptions.forEach { (key, label, accent) ->
          val selected = filterMode == key
          FilterChip(
            selected = selected,
            onClick = { filterMode = key },
            label = {
              Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
              )
            },
            shape = RoundedCornerShape(12.dp),
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = accent.copy(alpha = 0.16f),
              selectedLabelColor = accent,
              containerColor = GahwaCardBg,
              labelColor = GahwaTextSecondary
            ),
            border = FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = selected,
              borderColor = GahwaSolidCardBorder,
              selectedBorderColor = accent.copy(alpha = 0.6f)
            ),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("recipe_filter_${key.lowercase()}")
          )
        }
      }
    }

    // Search bar
    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("ሜኑ በስም ይፈልጉ (Search Menu Item)...", color = GahwaTextMuted, fontSize = 13.sp) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = HbCaramel) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Default.Close, contentDescription = "Clear", tint = GahwaTextMuted)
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
        modifier = Modifier.fillMaxWidth()
      )
    }

    // Menu Item Recipes
    if (spec.isTabletOrWide) {
      items(filteredMenuItems.chunked(2), key = { row -> row.joinToString("-") { it.id } }) { rowItems ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          rowItems.forEach { menuItem ->
            RecipeMatrixItemCard(
              menuItem = menuItem,
              itemRecipes = recipesByMenuItem[menuItem.id] ?: emptyList(),
              inventoryMap = inventoryMap,
              onAddIngredient = { linkingMenuItem = menuItem },
              onRemoveIngredient = { ingredientName ->
                viewModel.removeRecipe(menuItem.id, ingredientName)
                scope.launch {
                  snackbarHostState.showSnackbar("ግብዓት '$ingredientName' ተነስቷል")
                }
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
      items(filteredMenuItems, key = { it.id }) { menuItem ->
        RecipeMatrixItemCard(
          menuItem = menuItem,
          itemRecipes = recipesByMenuItem[menuItem.id] ?: emptyList(),
          inventoryMap = inventoryMap,
          onAddIngredient = { linkingMenuItem = menuItem },
          onRemoveIngredient = { ingredientName ->
            viewModel.removeRecipe(menuItem.id, ingredientName)
            scope.launch {
              snackbarHostState.showSnackbar("ግብዓት '$ingredientName' ተነስቷል")
            }
          }
        )
      }
    }

    item {
      Spacer(modifier = Modifier.height(92.dp))
    }
  }

      // Floating '+' button on Recipe Matrix (Add Menu Item or Link Ingredient)
      FloatingActionButton(
        onClick = { showFabChoiceDialog = true },
        containerColor = HbCaramel,
        contentColor = HbFrothWhite,
        shape = CircleShape,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .navigationBarsPadding()
          .padding(end = 4.dp, bottom = 16.dp)
          .testTag("recipe_matrix_add_fab")
      ) {
        Icon(
          imageVector = Icons.Default.Add,
          contentDescription = "Add Menu Item or Link Ingredient",
          modifier = Modifier.size(26.dp)
        )
      }
  }
  }

  // Quick choice modal from Recipe Matrix FAB
  if (showFabChoiceDialog) {
    AlertDialog(
      onDismissRequest = { showFabChoiceDialog = false },
      containerColor = GahwaDialogBg,
      shape = RoundedCornerShape(20.dp),
      title = {
        Text(
          text = "ምን መጨመር ይፈልጋሉ?",
          color = GahwaTextPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 16.sp
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Surface(
            onClick = {
              showFabChoiceDialog = false
              showAddMenuDialog = true
            },
            shape = RoundedCornerShape(14.dp),
            color = GahwaCardInnerBg,
            border = BorderStroke(1.dp, HbCaramel.copy(alpha = 0.5f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("fab_choice_add_menu")
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(HbCaramel),
                contentAlignment = Alignment.Center
              ) {
                Icon(Icons.Default.RestaurantMenu, contentDescription = null, tint = HbFrothWhite, modifier = Modifier.size(20.dp))
              }
              Column(modifier = Modifier.weight(1f)) {
                Text("አዲስ ሜኑ (Add Menu Item)", color = GahwaTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("ለማዘዣ እና ለትርፍ ስሌት አዲስ ምግብ/መጠጥ", color = GahwaTextMuted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }

          Surface(
            onClick = {
              showFabChoiceDialog = false
              if (menuItems.isNotEmpty()) {
                showPickMenuForLinkDialog = true
              } else {
                scope.launch { snackbarHostState.showSnackbar("መጀመሪያ ሜኑ ይጨምሩ") }
              }
            },
            shape = RoundedCornerShape(14.dp),
            color = GahwaCardInnerBg,
            border = BorderStroke(1.dp, GahwaSolidCardBorder),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("fab_choice_link_ingredient")
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(HbWarmCream),
                contentAlignment = Alignment.Center
              ) {
                Icon(Icons.Default.Link, contentDescription = null, tint = HbDarkRoast, modifier = Modifier.size(20.dp))
              }
              Column(modifier = Modifier.weight(1f)) {
                Text("ግብዓት አገናኝ (Link Ingredient)", color = GahwaTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("ጥሬ ዕቃ ከሜኑ ጋር ለወጪ እና ትርፍ ስሌት", color = GahwaTextMuted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { showFabChoiceDialog = false }) {
          Text("ተመለስ", color = GahwaTextPrimary)
        }
      }
    )
  }

  // Reuse AddMenuItemDialog from ManagerPortalScreen
  if (showAddMenuDialog) {
    AddMenuItemDialog(
      onDismiss = { showAddMenuDialog = false },
      onConfirm = { name, category, price, desc ->
        val created = viewModel.addNewMenuItem(
          name = name,
          category = category,
          price = price,
          description = desc,
          trackStock = false
        )
        showAddMenuDialog = false
        val alreadyLinked = viewModel.recipes.value.any { it.menuItemId == created.id }
        if (!alreadyLinked && inventory.isNotEmpty()) {
          linkingMenuItem = created
          scope.launch {
            snackbarHostState.showSnackbar("'${created.name}' ተጨምሯል — አሁን ግብዓት ያገናኙ")
          }
        } else {
          scope.launch {
            snackbarHostState.showSnackbar("'$name' ወደ ሜኑ ተጨምሯል!")
          }
        }
      }
    )
  }

  // Menu Picker before linking ingredient from FAB
  if (showPickMenuForLinkDialog) {
    PickMenuItemForRecipeDialog(
      menuItems = menuItems,
      onDismiss = { showPickMenuForLinkDialog = false },
      onSelect = { chosen ->
        showPickMenuForLinkDialog = false
        linkingMenuItem = chosen
      }
    )
  }

  // Link Ingredient to Recipe Dialog
  linkingMenuItem?.let { targetMenu ->
    LinkRecipeIngredientDialog(
      menuItem = targetMenu,
      availableIngredients = inventory,
      onDismiss = { linkingMenuItem = null },
      onLink = { ingredientName, qty ->
        viewModel.addOrUpdateRecipe(targetMenu.id, ingredientName, qty)
        linkingMenuItem = null
        scope.launch {
          snackbarHostState.showSnackbar("'${targetMenu.name}' ከ '$ingredientName' ($qty) ጋር ተያይዟል!")
        }
      }
    )
  }
}

@Composable
private fun RecipeMatrixItemCard(
  menuItem: MenuItem,
  itemRecipes: List<RecipeItem>,
  inventoryMap: Map<String, InventoryItem>,
  onAddIngredient: () -> Unit,
  onRemoveIngredient: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  var calculatedCogs = 0.0
  itemRecipes.forEach { rec ->
    val inv = inventoryMap[rec.inventoryItemName.trim().lowercase()]
    if (inv != null) {
      calculatedCogs += rec.quantityNeeded * inv.unitCost
    }
  }
  val effectiveCogs = if (calculatedCogs > 0) calculatedCogs else menuItem.costPrice
  val netProfit = (menuItem.price - effectiveCogs).coerceAtLeast(0.0)
  val marginPercent = if (menuItem.price > 0) (netProfit / menuItem.price) * 100.0 else 0.0
  val isLinked = itemRecipes.isNotEmpty()

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("recipe_matrix_item_${menuItem.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
    border = BorderStroke(
      1.dp,
      if (isLinked) GahwaSolidCardBorder else Color(0xFFD97706).copy(alpha = 0.55f)
    )
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = menuItem.name,
            color = GahwaTextPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.height(2.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = menuItem.category,
              color = GahwaTextMuted,
              fontSize = 11.5.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false)
            )
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = if (isLinked) GahwaGreen.copy(alpha = 0.14f) else Color(0xFFD97706).copy(alpha = 0.14f)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
              ) {
                Icon(
                  imageVector = if (isLinked) Icons.Default.CheckCircle else Icons.Default.Warning,
                  contentDescription = null,
                  tint = if (isLinked) GahwaGreen else Color(0xFFD97706),
                  modifier = Modifier.size(11.dp)
                )
                Text(
                  text = if (isLinked) "ተያይዟል" else "ያልተያያዘ",
                  color = if (isLinked) GahwaGreen else Color(0xFFD97706),
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp,
                  maxLines = 1,
                  softWrap = false
                )
              }
            }
          }
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "${menuItem.price.toInt()} ETB",
            color = GahwaGold,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1,
            softWrap = false
          )
          Text(
            text = "COGS: ${"%,.1f".format(effectiveCogs)}",
            color = GahwaTextSecondary,
            fontSize = 11.sp,
            maxLines = 1,
            softWrap = false
          )
          Text(
            text = "+${"%,.1f".format(netProfit)} (${marginPercent.toInt()}%)",
            color = GahwaGreen,
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            maxLines = 1,
            softWrap = false
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider(color = GahwaSolidCardBorder.copy(alpha = 0.5f))
      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "ግብዓቶች (${itemRecipes.size})",
          color = GahwaTextSecondary,
          fontWeight = FontWeight.SemiBold,
          fontSize = 12.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        // Symbol-only '+' button to link an ingredient with 48.dp touch target
        IconButton(
          onClick = onAddIngredient,
          modifier = Modifier.testTag("add_recipe_ingredient_btn_${menuItem.id}")
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(HbCaramel),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = "Add ingredient to ${menuItem.name}",
              tint = HbFrothWhite,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }

      if (itemRecipes.isEmpty()) {
        Text(
          text = "ምንም የተያያዘ ግብዓት የለም (45% ወጪ ይገመታል)",
          color = Color(0xFFD97706),
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      } else {
        Spacer(modifier = Modifier.height(4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          itemRecipes.forEach { rec ->
            val inv = inventoryMap[rec.inventoryItemName.trim().lowercase()]
            val unit = inv?.unit ?: "units"
            val lineCost = if (inv != null) rec.quantityNeeded * inv.unitCost else 0.0

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(GahwaCardInnerBg)
                .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.Link, contentDescription = null, tint = HbCaramel, modifier = Modifier.size(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = rec.inventoryItemName,
                  color = GahwaTextPrimary,
                  fontWeight = FontWeight.Medium,
                  fontSize = 12.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${rec.quantityNeeded} $unit • ${"%,.2f".format(lineCost)} ETB",
                  color = GahwaGold,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 11.sp,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis
                )
              }
              IconButton(
                onClick = { onRemoveIngredient(rec.inventoryItemName) },
                modifier = Modifier.testTag("remove_recipe_btn_${menuItem.id}_${rec.inventoryItemName}")
              ) {
                Icon(
                  imageVector = Icons.Default.Delete,
                  contentDescription = "Delete ${rec.inventoryItemName}",
                  tint = Color(0xFFEF4444),
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PickMenuItemForRecipeDialog(
  menuItems: List<MenuItem>,
  onDismiss: () -> Unit,
  onSelect: (MenuItem) -> Unit
) {
  var query by remember { mutableStateOf("") }
  val matches = remember(menuItems, query) {
    if (query.isBlank()) menuItems
    else menuItems.filter {
      it.name.contains(query, ignoreCase = true) || it.category.contains(query, ignoreCase = true)
    }
  }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    shape = RoundedCornerShape(20.dp),
    title = {
      Text("ሜኑ ይምረጡ (Select Menu)", color = GahwaTextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    },
    text = {
      ProvideSafeTextToolbar {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("ፈልግ...", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = HbCaramel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .height(260.dp)
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            matches.forEach { item ->
              Surface(
                onClick = { onSelect(item) },
                shape = RoundedCornerShape(10.dp),
                color = GahwaCardInnerBg,
                border = BorderStroke(1.dp, GahwaSolidCardBorder),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = item.name,
                    color = GahwaTextPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "${item.price.toInt()} ETB",
                    color = GahwaGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    softWrap = false
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("ሰርዝ", color = GahwaTextPrimary)
      }
    }
  )
}

// ---------------------------------------------------------------------------
// DIALOGS
// ---------------------------------------------------------------------------

@Composable
fun AddInventoryItemDialog(
  onDismiss: () -> Unit,
  onConfirm: (name: String, stock: Double, cost: Double, threshold: Double, unit: String) -> Unit
) {
  var name by remember { mutableStateOf("") }
  var stockStr by remember { mutableStateOf("50.0") }
  var costStr by remember { mutableStateOf("25.0") }
  var thresholdStr by remember { mutableStateOf("10.0") }
  var unit by remember { mutableStateOf("kg") }
  var validationError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    shape = RoundedCornerShape(20.dp),
    title = {
      Text("አዲስ የጥሬ ዕቃ ክምችት መዝግብ", color = GahwaTextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    },
    text = {
      ProvideSafeTextToolbar {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.verticalScroll(rememberScrollState())
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            validationError = null
          },
          label = { Text("የጥሬ ዕቃ ስም (Item Name)") },
          isError = validationError != null && name.isBlank(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("add_inv_name_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = stockStr,
            onValueChange = {
              stockStr = it
              validationError = null
            },
            label = { Text("የአሁን ክምችት (Stock)") },
            isError = validationError != null && parseSafeStockNumber(stockStr) == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("add_inv_stock_input")
          )
          OutlinedTextField(
            value = unit,
            onValueChange = {
              unit = it
              validationError = null
            },
            label = { Text("መለኪያ (Unit)") },
            isError = validationError != null && unit.isBlank(),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("add_inv_unit_input")
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = costStr,
            onValueChange = {
              costStr = it
              validationError = null
            },
            label = { Text("የአንዱ ወጪ (Unit Cost ETB)") },
            isError = validationError != null && parseSafeStockNumber(costStr) == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("add_inv_cost_input")
          )
          OutlinedTextField(
            value = thresholdStr,
            onValueChange = {
              thresholdStr = it
              validationError = null
            },
            label = { Text("ማስጠንቀቂያ ገደብ (Threshold)") },
            isError = validationError != null && parseSafeStockNumber(thresholdStr) == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("add_inv_threshold_input")
          )
        }
        validationError?.let { err ->
          Text(
            text = err,
            color = Color(0xFFEF4444),
            fontSize = 12.sp,
            modifier = Modifier.testTag("add_inv_error_text")
          )
        }
      }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val trimmedName = name.trim()
          val trimmedUnit = unit.trim()
          val stock = parseSafeStockNumber(stockStr)
          val cost = parseSafeStockNumber(costStr)
          val threshold = parseSafeStockNumber(thresholdStr)
          when {
            trimmedName.isEmpty() -> validationError = "እባክዎ የጥሬ ዕቃውን ስም ያስገቡ"
            trimmedUnit.isEmpty() -> validationError = "እባክዎ መለኪያ (Unit) ያስገቡ"
            stock == null -> validationError = "እባክዎ ትክክለኛ የክምችት ቁጥር ያስገቡ (0 ወይም በላይ)"
            cost == null -> validationError = "እባክዎ ትክክለኛ የአንዱ ወጪ ያስገቡ (0 ወይም በላይ)"
            threshold == null -> validationError = "እባክዎ ትክክለኛ ማስጠንቀቂያ ገደብ ያስገቡ (0 ወይም በላይ)"
            else -> onConfirm(trimmedName, stock, cost, threshold, trimmedUnit)
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel),
        modifier = Modifier.testTag("add_inv_save_btn")
      ) {
        Text("መዝግብ (Save)", color = HbFrothWhite, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("ሰርዝ", color = GahwaTextPrimary)
      }
    }
  )
}

@Composable
fun QuickRestockDialog(
  item: InventoryItem,
  onDismiss: () -> Unit,
  onRestock: (Double) -> Unit
) {
  var customAmountStr by remember { mutableStateOf("10.0") }
  var validationError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    shape = RoundedCornerShape(20.dp),
    title = {
      Text("ክምችት ጨምር / ሙላ: ${item.itemName}", color = GahwaTextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    },
    text = {
      ProvideSafeTextToolbar {
      Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.verticalScroll(rememberScrollState())
      ) {
        Text(
          text = "የአሁን ክምችት: ${item.currentStock} ${item.unit} • ገደብ: ${item.lowStockThreshold} ${item.unit}",
          color = GahwaTextMuted,
          fontSize = 12.sp
        )

        // Quick add buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          listOf(5.0, 10.0, 25.0, 50.0).forEach { amt ->
            OutlinedButton(
              onClick = {
                customAmountStr = amt.toString()
                validationError = null
              },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, if (customAmountStr == amt.toString()) HbCaramel else GahwaSolidCardBorder)
            ) {
              Text("+$amt", fontSize = 11.sp, color = GahwaTextPrimary)
            }
          }
        }

        OutlinedTextField(
          value = customAmountStr,
          onValueChange = {
            customAmountStr = it
            validationError = null
          },
          label = { Text("የሚጨመረው ብዛት (${item.unit})") },
          isError = validationError != null,
          supportingText = validationError?.let { err -> { Text(err, color = Color(0xFFEF4444)) } },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("restock_amount_input")
        )
      }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val amt = parseSafeStockNumber(customAmountStr)
          if (amt != null && amt > 0.0) {
            onRestock(amt)
          } else {
            validationError = "እባክዎ ከ 0 በላይ ትክክለኛ ቁጥር ያስገቡ"
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel),
        modifier = Modifier.testTag("restock_confirm_btn")
      ) {
        Text("ክምችት ጨምር", color = HbFrothWhite, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("ሰርዝ", color = GahwaTextPrimary)
      }
    }
  )
}

@Composable
fun EditInventoryItemDialog(
  item: InventoryItem,
  onDismiss: () -> Unit,
  onSave: (newName: String, stock: Double, cost: Double, threshold: Double, unit: String) -> Unit
) {
  var name by remember(item.itemName) { mutableStateOf(item.itemName) }
  var stockStr by remember(item.itemName) { mutableStateOf(item.currentStock.toString()) }
  var costStr by remember(item.itemName) { mutableStateOf(item.unitCost.toString()) }
  var thresholdStr by remember(item.itemName) { mutableStateOf(item.lowStockThreshold.toString()) }
  var unit by remember(item.itemName) { mutableStateOf(item.unit) }
  var validationError by remember(item.itemName) { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    shape = RoundedCornerShape(20.dp),
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.Edit,
          contentDescription = null,
          tint = HbCaramel,
          modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "ክምችት አስተካክል: ${item.itemName}",
          color = GahwaTextPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 16.sp
        )
      }
    },
    text = {
      ProvideSafeTextToolbar {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.verticalScroll(rememberScrollState())
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            validationError = null
          },
          label = { Text("የጥሬ ዕቃ ስም (Item Name)") },
          isError = validationError != null && name.isBlank(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("edit_inv_name_input")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = stockStr,
            onValueChange = {
              stockStr = it
              validationError = null
            },
            label = { Text("የአሁን ክምችት (Stock)") },
            isError = validationError != null && parseSafeStockNumber(stockStr) == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1.2f).testTag("edit_stock_input")
          )
          OutlinedTextField(
            value = unit,
            onValueChange = {
              unit = it
              validationError = null
            },
            label = { Text("መለኪያ (Unit)") },
            isError = validationError != null && unit.isBlank(),
            singleLine = true,
            modifier = Modifier.weight(0.8f).testTag("edit_inv_unit_input")
          )
        }

        // Quick add helper chips
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf(5.0, 10.0, 25.0, 50.0).forEach { addAmt ->
            OutlinedButton(
              onClick = {
                val cur = parseSafeStockNumber(stockStr) ?: item.currentStock
                stockStr = (cur + addAmt).toString()
                validationError = null
              },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(8.dp),
              contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 2.dp)
            ) {
              Text("+$addAmt", fontSize = 10.5.sp, color = HbCaramel)
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = costStr,
            onValueChange = {
              costStr = it
              validationError = null
            },
            label = { Text("የአንዱ ወጪ (ETB)") },
            isError = validationError != null && parseSafeStockNumber(costStr) == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("edit_cost_input")
          )
          OutlinedTextField(
            value = thresholdStr,
            onValueChange = {
              thresholdStr = it
              validationError = null
            },
            label = { Text("ማስጠንቀቂያ ገደብ") },
            isError = validationError != null && parseSafeStockNumber(thresholdStr) == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("edit_threshold_input")
          )
        }
        validationError?.let { err ->
          Text(
            text = err,
            color = Color(0xFFEF4444),
            fontSize = 12.sp,
            modifier = Modifier.testTag("edit_inv_error_text")
          )
        }
      }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val trimmedName = name.trim()
          val trimmedUnit = unit.trim()
          val s = parseSafeStockNumber(stockStr)
          val c = parseSafeStockNumber(costStr)
          val t = parseSafeStockNumber(thresholdStr)
          when {
            trimmedName.isEmpty() -> validationError = "እባክዎ የጥሬ ዕቃውን ስም ያስገቡ"
            trimmedUnit.isEmpty() -> validationError = "እባክዎ መለኪያ (Unit) ያስገቡ"
            s == null -> validationError = "እባክዎ ትክክለኛ የክምችት ቁጥር ያስገቡ (0 ወይም በላይ)"
            c == null -> validationError = "እባክዎ ትክክለኛ የአንዱ ወጪ ያስገቡ (0 ወይም በላይ)"
            t == null -> validationError = "እባክዎ ትክክለኛ ማስጠንቀቂያ ገደብ ያስገቡ (0 ወይም በላይ)"
            else -> onSave(trimmedName, s, c, t, trimmedUnit)
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel),
        modifier = Modifier.testTag("save_inventory_edit_btn")
      ) {
        Text("አስቀምጥ (Save)", color = HbFrothWhite, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("ተመለስ", color = GahwaTextPrimary)
      }
    }
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkRecipeIngredientDialog(
  menuItem: MenuItem,
  availableIngredients: List<InventoryItem>,
  onDismiss: () -> Unit,
  onLink: (ingredientName: String, quantityNeeded: Double) -> Unit
) {
  var selectedIngredient by remember { mutableStateOf(availableIngredients.firstOrNull()?.itemName ?: "") }
  var quantityStr by remember { mutableStateOf("0.05") }
  var expanded by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val chosenInv = availableIngredients.find { it.itemName == selectedIngredient }
  val unit = chosenInv?.unit ?: "units"

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = GahwaDialogBg,
    shape = RoundedCornerShape(20.dp),
    title = {
      Text("ግብዓት ከአዘገጃጀት ጋር አገናኝ", color = GahwaTextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    },
    text = {
      ProvideSafeTextToolbar {
      Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.verticalScroll(rememberScrollState())
      ) {
        Text(
          text = "ለሜኑ: '${menuItem.name}'",
          color = GahwaGold,
          fontWeight = FontWeight.Bold,
          fontSize = 13.sp
        )

        if (availableIngredients.isEmpty()) {
          Text(
            text = "መጀመሪያ በጥሬ ዕቃዎች ሰንጠረዥ (Inventory Table) ግብዓቶችን ይጨምሩ።\nPlease add raw ingredients in Inventory first.",
            color = Color(0xFFD97706),
            fontSize = 12.5.sp
          )
        } else {
          ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it }
          ) {
            OutlinedTextField(
              value = selectedIngredient,
              onValueChange = {},
              readOnly = true,
              label = { Text("ጥሬ ዕቃ ይምረጡ") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
              modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(
              expanded = expanded,
              onDismissRequest = { expanded = false }
            ) {
              availableIngredients.forEach { inv ->
                DropdownMenuItem(
                  text = { Text("${inv.itemName} (${inv.unit})") },
                  onClick = {
                    selectedIngredient = inv.itemName
                    validationError = null
                    expanded = false
                  }
                )
              }
            }
          }

          OutlinedTextField(
            value = quantityStr,
            onValueChange = {
              quantityStr = it
              validationError = null
            },
            label = { Text("የሚያስፈልገው መጠን ($unit)") },
            isError = validationError != null,
            supportingText = validationError?.let { err -> { Text(err, color = Color(0xFFEF4444)) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("recipe_quantity_input")
          )
        }
      }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val qty = parseSafeStockNumber(quantityStr)
          when {
            selectedIngredient.isBlank() -> validationError = "እባክዎ ጥሬ ዕቃ ይምረጡ"
            qty == null || qty <= 0.0 -> validationError = "እባክዎ ከ 0 በላይ ትክክለኛ መጠን ያስገቡ"
            else -> onLink(selectedIngredient, qty)
          }
        },
        enabled = availableIngredients.isNotEmpty(),
        colors = ButtonDefaults.buttonColors(containerColor = HbCaramel),
        modifier = Modifier.testTag("recipe_link_confirm_btn")
      ) {
        Text("አገናኝ (Link)", color = HbFrothWhite, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("ሰርዝ", color = GahwaTextPrimary)
      }
    }
  )
}
