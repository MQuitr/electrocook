package ru.mquitr.electrocookv2.data.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import ru.mquitr.electrocookv2.data.preferences.ShoppingReminderPreferences
import java.time.ZonedDateTime

object ShoppingReminderScheduler {

    const val ACTION_REMIND =
        "ru.mquitr.electrocookv2.action.SHOPPING_REMINDER"

    private const val REQUEST_CODE = 14001

    fun scheduleIfEnabled(context: Context) {
        val preferences = ShoppingReminderPreferences(context)
        if (!preferences.isEnabled()) {
            cancel(context)
            return
        }

        schedule(
            context = context,
            hour = preferences.getHour(),
            minute = preferences.getMinute()
        )
    }

    fun schedule(context: Context, hour: Int, minute: Int) {
        require(hour in 0..23)
        require(minute in 0..59)

        val now = ZonedDateTime.now()
        var nextReminder = now.toLocalDate()
            .atTime(hour, minute)
            .atZone(now.zone)

        if (!nextReminder.isAfter(now)) {
            nextReminder = nextReminder.plusDays(1)
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            nextReminder.toInstant().toEpochMilli(),
            reminderPendingIntent(context)
        )
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = reminderPendingIntent(context)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun reminderPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ShoppingReminderReceiver::class.java).apply {
            action = ACTION_REMIND
        }

        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
