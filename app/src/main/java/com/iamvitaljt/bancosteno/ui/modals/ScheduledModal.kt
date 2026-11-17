package com.iamvitaljt.bancosteno.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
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
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons
import com.iamvitaljt.bancosteno.ui.util.ThousandsSeparatorVisualTransformation
import com.iamvitaljt.bancosteno.ui.util.formatAmountForInput
import com.iamvitaljt.bancosteno.ui.util.hasAmountFormatError
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.iamvitaljt.bancosteno.data.local.images.TransactionImageManager
import com.iamvitaljt.bancosteno.domain.util.LocaleHelper
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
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
    transactionImagesEnabled: Boolean = false,
    imageFolder: File? = null,
    onDismiss: () -> Unit
) {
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
            ScheduledManagementContent(
                scheduledItems = scheduledItems,
                accounts = accounts,
                categories = categories,
                payees = payees,
                onSaveScheduled = onSaveScheduled,
                onDeleteScheduled = onDeleteScheduled,
                onToggleScheduledTemplate = onToggleScheduledTemplate,
                onOpenTransactionFormForNewTemplate = onOpenTransactionFormForNewTemplate,
                transactionImagesEnabled = transactionImagesEnabled,
                imageFolder = imageFolder,
                modifier = Modifier.fillMaxSize()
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
fun ScheduledManagementContent(
    scheduledItems: List<Scheduled>,
    accounts: List<Account>,
    categories: List<Category>,
    payees: List<Payee>,
    onSaveScheduled: (Scheduled) -> Unit,
    onDeleteScheduled: (Int) -> Unit,
    onToggleScheduledTemplate: (Int) -> Unit,
    onOpenTransactionFormForNewTemplate: () -> Unit,
    transactionImagesEnabled: Boolean = false,
    imageFolder: File? = null,
    modifier: Modifier = Modifier.fillMaxSize(),
    closeFormTrigger: Int = 0,
    onFormOpenChanged: (Boolean) -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Scheduled, 1 = Templates
    var selectedItem by remember { mutableStateOf<Scheduled?>(null) }

    var showFormDialog by remember { mutableStateOf(false) }
    var showPlanDialog by remember { mutableStateOf(false) }

    LaunchedEffect(closeFormTrigger) {
        if (closeFormTrigger > 0) {
            showFormDialog = false
            showPlanDialog = false
        }
    }

    LaunchedEffect(showFormDialog) {
        onFormOpenChanged(showFormDialog)
    }


    // Full Transaction Form fields
    var transactionType by remember { mutableStateOf("expense") } // "expense", "income", "transfer"
    var isTransfer by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf(0) }
    var selectedDstAccountId by remember { mutableStateOf(0) }
    var payeeText by remember { mutableStateOf("") }
    var categoryText by remember { mutableStateOf("") }
    var selectedPaymode by remember { mutableStateOf(Transaction.PAYMODE_NONE) }
    var notes by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var scheduledFormDate by remember { mutableStateOf(LocalDate.now()) }
    var scheduledStatus by remember { mutableStateOf(Transaction.STATUS_NONE) }
    var scheduledReminderFlag by remember { mutableStateOf(false) }

    // Planificación fields
    var isActiveScheduled by remember { mutableStateOf(true) } // Switch: true = Scheduled, false = Template
    var repetitionPattern by remember { mutableStateOf("monthly") } // "daily", "weekly", "monthly", "yearly"
    var nextExecutionDate by remember { mutableStateOf(LocalDate.now()) }
    var planLimit by remember { mutableStateOf("0") }

    val context = LocalContext.current
    var dueTime by remember { mutableStateOf(LocalTime.of(9, 0)) }
    var reminderOption by remember { mutableStateOf(0) }

    val existingImageFile = remember(selectedItem, imageFolder) {
        if (selectedItem != null && selectedItem!!.key > 0 && imageFolder != null) {
            TransactionImageManager.getImageFile(imageFolder, selectedItem!!.key, isTemplate = true)
        } else null
    }

    var currentImageFile by remember(existingImageFile) { mutableStateOf(existingImageFile) }
    var pendingImageUri by remember { mutableStateOf<Uri?>(null) }
    val hasAttachedImage = currentImageFile != null || pendingImageUri != null

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val current = selectedItem
            if (current != null && current.key > 0 && imageFolder != null) {
                val success = TransactionImageManager.saveImage(context, imageFolder, current.key, uri, isTemplate = true)
                if (success) {
                    currentImageFile = TransactionImageManager.getImageFile(imageFolder, current.key, isTemplate = true)
                }
            } else {
                pendingImageUri = uri
            }
        }
    }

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
            selectedAccountId = 0
            selectedDstAccountId = 0
            payeeText = ""
            categoryText = ""
            selectedPaymode = Transaction.PAYMODE_NONE
            notes = ""
            tags = ""
            scheduledFormDate = LocalDate.now()
            scheduledStatus = Transaction.STATUS_NONE
            scheduledReminderFlag = false
            currentImageFile = null
            pendingImageUri = null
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
            amountText = formatAmountForInput(sch.amount)
            selectedAccountId = sch.account
            selectedDstAccountId = sch.dst_account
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
            currentImageFile = if (imageFolder != null && sch.key > 0) TransactionImageManager.getImageFile(imageFolder, sch.key, isTemplate = true) else null
            pendingImageUri = null
            showFormDialog = true
        }
    }

    fun openPlanDialog(sch: Scheduled) {
        selectedItem = sch
        isActiveScheduled = !sch.isTemplate
        nextExecutionDate = if (sch.next != 0L) RataDieConverter.fromRataDie(sch.next) else LocalDate.now()
        repetitionPattern = when (sch.unit) {
            Scheduled.UNIT_DAY -> "daily"
            Scheduled.UNIT_WEEK -> "weekly"
            Scheduled.UNIT_YEAR -> "yearly"
            else -> "monthly"
        }
        reminderOption = if ((sch.flags and Transaction.FLAG_REMINDER) != 0) 1 else 0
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

    val hasAmountError = hasAmountFormatError(amountText)
    val parsedAmount = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0
    val isAmountValid = !hasAmountError && amountText.isNotBlank() && parsedAmount > 0.0

    val isFormValid = isAmountValid &&
        selectedAccountId != 0 &&
        (!isTransfer || (selectedDstAccountId != 0 && selectedDstAccountId != selectedAccountId))

    Box(modifier = modifier) {
                if (showFormDialog) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val formTitle = if (selectedItem == null) {
                                if (selectedTab == 0) stringResource(R.string.add_scheduled_title) else stringResource(R.string.add_template_title)
                            } else {
                                if (selectedItem?.isTemplate == true) stringResource(R.string.edit_template_title) else stringResource(R.string.edit_scheduled_title)
                            }
                            Text(
                                text = formTitle,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )

                            // Planificar Button as Icon Button
                            OutlinedIconButton(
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
                                }
                            ) {
                                Icon(
                                    painter = painterResource(id = LucideIcons.AlarmClock),
                                    contentDescription = stringResource(R.string.btn_schedule)
                                )
                            }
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

                        if (hasAmountError) {
                            Text(
                                text = stringResource(R.string.error_amount_comma_cents),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        // Mandatory Amount
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            isError = hasAmountError || amountText.isBlank() || (amountText.replace(',', '.').toDoubleOrNull() ?: 0.0) == 0.0,
                            visualTransformation = ThousandsSeparatorVisualTransformation(),
                            label = { Text("Importe Obligatorio") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Source Account Selection (Mandatory)
                        var expandedAcc by remember { mutableStateOf(false) }
                        val accText = accounts.find { it.key == selectedAccountId }?.name ?: ""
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
                                        onClick = {
                                            selectedAccountId = acc.key
                                            if (selectedDstAccountId == acc.key) selectedDstAccountId = 0
                                            expandedAcc = false
                                        }
                                    )
                                }
                            }
                        }
                        if (selectedAccountId == 0) {
                            Text(
                                text = stringResource(R.string.error_account_mandatory),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelSmall
                            )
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
                                    isError = selectedDstAccountId == 0,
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
                            if (selectedDstAccountId == 0) {
                                Text(
                                    text = stringResource(R.string.error_dst_account_mandatory),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.labelSmall
                                )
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
                                        Icon(painter = painterResource(id = LucideIcons.ChevronDown), contentDescription = null)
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (categoryText.isNotEmpty()) {
                                            IconButton(onClick = { categoryText = "" }) {
                                                Icon(painter = painterResource(id = LucideIcons.X), contentDescription = "Borrar", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        IconButton(onClick = { expandedCatMenu = !expandedCatMenu }) {
                                            Icon(painter = painterResource(id = LucideIcons.ChevronDown), contentDescription = null)
                                        }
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

                        // Payment Mode Dropdown (only for Scheduled, hidden for Templates)
                        if (selectedTab == 0) {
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
                                    Icon(painter = painterResource(id = LucideIcons.Ellipsis), contentDescription = stringResource(R.string.status_cleared))
                                }
                                SegmentedButton(
                                    selected = scheduledStatus == Transaction.STATUS_RECONCILED,
                                    onClick = { scheduledStatus = Transaction.STATUS_RECONCILED },
                                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 4),
                                    icon = {}
                                ) {
                                    Icon(
                                        painter = painterResource(id = LucideIcons.CircleCheck),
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
                                    Icon(painter = painterResource(id = LucideIcons.CircleOff), contentDescription = stringResource(R.string.status_void))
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
                                    painter = painterResource(id = LucideIcons.Bell),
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

                        if (transactionImagesEnabled) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.tx_image_title),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (hasAttachedImage) {
                                        OutlinedIconButton(
                                            onClick = {
                                                if (currentImageFile != null) {
                                                    TransactionImageManager.openImageInGallery(context, currentImageFile!!)
                                                } else if (pendingImageUri != null) {
                                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                                        setDataAndType(pendingImageUri, "image/*")
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                    try {
                                                        context.startActivity(Intent.createChooser(intent, context.getString(R.string.btn_view_image)))
                                                    } catch (e: Exception) {
                                                        e.printStackTrace()
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                painter = painterResource(id = LucideIcons.Eye),
                                                contentDescription = stringResource(R.string.btn_view_image)
                                            )
                                        }

                                        OutlinedIconButton(
                                            onClick = { imagePickerLauncher.launch("image/*") }
                                        ) {
                                            Icon(
                                                painter = painterResource(id = LucideIcons.ImagePlus),
                                                contentDescription = stringResource(R.string.btn_replace_image)
                                            )
                                        }

                                        OutlinedIconButton(
                                            onClick = {
                                                val current = selectedItem
                                                if (current != null && current.key > 0 && imageFolder != null) {
                                                    TransactionImageManager.deleteImage(imageFolder, current.key, isTemplate = true)
                                                    currentImageFile = null
                                                }
                                                pendingImageUri = null
                                            }
                                        ) {
                                            Icon(
                                                painter = painterResource(id = LucideIcons.ImageMinus),
                                                contentDescription = stringResource(R.string.btn_delete_image),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    } else {
                                        OutlinedIconButton(
                                            onClick = { imagePickerLauncher.launch("image/*") }
                                        ) {
                                            Icon(
                                                painter = painterResource(id = LucideIcons.ImagePlus),
                                                contentDescription = stringResource(R.string.btn_add_image)
                                            )
                                        }
                                    }
                                }
                            }
                        }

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
                                    val parsedAmt = abs(amountText.replace(',', '.').toDoubleOrNull() ?: 0.0)
                                    val amt = if (transactionType == "income") parsedAmt else -parsedAmt
                                    val catId = categories.find { it.getFormattedName(categories).equals(categoryText.trim(), ignoreCase = true) || it.name.equals(categoryText.trim(), ignoreCase = true) }?.key ?: 0
                                    val payeeId = payees.find { it.name.equals(payeeText.trim(), ignoreCase = true) }?.key ?: 0
                                    val (everyVal, unitVal) = when (repetitionPattern) {
                                        "daily" -> 1 to Scheduled.UNIT_DAY
                                        "weekly" -> 1 to Scheduled.UNIT_WEEK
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
                                    if (pendingImageUri != null && imageFolder != null && itemToSave.key > 0) {
                                        TransactionImageManager.saveImage(context, imageFolder, itemToSave.key, pendingImageUri!!, isTemplate = true)
                                    }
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

                        HorizontalDivider(
                            thickness = 0.8.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        // Action Buttons Bar
                        val buttonBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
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
                                enabled = selectedItem != null,
                                onClick = { openForm(selectedItem) },
                                modifier = Modifier.size(40.dp),
                                border = buttonBorder
                            ) {
                                Icon(painter = painterResource(id = LucideIcons.Pencil), contentDescription = stringResource(R.string.edit), modifier = Modifier.size(20.dp))
                            }
                            val duplicateLabel = stringResource(R.string.duplicate)
                            OutlinedIconButton(
                                enabled = selectedItem != null,
                                onClick = {
                                    selectedItem?.let {
                                        onSaveScheduled(it.copy(key = 0, name = "${it.name} ($duplicateLabel)"))
                                    }
                                },
                                modifier = Modifier.size(40.dp),
                                border = buttonBorder
                            ) {
                                Icon(painter = painterResource(id = LucideIcons.Copy), contentDescription = duplicateLabel, modifier = Modifier.size(20.dp))
                            }
                            OutlinedIconButton(
                                enabled = selectedItem != null,
                                onClick = {
                                    selectedItem?.let { onDeleteScheduled(it.key) }
                                    selectedItem = null
                                },
                                modifier = Modifier.size(40.dp),
                                border = buttonBorder
                            ) {
                                Icon(
                                    painter = painterResource(id = LucideIcons.Trash),
                                    contentDescription = stringResource(R.string.delete),
                                    tint = if (selectedItem != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            OutlinedButton(
                                enabled = selectedItem != null,
                                onClick = { selectedItem?.let { openPlanDialog(it) } },
                                border = buttonBorder,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = LucideIcons.AlarmClock),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.btn_schedule), style = MaterialTheme.typography.labelMedium)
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
                                                        painter = painterResource(id = LucideIcons.ArrowRightLeft),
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

    if (showPlanDialog) {
        AlertDialog(
            properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
            onDismissRequest = { showPlanDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.planning_and_repetition),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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

                        // Frecuencia (Border-free Google Tasks style)
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedPattern = true }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.repetition_pattern),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = patternLabels[repetitionPattern] ?: stringResource(R.string.pattern_monthly),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Icon(
                                    painter = painterResource(id = LucideIcons.ChevronDown),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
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

                        HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // Primera fecha de vencimiento
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showNextDatePicker = true }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.execution_date_title),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = nextExecutionDate.format(DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", java.util.Locale.getDefault())),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Icon(
                                painter = painterResource(id = LucideIcons.CalendarClock),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // Hora de vencimiento
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    android.app.TimePickerDialog(
                                        context,
                                        { _, hourOfDay, minute ->
                                            dueTime = LocalTime.of(hourOfDay, minute)
                                        },
                                        dueTime.hour,
                                        dueTime.minute,
                                        false
                                    ).show()
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.due_time),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = dueTime.format(DateTimeFormatter.ofPattern("h:mm a")),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Icon(
                                painter = painterResource(id = LucideIcons.AlarmClock),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // Recordatorios (Border-free Google Tasks style)
                        var expandedReminder by remember { mutableStateOf(false) }
                        val reminderLabels = mapOf(
                            0 to stringResource(R.string.reminder_disabled),
                            1 to stringResource(R.string.reminder_same_day_same_time),
                            2 to stringResource(R.string.reminder_1_day_before),
                            3 to stringResource(R.string.reminder_3_days_before),
                            4 to stringResource(R.string.reminder_1_week_after)
                        )

                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedReminder = true }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(id = LucideIcons.Bell),
                                        contentDescription = null,
                                        tint = if (reminderOption > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = stringResource(R.string.reminder_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = reminderLabels[reminderOption] ?: stringResource(R.string.reminder_disabled),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                Icon(
                                    painter = painterResource(id = LucideIcons.ChevronDown),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = expandedReminder,
                                onDismissRequest = { expandedReminder = false }
                            ) {
                                reminderLabels.forEach { (key, lbl) ->
                                    DropdownMenuItem(
                                        text = { Text(lbl) },
                                        onClick = {
                                            reminderOption = key
                                            expandedReminder = false
                                        }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        // Limit of Occurrences / Months (Border-free with bottom divider)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.limit_operations),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextField(
                                value = planLimit,
                                onValueChange = { planLimit = it },
                                placeholder = { Text("0", style = MaterialTheme.typography.bodyMedium) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }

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
                                "weekly" -> 1 to Scheduled.UNIT_WEEK
                                "yearly" -> 1 to Scheduled.UNIT_YEAR
                                else -> 1 to Scheduled.UNIT_MONTH
                            }
                            val remFlag = if (reminderOption > 0) Transaction.FLAG_REMINDER else 0
                            val flags = (if (isActiveScheduled) 0 else Scheduled.FLAG_TEMPLATE) or remFlag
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
