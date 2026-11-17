package com.iamvitaljt.bancosteno.domain.usecase

import com.iamvitaljt.bancosteno.data.model.Account
import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.data.model.Payee
import com.iamvitaljt.bancosteno.data.model.Transaction
import com.iamvitaljt.bancosteno.domain.model.DateIntervalType
import com.iamvitaljt.bancosteno.domain.model.TransactionFilterState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

object FilterTransactionsUseCase {

    fun calculateDateRange(
        interval: DateIntervalType,
        customFrom: LocalDate?,
        customTo: LocalDate?,
        today: LocalDate = LocalDate.now()
    ): Pair<Long, Long> {
        return when (interval) {
            DateIntervalType.ALL -> 0L to Long.MAX_VALUE
            DateIntervalType.TODAY -> {
                val r = RataDieConverter.toRataDie(today)
                r to r
            }
            DateIntervalType.YESTERDAY -> {
                val r = RataDieConverter.toRataDie(today.minusDays(1))
                r to r
            }
            DateIntervalType.THIS_WEEK -> {
                val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val end = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
                RataDieConverter.toRataDie(start) to RataDieConverter.toRataDie(end)
            }
            DateIntervalType.THIS_FORTNIGHT -> {
                val (start, end) = if (today.dayOfMonth <= 15) {
                    today.withDayOfMonth(1) to today.withDayOfMonth(15)
                } else {
                    today.withDayOfMonth(16) to today.with(TemporalAdjusters.lastDayOfMonth())
                }
                RataDieConverter.toRataDie(start) to RataDieConverter.toRataDie(end)
            }
            DateIntervalType.THIS_MONTH -> {
                val start = today.withDayOfMonth(1)
                val end = today.with(TemporalAdjusters.lastDayOfMonth())
                RataDieConverter.toRataDie(start) to RataDieConverter.toRataDie(end)
            }
            DateIntervalType.THIS_QUARTER -> {
                val qStartMonth = ((today.monthValue - 1) / 3) * 3 + 1
                val start = LocalDate.of(today.year, qStartMonth, 1)
                val end = start.plusMonths(2).with(TemporalAdjusters.lastDayOfMonth())
                RataDieConverter.toRataDie(start) to RataDieConverter.toRataDie(end)
            }
            DateIntervalType.THIS_SEMESTER -> {
                val sStartMonth = if (today.monthValue <= 6) 1 else 7
                val start = LocalDate.of(today.year, sStartMonth, 1)
                val end = start.plusMonths(5).with(TemporalAdjusters.lastDayOfMonth())
                RataDieConverter.toRataDie(start) to RataDieConverter.toRataDie(end)
            }
            DateIntervalType.THIS_YEAR -> {
                val start = LocalDate.of(today.year, 1, 1)
                val end = LocalDate.of(today.year, 12, 31)
                RataDieConverter.toRataDie(start) to RataDieConverter.toRataDie(end)
            }
            DateIntervalType.LAST_WEEK -> {
                val lastW = today.minusWeeks(1)
                val start = lastW.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val end = lastW.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
                RataDieConverter.toRataDie(start) to RataDieConverter.toRataDie(end)
            }
            DateIntervalType.LAST_FORTNIGHT -> {
                val start = today.minusDays(15)
                RataDieConverter.toRataDie(start) to Long.MAX_VALUE
            }
            DateIntervalType.LAST_MONTH -> {
                val lastM = today.minusMonths(1)
                val start = lastM.withDayOfMonth(1)
                val end = lastM.with(TemporalAdjusters.lastDayOfMonth())
                RataDieConverter.toRataDie(start) to RataDieConverter.toRataDie(end)
            }
            DateIntervalType.LAST_QUARTER -> {
                val lastQ = today.minusMonths(3)
                val qStartMonth = ((lastQ.monthValue - 1) / 3) * 3 + 1
                val start = LocalDate.of(lastQ.year, qStartMonth, 1)
                val end = start.plusMonths(2).with(TemporalAdjusters.lastDayOfMonth())
                RataDieConverter.toRataDie(start) to RataDieConverter.toRataDie(end)
            }
            DateIntervalType.LAST_SEMESTER -> {
                val lastS = today.minusMonths(6)
                val sStartMonth = if (lastS.monthValue <= 6) 1 else 7
                val start = LocalDate.of(lastS.year, sStartMonth, 1)
                val end = start.plusMonths(5).with(TemporalAdjusters.lastDayOfMonth())
                RataDieConverter.toRataDie(start) to RataDieConverter.toRataDie(end)
            }
            DateIntervalType.LAST_YEAR -> {
                val start = LocalDate.of(today.year - 1, 1, 1)
                val end = LocalDate.of(today.year - 1, 12, 31)
                RataDieConverter.toRataDie(start) to RataDieConverter.toRataDie(end)
            }
            DateIntervalType.CUSTOM -> {
                val startR = customFrom?.let { RataDieConverter.toRataDie(it) } ?: 0L
                val endR = customTo?.let { RataDieConverter.toRataDie(it) } ?: Long.MAX_VALUE
                startR to endR
            }
        }
    }

