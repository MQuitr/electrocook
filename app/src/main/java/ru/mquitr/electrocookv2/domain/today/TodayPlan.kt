package ru.mquitr.electrocookv2.domain.today

import ru.mquitr.electrocookv2.domain.model.Recipe
import java.time.LocalDate

/** Состояние плана на один календарный день. */
data class TodayPlan(
    val date: LocalDate,
    val recipeIds: Set<Int> = emptySet(),
    val purchasedKeys: Set<String> = emptySet()
) {
    // При смене даты (в том числе назад) старый план не восстанавливается.
    fun forDate(currentDate: LocalDate): TodayPlan =
        if (date == currentDate) this else TodayPlan(currentDate)

    fun selectedRecipes(availableRecipes: List<Recipe>): List<Recipe> =
        availableRecipes.filter { it.id in recipeIds }

    fun shoppingItems(availableRecipes: List<Recipe>): List<ShoppingItem> =
        buildShoppingItems(selectedRecipes(availableRecipes))

    /** Удаляем отсутствующие рецепты и устаревшие отметки о покупках. */
    fun reconcile(availableRecipes: List<Recipe>): TodayPlan {
        val availableIds = availableRecipes.map { it.id }.toSet()
        val validPlan = copy(recipeIds = recipeIds.intersect(availableIds))
        val validKeys = validPlan.shoppingItems(availableRecipes)
            .map { it.key }.toSet()
        return validPlan.copy(purchasedKeys = purchasedKeys.intersect(validKeys))
    }

    fun setRecipeSelected(
        recipeId: Int,
        selected: Boolean,
        availableRecipes: List<Recipe>
    ): TodayPlan {
        val current = reconcile(availableRecipes)
        val ids = if (selected) {
            current.recipeIds + recipeId
        } else {
            current.recipeIds - recipeId
        }
        return current.copy(recipeIds = ids).reconcile(availableRecipes)
    }

    fun setPurchased(
        itemKey: String,
        purchased: Boolean,
        availableRecipes: List<Recipe>
    ): TodayPlan {
        val current = reconcile(availableRecipes)
        if (current.shoppingItems(availableRecipes).none { it.key == itemKey }) {
            return current
        }
        val keys = if (purchased) {
            current.purchasedKeys + itemKey
        } else {
            current.purchasedKeys - itemKey
        }
        return current.copy(purchasedKeys = keys)
    }
}
