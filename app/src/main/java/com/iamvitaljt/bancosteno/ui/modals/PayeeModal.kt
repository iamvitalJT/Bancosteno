package com.iamvitaljt.bancosteno.ui.modals

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.data.model.Payee
import com.iamvitaljt.bancosteno.data.model.Transaction

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayeeModal(
    payees: List<Payee>,
    categories: List<Category>,
    onSavePayee: (Payee) -> Unit,
    onSaveCategory: (Category) -> Category,
    onDeletePayee: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedPayee by remember { mutableStateOf<Payee?>(null) }
    var sortMode by remember { mutableStateOf(0) } // 0 = original, 1 = A-Z, 2 = Z-A
    var editingPayee by remember { mutableStateOf<Payee?>(null) }
    var showForm by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var categoryText by remember { mutableStateOf("") }
    var paymode by remember { mutableStateOf(0) }

    fun openForm(pay: Payee?) {
        editingPayee = pay
        name = pay?.name ?: ""
        categoryText = categories.find { it.key == (pay?.category ?: 0) }?.getFormattedName(categories) ?: ""
        paymode = pay?.paymode ?: 0
        showForm = true
    }

    val sortedPayees = remember(payees, sortMode) {
        when (sortMode) {
            1 -> payees.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            2 -> payees.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.name })
            else -> payees
        }
    }

    val paymodes = mapOf(
        Transaction.PAYMODE_NONE to stringResource(R.string.paymode_none),
        Transaction.PAYMODE_CASH to stringResource(R.string.paymode_cash),
        Transaction.PAYMODE_TRANSFER to stringResource(R.string.paymode_transfer),
        Transaction.PAYMODE_ELECTRONIC_PAYMENT to stringResource(R.string.paymode_electronic_payment),
        Transaction.PAYMODE_CHECK to stringResource(R.string.paymode_check),
        Transaction.PAYMODE_STANDING_ORDER to stringResource(R.string.paymode_standing_order),
        Transaction.PAYMODE_CREDIT_CARD to stringResource(R.string.paymode_credit_card),
        Transaction.PAYMODE_DEBIT_CARD to stringResource(R.string.paymode_debit_card),
        Transaction.PAYMODE_DEPOSIT to stringResource(R.string.paymode_deposit)
    )

    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(),
        title = {
            Text(
                text = stringResource(R.string.payees_title),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Box(modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp)) {
                if (showForm) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(stringResource(R.string.payee)) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Editable Category Field with Dropdown (Combobox) + New Category Creation
                        var expandedCatMenu by remember { mutableStateOf(false) }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = categoryText,
                                onValueChange = {
                                    categoryText = it
                                    expandedCatMenu = true
                                },
                                label = { Text(stringResource(R.string.default_category)) },
                                trailingIcon = {
                                    IconButton(onClick = { expandedCatMenu = !expandedCatMenu }) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            val filteredCats = categories.filter {
                                categoryText.isBlank() || it.getFormattedName(categories).contains(categoryText, ignoreCase = true)
                            }
                            if (expandedCatMenu && filteredCats.isNotEmpty()) {
                                DropdownMenu(
                                    expanded = expandedCatMenu,
                                    onDismissRequest = { expandedCatMenu = false },
                                    properties = PopupProperties(focusable = false),
                                    modifier = Modifier.fillMaxWidth(0.85f)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.paymode_none)) },
                                        onClick = {
                                            categoryText = ""
                                            expandedCatMenu = false
                                        }
                                    )
                                    filteredCats.forEach { cat ->
                                        val formattedName = cat.getFormattedName(categories)
                                        DropdownMenuItem(
                                            text = { Text(formattedName) },
                                            onClick = {
                                                categoryText = formattedName
                                                expandedCatMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Default Payment Mode Dropdown
                        var expandedPaymode by remember { mutableStateOf(false) }
                        val paymodeText = paymodes[paymode] ?: stringResource(R.string.paymode_none)

                        ExposedDropdownMenuBox(
                            expanded = expandedPaymode,
                            onExpandedChange = { expandedPaymode = !expandedPaymode }
                        ) {
                            OutlinedTextField(
                                value = paymodeText,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.default_payment_mode)) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedPaymode) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = expandedPaymode,
                                onDismissRequest = { expandedPaymode = false }
                            ) {
                                paymodes.forEach { (modeKey, modeLabel) ->
                                    DropdownMenuItem(
                                        text = { Text(modeLabel) },
                                        onClick = { paymode = modeKey; expandedPaymode = false }
                                    )
                                }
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
                                enabled = name.isNotBlank(),
                                onClick = {
                                    var catId = 0
                                    if (categoryText.isNotBlank()) {
                                        val formattedInput = categoryText.trim()
                                        val existingCat = categories.find { it.getFormattedName(categories).equals(formattedInput, ignoreCase = true) || it.name.equals(formattedInput, ignoreCase = true) }
                                        catId = if (existingCat != null) {
                                            existingCat.key
                                        } else {
                                            val created = onSaveCategory(Category(key = 0, name = formattedInput))
                                            created.key
                                        }
                                    }

                                    val pay = Payee(
                                        key = editingPayee?.key ?: 0,
                                        name = name.trim(),
                                        category = catId,
                                        paymode = paymode
                                    )
                                    onSavePayee(pay)
                                    showForm = false
                                }
                            ) {
                                Text(stringResource(R.string.save))
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Action Toolbar Icons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(onClick = { openForm(null) }) {
                                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add))
                            }
                            IconButton(
                                enabled = selectedPayee != null,
                                onClick = { openForm(selectedPayee) }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit))
                            }
                            IconButton(
                                enabled = selectedPayee != null,
                                onClick = {
                                    selectedPayee?.let { onDeletePayee(it.key) }
                                    selectedPayee = null
                                }
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.delete),
                                    tint = if (selectedPayee != null) MaterialTheme.colorScheme.error else Color.Gray
                                )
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

                        if (selectedPayee == null) {
                            Text(
                                text = stringResource(R.string.select_payee_prompt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(sortedPayees) { pay ->
                                val isSelected = selectedPayee?.key == pay.key
                                val catName = categories.find { it.key == pay.category }?.getFormattedName(categories) ?: ""
                                val pmName = paymodes[pay.paymode] ?: ""
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedPayee = if (isSelected) null else pay
                                        },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                        Text(
                                            text = pay.name,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (catName.isNotEmpty() || pmName.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "$catName ${if (pmName.isNotEmpty()) "• $pmName" else ""}".trim(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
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
            if (!showForm) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    )
}
