package ru.mquitr.electrocookv2.presentation.screens.today

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ru.mquitr.electrocookv2.domain.model.Ingredient
import ru.mquitr.electrocookv2.domain.model.Recipe
import ru.mquitr.electrocookv2.domain.today.TodayPlan
import ru.mquitr.electrocookv2.ui.theme.ElectroCookAssistantTheme
import java.time.LocalDate

class TodayScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsEachContributionWithoutTogglingPurchase() {
        val first = Recipe(
            id = 1, title = "Первый салат", description = "",
            calories = 100, proteins = 1.0, fats = 2.0, carbs = 3.0,
            cookingTime = 10, servings = 2, steps = emptyList(), allergens = emptyList(),
            ingredients = listOf(Ingredient("Сыр твердый или полутвердый", "150 г"))
        )
        val second = first.copy(
            id = 2, title = "Второй салат",
            ingredients = listOf(Ingredient("Сыр твёрдый", "100 г"))
        )
        val recipes = listOf(first, second)
        val plan = TodayPlan(LocalDate.of(2026, 12, 28), setOf(1, 2))
        val changes = mutableListOf<Pair<String, Boolean>>()
        compose.setContent {
            ElectroCookAssistantTheme(dynamicColor = false) {
                TodayScreen(
                    plan = plan, availableRecipes = recipes,
                    onRemoveRecipe = {}, onRecipeClick = {}, onFindRecipes = {},
                    onPurchasedChange = { key, checked -> changes.add(key to checked) }
                )
            }
        }

        compose.onNodeWithText("250 г").assertExists()
        val detail = compose.onNodeWithText("Первый салат — Сыр твердый или полутвердый, 150 г")
        detail.assertDoesNotExist()
        compose.onNodeWithContentDescription("Сыр твёрдый — показать количество по блюдам").performClick()
        detail.assertExists()
        compose.onNodeWithText("Второй салат — Сыр твёрдый, 100 г").assertExists()
        compose.onNodeWithContentDescription("Сыр твёрдый — скрыть количество по блюдам").performClick()
        detail.assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, changes.size) }
        compose.onNodeWithText("250 г").performClick()
        compose.runOnIdle { assertEquals(listOf(plan.shoppingItems(recipes).single().key to true), changes) }
    }
}
