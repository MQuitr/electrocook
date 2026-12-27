package ru.mquitr.electrocookv2.domain.today

import ru.mquitr.electrocookv2.domain.model.Ingredient
import ru.mquitr.electrocookv2.domain.model.Recipe
import java.math.BigDecimal
import java.util.Locale

data class ShoppingItem(
    val key: String,
    val name: String,
    val amount: String,
    val sources: List<ShoppingSource>
)

data class ShoppingSource(
    val recipeTitle: String,
    val ingredient: Ingredient
) {
    internal val nameKey = ingredientKey(ingredient.name)
}

private val spaces = Regex("\\s+")
private val amountPattern = Regex("^(\\d+(?:[.,]\\d+)?|\\d+/\\d+)\\s*(\\p{L}.*)$")

private fun clean(text: String): String = text
    .replace('\u00a0', ' ')
    .replace('\u202f', ' ')
    .trim()
    .replace(spaces, " ")

private fun normalize(text: String): String =
    clean(text).lowercase(Locale.ROOT).replace('ё', 'е')

// Только явно известные варианты одного продукта, без догадок о составе.
private fun ingredientKey(name: String): String = when (val value = normalize(name)) {
    "яйцо", "яйца" -> "яйца"
    "помидор", "помидоры" -> "помидоры"
    "помидор черри", "томаты черри", "томат черри" -> "помидоры черри"
    "огурец", "огурцы" -> "огурцы"
    "очищенные креветки" -> "креветки очищенные"
    "твердый сыр" -> "сыр твердый"
    "полутвердый сыр" -> "сыр полутвердый"
    "твердый или полутвердый сыр" -> "сыр твердый или полутвердый"
    else -> value
}

// Если для другого блюда уже нужен один из допустимых вариантов, покупаем его.
// Без однозначного выбора сохраняем формулировку рецепта.
private val alternatives = mapOf(
    "сыр твердый или полутвердый" to listOf("сыр твердый", "сыр полутвердый")
)

private fun displayName(key: String, original: String): String = when (key) {
    "яйца" -> "Яйца"
    "помидоры" -> "Помидоры"
    "помидоры черри" -> "Помидоры черри"
    "огурцы" -> "Огурцы"
    "креветки очищенные" -> "Креветки очищенные"
    "сыр твердый" -> "Сыр твёрдый"
    "сыр полутвердый" -> "Сыр полутвёрдый"
    else -> clean(original)
}

private data class Quantity(val number: BigDecimal, val unit: String)

private fun parseQuantity(raw: String): Quantity? {
    val match = amountPattern.matchEntire(clean(raw)) ?: return null
    val number = try {
        val value = match.groupValues[1].replace(',', '.')
        if ('/' in value) {
            val parts = value.split('/')
            // Сохраняем исходную дробь, если точное десятичное значение невозможно.
            parts[0].toBigDecimal().divide(parts[1].toBigDecimal())
        } else {
            value.toBigDecimal()
        }
    } catch (_: ArithmeticException) {
        return null
    } catch (_: NumberFormatException) {
        return null
    }

    return when (normalize(match.groupValues[2]).removeSuffix(".")) {
        "г", "гр", "грамм", "грамма", "граммов" -> Quantity(number, "г")
        "кг" -> Quantity(number.multiply(BigDecimal(1000)), "г")
        "мл" -> Quantity(number, "мл")
        "л" -> Quantity(number.multiply(BigDecimal(1000)), "мл")
        "шт", "штука", "штуки", "штук" -> Quantity(number, "шт.")
        "зубчик", "зубчика", "зубчиков" -> Quantity(number, "зубчик")
        "щепотка", "щепотки", "щепоток" -> Quantity(number, "щепотка")
        "ч. л", "ч.л", "ч л", "чайная ложка", "чайные ложки", "чайных ложек" ->
            Quantity(number, "ч. л.")
        "ст. л", "ст.л", "ст л", "столовая ложка", "столовые ложки", "столовых ложек" ->
            Quantity(number, "ст. л.")
        else -> null
    }
}

private fun unitLabel(unit: String, number: BigDecimal): String {
    if (unit != "зубчик" && unit != "щепотка") return unit
    val lastTwo = number.remainder(BigDecimal(100)).toInt()
    val few = if (unit == "зубчик") "зубчика" else "щепотки"
    return when {
        number.stripTrailingZeros().scale() > 0 -> few
        lastTwo !in 11..14 && lastTwo % 10 == 1 -> unit
        lastTwo !in 11..14 && lastTwo % 10 in 2..4 -> few
        unit == "зубчик" -> "зубчиков"
        else -> "щепоток"
    }
}

/**
 * Суммируем только совместимые измерения. Неизвестные единицы и текстовые
 * количества сохраняем, чтобы пользователь не потерял исходную информацию.
 */
private fun shoppingItem(nameKey: String, sources: List<ShoppingSource>): ShoppingItem {
    val sums = sortedMapOf<String, BigDecimal>()
    val other = mutableListOf<String>()
    var toTasteCount = 0

    sources.forEach { source ->
        val amount = clean(source.ingredient.amount)
        val quantity = parseQuantity(amount)
        when {
            quantity != null -> {
                val old = sums[quantity.unit] ?: BigDecimal.ZERO
                sums[quantity.unit] = old.add(quantity.number)
            }
            normalize(amount) == "по вкусу" -> toTasteCount++
            else -> other.add(amount)
        }
    }

    val parts = sums.map { (unit, number) ->
        "${number.stripTrailingZeros().toPlainString().replace('.', ',')} ${unitLabel(unit, number)}"
    } + other.sortedWith(compareBy<String> { normalize(it) }.thenBy { it }) +
            (if (toTasteCount > 0) listOf("по вкусу") else emptyList())
    val amount = parts.joinToString(" + ")

    // У повторного «по вкусу» текст не меняется. Учитываем число таких порций
    // в ключе отметки, сохраняя прежние ключи для остальных покупок.
    val prefix = if (toTasteCount > 1) "taste-$toTasteCount:" else ""
    return ShoppingItem(
        key = "$prefix${nameKey.length}:$nameKey$amount",
        name = displayName(nameKey, sources.first().ingredient.name),
        amount = amount,
        sources = sources
    )
}

fun buildShoppingItems(recipes: List<Recipe>): List<ShoppingItem> {
    val sources = recipes.distinctBy { it.id }.sortedBy { it.id }
        .flatMap { recipe -> recipe.ingredients.map { ShoppingSource(recipe.title, it) } }
    val required = sources.mapTo(mutableSetOf()) { it.nameKey }
    return sources.groupBy { source ->
        alternatives[source.nameKey]?.singleOrNull { it in required } ?: source.nameKey
    }.toSortedMap().map { (nameKey, group) -> shoppingItem(nameKey, group) }
}
