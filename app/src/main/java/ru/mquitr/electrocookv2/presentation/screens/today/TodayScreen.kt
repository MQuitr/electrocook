package ru.mquitr.electrocookv2.presentation.screens.today

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import ru.mquitr.electrocookv2.domain.model.Recipe
import ru.mquitr.electrocookv2.domain.today.ShoppingItem
import ru.mquitr.electrocookv2.domain.today.TodayPlan
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(
    plan: TodayPlan,
    availableRecipes: List<Recipe>?,
    onRemoveRecipe: (Int) -> Unit,
    onPurchasedChange: (String, Boolean) -> Unit,
    onRecipeClick: (Int) -> Unit,
    onFindRecipes: () -> Unit,
    onOrderProducts: () -> Unit = {}
) {
    if (availableRecipes == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val recipes = plan.selectedRecipes(availableRecipes)
    val shoppingItems = remember(plan.recipeIds, availableRecipes) {
        plan.shoppingItems(availableRecipes)
    }
    val purchasedCount = shoppingItems.count { it.key in plan.purchasedKeys }
    val animatedProgress by animateFloatAsState(
        targetValue = if (shoppingItems.isEmpty()) 1f else purchasedCount.toFloat() / shoppingItems.size,
        animationSpec = tween(250),
        label = "shoppingProgress"
    )
    val ready = recipes.isNotEmpty() && purchasedCount == shoppingItems.size
    var showRecipes by rememberSaveable(plan.date.toString()) { mutableStateOf(false) }
    var cookingMode by rememberSaveable(plan.date.toString()) { mutableStateOf(false) }
    // Если состав плана изменился, возвращаемся к покупкам.
    if (cookingMode && !ready) {
        androidx.compose.runtime.LaunchedEffect(ready) { cookingMode = false }
    }

    if (recipes.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Text("На сегодня ничего не запланировано", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Откройте рецепт и нажмите «Готовить сегодня». " +
                        "Здесь появится общий список покупок.",
                modifier = Modifier.padding(vertical = 12.dp)
            )
            Button(onClick = onFindRecipes) { Text("Выбрать рецепты") }
            Text(
                "План автоматически очищается в начале нового дня.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                plan.date.format(DateTimeFormatter.ofPattern("d MMMM, EEEE", Locale.forLanguageTag("ru"))),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
        if (cookingMode && ready) {
            item {
                Text("Всё готово к приготовлению!", style = MaterialTheme.typography.headlineSmall)
                Text("Выберите блюдо, чтобы открыть его рецепт и шаги приготовления.")
            }
            items(recipes, key = { "cook-${it.id}" }) { recipe ->
                Button(onClick = { onRecipeClick(recipe.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text(recipe.title)
                }
            }
            item {
                OutlinedButton(onClick = { cookingMode = false }, modifier = Modifier.fillMaxWidth()) {
                    Text("К списку покупок")
                }
            }
        } else {
            item {
                TextButton(onClick = { showRecipes = !showRecipes }) {
                    Text(if (showRecipes) "Скрыть блюда (${recipes.size})" else "Выбранные блюда (${recipes.size})")
                }
            }
            if (showRecipes) {
                items(recipes, key = { "selected-${it.id}" }) { recipe ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(recipe.title, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRemoveRecipe(recipe.id) }) {
                            Icon(Icons.Default.Close, contentDescription = "Убрать ${recipe.title} из плана")
                        }
                    }
                }
            }
            item {
                Text("Список покупок", style = MaterialTheme.typography.headlineSmall)
                Text("Куплено или уже есть: $purchasedCount из ${shoppingItems.size}")
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
                HorizontalDivider()
            }
            items(shoppingItems, key = { "item-${it.key}" }) { item ->
                ShoppingRow(
                    item = item,
                    purchased = item.key in plan.purchasedKeys,
                    onChange = { onPurchasedChange(item.key, it) }
                )
            }
            item {
                Button(
                    onClick = { cookingMode = true },
                    enabled = ready,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Перейти к приготовлению") }
                if (!ready) {
                    Text("Отметьте все продукты, чтобы начать приготовление.", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = onOrderProducts, modifier = Modifier.fillMaxWidth()) {
                        Text("Заказать продукты")
                    }
                }
            }
        }
        item {
            Text(
                "План автоматически очищается при смене календарного дня.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        }
    }
}

@Composable
private fun ShoppingRow(item: ShoppingItem, purchased: Boolean, onChange: (Boolean) -> Unit) {
    val decoration = if (purchased) TextDecoration.LineThrough else TextDecoration.None
    var expanded by rememberSaveable(item.key) { mutableStateOf(false) }
    val hasDetails = item.sources.size > 1
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .toggleable(value = purchased, role = Role.Checkbox, onValueChange = onChange)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Checkbox(checked = purchased, onCheckedChange = null)
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.bodyLarge, textDecoration = decoration)
                Text(item.amount, style = MaterialTheme.typography.bodyMedium, textDecoration = decoration)
            }
        }
        if (hasDetails) {
            IconButton(onClick = { expanded = !expanded }) {
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) {
                        "${item.name} — скрыть количество по блюдам"
                    } else {
                        "${item.name} — показать количество по блюдам"
                    }
                )
            }
        }
    }
    if (hasDetails && expanded) {
        Column(
            modifier = Modifier.padding(start = 36.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item.sources.forEach { source ->
                Text(
                    "${source.recipeTitle} — ${source.ingredient.name}, ${source.ingredient.amount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    HorizontalDivider()
}
