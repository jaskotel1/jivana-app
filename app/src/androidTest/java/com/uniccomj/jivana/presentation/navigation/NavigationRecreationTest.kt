package com.uniccomj.jivana.presentation.navigation

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import com.uniccomj.jivana.MainActivity
import com.uniccomj.jivana.R
import com.uniccomj.jivana.enterHome
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class NavigationRecreationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun passFirstLaunchGate() = compose.enterHome()

    @Test
    fun settingsAndSourceTabSurviveActivityRecreation() {
        compose.mainClock.autoAdvance = false
        settle()
        compose.onNode(
            hasText(text(R.string.ds_progress)) and
                SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        )
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        settle()
        clickText(R.string.ds_menu)
        clickText(R.string.settings_title)
        compose.activityRule.scenario.recreate()
        settle()
        compose.onNodeWithText(text(R.string.navigation_settings_intro)).assertIsDisplayed()
        back()
        compose.onNode(
            hasText(text(R.string.ds_progress)) and
                SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        ).assertIsSelected()
        back()
        compose.onNodeWithTag("home_jive").assertExists()
    }

    @Test
    fun temporaryCatalogReturnKeepsDraftButConfirmedDiscardCannotRestoreIt() {
        compose.mainClock.autoAdvance = false
        settle()
        clickTag("habit_create_open")
        clickTag("habit_catalog_custom")
        compose.onNodeWithTag("habit_name").performTextReplacement("Temporary draft")
        settle()
        compose.activityRule.scenario.recreate()
        settle()
        compose.onNodeWithTag("habit_name").assertTextContains("Temporary draft")
        // Dismiss IME before navigating back from the form.
        compose.runOnUiThread {
            androidx.core.view.WindowCompat.getInsetsController(
                compose.activity.window,
                compose.activity.window.decorView
            ).hide(androidx.core.view.WindowInsetsCompat.Type.ime())
        }
        settle()
        back()
        clickTag("habit_catalog_custom")
        compose.onNodeWithTag("habit_name").assertTextContains("Temporary draft")
        back()
        back()
        clickText(R.string.habit_continue_editing)
        clickTag("habit_catalog_custom")
        compose.onNodeWithTag("habit_name").assertTextContains("Temporary draft")
        back()
        back()
        clickTag("habit_discard_confirm")
        clickTag("habit_create_open")
        clickTag("habit_catalog_custom")
        assertEmptyName()
        compose.activityRule.scenario.recreate()
        settle()
        assertEmptyName()
    }

    private fun assertEmptyName() {
        compose.onNodeWithTag("habit_name").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(""))
        )
    }

    private fun clickTag(tag: String) {
        compose.waitUntil(10_000) {
            compose.mainClock.advanceTimeBy(32)
            compose.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick) { it() }
        settle()
    }

    private fun clickText(id: Int) {
        compose.onNode(
            hasText(text(id)) or hasContentDescription(text(id))
        ).performSemanticsAction(SemanticsActions.OnClick) {
            it()
        }
        settle()
    }

    private fun back() {
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        settle()
    }

    private fun settle() {
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
    }
    private fun text(id: Int) = compose.activity.getString(id)
}
