package com.uniccomj.jivana

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.rules.ActivityScenarioRule

/** Starts existing Home journeys after the first-launch gate has been resolved. */
internal fun AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>.enterHome() {
    val skip = activity.getString(R.string.onboarding_skip)
    val progress = activity.getString(R.string.ds_progress)
    waitUntil(10_000) {
        onAllNodes(hasText(skip) or (hasText(progress) and isSelectable()))
            .fetchSemanticsNodes().isNotEmpty()
    }
    if (onAllNodes(hasText(skip)).fetchSemanticsNodes().isNotEmpty()) {
        onNodeWithText(skip).performClick()
    }
    waitUntil(10_000) {
        onAllNodes(hasText(progress) and isSelectable()).fetchSemanticsNodes().isNotEmpty()
    }
}
