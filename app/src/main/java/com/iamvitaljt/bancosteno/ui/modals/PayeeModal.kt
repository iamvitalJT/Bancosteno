package com.iamvitaljt.bancosteno.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.data.model.Payee
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons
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
            PayeeManagementContent(
                payees = payees,
                categories = categories,
                onSavePayee = onSavePayee,
                onSaveCategory = onSaveCategory,
                onDeletePayee = onDeletePayee,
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
fun PayeeManagementContent(
    payees: List<Payee>,
    categories: List<Category>,
    onSavePayee: (Payee) -> Unit,
    onSaveCategory: (Category) -> Category,
    onDeletePayee: (Int) -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
    closeFormTrigger: Int = 0,
    onFormOpenChanged: (Boolean) -> Unit = {}
) {
    var selectedPayee by remember { mutableStateOf<Payee?>(null) }
    var sortMode by remember { mutableStateOf(0) } // 0 = original, 1 = A-Z, 2 = Z-A
    var editingPayee by remember { mutableStateOf<Payee?>(null) }
    var showForm by remember { mutableStateOf(false) }

    LaunchedEffect(closeFormTrigger) {
        if (closeFormTrigger > 0) {
            showForm = false
        }
    }

    LaunchedEffect(showForm) {
        onFormOpenChanged(showForm)
    }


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

    Box(modifier = modifier) {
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
                                        Icon(painter = painterResource(id = LucideIcons.ChevronDown), contentDescription = null)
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
                        val buttonBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedIconButton(
                                onClick = { openForm(null) },
                                modifier = Modifier.size(40.dp),
                                border = buttonBorder
                            ) {
                                Icon(painter = painterResource(id = LucideIcons.Plus), contentDescription = stringResource(R.string.add), modifier = Modifier.size(20.dp))
                            }
                            OutlinedIconButton(
                                enabled = selectedPayee != null,
                                onClick = { openForm(selectedPayee) },
                                modifier = Modifier.size(40.dp),
                                border = buttonBorder
                            ) {
                                Icon(painter = painterResource(id = LucideIcons.Pencil), contentDescription = stringResource(R.string.edit), modifier = Modifier.size(20.dp))
                            }
                            OutlinedIconButton(
                                enabled = selectedPayee != null,
                                onClick = {
                                    selectedPayee?.let { onDeletePayee(it.key) }
                                    selectedPayee = null
                                },
                                modifier = Modifier.size(40.dp),
                                border = buttonBorder
                            ) {
                                Icon(
                                    painter = painterResource(id = LucideIcons.Trash),
                                    contentDescription = stringResource(R.string.delete),
                                    tint = if (selectedPayee != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                                    modifier = Modifier.size(20.dp)
                                )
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
}
