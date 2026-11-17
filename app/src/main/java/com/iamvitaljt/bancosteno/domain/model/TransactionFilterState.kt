package com.iamvitaljt.bancosteno.domain.model

import java.time.LocalDate

enum class DateIntervalType {
    ALL,
    TODAY,
    YESTERDAY,
    THIS_WEEK,
    THIS_FORTNIGHT,
    THIS_MONTH,
    THIS_QUARTER,
    THIS_SEMESTER,
    THIS_YEAR,
    LAST_WEEK,
    LAST_FORTNIGHT,
    LAST_MONTH,
    LAST_QUARTER,
    LAST_SEMESTER,
    LAST_YEAR,
    CUSTOM
}

data class TransactionFilterState(
    // 0. Cuenta
    val accountEnabled: Boolean = false,
    val accountIsInclude: Boolean = true,
    val selectedAccountIds: Set<Int> = emptySet(),

    // 1. Fecha
    val dateEnabled: Boolean = false,
    val dateIsInclude: Boolean = true,
    val dateInterval: DateIntervalType = DateIntervalType.THIS_MONTH,
    val customDateFrom: LocalDate? = null,
    val customDateTo: LocalDate? = null,

    // 2. Tipo
    val typeEnabled: Boolean = false,
    val typeIsInclude: Boolean = true,
    val includeExpense: Boolean = true,
    val includeIncome: Boolean = true,
    val includeExpenseTransfer: Boolean = true,
    val includeIncomeTransfer: Boolean = true,

    // 3. Estado
    val statusEnabled: Boolean = false,
    val statusIsInclude: Boolean = true,
    val statusNone: Boolean = true,       // Vacío [ ] (st == 0)
    val statusCleared: Boolean = true,    // Liquidado (st == 1)
    val statusReconciled: Boolean = true, // Conciliado (st == 2)

    // 4. Beneficiario
    val payeeEnabled: Boolean = false,
    val payeeIsInclude: Boolean = true,
    val selectedPayeeIds: Set<Int> = emptySet(), // 0 = (Ningún beneficiario)

    // 5. Categoría
    val categoryEnabled: Boolean = false,
    val categoryIsInclude: Boolean = true,
    val selectedCategoryIds: Set<Int> = emptySet(), // 0 = (Sin categoría)

    // 6. Etiqueta
    val tagEnabled: Boolean = false,
    val tagIsInclude: Boolean = true,
    val selectedTags: Set<String> = emptySet(),

    // 7. Importe
    val amountEnabled: Boolean = false,
    val amountIsInclude: Boolean = true,
    val amountFrom: Double? = null,
    val amountTo: Double? = null,

    // 8. Texto
    val textEnabled: Boolean = false,
    val textIsInclude: Boolean = true,
    val noteQuery: String = "",
    val caseSensitive: Boolean = false,

    // Sección: Mostrar Siempre
    val showAlwaysReminders: Boolean = false, // Recordar (Campanita)
    val showAlwaysEmpty: Boolean = false     // Vacío / Anulado (st == 3)
) {
    val isAnyFilterActive: Boolean
        get() = accountEnabled || dateEnabled || typeEnabled || statusEnabled || payeeEnabled ||
                categoryEnabled || tagEnabled || amountEnabled || textEnabled ||
                showAlwaysReminders || showAlwaysEmpty
}
