package com.uniccomj.jivana.presentation.progress

import android.content.res.Configuration
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.BottomNavigationBar
import com.uniccomj.jivana.core.ui.components.MainTab
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import java.time.YearMonth
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class ProgressLayoutTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun navigationAndMonthLabelsFitAtStandardAndLargeTextSizesInBothLanguages() {
        var config by mutableStateOf(LayoutCase("pl", 411, 1f))
        val month = YearMonth.of(2026, 12)
        compose.setContent {
            val configuration = Configuration(LocalConfiguration.current).apply {
                setLocales(LocaleList(Locale.forLanguageTag(config.language)))
                fontScale = config.scale
                screenWidthDp = config.width
            }
            val localized = compose.activity.createConfigurationContext(configuration)
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalResources provides localized.resources,
                LocalConfiguration provides configuration,
                LocalDensity provides Density(LocalDensity.current.density, config.scale)
            ) {
                JivanaTheme {
                    Column(Modifier.width(config.width.dp)) {
                        Column(Modifier.padding(32.dp)) {
                            MonthControls(month, month.minusMonths(1), month.plusMonths(1)) {}
                        }
                        BottomNavigationBar(MainTab.Progress, onSelect = {})
                    }
                }
            }
        }
        for (locale in listOf("pl", "en")) {
            for ((width, font) in listOf(411 to 1f, 320 to 2f)) {
                val current = LayoutCase(locale, width, font)
                compose.runOnIdle { config = current }
                checkNavigation(current)
                checkWords(compose.onNodeWithTag("progress_month").assertIsDisplayed().layout())
            }
        }
    }

    private fun checkNavigation(case: LayoutCase) {
        val configuration = Configuration(compose.activity.resources.configuration).apply {
            setLocales(LocaleList(Locale.forLanguageTag(case.language)))
        }
        val context = compose.activity.createConfigurationContext(configuration)
        for (id in listOf(R.string.home_title, R.string.ds_progress, R.string.ds_jive)) {
            val label = context.getString(id)
            val layout = compose.onNodeWithText(label, useUnmergedTree = true)
                .assertIsDisplayed().layout()
            assertFalse("$case clips '$label'", layout.hasVisualOverflow)
            assertEquals("$case splits '$label'", 1, layout.lineCount)
        }
    }

    private fun checkWords(layout: TextLayoutResult) {
        val text = layout.layoutInput.text.text
        assertFalse("Month label clips '$text'", layout.hasVisualOverflow)
        for (line in 0 until layout.lineCount - 1) {
            val boundary = layout.getLineEnd(line)
            val splitsWord = boundary in 1 until text.length &&
                text[boundary - 1].isLetter() && text[boundary].isLetter()
            assertFalse("Month label splits '$text' at $boundary", splitsWord)
        }
    }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single()
    }

    private data class LayoutCase(val language: String, val width: Int, val scale: Float)
}
