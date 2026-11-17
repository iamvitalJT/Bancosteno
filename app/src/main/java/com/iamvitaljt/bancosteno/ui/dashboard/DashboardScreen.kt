package com.iamvitaljt.bancosteno.ui.dashboard

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.*
import com.iamvitaljt.bancosteno.domain.model.TransactionFilterState
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.iamvitaljt.bancosteno.ui.components.PreparingDataDialog
import com.iamvitaljt.bancosteno.ui.dashboard.tabs.*
import com.iamvitaljt.bancosteno.ui.theme.LucideIcons
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    data: HomeBankData,
    tabOrder: String,
    hiddenTabs: String = "",
    chartInterval: String,
    filterShowCleared: Boolean = true,
    filterShowReconciled: Boolean = true,
    filterShowToday: Boolean = true,
    filterGroupByMode: String = "type",
    filterIncludeReminders: Boolean = false,
    allowEditReconciled: Boolean = false,
    onRefreshData: suspend () -> Unit = {},
    onChartIntervalChange: (String) -> Unit,
    onFilterShowClearedChange: (Boolean) -> Unit = {},
    onFilterShowReconciledChange: (Boolean) -> Unit = {},
    onFilterShowTodayChange: (Boolean) -> Unit = {},
    onFilterGroupByModeChange: (String) -> Unit = {},
    onFilterIncludeRemindersChange: (Boolean) -> Unit = {},
    onAddTransaction: (defaultAccountKey: Int) -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onInheritTransaction: (Transaction) -> Unit,
    onDeleteTransaction: (key: Int) -> Unit,
    onSaveCategory: (Category) -> Unit = {},
    budgetMetadata: String = "",
    onUpdateBudgetVisual: (Int, String, Long) -> Unit = { _, _, _ -> },
    onSkipScheduled: (Scheduled) -> Unit,
    onPostScheduled: (Scheduled) -> Unit = {},
    onPostCustomScheduled: (Scheduled, Transaction) -> Unit = { _, _ -> }
) {
    val tabKeys = remember(tabOrder, hiddenTabs) {
        val hiddenSet = hiddenTabs.split(",").filter { it.isNotBlank() }.toSet()
        val visible = tabOrder.split(",").filter { it.isNotBlank() && !hiddenSet.contains(it) }
        if (visible.isEmpty()) listOf("accounts") else visible
    }

    val todayRata = remember { RataDieConverter.toRataDie(LocalDate.now()) }
    val overdueScheduledCount = remember(data.scheduled, todayRata) {
        data.scheduled.count { !it.isTemplate && it.nextdate != 0L && it.nextdate <= todayRata }
    }

    val scheduledTabTitle = if (overdueScheduledCount > 0) {
        "${stringResource(R.string.tab_scheduled)} ⚠️$overdueScheduledCount"
    } else {
        stringResource(R.string.tab_scheduled)
    }

    val tabLabels = mapOf(
        "accounts" to stringResource(R.string.tab_accounts),
        "budgets" to stringResource(R.string.tab_budgets),
        "total_chart" to stringResource(R.string.tab_total_chart),
        "report" to stringResource(R.string.tab_report),
        "report_advanced" to stringResource(R.string.tab_report_advanced),
        "scheduled" to scheduledTabTitle,
        "reminders" to stringResource(R.string.tab_reminders)
    )

    val pagerState = rememberPagerState(pageCount = { tabKeys.size })
    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }

    var lastActiveTabKey by remember { mutableStateOf<String?>(null) }
    var accountsExternalFilter by remember { mutableStateOf<TransactionFilterState?>(null) }
    var accountsExternalAccountKey by remember { mutableStateOf<Int?>(null) }
    var accountsFilterTrigger by remember { mutableIntStateOf(0) }

    // Keep track of active tab key
    LaunchedEffect(pagerState.currentPage, tabKeys) {
        val currentKey = tabKeys.getOrNull(pagerState.currentPage)
        if (currentKey != null) {
            lastActiveTabKey = currentKey
        }
    }

    // Safely re-align pager when tabKeys change (e.g. active tab was hidden)
    LaunchedEffect(tabKeys) {
        if (lastActiveTabKey != null && !tabKeys.contains(lastActiveTabKey)) {
            pagerState.scrollToPage(0)
            lastActiveTabKey = tabKeys.firstOrNull()
        } else if (pagerState.currentPage >= tabKeys.size) {
            val safePage = (tabKeys.size - 1).coerceAtLeast(0)
            pagerState.scrollToPage(safePage)
        }
    }

    val tabIcons: Map<String, Int> = mapOf(
        "accounts" to LucideIcons.FileChartColumn,
        "budgets" to LucideIcons.PiggyBank,
        "total_chart" to LucideIcons.ChartPie,
        "report" to LucideIcons.LayoutDashboard,
        "report_advanced" to LucideIcons.ChartNoAxesCombined,
        "scheduled" to LucideIcons.CalendarClock,
        "reminders" to LucideIcons.Handshake
    )

    val safeTabIndex = pagerState.currentPage.coerceIn(0, (tabKeys.size - 1).coerceAtLeast(0))

    if (isRefreshing) {
        PreparingDataDialog()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                windowInsets = WindowInsets(0, 0, 0, 0),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
            ) {
                tabKeys.forEachIndexed { index, key ->
                    val isSelected = safeTabIndex == index
                    val labelText = tabLabels[key] ?: key
                    val icon = tabIcons[key] ?: LucideIcons.Layers

                    val displayLabel = remember(labelText) {
                        if (labelText.contains(" ")) labelText.replace(" ", "\n") else labelText
                    }

                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            coroutineScope.launch {
                                pagerState.scrollToPage(index)
                            }
                        },
                        icon = {
                            if (key == "scheduled" && overdueScheduledCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge {
                                            Text("$overdueScheduledCount")
                                        }
                                    }
                                ) {
                                    Icon(
                                        painter = painterResource(id = icon),
                                        contentDescription = labelText
                                    )
                                }
                            } else {
                                Icon(
                                    painter = painterResource(id = icon),
                                    contentDescription = labelText
                                )
                            }
                        },
                        label = {
                            Text(
                                text = displayLabel,
                                maxLines = 2,
                                softWrap = true,
                                textAlign = TextAlign.Center,
                                lineHeight = 11.sp,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        alwaysShowLabel = false
                    )
                }
            }
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                coroutineScope.launch {
                    isRefreshing = true
                    delay(600)
                    onRefreshData()
                    isRefreshing = false
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                beyondViewportPageCount = (tabKeys.size - 1).coerceAtLeast(0),
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (tabKeys.getOrNull(page)) {
                    "accounts" -> AccountsTab(
                        accounts = data.accounts,
                        categories = data.categories,
                        payees = data.payees,
                        transactions = data.transactions,
                        currency = data.currency,
                        allowEditReconciled = allowEditReconciled,
                        externalFilterState = accountsExternalFilter,
                        externalAccountKey = accountsExternalAccountKey,
                        filterTrigger = accountsFilterTrigger,
                        onAddTransaction = onAddTransaction,
                        onEditTransaction = onEditTransaction,
                        onInheritTransaction = onInheritTransaction,
                        onDeleteTransaction = onDeleteTransaction
                    )
                    "budgets" -> BudgetsTab(
                        categories = data.categories,
                        transactions = data.transactions,
                        currency = data.currency,
                        budgetMetadata = budgetMetadata,
                        onSaveCategory = onSaveCategory,
                        onUpdateBudgetVisual = onUpdateBudgetVisual
                    )
                    "total_chart" -> TotalChartTab(
                        categories = data.categories,
                        payees = data.payees,
                        accounts = data.accounts,
                        transactions = data.transactions,
                        currency = data.currency,
                        selectedInterval = chartInterval,
                        includeReminders = filterIncludeReminders,
                        onIntervalChange = onChartIntervalChange,
                        onIncludeRemindersChange = onFilterIncludeRemindersChange
                    )
                    "report" -> ReportTab(
                        transactions = data.transactions,
                        accounts = data.accounts,
                        currency = data.currency,
                        showCleared = filterShowCleared,
                        showReconciled = filterShowReconciled,
                        showToday = filterShowToday,
                        groupByMode = filterGroupByMode,
                        includeReminders = filterIncludeReminders,
                        onShowClearedChange = onFilterShowClearedChange,
                        onShowReconciledChange = onFilterShowReconciledChange,
                        onShowTodayChange = onFilterShowTodayChange,
                        onGroupByModeChange = onFilterGroupByModeChange,
                        onIncludeRemindersChange = onFilterIncludeRemindersChange
                    )
                    "report_advanced" -> AdvancedReportTab(
                        transactions = data.transactions,
                        accounts = data.accounts,
                        categories = data.categories,
                        payees = data.payees,
                        currency = data.currency,
                        onNavigateToTransactions = { filterState, accountKey ->
                            accountsExternalFilter = filterState
                            accountsExternalAccountKey = accountKey
                            accountsFilterTrigger++
                            val accIndex = tabKeys.indexOf("accounts")
                            if (accIndex >= 0) {
                                coroutineScope.launch {
                                    pagerState.scrollToPage(accIndex)
                                }
                            }
                        }
                    )
                    "scheduled" -> ScheduledTab(
                        scheduledItems = data.scheduled,
                        accounts = data.accounts,
                        categories = data.categories,
                        payees = data.payees,
                        currency = data.currency,
                        onSkipScheduled = onSkipScheduled,
                        onPostScheduled = onPostScheduled,
                        onPostCustomScheduled = onPostCustomScheduled
                    )
                    "reminders" -> RemindersTab(
                        transactions = data.transactions,
                        accounts = data.accounts,
                        categories = data.categories,
                        payees = data.payees,
                        currency = data.currency,
                        onEditTransaction = onEditTransaction
                    )
                    else -> AccountsTab(
                        accounts = data.accounts,
                        categories = data.categories,
                        payees = data.payees,
                        transactions = data.transactions,
                        currency = data.currency,
                        allowEditReconciled = allowEditReconciled,
                        externalFilterState = accountsExternalFilter,
                        externalAccountKey = accountsExternalAccountKey,
                        filterTrigger = accountsFilterTrigger,
                        onAddTransaction = onAddTransaction,
                        onEditTransaction = onEditTransaction,
                        onInheritTransaction = onInheritTransaction,
                        onDeleteTransaction = onDeleteTransaction
                    )
                }
            }
        }
    }
}
