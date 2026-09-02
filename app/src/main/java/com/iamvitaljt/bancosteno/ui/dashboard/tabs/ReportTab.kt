package com.iamvitaljt.bancosteno.ui.dashboard.tabs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.Account
import com.iamvitaljt.bancosteno.data.model.Currency
import com.iamvitaljt.bancosteno.data.model.Transaction
import com.iamvitaljt.bancosteno.domain.usecase.CalculateBalances
import com.iamvitaljt.bancosteno.domain.util.CurrencyFormatter

@Composable
fun ReportTab(
    transactions: List<Transaction>,
    accounts: List<Account>,
    currency: Currency,
    showCleared: Boolean = true,
    showReconciled: Boolean = true,
    showToday: Boolean = true,
    groupByMode: String = "type",
    includeReminders: Boolean = false,
    onShowClearedChange: (Boolean) -> Unit = {},
    onShowReconciledChange: (Boolean) -> Unit = {},
    onShowTodayChange: (Boolean) -> Unit = {},
    onGroupByModeChange: (String) -> Unit = {},
    onIncludeRemindersChange: (Boolean) -> Unit = {}
) {
    var showFilterModal by remember { mutableStateOf(false) }
    var totalGeneralViewMode by remember { mutableStateOf("today") } // "today", "cleared", "reconciled"
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }

    // Total General Balance across all accounts depending on general view mode filter
    val totalGeneralBalance = remember(accounts, transactions, includeReminders, totalGeneralViewMode) {
        accounts.sumOf { acc ->
            when (totalGeneralViewMode) {
                "cleared" -> CalculateBalances.calculateAccountClearedBalance(acc, transactions, includeReminders)
                "reconciled" -> CalculateBalances.calculateAccountReconciledBalance(acc, transactions, includeReminders)
                else -> CalculateBalances.calculateAccountCurrentBalance(acc, transactions, includeReminders)
            }
        }
    }

    // Helper for Account Type String
    @Composable
    fun getAccountTypeName(type: Int): String {
        return when (type) {
            Account.TYPE_BANK -> stringResource(R.string.type_bank)
            Account.TYPE_CASH -> stringResource(R.string.type_cash)
            Account.TYPE_ASSET -> stringResource(R.string.type_asset)
            Account.TYPE_CREDIT_CARD -> stringResource(R.string.type_credit_card)
            Account.TYPE_LIABILITY -> stringResource(R.string.type_liability)
            else -> stringResource(R.string.type_bank)
        }
    }

    // Grouping Accounts by Mode ("type" or "institution")
    val groupedAccounts = remember(accounts, groupByMode) {
        if (groupByMode == "institution") {
            accounts.groupBy { if (it.bank.isNotBlank()) it.bank else "no_institution" }
        } else {
            accounts.groupBy { it.type.toString() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        // Top Action Bar: Title & Filter Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.tab_report),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            OutlinedButton(
                onClick = { showFilterModal = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.filter_button))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Total General Balance Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val generalViewModeLabel = when (totalGeneralViewMode) {
                    "cleared" -> stringResource(R.string.filter_view_cleared)
                    "reconciled" -> stringResource(R.string.filter_view_reconciled)
                    else -> stringResource(R.string.filter_view_today)
                }

                Text(
                    text = "Total General $generalViewModeLabel",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = CurrencyFormatter.format(totalGeneralBalance, currency),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (totalGeneralBalance >= 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.error
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Collapsible Group List
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(groupedAccounts.keys.toList()) { groupKey ->
                val groupAccountList = groupedAccounts[groupKey] ?: emptyList()
                val isExpanded = expandedGroups[groupKey] ?: true

                val groupTitle = if (groupByMode == "institution") {
                    if (groupKey == "no_institution") stringResource(R.string.no_institution) else groupKey
                } else {
                    getAccountTypeName(groupKey.toIntOrNull() ?: Account.TYPE_BANK)
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        // Group Card Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedGroups[groupKey] = !isExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.ChevronRight,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = groupTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Collapsible Group Accounts Content
                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                groupAccountList.forEach { acc ->
                                    val clearedBal = remember(acc, transactions, includeReminders) {
                                        CalculateBalances.calculateAccountClearedBalance(acc, transactions, includeReminders)
                                    }
                                    val reconciledBal = remember(acc, transactions, includeReminders) {
                                        CalculateBalances.calculateAccountReconciledBalance(acc, transactions, includeReminders)
                                    }
                                    val currentBal = remember(acc, transactions, includeReminders) {
                                        CalculateBalances.calculateAccountCurrentBalance(acc, transactions, includeReminders)
                                    }

                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = acc.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (acc.number.isNotBlank()) {
                                                    Text(
                                                        text = acc.number,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(6.dp))

                                            if (showCleared) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.status_cleared),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = CurrencyFormatter.format(clearedBal, currency),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (clearedBal >= 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }

                                            if (showReconciled) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.status_reconciled),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = CurrencyFormatter.format(reconciledBal, currency),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (reconciledBal >= 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }

                                            if (showToday) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.filter_view_today),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = CurrencyFormatter.format(currentBal, currency),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (currentBal >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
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
        }
    }

    // Filter Options Modal Dialog
    if (showFilterModal) {
        AlertDialog(
            properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
            onDismissRequest = { showFilterModal = false },
            title = {
                Text(
                    text = stringResource(R.string.filter_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Radio Group: Visualizar Total general:
                    Text(
                        text = stringResource(R.string.filter_view_general),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { totalGeneralViewMode = "cleared" }
                    ) {
                        RadioButton(
                            selected = totalGeneralViewMode == "cleared",
                            onClick = { totalGeneralViewMode = "cleared" }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.filter_view_cleared))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { totalGeneralViewMode = "reconciled" }
                    ) {
                        RadioButton(
                            selected = totalGeneralViewMode == "reconciled",
                            onClick = { totalGeneralViewMode = "reconciled" }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.filter_view_reconciled))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { totalGeneralViewMode = "today" }
                    ) {
                        RadioButton(
                            selected = totalGeneralViewMode == "today",
                            onClick = { totalGeneralViewMode = "today" }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.filter_view_today))
                    }

                    HorizontalDivider()

                    // 2. Checkbox: Incluir Recordar 🔔
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = includeReminders,
                            onCheckedChange = onIncludeRemindersChange
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = Color(0xFFFFC107)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.filter_include_reminders))
                    }

                    HorizontalDivider()

                    // 3. Radio Group: Ordenar por:
                    Text(
                        text = stringResource(R.string.filter_order_by),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onGroupByModeChange("type") }
                    ) {
                        RadioButton(
                            selected = groupByMode == "type",
                            onClick = { onGroupByModeChange("type") }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.filter_by_type))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onGroupByModeChange("institution") }
                    ) {
                        RadioButton(
                            selected = groupByMode == "institution",
                            onClick = { onGroupByModeChange("institution") }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.filter_by_institution))
                    }

                    HorizontalDivider()

                    // 4. Section: Visualizar cuentas:
                    Text(
                        text = stringResource(R.string.filter_view_accounts),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Checkbox 1: Visualizar Liquidados
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = showCleared,
                            onCheckedChange = onShowClearedChange
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.filter_show_cleared))
                    }

                    // Checkbox 2: Visualizar Conciliados
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = showReconciled,
                            onCheckedChange = onShowReconciledChange
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.filter_show_reconciled))
                    }

                    // Checkbox 3: Visualizar Hoy
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = showToday,
                            onCheckedChange = onShowTodayChange
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.filter_show_today))
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showFilterModal = false }) {
                    Text(text = stringResource(R.string.accept))
                }
            }
        )
    }
}
