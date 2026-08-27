package com.iamvitaljt.bancosteno

import com.iamvitaljt.bancosteno.data.model.Account
import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.data.model.Payee
import com.iamvitaljt.bancosteno.data.model.Transaction
import com.iamvitaljt.bancosteno.domain.model.DateIntervalType
import com.iamvitaljt.bancosteno.domain.model.TransactionFilterState
import com.iamvitaljt.bancosteno.domain.usecase.FilterTransactionsUseCase
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FilterTransactionsUseCaseTest {

    private val categories = listOf(
        Category(key = 1, parent = 0, name = "Alimentación"),
        Category(key = 2, parent = 1, name = "Supermercado"),
        Category(key = 3, parent = 0, name = "Transporte")
    )

    private val payees = listOf(
        Payee(key = 10, name = "Éxito"),
        Payee(key = 20, name = "Gasolinera")
    )

    private val todayRata = RataDieConverter.toRataDie(LocalDate.now())

    private val sampleTransactions = listOf(
        Transaction(key = 101, date = todayRata, amount = -50000.0, account = 1, payee = 10, category = 2, st = Transaction.STATUS_CLEARED, memo = "Compra de verduras"),
        Transaction(key = 102, date = todayRata - 5, amount = -20000.0, account = 1, payee = 20, category = 3, st = Transaction.STATUS_RECONCILED, memo = "Gasolina tanque"),
        Transaction(key = 103, date = todayRata, amount = 100000.0, account = 1, payee = 0, category = 0, st = Transaction.STATUS_NONE, memo = "Ingreso varios"),
        Transaction(key = 104, date = todayRata, amount = -10000.0, account = 1, payee = 10, category = 2, st = Transaction.STATUS_VOID, memo = "Compra cancelada"),
        Transaction(key = 105, date = todayRata, amount = -15000.0, account = 1, payee = 10, category = 2, flags = Transaction.FLAG_REMINDER, st = Transaction.STATUS_NONE, memo = "Recordatorio pago")
    )

    @Test
    fun testDefaultStateReturnsAll() {
        val result = FilterTransactionsUseCase.filter(
            transactions = sampleTransactions,
            activeAccount = null,
            quickSearchQuery = "",
            filterState = TransactionFilterState(),
            categories = categories,
            payees = payees
        )
        assertEquals(5, result.size)
    }

    @Test
    fun testStatusFilterIncludeCleared() {
        val filter = TransactionFilterState(
            statusEnabled = true,
            statusIsInclude = true,
            statusNone = false,
            statusCleared = true,
            statusReconciled = false
        )
        val result = FilterTransactionsUseCase.filter(
            transactions = sampleTransactions,
            activeAccount = null,
            quickSearchQuery = "",
            filterState = filter,
            categories = categories,
            payees = payees
        )
        assertEquals(1, result.size)
        assertEquals(101, result[0].key)
    }

    @Test
    fun testShowAlwaysReminders() {
        val filter = TransactionFilterState(
            statusEnabled = true,
            statusIsInclude = true,
            statusNone = false,
            statusCleared = true,
            statusReconciled = false,
            showAlwaysReminders = true
        )
        val result = FilterTransactionsUseCase.filter(
            transactions = sampleTransactions,
            activeAccount = null,
            quickSearchQuery = "",
            filterState = filter,
            categories = categories,
            payees = payees
        )
        assertEquals(2, result.size) // Tx 101 (Cleared) + Tx 105 (Reminder exception)
    }

    @Test
    fun testAmountFilterInclusion() {
        val filter = TransactionFilterState(
            amountEnabled = true,
            amountIsInclude = true,
            amountFrom = -30000.0,
            amountTo = 0.0
        )
        val result = FilterTransactionsUseCase.filter(
            transactions = sampleTransactions,
            activeAccount = null,
            quickSearchQuery = "",
            filterState = filter,
            categories = categories,
            payees = payees
        )
        assertEquals(3, result.size) // -20000 (102), -10000 (104), -15000 (105)
    }
}
