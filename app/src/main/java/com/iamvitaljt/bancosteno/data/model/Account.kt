package com.iamvitaljt.bancosteno.data.model

/**
 * Maps HomeBank XML <account> element.
 * Type values: 1 = Bank, 2 = Cash, 3 = Asset, 4 = Credit Card, 5 = Liability
 */
data class Account(
    val key: Int,
    val name: String = "",
    val type: Int = 1,
    val pos: Int = 0,
    val flags: Int = 0,
    val curr: Int = 1,
    val number: String = "",
    val bank: String = "",
    val initial: Double = 0.0,
    val minimum: Double = 0.0,
    val maximum: Double = 0.0,
    val grp: Int = 0
) {
    companion object {
        const val TYPE_BANK = 1
        const val TYPE_CASH = 2
        const val TYPE_ASSET = 3
        const val TYPE_CREDIT_CARD = 4
        const val TYPE_LIABILITY = 5
    }
}
