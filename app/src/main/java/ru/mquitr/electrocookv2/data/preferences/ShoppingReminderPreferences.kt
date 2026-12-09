package ru.mquitr.electrocookv2.data.preferences

import android.content.Context

class ShoppingReminderPreferences(context: Context) {

    private val preferences = context.applicationContext.getSharedPreferences(
        "shopping_reminder_preferences",
        Context.MODE_PRIVATE
    )

    fun isEnabled(): Boolean =
        preferences.getBoolean(KEY_ENABLED, false)

    fun setEnabled(enabled: Boolean) {
        preferences.edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun getHour(): Int =
        preferences.getInt(KEY_HOUR, DEFAULT_HOUR).coerceIn(0, 23)

    fun getMinute(): Int =
        preferences.getInt(KEY_MINUTE, DEFAULT_MINUTE).coerceIn(0, 59)

    fun setTime(hour: Int, minute: Int) {
        require(hour in 0..23) { "Hour must be between 0 and 23" }
        require(minute in 0..59) { "Minute must be between 0 and 59" }

        preferences.edit()
            .putInt(KEY_HOUR, hour)
            .putInt(KEY_MINUTE, minute)
            .apply()
    }

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_HOUR = "hour"
        const val KEY_MINUTE = "minute"
        const val DEFAULT_HOUR = 14
        const val DEFAULT_MINUTE = 0
    }
}
