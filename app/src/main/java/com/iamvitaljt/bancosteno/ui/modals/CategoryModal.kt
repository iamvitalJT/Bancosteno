package com.iamvitaljt.bancosteno.ui.modals

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.Category

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryModal(
    categories: List<Category>,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (Int) -> Unit,
    onMergeCategories: (sourceKey: Int, targetKey: Int, includeSubcategories: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var filterType by remember { mutableStateOf("all") } // "all", "expense", "income"
    var sortMode by remember { mutableStateOf(0) } // 0 = arrival/original, 1 = A-Z, 2 = Z-A
    val expandedParentKeys = remember { mutableStateListOf<Int>() }

    var showForm by remember { mutableStateOf(false) }
    var showMergeDialog by remember { mutableStateOf(false) }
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

    val rootCategories = remember(categories, filterType, sortMode) {
        val filtered = when (filterType) {
            "expense" -> categories.filter { !it.isIncome }
            "income" -> categories.filter { it.isIncome }
            else -> categories
        }
        val roots = filtered.filter { it.parent == 0 }
        when (sortMode) {
            1 -> roots.sortedBy { it.name.lowercase() }
            2 -> roots.sortedByDescending { it.name.lowercase() }
            else -> roots
        }
    }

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
            Box(modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp)) {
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
                                        name = catName.trim()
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
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.combine_confirm_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (includeSubcategories) {
                                    stringResource(
                                        R.string.combine_confirm_msg_with_sub,
                                        selectedCategory!!.getFormattedName(categories),
                                        targetMergeCategory!!.getFormattedName(categories)
                                    )
                                } else {
                                    stringResource(
                                        R.string.combine_confirm_msg_without_sub,
                                        selectedCategory!!.getFormattedName(categories),
                                        targetMergeCategory!!.getFormattedName(categories)
                                    )
                                },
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

                        // Action Buttons: Edit, Delete, Merge disabled until category selected
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(onClick = { openForm(null) }) {
                                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add))
                            }
                            IconButton(
                                enabled = selectedCategory != null,
                                onClick = { openForm(selectedCategory) }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit))
                            }
                            IconButton(
                                enabled = selectedCategory != null,
                                onClick = {
                                    selectedCategory?.let { onDeleteCategory(it.key) }
                                    selectedCategory = null
                                }
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.delete),
                                    tint = if (selectedCategory != null) MaterialTheme.colorScheme.error else Color.Gray
                                )
                            }
                            IconButton(
                                enabled = selectedCategory != null,
                                onClick = {
                                    targetMergeCategory = null
                                    includeSubcategories = true
                                    showMergeConfirmDialog = false
                                    showMergeDialog = true
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.CallMerge, contentDescription = stringResource(R.string.combine))
                            }
                            IconButton(
                                onClick = { sortMode = (sortMode + 1) % 3 }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.SortByAlpha,
                                        contentDescription = "Ordenar",
                                        tint = if (sortMode != 0) MaterialTheme.colorScheme.primary else Color.Gray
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
                                val children = remember(categories, parentCat, sortMode) {
                                    val sub = categories.filter { it.parent == parentCat.key }
                                    when (sortMode) {
                                        1 -> sub.sortedBy { it.name.lowercase() }
                                        2 -> sub.sortedByDescending { it.name.lowercase() }
                                        else -> sub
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
                                                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.ChevronRight,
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
        },
        confirmButton = {
            if (!showForm && !showMergeDialog) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    )
}
