package com.iamvitaljt.bancosteno

import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RataDieConverterTest {

    @Test
    fun testRataDieConversionBaseDate() {
        val baseDate = LocalDate.of(1, 1, 1)
        val rataDie = RataDieConverter.toRataDie(baseDate)
        assertEquals(1L, rataDie)

        val convertedDate = RataDieConverter.fromRataDie(1L)
        assertEquals(baseDate, convertedDate)
    }

    @Test
    fun testRataDieConversionKnownDates() {
        val today = LocalDate.of(2026, 8, 21)
        val rataDie = RataDieConverter.toRataDie(today)
        val converted = RataDieConverter.fromRataDie(rataDie)
        assertEquals(today, converted)
    }

    @Test
    fun testRataDieLeapYear() {
        val leapDate = LocalDate.of(2024, 2, 29)
        val rataDie = RataDieConverter.toRataDie(leapDate)
        val converted = RataDieConverter.fromRataDie(rataDie)
        assertEquals(leapDate, converted)
    }
}
