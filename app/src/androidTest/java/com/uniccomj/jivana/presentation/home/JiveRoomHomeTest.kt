package com.uniccomj.jivana.presentation.home

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.MainActivity
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class JiveRoomHomeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun equippedHomeKeepsCharacterVisibleAboveFurniture() {
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(900)
        compose.waitForIdle()
        val room = compose.onNodeWithTag(
            "jive_room"
        ).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val character = compose.onNodeWithTag(
            "home_jive"
        ).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        DefaultRoomSlots.forEach { compose.onNodeWithTag("room_${it.id}").assertIsDisplayed() }
        assertTrue(room.contains(character.topLeft) && room.contains(character.bottomRight))
        SystemClock.sleep(500)
        val folder = File(compose.activity.getExternalFilesDir(null), "jiv85").apply { mkdirs() }
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(folder, "home-equipped.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
        val config = compose.activity.resources.configuration
        File(folder, "configuration.txt").writeText(
            "API=${android.os.Build.VERSION.SDK_INT} widthDp=${config.screenWidthDp} fontScale=${config.fontScale}"
        )
        compose.onNodeWithTag("home_scroll").performSemanticsAction(SemanticsActions.ScrollBy) {
            it(0f, room.height)
        }
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithTag("habit_create_open").assertIsDisplayed()
    }
}
