package ru.mquitr.electrocookv2

import android.content.Intent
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
import java.time.Duration
import java.time.ZonedDateTime
import ru.mquitr.electrocookv2.data.notifications.ShoppingReminderScheduler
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

    private val openTodayState = mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openTodayState.value = intent.getBooleanExtra(EXTRA_OPEN_TODAY, false)
        intent.removeExtra(EXTRA_OPEN_TODAY)
    }

    override fun onResume() {
        super.onResume()
        todayPlanStore.refreshDate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        openTodayState.value = intent.getBooleanExtra(EXTRA_OPEN_TODAY, false)
        intent.removeExtra(EXTRA_OPEN_TODAY)

        enableEdgeToEdge()
        ShoppingReminderScheduler.scheduleIfEnabled(this)

        // Проверяем полночь, а также изменения системного времени во время работы.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    todayPlanStore.refreshDate()
                    val now = ZonedDateTime.now()
                    val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
                    delay(Duration.between(now, midnight).toMillis().coerceIn(1L, 60_000L))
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
                        openToday = openTodayState.value,
                        onTodayOpened = {
                            openTodayState.value = false
                        },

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

    companion object {
        const val EXTRA_OPEN_TODAY =
            "ru.mquitr.electrocookv2.extra.OPEN_TODAY"
    }
}
