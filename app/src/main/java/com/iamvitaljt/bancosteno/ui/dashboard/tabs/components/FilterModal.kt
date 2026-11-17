package com.iamvitaljt.bancosteno.ui.dashboard.tabs.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.Account
import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.data.model.Payee
import com.iamvitaljt.bancosteno.data.model.Transaction
import com.iamvitaljt.bancosteno.domain.model.TransactionFilterState
import com.iamvitaljt.bancosteno.ui.dashboard.tabs.components.filter_sections.*
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons

@Composable
fun FilterModal(
    initialState: TransactionFilterState,
    accounts: List<Account> = emptyList(),
    categories: List<Category>,
    payees: List<Payee>,
    transactions: List<Transaction>,
    onApplyFilter: (TransactionFilterState) -> Unit,
    onDismiss: () -> Unit
) {
    var localState by remember { mutableStateOf(initialState) }

    // Section collapse states
    var expandedAccount by remember { mutableStateOf(false) }
    var expandedDate by remember { mutableStateOf(true) }
    var expandedType by remember { mutableStateOf(false) }
    var expandedStatus by remember { mutableStateOf(false) }
    var expandedPayee by remember { mutableStateOf(false) }
    var expandedCategory by remember { mutableStateOf(false) }
    var expandedTag by remember { mutableStateOf(false) }
    var expandedAmount by remember { mutableStateOf(false) }
    var expandedText by remember { mutableStateOf(false) }

    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.filter_transactions_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Section 0: Cuenta
                FilterAccordionItem(
                    title = stringResource(R.string.filter_section_account),
                    isEnabled = localState.accountEnabled,
                    isIncludeMode = localState.accountIsInclude,
                    isExpanded = expandedAccount,
                    onEnabledChange = { localState = localState.copy(accountEnabled = it) },
                    onIncludeModeChange = { localState = localState.copy(accountIsInclude = it) },
                    onToggleExpand = { expandedAccount = !expandedAccount }
                ) {
                    AccountFilterSection(
                        state = localState,
                        accounts = accounts,
                        onStateChange = { localState = it }
                    )
                }

                // Section 1: Fecha
                FilterAccordionItem(
                    title = stringResource(R.string.filter_section_date),
                    isEnabled = localState.dateEnabled,
                    isIncludeMode = localState.dateIsInclude,
                    isExpanded = expandedDate,
                    onEnabledChange = { localState = localState.copy(dateEnabled = it) },
                    onIncludeModeChange = { localState = localState.copy(dateIsInclude = it) },
                    onToggleExpand = { expandedDate = !expandedDate }
                ) {
                    DateFilterSection(state = localState, onStateChange = { localState = it })
                }

                // Section 2: Tipo
                FilterAccordionItem(
                    title = stringResource(R.string.filter_section_type),
                    isEnabled = localState.typeEnabled,
                    isIncludeMode = localState.typeIsInclude,
                    isExpanded = expandedType,
                    onEnabledChange = { localState = localState.copy(typeEnabled = it) },
                    onIncludeModeChange = { localState = localState.copy(typeIsInclude = it) },
                    onToggleExpand = { expandedType = !expandedType }
                ) {
                    TypeFilterSection(state = localState, onStateChange = { localState = it })
                }

                // Section 3: Estado
                FilterAccordionItem(
                    title = stringResource(R.string.filter_section_status),
                    isEnabled = localState.statusEnabled,
                    isIncludeMode = localState.statusIsInclude,
                    isExpanded = expandedStatus,
                    onEnabledChange = { localState = localState.copy(statusEnabled = it) },
                    onIncludeModeChange = { localState = localState.copy(statusIsInclude = it) },
                    onToggleExpand = { expandedStatus = !expandedStatus }
                ) {
                    StatusFilterSection(state = localState, onStateChange = { localState = it })
                }

                // Section 4: Beneficiario
                FilterAccordionItem(
                    title = stringResource(R.string.filter_section_payee),
                    isEnabled = localState.payeeEnabled,
                    isIncludeMode = localState.payeeIsInclude,
                    isExpanded = expandedPayee,
                    onEnabledChange = { localState = localState.copy(payeeEnabled = it) },
                    onIncludeModeChange = { localState = localState.copy(payeeIsInclude = it) },
                    onToggleExpand = { expandedPayee = !expandedPayee }
                ) {
                    PayeeFilterSection(state = localState, payees = payees, onStateChange = { localState = it })
                }

                // Section 5: Categoría
                FilterAccordionItem(
                    title = stringResource(R.string.filter_section_category),
                    isEnabled = localState.categoryEnabled,
                    isIncludeMode = localState.categoryIsInclude,
                    isExpanded = expandedCategory,
                    onEnabledChange = { localState = localState.copy(categoryEnabled = it) },
                    onIncludeModeChange = { localState = localState.copy(categoryIsInclude = it) },
                    onToggleExpand = { expandedCategory = !expandedCategory }
                ) {
                    CategoryFilterSection(state = localState, categories = categories, onStateChange = { localState = it })
                }

                // Section 6: Etiqueta
                FilterAccordionItem(
                    title = stringResource(R.string.filter_section_tag),
                    isEnabled = localState.tagEnabled,
                    isIncludeMode = localState.tagIsInclude,
                    isExpanded = expandedTag,
                    onEnabledChange = { localState = localState.copy(tagEnabled = it) },
                    onIncludeModeChange = { localState = localState.copy(tagIsInclude = it) },
                    onToggleExpand = { expandedTag = !expandedTag }
                ) {
                    TagFilterSection(state = localState, transactions = transactions, onStateChange = { localState = it })
                }

                // Section 7: Importe
                FilterAccordionItem(
                    title = stringResource(R.string.filter_section_amount),
                    isEnabled = localState.amountEnabled,
                    isIncludeMode = localState.amountIsInclude,
                    isExpanded = expandedAmount,
                    onEnabledChange = { localState = localState.copy(amountEnabled = it) },
                    onIncludeModeChange = { localState = localState.copy(amountIsInclude = it) },
                    onToggleExpand = { expandedAmount = !expandedAmount }
                ) {
                    AmountFilterSection(state = localState, onStateChange = { localState = it })
                }

                // Section 8: Texto
                FilterAccordionItem(
                    title = stringResource(R.string.filter_section_text),
                    isEnabled = localState.textEnabled,
                    isIncludeMode = localState.textIsInclude,
                    isExpanded = expandedText,
                    onEnabledChange = { localState = localState.copy(textEnabled = it) },
                    onIncludeModeChange = { localState = localState.copy(textIsInclude = it) },
                    onToggleExpand = { expandedText = !expandedText }
                ) {
                    TextFilterSection(state = localState, onStateChange = { localState = it })
                }

                HorizontalDivider()

                // Section: Mostrar Siempre
                Text(
                    text = stringResource(R.string.filter_show_always),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable {
                        localState = localState.copy(showAlwaysReminders = !localState.showAlwaysReminders)
                    }
                ) {
                    Checkbox(
                        checked = localState.showAlwaysReminders,
                        onCheckedChange = { localState = localState.copy(showAlwaysReminders = it) }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(painter = painterResource(id = LucideIcons.Bell), contentDescription = null, tint = Color(0xFFFFC107))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.tab_reminders), style = MaterialTheme.typography.bodyMedium)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable {
                        localState = localState.copy(showAlwaysEmpty = !localState.showAlwaysEmpty)
                    }
                ) {
                    Checkbox(
                        checked = localState.showAlwaysEmpty,
                        onCheckedChange = { localState = localState.copy(showAlwaysEmpty = it) }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(painter = painterResource(id = LucideIcons.CircleOff), contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.filter_show_empty_cleared), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onApplyFilter(localState)
                onDismiss()
            }) {
                Text(stringResource(R.string.accept))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun FilterAccordionItem(
    title: String,
    isEnabled: Boolean,
    isIncludeMode: Boolean,
    isExpanded: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onIncludeModeChange: (Boolean) -> Unit,
    onToggleExpand: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isEnabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            // Header Row: Toggle Expand Icon + Title + Enabled Switch
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onToggleExpand, modifier = Modifier.size(28.dp)) {
                    Icon(
                        painter = painterResource(id = if (isExpanded) LucideIcons.ChevronDown else LucideIcons.ChevronRight),
                        contentDescription = null
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).clickable { onToggleExpand() }
                )
                Switch(
                    checked = isEnabled,
                    onCheckedChange = onEnabledChange
                )
            }

            // Expanded Details & Incluir/Excluir Radio Buttons
            if (isExpanded) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(enabled = isEnabled) { onIncludeModeChange(true) }
                    ) {
                        RadioButton(
                            selected = isIncludeMode,
                            onClick = { onIncludeModeChange(true) },
                            enabled = isEnabled
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.filter_mode_include), style = MaterialTheme.typography.labelMedium)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(enabled = isEnabled) { onIncludeModeChange(false) }
                    ) {
                        RadioButton(
                            selected = !isIncludeMode,
                            onClick = { onIncludeModeChange(false) },
                            enabled = isEnabled
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.filter_mode_exclude), style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                    content()
                }
            }
        }
    }
}
