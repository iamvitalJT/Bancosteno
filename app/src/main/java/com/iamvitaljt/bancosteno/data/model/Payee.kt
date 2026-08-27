package com.iamvitaljt.bancosteno.data.model

/**
 * Maps HomeBank XML <pay> element.
 */
data class Payee(
    val key: Int,
    val name: String = "",
    val category: Int = 0,
    val paymode: Int = 0
)
