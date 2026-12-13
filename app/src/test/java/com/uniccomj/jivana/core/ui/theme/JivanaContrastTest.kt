package com.uniccomj.jivana.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class JivanaContrastTest {
    @Test
    fun textRemainsReadableOnEveryApprovedSurfaceAndSemanticContainer() {
        val c = JivanaColorScheme
        val pairs = listOf(
            c.onPrimary to c.primary,
            c.onPrimaryContainer to c.primaryContainer,
            c.onSecondary to c.secondary,
            c.onSecondaryContainer to c.secondaryContainer,
            c.onTertiary to c.tertiary,
            c.onTertiaryContainer to c.tertiaryContainer,
            c.onError to c.error,
            c.onErrorContainer to c.errorContainer,
            c.inverseOnSurface to c.inverseSurface,
            c.inversePrimary to c.inverseSurface,
            c.onSurfaceVariant to c.surfaceContainerHigh,
            c.onSurfaceVariant to c.surfaceContainerHighest
        ) + listOf(
            c.surface,
            c.surfaceContainerLowest,
            c.surfaceContainerLow,
            c.surfaceContainer,
            c.surfaceContainerHigh,
            c.surfaceContainerHighest
        ).map { c.onSurface to it }
        pairs.forEach { (text, background) ->
            assertTrue(contrast(text, background) >= 4.5, "Unreadable pair: $text / $background")
        }
    }

    @Test
    fun essentialBoundariesAndFocusRemainVisibleOnTheDarkestLightSurface() {
        val c = JivanaColorScheme
        listOf(c.outline, c.primary).forEach { foreground ->
            assertTrue(contrast(foreground, c.surfaceContainerHighest) >= 3.0)
        }
    }

    private fun contrast(a: Color, b: Color): Double {
        val luminances = listOf(a.luminance(), b.luminance()).sorted()
        return (luminances.last() + 0.05) / (luminances.first() + 0.05)
    }
}
