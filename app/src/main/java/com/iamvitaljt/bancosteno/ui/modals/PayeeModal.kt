package com.iamvitaljt.bancosteno.ui.modals

import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
                        Button(
                            onClick = { openForm(null) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.add))
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(payees) { pay ->
                                val catName = categories.find { it.key == pay.category }?.getFormattedName(categories) ?: ""
                                val pmName = paymodes[pay.paymode] ?: ""
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = pay.name, fontWeight = FontWeight.Bold)
                                            if (catName.isNotEmpty() || pmName.isNotEmpty()) {
                                                Text(text = "$catName ${if (pmName.isNotEmpty()) "• $pmName" else ""}", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        Row {
                                            IconButton(onClick = { openForm(pay) }) {
                                                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit))
                                            }
                                            IconButton(onClick = { onDeletePayee(pay.key) }) {
                                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error)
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
            if (!showForm) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    )
}
