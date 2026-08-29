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
    var scheduledStatus by remember { mutableStateOf(Transaction.STATUS_NONE) }
    var scheduledReminderFlag by remember { mutableStateOf(false) }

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

    var matchRuleEnabled by remember { mutableStateOf(false) }
    var selectedMpos by remember { mutableStateOf(0) } // 0=Primer, 1=Segundo, 2=Tercer, 3=Cuarto, 4=Último
    var selectedWday by remember { mutableStateOf(8) } // 8=Día, 1=Lunes..7=Domingo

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
            scheduledStatus = Transaction.STATUS_NONE
            scheduledReminderFlag = false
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
            scheduledStatus = sch.st
            scheduledReminderFlag = (sch.flags and Transaction.FLAG_REMINDER) != 0
            matchRuleEnabled = sch.wday > 0
            selectedMpos = sch.mpos
            selectedWday = if (sch.wday > 0) sch.wday else 8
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
        matchRuleEnabled = sch.wday > 0
        selectedMpos = sch.mpos
        selectedWday = if (sch.wday > 0) sch.wday else 8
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
                            text = if (selectedItem == null) stringResource(R.string.scheduled_add_title) else stringResource(R.string.scheduled_edit_title),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )

                        // Planificar Button at top
                        OutlinedButton(
                            onClick = {
                                val currentItem = selectedItem
                                if (currentItem != null) {
                                    openPlanDialog(currentItem)
                                } else {
                                    isActiveScheduled = selectedTab == 0
                                    nextExecutionDate = scheduledFormDate
                                    repetitionPattern = "monthly"
                                    planLimit = "0"
                                    showPlanDialog = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.EditCalendar, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.btn_schedule), fontWeight = FontWeight.Bold)
                        }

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

                        // Status Selector & Bell Alert Toggle
                        Text(text = stringResource(R.string.status), style = MaterialTheme.typography.labelMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                                SegmentedButton(
                                    selected = scheduledStatus == Transaction.STATUS_NONE,
                                    onClick = { scheduledStatus = Transaction.STATUS_NONE },
                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 4),
                                    icon = {}
                                ) {
                                    Text("[ ]")
                                }
                                SegmentedButton(
                                    selected = scheduledStatus == Transaction.STATUS_CLEARED,
                                    onClick = { scheduledStatus = Transaction.STATUS_CLEARED },
                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 4),
                                    icon = {}
                                ) {
                                    Icon(Icons.Default.MoreHoriz, contentDescription = stringResource(R.string.status_cleared))
                                }
                                SegmentedButton(
                                    selected = scheduledStatus == Transaction.STATUS_RECONCILED,
                                    onClick = { scheduledStatus = Transaction.STATUS_RECONCILED },
                                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 4),
                                    icon = {}
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = stringResource(R.string.status_reconciled),
                                        tint = if (scheduledStatus == Transaction.STATUS_RECONCILED) Color(0xFF4CAF50) else LocalContentColor.current
                                    )
                                }
                                SegmentedButton(
                                    selected = scheduledStatus == Transaction.STATUS_VOID,
                                    onClick = { scheduledStatus = Transaction.STATUS_VOID },
                                    shape = SegmentedButtonDefaults.itemShape(index = 3, count = 4),
                                    icon = {}
                                ) {
                                    Icon(Icons.Default.Block, contentDescription = stringResource(R.string.status_void))
                                }
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            FilledIconToggleButton(
                                checked = scheduledReminderFlag,
                                onCheckedChange = { scheduledReminderFlag = it },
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
                                    val (everyVal, unitVal) = when (repetitionPattern) {
                                        "daily" -> 1 to Scheduled.UNIT_DAY
                                        "weekly" -> 7 to Scheduled.UNIT_WEEK
                                        "yearly" -> 1 to Scheduled.UNIT_YEAR
                                        else -> 1 to Scheduled.UNIT_MONTH
                                    }
                                    val dateRata = RataDieConverter.toRataDie(nextExecutionDate)
                                    val tplFlag = if (!isActiveScheduled || selectedTab == 1) Scheduled.FLAG_TEMPLATE else 0
                                    val remFlag = if (scheduledReminderFlag) Transaction.FLAG_REMINDER else 0

                                    val finalWday = if (repetitionPattern == "monthly" && matchRuleEnabled) selectedWday else 0
                                    val finalMpos = if (repetitionPattern == "monthly" && matchRuleEnabled) selectedMpos else 0

                                    val itemToSave = Scheduled(
                                        key = selectedItem?.key ?: 0,
                                        flags = tplFlag or remFlag,
                                        date = dateRata,
                                        next = dateRata,
                                        amount = amt,
                                        account = selectedAccountId,
                                        dst_account = if (isTransfer) selectedDstAccountId else 0,
                                        category = catId,
                                        payee = payeeId,
                                        paymode = if (isTransfer) Transaction.PAYMODE_INTERNAL_TRANSFER else selectedPaymode,
                                        every = everyVal,
                                        unit = unitVal,
                                        limit = planLimit.toIntOrNull() ?: 0,
                                        auto = if (isActiveScheduled) 1 else 0,
                                        st = scheduledStatus,
                                        wday = finalWday,
                                        mpos = finalMpos,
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
                            val duplicateLabel = stringResource(R.string.duplicate)
                            IconButton(
                                enabled = selectedItem != null,
                                onClick = {
                                    selectedItem?.let {
                                        onSaveScheduled(it.copy(key = 0, name = "${it.name} ($duplicateLabel)"))
                                    }
                                }
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = duplicateLabel)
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
                                Text(stringResource(R.string.btn_schedule))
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
            if (!showFormDialog) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    )

    if (showPlanDialog) {
        AlertDialog(
            properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
            onDismissRequest = { showPlanDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.schedule_modal_title),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Switch: Activar (Programada) / Desactivar (Plantilla)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(text = if (isActiveScheduled) stringResource(R.string.scheduled_active_title) else stringResource(R.string.scheduled_template_title), fontWeight = FontWeight.Bold)
                            Text(
                                text = if (isActiveScheduled) stringResource(R.string.scheduled_active_desc) else stringResource(R.string.scheduled_template_desc),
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
                            "daily" to stringResource(R.string.pattern_daily),
                            "weekly" to stringResource(R.string.pattern_weekly),
                            "monthly" to stringResource(R.string.pattern_monthly),
                            "yearly" to stringResource(R.string.pattern_yearly)
                        )

                        ExposedDropdownMenuBox(
                            expanded = expandedPattern,
                            onExpandedChange = { expandedPattern = !expandedPattern }
                        ) {
                            OutlinedTextField(
                                value = patternLabels[repetitionPattern] ?: stringResource(R.string.pattern_monthly),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.repetition_pattern)) },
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
                            Text(stringResource(R.string.execution_date_prefix, nextExecutionDate.format(DateTimeFormatter.ISO_LOCAL_DATE)))
                        }

                        // Limit of Occurrences / Months
                        OutlinedTextField(
                            value = planLimit,
                            onValueChange = { planLimit = it },
                            label = { Text(stringResource(R.string.occurrence_limit_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Coincidir con el: (Match Rule - Below Limit of Occurrences)
                        if (repetitionPattern == "monthly") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = matchRuleEnabled,
                                    onCheckedChange = { matchRuleEnabled = it }
                                )
                                Text(
                                    text = stringResource(R.string.match_rule_label),
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            if (matchRuleEnabled) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    // Selector 1: Posición / mpos
                                    var expandedMpos by remember { mutableStateOf(false) }
                                    val mposLabels = mapOf(
                                        0 to stringResource(R.string.mpos_first),
                                        1 to stringResource(R.string.mpos_second),
                                        2 to stringResource(R.string.mpos_third),
                                        3 to stringResource(R.string.mpos_fourth),
                                        4 to stringResource(R.string.mpos_last)
                                    )

                                    ExposedDropdownMenuBox(
                                        expanded = expandedMpos,
                                        onExpandedChange = { expandedMpos = !expandedMpos },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        OutlinedTextField(
                                            value = mposLabels[selectedMpos] ?: stringResource(R.string.mpos_first),
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text(stringResource(R.string.position_label)) },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedMpos) },
                                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                        )
                                        ExposedDropdownMenu(
                                            expanded = expandedMpos,
                                            onDismissRequest = { expandedMpos = false }
                                        ) {
                                            mposLabels.forEach { (mposKey, mposLbl) ->
                                                DropdownMenuItem(
                                                    text = { Text(mposLbl) },
                                                    onClick = { selectedMpos = mposKey; expandedMpos = false }
                                                )
                                            }
                                        }
                                    }

                                    // Selector 2: Día objetivo / wday
                                    var expandedWday by remember { mutableStateOf(false) }
                                    val wdayLabels = mapOf(
                                        8 to stringResource(R.string.wday_day),
                                        1 to stringResource(R.string.wday_monday),
                                        2 to stringResource(R.string.wday_tuesday),
                                        3 to stringResource(R.string.wday_wednesday),
                                        4 to stringResource(R.string.wday_thursday),
                                        5 to stringResource(R.string.wday_friday),
                                        6 to stringResource(R.string.wday_saturday),
                                        7 to stringResource(R.string.wday_sunday)
                                    )

                                    ExposedDropdownMenuBox(
                                        expanded = expandedWday,
                                        onExpandedChange = { expandedWday = !expandedWday },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        OutlinedTextField(
                                            value = wdayLabels[selectedWday] ?: stringResource(R.string.wday_day),
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text(stringResource(R.string.day_label)) },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedWday) },
                                            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                        )
                                        ExposedDropdownMenu(
                                            expanded = expandedWday,
                                            onDismissRequest = { expandedWday = false }
                                        ) {
                                            wdayLabels.forEach { (wdayKey, wdayLbl) ->
                                                DropdownMenuItem(
                                                    text = { Text(wdayLbl) },
                                                    onClick = { selectedWday = wdayKey; expandedWday = false }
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
                Button(
                    onClick = {
                        val currentItem = selectedItem
                        if (currentItem != null && !showFormDialog) {
                            val (everyVal, unitVal) = when (repetitionPattern) {
                                "daily" -> 1 to Scheduled.UNIT_DAY
                                "weekly" -> 7 to Scheduled.UNIT_WEEK
                                "yearly" -> 1 to Scheduled.UNIT_YEAR
                                else -> 1 to Scheduled.UNIT_MONTH
                            }
                            val flags = if (isActiveScheduled) 0 else Scheduled.FLAG_TEMPLATE
                            val nextRata = RataDieConverter.toRataDie(nextExecutionDate)

                            val finalWday = if (repetitionPattern == "monthly" && matchRuleEnabled) selectedWday else 0
                            val finalMpos = if (repetitionPattern == "monthly" && matchRuleEnabled) selectedMpos else 0

                            val updated = currentItem.copy(
                                flags = flags,
                                every = everyVal,
                                unit = unitVal,
                                limit = planLimit.toIntOrNull() ?: 0,
                                auto = if (isActiveScheduled) 1 else 0,
                                wday = finalWday,
                                mpos = finalMpos,
                                next = nextRata,
                                date = nextRata
                            )
                            onSaveScheduled(updated)
                            selectedItem = null
                        }
                        showPlanDialog = false
                    }
                ) {
                    Text(stringResource(R.string.accept))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPlanDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
