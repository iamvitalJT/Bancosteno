package com.iamvitaljt.bancosteno.domain.usecase

import com.iamvitaljt.bancosteno.data.model.Account
import com.iamvitaljt.bancosteno.data.model.Transaction

data class AccountBalanceSummary(
    val initial: Double,
    val current: Double,
    val cleared: Double,
    val reconciled: Double
)

object CalculateBalances {

    fun calculateAccountClearedBalance(account: Account, transactions: List<Transaction>, includeReminders: Boolean = false): Double {
        var delta = 0.0
        transactions.forEach { ope ->
            if (!includeReminders && ope.hasReminder) return@forEach
            if (ope.account == account.key && (ope.st == Transaction.STATUS_CLEARED || ope.st == Transaction.STATUS_RECONCILED)) {
                delta += ope.amount
            }
        }
        return account.initial + delta
    }

    fun calculateAccountReconciledBalance(account: Account, transactions: List<Transaction>, includeReminders: Boolean = false): Double {
        var delta = 0.0
        transactions.forEach { ope ->
            if (!includeReminders && ope.hasReminder) return@forEach
            if (ope.account == account.key && ope.st == Transaction.STATUS_RECONCILED) {
                delta += ope.amount
            }
        }
        return account.initial + delta
    }

    fun calculateAccountCurrentBalance(account: Account, transactions: List<Transaction>, includeReminders: Boolean = false): Double {
        var delta = 0.0
        transactions.forEach { ope ->
            if (!includeReminders && ope.hasReminder) return@forEach
            if (ope.account == account.key) {
                delta += ope.amount
            }
        }
        return account.initial + delta
    }

    fun calculateAccountSummary(account: Account, transactions: List<Transaction>, includeReminders: Boolean = false): AccountBalanceSummary {
        val cleared = calculateAccountClearedBalance(account, transactions, includeReminders)
        val reconciled = calculateAccountReconciledBalance(account, transactions, includeReminders)
        val current = calculateAccountCurrentBalance(account, transactions, includeReminders)

        return AccountBalanceSummary(
            initial = account.initial,
            current = current,
            cleared = cleared,
            reconciled = reconciled
        )
    }

    fun calculateRunningBalances(account: Account?, transactions: List<Transaction>): Map<Int, Double> {
        val runningMap = mutableMapOf<Int, Double>()
        val filtered = if (account == null) transactions else transactions.filter { it.account == account.key }
        val sorted = filtered.sortedWith(compareBy({ it.date }, { it.key }))
        
        var running = account?.initial ?: 0.0
        sorted.forEach { ope ->
            running += ope.amount
            runningMap[ope.key] = running
        }
        return runningMap
    }
}
