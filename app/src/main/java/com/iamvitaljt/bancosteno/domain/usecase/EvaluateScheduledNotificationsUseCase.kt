package com.iamvitaljt.bancosteno.domain.usecase

import com.iamvitaljt.bancosteno.data.model.Category
import com.iamvitaljt.bancosteno.data.model.Payee
import com.iamvitaljt.bancosteno.data.model.Scheduled

data class NotificationItem(
    val id: Int,
    val isOverdueOrToday: Boolean, // true = High Priority (Overdue/Today), false = Normal Priority (Tomorrow)
    val wording: String,
    val amount: Double
)

object EvaluateScheduledNotificationsUseCase {
    fun evaluate(
        scheduledList: List<Scheduled>,
        payees: List<Payee>,
        categories: List<Category>,
        notifyDayBefore: Boolean,
        todayRataDie: Long
    ): List<NotificationItem> {
        val notifications = mutableListOf<NotificationItem>()
        val activeScheduled = scheduledList.filter { !it.isTemplate }

        for (sch in activeScheduled) {
            if (sch.nextdate == 0L) continue

            val payName = payees.find { it.key == sch.payee }?.name ?: ""
            val catObj = categories.find { it.key == sch.category }
            val catName = catObj?.getFormattedName(categories) ?: ""
            val wording = when {
                sch.name.isNotBlank() -> sch.name
                payName.isNotBlank() -> payName
                catName.isNotBlank() -> catName
                else -> "Transacción Programada"
            }

            if (sch.nextdate <= todayRataDie) {
                // High Priority: Overdue or Today
                notifications.add(
                    NotificationItem(
                        id = sch.key,
                        isOverdueOrToday = true,
                        wording = wording,
                        amount = sch.amount
                    )
                )
            } else if (notifyDayBefore && sch.nextdate == todayRataDie + 1) {
                // Normal Priority: Tomorrow
                notifications.add(
                    NotificationItem(
                        id = sch.key,
                        isOverdueOrToday = false,
                        wording = wording,
                        amount = sch.amount
                    )
                )
            }
        }

        return notifications
    }
}
