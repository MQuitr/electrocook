package ru.mquitr.electrocookv2.presentation.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.mquitr.electrocookv2.presentation.components.ElectroCookLogo

private data class WelcomePage(
    val title: String,
    val description: String,
    val tip: String,
    val icon: ImageVector? = null
)

private val pages = listOf(
    WelcomePage(
        title = "Добро пожаловать в «Кулинарный ассистент»!",
        description = "Кулинарный ассистент для поиска рецептов, планирования покупок и приготовления любимых блюд.",
        tip = "Здесь всё необходимое для готовки собрано в одном приложении."
    ),
    WelcomePage(
        title = "Рецепты всегда под рукой",
        description = "Загружайте тематические пакеты с рецептами, фотографиями и пошаговыми инструкциями. После загрузки они доступны без подключения к серверу.",
        tip = "Откройте меню → Пакеты рецептов. Для загрузки и обновления нужен доступ к серверу.",
        icon = Icons.Filled.FileDownload
    ),
    WelcomePage(
        title = "Найдите подходящее блюдо",
        description = "Ищите рецепты по названию и фильтрам, сохраняйте понравившиеся блюда в избранное. Голосовой ввод доступен, если на устройстве установлен сервис распознавания речи.",
        tip = "Голосовое распознавание может требовать подключения к интернету.",
        icon = Icons.Filled.Search
    ),
    WelcomePage(
        title = "Планируйте и готовьте",
        description = "Добавляйте рецепты в раздел «Сегодня». Приложение объединит ингредиенты в список покупок. Отмечайте купленные продукты и переходите к приготовлению.",
        tip = "Дневной план автоматически очищается при смене календарного дня.",
        icon = Icons.Filled.ShoppingCart
    )
)

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    isReplay: Boolean = false
) {
    var pageIndex by rememberSaveable { mutableIntStateOf(0) }
    val page = pages[pageIndex]
    val lastPage = pageIndex == pages.lastIndex

    // На первой странице первого запуска системная кнопка «Назад» закрывает
    // Activity, не отмечая знакомство завершённым. При повторном просмотре
    // она возвращает пользователя в раздел «О приложении».
    BackHandler(enabled = pageIndex > 0 || isReplay) {
        if (pageIndex > 0) pageIndex-- else onFinish()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Кулинарный ассистент",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onFinish) {
                    Text(if (isReplay) "Закрыть" else "Пропустить")
                }
            }

            // Прокручивается только содержание страницы, кнопки всегда доступны.
            key(pageIndex) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (page.icon == null) {
                        ElectroCookLogo(modifier = Modifier.size(144.dp))
                    } else {
                        Surface(
                            modifier = Modifier.size(144.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = page.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(72.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = page.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = page.tip,
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                pages.indices.forEach { index ->
                    Box(
                        modifier = Modifier
                            .size(width = if (index == pageIndex) 24.dp else 8.dp, height = 8.dp)
                            .background(
                                if (index == pageIndex) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                CircleShape
                            )
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${pageIndex + 1} из ${pages.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    enabled = pageIndex > 0,
                    onClick = { if (pageIndex > 0) pageIndex-- }
                ) {
                    Text("Назад")
                }
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (pageIndex == pages.lastIndex) onFinish() else pageIndex++
                    }
                ) {
                    Text(if (lastPage) {
                        if (isReplay) "Готово" else "Начать"
                    } else "Далее")
                }
            }
        }
    }
}
