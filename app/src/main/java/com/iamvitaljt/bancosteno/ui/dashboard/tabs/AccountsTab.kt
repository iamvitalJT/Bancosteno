package com.iamvitaljt.bancosteno.ui.dashboard.tabs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalFocusManager
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.Account
import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.data.model.Currency
import com.iamvitaljt.bancosteno.data.model.Payee
import com.iamvitaljt.bancosteno.data.model.Transaction
import com.iamvitaljt.bancosteno.domain.util.CurrencyFormatter
import com.iamvitaljt.bancosteno.domain.usecase.CalculateBalances
import com.iamvitaljt.bancosteno.domain.usecase.FilterTransactionsUseCase
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import com.iamvitaljt.bancosteno.domain.model.TransactionFilterState
import com.iamvitaljt.bancosteno.ui.dashboard.tabs.components.FilterModal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsTab(
    accounts: List<Account>,
    categories: List<Category>,
    payees: List<Payee>,
    transactions: List<Transaction>,
    currency: Currency,
    allowEditReconciled: Boolean = false,
    onAddTransaction: (defaultAccountKey: Int) -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onInheritTransaction: (Transaction) -> Unit,
    onDeleteTransaction: (key: Int) -> Unit
) {
    val focusManager = LocalFocusManager.current
    DisposableEffect(Unit) {
        onDispose {
            focusManager.clearFocus()
        }
    }

    var selectedAccountKey by remember { mutableStateOf<Int?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var filterState by remember { mutableStateOf(TransactionFilterState()) }
    var showFilterModal by remember { mutableStateOf(false) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }

    val activeAccount = remember(accounts, selectedAccountKey) {
        accounts.find { it.key == selectedAccountKey }
    }

    val runningBalances = remember(activeAccount, transactions) {
        CalculateBalances.calculateRunningBalances(activeAccount, transactions)
    }

    val filteredTransactions = remember(transactions, activeAccount, searchQuery, filterState, categories, payees) {
        FilterTransactionsUseCase.filter(
            transactions = transactions,
            activeAccount = activeAccount,
            quickSearchQuery = searchQuery,
            filterState = filterState,
            categories = categories,
            payees = payees
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        // Account Selector & Search Bar Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Account Dropdown
            var expandedAccountDropdown by remember { mutableStateOf(false) }
            val accountLabel = activeAccount?.name ?: stringResource(R.string.all_accounts)

            ExposedDropdownMenuBox(
                expanded = expandedAccountDropdown,
                onExpandedChange = { expandedAccountDropdown = !expandedAccountDropdown },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = accountLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.account)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedAccountDropdown) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = expandedAccountDropdown,
                    onDismissRequest = { expandedAccountDropdown = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.all_accounts)) },
                        onClick = {
                            selectedAccountKey = null
                            expandedAccountDropdown = false
                        }
                    )
                    accounts.forEach { acc ->
                        DropdownMenuItem(
                            text = { Text(acc.name) },
                            onClick = {
                                selectedAccountKey = acc.key
                                expandedAccountDropdown = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Search Query Box + Filter Button (Badge) + Broom Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(stringResource(R.string.search)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.weight(1f)
            )

            // Filter Modal Trigger Button with Badge Indicator
            OutlinedIconButton(onClick = { showFilterModal = true }) {
                if (filterState.isAnyFilterActive) {
                    BadgedBox(
                        badge = { Badge { Text("•") } }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_filter_funnel),
                            contentDescription = stringResource(R.string.filter_button),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_filter_funnel),
                        contentDescription = stringResource(R.string.filter_button),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Broom / Reset Button
            OutlinedIconButton(
                onClick = {
                    searchQuery = ""
                    filterState = TransactionFilterState()
                    selectedTransaction = null
                }
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_broom),
                    contentDescription = stringResource(R.string.clear_filters),
                    tint = Color.Unspecified,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Action Buttons Row: Add, Inherit, Edit, Delete
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ElevatedButton(onClick = { onAddTransaction(activeAccount?.key ?: 0) }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.add))
            }

            OutlinedButton(
                enabled = selectedTransaction != null,
                onClick = {
                    selectedTransaction?.let { onInheritTransaction(it) }
                }
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.inherit))
            }

            val isReconciled = selectedTransaction?.st == Transaction.STATUS_RECONCILED
            val canModifyReconciled = !isReconciled || allowEditReconciled

            OutlinedButton(
                enabled = selectedTransaction != null && canModifyReconciled,
                onClick = {
                    selectedTransaction?.let {
                        if (!isReconciled || allowEditReconciled) {
                            onEditTransaction(it)
                        }
                    }
                }
            ) {
                Icon(
                    imageVector = if (isReconciled && !allowEditReconciled) Icons.Default.Lock else Icons.Default.Edit,
                    contentDescription = stringResource(R.string.edit),
                    tint = if (selectedTransaction != null && canModifyReconciled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                )
            }

            OutlinedButton(
                enabled = selectedTransaction != null && canModifyReconciled,
                onClick = {
                    selectedTransaction?.let {
                        if (!isReconciled || allowEditReconciled) {
                            onDeleteTransaction(it.key)
                            selectedTransaction = null
                        }
                    }
                }
            ) {
                Icon(
                    imageVector = if (isReconciled && !allowEditReconciled) Icons.Default.Lock else Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete),
                    tint = if (selectedTransaction != null && canModifyReconciled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Transaction List with Running Balance Column
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filteredTransactions) { ope ->
                val isSelected = selectedTransaction?.key == ope.key
                val dateStr = RataDieConverter.fromRataDie(ope.date).toString()
                val payeeName = payees.find { it.key == ope.payee }?.name ?: ""
                val catObj = categories.find { it.key == ope.category }
                val catName = catObj?.getFormattedName(categories) ?: ""
                val accName = accounts.find { it.key == ope.account }?.name ?: ""
                val runningBal = runningBalances[ope.key] ?: 0.0

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedTransaction = if (isSelected) null else ope
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = dateStr, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = accName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (ope.hasReminder) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Text(
                                text = if (payeeName.isNotEmpty()) payeeName else (if (ope.memo.isNotEmpty()) ope.memo else catName),
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (catName.isNotEmpty()) {
                                Text(text = catName, style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = CurrencyFormatter.format(ope.amount, currency),
                                fontWeight = FontWeight.Bold,
                                color = if (ope.amount < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${stringResource(R.string.running_balance)}: ${CurrencyFormatter.format(runningBal, currency)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val statusIcon = when (ope.st) {
                                Transaction.STATUS_CLEARED -> stringResource(R.string.status_cleared)
                                Transaction.STATUS_RECONCILED -> stringResource(R.string.status_reconciled)
                                Transaction.STATUS_VOID -> stringResource(R.string.status_void)
                                else -> ""
                            }
                            if (statusIcon.isNotEmpty()) {
                                Text(text = statusIcon, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterModal) {
        FilterModal(
            initialState = filterState,
            categories = categories,
            payees = payees,
            transactions = transactions,
            onApplyFilter = { newFilter -> filterState = newFilter },
            onDismiss = { showFilterModal = false }
        )
    }
}
