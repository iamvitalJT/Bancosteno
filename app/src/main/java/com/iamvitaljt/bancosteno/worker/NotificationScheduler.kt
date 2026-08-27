package com.iamvitaljt.bancosteno.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object NotificationScheduler {

    private const val WORK_NAME_PREFIX = "scheduled_notification_work_"

    fun scheduleNotifications(context: Context, enabled: Boolean, frequency: Int) {
        val workManager = WorkManager.getInstance(context)

        cancelAllScheduledWork(context)

        if (!enabled) return

        val targetTimes = when (frequency) {
            2 -> listOf(LocalTime.of(6, 0), LocalTime.of(12, 0))
            3 -> listOf(LocalTime.of(6, 0), LocalTime.of(12, 0), LocalTime.of(18, 0))
            else -> listOf(LocalTime.of(6, 0))
        }

        val now = LocalDateTime.now()

        targetTimes.forEachIndexed { index, targetTime ->
            var targetDateTime = now.withHour(targetTime.hour).withMinute(targetTime.minute).withSecond(0).withNano(0)

            if (now.isAfter(targetDateTime)) {
                targetDateTime = targetDateTime.plusDays(1)
            }

            val initialDelayMinutes = Duration.between(now, targetDateTime).toMinutes().coerceAtLeast(1)

            val workRequest = PeriodicWorkRequestBuilder<ScheduledNotificationWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
                .build()

            val uniqueWorkName = "$WORK_NAME_PREFIX$index"
            workManager.enqueueUniquePeriodicWork(
                uniqueWorkName,
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
        }
    }

    fun cancelAllScheduledWork(context: Context) {
        val workManager = WorkManager.getInstance(context)
        for (i in 0..2) {
            workManager.cancelUniqueWork("$WORK_NAME_PREFIX$i")
        }
    }
}
