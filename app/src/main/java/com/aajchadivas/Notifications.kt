package com.aajchadivas

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

object Notifications {
    const val SERVICE_ID = 1
    private const val REMINDER_ID = 2
    private const val VOICE_ID = 3
    private const val SERVICE = "service"
    private const val REMINDER = "reminder"

    fun service(context: Context): Notification =
        builder(context, SERVICE, context.getString(R.string.service_running), MainActivity::class.java)
            .setOngoing(true)
            .build()

    fun reminder(context: Context, text: String) =
        manager(context).notify(
            REMINDER_ID,
            builder(context, REMINDER, text, MainActivity::class.java).setAutoCancel(true).build(),
        )

    fun voiceMissing(context: Context) =
        manager(context).notify(
            VOICE_ID,
            builder(context, REMINDER, context.getString(R.string.voice_missing), SettingsActivity::class.java)
                .setAutoCancel(true).build(),
        )

    private fun manager(context: Context) = context.getSystemService(NotificationManager::class.java)

    private fun builder(context: Context, channel: String, text: String, target: Class<*>): Notification.Builder {
        manager(context).createNotificationChannels(
            listOf(
                NotificationChannel(
                    SERVICE, context.getString(R.string.channel_service), NotificationManager.IMPORTANCE_LOW,
                ).apply { setShowBadge(false) },
                NotificationChannel(
                    REMINDER, context.getString(R.string.channel_reminder), NotificationManager.IMPORTANCE_DEFAULT,
                ),
            ),
        )
        val open = PendingIntent.getActivity(
            context, target.name.hashCode(), Intent(context, target), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_calendar)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(open)
    }
}
