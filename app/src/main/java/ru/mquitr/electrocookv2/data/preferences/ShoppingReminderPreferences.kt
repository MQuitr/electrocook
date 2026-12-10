package ru.mquitr.electrocookv2.data.preferences

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate

class ShoppingReminderPreferences(context: Context) {

    private val preferences = context.applicationContext.getSharedPreferences(
        "shopping_reminder_preferences",
        Context.MODE_PRIVATE
    )

    fun isEnabled(): Boolean =
        preferences.getBoolean(KEY_ENABLED, false)

    fun setEnabled(enabled: Boolean) {
        preferences.edit {
            putBoolean(KEY_ENABLED, enabled)
        }
    }

    fun getHour(): Int =
        preferences.getInt(KEY_HOUR, DEFAULT_HOUR).coerceIn(0, 23)

    fun getMinute(): Int =
        preferences.getInt(KEY_MINUTE, DEFAULT_MINUTE).coerceIn(0, 59)

    fun setTime(hour: Int, minute: Int) {
        require(hour in 0..23) { "Hour must be between 0 and 23" }
        require(minute in 0..59) { "Minute must be between 0 and 59" }

        preferences.edit {
            putInt(KEY_HOUR, hour)
            putInt(KEY_MINUTE, minute)
        }
    }

    fun pendingDate(): LocalDate? = readDate(KEY_PENDING_DATE)

    fun pendingMillis(): Long = preferences.getLong(KEY_PENDING_MILLIS, 0L)

    fun sentDates(): Set<LocalDate> = preferences.getStringSet(KEY_SENT_DATES, emptySet())
        .orEmpty().mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()

    fun retryCount(): Int = preferences.getInt(KEY_RETRY_COUNT, 0)

    fun savePending(date: LocalDate, millis: Long, retryCount: Int = 0) {
        preferences.edit {
            putString(KEY_PENDING_DATE, date.toString())
            putLong(KEY_PENDING_MILLIS, millis)
            putInt(KEY_RETRY_COUNT, retryCount)
        }
    }

    fun clearPending() {
        preferences.edit {
            remove(KEY_PENDING_DATE)
            remove(KEY_PENDING_MILLIS)
            remove(KEY_RETRY_COUNT)
        }
    }

    fun markSent(date: LocalDate) {
        val recent = (listOf(date) + (sentDates() - date).sortedDescending()).take(32)
        preferences.edit {
            putStringSet(KEY_SENT_DATES, recent.map { it.toString() }.toSet())
        }
    }

    private fun readDate(key: String): LocalDate? = preferences.getString(key, null)
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_HOUR = "hour"
        const val KEY_MINUTE = "minute"
        const val KEY_PENDING_DATE = "pending_date"
        const val KEY_PENDING_MILLIS = "pending_millis"
        const val KEY_SENT_DATES = "sent_dates"
        const val KEY_RETRY_COUNT = "retry_count"
        const val DEFAULT_HOUR = 14
        const val DEFAULT_MINUTE = 0
    }
}
