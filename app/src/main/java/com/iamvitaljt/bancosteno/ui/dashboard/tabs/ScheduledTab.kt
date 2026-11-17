package com.iamvitaljt.bancosteno.ui.dashboard.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.window.DialogProperties
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.*
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import com.iamvitaljt.bancosteno.domain.util.CurrencyFormatter
import com.iamvitaljt.bancosteno.ui.components.AppDatePickerDialog
import com.iamvitaljt.bancosteno.ui.components.AppTimePickerDialog
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons
import com.iamvitaljt.bancosteno.ui.util.ThousandsSeparatorVisualTransformation
import com.iamvitaljt.bancosteno.ui.util.formatAmountForInput
import com.iamvitaljt.bancosteno.ui.util.hasAmountFormatError
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduledTab(
    scheduledItems: List<Scheduled>,
    accounts: List<Account>,
    categories: List<Category>,
    payees: List<Payee>,
    currency: Currency,
    onSkipScheduled: (Scheduled) -> Unit,
    onPostScheduled: (Scheduled) -> Unit,
    onPostCustomScheduled: (Scheduled, Transaction) -> Unit
) {
    val activeScheduled = remember(scheduledItems) {
        scheduledItems.filter { !it.isTemplate }.sortedBy { it.nextdate }
    }

    val todayRata = remember { RataDieConverter.toRataDie(LocalDate.now()) }
    var selectedItemForEditPost by remember { mutableStateOf<Scheduled?>(null) }

    // State for Edit & Post Modal Dialog
    var editPostDate by remember { mutableStateOf(LocalDate.now()) }
    var editPostAmountText by remember { mutableStateOf("") }
    var editPostAccountId by remember { mutableStateOf(0) }
    var editPostDstAccountId by remember { mutableStateOf(0) }
    var editPostPayeeText by remember { mutableStateOf("") }
    var editPostCategoryText by remember { mutableStateOf("") }
    var editPostPaymode by remember { mutableStateOf(Transaction.PAYMODE_NONE) }
    var editPostNotes by remember { mutableStateOf("") }
    var editPostTags by remember { mutableStateOf("") }
    var editPostTransactionType by remember { mutableStateOf("expense") } // "expense", "income", "transfer"
    var editPostStatus by remember { mutableStateOf(Transaction.STATUS_NONE) }
    var editPostReminderFlag by remember { mutableStateOf(false) }
    var editPostTime by remember { mutableStateOf<LocalTime?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    fun openEditAndPostModal(sch: Scheduled) {
        selectedItemForEditPost = sch
        val isXfer = sch.dst_account != 0 || sch.paymode == Transaction.PAYMODE_INTERNAL_TRANSFER
        editPostTransactionType = when {
            isXfer -> "transfer"
            sch.amount > 0 -> "income"
            else -> "expense"
        }
        editPostDate = if (sch.nextdate != 0L) RataDieConverter.fromRataDie(sch.nextdate) else LocalDate.now()
        editPostAmountText = formatAmountForInput(sch.amount)
        editPostAccountId = sch.account
        editPostDstAccountId = if (sch.dst_account != 0) sch.dst_account else (accounts.find { it.key != sch.account }?.key ?: 0)
        editPostPayeeText = payees.find { it.key == sch.payee }?.name ?: ""
        editPostCategoryText = categories.find { it.key == sch.category }?.getFormattedName(categories) ?: ""
        editPostPaymode = sch.paymode
        editPostNotes = sch.memo.ifEmpty { sch.name }
        editPostTags = sch.tags
        editPostStatus = sch.st
        editPostReminderFlag = (sch.flags and Transaction.FLAG_REMINDER) != 0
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

    if (showDatePicker) {
        AppDatePickerDialog(
            initialDate = editPostDate,
            onDateSelected = { editPostDate = it },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        AppTimePickerDialog(
            initialHour = editPostTime?.hour ?: 9,
            initialMinute = editPostTime?.minute ?: 0,
            onTimeSelected = { editPostTime = it },
            onDismiss = { showTimePicker = false }
        )
    }

    if (selectedItemForEditPost != null) {
        val sch = selectedItemForEditPost!!
        val hasAmountError = hasAmountFormatError(editPostAmountText)
        val parsedAmount = editPostAmountText.replace(',', '.').toDoubleOrNull() ?: 0.0
        val isAmountValid = !hasAmountError && editPostAmountText.isNotBlank() && parsedAmount > 0.0
        val isFormValid = isAmountValid && editPostAccountId != 0

        AlertDialog(
            properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
            onDismissRequest = { selectedItemForEditPost = null },
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.9f),
            title = {
                Text(
                    text = stringResource(R.string.edit_and_post_title),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Type selector
                    Row(modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = editPostTransactionType == "expense",
                            onClick = { editPostTransactionType = "expense" },
                            label = { Text(stringResource(R.string.type_expense)) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        FilterChip(
                            selected = editPostTransactionType == "income",
                            onClick = { editPostTransactionType = "income" },
                            label = { Text(stringResource(R.string.type_income)) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        FilterChip(
                            selected = editPostTransactionType == "transfer",
                            onClick = { editPostTransactionType = "transfer" },
                            label = { Text(stringResource(R.string.type_transfer)) }
                        )
                    }

                    // Execution Date, Due Time, and Reminder Rows (Google Tasks style, borderless with dividers)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            // Row 1: Fecha de ejecución
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showDatePicker = true }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = LucideIcons.CalendarClock),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.execution_date),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = editPostDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            // Row 2: Hora de vencimiento
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showTimePicker = true }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = LucideIcons.AlarmClock),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.due_time),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = editPostTime?.format(DateTimeFormatter.ofPattern("hh:mm a")) ?: stringResource(R.string.all_day),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (editPostTime != null) {
                                    IconButton(
                                        onClick = { editPostTime = null },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = LucideIcons.X),
                                            contentDescription = stringResource(R.string.clear),
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            // Row 3: Recordatorio
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = LucideIcons.Bell),
                                    contentDescription = null,
                                    tint = if (editPostReminderFlag) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.reminder_label),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (editPostReminderFlag) stringResource(R.string.reminder_1_day_before) else stringResource(R.string.reminder_disabled),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Switch(
                                    checked = editPostReminderFlag,
                                    onCheckedChange = { editPostReminderFlag = it }
                                )
                            }
                        }
                    }

                    if (hasAmountError) {
                        Text(
                            text = stringResource(R.string.error_amount_comma_cents),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    // Amount Text
                    OutlinedTextField(
                        value = editPostAmountText,
                        onValueChange = { editPostAmountText = it },
                        isError = hasAmountError || editPostAmountText.isBlank() || (editPostAmountText.replace(',', '.').toDoubleOrNull() ?: 0.0) == 0.0,
                        visualTransformation = ThousandsSeparatorVisualTransformation(),
                        label = { Text("Importe Obligatorio") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Source Account Dropdown (Mandatory)
                    var expandedAcc by remember { mutableStateOf(false) }
                    val accText = accounts.find { it.key == editPostAccountId }?.name ?: "Seleccione una Cuenta (Obligatoria)"
                    ExposedDropdownMenuBox(
                        expanded = expandedAcc,
                        onExpandedChange = { expandedAcc = !expandedAcc }
                    ) {
                        OutlinedTextField(
                            value = accText,
                            onValueChange = {},
                            readOnly = true,
                            isError = editPostAccountId == 0,
                            label = { Text(if (editPostTransactionType == "transfer") stringResource(R.string.source_account) else stringResource(R.string.account)) },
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
                                    onClick = { editPostAccountId = acc.key; expandedAcc = false }
                                )
                            }
                        }
                    }

                    // Destination Account if Transfer
                    if (editPostTransactionType == "transfer") {
                        var expandedDstAcc by remember { mutableStateOf(false) }
                        val dstAccText = accounts.find { it.key == editPostDstAccountId }?.name ?: ""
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
                                accounts.filter { it.key != editPostAccountId }.forEach { acc ->
                                    DropdownMenuItem(
                                        text = { Text(acc.name) },
                                        onClick = { editPostDstAccountId = acc.key; expandedDstAcc = false }
                                    )
                                }
                            }
                        }
                    }

                    // Payee Selection
                    var expandedPayee by remember { mutableStateOf(false) }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = editPostPayeeText,
                            onValueChange = { editPostPayeeText = it; expandedPayee = true },
                            label = { Text(stringResource(R.string.payee)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Category Selection
                    var expandedCat by remember { mutableStateOf(false) }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = editPostCategoryText,
                            onValueChange = { editPostCategoryText = it; expandedCat = true },
                            label = { Text(stringResource(R.string.category)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Status Selector
                    Text(text = stringResource(R.string.status), style = MaterialTheme.typography.labelMedium)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = editPostStatus == Transaction.STATUS_NONE,
                            onClick = { editPostStatus = Transaction.STATUS_NONE },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 4),
                            icon = {}
                        ) {
                            Text("[ ]")
                        }
                        SegmentedButton(
                            selected = editPostStatus == Transaction.STATUS_CLEARED,
                            onClick = { editPostStatus = Transaction.STATUS_CLEARED },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 4),
                            icon = {}
                        ) {
                            Icon(painter = painterResource(id = LucideIcons.Ellipsis), contentDescription = stringResource(R.string.status_cleared))
                        }
                        SegmentedButton(
                            selected = editPostStatus == Transaction.STATUS_RECONCILED,
                            onClick = { editPostStatus = Transaction.STATUS_RECONCILED },
                            shape = SegmentedButtonDefaults.itemShape(index = 2, count = 4),
                            icon = {}
                        ) {
                            Icon(
                                painter = painterResource(id = LucideIcons.CircleCheck),
                                contentDescription = stringResource(R.string.status_reconciled),
                                tint = if (editPostStatus == Transaction.STATUS_RECONCILED) Color(0xFF4CAF50) else LocalContentColor.current
                            )
                        }
                        SegmentedButton(
                            selected = editPostStatus == Transaction.STATUS_VOID,
                            onClick = { editPostStatus = Transaction.STATUS_VOID },
                            shape = SegmentedButtonDefaults.itemShape(index = 3, count = 4),
                            icon = {}
                        ) {
                            Icon(painter = painterResource(id = LucideIcons.CircleOff), contentDescription = stringResource(R.string.status_void))
                        }
                    }

                    // Notes & Tags
                    OutlinedTextField(
                        value = editPostNotes,
                        onValueChange = { editPostNotes = it },
                        label = { Text(stringResource(R.string.notes)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = isFormValid,
                    onClick = {
                        val parsedAmt = abs(editPostAmountText.replace(',', '.').toDoubleOrNull() ?: 0.0)
                        val amt = if (editPostTransactionType == "income") parsedAmt else -parsedAmt
                        val catId = categories.find { it.getFormattedName(categories).equals(editPostCategoryText.trim(), ignoreCase = true) || it.name.equals(editPostCategoryText.trim(), ignoreCase = true) }?.key ?: 0
                        val payeeId = payees.find { it.name.equals(editPostPayeeText.trim(), ignoreCase = true) }?.key ?: 0

                        val remFlag = if (editPostReminderFlag) Transaction.FLAG_REMINDER else 0

                        val tx = Transaction(
                            key = 0,
                            date = RataDieConverter.toRataDie(editPostDate),
                            amount = amt,
                            account = editPostAccountId,
                            dst_account = if (editPostTransactionType == "transfer") editPostDstAccountId else 0,
                            payee = payeeId,
                            category = catId,
                            paymode = if (editPostTransactionType == "transfer") Transaction.PAYMODE_INTERNAL_TRANSFER else editPostPaymode,
                            flags = remFlag,
                            st = editPostStatus,
                            memo = editPostNotes.trim(),
                            tags = editPostTags.trim()
                        )

                        onPostCustomScheduled(sch, tx)
                        selectedItemForEditPost = null
                    }
                ) {
                    Text(stringResource(R.string.accept))
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedItemForEditPost = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        if (activeScheduled.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.no_scheduled_registered),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(activeScheduled) { sch ->
                    val accName = accounts.find { it.key == sch.account }?.name ?: ""
                    val catObj = categories.find { it.key == sch.category }
                    val catName = catObj?.getFormattedName(categories) ?: ""
                    val payName = payees.find { it.key == sch.payee }?.name ?: ""
                    val nextDateStr = if (sch.nextdate != 0L) RataDieConverter.fromRataDie(sch.nextdate).format(DateTimeFormatter.ISO_LOCAL_DATE) else ""
                    val isOverdue = sch.nextdate != 0L && sch.nextdate <= todayRata

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            // Header Row: Title & Amount
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (sch.name.isNotEmpty()) sch.name else (if (payName.isNotEmpty()) payName else catName),
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        if (isOverdue) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                color = MaterialTheme.colorScheme.error,
                                                shape = MaterialTheme.shapes.extraSmall
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.overdue_warning),
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = if (accName.isNotBlank()) "$accName ${if (catName.isNotEmpty()) "• $catName" else ""}" else stringResource(R.string.unassigned_account),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (accName.isBlank()) MaterialTheme.colorScheme.error else LocalContentColor.current
                                    )
                                    if (nextDateStr.isNotEmpty()) {
                                        Text(
                                            text = "Próxima fecha: $nextDateStr",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Text(
                                    text = CurrencyFormatter.format(sch.amount, currency),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (sch.amount < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // 3 Action Buttons Row: Omitir, Editar y Asentar, Asentar
                            val customBorder = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // 1. Omitir Button
                                OutlinedButton(
                                    onClick = { onSkipScheduled(sch) },
                                    modifier = Modifier.weight(1f),
                                    border = customBorder,
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                ) {
                                    Icon(painter = painterResource(id = LucideIcons.SkipForward), contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(stringResource(R.string.action_skip), style = MaterialTheme.typography.labelSmall)
                                }

                                // 2. Editar y Asentar Button
                                OutlinedButton(
                                    onClick = { openEditAndPostModal(sch) },
                                    modifier = Modifier.weight(1.2f),
                                    border = customBorder,
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                ) {
                                    Icon(painter = painterResource(id = LucideIcons.Pencil), contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(stringResource(R.string.action_edit_and_post), style = MaterialTheme.typography.labelSmall)
                                }

                                // 3. Asentar Button
                                Button(
                                    onClick = {
                                        if (sch.account == 0) {
                                            openEditAndPostModal(sch)
                                        } else {
                                            onPostScheduled(sch)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    border = customBorder,
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                ) {
                                    Icon(painter = painterResource(id = LucideIcons.CircleCheck), contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(stringResource(R.string.action_post), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
