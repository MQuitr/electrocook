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
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.mquitr.electrocookv2.MainActivity
import ru.mquitr.electrocookv2.data.local.LocalRecipesRepository
import ru.mquitr.electrocookv2.data.preferences.ShoppingReminderPreferences
import ru.mquitr.electrocookv2.data.preferences.TodayPlanStore
import java.time.LocalDate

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
                sendReminder(appContext)
            }
        }
    }

    private fun sendReminder(context: Context) {
        if (!ShoppingReminderPreferences(context).isEnabled()) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val planStore = TodayPlanStore(context)
                val recipes = LocalRecipesRepository(context)
                    .observeRecipesWithDetails()
                    .first()

                planStore.reconcile(recipes)
                val plan = planStore.state.value

                if (plan.date != LocalDate.now()) {
                    return@launch
                }

                val unpurchasedItems = plan.shoppingItems(recipes)
                    .filter { it.key !in plan.purchasedKeys }

                if (unpurchasedItems.isEmpty() || !canPostNotifications(context)) {
                    return@launch
                }

                postNotification(context, unpurchasedItems.map { it.name })
            } catch (_: Exception) {
                // Ошибка чтения базы не должна завершать процесс приложения.
            } finally {
                try {
                    ShoppingReminderScheduler.scheduleIfEnabled(context)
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

        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun postNotification(context: Context, productNames: List<String>) {
        val notificationManager =
            context.getSystemService(NotificationManager::class.java)

        notificationManager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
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

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_agenda)
            .setContentTitle("Пора за покупками!")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private companion object {
        const val CHANNEL_ID = "shopping_reminders"
        const val NOTIFICATION_ID = 14001
        const val ACTIVITY_REQUEST_CODE = 14002
    }
}
