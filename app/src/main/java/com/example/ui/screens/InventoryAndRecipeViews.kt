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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Payments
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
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
  val inventorySyncError by viewModel.inventorySyncError.collectAsState()
  val pendingInventorySyncCount by viewModel.pendingInventorySyncCount.collectAsState()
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "የጥሬ ዕቃ ክምችት ሰንጠረዥ (Inventory Table)",
                color = GahwaTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
              )
              Text(
                text = "ጠቅላላ የጥሬ ዕቃዎች ብዛት: ${inventory.size} ዓይነቶች",
                color = GahwaTextMuted,
                fontSize = 12.sp
              )
            }
            Button(
              onClick = { showAddDialog = true },
              colors = ButtonDefaults.buttonColors(containerColor = HbCaramel),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.testTag("add_inventory_item_button")
            ) {
              Icon(Icons.Default.Add, contentDescription = "Add", tint = HbFrothWhite, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("አዲስ ጥሬ ዕቃ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                  Icon(Icons.Default.Payments, contentDescription = null, tint = GahwaGold, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("የክምችት ዋጋ (Valuation)", color = GahwaTextMuted, fontSize = 11.sp)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "${"%,.2f".format(totalValuation)} ETB",
                  color = GahwaTextPrimary,
                  fontWeight = FontWeight.Bold,
                  fontSize = 15.sp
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
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("ማንቂያዎች (Alerts)", color = if (lowStockCount > 0) Color(0xFFFCA5A5) else GahwaTextMuted, fontSize = 11.sp)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = if (lowStockCount > 0) "$lowStockCount ዝቅተኛ / ያለቀ" else "ክምችት ሙሉ ነው",
                  color = if (lowStockCount > 0) Color(0xFFF87171) else GahwaGreen,
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.sp
                )
              }
            }
          }
        }
      }
    }

    if (inventorySyncError != null || pendingInventorySyncCount > 0) {
      item {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("inventory_sync_warning_banner"),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = Color(0xFF3B2412)),
          border = BorderStroke(1.dp, Color(0xFFF59E0B))
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Warning,
              contentDescription = "Sync warning",
              tint = Color(0xFFFBBF24),
              modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (pendingInventorySyncCount > 0) {
                  "$pendingInventorySyncCount የክምችት ለውጦች ወደ ክላውድ ለመላክ እየጠበቁ ነው"
                } else {
                  "የክምችት ክላውድ ማመሳሰል ማስጠንቀቂያ"
                },
                color = Color(0xFFFEF3C7),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
              )
              inventorySyncError?.let { err ->
                Text(
                  text = err,
                  color = Color(0xFFFDE68A),
                  fontSize = 11.sp,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            OutlinedButton(
              onClick = { viewModel.retryPendingInventorySyncs() },
              border = BorderStroke(1.dp, Color(0xFFFBBF24)),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.testTag("inventory_sync_retry_button")
            ) {
              Text("ድገም", color = Color(0xFFFEF3C7), fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
      Spacer(modifier = Modifier.height(30.dp))
    }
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
        horizontalArrangement = Arrangement.SpaceBetween,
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
            text = "የአንዱ ዋጋ: ${item.unitCost} ETB/${item.unit} • ድምር ዋጋ: ${"%,.2f".format(item.totalValuation)} ETB",
            color = GahwaTextMuted,
            fontSize = 11.sp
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
            fontSize = 11.sp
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
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "የማስጠንቀቂያ ገደብ (Threshold): ${item.lowStockThreshold} ${item.unit}",
          color = GahwaTextMuted,
          fontSize = 11.sp
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          // Quick Restock Button
          Button(
            onClick = onRestock,
            colors = ButtonDefaults.buttonColors(containerColor = HbCaramel),
            shape = RoundedCornerShape(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
          ) {
            Icon(Icons.Default.Add, contentDescription = "Restock", tint = HbFrothWhite, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("ሙላ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = HbFrothWhite)
          }

          // Edit Button with clear label
          OutlinedButton(
            onClick = onEdit,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, HbCaramel),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = HbCaramel),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier.testTag("edit_inventory_btn_${item.itemName}")
          ) {
            Icon(Icons.Default.Edit, contentDescription = "Edit ${item.itemName}", modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("አስተካክል", fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }

          // Delete Button
          OutlinedButton(
            onClick = onDelete,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.5f)),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)
          ) {
            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(13.dp))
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
  var linkingMenuItem by remember { mutableStateOf<MenuItem?>(null) }

  val inventoryMap = remember(inventory) {
    inventory.associateBy { it.itemName }
  }

  val recipesByMenuItem = remember(recipes) {
    recipes.groupBy { it.menuItemId }
  }

  val filteredMenuItems = remember(menuItems, searchQuery) {
    if (searchQuery.isBlank()) {
      menuItems
    } else {
      menuItems.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
          it.category.contains(searchQuery, ignoreCase = true)
      }
    }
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
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "የምግብ አዘገጃጀት ማትሪክስ (Recipe Linking Matrix)",
                color = GahwaTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
              )
              Text(
                text = "እያንዳንዱ ሜኑ ከጥሬ ዕቃዎች ጋር ተያይዞ ትክክለኛ ወጪ (COGS) እና የተጣራ ትርፍ ይሰላል።",
                color = GahwaTextMuted,
                fontSize = 12.sp
              )
            }
            Icon(Icons.Default.MenuBook, contentDescription = null, tint = HbCaramel, modifier = Modifier.size(28.dp))
          }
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
            val itemRecipes = recipesByMenuItem[menuItem.id] ?: emptyList()

            var calculatedCogs = 0.0
            itemRecipes.forEach { rec ->
              val inv = inventoryMap[rec.inventoryItemName]
              if (inv != null) {
                calculatedCogs += rec.quantityNeeded * inv.unitCost
              }
            }
            val effectiveCogs = if (calculatedCogs > 0) calculatedCogs else menuItem.costPrice
            val netProfit = (menuItem.price - effectiveCogs).coerceAtLeast(0.0)
            val marginPercent = if (menuItem.price > 0) (netProfit / menuItem.price) * 100.0 else 0.0

            Card(
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("recipe_matrix_item_${menuItem.id}"),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
              border = BorderStroke(1.dp, GahwaSolidCardBorder)
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Top
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = menuItem.name,
                      color = GahwaTextPrimary,
                      fontWeight = FontWeight.Bold,
                      fontSize = 15.sp
                    )
                    Text(
                      text = "ምድብ: ${menuItem.category}",
                      color = GahwaTextMuted,
                      fontSize = 11.sp
                    )
                  }

                  Column(horizontalAlignment = Alignment.End) {
                    Text(
                      text = "የመሸጫ ዋጋ: ${menuItem.price.toInt()} ETB",
                      color = GahwaGold,
                      fontWeight = FontWeight.Bold,
                      fontSize = 13.sp
                    )
                    Text(
                      text = "ግብዓት ወጪ (COGS): ${"%,.2f".format(effectiveCogs)} ETB",
                      color = GahwaTextSecondary,
                      fontSize = 11.sp
                    )
                    Text(
                      text = "የተጣራ ትርፍ: +${"%,.2f".format(netProfit)} ETB (${marginPercent.toInt()}%)",
                      color = GahwaGreen,
                      fontWeight = FontWeight.Bold,
                      fontSize = 12.sp
                    )
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = GahwaSolidCardBorder.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "የሚያስፈልጉ ግብዓቶች / ቅመሞች (${itemRecipes.size}):",
                    color = GahwaTextSecondary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                  )
                  Button(
                    onClick = { linkingMenuItem = menuItem },
                    colors = ButtonDefaults.buttonColors(containerColor = HbWarmCream),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                  ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Ingredient", tint = HbDarkRoast, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("ግብዓት ጨምር", fontSize = 11.sp, color = HbDarkRoast, fontWeight = FontWeight.Bold)
                  }
                }

                if (itemRecipes.isEmpty()) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "ምንም የተያያዘ ግብዓት የለም (መደበኛ 45% ወጪ ይገመታል)",
                    color = Color(0xFFD97706),
                    fontSize = 11.sp
                  )
                } else {
                  Spacer(modifier = Modifier.height(6.dp))
                  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    itemRecipes.forEach { rec ->
                      val inv = inventoryMap[rec.inventoryItemName]
                      val unit = inv?.unit ?: "units"
                      val lineCost = if (inv != null) rec.quantityNeeded * inv.unitCost else 0.0

                      Row(
                        modifier = Modifier
                          .fillMaxWidth()
                          .clip(RoundedCornerShape(8.dp))
                          .background(GahwaCardInnerBg)
                          .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                          Icon(Icons.Default.Link, contentDescription = null, tint = HbCaramel, modifier = Modifier.size(14.dp))
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(
                            text = "${rec.inventoryItemName}: ",
                            color = GahwaTextPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                          )
                          Text(
                            text = "${rec.quantityNeeded} $unit",
                            color = GahwaGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                          )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                          Text(
                            text = "${"%,.2f".format(lineCost)} ETB",
                            color = GahwaTextMuted,
                            fontSize = 11.sp
                          )
                          Spacer(modifier = Modifier.width(6.dp))
                          IconButton(
                            onClick = {
                              viewModel.removeRecipe(menuItem.id, rec.inventoryItemName)
                              scope.launch {
                                snackbarHostState.showSnackbar("ግብዓት '${rec.inventoryItemName}' ተነስቷል")
                              }
                            },
                            modifier = Modifier.testTag("remove_recipe_btn_${menuItem.id}_${rec.inventoryItemName}")
                          ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove ${rec.inventoryItemName}", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
          if (rowItems.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    } else {
      items(filteredMenuItems, key = { it.id }) { menuItem ->
        val itemRecipes = recipesByMenuItem[menuItem.id] ?: emptyList()

        // Calculate total COGS from linked recipes
        var calculatedCogs = 0.0
        itemRecipes.forEach { rec ->
          val inv = inventoryMap[rec.inventoryItemName]
          if (inv != null) {
            calculatedCogs += rec.quantityNeeded * inv.unitCost
          }
        }
        val effectiveCogs = if (calculatedCogs > 0) calculatedCogs else menuItem.costPrice
        val netProfit = (menuItem.price - effectiveCogs).coerceAtLeast(0.0)
        val marginPercent = if (menuItem.price > 0) (netProfit / menuItem.price) * 100.0 else 0.0

        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("recipe_matrix_item_${menuItem.id}"),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = GahwaCardBg),
          border = BorderStroke(1.dp, GahwaSolidCardBorder)
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            // Top Row: Menu name, selling price, COGS and Net Profit
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Top
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = menuItem.name,
                  color = GahwaTextPrimary,
                  fontWeight = FontWeight.Bold,
                  fontSize = 15.sp
                )
                Text(
                  text = "ምድብ: ${menuItem.category}",
                  color = GahwaTextMuted,
                  fontSize = 11.sp
                )
              }

              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = "የመሸጫ ዋጋ: ${menuItem.price.toInt()} ETB",
                  color = GahwaGold,
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp
                )
                Text(
                  text = "ግብዓት ወጪ (COGS): ${"%,.2f".format(effectiveCogs)} ETB",
                  color = GahwaTextSecondary,
                  fontSize = 11.sp
                )
                Text(
                  text = "የተጣራ ትርፍ: +${"%,.2f".format(netProfit)} ETB (${marginPercent.toInt()}%)",
                  color = GahwaGreen,
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.sp
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = GahwaSolidCardBorder.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))

            // Linked Ingredients header
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "የሚያስፈልጉ ግብዓቶች / ቅመሞች (${itemRecipes.size}):",
                color = GahwaTextSecondary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
              )
              Button(
                onClick = { linkingMenuItem = menuItem },
                colors = ButtonDefaults.buttonColors(containerColor = HbWarmCream),
                shape = RoundedCornerShape(10.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
              ) {
                Icon(Icons.Default.Add, contentDescription = "Add Ingredient", tint = HbDarkRoast, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("ግብዓት ጨምር", fontSize = 11.sp, color = HbDarkRoast, fontWeight = FontWeight.Bold)
              }
            }

            if (itemRecipes.isEmpty()) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "ምንም የተያያዘ ግብዓት የለም (መደበኛ 45% ወጪ ይገመታል)",
                color = Color(0xFFD97706),
                fontSize = 11.sp
              )
            } else {
              Spacer(modifier = Modifier.height(6.dp))
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemRecipes.forEach { rec ->
                  val inv = inventoryMap[rec.inventoryItemName]
                  val unit = inv?.unit ?: "units"
                  val lineCost = if (inv != null) rec.quantityNeeded * inv.unitCost else 0.0

                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(8.dp))
                      .background(GahwaCardInnerBg)
                      .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Default.Link, contentDescription = null, tint = HbCaramel, modifier = Modifier.size(14.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = "${rec.inventoryItemName}: ",
                        color = GahwaTextPrimary,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                      )
                      Text(
                        text = "${rec.quantityNeeded} $unit",
                        color = GahwaGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                      )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text(
                        text = "${"%,.2f".format(lineCost)} ETB",
                        color = GahwaTextMuted,
                        fontSize = 11.sp
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      IconButton(
                        onClick = {
                          viewModel.removeRecipe(menuItem.id, rec.inventoryItemName)
                          scope.launch {
                            snackbarHostState.showSnackbar("ግብዓት '${rec.inventoryItemName}' ተነስቷል")
                          }
                        },
                        modifier = Modifier.testTag("remove_recipe_btn_${menuItem.id}_${rec.inventoryItemName}")
                      ) {
                        Icon(Icons.Default.Close, contentDescription = "Remove ${rec.inventoryItemName}", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(24.dp))
    }
  }
  }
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
