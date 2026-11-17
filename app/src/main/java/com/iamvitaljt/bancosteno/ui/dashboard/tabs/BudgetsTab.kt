package com.iamvitaljt.bancosteno.ui.dashboard.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.data.model.Currency
import com.iamvitaljt.bancosteno.data.model.Transaction
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import com.iamvitaljt.bancosteno.domain.util.CurrencyFormatter
import com.iamvitaljt.bancosteno.ui.theme.AvailableAppColors
import com.iamvitaljt.bancosteno.ui.theme.BudgetIconCatalog
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons
import com.iamvitaljt.bancosteno.ui.util.ThousandsSeparatorVisualTransformation
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

private val BUDGET_PALETTE = listOf(
    Color(0xFFFF9800), // Orange
    Color(0xFFE91E63), // Pink/Magenta
    Color(0xFF4CAF50), // Green
    Color(0xFF9C27B0), // Purple
    Color(0xFF00BCD4), // Cyan
    Color(0xFFFF5722), // Deep Orange
    Color(0xFF3F51B5), // Indigo
    Color(0xFF009688), // Teal
    Color(0xFF673AB7)  // Deep Purple
)

data class BudgetVisual(val iconRes: Int, val iconName: String, val color: Color?)

fun parseBudgetVisuals(rawMetadata: String): Map<Int, BudgetVisual> {
    val result = mutableMapOf<Int, BudgetVisual>()
    if (rawMetadata.isBlank()) return result

    // 1. Pipe format: "key;icon;color|key;icon;color"
    if (rawMetadata.contains(";") || rawMetadata.contains("|")) {
        try {
            rawMetadata.split("|").filter { it.isNotBlank() }.forEach { item ->
                val parts = item.split(";")
                val catKey = parts.getOrNull(0)?.toIntOrNull()
                if (catKey != null) {
                    val iconName = parts.getOrNull(1)?.ifEmpty { "hash" } ?: "hash"
                    val colorLong = parts.getOrNull(2)?.toLongOrNull()
                    val iconRes = BudgetIconCatalog.getDrawable(iconName)
                    val color = if (colorLong != null && colorLong != 0L) Color(colorLong.toInt()) else null
                    result[catKey] = BudgetVisual(iconRes = iconRes, iconName = iconName, color = color)
                }
            }
            if (result.isNotEmpty()) return result
        } catch (_: Exception) {}
    }

    // 2. JSON format fallback
    try {
        val json = JSONObject(rawMetadata)
        val keys = json.keys()
        while (keys.hasNext()) {
            val keyStr = keys.next()
            val catKey = keyStr.toIntOrNull() ?: continue
            val item = json.getJSONObject(keyStr)
            val iconName = item.optString("icon", "hash")
            val colorLong = if (item.has("color")) item.optLong("color") else null
            val iconRes = BudgetIconCatalog.getDrawable(iconName)
            val color = if (colorLong != null && colorLong != 0L) Color(colorLong.toInt()) else null
            result[catKey] = BudgetVisual(iconRes = iconRes, iconName = iconName, color = color)
        }
    } catch (_: Exception) {}
    return result
}

