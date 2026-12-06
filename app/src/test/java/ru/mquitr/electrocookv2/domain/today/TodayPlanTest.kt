package ru.mquitr.electrocookv2.domain.today

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.mquitr.electrocookv2.domain.model.Ingredient
import ru.mquitr.electrocookv2.domain.model.Recipe
import java.time.LocalDate

class TodayPlanTest {
    private val date = LocalDate.of(2026, 12, 6)

    private fun recipe(id: Int, vararg ingredients: Pair<String, String>) = Recipe(
        id = id, title = "Recipe $id", description = "Test",
        calories = 100, proteins = 1.0, fats = 2.0, carbs = 3.0,
        cookingTime = 10, servings = 2,
        ingredients = ingredients.map { Ingredient(it.first, it.second) },
        steps = emptyList(), allergens = emptyList()
    )

    @Test
    fun aggregatesAliasesAndCompatibleUnits() {
        val first = recipe(1, "Яйцо" to "1 шт.", "Лимон" to "1/2 шт.",
            "Вода" to "1.5 л", "Творог" to "300 г", "Соль" to "по вкусу")
        val second = recipe(2, "яйца" to "2 шт", "Лимон" to "0,5 шт.",
            "Вода" to "600 мл", "Творог" to "0,4 кг", "Соль" to "по вкусу")
        val items = buildShoppingItems(listOf(first, second)).associate { it.name to it.amount }
        assertEquals("3 шт.", items["Яйца"])
        assertEquals("1 шт.", items["Лимон"])
        assertEquals("2100 мл", items["Вода"])
        assertEquals("700 г", items["Творог"])
        assertEquals("по вкусу", items["Соль"])
    }

    @Test
    fun keepsIncompatibleAndUnknownMeasurements() {
        val first = recipe(1, "Помидор" to "1 шт.", "Вода" to "для варки курицы",
            "Масло" to "5 г", "Лимон" to "1/3 шт.")
        val second = recipe(2, "Помидоры" to "250 г", "Вода" to "800 мл",
            "Оливковое масло" to "15 мл", "Лимон" to "1/2 шт.")
        val items = buildShoppingItems(listOf(first, second)).associate { it.name to it.amount }
        assertEquals("250 г + 1 шт.", items["Помидоры"])
        assertEquals("800 мл + для варки курицы", items["Вода"])
        assertEquals("5 г", items["Масло"])
        assertEquals("15 мл", items["Оливковое масло"])
        assertEquals("0,5 шт. + 1/3 шт.", items["Лимон"])
    }

    @Test
    fun selectionIsIdempotentAndUnchangedMarksArePreserved() {
        val first = recipe(1, "Яйца" to "2 шт.")
        val second = recipe(2, "Помидоры" to "200 г")
        val available = listOf(first, second)
        var plan = TodayPlan(date).setRecipeSelected(1, true, available)
        val eggKey = plan.shoppingItems(available).single().key
        plan = plan.setPurchased(eggKey, true, available)
            .setRecipeSelected(1, true, available)
            .setRecipeSelected(2, true, available)
        assertEquals(setOf(1, 2), plan.recipeIds)
        assertEquals(setOf(eggKey), plan.purchasedKeys)
        assertEquals("2 шт.", plan.shoppingItems(available).first { it.name == "Яйца" }.amount)
        plan = plan.setPurchased(eggKey, false, available)
        assertTrue(plan.purchasedKeys.isEmpty())
    }

    @Test
    fun changedQuantityClearsPurchasedMark() {
        val first = recipe(1, "Яйца" to "2 шт.")
        val second = recipe(2, "Яйцо" to "1 шт.")
        val available = listOf(first, second)
        var plan = TodayPlan(date).setRecipeSelected(1, true, available)
        val oldKey = plan.shoppingItems(available).single().key
        plan = plan.setPurchased(oldKey, true, available)
            .setRecipeSelected(2, true, available)
        assertTrue(plan.purchasedKeys.isEmpty())
        assertEquals("3 шт.", plan.shoppingItems(available).single().amount)
        assertTrue(plan.setPurchased(oldKey, true, available).purchasedKeys.isEmpty())
        plan = plan.setRecipeSelected(2, false, available)
        assertFalse(oldKey in plan.purchasedKeys)
    }

    @Test
    fun packageUpdateAndRemovalReconcilePlan() {
        val first = recipe(1, "Яйца" to "2 шт.")
        val second = recipe(2, "Сыр" to "50 г")
        val available = listOf(first, second)
        var plan = TodayPlan(date, setOf(1, 2))
        plan.shoppingItems(available).forEach { plan = plan.setPurchased(it.key, true, available) }
        val updated = listOf(recipe(1, "Яйца" to "3 шт."), second)
        plan = plan.reconcile(updated)
        assertEquals(setOf(1, 2), plan.recipeIds)
        assertEquals(1, plan.purchasedKeys.size)
        plan = plan.reconcile(listOf(updated.first()))
        assertEquals(setOf(1), plan.recipeIds)
        assertTrue(plan.purchasedKeys.isEmpty())
        assertTrue(plan.setRecipeSelected(99, true, updated).recipeIds.none { it == 99 })
        assertTrue(plan.reconcile(emptyList()).recipeIds.isEmpty())
    }

    @Test
    fun dateChangeClearsPlanAndDoesNotRestoreYesterday() {
        val plan = TodayPlan(date, setOf(1), setOf("test"))
        assertEquals(plan, plan.forDate(date))
        val next = plan.forDate(date.plusDays(1))
        assertEquals(TodayPlan(date.plusDays(1)), next)
        assertEquals(TodayPlan(date), next.forDate(date))
    }
}
