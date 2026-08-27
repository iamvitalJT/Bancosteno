package com.iamvitaljt.bancosteno.ui.modals

import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.background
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
import com.iamvitaljt.bancosteno.data.model.Account
import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.data.model.Payee
import com.iamvitaljt.bancosteno.data.model.Scheduled
import com.iamvitaljt.bancosteno.data.model.Transaction
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import com.iamvitaljt.bancosteno.ui.components.AppDatePickerDialog
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduledModal(
    scheduledItems: List<Scheduled>,
    accounts: List<Account>,
    categories: List<Category>,
    payees: List<Payee>,
    onSaveScheduled: (Scheduled) -> Unit,
    onDeleteScheduled: (Int) -> Unit,
    onToggleScheduledTemplate: (Int) -> Unit,
    onOpenTransactionFormForNewTemplate: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Scheduled, 1 = Templates
    var selectedItem by remember { mutableStateOf<Scheduled?>(null) }

    var showFormDialog by remember { mutableStateOf(false) }
    var showPlanDialog by remember { mutableStateOf(false) }

    // Full Transaction Form fields
    var transactionType by remember { mutableStateOf("expense") } // "expense", "income", "transfer"
    var isTransfer by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.key ?: 0) }
    var selectedDstAccountId by remember { mutableStateOf(0) }
    var payeeText by remember { mutableStateOf("") }
    var categoryText by remember { mutableStateOf("") }
    var selectedPaymode by remember { mutableStateOf(Transaction.PAYMODE_NONE) }
    var notes by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var scheduledFormDate by remember { mutableStateOf(LocalDate.now()) }

    var showFormDatePicker by remember { mutableStateOf(false) }

    if (showFormDatePicker) {
        AppDatePickerDialog(
            initialDate = scheduledFormDate,
            onDateSelected = { scheduledFormDate = it },
            onDismiss = { showFormDatePicker = false }
        )
    }

    // Planificación fields
    var isActiveScheduled by remember { mutableStateOf(true) } // Switch: true = Scheduled, false = Template
    var repetitionPattern by remember { mutableStateOf("monthly") } // "daily", "weekly", "monthly", "yearly"
    var nextExecutionDate by remember { mutableStateOf(LocalDate.now()) }
    var planLimit by remember { mutableStateOf("0") }

    var showNextDatePicker by remember { mutableStateOf(false) }

    val todayRataDie = remember { RataDieConverter.toRataDie(LocalDate.now()) }

    if (showNextDatePicker) {
        AppDatePickerDialog(
            initialDate = nextExecutionDate,
            onDateSelected = { nextExecutionDate = it },
            onDismiss = { showNextDatePicker = false }
        )
    }

    fun openForm(sch: Scheduled?) {
        if (sch == null) {
            selectedItem = null
            transactionType = "expense"
            isTransfer = false
            name = ""
            amountText = ""
            selectedAccountId = accounts.firstOrNull()?.key ?: 0
            selectedDstAccountId = 0
            payeeText = ""
            categoryText = ""
            selectedPaymode = Transaction.PAYMODE_NONE
            notes = ""
            tags = ""
            scheduledFormDate = LocalDate.now()
            showFormDialog = true
        } else {
            selectedItem = sch
            val isXfer = sch.dst_account != 0 || sch.paymode == Transaction.PAYMODE_INTERNAL_TRANSFER
            transactionType = when {
                isXfer -> "transfer"
                sch.amount > 0 -> "income"
                else -> "expense"
            }
            isTransfer = isXfer
            name = sch.name
            amountText = abs(sch.amount).toString()
            selectedAccountId = sch.account
            selectedDstAccountId = if (sch.dst_account != 0) sch.dst_account else (accounts.find { it.key != sch.account }?.key ?: 0)
            payeeText = payees.find { it.key == sch.payee }?.name ?: ""
            categoryText = categories.find { it.key == sch.category }?.getFormattedName(categories) ?: ""
            selectedPaymode = sch.paymode
            notes = sch.memo
            tags = sch.tags
            scheduledFormDate = if (sch.next != 0L) RataDieConverter.fromRataDie(sch.next) else LocalDate.now()
            showFormDialog = true
        }
    }

    fun openPlanDialog(sch: Scheduled) {
        selectedItem = sch
        isActiveScheduled = !sch.isTemplate
        nextExecutionDate = if (sch.next != 0L) RataDieConverter.fromRataDie(sch.next) else LocalDate.now()
        repetitionPattern = when {
            sch.unit == 1 && sch.every == 1 -> "daily"
            sch.unit == 1 && sch.every == 7 -> "weekly"
            sch.unit == 3 -> "yearly"
            else -> "monthly"
        }
        planLimit = sch.limit.toString()
        showPlanDialog = true
    }

    val filteredList = remember(scheduledItems, selectedTab) {
        if (selectedTab == 0) scheduledItems.filter { !it.isTemplate }
        else scheduledItems.filter { it.isTemplate }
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

    val isFormValid = amountText.isNotBlank() && (amountText.toDoubleOrNull() ?: 0.0) != 0.0 && selectedAccountId != 0

    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth().fillMaxHeight(0.9f),
        title = {
            Text(
                text = stringResource(R.string.scheduled_title),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Box(modifier = Modifier.fillMaxSize()) {
                if (showFormDialog) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (selectedItem == null) "Agregar Transacción Programada / Plantilla" else "Editar Transacción Programada / Plantilla",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )

                        // Mode: Gasto, Ingreso, or Transferencia
                        Row(modifier = Modifier.fillMaxWidth()) {
                            FilterChip(
                                selected = transactionType == "expense",
                                onClick = {
                                    transactionType = "expense"
                                    isTransfer = false
                                },
                                label = { Text(stringResource(R.string.type_expense)) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            FilterChip(
                                selected = transactionType == "income",
                                onClick = {
                                    transactionType = "income"
                                    isTransfer = false
                                },
                                label = { Text(stringResource(R.string.type_income)) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            FilterChip(
                                selected = transactionType == "transfer",
                                onClick = {
                                    transactionType = "transfer"
                                    isTransfer = true
                                },
                                label = { Text(stringResource(R.string.type_transfer)) }
                            )
                        }

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Nombre / Descripción") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Mandatory Date Selection
                        OutlinedButton(
                            onClick = { showFormDatePicker = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Fecha Obligatoria: ${scheduledFormDate.format(DateTimeFormatter.ISO_LOCAL_DATE)}")
                        }

                        // Mandatory Amount
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            isError = amountText.isBlank() || (amountText.toDoubleOrNull() ?: 0.0) == 0.0,
                            label = { Text("Importe Obligatorio") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Source Account Selection (Mandatory)
                        var expandedAcc by remember { mutableStateOf(false) }
                        val accText = accounts.find { it.key == selectedAccountId }?.name ?: "Seleccione una Cuenta (Obligatoria)"
                        ExposedDropdownMenuBox(
                            expanded = expandedAcc,
                            onExpandedChange = { expandedAcc = !expandedAcc }
                        ) {
                            OutlinedTextField(
                                value = accText,
                                onValueChange = {},
                                readOnly = true,
                                isError = selectedAccountId == 0,
                                label = { Text(if (isTransfer) stringResource(R.string.source_account) else stringResource(R.string.account)) },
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

                        // Destination Account Selection if Transfer
                        if (isTransfer) {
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

                        // Payee Combobox
                        var expandedPayeeMenu by remember { mutableStateOf(false) }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = payeeText,
                                onValueChange = {
                                    payeeText = it
                                    expandedPayeeMenu = true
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
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Category Combobox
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

                        // Payment Mode Dropdown
                        var expandedPaymode by remember { mutableStateOf(false) }
                        val paymodeLabel = paymodes[selectedPaymode] ?: stringResource(R.string.paymode_none)
                        ExposedDropdownMenuBox(
                            expanded = expandedPaymode,
                            onExpandedChange = { expandedPaymode = !expandedPaymode }
                        ) {
                            OutlinedTextField(
                                value = paymodeLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Modo de Pago") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedPaymode) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = expandedPaymode,
                                onDismissRequest = { expandedPaymode = false }
                            ) {
                                paymodes.forEach { (modeKey, modeLbl) ->
                                    DropdownMenuItem(
                                        text = { Text(modeLbl) },
                                        onClick = { selectedPaymode = modeKey; expandedPaymode = false }
                                    )
                                }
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

                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        ) {
                            TextButton(onClick = { showFormDialog = false }) {
                                Text(stringResource(R.string.cancel))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                enabled = isFormValid,
                                onClick = {
                                    val parsedAmt = abs(amountText.toDoubleOrNull() ?: 0.0)
                                    val amt = if (transactionType == "income") parsedAmt else -parsedAmt
                                    val catId = categories.find { it.getFormattedName(categories).equals(categoryText.trim(), ignoreCase = true) || it.name.equals(categoryText.trim(), ignoreCase = true) }?.key ?: 0
                                    val payeeId = payees.find { it.name.equals(payeeText.trim(), ignoreCase = true) }?.key ?: 0
                                    val dateRata = RataDieConverter.toRataDie(scheduledFormDate)

                                    val itemToSave = Scheduled(
                                        key = selectedItem?.key ?: 0,
                                        flags = if (selectedTab == 1) Scheduled.FLAG_TEMPLATE else 0,
                                        date = dateRata,
                                        next = dateRata,
                                        amount = amt,
                                        account = selectedAccountId,
                                        dst_account = if (isTransfer) selectedDstAccountId else 0,
                                        category = catId,
                                        payee = payeeId,
                                        paymode = if (isTransfer) Transaction.PAYMODE_INTERNAL_TRANSFER else selectedPaymode,
                                        name = name.trim(),
                                        memo = notes.trim(),
                                        tags = tags.trim()
                                    )
                                    onSaveScheduled(itemToSave)
                                    showFormDialog = false
                                    selectedItem = null
                                }
                            ) {
                                Text(stringResource(R.string.save))
                            }
                        }
                    }
                } else if (showPlanDialog && selectedItem != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Planificación, Frecuencia y Ocurrencias",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )

                        // Switch: Activar (Programada) / Desactivar (Plantilla)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(text = if (isActiveScheduled) "Programada Activada" else "Convertida en Plantilla", fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (isActiveScheduled) "Se ejecutará en fechas programadas" else "Solo servirá como plantilla de transacción",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = isActiveScheduled,
                                onCheckedChange = { isActiveScheduled = it }
                            )
                        }

                        if (isActiveScheduled) {
                            // Pattern Dropdown
                            var expandedPattern by remember { mutableStateOf(false) }
                            val patternLabels = mapOf(
                                "daily" to "Diariamente",
                                "weekly" to "Semanalmente",
                                "monthly" to "Mensualmente",
                                "yearly" to "Anualmente"
                            )

                            ExposedDropdownMenuBox(
                                expanded = expandedPattern,
                                onExpandedChange = { expandedPattern = !expandedPattern }
                            ) {
                                OutlinedTextField(
                                    value = patternLabels[repetitionPattern] ?: "Mensualmente",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Patrón de Repetición") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedPattern) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = expandedPattern,
                                    onDismissRequest = { expandedPattern = false }
                                ) {
                                    patternLabels.forEach { (patKey, patLbl) ->
                                        DropdownMenuItem(
                                            text = { Text(patLbl) },
                                            onClick = { repetitionPattern = patKey; expandedPattern = false }
                                        )
                                    }
                                }
                            }

                            // Next Date Selection with DatePicker
                            OutlinedButton(
                                onClick = { showNextDatePicker = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Fecha de Ejecución: ${nextExecutionDate.format(DateTimeFormatter.ISO_LOCAL_DATE)}")
                            }

                            OutlinedTextField(
                                value = planLimit,
                                onValueChange = { planLimit = it },
                                label = { Text("Límite de Ocurrencias / Meses (0 = Sin límite)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        ) {
                            TextButton(onClick = { showPlanDialog = false }) {
                                Text(stringResource(R.string.cancel))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val (everyVal, unitVal) = when (repetitionPattern) {
                                        "daily" -> 1 to 1
                                        "weekly" -> 7 to 1
                                        "yearly" -> 1 to 3
                                        else -> 1 to 2
                                    }
                                    val flags = if (isActiveScheduled) 0 else Scheduled.FLAG_TEMPLATE
                                    val nextRata = RataDieConverter.toRataDie(nextExecutionDate)

                                    val updated = selectedItem!!.copy(
                                        flags = flags,
                                        every = everyVal,
                                        unit = unitVal,
                                        limit = planLimit.toIntOrNull() ?: 0,
                                        auto = if (isActiveScheduled) 1 else 0,
                                        next = nextRata,
                                        date = nextRata
                                    )
                                    onSaveScheduled(updated)
                                    showPlanDialog = false
                                    selectedItem = null
                                }
                            ) {
                                Text(stringResource(R.string.save))
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top Tab Selector
                        PrimaryTabRow(selectedTabIndex = selectedTab) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0; selectedItem = null },
                                text = { Text(stringResource(R.string.tab_scheduled)) }
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1; selectedItem = null },
                                text = { Text(stringResource(R.string.tab_templates)) }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Action Buttons Bar
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(onClick = { openForm(null) }) {
                                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add))
                            }
                            IconButton(
                                enabled = selectedItem != null,
                                onClick = { openForm(selectedItem) }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit))
                            }
                            IconButton(
                                enabled = selectedItem != null,
                                onClick = {
                                    selectedItem?.let {
                                        onSaveScheduled(it.copy(key = 0, name = "${it.name} (Copia)"))
                                    }
                                }
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Duplicar")
                            }
                            IconButton(
                                enabled = selectedItem != null,
                                onClick = {
                                    selectedItem?.let { onDeleteScheduled(it.key) }
                                    selectedItem = null
                                }
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.delete),
                                    tint = if (selectedItem != null) MaterialTheme.colorScheme.error else Color.Gray
                                )
                            }
                            TextButton(
                                enabled = selectedItem != null,
                                onClick = { selectedItem?.let { openPlanDialog(it) } }
                            ) {
                                Text("Planificar")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredList) { sch ->
                                val isSelected = selectedItem?.key == sch.key
                                val accName = accounts.find { it.key == sch.account }?.name ?: ""
                                val catObj = categories.find { it.key == sch.category }
                                val catName = catObj?.getFormattedName(categories) ?: ""
                                val payName = payees.find { it.key == sch.payee }?.name ?: ""

                                val isOverdue = !sch.isTemplate && sch.next != 0L && sch.next < todayRataDie

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedItem = if (isSelected) null else sch
                                        },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = if (sch.name.isNotEmpty()) sch.name else (if (payName.isNotEmpty()) payName else catName),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    if (isOverdue) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Surface(
                                                            color = MaterialTheme.colorScheme.error,
                                                            shape = MaterialTheme.shapes.extraSmall
                                                        ) {
                                                            Text(
                                                                text = "⚠️ PELIGRO: Vencida",
                                                                color = Color.White,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                Text(
                                                    text = "$accName ${if (catName.isNotEmpty()) "• $catName" else ""}",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                if (sch.next != 0L) {
                                                    Text(
                                                        text = "Próxima fecha: ${RataDieConverter.fromRataDie(sch.next).format(DateTimeFormatter.ISO_LOCAL_DATE)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = String.format("%.2f", sch.amount),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (sch.amount < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                                )
                                                IconButton(
                                                    onClick = { onToggleScheduledTemplate(sch.key) },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.SyncAlt,
                                                        contentDescription = if (sch.isTemplate) stringResource(R.string.convert_to_scheduled) else stringResource(R.string.convert_to_template)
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
        },
        confirmButton = {
            if (!showFormDialog && !showPlanDialog) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    )
}
