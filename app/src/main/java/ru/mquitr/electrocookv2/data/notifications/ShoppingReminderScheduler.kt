package ru.mquitr.electrocookv2.data.notifications

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import ru.mquitr.electrocookv2.data.preferences.ShoppingReminderPreferences
import ru.mquitr.electrocookv2.domain.today.ReminderTiming
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/** Все вызовы из Activity и BroadcastReceiver выполняются в главном потоке. */
object ShoppingReminderScheduler {
    const val ACTION_REMIND = "ru.mquitr.electrocookv2.action.SHOPPING_REMINDER"
    const val EXTRA_SCHEDULED_MILLIS = "scheduled_millis"
    const val CHANNEL_ID = "shopping_reminders"
    const val NOTIFICATION_ID = 14001
    private const val REQUEST_CODE = 14001

    fun scheduleIfEnabled(context: Context) {
        val preferences = ShoppingReminderPreferences(context)
        if (!preferences.isEnabled()) {
            cancel(context)
            return
        }
        val now = ZonedDateTime.now()
        val time = LocalTime.of(preferences.getHour(), preferences.getMinute())
        val pendingDate = preferences.pendingDate()
        val pendingMillis = preferences.pendingMillis()
        val retryCount = preferences.retryCount()
        val sentDates = preferences.sentDates()
        if (pendingDate != null &&
            ReminderTiming.keepRetry(now, pendingDate, pendingMillis, retryCount, sentDates)
        ) {
            register(context, preferences, pendingDate, pendingMillis, retryCount)
            return
        }
        val date = ReminderTiming.nextDate(now, time, pendingDate, sentDates)
        registerDaily(context, preferences, date, time, now)
    }

    // Явное изменение настроек начинает новое расписание, но не снимает дневной лимит.
    fun schedule(context: Context, hour: Int, minute: Int) {
        val preferences = ShoppingReminderPreferences(context)
        if (!preferences.isEnabled()) {
            cancel(context)
            return
        }
        val now = ZonedDateTime.now()
        val time = LocalTime.of(hour, minute)
        val date = ReminderTiming.nextDate(now, time, null, preferences.sentDates())
        registerDaily(context, preferences, date, time, now)
    }

    fun scheduleAfterDelivery(context: Context, expectedMillis: Long, retryOnFailure: Boolean) {
        val preferences = ShoppingReminderPreferences(context)
        if (!preferences.isEnabled() || preferences.pendingMillis() != expectedMillis) return
        val now = ZonedDateTime.now()
        val time = LocalTime.of(preferences.getHour(), preferences.getMinute())
        if (preferences.pendingDate() != now.toLocalDate()) {
            scheduleIfEnabled(context)
            return
        }
        val sentDates = preferences.sentDates()
        if (retryOnFailure) {
            val retries = preferences.retryCount()
            val retryAt = ReminderTiming.retryAt(now, preferences.pendingDate(), sentDates, retries)
            if (retryAt != null) {
                register(context, preferences, retryAt.toLocalDate(), retryAt.toInstant().toEpochMilli(), retries + 1)
                return
            }
        }
        val date = ReminderTiming.nextDate(now, time, now.toLocalDate().plusDays(1), sentDates)
        registerDaily(context, preferences, date, time, now)
    }

    private fun registerDaily(
        context: Context,
        preferences: ShoppingReminderPreferences,
        date: LocalDate,
        time: LocalTime,
        now: ZonedDateTime
    ) {
        val millis = date.atTime(time).atZone(now.zone).toInstant().toEpochMilli()
        register(context, preferences, date, millis, 0)
    }

    private fun register(
        context: Context,
        preferences: ShoppingReminderPreferences,
        date: LocalDate,
        millis: Long,
        retryCount: Int
    ) {
        // Просроченный сигнал за сегодня остаётся за сегодня. Android доставит его при первой возможности.
        preferences.savePending(date, millis, retryCount)
        val pending = requireNotNull(PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            reminderIntent(context).putExtra(EXTRA_SCHEDULED_MILLIS, millis),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        ))
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, millis, pending
        )
    }

    fun cancel(context: Context) {
        ShoppingReminderPreferences(context).clearPending()
        PendingIntent.getBroadcast(
            context, REQUEST_CODE, reminderIntent(context),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )?.let { pending ->
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
            pending.cancel()
        }
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    fun notificationsAllowed(context: Context): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    private fun reminderIntent(context: Context) = Intent(context, ShoppingReminderReceiver::class.java).apply {
        action = ACTION_REMIND
    }
}
