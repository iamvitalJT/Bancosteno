package com.iamvitaljt.bancosteno.ui.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.iamvitaljt.bancosteno.MainActivity
import com.iamvitaljt.bancosteno.R
import com.iamvitaljt.bancosteno.domain.util.CurrencyFormatter
import java.util.Locale

object NotificationHelper {
    const val CHANNEL_ID = "scheduled_alerts_channel"
    private const val CHANNEL_NAME = "Alertas de Programadas"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones de transacciones programadas vencidas o próximas a vencer"
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun showTodayOrOverdueNotification(context: Context, notificationId: Int, wording: String, amount: Double) {
        createNotificationChannel(context)

        val currency = com.iamvitaljt.bancosteno.data.model.Currency(symbol = "$")
        val formattedAmt = CurrencyFormatter.format(amount, currency)
        val title = context.getString(R.string.notification_title_overdue)
        val text = context.getString(R.string.notification_body_overdue, wording, formattedAmt)

        sendNotification(context, notificationId, title, text, NotificationCompat.PRIORITY_HIGH)
    }

    fun showTomorrowNotification(context: Context, notificationId: Int, wording: String, amount: Double) {
        createNotificationChannel(context)

        val currency = com.iamvitaljt.bancosteno.data.model.Currency(symbol = "$")
        val formattedAmt = CurrencyFormatter.format(amount, currency)
        val title = context.getString(R.string.notification_title_tomorrow)
        val text = context.getString(R.string.notification_body_tomorrow, wording, formattedAmt)

        sendNotification(context, notificationId, title, text, NotificationCompat.PRIORITY_DEFAULT)
    }

    private fun sendNotification(
        context: Context,
        notificationId: Int,
        title: String,
        text: String,
        priority: Int
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.dinero_logo)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        val manager = NotificationManagerCompat.from(context)
        try {
            manager.notify(notificationId, builder.build())
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }
}
