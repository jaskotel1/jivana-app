package com.uniccomj.jivana.presentation.progress

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import java.time.YearMonth
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ProgressMonthLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun monthNameIsNotSplitAtCurrentDeviceWidthAndFontScale() {
        val month = YearMonth.of(2026, 12)
        compose.setContent {
            JivanaTheme {
                // Screen and card gutters in the real Progress layout, at the device's font scale.
                Box(Modifier.fillMaxWidth().padding(horizontal = 32.dp)) {
                    MonthControls(month, month.minusMonths(1), month.plusMonths(1)) {}
                }
            }
        }
        compose.onNodeWithTag("progress_month")
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { getLayout ->
                val results = mutableListOf<TextLayoutResult>()
                assertTrue(getLayout(results))
                val layout = results.single()
                val name = layout.layoutInput.text.text.substringBefore(' ')
                assertTrue(name.isNotEmpty())
                assertTrue(
                    "The month name is split or clipped",
                    layout.getLineForOffset(0) == layout.getLineForOffset(name.lastIndex) &&
                        !layout.hasVisualOverflow
                )
            }
    }
}
