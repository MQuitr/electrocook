package ru.mquitr.electrocookv2.presentation.screens.settings

import android.Manifest
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ru.mquitr.electrocookv2.data.local.ElectroCookDatabase
import ru.mquitr.electrocookv2.data.notifications.ShoppingReminderScheduler
import ru.mquitr.electrocookv2.data.network.ServerAddress
import ru.mquitr.electrocookv2.data.network.ServerHealthClient
import ru.mquitr.electrocookv2.data.preferences.ServerPreferences
import ru.mquitr.electrocookv2.data.preferences.ShoppingReminderPreferences
import java.util.Locale

@Composable
fun SettingsScreen(
    darkTheme: Boolean,
    onThemeChanged: (Boolean) -> Unit,
    onManagePackagesClick: () -> Unit
) {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val database = remember(context) {
        ElectroCookDatabase.getInstance(context)
    }

    val dao = remember(database) {
        database.recipesDao()
    }

    val installedPackages by remember(dao) {
        dao.observeInstalledPackages()
    }.collectAsState(initial = emptyList())

    val serverPreferences = remember(context) {
        ServerPreferences(context)
    }

    var serverUrl by remember(serverPreferences) {
        mutableStateOf(serverPreferences.getServerUrl())
    }

    var connectionMessage by remember {
        mutableStateOf<String?>(null)
    }

    var isChecking by remember {
        mutableStateOf(false)
    }

    val reminderPreferences = remember(context) {
        ShoppingReminderPreferences(context)
    }
    var reminderEnabled by remember(reminderPreferences) {
        mutableStateOf(reminderPreferences.isEnabled())
    }
    var reminderHour by remember(reminderPreferences) {
        mutableIntStateOf(reminderPreferences.getHour())
    }
    var reminderMinute by remember(reminderPreferences) {
        mutableIntStateOf(reminderPreferences.getMinute())
    }
    var reminderPermissionMessage by remember {
        mutableStateOf<String?>(null)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var notificationsAllowed by remember(context) {
        mutableStateOf(ShoppingReminderScheduler.notificationsAllowed(context))
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsAllowed = ShoppingReminderScheduler.notificationsAllowed(context)
                if (notificationsAllowed) reminderPermissionMessage = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsAllowed = ShoppingReminderScheduler.notificationsAllowed(context)
        if (granted) {
            reminderPreferences.setEnabled(true)
            reminderEnabled = true
            reminderPermissionMessage = null
            ShoppingReminderScheduler.schedule(context, reminderHour, reminderMinute)
        } else {
            reminderPreferences.setEnabled(false)
            reminderEnabled = false
            reminderPermissionMessage = "Разрешение на уведомления не предоставлено. Его можно включить в настройках Android."
            ShoppingReminderScheduler.cancel(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Text(
            text = "Внешний вид",
            style = MaterialTheme.typography.titleMedium
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Text(
                text = "Тёмная тема",
                style = MaterialTheme.typography.bodyLarge
            )

            Switch(
                checked = darkTheme,
                onCheckedChange = onThemeChanged
            )
        }

        HorizontalDivider()

        Text(
            text = "Напоминания о покупках",
            style = MaterialTheme.typography.titleMedium
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ежедневное напоминание",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "Только если в плане остались незакупленные продукты.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = reminderEnabled,
                onCheckedChange = { enabled ->
                    notificationsAllowed = ShoppingReminderScheduler.notificationsAllowed(context)
                    if (!enabled) {
                        reminderPreferences.setEnabled(false)
                        reminderEnabled = false
                        reminderPermissionMessage = null
                        ShoppingReminderScheduler.cancel(context)
                    } else if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(
                            Manifest.permission.POST_NOTIFICATIONS
                        )
                    } else {
                        reminderPreferences.setEnabled(true)
                        reminderEnabled = true
                        reminderPermissionMessage = null
                        ShoppingReminderScheduler.schedule(
                            context,
                            reminderHour,
                            reminderMinute
                        )
                    }
                }
            )
        }

        OutlinedButton(
            onClick = {
                TimePickerDialog(
                    context,
                    { _, selectedHour, selectedMinute ->
                        reminderPreferences.setTime(selectedHour, selectedMinute)
                        reminderHour = selectedHour
                        reminderMinute = selectedMinute
                        if (reminderEnabled) {
                            ShoppingReminderScheduler.schedule(
                                context,
                                selectedHour,
                                selectedMinute
                            )
                        }
                    },
                    reminderHour,
                    reminderMinute,
                    true
                ).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Время напоминания: " +
                        String.format(Locale.ROOT, "%02d:%02d", reminderHour, reminderMinute)
            )
        }

        Text(
            "Android может доставлять напоминание позже выбранного времени, например при энергосбережении.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val permissionWarning = reminderPermissionMessage ?: if (reminderEnabled && !notificationsAllowed) {
            "Уведомления отключены в настройках Android. Разрешите их для приложения «Кулинарный ассистент»."
        } else null
        permissionWarning?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            OutlinedButton(
                onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        })
                    } catch (_: ActivityNotFoundException) {
                        reminderPermissionMessage = "Откройте настройки уведомлений приложения вручную."
                    } catch (_: SecurityException) {
                        reminderPermissionMessage = "Откройте настройки уведомлений приложения вручную."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Настройки уведомлений Android") }
        }

        HorizontalDivider()

        Text(
            text = "Пакеты рецептов",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = "Установлено пакетов: ${installedPackages.size}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedButton(
            onClick = onManagePackagesClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Управление пакетами")
        }

        HorizontalDivider()

        Text(
            text = "Подключение к серверу",
            style = MaterialTheme.typography.titleMedium
        )

        Text(
            text = "Адрес компьютера с ElectroCookServer",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = serverUrl,
            onValueChange = {
                serverUrl = it
                connectionMessage = null
            },
            label = {
                Text("Адрес сервера")
            },
            singleLine = true,
            enabled = !isChecking,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {

                val validation = runCatching { ServerAddress.normalize(serverUrl) }
                val address = validation.getOrNull()

                if (address == null) {
                    connectionMessage = validation.exceptionOrNull()?.message
                        ?: "Некорректный адрес сервера"
                } else {
                    serverPreferences.saveServerUrl(address)
                    serverUrl = address
                    connectionMessage = null
                    isChecking = true

                    scope.launch {

                        try {

                            val serverInfo =
                                ServerHealthClient.checkConnection(
                                    address
                                )

                            connectionMessage =
                                "Подключение успешно: $serverInfo"

                        } catch (
                            exception: CancellationException
                        ) {
                            throw exception

                        } catch (exception: Exception) {

                            connectionMessage =
                                "Адрес сохранён. Нет соединения: " +
                                        (exception.localizedMessage
                                            ?: "неизвестная ошибка")

                        } finally {
                            isChecking = false
                        }
                    }
                }
            },
            enabled = !isChecking,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Сохранить и проверить")
        }

        if (isChecking) {
            CircularProgressIndicator()
        }

        connectionMessage?.let { message ->

            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Text(
            text = "Для эмулятора: http://10.0.2.2:8080. " +
                    "Для физического телефона укажите " +
                    "локальный IP-адрес компьютера. HTTP разрешён только " +
                    "для локальных IP-адресов; используйте доверенную сеть. " +
                    "Для внешнего сервера необходим HTTPS.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
