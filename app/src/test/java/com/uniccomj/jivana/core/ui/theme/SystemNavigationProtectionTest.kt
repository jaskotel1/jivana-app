package com.uniccomj.jivana.core.ui.theme

import androidx.core.graphics.Insets
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SystemNavigationProtectionTest {
    @Test
    fun statusBarTapsDoNotTurnGestureNavigationIntoButtonNavigation() {
        assertEquals(
            false,
            hasTappableSystemNavigation(Insets.of(0, 0, 0, 63), Insets.of(0, 136, 0, 0))
        )
        assertEquals(
            true,
            hasTappableSystemNavigation(Insets.of(0, 0, 0, 126), Insets.of(0, 136, 0, 126))
        )
        assertEquals(
            true,
            hasTappableSystemNavigation(Insets.of(0, 0, 126, 0), Insets.of(0, 0, 126, 0))
        )
        assertEquals(false, hasTappableSystemNavigation(Insets.NONE, Insets.of(0, 136, 0, 0)))
    }

    @Test
    fun onlyApi35NightAndTappableNavigationUsesTheApprovedException() {
        for (api in 26..37) {
            for (night in listOf(false, true)) {
                for (buttons in listOf(false, true)) {
                    assertEquals(
                        api == 35 && night && buttons,
                        needsSystemNavigationProtection(api, night, buttons),
                        "API=$api night=$night buttons=$buttons"
                    )
                }
            }
        }
    }
}
