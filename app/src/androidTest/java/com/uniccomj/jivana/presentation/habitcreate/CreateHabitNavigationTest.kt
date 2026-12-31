package com.uniccomj.jivana.presentation.habitcreate

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.MainActivity
import com.uniccomj.jivana.R
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.database.JivanaMigrations
import com.uniccomj.jivana.enterHome
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class CreateHabitNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun passFirstLaunchGate() = compose.enterHome()

    @Test
    fun homeOpensCatalogRestoresEditedTemplateAfterActivityRecreationAndSavesToRoom() {
        compose.mainClock.autoAdvance = false
        val name = "UI habit ${System.nanoTime()}"
        waitForTag("habit_create_open")
        click("habit_create_open")
        compose.mainClock.advanceTimeBy(700)
        compose.onNodeWithText(text(R.string.habit_catalog_title)).assertIsDisplayed()
        click("habit_category_activity")
        compose.mainClock.advanceTimeByFrame()
        click("habit_template_workout")
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("habit_name")
            .assertTextContains(text(R.string.habit_template_workout))
        compose.onNodeWithTag("habit_description").assertTextContains(
            text(R.string.habit_template_workout_description)
        )
        compose.onNodeWithTag("habit_target_3").assertIsSelected()
        compose.onNodeWithTag("habit_name").performTextReplacement(name)
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag(
            "habit_description"
        ).performTextReplacement("Description survives recreation")
        compose.mainClock.advanceTimeByFrame()
        click("habit_target_5")
        compose.mainClock.advanceTimeByFrame()
        val start = LocalDate.now()
        click("habit_start_date")
        compose.mainClock.advanceTimeBy(500)
        click("habit_date_confirm")
        compose.mainClock.advanceTimeBy(500)

        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.mainClock.advanceTimeByFrame()
        click("habit_template_workout")
        compose.mainClock.advanceTimeByFrame()

        compose.activityRule.scenario.recreate()
        compose.mainClock.advanceTimeBy(700)
        compose.onNodeWithTag("habit_name").assertTextContains(name)
        compose.onNodeWithTag(
            "habit_description"
        ).assertTextContains("Description survives recreation")
        compose.onNodeWithTag("habit_target_5").assertIsSelected()
        val formattedStart = start.format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(compose.activity.resources.configuration.locales[0])
        )
        compose.onNodeWithTag("habit_start_date")
            .assertTextContains(formattedStart, substring = true)
        click("habit_save")
        compose.mainClock.advanceTimeBy(700)
        waitForTag("habit_active_name")
        compose.onNodeWithTag("habit_active_name").assertTextContains(name)
        compose.onNodeWithTag("habit_create_open").assertDoesNotExist()
        compose.onNodeWithText(
            text(R.string.home_capacity_full)
        ).assertExists()
        verifyPersistedHabit(name, start, archived = false)
        compose.onNodeWithTag(
            "habit_cycle_progress"
        ).assertTextContains(text(R.string.home_progress_day, 1, 60))
        compose.activityRule.scenario.recreate()
        compose.mainClock.advanceTimeBy(700)
        waitForTag("habit_cycle_progress")
        compose.onNodeWithTag(
            "habit_cycle_progress"
        ).assertTextContains(text(R.string.home_progress_day, 1, 60))
        verifyPauseSurvivesActivityRecreation()
        verifySkipSurvivesActivityRecreation()

        compose.mainClock.advanceTimeBy(700)
        click("habit_options")
        waitForTag("habit_archive_open")
        click("habit_archive_open")
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText(
            text(R.string.home_archive_confirmation, name),
            useUnmergedTree = true
        ).assertIsDisplayed()
        verifyPersistedHabit(name, start, archived = false)
        click("habit_manage_confirm")
        waitForTag("habit_create_open")
        compose.onNodeWithTag("habit_create_open").assertIsDisplayed()
        verifyPersistedHabit(name, start, archived = true)
    }

    private fun verifyPauseSurvivesActivityRecreation() {
        click("habit_pause_open")
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText(
            text(R.string.home_pause_confirmation, 0, 60, 2),
            useUnmergedTree = true
        )
            .assertIsDisplayed()
        click("habit_pause_confirm")
        waitForTag("habit_resume")
        compose.activityRule.scenario.recreate()
        compose.mainClock.advanceTimeBy(700)
        waitForTag("habit_resume")
        compose.onNodeWithTag("habit_cycle_progress")
            .assertTextContains(text(R.string.home_progress_paused, 0, 60))
        click("habit_resume")
        val resumedProgress = text(R.string.home_progress_day, 1, 60)
        compose.waitUntil(10_000) {
            compose.mainClock.advanceTimeBy(32)
            compose.onAllNodes(hasTestTag("habit_cycle_progress") and hasText(resumedProgress))
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("habit_cycle_progress")
            .assertTextContains(resumedProgress)
        compose.onNodeWithTag("habit_pause_open").assertIsNotEnabled()
    }

    private fun verifySkipSurvivesActivityRecreation() {
        waitForEnabledTag("habit_skip_open")
        click("habit_skip_open")
        waitForTag("habit_skip_confirm")
        compose.activityRule.scenario.recreate()
        compose.mainClock.advanceTimeBy(700)
        waitForTag("habit_skip_confirm")
        click("habit_skip_confirm")
        waitForTag("habit_skip_used")
        compose.activityRule.scenario.recreate()
        compose.mainClock.advanceTimeBy(700)
        waitForTag("habit_skip_used")
        compose.onNodeWithText(text(R.string.habit_skip_undo))
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.waitUntil(10_000) {
            compose.mainClock.advanceTimeBy(32)
            compose.onAllNodes(hasTestTag("habit_skip_used")).fetchSemanticsNodes().isEmpty()
        }
    }

    // Navigation uses a paused clock to control Jive's continuous Home animation.
    private fun click(tag: String) {
        compose.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick) { it() }
    }

    private fun waitForTag(tag: String) {
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.mainClock.advanceTimeBy(32)
            compose.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForEnabledTag(tag: String) {
        compose.waitUntil(10_000) {
            compose.mainClock.advanceTimeBy(32)
            compose.onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun text(id: Int, vararg args: Any) = compose.activity.getString(id, *args)

    private fun verifyPersistedHabit(name: String, start: LocalDate, archived: Boolean) {
        val database = Room.databaseBuilder(
            ApplicationProvider.getApplicationContext(),
            JivanaDatabase::class.java,
            "jivana.db"
        ).addMigrations(
            JivanaMigrations.Migration1To2,
            JivanaMigrations.Migration2To3,
            JivanaMigrations.Migration3To4,
            JivanaMigrations.Migration4To5,
            JivanaMigrations.Migration5To6,
            JivanaMigrations.Migration6To7,
            JivanaMigrations.Migration7To8,
            JivanaMigrations.Migration8To9,
            JivanaMigrations.Migration9To10,
            JivanaMigrations.Migration10To11,
            JivanaMigrations.Migration11To12
        ).build()
        try {
            database.openHelper.readableDatabase.query(
                """
                SELECT id, description, scheduledDaysMask, startEpochDay, archivedAtEpochMillis,
                    scheduleType, weeklyTarget
                FROM habits WHERE name = ?
                """.trimIndent(),
                arrayOf(name)
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Description survives recreation", cursor.getString(1))
                assertEquals(0, cursor.getInt(2))
                assertEquals(start, LocalDate.ofEpochDay(cursor.getLong(3)))
                assertEquals(!archived, cursor.isNull(4))
                assertEquals("WEEKLY_TARGET", cursor.getString(5))
                assertEquals(5, cursor.getInt(6))
                val habitId = cursor.getString(0)
                database.openHelper.readableDatabase.query(
                    "SELECT COUNT(*) FROM cycle_schedules JOIN habit_cycles ON id = cycleId WHERE habitId = ?",
                    arrayOf(habitId)
                ).use { plan ->
                    plan.moveToFirst()
                    assertEquals(0, plan.getInt(0))
                }
                assertEquals(1, cursor.count)
            }
        } finally {
            database.close()
        }
    }
}
