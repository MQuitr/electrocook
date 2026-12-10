package ru.mquitr.electrocookv2.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import ru.mquitr.electrocookv2.MainActivity
import ru.mquitr.electrocookv2.R
import ru.mquitr.electrocookv2.data.local.LocalRecipesRepository
import ru.mquitr.electrocookv2.data.preferences.ShoppingReminderPreferences
import ru.mquitr.electrocookv2.data.preferences.TodayPlanStore
import ru.mquitr.electrocookv2.domain.today.ReminderTiming
import java.time.ZonedDateTime

class ShoppingReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext

        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                ShoppingReminderScheduler.scheduleIfEnabled(appContext)
            }

            ShoppingReminderScheduler.ACTION_REMIND -> {
                sendReminder(appContext, intent.getLongExtra(ShoppingReminderScheduler.EXTRA_SCHEDULED_MILLIS, 0L))
            }
        }
    }

    private fun sendReminder(context: Context, expectedMillis: Long) {
        val preferences = ShoppingReminderPreferences(context)
        if (!preferences.isEnabled() || expectedMillis == 0L || preferences.pendingMillis() != expectedMillis) return
        val now = ZonedDateTime.now()
        if (preferences.pendingDate() != now.toLocalDate() || expectedMillis > now.toInstant().toEpochMilli()) {
            ShoppingReminderScheduler.scheduleIfEnabled(context)
            return
        }

        val pendingResult = goAsync()
        // DB читается вне главного потока; план и настройки перепроверяются непосредственно перед отправкой.
        CoroutineScope(Dispatchers.Main.immediate).launch {
            var retryOnFailure = false
            try {
                val recipes = withTimeoutOrNull(7_000L) {
                    withContext(Dispatchers.IO) {
                        LocalRecipesRepository(context).observeRecipesWithDetails().first()
                    }
                } ?: run {
                    retryOnFailure = true
                    Log.w("ShoppingReminder", "Recipe lookup timed out")
                    return@launch
                }

                val current = ZonedDateTime.now()
                if (!preferences.isEnabled() || preferences.pendingMillis() != expectedMillis ||
                    !ReminderTiming.maySend(current, preferences.pendingDate(), preferences.sentDates()) ||
                    expectedMillis > current.toInstant().toEpochMilli() || !canPostNotifications(context)
                ) return@launch

                val plan = TodayPlanStore.readSnapshot(context).forDate(current.toLocalDate())
                val unpurchased = plan.shoppingItems(recipes).filter { it.key !in plan.purchasedKeys }
                if (unpurchased.isNotEmpty() &&
                    postNotification(context, unpurchased.map { it.name })
                ) {
                    preferences.markSent(current.toLocalDate())
                }
            } catch (exception: CancellationException) {
                retryOnFailure = true
                throw exception
            } catch (exception: Exception) {
                retryOnFailure = true
                Log.w("ShoppingReminder", "Unable to deliver reminder", exception)
            } finally {
                try {
                    ShoppingReminderScheduler.scheduleAfterDelivery(context, expectedMillis, retryOnFailure)
                } catch (exception: Exception) {
                    Log.w("ShoppingReminder", "Unable to schedule next reminder", exception)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        return ShoppingReminderScheduler.notificationsAllowed(context)
    }

    private fun postNotification(context: Context, productNames: List<String>): Boolean {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        notificationManager.createNotificationChannel(
            NotificationChannel(
                ShoppingReminderScheduler.CHANNEL_ID,
                "Напоминания о покупках",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Напоминания о продуктах для запланированных блюд"
            }
        )

        val shownNames = productNames.take(3).joinToString(", ")
        val remainingCount = productNames.size - 3
        val productSummary = if (remainingCount > 0) {
            "$shownNames и ещё $remainingCount"
        } else {
            shownNames
        }
        val message = "Осталось купить: $productSummary"

        val openTodayIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_TODAY, true)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            ACTIVITY_REQUEST_CODE,
            openTodayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ShoppingReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shopping_reminder)
            .setContentTitle("Пора за покупками!")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        if (!ShoppingReminderScheduler.notificationsAllowed(context)) return false
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        return try {
            NotificationManagerCompat.from(context).notify(
                ShoppingReminderScheduler.NOTIFICATION_ID,
                notification
            )
            true
        } catch (exception: SecurityException) {
            Log.w("ShoppingReminder", "Notification permission is unavailable", exception)
            false
        }
    }

    private companion object {
        const val ACTIVITY_REQUEST_CODE = 14002
    }
}
