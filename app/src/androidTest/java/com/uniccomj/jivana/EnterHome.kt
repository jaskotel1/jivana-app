package com.uniccomj.jivana

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.rules.ActivityScenarioRule

/** Starts existing Home journeys after the first-launch gate has been resolved. */
internal fun AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>.enterHome() {
    val skip = hasText(activity.getString(R.string.onboarding_skip))
    val progress = hasText(activity.getString(R.string.ds_progress)) and isSelectable()
    val wasAutoAdvancing = mainClock.autoAdvance
    // Both the introduction and Home render Jive's idle animation.
    mainClock.autoAdvance = false
    try {
        waitUntil(10_000) {
            mainClock.advanceTimeByFrame()
            onAllNodes(skip or progress).fetchSemanticsNodes().isNotEmpty()
        }
        if (onAllNodes(skip).fetchSemanticsNodes().isNotEmpty()) {
            onNode(skip).performClick()
        }
        waitUntil(10_000) {
            mainClock.advanceTimeByFrame()
            onAllNodes(progress).fetchSemanticsNodes().isNotEmpty()
        }
    } finally {
        mainClock.autoAdvance = wasAutoAdvancing
    }
}
