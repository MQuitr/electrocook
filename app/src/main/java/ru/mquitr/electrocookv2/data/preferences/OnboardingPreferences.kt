package ru.mquitr.electrocookv2.data.preferences

import android.content.Context

/** Отдельная отметка о прохождении знакомства с приложением. */
class OnboardingPreferences(context: Context) {

    private val preferences = context.applicationContext.getSharedPreferences(
        "onboarding_preferences", Context.MODE_PRIVATE
    )

    fun isCompleted(): Boolean = preferences.getBoolean("completed", false)

    fun markCompleted() {
        preferences.edit().putBoolean("completed", true).apply()
    }
}
