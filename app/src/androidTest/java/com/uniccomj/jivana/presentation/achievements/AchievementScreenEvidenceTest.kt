package com.uniccomj.jivana.presentation.achievements

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.R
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
        compose.onNodeWithTag("achievement_open").performScrollTo().assertHasClickAction()
        compose.runOnIdle { hidden = true }
        compose.mainClock.advanceTimeBy(900)
        compose.onNodeWithTag("achievement_open").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(opened) }
    }

    private fun collection(language: String) {
        var detail by mutableStateOf<AchievementBadge?>(null)
        var state by mutableStateOf(AchievementUiState(sample(language)))
        compose.runOnUiThread { compose.activity.configureJivanaSystemBars() }
        compose.setContent {
            val configuration = Configuration(LocalConfiguration.current).apply {
                setLocales(LocaleList(Locale.forLanguageTag(language)))
            }
            val localized = compose.activity.createConfigurationContext(configuration)
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalResources provides localized.resources,
                LocalConfiguration provides configuration
            ) {
                JivanaTheme {
                    AchievementScaffold(
                        if (detail ==
                            null
                        ) {
                            R.string.achievement_title
                        } else {
                            R.string.achievement_detail
                        },
                        onBack = { detail = null }
                    ) {
                        val badge = detail
                        if (badge == null) {
                            AchievementCollectionScreen(state, onOpen = {
                                detail = it
                            }, onHome = {}, onRetry = {})
                        } else {
                            AchievementDetailScreen(badge, state, onRetry = {})
                        }
                    }
                }
            }
        }
        capture(language, "collection")
        val list = compose.onNodeWithTag("achievement_collection_scroll")
        list.performScrollToKey("earned_first_execution")
        capture(language, "earned")
        list.performScrollToKey("locked")
        capture(language, "locked")
        list.performScrollToKey("category_CONSISTENCY")
        compose.onNodeWithTag("achievement_category_CONSISTENCY").performClick()
        list.performScrollToKey("locked_habit_streak_daily_07")
        compose.onNodeWithTag(
            "achievement_badge_habit_streak_daily_07"
        ).assertHasClickAction().performClick()
        compose.onNodeWithTag("achievement_detail_scroll").assertExists()
        capture(language, "detail")
        compose.runOnIdle {
            detail = null
            state =
                AchievementUiState(
                    AchievementCollection(emptyList(), emptyList(), LocalDate.of(2026, 12, 31))
                )
        }
        list.performScrollToKey("empty")
        compose.onNodeWithTag("achievement_empty").assertExists()
        capture(language, "empty")
        compose.runOnIdle { state = AchievementUiState(failed = true) }
        compose.onNodeWithTag("achievement_error").assertExists()
        compose.runOnIdle { state = AchievementUiState() }
        compose.onNodeWithTag("achievement_loading").assertExists()
    }

    private fun capture(language: String, name: String) {
        compose.waitForIdle()
        val activity = compose.activity
        val configuration = activity.resources.configuration
        val size = "${configuration.screenWidthDp}dp-${(configuration.fontScale * 100).toInt()}"
        val folder = File(activity.getExternalFilesDir(null), "jiv122/$language/$size").apply {
            mkdirs()
        }
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        try {
            File(folder, "$name.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun sample(language: String): AchievementCollection {
        val habit = if (language == "pl") "Spacer" else "Walk"
        val date = LocalDate.of(2026, 12, 31)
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
            date
        )
    }
}
