package com.uniccomj.jivana.core.ui.components

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.MainActivity
import com.uniccomj.jivana.enterHome
import java.io.File
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Real Activity/Room/Hilt journey, with no persisted test habit or changes to existing data. */
class CompatibilityJourneyTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun passFirstLaunchGate() = compose.enterHome()

    @Test
    fun homeCatalogFormValidationAndKeyboardRemainReachable() {
        compose.mainClock.autoAdvance = false
        waitFor("habit_create_open")
        reveal("habit_create_open")
        save("home")
        click("habit_create_open")
        waitFor("habit_catalog_custom")
        reveal("habit_catalog_custom")
        save("catalog")
        click("habit_catalog_custom")
        waitFor("habit_name")
        click("habit_save")
        reveal("habit_name")
        compose.onNodeWithTag("habit_name").assertIsDisplayed()
        save("validation_keyboard")
        compose.onNodeWithTag("habit_name").performTextInput("JIV-102 compatibility audit")
        compose.mainClock.advanceTimeBy(700)
        save("form_keyboard")
        Espresso.closeSoftKeyboard()
        click("habit_cancel")
        click("habit_catalog_cancel")
        waitFor("habit_discard_confirm")
        compose.onNodeWithTag("habit_create_open").assertDoesNotExist()
        compose.onNodeWithTag("habit_discard_confirm").performClick()
        waitFor("habit_create_open")
        reveal("habit_create_open")
        compose.onNodeWithTag("habit_create_open").assertIsDisplayed()
    }

    private fun waitFor(tag: String) {
        compose.mainClock.advanceTimeBy(700)
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun click(tag: String) {
        reveal(tag)
        compose.onNodeWithTag(tag).performClick()
        compose.mainClock.advanceTimeBy(700)
    }

    // ScrollBy starts an animation. Pump the paused Jive clock explicitly instead of
    // awaiting performScrollTo's animation on a clock that cannot advance itself.
    private fun reveal(tag: String) {
        repeat(3) {
            val bounds = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()
            val scrollers = compose.onAllNodes(
                hasScrollAction() and hasAnyDescendant(hasTestTag(tag)) and
                    SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
            )
            if (scrollers.fetchSemanticsNodes().isEmpty()) {
                // In a tall viewport the action stays outside the scrolling content.
                compose.onNodeWithTag(tag).assertIsDisplayed()
                return
            }
            val scroller = scrollers[0]
            val viewport = scroller.getUnclippedBoundsInRoot()
            val delta = when {
                bounds.top < viewport.top -> bounds.top - viewport.top
                bounds.bottom > viewport.bottom -> bounds.bottom - viewport.bottom
                else -> return
            }
            val pixels = delta.value * compose.activity.resources.displayMetrics.density
            scroller.performSemanticsAction(SemanticsActions.ScrollBy) {
                it(0f, pixels)
            }
            compose.mainClock.advanceTimeBy(700)
        }
    }

    private fun save(name: String) {
        val context = compose.activity
        val font = context.resources.configuration.fontScale
        val folder = File(context.getExternalFilesDir(null), "jiv102/api${Build.VERSION.SDK_INT}")
            .apply { mkdirs() }
        android.os.SystemClock.sleep(300)
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(folder, "${name}_font$font.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
