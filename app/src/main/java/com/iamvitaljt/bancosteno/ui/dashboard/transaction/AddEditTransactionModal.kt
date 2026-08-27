package com.iamvitaljt.bancosteno.ui.dashboard.transaction

import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.*
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import com.iamvitaljt.bancosteno.ui.components.AppDatePickerDialog
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionModal(
    editingTransaction: Transaction?,
    accounts: List<Account>,
    categories: List<Category>,
    payees: List<Payee>,
    scheduledItems: List<Scheduled>,
    allowEditReconciled: Boolean = false,
    onSaveTransaction: (Transaction) -> Unit,
    onSavePayee: (Payee) -> Payee,
    onSaveCategory: (Category) -> Category,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(if (editingTransaction?.isTransfer == true) 2 else (if (editingTransaction != null && editingTransaction.amount > 0) 1 else 0)) } // 0=Expense, 1=Income, 2=Transfer

    var selectedDate by remember {
        mutableStateOf(
            if (editingTransaction != null && editingTransaction.date != 0L) {
                RataDieConverter.fromRataDie(editingTransaction.date)
            } else {
                LocalDate.now()
            }
        )
    }

    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialDate = selectedDate,
            onDateSelected = { selectedDate = it },
            onDismiss = { showDatePicker = false }
        )
    }

    var amountText by remember {
        mutableStateOf(if (editingTransaction != null) abs(editingTransaction.amount).toString() else "")
    }

    var selectedAccountId by remember {
        mutableStateOf(editingTransaction?.account ?: 0)
    }

    var selectedDstAccountId by remember {
        mutableStateOf(editingTransaction?.dst_account ?: (accounts.find { it.key != selectedAccountId }?.key ?: 0))
    }

    var payeeText by remember {
        mutableStateOf(payees.find { it.key == editingTransaction?.payee }?.name ?: "")
    }

    var categoryText by remember {
        mutableStateOf(categories.find { it.key == editingTransaction?.category }?.getFormattedName(categories) ?: "")
    }

    var selectedPaymode by remember {
        mutableStateOf(editingTransaction?.paymode ?: Transaction.PAYMODE_NONE)
    }

    var status by remember {
        mutableStateOf(editingTransaction?.st ?: Transaction.STATUS_NONE)
    }

    var reminderFlag by remember {
        mutableStateOf(editingTransaction?.hasReminder ?: false)
    }

    var notes by remember {
        mutableStateOf(editingTransaction?.memo ?: "")
    }

    var tags by remember {
        mutableStateOf(editingTransaction?.tags ?: "")
    }

    // Auto-fill Category and Paymode when Payee changes
    fun checkAutoFillPayeeDefaults(newPayeeName: String) {
        if (newPayeeName.isNotBlank()) {
            val matchedPayee = payees.find { it.name.equals(newPayeeName.trim(), ignoreCase = true) }
            if (matchedPayee != null) {
                if (matchedPayee.category != 0) {
                    val defaultCatName = categories.find { it.key == matchedPayee.category }?.getFormattedName(categories)
                    if (!defaultCatName.isNullOrBlank()) {
                        categoryText = defaultCatName
                    }
                }
                if (matchedPayee.paymode != 0) {
                    selectedPaymode = matchedPayee.paymode
                }
            }
        }
    }

    // Template Selector Dialog State
    var showTemplateSelectorDialog by remember { mutableStateOf(false) }

    fun populateFromScheduled(sch: Scheduled) {
        amountText = abs(sch.amount).toString()
        selectedAccountId = sch.account
        if (sch.dst_account != 0) selectedDstAccountId = sch.dst_account
        payeeText = payees.find { it.key == sch.payee }?.name ?: ""
        categoryText = categories.find { it.key == sch.category }?.getFormattedName(categories) ?: ""
        selectedPaymode = sch.paymode
        notes = sch.memo
        tags = sch.tags
        selectedTab = if (sch.dst_account != 0 || sch.paymode == Transaction.PAYMODE_INTERNAL_TRANSFER) 2 else (if (sch.amount > 0) 1 else 0)
    }

    val isReconciledLocked = !allowEditReconciled && editingTransaction?.st == Transaction.STATUS_RECONCILED && editingTransaction.key != 0
    val isFormValid = amountText.isNotBlank() && selectedAccountId != 0 && !isReconciledLocked

    fun save(keepOpen: Boolean) {
        if (!isFormValid || isReconciledLocked) return

        val rataDieDate = RataDieConverter.toRataDie(selectedDate)
        val rawAmount = amountText.toDoubleOrNull() ?: 0.0
        val finalAmount = if (selectedTab == 0) -abs(rawAmount) else abs(rawAmount)

        // Find or create Category
        var catId = 0
        if (categoryText.isNotBlank()) {
            val formattedInput = categoryText.trim()
            val existingCat = categories.find { it.getFormattedName(categories).equals(formattedInput, ignoreCase = true) || it.name.equals(formattedInput, ignoreCase = true) }
            catId = if (existingCat != null) {
                existingCat.key
            } else {
                val newCat = if (formattedInput.contains(":")) {
                    val parts = formattedInput.split(":", limit = 2)
                    val parentName = parts[0].trim()
                    val childName = parts[1].trim()
                    val parentCat = categories.find { it.name.equals(parentName, ignoreCase = true) }
                        ?: onSaveCategory(Category(key = 0, name = parentName, flags = if (selectedTab == 1) Category.FLAG_INCOME else 0))
                    onSaveCategory(Category(key = 0, parent = parentCat.key, name = childName, flags = if (selectedTab == 1) Category.FLAG_INCOME else 0))
                } else {
                    onSaveCategory(Category(key = 0, name = formattedInput, flags = if (selectedTab == 1) Category.FLAG_INCOME else 0))
                }
                newCat.key
            }
        }

        // Find or create Payee
        var payeeId = 0
        if (payeeText.isNotBlank()) {
            val existingPayee = payees.find { it.name.equals(payeeText.trim(), ignoreCase = true) }
            payeeId = if (existingPayee != null) {
                existingPayee.key
            } else {
                val created = onSavePayee(Payee(key = 0, name = payeeText.trim(), category = catId, paymode = selectedPaymode))
                created.key
            }
        }

        val flags = if (reminderFlag) Transaction.FLAG_REMINDER else 0

        val transaction = Transaction(
            key = editingTransaction?.key ?: 0,
            date = rataDieDate,
            amount = finalAmount,
            account = selectedAccountId,
            dst_account = if (selectedTab == 2) selectedDstAccountId else 0,
            payee = payeeId,
            category = catId,
            paymode = if (selectedTab == 2) Transaction.PAYMODE_INTERNAL_TRANSFER else selectedPaymode,
            flags = flags,
            st = status,
            kxfer = editingTransaction?.kxfer ?: 0,
            tags = tags.trim(),
            info = "",
            memo = notes.trim()
        )

        onSaveTransaction(transaction)
        if (!keepOpen) {
            onDismiss()
        } else {
            notes = ""
            tags = ""
        }
    }

    // Template Selector Dialog
    if (showTemplateSelectorDialog) {
        var templateSearchQuery by remember { mutableStateOf("") }
        var showTemplates by remember { mutableStateOf(true) }
        var showScheduled by remember { mutableStateOf(true) }
        var showAllAccounts by remember { mutableStateOf(true) }
        var selectedSchChoice by remember { mutableStateOf<Scheduled?>(null) }

        val filteredSchList = remember(scheduledItems, templateSearchQuery, showTemplates, showScheduled, showAllAccounts, selectedAccountId) {
            scheduledItems.filter { sch ->
                val matchSearch = templateSearchQuery.isBlank() || sch.name.contains(templateSearchQuery, ignoreCase = true) || sch.memo.contains(templateSearchQuery, ignoreCase = true)
                val matchType = when {
                    showTemplates && showScheduled -> true
                    showTemplates -> sch.isTemplate
                    showScheduled -> !sch.isTemplate
                    else -> false
                }
                val matchAccount = showAllAccounts || sch.account == selectedAccountId
                matchSearch && matchType && matchAccount
            }
        }

        AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
            onDismissRequest = { showTemplateSelectorDialog = false },
            title = { Text("Seleccionar Plantilla / Programada", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = templateSearchQuery,
                        onValueChange = { templateSearchQuery = it },
                        label = { Text("Buscar...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Independent Checkboxes Column (Vertical)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showTemplates = !showTemplates }
                        ) {
                            Checkbox(
                                checked = showTemplates,
                                onCheckedChange = { showTemplates = it }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Plantillas", style = MaterialTheme.typography.bodyMedium)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showScheduled = !showScheduled }
                        ) {
                            Checkbox(
                                checked = showScheduled,
                                onCheckedChange = { showScheduled = it }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Programadas", style = MaterialTheme.typography.bodyMedium)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAllAccounts = !showAllAccounts }
                        ) {
                            Checkbox(
                                checked = showAllAccounts,
                                onCheckedChange = { showAllAccounts = it }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Todas las Cuentas", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredSchList) { item ->
                            val isSelected = selectedSchChoice?.key == item.key
                            val accName = accounts.find { it.key == item.account }?.name ?: ""
                            val catName = categories.find { it.key == item.category }?.name ?: ""

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedSchChoice = if (isSelected) null else item },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(text = item.name.ifEmpty { "Plantilla #${item.key}" }, fontWeight = FontWeight.Bold)
                                        Text(text = "$accName ${if (catName.isNotEmpty()) "• $catName" else ""}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(text = String.format("%.2f", abs(item.amount)), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedSchChoice != null,
                    onClick = {
                        selectedSchChoice?.let { populateFromScheduled(it) }
                        showTemplateSelectorDialog = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTemplateSelectorDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingTransaction != null && editingTransaction.key != 0) stringResource(R.string.edit_transaction) else stringResource(R.string.add_transaction),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                // Template Loader Button: Visible ONLY when adding a new transaction (editingTransaction == null)
                if (editingTransaction == null || editingTransaction.key == 0) {
                    IconButton(onClick = { showTemplateSelectorDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = stringResource(R.string.load_template),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isReconciledLocked) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Transacción Conciliada - No se permite su edición",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Tab selector: Expense, Income, Transfer
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(stringResource(R.string.type_expense)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(stringResource(R.string.type_income)) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text(stringResource(R.string.type_transfer)) }
                    )
                }

                // Date Picker Button & Amount Input Field
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f).height(56.dp)
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE))
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text(stringResource(R.string.amount)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Source Account Selection (Mandatory)
                var expandedAcc by remember { mutableStateOf(false) }
                val accText = accounts.find { it.key == selectedAccountId }?.name ?: "Seleccione una Cuenta"
                ExposedDropdownMenuBox(
                    expanded = expandedAcc,
                    onExpandedChange = { expandedAcc = !expandedAcc }
                ) {
                    OutlinedTextField(
                        value = accText,
                        onValueChange = {},
                        readOnly = true,
                        isError = selectedAccountId == 0,
                        label = { Text(if (selectedTab == 2) stringResource(R.string.source_account) else stringResource(R.string.account)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedAcc) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = expandedAcc,
                        onDismissRequest = { expandedAcc = false }
                    ) {
                        accounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text(acc.name) },
                                onClick = { selectedAccountId = acc.key; expandedAcc = false }
                            )
                        }
                    }
                }
                if (selectedAccountId == 0) {
                    Text(
                        text = "* Debe seleccionar una cuenta obligatoria",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                // Destination Account Selection if Transfer
                if (selectedTab == 2) {
                    var expandedDstAcc by remember { mutableStateOf(false) }
                    val dstAccText = accounts.find { it.key == selectedDstAccountId }?.name ?: ""
                    ExposedDropdownMenuBox(
                        expanded = expandedDstAcc,
                        onExpandedChange = { expandedDstAcc = !expandedDstAcc }
                    ) {
                        OutlinedTextField(
                            value = dstAccText,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.destination_account)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDstAcc) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = expandedDstAcc,
                            onDismissRequest = { expandedDstAcc = false }
                        ) {
                            accounts.filter { it.key != selectedAccountId }.forEach { acc ->
                                DropdownMenuItem(
                                    text = { Text(acc.name) },
                                    onClick = { selectedDstAccountId = acc.key; expandedDstAcc = false }
                                )
                            }
                        }
                    }
                }

                // Non-blocking Combobox for Payee with Auto-Fill Defaults
                var expandedPayeeMenu by remember { mutableStateOf(false) }
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = payeeText,
                        onValueChange = {
                            payeeText = it
                            expandedPayeeMenu = true
                            checkAutoFillPayeeDefaults(it)
                        },
                        label = { Text(stringResource(R.string.payee)) },
                        trailingIcon = {
                            IconButton(onClick = { expandedPayeeMenu = !expandedPayeeMenu }) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    val filteredPayees = payees.filter { payeeText.isBlank() || it.name.contains(payeeText, ignoreCase = true) }
                    if (expandedPayeeMenu && filteredPayees.isNotEmpty()) {
                        DropdownMenu(
                            expanded = expandedPayeeMenu,
                            onDismissRequest = { expandedPayeeMenu = false },
                            properties = PopupProperties(focusable = false),
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            filteredPayees.forEach { pay ->
                                DropdownMenuItem(
                                    text = { Text(pay.name) },
                                    onClick = {
                                        payeeText = pay.name
                                        expandedPayeeMenu = false
                                        checkAutoFillPayeeDefaults(pay.name)
                                    }
                                )
                            }
                        }
                    }
                }

                // Non-blocking Combobox for Category (Format Padre:Subcategoría)
                var expandedCatMenu by remember { mutableStateOf(false) }
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = categoryText,
                        onValueChange = {
                            categoryText = it
                            expandedCatMenu = true
                        },
                        label = { Text(stringResource(R.string.category)) },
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

                // Status Selector & Bell Alert Toggle
                Text(text = stringResource(R.string.status), style = MaterialTheme.typography.labelMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                        SegmentedButton(
                            selected = status == Transaction.STATUS_NONE,
                            onClick = { status = Transaction.STATUS_NONE },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 4),
                            icon = {}
                        ) {
                            Text("[ ]")
                        }
                        SegmentedButton(
                            selected = status == Transaction.STATUS_CLEARED,
                            onClick = { status = Transaction.STATUS_CLEARED },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 4),
                            icon = {}
                        ) {
                            Icon(Icons.Default.MoreHoriz, contentDescription = stringResource(R.string.status_cleared))
                        }
                        SegmentedButton(
                            selected = status == Transaction.STATUS_RECONCILED,
                            onClick = { status = Transaction.STATUS_RECONCILED },
                            shape = SegmentedButtonDefaults.itemShape(index = 2, count = 4),
                            icon = {}
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = stringResource(R.string.status_reconciled),
                                tint = if (status == Transaction.STATUS_RECONCILED) Color(0xFF4CAF50) else LocalContentColor.current
                            )
                        }
                        SegmentedButton(
                            selected = status == Transaction.STATUS_VOID,
                            onClick = { status = Transaction.STATUS_VOID },
                            shape = SegmentedButtonDefaults.itemShape(index = 3, count = 4),
                            icon = {}
                        ) {
                            Icon(Icons.Default.Block, contentDescription = stringResource(R.string.status_void))
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    FilledIconToggleButton(
                        checked = reminderFlag,
                        onCheckedChange = { reminderFlag = it },
                        colors = IconButtonDefaults.filledIconToggleButtonColors(
                            checkedContainerColor = Color(0xFFFFC107),
                            checkedContentColor = Color.Black
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = stringResource(R.string.reminder)
                        )
                    }
                }

                // Notes & Tags
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.notes)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text(stringResource(R.string.tags)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = isFormValid,
                    onClick = { save(keepOpen = true) }
                ) {
                    Text(stringResource(R.string.save_and_keep))
                }
                Button(
                    enabled = isFormValid,
                    onClick = { save(keepOpen = false) }
                ) {
                    Text(stringResource(R.string.save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
