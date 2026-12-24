package com.uniccomj.jivana.presentation.avatar

import android.content.res.Configuration
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.model.JiveEnergy
import com.uniccomj.jivana.domain.model.JiveMood
import com.uniccomj.jivana.domain.model.JiveSleepiness
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class JiveScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun visibleConditionShowsExistingSceneThreeDimensionsAndOneMessage() {
        show(
            JiveScreenState(
                condition = JiveCondition(
                    mood = JiveMood.HAPPY,
                    energy = JiveEnergy.VERY_TIRED,
                    sleepiness = JiveSleepiness.SLEEPY
                ),
                hasHistory = true,
                loading = false
            )
        )

        compose.onNodeWithTag("jive_room").assertIsDisplayed()
        compose.onNodeWithTag("jive_character").assertIsDisplayed()
        compose.onNodeWithTag("jive_condition_card").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.jive_mood_happy)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.jive_energy_very_tired)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.jive_sleepiness_sleepy)).assertIsDisplayed()
        compose.onAllNodesWithTag("jive_jive_message").assertCountEquals(1)
    }

    @Test
    fun sleepingHiddenAndNoHistoryChooseCurrentContextWithoutReturn() {
        show(
            JiveScreenState(
                condition = JiveCondition(sleepiness = JiveSleepiness.SLEEPING),
                hasHistory = true,
                loading = false
            )
        )
        compose.onNodeWithTag("jive_character").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.jive_message_jive_sleeping_1)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.jive_sleepiness_sleeping)).assertIsDisplayed()
    }

    @Test
    fun hiddenKeepsConfirmedDimensionsAndRemovesCharacter() {
        show(
            JiveScreenState(
                condition = JiveCondition(
                    mood = JiveMood.DEVASTATED,
                    energy = JiveEnergy.EXHAUSTED,
                    sleepiness = JiveSleepiness.VERY_SLEEPY,
                    hidden = true
                ),
                hasHistory = true,
                loading = false
            )
        )
        compose.onNodeWithTag("jive_character").assertDoesNotExist()
        compose.onNodeWithTag("jive_hidden").assertIsDisplayed()
        compose.onNodeWithText(text(R.string.jive_message_jive_hidden_explanation_1))
            .assertIsDisplayed()
        compose.onNodeWithText(text(R.string.jive_mood_devastated)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.jive_energy_exhausted)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.jive_sleepiness_very_sleepy)).assertIsDisplayed()
        compose.onAllNodesWithTag("jive_jive_message").assertCountEquals(1)
    }

    @Test
    fun initialReadShowsLoadingWithoutInventingConditionData() {
        show(JiveScreenState())
        compose.onNodeWithTag("jive_loading").assertIsDisplayed()
        compose.onNodeWithTag("jive_room").assertDoesNotExist()
    }

    @Test
    fun readErrorWithoutDataShowsRetryInsteadOfEmptyState() {
        show(JiveScreenState(loading = false, refreshFailed = true))
        compose.onNodeWithTag("jive_read_error").assertIsDisplayed()
        compose.onNodeWithTag("jive_condition_card").assertDoesNotExist()
    }

    @Test
    fun refreshFailureKeepsLastReliableDataAndNoHistoryUsesFirstStepCopy() {
        var retries = 0
        show(
            JiveScreenState(
                condition = JiveCondition(),
                hasHistory = false,
                loading = false,
                refreshFailed = true
            ),
            onRetry = { retries++ }
        )
        compose.onNodeWithText(text(R.string.jive_message_empty_1)).assertIsDisplayed()
        compose.onNodeWithTag("jive_condition_card").assertIsDisplayed()
        compose.onNodeWithTag("jive_refresh_error").assertIsDisplayed()
        compose.onNodeWithTag("jive_retry").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun polishRemainsReachableAt320DpAnd200PercentText() {
        showLocalizedNarrowScreen("pl")
    }

    @Test
    fun englishRemainsReachableAt320DpAnd200PercentText() {
        showLocalizedNarrowScreen("en")
    }

    private fun showLocalizedNarrowScreen(language: String) {
        compose.setContent {
            val configuration = Configuration(LocalConfiguration.current).apply {
                setLocales(LocaleList(Locale.forLanguageTag(language)))
                fontScale = 2f
            }
            val localized = compose.activity.createConfigurationContext(configuration)
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalResources provides localized.resources,
                LocalConfiguration provides configuration,
                LocalDensity provides Density(LocalDensity.current.density, 2f)
            ) {
                JivanaTheme {
                    Box(Modifier.width(320.dp).height(600.dp)) {
                        JiveScreen(
                            JiveScreenState(
                                condition = JiveCondition(
                                    mood = JiveMood.DEVASTATED,
                                    energy = JiveEnergy.EXHAUSTED,
                                    sleepiness = JiveSleepiness.SLEEPING,
                                    hidden = true
                                ),
                                hasHistory = true,
                                loading = false
                            ),
                            onRetry = {},
                            onBackToHabit = {}
                        )
                    }
                }
            }
        }
        compose.onNodeWithTag("jive_condition_card").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("jive_back_to_habit").performScrollTo().assertIsDisplayed()
    }

    private fun show(state: JiveScreenState, onRetry: () -> Unit = {}) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            JivanaTheme {
                Box(Modifier.width(411.dp).height(900.dp)) {
                    JiveScreen(state, onRetry, {})
                }
            }
        }
        settle()
    }

    private fun settle() {
        compose.mainClock.advanceTimeBy(900)
        compose.waitForIdle()
    }

    private fun text(id: Int) = compose.activity.getString(id)
}
