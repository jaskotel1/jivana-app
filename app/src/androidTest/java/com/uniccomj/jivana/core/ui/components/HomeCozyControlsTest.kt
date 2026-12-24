package com.uniccomj.jivana.core.ui.components

import android.content.res.Configuration
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.presentation.home.HomeActionTile
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeCozyControlsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun largeLocalizedActionsStayReachableAndDisabledActionDoesNotDispatch() {
        var language by mutableStateOf("pl")
        var count = 0
        compose.setContent {
            val configuration = Configuration(LocalConfiguration.current).apply {
                setLocales(LocaleList(Locale.forLanguageTag(language)))
                fontScale = 2f
            }
            val localized = compose.activity.createConfigurationContext(configuration)
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalResources provides localized.resources,
                LocalConfiguration provides configuration,
                LocalDensity provides Density(LocalDensity.current.density, 2f)
            ) {
                JivanaTheme {
                    Column(
                        Modifier.width(320.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeCozyCta(
                            stringResource(R.string.home_add_habit),
                            R.drawable.ic_cozy_plus,
                            { count++ },
                            Modifier.fillMaxWidth().testTag("add")
                        )
                        HomeActionTile(
                            stringResource(R.string.home_pause_action),
                            R.drawable.ic_home_pause,
                            enabled = false,
                            onClick = { count++ },
                            modifier = Modifier.testTag("pause"),
                            detail = stringResource(R.string.home_pause_unavailable_during_pause)
                        )
                        HomeCozyCta(
                            stringResource(R.string.home_resume_action),
                            R.drawable.ic_cozy_resume,
                            { count++ },
                            Modifier.fillMaxWidth().testTag("resume"),
                            tone = HomeCozyTone.Lavender
                        )
                    }
                }
            }
        }
        for (locale in listOf("pl", "en")) {
            compose.runOnIdle { language = locale }
            compose.onNodeWithTag("add").performScrollTo().assertIsDisplayed().assertIsEnabled()
                .performClick()
            compose.onNodeWithTag("pause").performScrollTo().assertIsDisplayed()
                .assertIsNotEnabled()
                .performTouchInput {
                    down(center)
                    up()
                }
            compose.onNodeWithTag("resume").performScrollTo().assertIsDisplayed().assertIsEnabled()
                .performSemanticsAction(SemanticsActions.RequestFocus) { it() }
            compose.onNodeWithTag("resume").performClick()
            assertAccessibleLayout(locale)
        }
        compose.runOnIdle { assertEquals(4, count) }
    }

    private fun assertAccessibleLayout(locale: String) {
        val density = compose.activity.resources.displayMetrics.density
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick))
            .fetchSemanticsNodes().forEach { node ->
                assertTrue(node.size.width >= 48 * density - 1)
                assertTrue(node.size.height >= 48 * density - 1)
            }
        val nodes = compose.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
            useUnmergedTree = true
        )
        repeat(nodes.fetchSemanticsNodes().size) { index ->
            nodes[index].performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
                val layouts = mutableListOf<TextLayoutResult>()
                action(layouts)
                layouts.forEach { layout ->
                    val text = layout.layoutInput.text.text
                    assertFalse(
                        "$locale: vertical overflow for '$text' (${layout.size})",
                        layout.didOverflowHeight
                    )
                    val bounds = (0 until layout.lineCount).map { line ->
                        layout.getLineLeft(line) to layout.getLineRight(line)
                    }
                    assertTrue(
                        "$locale: '$text' (${layout.size}), line bounds: $bounds",
                        (0 until layout.lineCount).none { line ->
                            layout.isLineEllipsized(line) ||
                                layout.getLineRight(line) > layout.size.width + 1f ||
                                layout.getLineLeft(line) < -1f
                        }
                    )
                }
            }
        }
    }
}
