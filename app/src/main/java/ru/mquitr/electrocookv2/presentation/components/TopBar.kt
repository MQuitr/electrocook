package ru.mquitr.electrocookv2.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import ru.mquitr.electrocookv2.R
import ru.mquitr.electrocookv2.presentation.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBar(
    currentRoute: String,
    onPackagesClick: () -> Unit,
    onDeliveryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit
) {

    var expanded by remember {
        mutableStateOf(false)
    }

    TopAppBar(

        title = {

            when (currentRoute) {

                Screen.Home.route -> {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Screen.Search.route -> {
                    Text("Поиск")
                }

                Screen.Favorites.route -> {
                    Text("Избранное")
                }

                Screen.Today.route -> {
                    Text("Готовлю сегодня")
                }

                Screen.Delivery.route -> {
                    Text("Заказ продуктов")
                }

                Screen.Packages.route -> {
                    Text("Пакеты рецептов")
                }

                Screen.Settings.route -> {
                    Text("Настройки")
                }

                Screen.About.route -> {
                    Text("О приложении")
                }

                else -> {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },

        actions = {

            IconButton(
                onClick = {
                    expanded = true
                }
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Меню"
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = {
                    expanded = false
                }
            ) {

                DropdownMenuItem(
                    text = { Text("Заказать продукты") },
                    leadingIcon = { Icon(Icons.Default.ShoppingCart, contentDescription = null) },
                    onClick = {
                        expanded = false
                        onDeliveryClick()
                    }
                )

                DropdownMenuItem(
                    text = { Text("Пакеты рецептов") },
                    leadingIcon = { Icon(Icons.Default.Inventory2, contentDescription = null) },
                    onClick = {
                        expanded = false
                        onPackagesClick()
                    }
                )

                DropdownMenuItem(
                    text = { Text("Настройки") },
                    leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    onClick = {
                        expanded = false
                        onSettingsClick()
                    }
                )

                DropdownMenuItem(
                    text = { Text("О приложении") },
                    leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                    onClick = {
                        expanded = false
                        onAboutClick()
                    }
                )
            }
        }
    )
}