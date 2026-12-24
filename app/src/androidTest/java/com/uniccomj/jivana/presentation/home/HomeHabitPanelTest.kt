package com.uniccomj.jivana.presentation.home

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitAllowance
import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitCreationBlock
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCyclePause
import com.uniccomj.jivana.domain.model.HabitCyclePolicySnapshot
import com.uniccomj.jivana.domain.model.HabitCycleState
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkipState
import com.uniccomj.jivana.domain.model.HomeHabit
import com.uniccomj.jivana.domain.model.HomeHabitCycle
import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.repository.HabitPauseRejection
import com.uniccomj.jivana.domain.repository.HomeHabitAction
import com.uniccomj.jivana.domain.repository.HomeHabitContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class HomeHabitPanelTest {
    @get:Rule
    val compose = createComposeRule()
    private val date = LocalDate.of(2026, 11, 26)
    private val water = Habit("water", "Water", null, HabitSchedule.Daily, date.minusDays(25))
    private val read = water.copy(
        id = "read",
        name = "Read",
        schedule = HabitSchedule.WeeklyTarget(3)
    )

    @Test
    fun profileOverCapacityPreservesBothHabitsAndBindsArchiveToSelectedCycle() {
        var state by mutableStateOf(stateFor(project(water), project(read)))
        var action: Pair<HomeHabitContext, HomeHabitAction>? = null
        compose.setContent {
            LocalizedPanel("en") {
                HomeHabitPanel(
                    state,
                    { error("Creation is unavailable") },
                    { state = state.copy(selectedHabitId = it) },
                    { context, command -> action = context to command },
                    {}
                )
            }
        }
        compose.onNodeWithTag("habit_create_open").assertDoesNotExist()
        compose.onNodeWithTag("habit_selector").performClick()
        compose.onNodeWithTag("habit_select_read").performClick()
        compose.onNodeWithTag("habit_active_name").assertTextContains("Read")
        compose.onNodeWithTag("habit_options").performClick()
        compose.onNodeWithTag("habit_archive_open").performClick()
        compose.runOnIdle { assertNull(action) }
        compose.onNodeWithTag("habit_manage_confirm").performClick()
        compose.runOnIdle {
            assertEquals("read" to "cycle-read", action?.first?.let { it.habitId to it.cycleId })
            assertEquals(HomeHabitAction.Archive, action?.second)
            assertEquals(2, state.snapshot?.habits?.size)
        }
    }

    @Test
    fun fullCapacityExplanationIsLocalizedAndOlderHabitCanStartFirstCycle() {
        var requested: HomeHabitAction? = null
        var language by mutableStateOf("en")
        compose.setContent {
            LocalizedPanel(language) {
                HomeHabitPanel(
                    stateFor(HomeHabit(water, null, canArchive = true, canStartFirstCycle = true)),
                    {},
                    {},
                    { _, command -> requested = command },
                    {}
                )
            }
        }
        compose.onNodeWithText("All habit slots are in use. Archive a habit to free a slot.")
            .performScrollTo().assertIsDisplayed()
        compose.runOnIdle { language = "pl" }
        compose.onNodeWithText(
            "Wszystkie miejsca są zajęte. Zarchiwizuj nawyk, aby zwolnić miejsce."
        )
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Rozpocznij cykl 60-dniowy").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(HomeHabitAction.StartFirstCycle, requested) }
    }

    @Test
    fun pausedCardAllowsEarlierCorrectionAndKeepsTheResumeActionAtThePauseLimit() {
        var state by mutableStateOf(stateFor(project(water)))
        var requested: Pair<HomeHabitContext, HomeHabitAction>? = null
        var language by mutableStateOf("en")
        compose.setContent {
            LocalizedPanel(language) {
                HomeHabitPanel(state, {
                }, {}, { context, command -> requested = context to command }, {})
            }
        }
        compose.onNodeWithContentDescription("Pause remaining: 1 of 1", useUnmergedTree = true)
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("habit_pause_open").performScrollTo().performClick()
        compose.runOnIdle { assertNull(requested) }
        compose.onNodeWithTag("habit_pause_confirm").performClick()
        compose.runOnIdle {
            assertEquals(HomeHabitAction.Pause, requested?.second)
            state = stateFor(project(water, paused = true))
            language = "pl"
            requested = null
        }
        compose.onNodeWithText(
            "W pauzie od",
            substring = true
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("habit_cycle_progress")
            .assertTextContains("Osiągnięto 25 z 60")
        compose.onNodeWithTag("habit_pause_open").assertIsNotEnabled()
        compose.onNodeWithContentDescription(
            "Wykorzystano limit pauz: 1",
            substring = true,
            useUnmergedTree = true
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("habit_correct_open").performScrollTo().performClick()
        compose.onNodeWithTag("habit_correct_save").assertIsNotEnabled()
        compose.onNodeWithTag("habit_correct_date").performClick()
        val earlier = date.minusDays(1)
        compose.onNodeWithTag("habit_correct_date_$earlier").performClick()
        compose.onNodeWithTag("habit_correct_save").assertIsEnabled().performClick()
        compose.runOnIdle {
            assertEquals("cycle-water", requested?.first?.cycleId)
            assertEquals(HomeHabitAction.Completion(earlier, true), requested?.second)
        }
        compose.onNodeWithTag("habit_resume").performScrollTo().assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(HomeHabitAction.Resume(date), requested?.second) }
    }

    @Test
    fun completionRemainsOneTapAndDisabledUntilTheCommittedSnapshot() {
        var state by mutableStateOf(stateFor(project(water)))
        var requests = 0
        compose.setContent {
            LocalizedPanel("en") {
                HomeHabitPanel(state, {}, {}, { context, action ->
                    requests++
                    state = state.copy(pending = HomePendingAction(context, action))
                }, {})
            }
        }
        val completion = compose.onNodeWithTag("habit_complete")
        completion.performScrollTo().assertIsEnabled().performClick()
        completion.assertIsNotEnabled()
        compose.runOnIdle {
            assertEquals(1, requests)
            state = stateFor(project(water, completed = true))
        }
        completion.assertIsNotEnabled()
        compose.onNodeWithText("Completed today").assertIsDisplayed()
        compose.runOnIdle { assertEquals(1, requests) }
    }

    private fun stateFor(vararg habits: HomeHabit) = HomeUiState(
        snapshot = HomeHabitSnapshot(
            date,
            habits.toList(),
            HabitCapacity(
                1,
                habits.size,
                25,
                null,
                null,
                emptyList(),
                if (habits.size > 1) HabitCreationBlock.OVER_CAPACITY else HabitCreationBlock.FULL
            ),
            JiveCondition(),
            0,
            null,
            ZoneId.of("Europe/Warsaw"),
            emptyMap()
        ),
        reading = false
    )

    private fun project(
        habit: Habit,
        paused: Boolean = false,
        completed: Boolean = false
    ): HomeHabit {
        val cycle = HabitCycle(
            "cycle-${habit.id}",
            habit.id,
            habit.startDate,
            HabitCyclePolicySnapshot(5, 1),
            pauses = if (paused) listOf(HabitCyclePause(date)) else emptyList(),
            schedule = habit.schedule
        )
        val state = HabitCycleState(
            cycle.id,
            cycle.progressOn(date),
            HabitAllowance(1, if (paused) 1 else 0),
            HabitPauseRejection.INACTIVE_CYCLE.takeIf { paused },
            null
        )
        val skip = HabitSkipState(cycle.id, 5, emptyList(), emptyList(), null, date, true, !paused)
        return HomeHabit(
            habit,
            HomeHabitCycle(
                cycle,
                state,
                skip,
                if (completed) setOf(date) else emptySet(),
                date,
                0,
                null,
                0
            ),
            canArchive = true,
            canStartFirstCycle = false
        )
    }

    @Composable
    private fun LocalizedPanel(language: String, content: @Composable () -> Unit) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(language))
        }
        CompositionLocalProvider(
            LocalConfiguration provides config,
            LocalContext provides context.createConfigurationContext(config)
        ) {
            JivanaTheme { Column(Modifier.verticalScroll(rememberScrollState())) { content() } }
        }
    }
}
