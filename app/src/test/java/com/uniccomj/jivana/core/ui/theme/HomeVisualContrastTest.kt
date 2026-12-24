package com.uniccomj.jivana.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.uniccomj.jivana.core.ui.components.HomeCozyTone
import com.uniccomj.jivana.core.ui.components.homeCozyPalette
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HomeVisualContrastTest {
    @Test
    fun labelContrastMeetsMinimumAtBothGradientEnds() {
        HomeCozyTone.entries.filter { it != HomeCozyTone.Completed }.forEach { tone ->
            val palette = homeCozyPalette(tone)
            listOf(palette.top, palette.bottom).forEach { background ->
                assertTrue(contrast(palette.foreground, background) >= 4.5, "$tone: $background")
            }
        }
    }

    @Test
    fun completionMarkAndProgressRemainDistinguishable() {
        val completed = homeCozyPalette(HomeCozyTone.Completed)
        val ready = homeCozyPalette(HomeCozyTone.Ready)
        listOf(completed.top, completed.bottom).forEach {
            assertTrue(contrast(completed.foreground, it) >= 3)
        }
        listOf(ready.top, ready.bottom).forEach {
            assertTrue(contrast(ready.border, it) >= 3)
        }
        with(HomeVisualTokens) {
            assertTrue(contrast(ProgressTop, TrackTop) >= 3)
            assertTrue(contrast(ProgressBottom, TrackBottom) >= 3)
        }
    }

    private fun contrast(a: Color, b: Color): Double {
        val luminances = listOf(a.luminance(), b.luminance()).sorted()
        return (luminances.last() + 0.05) / (luminances.first() + 0.05)
    }
}
