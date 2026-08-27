package com.iamvitaljt.bancosteno.domain.util

import com.iamvitaljt.bancosteno.data.model.Currency
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object CurrencyFormatter {

    fun format(amount: Double, currency: Currency): String {
        val dfs = DecimalFormatSymbols(Locale.US).apply {
            if (currency.decimalChar.isNotEmpty()) {
                decimalSeparator = currency.decimalChar[0]
            }
            if (currency.groupingChar.isNotEmpty()) {
                groupingSeparator = currency.groupingChar[0]
            }
        }
        val df = DecimalFormat("#,##0.00", dfs)
        val formattedNumber = df.format(amount)
        return if (currency.symbol.isNotEmpty()) {
            "${currency.symbol} $formattedNumber"
        } else {
            formattedNumber
        }
    }
}
