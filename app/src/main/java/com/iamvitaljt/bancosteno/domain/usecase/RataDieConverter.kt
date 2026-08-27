package com.iamvitaljt.bancosteno.domain.usecase

import java.time.LocalDate

object RataDieConverter {
    private val BASE_DATE: LocalDate = LocalDate.of(1, 1, 1)
    private val BASE_EPOCH_DAY: Long = BASE_DATE.toEpochDay()

    /**
     * Converts a LocalDate to Rata Die day count (where 0001-01-01 is day 1).
     */
    fun toRataDie(date: LocalDate): Long {
        return date.toEpochDay() - BASE_EPOCH_DAY + 1
    }

    /**
     * Converts a Rata Die day count to a LocalDate.
     */
    fun fromRataDie(rataDie: Long): LocalDate {
        if (rataDie <= 0) return LocalDate.now()
        val epochDay = rataDie - 1 + BASE_EPOCH_DAY
        return LocalDate.ofEpochDay(epochDay)
    }
}
