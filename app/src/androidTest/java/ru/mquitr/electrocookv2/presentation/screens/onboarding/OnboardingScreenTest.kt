package ru.mquitr.electrocookv2.presentation.screens.onboarding

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ru.mquitr.electrocookv2.ui.theme.ElectroCookAssistantTheme

class OnboardingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun nextBackAndFinish() {
        var finishes = 0
        composeRule.setContent {
            ElectroCookAssistantTheme(dynamicColor = false) {
                OnboardingScreen(onFinish = { finishes++ })
            }
        }
        composeRule.onNodeWithText("1 из 4").assertExists()
        composeRule.onNodeWithText("Далее").performClick()
        composeRule.onNodeWithText("2 из 4").assertExists()
        composeRule.onNodeWithText("Назад").performClick()
        composeRule.onNodeWithText("1 из 4").assertExists()
        repeat(3) {
            composeRule.onNodeWithText("Далее").performClick()
        }
        composeRule.onNodeWithText("4 из 4").assertExists()
        composeRule.runOnIdle { assertEquals(0, finishes) }
        composeRule.onNodeWithText("Начать").performClick()
        composeRule.runOnIdle { assertEquals(1, finishes) }
    }

    @Test
    fun skipFinishesWithoutVisitingAllPages() {
        var finishes = 0
        composeRule.setContent {
            ElectroCookAssistantTheme(darkTheme = true, dynamicColor = false) {
                OnboardingScreen(onFinish = { finishes++ })
            }
        }
        composeRule.onNodeWithText("Пропустить").performClick()
        composeRule.runOnIdle { assertEquals(1, finishes) }
    }
}
