package com.iamvitaljt.bancosteno

import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.data.model.Payee
import com.iamvitaljt.bancosteno.data.model.Scheduled
import com.iamvitaljt.bancosteno.domain.usecase.EvaluateScheduledNotificationsUseCase
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class EvaluateScheduledNotificationsUseCaseTest {

    private val categories = listOf(
        Category(key = 1, parent = 0, name = "Servicios")
    )

    private val payees = listOf(
        Payee(key = 10, name = "Electricidad")
    )

    private val todayRata = RataDieConverter.toRataDie(LocalDate.now())

    @Test
    fun testOverdueAndTodayNotifications() {
        val sampleScheduled = listOf(
            Scheduled(key = 100, name = "Pago Luz", next = todayRata, amount = -45000.0, payee = 10, category = 1),
            Scheduled(key = 101, name = "Internet Vencido", next = todayRata - 3, amount = -80000.0, payee = 0, category = 0),
            Scheduled(key = 102, name = "Pago Futuro", next = todayRata + 5, amount = -12000.0, payee = 0, category = 0)
        )

        val result = EvaluateScheduledNotificationsUseCase.evaluate(
            scheduledList = sampleScheduled,
            payees = payees,
            categories = categories,
            notifyDayBefore = false,
            todayRataDie = todayRata
        )

        assertEquals(2, result.size)
        assertEquals(true, result[0].isOverdueOrToday)
        assertEquals("Pago Luz", result[0].wording)
        assertEquals(true, result[1].isOverdueOrToday)
        assertEquals("Internet Vencido", result[1].wording)
    }

    @Test
    fun testTomorrowNotificationWhenEnabled() {
        val sampleScheduled = listOf(
            Scheduled(key = 200, name = "Gas Mañana", next = todayRata + 1, amount = -30000.0, payee = 0, category = 0)
        )

        val resultEnabled = EvaluateScheduledNotificationsUseCase.evaluate(
            scheduledList = sampleScheduled,
            payees = payees,
            categories = categories,
            notifyDayBefore = true,
            todayRataDie = todayRata
        )

        assertEquals(1, resultEnabled.size)
        assertEquals(false, resultEnabled[0].isOverdueOrToday)
        assertEquals("Gas Mañana", resultEnabled[0].wording)

        val resultDisabled = EvaluateScheduledNotificationsUseCase.evaluate(
            scheduledList = sampleScheduled,
            payees = payees,
            categories = categories,
            notifyDayBefore = false,
            todayRataDie = todayRata
        )

        assertEquals(0, resultDisabled.size)
    }
}
