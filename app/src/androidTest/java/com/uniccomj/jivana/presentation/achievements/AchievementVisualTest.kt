package com.uniccomj.jivana.presentation.achievements

import androidx.activity.ComponentActivity
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.core.ui.theme.JivanaPrimary
import com.uniccomj.jivana.core.ui.theme.JivanaPrimaryContainer
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.domain.model.AchievementBadge
import com.uniccomj.jivana.domain.model.AchievementCollection
import com.uniccomj.jivana.domain.model.AchievementKey
import com.uniccomj.jivana.domain.model.AchievementProgress
import com.uniccomj.jivana.domain.model.AchievementRecord
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AchievementVisualTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun progressColorsAndSemanticsMatchZeroHalfAndCompletion() {
        var count by mutableIntStateOf(0)
        val badge = AchievementBadge.DAYS_14
        compose.setContent {
            JivanaTheme {
                Surface {
                    AchievementProgressLine(AchievementProgress(AchievementKey(badge), count))
                }
            }
        }
        val bar = compose.onNodeWithTag("achievement_progress_${badge.id}")
        for (value in listOf(0, badge.threshold / 2, badge.threshold)) {
            compose.runOnIdle { count = value }
            val fraction = value.toFloat() / badge.threshold
            bar.assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ProgressBarRangeInfo,
                    ProgressBarRangeInfo(fraction, 0f..1f)
                )
            )
            assertRenderedProgress(bar.captureToImage().toPixelMap(), fraction)
        }
    }

    private fun assertRenderedProgress(pixels: PixelMap, fraction: Float) {
        // Material includes blank space in its accessibility bounds. Locate the painted strip first.
        val stripY = (0 until pixels.height).maxBy { y ->
            (0 until pixels.width).count { x ->
                val color = pixels[x, y]
                color == JivanaPrimary || color == JivanaPrimaryContainer
            }
        }
        val strip = (0 until pixels.width).filter { x ->
            val color = pixels[x, stripY]
            color == JivanaPrimary || color == JivanaPrimaryContainer
        }
        assertTrue("The determinate track should occupy the bar", strip.size > pixels.width / 2)
        val start = strip.first()
        val end = strip.last()
        val boundary = start + fraction * (end - start + 1)
        for (x in start..end) {
            if (kotlin.math.abs(x - boundary) > 1f) {
                val expected = if (x < boundary) JivanaPrimary else JivanaPrimaryContainer
                assertEquals(
                    "Progress $fraction at horizontal pixel $x",
                    expected,
                    pixels[x, stripY]
                )
            }
        }
        if (fraction < 1f) {
            val emptyRegion = if (fraction == 0f) start else start + (end - start) * 3 / 4
            assertTrue(
                "The empty end should have no filled pixels or stop marker",
                (0 until pixels.height).none { y ->
                    (emptyRegion..end).any { x ->
                        pixels[x, y] ==
                            JivanaPrimary
                    }
                }
            )
        }
    }

    @Test
    fun detailMedalIsLargerWhileCollectionRetainsItsSize() {
        val badge = AchievementBadge.FIRST
        val earned = AchievementRecord(AchievementKey(badge), null, Instant.EPOCH, false, false)
        val state =
            AchievementUiState(AchievementCollection(listOf(earned), emptyList(), EvidenceDate))
        var selected by mutableIntStateOf(0)
        compose.setContent {
            JivanaTheme {
                if (selected == 0) {
                    AchievementCollectionScreen(state, onOpen = {
                        selected = 1
                    }, onHome = {}, onRetry = {})
                } else {
                    AchievementDetailScreen(badge, state, onRetry = {})
                }
            }
        }
        val collectionSize = if (compose.activity.resources.configuration.screenWidthDp <
            360
        ) {
            88.dp
        } else {
            96.dp
        }
        compose.onNodeWithTag("achievement_medal_${badge.id}", useUnmergedTree = true)
            .assertWidthIsEqualTo(collectionSize).assertHeightIsEqualTo(collectionSize)
        compose.onNodeWithTag("achievement_badge_${badge.id}").performClick()
        compose.onNodeWithTag("achievement_detail_medal")
            .assertWidthIsEqualTo(120.dp).assertHeightIsEqualTo(120.dp)
    }

    @Test
    fun expandedCategorySurvivesSavedStateRestoration() {
        val restoration = StateRestorationTester(compose)
        val state =
            AchievementUiState(AchievementCollection(emptyList(), emptyList(), EvidenceDate))
        restoration.setContent {
            JivanaTheme {
                AchievementCollectionScreen(state, onOpen = {}, onHome = {}, onRetry = {})
            }
        }
        val list = compose.onNodeWithTag("achievement_collection_scroll")
        list.performScrollToKey("category_CONSISTENCY")
        compose.onNodeWithTag("achievement_category_CONSISTENCY").performClick()
        list.performScrollToKey("locked_habit_streak_daily_07")
        restoration.emulateSavedInstanceStateRestore()
        list.performScrollToKey("locked_habit_streak_daily_07")
        compose.onNodeWithTag("achievement_badge_habit_streak_daily_07").assertIsDisplayed()
    }
}
