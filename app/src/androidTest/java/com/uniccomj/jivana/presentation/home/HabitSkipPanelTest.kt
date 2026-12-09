package com.uniccomj.jivana.presentation.home

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitSkipChange
import com.uniccomj.jivana.domain.model.HabitSkipState
import java.time.LocalDate
import java.util.Locale
import org.junit.Rule
import org.junit.Test

class HabitSkipPanelTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun localizedPanelShowsActualCountsConditionalSuccessAndAnExhaustedAllowance() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val monday = LocalDate.of(2026, 1, 5)
        val period = HabitPeriod(HabitPeriodId("cycle", monday), monday.plusDays(6), 7, 2, 3)
        var state by mutableStateOf(
            HabitSkipState("cycle", 1, listOf(period), emptyList(), period, true)
        )
        var language by mutableStateOf("en")
        compose.setContent {
            val config = Configuration(context.resources.configuration).apply {
                setLocale(Locale.forLanguageTag(language))
            }
            val localized = context.createConfigurationContext(config)
            CompositionLocalProvider(
                LocalConfiguration provides config,
                LocalContext provides localized
            ) {
                JivanaTheme {
                    HabitSkipPanel(state, false, null) { skip, enabled ->
                        val corrected = period.copy(
                            skipCount = if (enabled) 1 else 0,
                            settledOn = monday.plusWeeks(1)
                        )
                        state = state.copy(
                            remaining = if (enabled) 0 else 1,
                            periods = listOf(corrected),
                            currentPeriod = corrected,
                            history =
                                state.history + HabitSkipChange("request", skip, monday, enabled)
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("Neutral Skips remaining 1").assertIsDisplayed()
        compose.onNodeWithTag("habit_skip_open").performClick()
        compose.onNodeWithTag("habit_skip_confirm").performClick()
        compose.onNodeWithText("Conditional success with Skip").assertIsDisplayed()
        compose.onNodeWithText(
            "Actual completions 2 · original target 3 · target after Skip 2"
        ).assertIsDisplayed()
        compose.onNodeWithTag("habit_skip_open").assertIsNotEnabled()
        compose.runOnIdle { language = "pl" }
        compose.onNodeWithText("Sukces warunkowy dzięki Skip").assertIsDisplayed()
        compose.onNodeWithText("Cofnij Skip").performClick()
        compose.onNodeWithText("Pozostałe neutralne Skip 1").assertIsDisplayed()
    }
}
