package ru.mquitr.electrocookv2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.mquitr.electrocookv2.presentation.navigation.App
import ru.mquitr.electrocookv2.ui.theme.ElectroCookAssistantTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import ru.mquitr.electrocookv2.data.preferences.ThemePreferences
import ru.mquitr.electrocookv2.data.preferences.TodayPlanStore
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val todayPlanStore by lazy { TodayPlanStore(this) }

    override fun onResume() {
        super.onResume()
        todayPlanStore.refreshDate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        // Проверяем дату только пока Activity видима; фоновые службы не нужны.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    todayPlanStore.refreshDate()
                    delay(1000)
                }
            }
        }

        setContent {

            val preferences =
                ThemePreferences(this)

            var darkTheme by remember {
                mutableStateOf(
                    preferences.isDarkTheme()
                )
            }

            ElectroCookAssistantTheme(
                darkTheme = darkTheme
            ) {

                App(
                    darkTheme = darkTheme,
                    todayPlanStore = todayPlanStore,

                    onThemeChanged = { enabled ->

                        darkTheme = enabled

                        preferences.saveDarkTheme(
                            enabled
                        )
                    }
                )
            }
        }
    }
}