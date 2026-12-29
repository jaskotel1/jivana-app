package com.uniccomj.jivana.presentation.navigation

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.MainActivity
import com.uniccomj.jivana.R
import com.uniccomj.jivana.enterHome
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Real MainActivity captures, including system bars; never a preview or fixture. */
class NavigationEvidenceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun passFirstLaunchGate() = compose.enterHome()

    @Test
    fun captureReachableSectionsMenuAndSettings() {
        compose.mainClock.autoAdvance = false
        settle()
        assertTabLabelsFit()
        capture("home")
        click(R.string.home_about_condition)
        compose.onNodeWithTag("jive_condition_card").assertIsDisplayed()
        compose.onNodeWithTag("jive_back_to_habit")
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
        settle()
        compose.onNode(tab(R.string.home_title)).assertIsSelected()
        select(R.string.ds_progress)
        compose.onNodeWithTag("progress_content").assertIsDisplayed()
        assertTabLabelsFit()
        capture("progress")
        select(R.string.ds_jive)
        compose.onNodeWithTag("jive_condition_card").assertIsDisplayed()
        assertTabLabelsFit()
        capture("jive")
        click(R.string.ds_menu)
        compose.onNodeWithText(text(R.string.settings_title)).assertIsDisplayed()
        capture("menu")
        click(R.string.settings_title)
        compose.onNodeWithText(text(R.string.navigation_settings_intro)).assertIsDisplayed()
        capture("settings")
        click(R.string.ds_back)
        compose.onNode(tab(R.string.ds_jive)).assertIsSelected()
    }

    private fun assertTabLabelsFit() {
        val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        listOf(R.string.home_title, R.string.ds_progress, R.string.ds_jive).forEach { id ->
            val label = text(id)
            compose.onNode(
                hasText(label) and hasAnyAncestor(tabRole),
                useUnmergedTree = true
            ).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { getLayout ->
                val results = mutableListOf<TextLayoutResult>()
                assertTrue(getLayout(results))
                val layout = results.single()
                assertTrue(
                    "$label is wrapped or clipped",
                    layout.lineCount == 1 && !layout.hasVisualOverflow
                )
            }
        }
    }

    private fun capture(name: String) {
        // The Compose clock settles composition. The emulator compositor needs its own frames.
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        SystemClock.sleep(500)
        val activity = compose.activity
        val config = activity.resources.configuration
        val language = config.locales[0].language
        val folder = File(activity.getExternalFilesDir(null), "jiv130/$language").apply { mkdirs() }
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        try {
            File(folder, "$name.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            File(folder, "configuration.txt").writeText(
                "API=${android.os.Build.VERSION.SDK_INT} language=$language " +
                    "widthDp=${config.screenWidthDp} fontScale=${config.fontScale} " +
                    "density=${activity.resources.displayMetrics.densityDpi}"
            )
        } finally {
            bitmap.recycle()
        }
    }

    private fun select(id: Int) {
        compose.onNode(tab(id)).performSemanticsAction(SemanticsActions.OnClick) { it() }
        settle()
        compose.onNode(tab(id)).assertIsSelected()
    }

    private fun click(id: Int) {
        compose.onNode(
            hasText(text(id)) or hasContentDescription(text(id))
        ).performSemanticsAction(SemanticsActions.OnClick) {
            it()
        }
        settle()
    }

    private fun tab(id: Int) = hasText(text(id)) and
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun settle() {
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
    }

    private fun text(id: Int) = compose.activity.getString(id)
}
