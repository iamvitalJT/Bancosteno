package com.iamvitaljt.bancosteno.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryModal(
    categories: List<Category>,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (Int) -> Unit,
    onMergeCategories: (sourceKey: Int, targetKey: Int, includeSubcategories: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(),
        title = {
            Text(
                text = stringResource(R.string.categories_title),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            CategoryManagementContent(
                categories = categories,
                onSaveCategory = onSaveCategory,
                onDeleteCategory = onDeleteCategory,
                onMergeCategories = onMergeCategories,
                modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp)
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagementContent(
    categories: List<Category>,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (Int) -> Unit,
    onMergeCategories: (sourceKey: Int, targetKey: Int, includeSubcategories: Boolean) -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
    closeFormTrigger: Int = 0,
    onFormOpenChanged: (Boolean) -> Unit = {}
) {
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var filterType by remember { mutableStateOf("all") } // "all", "expense", "income"
    var sortMode by remember { mutableStateOf(0) } // 0 = arrival/original, 1 = A-Z, 2 = Z-A
    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val expandedParentKeys = remember { mutableStateListOf<Int>() }

    var showForm by remember { mutableStateOf(false) }
    var showMergeDialog by remember { mutableStateOf(false) }

    LaunchedEffect(closeFormTrigger) {
        if (closeFormTrigger > 0) {
            showForm = false
            showMergeDialog = false
        }
    }

    LaunchedEffect(showForm, showMergeDialog) {
        onFormOpenChanged(showForm || showMergeDialog)
    }


    val focusManager = LocalFocusManager.current
    var showMergeConfirmDialog by remember { mutableStateOf(false) }
    var targetMergeCategory by remember { mutableStateOf<Category?>(null) }
    var includeSubcategories by remember { mutableStateOf(true) }

    var catName by remember { mutableStateOf("") }
    var selectedParentId by remember { mutableStateOf(0) }
    var isIncome by remember { mutableStateOf(false) }

    var editingCategory by remember { mutableStateOf<Category?>(null) }

    fun openForm(cat: Category?) {
        editingCategory = cat
        if (cat == null) {
            val curSel = selectedCategory
            catName = ""
            if (curSel != null) {
                selectedParentId = if (curSel.parent == 0) curSel.key else curSel.parent
                isIncome = curSel.isIncome
            } else {
                selectedParentId = 0
                isIncome = false
            }
        } else {
            catName = cat.name
            selectedParentId = cat.parent
            isIncome = cat.isIncome
        }
        showForm = true
    }

    val rootCategories = remember(categories, filterType, sortMode, searchQuery) {
        val filteredByType = when (filterType) {
            "expense" -> categories.filter { !it.isIncome }
            "income" -> categories.filter { it.isIncome }
            else -> categories
        }
        val query = searchQuery.trim().lowercase()
        val filtered = if (query.isEmpty()) {
            filteredByType
        } else {
            filteredByType.filter { cat ->
                if (cat.parent == 0) {
                    cat.name.lowercase().contains(query) ||
                        categories.any { it.parent == cat.key && it.name.lowercase().contains(query) }
                } else {
                    cat.name.lowercase().contains(query) ||
                        categories.any { it.key == cat.parent && it.name.lowercase().contains(query) }
                }
            }
        }
        val roots = filtered.filter { it.parent == 0 }
        when (sortMode) {
            1 -> roots.sortedBy { it.name.lowercase() }
            2 -> roots.sortedByDescending { it.name.lowercase() }
            else -> roots
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            categories.filter { it.parent != 0 && it.name.lowercase().contains(q) }.forEach { sub ->
                if (!expandedParentKeys.contains(sub.parent)) {
                    expandedParentKeys.add(sub.parent)
                }
            }
        }
    }

    Box(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
        ) {
            focusManager.clearFocus()
        }
    ) {
                if (showForm) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = catName,
                            onValueChange = { catName = it },
                            label = { Text(stringResource(R.string.category)) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Parent Category Dropdown
                        var expandedParent by remember { mutableStateOf(false) }
                        val parentLabel = categories.find { it.key == selectedParentId }?.name ?: stringResource(R.string.paymode_none)
                        ExposedDropdownMenuBox(
                            expanded = expandedParent,
                            onExpandedChange = { expandedParent = !expandedParent }
                        ) {
                            OutlinedTextField(
                                value = parentLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Categoría Padre") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedParent) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = expandedParent,
                                onDismissRequest = { expandedParent = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.paymode_none)) },
                                    onClick = { selectedParentId = 0; expandedParent = false }
                                )
                                categories.filter { it.key != (editingCategory?.key ?: 0) && it.parent == 0 }.forEach { parentCat ->
                                    DropdownMenuItem(
                                        text = { Text(parentCat.name) },
                                        onClick = { selectedParentId = parentCat.key; expandedParent = false }
                                    )
                                }
                            }
                        }

                        // Type Choice Segmented Buttons: Gasto or Ingreso
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = !isIncome,
                                onClick = { isIncome = false },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                            ) {
                                Text(stringResource(R.string.type_expense))
                            }
                            SegmentedButton(
                                selected = isIncome,
                                onClick = { isIncome = true },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                            ) {
                                Text(stringResource(R.string.type_income))
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        ) {
                            TextButton(onClick = { showForm = false }) {
                                Text(stringResource(R.string.cancel))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                enabled = catName.isNotBlank(),
                                onClick = {
                                    val flags = if (isIncome) Category.FLAG_INCOME else 0
                                    val cat = Category(
                                        key = editingCategory?.key ?: 0,
                                        parent = selectedParentId,
                                        flags = flags,
                                        name = catName.trim(),
                                        b0 = editingCategory?.b0,
                                        b1 = editingCategory?.b1
                                    )
                                    onSaveCategory(cat)
                                    showForm = false
                                    editingCategory = null
                                }
                            ) {
                                Text(stringResource(R.string.save))
                            }
                        }
                    }
                } else if (showMergeDialog && selectedCategory != null) {
                    if (showMergeConfirmDialog && targetMergeCategory != null) {
                        val srcName = selectedCategory!!.getFormattedName(categories)
                        val dstName = targetMergeCategory!!.getFormattedName(categories)
                        val hasSubcategories = remember(categories, selectedCategory) {
                            categories.any { it.parent == selectedCategory!!.key }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.combine_confirm_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            // 1. Red box for Categoria A (Categoría a eliminar)
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = srcName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }

                            // 2. Arrow pointing down
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = LucideIcons.ChevronDown),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            // 3. Cyan box for Categoria B (Categoría de destino)
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = dstName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }

                            // 4. Explanatory text below the boxes
                            val confirmText = when {
                                hasSubcategories && includeSubcategories -> stringResource(R.string.combine_confirm_msg_with_sub, srcName, dstName)
                                hasSubcategories && !includeSubcategories -> stringResource(R.string.combine_confirm_msg_without_sub, srcName, dstName)
                                else -> stringResource(R.string.combine_confirm_msg, srcName, dstName)
                            }
                            Text(
                                text = confirmText,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Row(
                                horizontalArrangement = Arrangement.End,
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                            ) {
                                TextButton(onClick = { showMergeConfirmDialog = false }) {
                                    Text(stringResource(R.string.cancel))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        onMergeCategories(selectedCategory!!.key, targetMergeCategory!!.key, includeSubcategories)
                                        showMergeConfirmDialog = false
                                        showMergeDialog = false
                                        selectedCategory = null
                                    }
                                ) {
                                    Text(stringResource(R.string.confirm))
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.combine_category_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            // Notice showing currently selected category to replace
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.combine_category_notice, selectedCategory!!.getFormattedName(categories)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }

                            Text(
                                text = stringResource(R.string.combine_category_desc, selectedCategory!!.getFormattedName(categories)),
                                style = MaterialTheme.typography.bodySmall
                            )

                            var expandedTarget by remember { mutableStateOf(false) }
                            val validTargets = remember(categories, selectedCategory) {
                                categories.filter { it.key != selectedCategory!!.key }
                                    .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.getFormattedName(categories) })
                            }

                            ExposedDropdownMenuBox(
                                expanded = expandedTarget,
                                onExpandedChange = { expandedTarget = !expandedTarget }
                            ) {
                                OutlinedTextField(
                                    value = targetMergeCategory?.getFormattedName(categories) ?: "",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(stringResource(R.string.category)) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedTarget) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = expandedTarget,
                                    onDismissRequest = { expandedTarget = false }
                                ) {
                                    validTargets.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(cat.getFormattedName(categories)) },
                                            onClick = {
                                                targetMergeCategory = cat
                                                expandedTarget = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Include subcategories checkbox
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clickable { includeSubcategories = !includeSubcategories }
                            ) {
                                Checkbox(
                                    checked = includeSubcategories,
                                    onCheckedChange = { includeSubcategories = it }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.combine_include_subcategories),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.End,
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                            ) {
                                TextButton(onClick = { showMergeDialog = false }) {
                                    Text(stringResource(R.string.cancel))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    enabled = targetMergeCategory != null,
                                    onClick = {
                                        showMergeConfirmDialog = true
                                    }
                                ) {
                                    Text(stringResource(R.string.combine))
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Filters
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = filterType == "all",
                                onClick = { filterType = "all" },
                                label = { Text(stringResource(R.string.filter_all)) }
                            )
                            FilterChip(
                                selected = filterType == "expense",
                                onClick = { filterType = "expense" },
                                label = { Text(stringResource(R.string.type_expense)) }
                            )
                            FilterChip(
                                selected = filterType == "income",
                                onClick = { filterType = "income" },
                                label = { Text(stringResource(R.string.type_income)) }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Action Buttons Row & Expandable Search Bar
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isSearchOpen) {
                                // Search field takes over the action row
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text(stringResource(R.string.search), style = MaterialTheme.typography.bodyMedium) },
                                    singleLine = true,
                                    leadingIcon = {
                                        IconButton(onClick = {
                                            searchQuery = ""
                                            isSearchOpen = false
                                        }) {
                                            Icon(
                                                painter = painterResource(id = LucideIcons.Search),
                                                contentDescription = stringResource(R.string.search),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(
                                                    painter = painterResource(id = LucideIcons.X),
                                                    contentDescription = stringResource(R.string.clear_filters),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = MaterialTheme.shapes.small
                                )
                            } else {
                                // Main Action Icons: Add, Edit, Delete, Combine, Sort, and Search (at the end)
                                val buttonBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                OutlinedIconButton(
                                    onClick = { openForm(null) },
                                    modifier = Modifier.size(40.dp),
                                    border = buttonBorder
                                ) {
                                    Icon(painter = painterResource(id = LucideIcons.Plus), contentDescription = stringResource(R.string.add), modifier = Modifier.size(20.dp))
                                }
                                OutlinedIconButton(
                                    enabled = selectedCategory != null,
                                    onClick = { openForm(selectedCategory) },
                                    modifier = Modifier.size(40.dp),
                                    border = buttonBorder
                                ) {
                                    Icon(painter = painterResource(id = LucideIcons.Pencil), contentDescription = stringResource(R.string.edit), modifier = Modifier.size(20.dp))
                                }
                                OutlinedIconButton(
                                    enabled = selectedCategory != null,
                                    onClick = {
                                        selectedCategory?.let { onDeleteCategory(it.key) }
                                        selectedCategory = null
                                    },
                                    modifier = Modifier.size(40.dp),
                                    border = buttonBorder
                                ) {
                                    Icon(
                                        painter = painterResource(id = LucideIcons.Trash),
                                        contentDescription = stringResource(R.string.delete),
                                        tint = if (selectedCategory != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                OutlinedIconButton(
                                    enabled = selectedCategory != null,
                                    onClick = {
                                        targetMergeCategory = null
                                        includeSubcategories = true
                                        showMergeConfirmDialog = false
                                        showMergeDialog = true
                                    },
                                    modifier = Modifier.size(40.dp),
                                    border = buttonBorder
                                ) {
                                    Icon(painter = painterResource(id = LucideIcons.Combine), contentDescription = stringResource(R.string.combine), modifier = Modifier.size(20.dp))
                                }
                                OutlinedIconButton(
                                    onClick = { sortMode = (sortMode + 1) % 3 },
                                    modifier = Modifier.size(40.dp),
                                    border = buttonBorder
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            painter = painterResource(id = if (sortMode == 2) LucideIcons.ArrowUpAZ else LucideIcons.ArrowDownAZ),
                                            contentDescription = "Ordenar",
                                            tint = if (sortMode != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        if (sortMode != 0) {
                                            Text(
                                                text = if (sortMode == 1) "A-Z" else "Z-A",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                // Search Button as last icon, matching size
                                val isSearchActive = searchQuery.isNotBlank()
                                OutlinedIconButton(
                                    onClick = { isSearchOpen = true },
                                    modifier = Modifier.size(40.dp),
                                    border = buttonBorder
                                ) {
                                    Icon(
                                        painter = painterResource(id = LucideIcons.Search),
                                        contentDescription = stringResource(R.string.search),
                                        tint = if (isSearchActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (selectedCategory == null) {
                            Text(
                                text = stringResource(R.string.select_category_prompt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Expandable Tree View for Categories
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(rootCategories) { parentCat ->
                                val children = remember(categories, parentCat, sortMode, searchQuery) {
                                    val sub = categories.filter { it.parent == parentCat.key }
                                    val query = searchQuery.trim().lowercase()
                                    val filteredSub = if (query.isEmpty() || parentCat.name.lowercase().contains(query)) {
                                        sub
                                    } else {
                                        sub.filter { it.name.lowercase().contains(query) }
                                    }
                                    when (sortMode) {
                                        1 -> filteredSub.sortedBy { it.name.lowercase() }
                                        2 -> filteredSub.sortedByDescending { it.name.lowercase() }
                                        else -> filteredSub
                                    }
                                }
                                val isExpanded = expandedParentKeys.contains(parentCat.key)
                                val isParentSelected = selectedCategory?.key == parentCat.key

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedCategory = if (isParentSelected) null else parentCat
                                            },
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isParentSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (children.isNotEmpty()) {
                                                    IconButton(
                                                        onClick = {
                                                            if (isExpanded) expandedParentKeys.remove(parentCat.key) else expandedParentKeys.add(parentCat.key)
                                                        },
                                                        modifier = Modifier.size(24.dp)
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(id = if (isExpanded) LucideIcons.ChevronDown else LucideIcons.ChevronRight),
                                                            contentDescription = "Toggle"
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                }
                                                Text(
                                                    text = parentCat.name,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            Text(
                                                text = if (parentCat.isIncome) stringResource(R.string.type_income) else stringResource(R.string.type_expense),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }

                                    // Render indented children if expanded
                                    if (isExpanded && children.isNotEmpty()) {
                                        Column(
                                            modifier = Modifier.padding(start = 24.dp, top = 4.dp, bottom = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            children.forEach { childCat ->
                                                val isChildSelected = selectedCategory?.key == childCat.key
                                                Card(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            selectedCategory = if (isChildSelected) null else childCat
                                                        },
                                                    colors = CardDefaults.cardColors(
                                                        containerColor = if (isChildSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                                    )
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "↳ ${childCat.name}",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = if (isChildSelected) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                        Text(
                                                            text = if (childCat.isIncome) stringResource(R.string.type_income) else stringResource(R.string.type_expense),
                                                            style = MaterialTheme.typography.bodySmall
                                                        )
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
            }
}
