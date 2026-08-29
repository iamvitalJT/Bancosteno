package com.iamvitaljt.bancosteno.data.model

/**
 * Maps HomeBank XML <sch> or <fav> element.
 * If (flags & FLAG_TEMPLATE != 0), this is a pure template, otherwise a scheduled transaction.
 */
data class Scheduled(
    val key: Int,
    val flags: Int = 0,
    val date: Long = 0,
    val amount: Double = 0.0,
    val account: Int = 0,
    val dst_account: Int = 0,
    val payee: Int = 0,
    val category: Int = 0,
    val paymode: Int = 0,
    val limit: Int = 0,
    val every: Int = 1,
    val unit: Int = 2, // 0=Day, 1=Week, 2=Month, 3=Year
    val auto: Int = 0,
    val next: Long = 0,
    val st: Int = 0,
    val wday: Int = 0,
    val mpos: Int = 0,
    val name: String = "",
    val memo: String = "",
    val tags: String = ""
) {
    val isTemplate: Boolean get() = (flags and FLAG_TEMPLATE) != 0
    val nextdate: Long get() = if (next != 0L) next else date

    companion object {
        const val FLAG_TEMPLATE = 1

        const val UNIT_DAY = 0
        const val UNIT_WEEK = 1
        const val UNIT_MONTH = 2
        const val UNIT_YEAR = 3
    }
}
