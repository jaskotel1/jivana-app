package com.uniccomj.jivana.presentation.cyclecompletion

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.repository.RoomHabitCycleRepository
import com.uniccomj.jivana.data.repository.RoomHabitHistoryRepository
import com.uniccomj.jivana.data.repository.RoomHabitRepository
import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitCyclePolicySnapshot
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.time.BusinessTime
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import com.uniccomj.jivana.domain.usecase.ManageCompletedCycleUseCase
import com.uniccomj.jivana.presentation.navigation.CycleIdArgument
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CycleSummaryScreenTest {
    @get:Rule val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, JivanaDatabase::class.java).build()
    private val start = LocalDate.of(2026, 1, 5)
    private val now = start.plusDays(60)
    private val policy = HabitCyclePolicySnapshot(3, 2)

    @After
    fun closeFixture() = db.close()

    @Test
    fun ratingAndContinuationLeaveTheIndependentAddActionAvailable() {
        val source = prepare()
        var catalogOpened = 0
        show(source, onAdd = { catalogOpened++ })
        waitFor("cycle_save_rating")
        compose.onNodeWithText(context.getString(R.string.cycle_summary_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.cycle_summary_completed))
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.cycle_jive_hidden)).assertExists()
        compose.onNodeWithTag("cycle_save_rating").performScrollTo().assertIsNotEnabled()
        val manageable = compose.onNodeWithText(context.getString(R.string.cycle_manageable))
        manageable.performScrollTo().assertIsNotSelected().performClick()
        manageable.assertIsSelected()
        compose.onNodeWithText(context.getString(R.string.cycle_easy)).assertIsNotSelected()
        click("cycle_save_rating")
        waitFor("cycle_rating_saved")
        click("cycle_add_habit")
        click("cycle_continue")
        waitFor("cycle_start_next")
        click("cycle_start_next")
        waitFor("cycle_go_to_habit")
        click("cycle_add_habit")
        compose.runOnIdle { assertEquals(2, catalogOpened) }
    }

    @Test
    fun startDateHighlightsOnlyTheConfirmedChoice() {
        show(prepare())
        waitFor("cycle_continue")
        click("cycle_continue")
        val today = compose.onNodeWithTag("cycle_start_today")
        val later = compose.onNodeWithTag("cycle_start_later")
        today.assertIsSelected()
        later.assertIsNotSelected()
        later.performScrollTo().performClick()
        compose.onNodeWithTag("habit_date_confirm").performClick()
        today.assertIsNotSelected()
        later.assertIsSelected()
        today.performScrollTo().performClick()
        today.assertIsSelected()
        later.assertIsNotSelected()
    }

    @Test
    fun archivedCycleKeepsTheResultInReadOnlyHistory() {
        val source = prepare()
        val cycles = RoomHabitCycleRepository(db, policy, clock = clock(now))
        val result = runBlocking { checkNotNull(cycles.readCycleResult(source)) }
        runBlocking { cycles.archiveCompletedCycle(result.habit.id, source) }
        show(source)
        waitFor("cycle_settled_periods")
        compose.onNodeWithText(context.getString(R.string.cycle_read_only))
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("cycle_continue").assertDoesNotExist()
        compose.onNodeWithTag("cycle_save_rating").assertDoesNotExist()
        compose.onNodeWithTag("cycle_summary_scroll").assertExists()
    }

    private fun prepare(): String = runBlocking {
        val startingClock = clock(start)
        val history = RoomHabitHistoryRepository(
            db,
            JiveScoringConfig(),
            HabitCompletionEvents(),
            startingClock
        )
        val created = CreateHabitUseCase(RoomHabitRepository(db, history, policy), startingClock)
            .createWithSchedule("Morning walk", "", HabitSchedule.Daily)
        checkNotNull(
            RoomHabitCycleRepository(db, policy, clock = startingClock)
                .observeCycle(created.id).first()
        ).id
    }

    private fun show(cycleId: String, onAdd: () -> Unit = {}) {
        val clock = clock(now)
        val time = BusinessTime(clock)
        val cycles = RoomHabitCycleRepository(db, policy, clock = clock)
        val model = CycleCompletionViewModel(
            SavedStateHandle(mapOf(CycleIdArgument to cycleId)),
            ManageCompletedCycleUseCase(cycles, time),
            time
        )
        val home = HomeHabitSnapshot(
            now,
            emptyList(),
            HabitCapacity(2, 1, 60, null, null, emptyList(), null),
            JiveCondition(hidden = true),
            0,
            null,
            ZoneOffset.UTC,
            emptyMap()
        )
        compose.setContent {
            JivanaTheme {
                CycleSummaryRoute(
                    model, home, null, false, {}, {}, {}, onAdd, {}
                )
            }
        }
    }

    private fun waitFor(tag: String) {
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()

    private fun clock(date: LocalDate): Clock =
        Clock.fixed(date.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)
}
