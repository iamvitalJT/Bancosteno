package com.iamvitaljt.bancosteno.data.model

data class Properties(
    val title: String = "Personal Budget",
    val curr: Int = 1,
    val auto_smode: Int = 0,
    val auto_weekday: Int = 1,
    val auto_nbmonths: Int = 1,
    val earnbyh: Int = 0,
    val car_category: Int = 0,
    val auto_amount: Int = 0
)

data class Currency(
    val key: Int = 1,
    val flags: Int = 0,
    val iso: String = "USD",
    val name: String = "Dólar",
    val symbol: String = "$",
    val syprf: Int = 1,
    val decimalChar: String = ".",
    val groupingChar: String = ",",
    val frac: Int = 2,
    val rate: Double = 0.0,
    val mdate: Long = 0L
)

data class HomeBankData(
    val version: String = "1.6",
    val d: String = "051002",
    val properties: Properties = Properties(),
    val currency: Currency = Currency(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val payees: List<Payee> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val scheduled: List<Scheduled> = emptyList()
)
