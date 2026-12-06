package ru.mquitr.electrocookv2.domain.today

import ru.mquitr.electrocookv2.domain.model.Recipe
import java.math.BigDecimal
import java.util.Locale

data class ShoppingItem(
    val key: String,
    val name: String,
    val amount: String
)

private val spaces = Regex("\\s+")
private val amountPattern = Regex("^(\\d+(?:[.,]\\d+)?|\\d+/\\d+)\\s+(.+)$")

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
    "огурец", "огурцы" -> "огурцы"
    else -> value
}

private fun displayName(key: String, original: String): String = when (key) {
    "яйца" -> "Яйца"
    "помидоры" -> "Помидоры"
    "огурцы" -> "Огурцы"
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

    return when (normalize(match.groupValues[2])) {
        "г" -> Quantity(number, "г")
        "кг" -> Quantity(number.multiply(BigDecimal(1000)), "г")
        "мл" -> Quantity(number, "мл")
        "л" -> Quantity(number.multiply(BigDecimal(1000)), "мл")
        "шт", "шт." -> Quantity(number, "шт.")
        else -> null
    }
}

/**
 * Суммируем только совместимые измерения. Неизвестные единицы и текстовые
 * количества сохраняем, чтобы пользователь не потерял исходную информацию.
 */
private fun combineAmounts(amounts: List<String>): String {
    val sums = sortedMapOf<String, BigDecimal>()
    val other = mutableListOf<String>()
    var toTaste = false

    amounts.forEach { raw ->
        val amount = clean(raw)
        val quantity = parseQuantity(amount)
        when {
            quantity != null -> {
                val old = sums[quantity.unit] ?: BigDecimal.ZERO
                sums[quantity.unit] = old.add(quantity.number)
            }
            normalize(amount) == "по вкусу" -> toTaste = true
            else -> other.add(amount)
        }
    }

    val parts = sums.map { (unit, number) ->
        "${number.stripTrailingZeros().toPlainString().replace('.', ',')} $unit"
    } + other.sortedWith(compareBy<String> { normalize(it) }.thenBy { it }) +
            (if (toTaste) listOf("по вкусу") else emptyList())
    return parts.joinToString(" + ")
}

fun buildShoppingItems(recipes: List<Recipe>): List<ShoppingItem> {
    val ingredients = recipes.distinctBy { it.id }.sortedBy { it.id }
        .flatMap { it.ingredients }
    return ingredients.groupBy { ingredientKey(it.name) }.toSortedMap()
        .map { (nameKey, group) ->
            val amount = combineAmounts(group.map { it.amount })
            ShoppingItem(
                // Ключ зависит от итогового количества: при изменении отметка сбрасывается.
                // Префикс длины исключает коллизии и подходит для SharedPreferences XML.
                key = "${nameKey.length}:$nameKey$amount",
                name = displayName(nameKey, group.first().name),
                amount = amount
            )
        }
}
