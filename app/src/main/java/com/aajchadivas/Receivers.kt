package com.aajchadivas

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/** Restores the service and the reminder after a reboot, update or clock change. */
class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.schedule(context)
        UnlockService.sync(context)
    }
}

/** Fires every evening: shows tomorrow's reminder and revives the service if the phone killed it. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.schedule(context)
        UnlockService.sync(context)
        val prefs = Prefs(context)
        val day = CalendarRepository.day(context, LocalDate.now(INDIA))
        MarathiText.reminder(day, prefs.ekadashiReminder, prefs.festivalReminder)
            ?.let { Notifications.reminder(context, it) }
    }
}

object Reminders {
    private val TIME = LocalTime.of(19, 0)

    /** Inexact on purpose: a few minutes either way is fine and saves battery. */
    fun schedule(context: Context) {
        val now = ZonedDateTime.now(INDIA)
        var next = now.with(TIME)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val pending = PendingIntent.getBroadcast(
            context, 0, Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        context.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), pending)
    }
}
