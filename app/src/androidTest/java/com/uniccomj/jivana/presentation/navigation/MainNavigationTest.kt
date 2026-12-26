package com.uniccomj.jivana.presentation.navigation

import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.model.JiveReaction
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MainNavigationTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var navigation: NavHostController
    private lateinit var back: OnBackPressedDispatcher

    @Test
    fun tabsAreSelectedRetapKeepsEntryAndBackReturnsHomeWithoutTabHistory() {
        launch()
        select(R.string.ds_progress)
        val progress = navigation.currentBackStackEntry
        select(R.string.ds_progress)
        assertEquals(progress, navigation.currentBackStackEntry)
        select(R.string.ds_jive)
        back()
        assertRoute(AppDestination.Home)
        assertTrue(navigation.previousBackStackEntry == null)
    }

    @Test
    fun settingsReturnsToEverySource() {
        launch()
        listOf(R.string.home_title, R.string.ds_progress, R.string.ds_jive).forEach { label ->
            select(label)
            val source = navigation.currentBackStackEntry
            clickText(R.string.ds_menu)
            clickText(R.string.settings_title)
            assertRoute(AppDestination.Settings)
            compose.onNode(tab(label)).assertDoesNotExist()
            back()
            assertEquals(source, navigation.currentBackStackEntry)
            compose.onNode(tab(label)).assertIsSelected()
        }
    }

    @Test
    fun homeScrollSurvivesTabsRetapAndSettings() {
        launch()
        compose.onNodeWithTag("home_scroll").performSemanticsAction(SemanticsActions.ScrollBy) {
            it(0f, 10_000f)
        }
        settle()
        val initial = homeScroll()
        assertTrue(initial > 0f)
        select(R.string.ds_progress)
        select(R.string.home_title)
        assertEquals(initial, homeScroll())
        select(R.string.home_title)
        assertEquals(initial, homeScroll())
        clickText(R.string.ds_menu)
        clickText(R.string.settings_title)
        clickText(R.string.ds_back)
        assertEquals(initial, homeScroll())
    }

    @Test
    fun onlyVisibleHomeCollectsReactionsAcrossRepeatedTabSwitches() {
        val active = AtomicInteger()
        val maximum = AtomicInteger()
        val reactions = flow<JiveReaction> {
            maximum.updateAndGet { maxOf(it, active.incrementAndGet()) }
            try {
                awaitCancellation()
            } finally {
                active.decrementAndGet()
            }
        }
        launch(reactions)
        compose.waitUntil(5_000) { active.get() == 1 }
        repeat(12) {
            select(R.string.ds_progress)
            compose.waitUntil(5_000) { active.get() == 0 }
            compose.onNodeWithTag("home_jive").assertDoesNotExist()
            select(R.string.ds_jive)
            assertEquals(0, active.get())
            select(R.string.home_title)
            compose.waitUntil(5_000) { active.get() == 1 }
        }
        assertEquals(1, maximum.get())
    }

    @Test
    fun settingsWithoutSourceHasSafeHomeFallback() {
        launch(start = AppDestination.Settings)
        clickText(R.string.ds_back)
        assertRoute(AppDestination.Home)
    }

    @Test
    fun cancelledPredictiveBackKeepsTabAndCommittedBackReturnsHome() {
        launch()
        select(R.string.ds_progress)
        compose.runOnUiThread {
            back.dispatchOnBackStarted(BackEventCompat(0f, 200f, 0f, BackEventCompat.EDGE_LEFT))
            back.dispatchOnBackProgressed(
                BackEventCompat(100f, 200f, 0.6f, BackEventCompat.EDGE_LEFT)
            )
        }
        settle()
        compose.runOnUiThread { back.dispatchOnBackCancelled() }
        settle()
        assertRoute(AppDestination.Progress)
        compose.runOnUiThread {
            back.dispatchOnBackStarted(BackEventCompat(0f, 200f, 0f, BackEventCompat.EDGE_LEFT))
            back.dispatchOnBackProgressed(
                BackEventCompat(200f, 200f, 1f, BackEventCompat.EDGE_LEFT)
            )
            back.onBackPressed()
        }
        settle()
        assertRoute(AppDestination.Home)
    }

    @Test
    fun readingAgainReturnsToTheSameSettingsEntryAndStartsOverEachTime() {
        launch()
        select(R.string.ds_progress)
        clickText(R.string.ds_menu)
        clickText(R.string.settings_title)
        val settings = navigation.currentBackStackEntry
        clickText(R.string.onboarding_read_again)
        clickText(R.string.onboarding_next)
        compose.onNodeWithText(text(R.string.onboarding_daily_title)).assertExists()
        compose.runOnUiThread {
            back.dispatchOnBackStarted(BackEventCompat(0f, 200f, 0f, BackEventCompat.EDGE_LEFT))
            back.dispatchOnBackProgressed(
                BackEventCompat(100f, 200f, 0.6f, BackEventCompat.EDGE_LEFT)
            )
            back.dispatchOnBackCancelled()
        }
        settle()
        compose.onNodeWithText(text(R.string.onboarding_daily_title)).assertExists()
        back()
        compose.onNodeWithText(text(R.string.onboarding_welcome_title)).assertExists()
        back()
        assertEquals(settings, navigation.currentBackStackEntry)
        clickText(R.string.onboarding_read_again)
        repeat(3) { clickText(R.string.onboarding_next) }
        compose.onNodeWithText(text(R.string.onboarding_revisit_note)).assertExists()
        clickText(R.string.onboarding_finish)
        assertEquals(settings, navigation.currentBackStackEntry)
        clickText(R.string.onboarding_read_again)
        compose.onNodeWithText(text(R.string.onboarding_welcome_title)).assertExists()
        clickText(R.string.onboarding_skip)
        assertEquals(settings, navigation.currentBackStackEntry)
    }

    @Test
    fun reviewWithoutASettingsSourceFallsBackToHome() {
        launch(start = AppDestination.OnboardingReview)
        assertRoute(AppDestination.Home)
    }

    private fun launch(
        reactions: Flow<JiveReaction> = kotlinx.coroutines.flow.emptyFlow(),
        start: AppDestination = AppDestination.Home
    ) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val controller = rememberNavController()
            val dispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            SideEffect {
                navigation = controller
                back = dispatcher
            }
            JivanaTheme {
                Box(Modifier.width(320.dp).height(480.dp)) {
                    AppNavHost(
                        JiveCondition(),
                        navController = controller,
                        jiveReactions = reactions,
                        startDestination = start
                    )
                }
            }
        }
        settle()
    }

    private fun select(label: Int) {
        compose.onNode(tab(label)).performSemanticsAction(SemanticsActions.OnClick) { it() }
        settle()
        compose.onNode(tab(label)).assertIsSelected()
    }

    private fun clickText(label: Int) {
        compose.onNode(
            hasText(text(label)) or hasContentDescription(text(label))
        ).performSemanticsAction(SemanticsActions.OnClick) {
            it()
        }
        settle()
    }

    private fun back() {
        compose.runOnUiThread { back.onBackPressed() }
        settle()
    }

    private fun settle() {
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
    }

    private fun assertRoute(destination: AppDestination) {
        assertEquals(destination.route, navigation.currentDestination?.route)
    }

    private fun homeScroll() = compose.onNodeWithTag("home_scroll").fetchSemanticsNode()
        .config[SemanticsProperties.VerticalScrollAxisRange].value()

    private fun tab(label: Int) = hasText(text(label)) and
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun text(id: Int) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)
}
