package ru.mquitr.electrocookv2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.mquitr.electrocookv2.data.preferences.OnboardingPreferences
import ru.mquitr.electrocookv2.data.preferences.ThemePreferences
import ru.mquitr.electrocookv2.data.preferences.TodayPlanStore
import ru.mquitr.electrocookv2.presentation.navigation.App
import ru.mquitr.electrocookv2.presentation.screens.onboarding.OnboardingScreen
import ru.mquitr.electrocookv2.ui.theme.ElectroCookAssistantTheme

class MainActivity : ComponentActivity() {

    private val todayPlanStore by lazy {
        TodayPlanStore(this)
    }

    override fun onResume() {
        super.onResume()
        todayPlanStore.refreshDate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        // Проверяем дату только пока Activity видима.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    todayPlanStore.refreshDate()
                    delay(1000)
                }
            }
        }

        setContent {

            val preferences = remember {
                ThemePreferences(this)
            }

            val onboardingPreferences = remember {
                OnboardingPreferences(this)
            }
            var showOnboarding by remember {
                mutableStateOf(!onboardingPreferences.isCompleted())
            }

            var darkTheme by remember {
                mutableStateOf(
                    preferences.isDarkTheme()
                )
            }

            // Синхронизация системных панелей
            // с текущей темой приложения.
            SideEffect {

                val controller =
                    WindowCompat.getInsetsController(
                        window,
                        window.decorView
                    )

                controller.isAppearanceLightStatusBars =
                    !darkTheme

                controller.isAppearanceLightNavigationBars =
                    !darkTheme
            }

            ElectroCookAssistantTheme(
                darkTheme = darkTheme
            ) {

                if (showOnboarding) {
                    OnboardingScreen(
                        modifier = Modifier.safeDrawingPadding(),
                        onFinish = {
                            onboardingPreferences.markCompleted()
                            showOnboarding = false
                        }
                    )
                } else {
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
}
