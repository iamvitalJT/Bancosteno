package com.iamvitaljt.bancosteno.ui.dashboard

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.data.model.*
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.iamvitaljt.bancosteno.ui.components.PreparingDataDialog
import com.iamvitaljt.bancosteno.ui.dashboard.tabs.*
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    data: HomeBankData,
    tabOrder: String,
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
    onSkipScheduled: (Scheduled) -> Unit,
    onPostScheduled: (Scheduled) -> Unit = {},
    onPostCustomScheduled: (Scheduled, Transaction) -> Unit = { _, _ -> }
) {
    val tabKeys = remember(tabOrder) {
        tabOrder.split(",").filter { it.isNotBlank() }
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
        "total_chart" to stringResource(R.string.tab_total_chart),
        "report" to stringResource(R.string.tab_report),
        "report_advanced" to stringResource(R.string.tab_report_advanced),
        "scheduled" to scheduledTabTitle,
        "future" to stringResource(R.string.tab_future),
        "reminders" to stringResource(R.string.tab_reminders)
    )

    val pagerState = rememberPagerState(pageCount = { tabKeys.size })
    val coroutineScope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }

    if (isRefreshing) {
        PreparingDataDialog()
    }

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
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = pagerState.currentPage,
            edgePadding = 8.dp
        ) {
            tabKeys.forEachIndexed { index, key ->
                Tab(
                    selected = pagerState.currentPage == index,
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(index)
                        }
                    },
                    text = { Text(tabLabels[key] ?: key) }
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = tabKeys.size,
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
                    onAddTransaction = onAddTransaction,
                    onEditTransaction = onEditTransaction,
                    onInheritTransaction = onInheritTransaction,
                    onDeleteTransaction = onDeleteTransaction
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
                    currency = data.currency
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
                "future" -> FutureTab(
                    transactions = data.transactions,
                    accounts = data.accounts,
                    categories = data.categories,
                    payees = data.payees,
                    currency = data.currency,
                    onEditTransaction = onEditTransaction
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
