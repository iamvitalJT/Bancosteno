package com.iamvitaljt.bancosteno.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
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
import com.iamvitaljt.bancosteno.data.model.Account
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountModal(
    accounts: List<Account>,
    onSaveAccount: (Account) -> Unit,
    onDeleteAccount: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(),
        title = {
            Text(
                text = stringResource(R.string.nav_accounts),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            AccountManagementContent(
                accounts = accounts,
                onSaveAccount = onSaveAccount,
                onDeleteAccount = onDeleteAccount,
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
fun AccountManagementContent(
    accounts: List<Account>,
    onSaveAccount: (Account) -> Unit,
    onDeleteAccount: (Int) -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
    closeFormTrigger: Int = 0,
    onFormOpenChanged: (Boolean) -> Unit = {}
) {
    var selectedAccount by remember { mutableStateOf<Account?>(null) }
    var sortMode by remember { mutableStateOf(0) } // 0 = original, 1 = A-Z, 2 = Z-A
    var editingAccount by remember { mutableStateOf<Account?>(null) }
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
    var type by remember { mutableStateOf(Account.TYPE_BANK) }
    var initial by remember { mutableStateOf("0.0") }
    var bank by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }

    fun openForm(acc: Account?) {
        editingAccount = acc
        name = acc?.name ?: ""
        type = acc?.type ?: Account.TYPE_BANK
        initial = acc?.initial?.toString() ?: "0.0"
        bank = acc?.bank ?: ""
        number = acc?.number ?: ""
        showForm = true
    }

    val sortedAccounts = remember(accounts, sortMode) {
        when (sortMode) {
            1 -> accounts.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            2 -> accounts.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.name })
            else -> accounts
        }
    }

    Box(modifier = modifier) {
                if (showForm) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(stringResource(R.string.account_name)) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        var expandedType by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = expandedType,
                            onExpandedChange = { expandedType = !expandedType }
                        ) {
                            val typeLabel = when (type) {
                                Account.TYPE_BANK -> stringResource(R.string.type_bank)
                                Account.TYPE_CASH -> stringResource(R.string.type_cash)
                                Account.TYPE_ASSET -> stringResource(R.string.type_asset)
                                Account.TYPE_CREDIT_CARD -> stringResource(R.string.type_credit_card)
                                Account.TYPE_LIABILITY -> stringResource(R.string.type_liability)
                                else -> stringResource(R.string.type_bank)
                            }
                            OutlinedTextField(
                                value = typeLabel,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.account_type)) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedType) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = expandedType,
                                onDismissRequest = { expandedType = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.type_bank)) },
                                    onClick = { type = Account.TYPE_BANK; expandedType = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.type_cash)) },
                                    onClick = { type = Account.TYPE_CASH; expandedType = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.type_asset)) },
                                    onClick = { type = Account.TYPE_ASSET; expandedType = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.type_credit_card)) },
                                    onClick = { type = Account.TYPE_CREDIT_CARD; expandedType = false }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.type_liability)) },
                                    onClick = { type = Account.TYPE_LIABILITY; expandedType = false }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = initial,
                            onValueChange = { initial = it },
                            label = { Text(stringResource(R.string.account_initial_balance)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = bank,
                            onValueChange = { bank = it },
                            label = { Text(stringResource(R.string.account_bank)) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = number,
                            onValueChange = { number = it },
                            label = { Text(stringResource(R.string.account_number)) },
                            modifier = Modifier.fillMaxWidth()
                        )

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
                                    val acc = Account(
                                        key = editingAccount?.key ?: 0,
                                        name = name.trim(),
                                        type = type,
                                        initial = initial.toDoubleOrNull() ?: 0.0,
                                        bank = bank.trim(),
                                        number = number.trim()
                                    )
                                    onSaveAccount(acc)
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
                                enabled = selectedAccount != null,
                                onClick = { openForm(selectedAccount) },
                                modifier = Modifier.size(40.dp),
                                border = buttonBorder
                            ) {
                                Icon(painter = painterResource(id = LucideIcons.Pencil), contentDescription = stringResource(R.string.edit), modifier = Modifier.size(20.dp))
                            }
                            OutlinedIconButton(
                                enabled = selectedAccount != null,
                                onClick = {
                                    selectedAccount?.let { onDeleteAccount(it.key) }
                                    selectedAccount = null
                                },
                                modifier = Modifier.size(40.dp),
                                border = buttonBorder
                            ) {
                                Icon(
                                    painter = painterResource(id = LucideIcons.Trash),
                                    contentDescription = stringResource(R.string.delete),
                                    tint = if (selectedAccount != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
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

                        if (selectedAccount == null) {
                            Text(
                                text = stringResource(R.string.select_account_prompt),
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
                            items(sortedAccounts) { acc ->
                                val isSelected = selectedAccount?.key == acc.key
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedAccount = if (isSelected) null else acc
                                        },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                        Text(
                                            text = acc.name,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (acc.bank.isNotEmpty() || acc.number.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${acc.bank} ${if (acc.number.isNotEmpty()) "(${acc.number})" else ""}".trim(),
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
