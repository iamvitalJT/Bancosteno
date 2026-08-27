package com.iamvitaljt.bancosteno.data.model

/**
 * Maps HomeBank XML <ope> element.
 */
data class Transaction(
    val key: Int,
    val date: Long = 0,
    val amount: Double = 0.0,
    val account: Int = 0,
    val dst_account: Int = 0,
    val payee: Int = 0,
    val category: Int = 0,
    val paymode: Int = 0,
    val flags: Int = 0,
    val st: Int = 0,
    val kxfer: Int = 0,
    val tags: String = "",
    val info: String = "",
    val memo: String = ""
) {
    val isTransfer: Boolean get() = dst_account != 0 || paymode == PAYMODE_INTERNAL_TRANSFER || kxfer != 0
    val hasReminder: Boolean get() = (flags and FLAG_REMINDER) != 0 || (flags and 1) != 0

    companion object {
        const val STATUS_NONE = 0
        const val STATUS_CLEARED = 1
        const val STATUS_RECONCILED = 2
        const val STATUS_VOID = 3

        const val FLAG_REMINDER = 32

        const val PAYMODE_NONE = 0
        const val PAYMODE_CREDIT_CARD = 1
        const val PAYMODE_CHECK = 2
        const val PAYMODE_CASH = 3
        const val PAYMODE_TRANSFER = 4
        const val PAYMODE_INTERNAL_TRANSFER = 5
        const val PAYMODE_DEBIT_CARD = 6
        const val PAYMODE_STANDING_ORDER = 7
        const val PAYMODE_ELECTRONIC_PAYMENT = 8
        const val PAYMODE_DEPOSIT = 9
        const val PAYMODE_FI_FEE = 10
    }
}