@Composable
fun BudgetsTab(
    categories: List<Category>,
    transactions: List<Transaction>,
    currency: Currency,
    budgetMetadata: String = "",
    onSaveCategory: (Category) -> Unit,
    onUpdateBudgetVisual: (Int, String, Long) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    var showNewBudgetDialog by remember { mutableStateOf(false) }
    var editingBudgetCategory by remember { mutableStateOf<Category?>(null) }

    val budgetedCategories = remember(categories) {
        categories.filter { it.hasBudget }
    }

    val visuals = remember(budgetMetadata) { parseBudgetVisuals(budgetMetadata) }

    Box(modifier = modifier.fillMaxSize()) {
        if (budgetedCategories.isEmpty()) {
            // Empty State
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(id = LucideIcons.PiggyBank),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                    modifier = Modifier.size(72.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.budget_no_budgets),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.budget_no_budgets_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                items(budgetedCategories, key = { it.key }) { category ->
                    val isWeekly = category.isWeeklyBudget
                    val limit = category.budgetLimit ?: 0.0

                    val spent = remember(category, categories, transactions, isWeekly) {
                        calculateCategorySpending(category, categories, transactions, isWeekly)
                    }

                    val visual = visuals[category.key]
                    val budgetIcon = visual?.iconRes ?: R.drawable.ic_lucide_hash
                    val budgetColor = visual?.color ?: MaterialTheme.colorScheme.primary

                    BudgetCard(
                        category = category,
                        limit = limit,
                        spent = spent,
                        isWeekly = isWeekly,
                        currency = currency,
                        customIcon = budgetIcon,
                        customColor = budgetColor,
                        onClick = { editingBudgetCategory = category }
                    )
                }
            }
        }

        // Floating Action Button (+ New)
        ExtendedFloatingActionButton(
            onClick = { showNewBudgetDialog = true },
            icon = { Icon(painter = painterResource(id = LucideIcons.Plus), contentDescription = null) },
            text = { Text(stringResource(R.string.new_budget)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }

    // New Budget Dialog
    if (showNewBudgetDialog) {
        BudgetDialog(
            isEdit = false,
            initialCategory = null,
            categories = categories,
            currency = currency,
            initialVisual = null,
            onDismiss = { showNewBudgetDialog = false },
            onSave = { updatedCat, iconName, colorLong ->
                onSaveCategory(updatedCat)
                onUpdateBudgetVisual(updatedCat.key, iconName, colorLong)
                showNewBudgetDialog = false
            },
            onDelete = {}
        )
    }

    // Edit Budget Dialog
    editingBudgetCategory?.let { catToEdit ->
        val visual = visuals[catToEdit.key]
        BudgetDialog(
            isEdit = true,
            initialCategory = catToEdit,
            categories = categories,
            currency = currency,
            initialVisual = visual,
            onDismiss = { editingBudgetCategory = null },
            onSave = { updatedCat, iconName, colorLong ->
                onSaveCategory(updatedCat)
                onUpdateBudgetVisual(updatedCat.key, iconName, colorLong)
                editingBudgetCategory = null
            },
            onDelete = {
                onSaveCategory(catToEdit.copy(b0 = null, b1 = null))
                editingBudgetCategory = null
            }
        )
    }
}

@Composable
fun BudgetCard(
    category: Category,
    limit: Double,
    spent: Double,
    isWeekly: Boolean,
    currency: Currency,
    customIcon: Int,
    customColor: Color,
    onClick: () -> Unit
) {
    val isAtOrOverBudget = spent >= limit && limit > 0.0
    val isOverBudget = spent > limit && limit > 0.0
    val pct = if (limit > 0.0) ((spent / limit) * 100).toInt() else 0
    val progressFraction = if (limit > 0.0) (spent / limit).coerceIn(0.0, 1.0).toFloat() else 0f

    val periodSubtitle = if (isWeekly) {
        stringResource(R.string.budget_this_week)
    } else {
        val monthName = LocalDate.now().month.getDisplayName(TextStyle.FULL, Locale.getDefault())
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        "${stringResource(R.string.budget_this_month)} · $monthName"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Top Row: Circular Icon + Category Name & Subtitle + Amounts
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circle with custom icon
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(customColor.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = customIcon),
                        contentDescription = null,
                        tint = customColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        val spentFormatted = CurrencyFormatter.format(spent, currency)
                        val limitFormatted = CurrencyFormatter.format(limit, currency)
                        Text(
                            text = "$spentFormatted / $limitFormatted",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isAtOrOverBudget) Color(0xFFFF5252) else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = periodSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (isAtOrOverBudget) {
                    // 100% or over budget: full red bar
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFFF5252))
                    )
                } else if (progressFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxHeight()
                            .background(customColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom Row: Over budget / Remaining + Percentage
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isOverBudget) {
                    val overAmount = CurrencyFormatter.format(spent - limit, currency)
                    Text(
                        text = stringResource(R.string.budget_over_by, overAmount),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFFF5252)
                    )
                } else {
                    val remainingAmount = CurrencyFormatter.format((limit - spent).coerceAtLeast(0.0), currency)
                    Text(
                        text = stringResource(R.string.budget_remaining, remainingAmount),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isAtOrOverBudget) Color(0xFFFF5252) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isAtOrOverBudget) Color(0xFFFF5252) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CategorySingleSelectDialog(
    categories: List<Category>,
    selectedCategoryKey: Int?,
    onCategorySelected: (Category) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    val filteredCategories = remember(categories, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val nonZero = categories.filter { it.key != 0 }
        val filtered = if (q.isEmpty()) {
            nonZero
        } else {
            nonZero.filter {
                it.getFormattedName(categories).lowercase().contains(q) || it.name.lowercase().contains(q)
            }
        }
        filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.getFormattedName(categories) })
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
            dismissOnBackPress = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.82f)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    focusManager.clearFocus()
                }
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.budget_select_category),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Search field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.search)) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = LucideIcons.Search),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    painter = painterResource(id = LucideIcons.X),
                                    contentDescription = stringResource(R.string.clear),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredCategories, key = { it.key }) { cat ->
                        val isSelected = cat.key == selectedCategoryKey
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onCategorySelected(cat)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        onCategorySelected(cat)
                                        onDismiss()
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = cat.getFormattedName(categories),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}

