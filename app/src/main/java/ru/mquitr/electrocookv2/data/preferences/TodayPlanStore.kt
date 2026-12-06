package ru.mquitr.electrocookv2.data.preferences

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.mquitr.electrocookv2.domain.model.Recipe
import ru.mquitr.electrocookv2.domain.today.TodayPlan
import java.time.LocalDate

/** Один экземпляр на Activity; операции выполняются в главном потоке. */
class TodayPlanStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "today_plan_preferences", Context.MODE_PRIVATE
    )

    private val mutableState = MutableStateFlow(read())
    val state: StateFlow<TodayPlan> = mutableState.asStateFlow()

    init {
        refreshDate()
    }

    private fun read(): TodayPlan {
        val savedDate = preferences.getString("date", null)
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: return TodayPlan(LocalDate.now())
        return TodayPlan(
            date = savedDate,
            recipeIds = preferences.getStringSet("recipe_ids", emptySet())
                .orEmpty().mapNotNull { it.toIntOrNull() }.toSet(),
            purchasedKeys = preferences.getStringSet("purchased_keys", emptySet())
                .orEmpty().toSet()
        )
    }

    private fun save(plan: TodayPlan) {
        if (plan == mutableState.value) return
        // Все три значения записываются одним редактором.
        preferences.edit()
            .putString("date", plan.date.toString())
            .putStringSet("recipe_ids", plan.recipeIds.map { it.toString() }.toSet())
            .putStringSet("purchased_keys", plan.purchasedKeys.toSet())
            .apply()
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
}
