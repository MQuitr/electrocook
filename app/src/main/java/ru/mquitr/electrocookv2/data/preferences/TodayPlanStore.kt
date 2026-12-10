package ru.mquitr.electrocookv2.data.preferences

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.mquitr.electrocookv2.domain.model.Recipe
import ru.mquitr.electrocookv2.domain.today.TodayPlan
import java.time.LocalDate

/** Один экземпляр на Activity; операции выполняются в главном потоке. */
class TodayPlanStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME, Context.MODE_PRIVATE
    )

    private val mutableState = MutableStateFlow(read())
    val state: StateFlow<TodayPlan> = mutableState.asStateFlow()

    init {
        refreshDate()
    }

    private fun read(): TodayPlan = readSnapshot(preferences)

    private fun save(plan: TodayPlan) {
        if (plan == mutableState.value) return
        // Все три значения записываются одним редактором.
        preferences.edit {
            putString("date", plan.date.toString())
            putStringSet("recipe_ids", plan.recipeIds.map { it.toString() }.toSet())
            putStringSet("purchased_keys", plan.purchasedKeys.toSet())
        }
        mutableState.value = plan
    }

    fun refreshDate() {
        save(mutableState.value.forDate(LocalDate.now()))
    }

    fun reconcile(availableRecipes: List<Recipe>) {
        refreshDate()
        save(mutableState.value.reconcile(availableRecipes))
    }

    fun setRecipeSelected(recipeId: Int, selected: Boolean, availableRecipes: List<Recipe>) {
        refreshDate()
        save(mutableState.value.setRecipeSelected(recipeId, selected, availableRecipes))
    }

    fun setPurchased(key: String, purchased: Boolean, availableRecipes: List<Recipe>) {
        refreshDate()
        save(mutableState.value.setPurchased(key, purchased, availableRecipes))
    }

    companion object {
        private const val PREFERENCES_NAME = "today_plan_preferences"

        /** Фоновая проверка только читает единый снимок и не изменяет план Activity. */
        fun readSnapshot(context: Context): TodayPlan = readSnapshot(
            context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        )

        private fun readSnapshot(preferences: android.content.SharedPreferences): TodayPlan {
            val values = preferences.all
            val savedDate = (values["date"] as? String)
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: return TodayPlan(LocalDate.now())
            fun strings(key: String) = (values[key] as? Set<*>)
                .orEmpty().filterIsInstance<String>()
            return TodayPlan(
                date = savedDate,
                recipeIds = strings("recipe_ids").mapNotNull { it.toIntOrNull() }.toSet(),
                purchasedKeys = strings("purchased_keys").toSet()
            )
        }
    }

}
