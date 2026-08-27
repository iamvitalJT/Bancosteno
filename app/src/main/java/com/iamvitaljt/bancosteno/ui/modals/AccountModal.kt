package com.iamvitaljt.bancosteno.ui.modals

import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.Account

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountModal(
    accounts: List<Account>,
    onSaveAccount: (Account) -> Unit,
    onDeleteAccount: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var showForm by remember { mutableStateOf(false) }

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

    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.nav_accounts),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Box(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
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
                                modifier = Modifier.fillMaxWidth().menuAnchor()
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
                            items(accounts) { acc ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(text = acc.name, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "${acc.bank} ${if (acc.number.isNotEmpty()) "(${acc.number})" else ""}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { openForm(acc) }) {
                                                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit))
                                            }
                                            IconButton(onClick = { onDeleteAccount(acc.key) }) {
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
