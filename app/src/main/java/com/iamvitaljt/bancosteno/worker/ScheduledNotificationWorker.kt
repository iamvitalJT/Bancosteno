package com.iamvitaljt.bancosteno.worker

import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.iamvitaljt.bancosteno.data.local.preferences.AppPreferences
import com.iamvitaljt.bancosteno.data.local.saf.StorageManager
import com.iamvitaljt.bancosteno.domain.usecase.EvaluateScheduledNotificationsUseCase
import com.iamvitaljt.bancosteno.domain.usecase.RataDieConverter
import com.iamvitaljt.bancosteno.ui.notification.NotificationHelper
import kotlinx.coroutines.flow.firstOrNull
import java.time.LocalDate

class ScheduledNotificationWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val appPrefs = AppPreferences(appContext)

        val notificationsEnabled = appPrefs.notificationsEnabled.firstOrNull() ?: false
        if (!notificationsEnabled) {
            return Result.success()
        }

        val notifyDayBefore = appPrefs.notifyDayBefore.firstOrNull() ?: false
        val lastFileUriStr = appPrefs.lastFileUri.firstOrNull() ?: return Result.success()

        val homeBankData = try {
            StorageManager.readHomeBankFile(appContext, Uri.parse(lastFileUriStr))
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } ?: return Result.success()

        val todayRata = RataDieConverter.toRataDie(LocalDate.now())
        val itemsToNotify = EvaluateScheduledNotificationsUseCase.evaluate(
            scheduledList = homeBankData.scheduled,
            payees = homeBankData.payees,
            categories = homeBankData.categories,
            notifyDayBefore = notifyDayBefore,
            todayRataDie = todayRata
        )

        for (item in itemsToNotify) {
            if (item.isOverdueOrToday) {
                NotificationHelper.showTodayOrOverdueNotification(
                    context = appContext,
                    notificationId = item.id,
                    wording = item.wording,
                    amount = item.amount
                )
            } else {
                NotificationHelper.showTomorrowNotification(
                    context = appContext,
                    notificationId = item.id,
                    wording = item.wording,
                    amount = item.amount
                )
            }
        }

        return Result.success()
    }
}