@Composable
fun IconPickerDialog(
    currentIconName: String,
    tintColor: Color,
    onIconSelected: (String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.75f)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.budget_choose_icon),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(16.dp))

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(BudgetIconCatalog.icons) { (iconName, iconRes) ->
                        val isSelected = iconName.equals(currentIconName, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) tintColor.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = if (isSelected) BorderStroke(2.dp, tintColor) else null,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable {
                                        onIconSelected(iconName, iconRes)
                                        onDismiss()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(id = iconRes),
                                        contentDescription = iconName,
                                        tint = if (isSelected) tintColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}

@Composable
fun ColorPickerDialog(
    currentColor: Color,
    onColorSelected: (Color) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.budget_choose_color),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(16.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(AvailableAppColors) { colorLong ->
                        val color = Color(colorLong.toInt())
                        val isSelected = color == currentColor
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = color,
                                border = if (isSelected) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable {
                                        onColorSelected(color)
                                        onDismiss()
                                    }
                            ) {
                                if (isSelected) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(id = LucideIcons.Check),
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}

@Composable
fun BudgetDialog(
    isEdit: Boolean,
    initialCategory: Category?,
    categories: List<Category>,
    currency: Currency,
    initialVisual: BudgetVisual?,
    onDismiss: () -> Unit,
    onSave: (Category, String, Long) -> Unit,
    onDelete: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var isWeekly by remember { mutableStateOf(initialCategory?.isWeeklyBudget == true) }
    var limitInput by remember {
        mutableStateOf(
            initialCategory?.budgetLimit?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }

    val defaultColor = MaterialTheme.colorScheme.primary
    var selectedIconName by remember { mutableStateOf(initialVisual?.iconName ?: "hash") }
    var selectedIconRes by remember { mutableIntStateOf(initialVisual?.iconRes ?: R.drawable.ic_lucide_hash) }
    var selectedColor by remember { mutableStateOf<Color>(initialVisual?.color ?: defaultColor) }

    var showCategorySelectModal by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isEdit) {
        if (!isEdit) {
            delay(200)
            focusRequester.requestFocus()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
            dismissOnBackPress = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                // Header: Title + Icon Picker + Color Swatch + Delete Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = if (isEdit) stringResource(R.string.edit_budget) else stringResource(R.string.new_budget),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Icon picker circular button
                        Surface(
                            shape = CircleShape,
                            color = selectedColor.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, selectedColor),
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { showIconPicker = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(id = selectedIconRes),
                                    contentDescription = stringResource(R.string.budget_choose_icon),
                                    tint = selectedColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Color picker circular swatch
                        Surface(
                            shape = CircleShape,
                            color = selectedColor,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { showColorPicker = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(id = LucideIcons.Palette),
                                    contentDescription = stringResource(R.string.budget_choose_color),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    if (isEdit) {
                        OutlinedIconButton(
                            onClick = { showDeleteConfirmDialog = true },
                            modifier = Modifier.size(38.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                painter = painterResource(id = LucideIcons.Trash),
                                contentDescription = stringResource(R.string.delete_budget),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Category Selector: opens CategorySingleSelectDialog
                Text(
                    text = stringResource(R.string.budget_category),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCategorySelectModal = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedCategory?.getFormattedName(categories) ?: stringResource(R.string.budget_select_category),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selectedCategory != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            painter = painterResource(id = LucideIcons.ChevronRight),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Limit Input Field (Autofocused, Numeric Keyboard)
                val fieldLabel = if (isWeekly) {
                    stringResource(R.string.budget_weekly_limit)
                } else {
                    stringResource(R.string.budget_monthly_limit)
                }

                Text(
                    text = fieldLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = limitInput,
                    onValueChange = { newVal ->
                        if (newVal.isEmpty() || newVal.matches(Regex("""^\d*([.,]\d*)?$"""))) {
                            limitInput = newVal.replace(',', '.')
                        }
                    },
                    prefix = {
                        Text(
                            text = currency.symbol,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    visualTransformation = ThousandsSeparatorVisualTransformation(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Period Toggle (Monthly vs Weekly)
                Text(
                    text = stringResource(R.string.budget_period),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                ) {
                    // Monthly Option
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp))
                            .background(
                                if (!isWeekly) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
                            )
                            .clickable { isWeekly = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!isWeekly) {
                                Icon(
                                    painter = painterResource(id = LucideIcons.Check),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = stringResource(R.string.budget_monthly),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (!isWeekly) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Divider line
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )

                    // Weekly Option
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp))
                            .background(
                                if (isWeekly) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
                            )
                            .clickable { isWeekly = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isWeekly) {
                                Icon(
                                    painter = painterResource(id = LucideIcons.Check),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = stringResource(R.string.budget_weekly),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isWeekly) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Bottom Buttons: Cancel & Save
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel))
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    val parsedLimit = limitInput.toDoubleOrNull()
                    val canSave = selectedCategory != null && parsedLimit != null && parsedLimit > 0.0

                    Button(
                        onClick = {
                            val cat = selectedCategory ?: return@Button
                            val limitVal = parsedLimit ?: return@Button

                            // In HomeBank, expense budgets are negative, income budgets are positive
                            val xmlAmount = if (cat.isIncome) abs(limitVal) else -abs(limitVal)

                            val updatedCat = if (isWeekly) {
                                cat.copy(b1 = xmlAmount, b0 = null)
                            } else {
                                cat.copy(b0 = xmlAmount, b1 = null)
                            }

                            val colorLong = selectedColor.toArgb().toLong() and 0xFFFFFFFFL
                            onSave(updatedCat, selectedIconName, colorLong)
                        },
                        enabled = canSave,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.save))
                    }
                }
            }
        }

        if (showCategorySelectModal) {
            CategorySingleSelectDialog(
                categories = categories,
                selectedCategoryKey = selectedCategory?.key,
                onCategorySelected = { cat ->
                    selectedCategory = cat
                    showCategorySelectModal = false
                },
                onDismiss = { showCategorySelectModal = false }
            )
        }

        if (showIconPicker) {
            IconPickerDialog(
                currentIconName = selectedIconName,
                tintColor = selectedColor,
                onIconSelected = { name, resId ->
                    selectedIconName = name
                    selectedIconRes = resId
                    showIconPicker = false
                },
                onDismiss = { showIconPicker = false }
            )
        }

        if (showColorPicker) {
            ColorPickerDialog(
                currentColor = selectedColor,
                onColorSelected = { col ->
                    selectedColor = col
                    showColorPicker = false
                },
                onDismiss = { showColorPicker = false }
            )
        }

        if (showDeleteConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                title = { Text(stringResource(R.string.delete_budget_confirm_title)) },
                text = { Text(stringResource(R.string.delete_budget_confirm_message)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteConfirmDialog = false
                            onDelete()
                        }
                    ) {
                        Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmDialog = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }
    }
}

private fun calculateCategorySpending(
    category: Category,
    categories: List<Category>,
    transactions: List<Transaction>,
    isWeekly: Boolean
): Double {
    val subCategoryKeys = categories
        .filter { it.parent == category.key }
        .map { it.key }
        .toSet()

    val allMatchingKeys = subCategoryKeys + category.key

    val today = LocalDate.now()
    val startOfPeriod = if (isWeekly) {
        val daysFromMonday = today.dayOfWeek.value - 1
        today.minusDays(daysFromMonday.toLong())
    } else {
        today.withDayOfMonth(1)
    }

    val startRataDie = RataDieConverter.toRataDie(startOfPeriod)
    val todayRataDie = RataDieConverter.toRataDie(today)

    return transactions
        .filter { it.category in allMatchingKeys }
        .filter { it.date in startRataDie..todayRataDie }
        .filter { it.st != Transaction.STATUS_VOID }
        .sumOf { abs(it.amount) }
}