    fun filter(
        transactions: List<Transaction>,
        activeAccount: Account?,
        quickSearchQuery: String,
        filterState: TransactionFilterState,
        categories: List<Category>,
        payees: List<Payee>
    ): List<Transaction> {
        val (dateMin, dateMax) = if (filterState.dateEnabled) {
            calculateDateRange(filterState.dateInterval, filterState.customDateFrom, filterState.customDateTo)
        } else {
            0L to Long.MAX_VALUE
        }

        return transactions.filter { ope ->
            // Account Scope
            if (activeAccount != null && ope.account != activeAccount.key) {
                return@filter false
            }

            if (filterState.accountEnabled && filterState.selectedAccountIds.isNotEmpty()) {
                val matches = ope.account in filterState.selectedAccountIds
                val pass = if (filterState.accountIsInclude) matches else !matches
                if (!pass) return@filter false
            }

            // Exception: Mostrar Siempre
            val isAlwaysReminder = filterState.showAlwaysReminders && ope.hasReminder
            val isAlwaysEmpty = filterState.showAlwaysEmpty && ope.st == Transaction.STATUS_VOID
            if (isAlwaysReminder || isAlwaysEmpty) {
                return@filter true
            }

            // Quick Search Query
            if (quickSearchQuery.isNotBlank()) {
                val payeeName = payees.find { it.key == ope.payee }?.name ?: ""
                val catObj = categories.find { it.key == ope.category }
                val catName = catObj?.getFormattedName(categories) ?: ""
                val matchesQuery = payeeName.contains(quickSearchQuery, ignoreCase = true) ||
                        catName.contains(quickSearchQuery, ignoreCase = true) ||
                        ope.memo.contains(quickSearchQuery, ignoreCase = true) ||
                        ope.tags.contains(quickSearchQuery, ignoreCase = true)
                if (!matchesQuery) return@filter false
            }

            // Section 1: Date Filter
            if (filterState.dateEnabled) {
                val inRange = ope.date in dateMin..dateMax
                val passes = if (filterState.dateIsInclude) inRange else !inRange
                if (!passes) return@filter false
            }

            // Section 2: Type Filter
            if (filterState.typeEnabled) {
                val isTxTransfer = ope.isTransfer
                val matchesType = when {
                    isTxTransfer && ope.amount < 0 -> filterState.includeExpenseTransfer
                    isTxTransfer && ope.amount > 0 -> filterState.includeIncomeTransfer
                    !isTxTransfer && ope.amount < 0 -> filterState.includeExpense
                    !isTxTransfer && ope.amount > 0 -> filterState.includeIncome
                    else -> true
                }
                val passes = if (filterState.typeIsInclude) matchesType else !matchesType
                if (!passes) return@filter false
            }

            // Section 3: Status Filter
            if (filterState.statusEnabled) {
                val matchesStatus = when (ope.st) {
                    Transaction.STATUS_NONE -> filterState.statusNone
                    Transaction.STATUS_CLEARED -> filterState.statusCleared
                    Transaction.STATUS_RECONCILED -> filterState.statusReconciled
                    else -> false
                }
                val passes = if (filterState.statusIsInclude) matchesStatus else !matchesStatus
                if (!passes) return@filter false
            }

            // Section 4: Payee Filter
            if (filterState.payeeEnabled) {
                val matchesPayee = filterState.selectedPayeeIds.contains(ope.payee)
                val passes = if (filterState.payeeIsInclude) matchesPayee else !matchesPayee
                if (!passes) return@filter false
            }

            // Section 5: Category Filter
            if (filterState.categoryEnabled) {
                val catKey = ope.category
                val catObj = categories.find { it.key == catKey }
                val rootKey = if (catObj?.parent != 0) catObj?.parent ?: catKey else catKey
                val matchesCategory = filterState.selectedCategoryIds.contains(catKey) ||
                        filterState.selectedCategoryIds.contains(rootKey)
                val passes = if (filterState.categoryIsInclude) matchesCategory else !matchesCategory
                if (!passes) return@filter false
            }

            // Section 6: Tag Filter
            if (filterState.tagEnabled && filterState.selectedTags.isNotEmpty()) {
                val opeTags = ope.tags.split(",", " ").map { it.trim() }.filter { it.isNotBlank() }
                val matchesTag = filterState.selectedTags.any { selected ->
                    opeTags.any { tag -> tag.equals(selected, ignoreCase = true) }
                }
                val passes = if (filterState.tagIsInclude) matchesTag else !matchesTag
                if (!passes) return@filter false
            }

            // Section 7: Amount Filter
            if (filterState.amountEnabled) {
                var matchesAmount = true
                filterState.amountFrom?.let { if (ope.amount < it) matchesAmount = false }
                filterState.amountTo?.let { if (ope.amount > it) matchesAmount = false }
                val passes = if (filterState.amountIsInclude) matchesAmount else !matchesAmount
                if (!passes) return@filter false
            }

            // Section 8: Text Filter
            if (filterState.textEnabled && filterState.noteQuery.isNotBlank()) {
                val query = filterState.noteQuery
                val memo = ope.memo
                val info = ope.info
                val matchesText = if (filterState.caseSensitive) {
                    memo.contains(query) || info.contains(query)
                } else {
                    memo.contains(query, ignoreCase = true) || info.contains(query, ignoreCase = true)
                }
                val passes = if (filterState.textIsInclude) matchesText else !matchesText
                if (!passes) return@filter false
            }

            true
        }.sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.key })
    }
}
