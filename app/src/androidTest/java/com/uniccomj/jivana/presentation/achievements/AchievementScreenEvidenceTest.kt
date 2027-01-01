package com.uniccomj.jivana.presentation.achievements

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performSemanticsAction
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.MainTab
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.core.ui.theme.configureJivanaSystemBars
import com.uniccomj.jivana.domain.model.AchievementBadge
import com.uniccomj.jivana.domain.model.AchievementCollection
import com.uniccomj.jivana.domain.model.AchievementKey
import com.uniccomj.jivana.domain.model.AchievementProgress
import com.uniccomj.jivana.domain.model.AchievementRecord
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.presentation.avatar.JiveScreen
import com.uniccomj.jivana.presentation.avatar.JiveScreenState
import com.uniccomj.jivana.presentation.navigation.AchievementScaffold
import com.uniccomj.jivana.presentation.navigation.MainSectionScaffold
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AchievementScreenEvidenceTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun polishCollection() = collection("pl")

    @Test
    fun englishCollection() = collection("en")

    @Test
    fun polishEntryPoints() = entryPoints("pl")

    @Test
    fun englishEntryPoints() = entryPoints("en")

    @Test
    fun collectionEntryRemainsAvailableWhenJiveIsHidden() {
        var opened = false
        var hidden by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            JivanaTheme {
                JiveScreen(
                    JiveScreenState(
                        JiveCondition(hidden = hidden),
                        hasHistory = true,
                        loading = false
                    ),
                    onRetry = {},
                    onBackToHabit = {},
                    onAchievements = { opened = true }
                )
            }
        }
        compose.mainClock.advanceTimeBy(900)
        showInViewport("jive_scroll", "achievement_open")
        compose.onNodeWithTag("achievement_open").assertHasClickAction()
        compose.runOnIdle { hidden = true }
        compose.mainClock.advanceTimeBy(900)
        showInViewport("jive_scroll", "achievement_open")
        compose.onNodeWithTag("achievement_open").performClick()
        compose.runOnIdle { assertTrue(opened) }
    }

    private fun collection(language: String) {
        var detail by mutableStateOf<AchievementBadge?>(null)
        var state by mutableStateOf(AchievementUiState(sample(language)))
        val context = localizedContext(language)
        show(context) {
            val badge = detail
            AchievementScaffold(
                if (badge == null) R.string.achievement_title else R.string.achievement_detail,
                onBack = { detail = null }
            ) {
                if (badge == null) {
                    AchievementCollectionScreen(state, onOpen = {
                        detail = it
                    }, onHome = {}, onRetry = {})
                } else {
                    AchievementDetailScreen(badge, state, onRetry = {})
                }
            }
        }
        capture(language, "collection")
        val list = compose.onNodeWithTag("achievement_collection_scroll")
        list.performScrollToKey("earned_first_execution")
        capture(language, "earned")
        openDetail(
            context,
            language,
            "earned_first_execution",
            "achievement_badge_first_execution",
            "detail-earned"
        )
        openDetail(
            context,
            language,
            "pending_active_days_07",
            "achievement_pending_active_days_07",
            "detail-pending"
        )
        list.performScrollToKey("category_CONSISTENCY")
        compose.onNodeWithTag("achievement_category_CONSISTENCY").performClick()
        list.performScrollToKey("locked")
        capture(language, "locked")
        openDetail(
            context,
            language,
            "locked_habit_streak_daily_07",
            "achievement_badge_habit_streak_daily_07",
            "detail-locked"
        )
        compose.runOnIdle {
            state =
                AchievementUiState(AchievementCollection(emptyList(), emptyList(), EvidenceDate))
        }
        list.performScrollToKey("empty")
        compose.onNodeWithTag("achievement_empty").assertIsDisplayed()
        capture(language, "empty")
        compose.runOnIdle { state = AchievementUiState(failed = true) }
        compose.onNodeWithTag("achievement_error").assertExists()
        compose.runOnIdle { state = AchievementUiState() }
        compose.onNodeWithTag("achievement_loading").assertExists()
    }

    private fun openDetail(
        context: Context,
        language: String,
        key: String,
        tag: String,
        file: String
    ) {
        compose.onNodeWithTag("achievement_collection_scroll").performScrollToKey(key)
        compose.onNodeWithTag(tag).assertHasClickAction().performClick()
        compose.onNodeWithTag("achievement_collection_scroll").assertDoesNotExist()
        compose.onNodeWithTag("achievement_detail_scroll").assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.achievement_detail)).assertIsDisplayed()
        compose.onNodeWithText(
            context.getString(R.string.achievement_condition)
        ).assertIsDisplayed()
        capture(language, file)
        compose.onNodeWithContentDescription(context.getString(R.string.ds_back)).performClick()
        compose.onNodeWithTag("achievement_collection_scroll").assertIsDisplayed()
    }

    private fun entryPoints(language: String) {
        val context = localizedContext(language)
        var tab by mutableStateOf(MainTab.Jive)
        var opened by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        show(context) {
            val navController = rememberNavController()
            NavHost(navController, startDestination = "evidence") {
                composable("evidence") { entry ->
                    if (opened) {
                        AchievementScaffold(R.string.achievement_title, onBack = {
                            opened = false
                        }) {
                            AchievementCollectionScreen(
                                AchievementUiState(sample(language)),
                                onOpen = {
                                },
                                onHome = {},
                                onRetry = {}
                            )
                        }
                    } else {
                        MainSectionScaffold(tab, navController, entry) {
                            if (tab == MainTab.Jive) {
                                JiveScreen(
                                    JiveScreenState(
                                        JiveCondition(),
                                        hasHistory = true,
                                        loading = false
                                    ),
                                    onRetry = {},
                                    onBackToHabit = {},
                                    onAchievements = { opened = true }
                                )
                            } else {
                                AchievementEvidenceHome(language) { opened = true }
                            }
                        }
                    }
                }
            }
        }
        settleAnimations()
        showInViewport("jive_scroll", "achievement_open")
        capture(language, "jive-entry")
        compose.onNodeWithTag("achievement_open").performClick()
        settleAnimations()
        compose.onNodeWithTag("achievement_collection_scroll").assertIsDisplayed()
        compose.runOnIdle {
            opened = false
            tab = MainTab.Home
        }
        settleAnimations()
        compose.onNodeWithTag("achievement_home_notice").assertDoesNotExist()
        showInViewport("home_scroll", "habit_complete")
        compose.onNodeWithTag("habit_complete").performClick()
        settleAnimations()
        showInViewport("home_scroll", "achievement_home_notice")
        capture(language, "home-notice")
        compose.onNodeWithText(
            context.getString(R.string.achievement_details_action)
        ).performClick()
        settleAnimations()
        compose.onNodeWithTag("achievement_collection_scroll").assertIsDisplayed()
    }

    private fun showInViewport(scrollTag: String, targetTag: String) {
        val scroll = compose.onNodeWithTag(scrollTag)
        val target = compose.onNodeWithTag(targetTag)
        val viewport = scroll.fetchSemanticsNode().boundsInRoot
        val node = target.fetchSemanticsNode()
        val top = node.positionInRoot.y
        val bottom = top + node.size.height
        val distance = when {
            top < viewport.top -> top - viewport.top
            bottom > viewport.bottom -> bottom - viewport.bottom
            else -> 0f
        }
        if (distance != 0f) {
            // Dispatch the scroll before advancing the frozen clock. performScrollTo would
            // wait for the scroll animation while the Jive room clock is paused.
            scroll.performSemanticsAction(SemanticsActions.ScrollBy) { action ->
                check(action(0f, distance))
            }
            settleAnimations()
        }
        target.assertIsDisplayed()
    }

    private fun settleAnimations() {
        compose.mainClock.advanceTimeBy(900)
        compose.waitForIdle()
    }

    private fun localizedContext(language: String): Context {
        val activity = compose.activity
        val configuration = Configuration(activity.resources.configuration).apply {
            setLocales(LocaleList(Locale.forLanguageTag(language)))
        }
        return activity.createConfigurationContext(configuration)
    }

    private fun show(context: Context, content: @Composable () -> Unit) {
        compose.runOnUiThread { compose.activity.configureJivanaSystemBars() }
        compose.setContent {
            CompositionLocalProvider(
                LocalContext provides context,
                LocalResources provides context.resources,
                LocalConfiguration provides context.resources.configuration
            ) {
                JivanaTheme(content = content)
            }
        }
    }

    private fun capture(language: String, name: String) {
        val activity = compose.activity
        val configuration = activity.resources.configuration
        val size = "${configuration.screenWidthDp}dp-${(configuration.fontScale * 100).toInt()}"
        val revision = InstrumentationRegistry.getArguments().getString("galleryRevision", "after")
        val folder = File(
            activity.getExternalFilesDir(null),
            "jiv122-review/$revision/$language/$size"
        )
            .apply { mkdirs() }
        // PixelCopy waits for the Compose frame for the asserted screen.
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        try {
            File(folder, "$name.png").outputStream().use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun sample(language: String): AchievementCollection {
        val habit = if (language == "pl") "Spacer" else "Walk"
        val earned = Instant.parse("2026-12-29T11:00:00Z")
        return AchievementCollection(
            listOf(
                AchievementRecord(
                    AchievementKey(AchievementBadge.DAYS_07),
                    null,
                    null,
                    false,
                    false
                ),
                AchievementRecord(
                    AchievementKey(AchievementBadge.FIRST),
                    null,
                    earned,
                    false,
                    true
                ),
                AchievementRecord(
                    AchievementKey(AchievementBadge.FINAL_01, "a"),
                    habit,
                    earned,
                    false,
                    false
                ),
                AchievementRecord(
                    AchievementKey(AchievementBadge.FINAL_01, "b"),
                    if (language == "pl") "Czytanie" else "Reading",
                    earned,
                    false,
                    false
                )
            ),
            listOf(
                AchievementProgress(AchievementKey(AchievementBadge.DAYS_14), 7),
                AchievementProgress(AchievementKey(AchievementBadge.DAILY_07, "a"), 4, habit)
            ),
            EvidenceDate
        )
    }
}
