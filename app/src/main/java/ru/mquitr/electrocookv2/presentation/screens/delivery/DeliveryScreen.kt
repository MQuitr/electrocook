package ru.mquitr.electrocookv2.presentation.screens.delivery

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun DeliveryScreen() {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Продукты для ваших блюд", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Выберите удобный сервис доставки. Нажмите на баннер или выберите магазин приложений.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        DeliveryBanner(
            name = "Самокат",
            description = "Быстрая доставка продуктов и готовой еды",
            icon = Icons.Default.ShoppingBasket,
            accent = true,
            onGooglePlay = { openStore(context, "ru.sbcs.store", googlePlay = true) },
            onRuStore = { openStore(context, "ru.sbcs.store", googlePlay = false) }
        )
        DeliveryBanner(
            name = "ВкусВилл",
            description = "Продукты, свежая еда и готовые блюда",
            icon = Icons.Default.Storefront,
            accent = false,
            onGooglePlay = { openStore(context, "ru.vkusvill", googlePlay = true) },
            onRuStore = { openStore(context, "ru.vkusvill", googlePlay = false) }
        )
        DeliveryBanner(
            name = "Яндекс Еда",
            description = "Продукты из магазинов и доставка готовой еды",
            icon = Icons.Default.Restaurant,
            accent = true,
            onGooglePlay = { openStore(context, "ru.foodfox.client", googlePlay = true) },
            onRuStore = { openStore(context, "ru.foodfox.client", googlePlay = false) }
        )
        DeliveryBanner(
            name = "Магнит Доставка",
            description = "Продукты, товары для дома и самовывоз",
            icon = Icons.Default.LocalGroceryStore,
            accent = false,
            onGooglePlay = { openStore(context, "ru.tander.magnit", googlePlay = true) },
            onRuStore = { openStore(context, "ru.tander.magnit", googlePlay = false) }
        )
        DeliveryBanner(
            name = "Монетка Доставка",
            description = "Продукты, готовая еда, скидки и акции",
            icon = Icons.Default.ShoppingCart,
            accent = true,
            onGooglePlay = { openStore(context, "ru.mntk.dostavka.prod", googlePlay = true) },
            onRuStore = { openStore(context, "ru.mntk.dostavka.prod", googlePlay = false) }
        )
        DeliveryBanner(
            name = "Перекрёсток Доставка",
            description = "Доставка продуктов из ближайшего магазина",
            icon = Icons.Default.Store,
            accent = false,
            onGooglePlay = { openStore(context, "ru.perekrestok.app", googlePlay = true) },
            onRuStore = { openStore(context, "ru.perekrestok.app", googlePlay = false) }
        )

        Text(
            "«Кулинарный ассистент» не связан с перечисленными сервисами, не оформляет заказ и не передаёт им список покупок. Доступность доставки зависит от региона и адреса пользователя.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DeliveryBanner(
    name: String,
    description: String,
    icon: ImageVector,
    accent: Boolean,
    onGooglePlay: () -> Unit,
    onRuStore: () -> Unit
) {
    Card(
        onClick = onGooglePlay,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (accent) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = if (accent) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onTertiaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(icon, contentDescription = null)
                Text(name, style = MaterialTheme.typography.titleLarge)
            }
            Text(description, style = MaterialTheme.typography.bodyMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StoreButton("Google Play", onGooglePlay, Modifier.weight(1f))
                StoreButton("RuStore", onRuStore, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StoreButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surface,
            contentColor = colors.onSurface
        ),
        border = BorderStroke(1.dp, colors.onSurface)
    ) {
        Text(label)
    }
}

private fun openStore(context: Context, packageName: String, googlePlay: Boolean) {
    val storeIntent = if (googlePlay) {
        Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
            .setPackage("com.android.vending")
    } else {
        Intent(
            Intent.ACTION_VIEW,
            Uri.parse("rustore://apps.rustore.ru/app/$packageName")
        ).setPackage("ru.vk.store")
    }

    val fallbackUrl = if (googlePlay) {
        "https://play.google.com/store/apps/details?id=$packageName"
    } else {
        "https://www.rustore.ru/catalog/app/$packageName"
    }

    fun launch(intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    if (!launch(storeIntent) && !launch(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)))) {
        Toast.makeText(context, "Не удалось открыть магазин приложений", Toast.LENGTH_SHORT).show()
    }
}
