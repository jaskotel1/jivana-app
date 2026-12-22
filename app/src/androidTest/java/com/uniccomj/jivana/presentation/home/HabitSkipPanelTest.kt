package com.uniccomj.jivana.presentation.home

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkip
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
            HabitSkipState("cycle", 1, listOf(period), emptyList(), period, monday, true, true)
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
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        val onChange: (
                            HabitSkip,
                            Boolean,
                            String
                        ) -> Unit = { skip, enabled, token ->
                            val corrected = period.copy(
                                skipCount = if (enabled) 1 else 0,
                                settledOn = monday.plusWeeks(1)
                            )
                            val change = HabitSkipChange(token, skip, monday, enabled)
                            state = state.copy(
                                periods = listOf(corrected),
                                currentPeriod = corrected,
                                history = state.history + change
                            )
                        }
                        HomeWeeklyProgress(
                            HabitSchedule.WeeklyTarget(3),
                            checkNotNull(state.currentPeriod)
                        )
                        HabitSkipAction(state, false, onChange)
                        SkipHistory(state, false, onChange)
                    }
                }
            }
        }
        compose.onNodeWithContentDescription(
            "Neutral Skip remaining: 1 of 1",
            useUnmergedTree = true
        )
            .assertIsDisplayed()
        compose.onNodeWithTag("habit_skip_open").performScrollTo().performClick()
        compose.onNodeWithTag("habit_skip_confirm").performClick()
        compose.onNodeWithText("Conditional success with Skip").assertIsDisplayed()
        compose.onNodeWithText(
            "Actual completions 2 · Skip units 1 · Required after Skip 2"
        ).assertIsDisplayed()
        compose.onNodeWithTag("habit_skip_open").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Skip limit reached: 1", useUnmergedTree = true)
            .performScrollTo().assertIsDisplayed()
        compose.runOnIdle { language = "pl" }
        compose.onNodeWithText("Sukces warunkowy dzięki Skip").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Cofnij Skip").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithContentDescription(
            "Pozostała 1 z 1 jednostek Skip",
            useUnmergedTree = true
        )
            .performScrollTo().assertIsDisplayed()
        compose.runOnIdle { state = state.copy(limit = 0) }
        compose.onNodeWithContentDescription(
            "W tym cyklu nie ma jednostek Skip (limit: 0).",
            useUnmergedTree = true
        )
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("habit_skip_open").assertIsNotEnabled()
    }
}
