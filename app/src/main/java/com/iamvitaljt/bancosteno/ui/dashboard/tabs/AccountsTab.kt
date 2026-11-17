package com.iamvitaljt.bancosteno.ui.dashboard.tabs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalFocusManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsTab(
    accounts: List<Account>,
    categories: List<Category>,
    payees: List<Payee>,
    transactions: List<Transaction>,
    currency: Currency,
    allowEditReconciled: Boolean = false,
    externalFilterState: TransactionFilterState? = null,
    externalAccountKey: Int? = null,
    filterTrigger: Int = 0,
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
    var selectedTransactionKey by remember { mutableStateOf<Int?>(null) }

    val incomeColor = if (isSystemInDarkTheme()) Color(0xFF4CAF50) else Color(0xFF2E7D32)
    val expenseColor = if (isSystemInDarkTheme()) Color(0xFFEF5350) else Color(0xFFD32F2F)

    LaunchedEffect(filterTrigger) {
        if (filterTrigger > 0) {
            val baseState = externalFilterState ?: TransactionFilterState()
            filterState = if (externalAccountKey != null) {
                baseState.copy(
                    accountEnabled = true,
                    accountIsInclude = true,
                    selectedAccountIds = setOf(externalAccountKey)
                )
            } else {
                baseState
            }
            selectedAccountKey = externalAccountKey
            searchQuery = ""
            selectedTransactionKey = null
        }
    }

    val selectedTransaction = remember(selectedTransactionKey, transactions) {
        transactions.find { it.key == selectedTransactionKey }
    }

    val activeAccount = remember(accounts, selectedAccountKey, filterState.accountEnabled, filterState.selectedAccountIds) {
        if (selectedAccountKey != null) {
            accounts.find { it.key == selectedAccountKey }
        } else if (filterState.accountEnabled && filterState.selectedAccountIds.size == 1) {
            accounts.find { it.key == filterState.selectedAccountIds.first() }
        } else {
            null
        }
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

    var reorderedTransactions by remember(filteredTransactions) { mutableStateOf(filteredTransactions) }
    LaunchedEffect(filteredTransactions) {
        reorderedTransactions = filteredTransactions
    }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var upBlocked by remember { mutableStateOf(false) }
    var downBlocked by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                focusManager.clearFocus()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 0.dp)
        ) {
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
                leadingIcon = { Icon(painter = painterResource(id = LucideIcons.Search), contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                painter = painterResource(id = LucideIcons.X),
                                contentDescription = stringResource(R.string.clear_search)
                            )
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            )

            // Filter Modal Trigger Button with Badge Indicator
            OutlinedIconButton(onClick = { showFilterModal = true }) {
                if (filterState.isAnyFilterActive) {
                    BadgedBox(
                        badge = { Badge { Text("•") } }
                    ) {
                        Icon(
                            painter = painterResource(id = LucideIcons.Filter),
                            contentDescription = stringResource(R.string.filter_button),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    Icon(
                        painter = painterResource(id = LucideIcons.Filter),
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
                    selectedTransactionKey = null
                }
            ) {
                Icon(
                    painter = painterResource(id = LucideIcons.BrushCleaning),
                    contentDescription = stringResource(R.string.clear_filters),
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Action Buttons Row: Inherit, Edit, Delete (all with icon + text), plus ArrowUp and ArrowDown (icons only)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isReconciled = selectedTransaction?.st == Transaction.STATUS_RECONCILED
            val canModifyReconciled = !isReconciled || allowEditReconciled

            val buttonBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            OutlinedButton(
                enabled = selectedTransaction != null,
                onClick = { selectedTransaction?.let { onInheritTransaction(it) } },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                border = buttonBorder
            ) {
                Icon(painter = painterResource(id = LucideIcons.Copy), contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.inherit), maxLines = 1, style = MaterialTheme.typography.labelMedium)
            }

            OutlinedButton(
                enabled = selectedTransaction != null && canModifyReconciled,
                onClick = {
                    selectedTransaction?.let {
                        if (!isReconciled || allowEditReconciled) {
                            onEditTransaction(it)
                        }
                    }
                },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                border = buttonBorder
            ) {
                Icon(
                    painter = painterResource(id = if (isReconciled && !allowEditReconciled) LucideIcons.Lock else LucideIcons.Pencil),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.edit), maxLines = 1, style = MaterialTheme.typography.labelMedium)
            }

            OutlinedButton(
                enabled = selectedTransaction != null && canModifyReconciled,
                onClick = {
                    selectedTransaction?.let {
                        if (!isReconciled || allowEditReconciled) {
                            onDeleteTransaction(it.key)
                            selectedTransactionKey = null
                        }
                    }
                },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                border = buttonBorder,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(
                    painter = painterResource(id = if (isReconciled && !allowEditReconciled) LucideIcons.Lock else LucideIcons.Trash),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (selectedTransaction != null && canModifyReconciled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.delete), maxLines = 1, style = MaterialTheme.typography.labelMedium)
            }

            // Arrow Up Button (moves transaction up 1 spot)
            OutlinedIconButton(
                enabled = selectedTransaction != null,
                onClick = {
                    val idx = reorderedTransactions.indexOfFirst { it.key == selectedTransactionKey }
                    if (idx > 0) {
                        val targetIdx = idx - 1
                        val list = reorderedTransactions.toMutableList()
                        val temp = list[idx]
                        list[idx] = list[targetIdx]
                        list[targetIdx] = temp
                        reorderedTransactions = list

                        // Only scroll up if targetIdx is no longer visible at the top of the screen
                        val visibleItems = listState.layoutInfo.visibleItemsInfo
                        val targetItemInfo = visibleItems.find { it.index == targetIdx }
                        val isTargetVisible = targetItemInfo != null && (targetItemInfo.offset + targetItemInfo.size > listState.layoutInfo.viewportStartOffset + 24)
                        if (!isTargetVisible && !(targetIdx == 0 && listState.firstVisibleItemIndex == 0)) {
                            coroutineScope.launch {
                                listState.animateScrollToItem(targetIdx)
                            }
                        }
                    } else {
                        upBlocked = true
                        coroutineScope.launch {
                            delay(600)
                            upBlocked = false
                        }
                    }
                },
                modifier = Modifier.size(40.dp),
                border = buttonBorder
            ) {
                Icon(
                    painter = painterResource(id = if (upBlocked) LucideIcons.X else LucideIcons.ArrowUp),
                    contentDescription = "Subir orden",
                    tint = if (upBlocked) MaterialTheme.colorScheme.error else if (selectedTransaction != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                    modifier = Modifier.size(20.dp)
                )
            }

            // Arrow Down Button (moves transaction down 1 spot)
            OutlinedIconButton(
                enabled = selectedTransaction != null,
                onClick = {
                    val idx = reorderedTransactions.indexOfFirst { it.key == selectedTransactionKey }
                    if (idx in 0 until reorderedTransactions.lastIndex) {
                        val targetIdx = idx + 1
                        val list = reorderedTransactions.toMutableList()
                        val temp = list[idx]
                        list[idx] = list[targetIdx]
                        list[targetIdx] = temp
                        reorderedTransactions = list

                        // Only scroll down if targetIdx is no longer visible on screen
                        val visibleItems = listState.layoutInfo.visibleItemsInfo
                        val isTargetVisible = visibleItems.any {
                            it.index == targetIdx && (it.offset + it.size) <= listState.layoutInfo.viewportEndOffset
                        }
                        if (!isTargetVisible) {
                            coroutineScope.launch {
                                listState.animateScrollToItem(targetIdx)
                            }
                        }
                    } else {
                        downBlocked = true
                        coroutineScope.launch {
                            delay(600)
                            downBlocked = false
                        }
                    }
                },
                modifier = Modifier.size(40.dp),
                border = buttonBorder
            ) {
                Icon(
                    painter = painterResource(id = if (downBlocked) LucideIcons.X else LucideIcons.ArrowDown),
                    contentDescription = "Bajar orden",
                    tint = if (downBlocked) MaterialTheme.colorScheme.error else if (selectedTransaction != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Transaction List with Running Balance Column
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 76.dp)
        ) {
            items(reorderedTransactions, key = { it.key }) { ope ->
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
                        .animateItem(
                            placementSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessLow
                            )
                        )
                        .clickable {
                            if (isSelected) {
                                selectedTransactionKey = null
                            } else {
                                selectedTransactionKey = ope.key
                                val currentIdx = reorderedTransactions.indexOfFirst { it.key == ope.key }
                                if (currentIdx >= 0) {
                                    coroutineScope.launch {
                                        val visible = listState.layoutInfo.visibleItemsInfo
                                        val isFullyVisible = visible.any { it.index == currentIdx && it.offset >= 0 && (it.offset + it.size) <= listState.layoutInfo.viewportEndOffset }
                                        if (!isFullyVisible) {
                                            listState.animateScrollToItem(currentIdx)
                                        }
                                    }
                                }
                            }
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
                                    Icon(painter = painterResource(id = LucideIcons.Bell), contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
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
                                color = if (ope.amount < 0) expenseColor else incomeColor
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

        AnimatedVisibility(
            visible = listState.firstVisibleItemIndex > 2,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 16.dp)
        ) {
            FloatingActionButton(
                onClick = {
                    coroutineScope.launch {
                        listState.animateScrollToItem(0)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                shape = CircleShape,
                modifier = Modifier
                    .size(54.dp)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
            ) {
                Icon(
                    painter = painterResource(id = LucideIcons.CircleChevronsUp),
                    contentDescription = stringResource(R.string.scroll_to_top),
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        val isAtTop = remember {
            derivedStateOf {
                listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
            }
        }

        ExtendedFloatingActionButton(
            onClick = { onAddTransaction(activeAccount?.key ?: 0) },
            icon = { Icon(painter = painterResource(id = LucideIcons.Plus), contentDescription = null) },
            text = { Text(stringResource(R.string.add)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = if (isAtTop.value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
            contentColor = if (isAtTop.value) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
        )
}

    if (showFilterModal) {
        FilterModal(
            initialState = filterState,
            accounts = accounts,
            categories = categories,
            payees = payees,
            transactions = transactions,
            onApplyFilter = { newFilter -> filterState = newFilter },
            onDismiss = { showFilterModal = false }
        )
    }
}
