
package ru.mquitr.electrocookv2.presentation.screens.recipe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ru.mquitr.electrocookv2.data.preferences.FavoritesPreferences
import ru.mquitr.electrocookv2.domain.model.Recipe

@Composable
fun RecipeDetailsScreen(
    recipe: Recipe,
    isPlannedToday: Boolean = false,
    onTodaySelectionChanged: ((Boolean) -> Unit)? = null
) {

    val context = LocalContext.current

    val favoritesPreferences = remember(context) {
        FavoritesPreferences(context)
    }

    var isFavorite by remember(recipe.id) {
        mutableStateOf(
            favoritesPreferences.isFavorite(recipe.id)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),

        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Text(
                text = recipe.title,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = {

                    favoritesPreferences.toggleFavorite(
                        recipe.id
                    )

                    isFavorite =
                        favoritesPreferences.isFavorite(
                            recipe.id
                        )
                }
            ) {

                Icon(
                    imageVector =
                        if (isFavorite) {
                            Icons.Filled.Favorite
                        } else {
                            Icons.Outlined.FavoriteBorder
                        },

                    contentDescription =
                        if (isFavorite) {
                            "Удалить из избранного"
                        } else {
                            "Добавить в избранное"
                        }
                )
            }
        }

        if (onTodaySelectionChanged != null) {
            if (isPlannedToday) {
                OutlinedButton(
                    onClick = { onTodaySelectionChanged(false) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Убрать из плана на сегодня") }
            } else {
                Button(
                    onClick = { onTodaySelectionChanged(true) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Готовить сегодня") }
            }
        }

        // Основная фотография блюда.
        recipe.imageUrl?.let { imageUri ->

            AsyncImage(
                model = imageUri,

                contentDescription =
                    "Фотография блюда: ${recipe.title}",

                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(16.dp)),

                contentScale = ContentScale.Crop
            )
        }

        Text(
            text = recipe.description,
            style = MaterialTheme.typography.bodyLarge
        )

        Spacer(
            modifier = Modifier.height(4.dp)
        )

        Text("Калории: ${recipe.calories} ккал")
        Text("Белки: ${recipe.proteins} г")
        Text("Жиры: ${recipe.fats} г")
        Text("Углеводы: ${recipe.carbs} г")

        Spacer(
            modifier = Modifier.height(4.dp)
        )

        Text(
            "Время приготовления: ${recipe.cookingTime} мин"
        )

        Text(
            "Количество порций: ${recipe.servings}"
        )

        HorizontalDivider()

        Text(
            text = "Ингредиенты",
            style = MaterialTheme.typography.titleLarge
        )

        recipe.ingredients.forEach { ingredient ->

            Text(
                text = "• ${ingredient.name} — ${ingredient.amount}"
            )
        }

        HorizontalDivider()

        Text(
            text = "Приготовление",
            style = MaterialTheme.typography.titleLarge
        )

        recipe.steps.forEach { step ->

            Text(
                text = "${step.stepNumber}. ${step.description}",
                style = MaterialTheme.typography.bodyLarge
            )

            // Фотография отдельного шага.
            // Отображается только при наличии файла.
            step.imageUrl?.let { imageUri ->

                AsyncImage(
                    model = imageUri,

                    contentDescription =
                        "Фотография шага ${step.stepNumber}",

                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(12.dp)),

                    contentScale = ContentScale.Crop
                )
            }

            Spacer(
                modifier = Modifier.height(8.dp)
            )
        }
    }
}
