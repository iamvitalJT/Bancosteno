package com.iamvitaljt.bancosteno.ui.dashboard.tabs.components.filter_sections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.domain.model.TransactionFilterState
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons

@Composable
fun CategoryFilterSection(
    state: TransactionFilterState,
    categories: List<Category>,
    onStateChange: (TransactionFilterState) -> Unit
) {
    val allCategoryIds = setOf(0) + categories.map { it.key }
    val expandedParents = remember { mutableStateMapOf<Int, Boolean>() }
    var filterSearchQuery by remember { mutableStateOf("") }

    val parentCategories = remember(categories, filterSearchQuery) {
        val q = filterSearchQuery.trim().lowercase()
        val roots = categories.filter { it.parent == 0 }
        val filtered = if (q.isEmpty()) {
            roots
        } else {
            roots.filter { root ->
                root.name.lowercase().contains(q) ||
                    categories.any { it.parent == root.key && it.name.lowercase().contains(q) }
            }
        }
        filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    LaunchedEffect(filterSearchQuery) {
        if (filterSearchQuery.isNotBlank()) {
            val q = filterSearchQuery.trim().lowercase()
            categories.filter { it.parent != 0 && it.name.lowercase().contains(q) }.forEach { sub ->
                expandedParents[sub.parent] = true
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Search bar at top with 'X' clear button
        OutlinedTextField(
            value = filterSearchQuery,
            onValueChange = { filterSearchQuery = it },
            placeholder = { Text(stringResource(R.string.search)) },
            singleLine = true,
            leadingIcon = {
                Icon(painter = painterResource(id = LucideIcons.Search), contentDescription = null, modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
                if (filterSearchQuery.isNotEmpty()) {
                    IconButton(onClick = { filterSearchQuery = "" }) {
                        Icon(
                            painter = painterResource(id = LucideIcons.X),
                            contentDescription = "Borrar",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
        )

        // Control Buttons: Todos, Ninguno, Invertir
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                enabled = state.categoryEnabled,
                onClick = { onStateChange(state.copy(selectedCategoryIds = allCategoryIds)) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.filter_btn_all), style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                enabled = state.categoryEnabled,
                onClick = { onStateChange(state.copy(selectedCategoryIds = emptySet())) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.filter_btn_none), style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                enabled = state.categoryEnabled,
                onClick = {
                    val inverted = allCategoryIds - state.selectedCategoryIds
                    onStateChange(state.copy(selectedCategoryIds = inverted))
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.filter_btn_invert), style = MaterialTheme.typography.labelSmall)
            }
        }

        Box(modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp)) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                // Item 0: (Sin categoría)
                item {
                    val isChecked = state.selectedCategoryIds.contains(0)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable(enabled = state.categoryEnabled) {
                            val newSet = if (isChecked) state.selectedCategoryIds - 0 else state.selectedCategoryIds + 0
                            onStateChange(state.copy(selectedCategoryIds = newSet))
                        }
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                val newSet = if (checked) state.selectedCategoryIds + 0 else state.selectedCategoryIds - 0
                                onStateChange(state.copy(selectedCategoryIds = newSet))
                            },
                            enabled = state.categoryEnabled
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.uncategorized), style = MaterialTheme.typography.bodyMedium)
                    }
                }

                // Parent categories with tree toggle (>)
                items(parentCategories) { parentCat ->
                    val subCats = remember(categories, parentCat, filterSearchQuery) {
                        val sub = categories.filter { it.parent == parentCat.key }
                        val q = filterSearchQuery.trim().lowercase()
                        val filtered = if (q.isEmpty() || parentCat.name.lowercase().contains(q)) {
                            sub
                        } else {
                            sub.filter { it.name.lowercase().contains(q) }
                        }
                        filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
                    }
                    val isParentExpanded = expandedParents[parentCat.key] == true
                    val isParentChecked = state.selectedCategoryIds.contains(parentCat.key)

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable(enabled = state.categoryEnabled) {
                                val newSet = if (isParentChecked) state.selectedCategoryIds - parentCat.key else state.selectedCategoryIds + parentCat.key
                                onStateChange(state.copy(selectedCategoryIds = newSet))
                            }
                        ) {
                            if (subCats.isNotEmpty()) {
                                IconButton(
                                    onClick = { expandedParents[parentCat.key] = !isParentExpanded },
                                    enabled = state.categoryEnabled,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = if (isParentExpanded) LucideIcons.ChevronDown else LucideIcons.ChevronRight),
                                        contentDescription = null
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(24.dp))
                            }

                            Checkbox(
                                checked = isParentChecked,
                                onCheckedChange = { checked ->
                                    val newSet = if (checked) state.selectedCategoryIds + parentCat.key else state.selectedCategoryIds - parentCat.key
                                    onStateChange(state.copy(selectedCategoryIds = newSet))
                                },
                                enabled = state.categoryEnabled
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(parentCat.name, style = MaterialTheme.typography.bodyMedium)
                        }

                        // Render subcategories if parent expanded
                        if (isParentExpanded && subCats.isNotEmpty()) {
                            Column(modifier = Modifier.padding(start = 36.dp)) {
                                subCats.forEach { subCat ->
                                    val isSubChecked = state.selectedCategoryIds.contains(subCat.key)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().clickable(enabled = state.categoryEnabled) {
                                            val newSet = if (isSubChecked) state.selectedCategoryIds - subCat.key else state.selectedCategoryIds + subCat.key
                                            onStateChange(state.copy(selectedCategoryIds = newSet))
                                        }
                                    ) {
                                        Checkbox(
                                            checked = isSubChecked,
                                            onCheckedChange = { checked ->
                                                val newSet = if (checked) state.selectedCategoryIds + subCat.key else state.selectedCategoryIds - subCat.key
                                                onStateChange(state.copy(selectedCategoryIds = newSet))
                                            },
                                            enabled = state.categoryEnabled
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(subCat.name, style = MaterialTheme.typography.bodySmall)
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
