package com.uniccomj.jivana.presentation.home

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.MainActivity
import com.uniccomj.jivana.enterHome
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class JiveRoomHomeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun passFirstLaunchGate() = compose.enterHome()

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
        val available = compose.onNodeWithTag("home_scroll").fetchSemanticsNode().boundsInRoot
        assertTrue(room.height / available.height in 0.55f..0.60f)
        val drawing = compose.onNodeWithTag("home_jive").captureToImage().asAndroidBitmap()
        // Measure the rendered body, excluding the canvas's transparent animation margins.
        val bodyColumns = (0 until drawing.width).filter { x ->
            (0 until drawing.height).count { y ->
                drawing.getPixel(x, y) and 0xFFFFFF == 0xD2ABF0
            } >
                10
        }
        val visibleWidth = bodyColumns.last() - bodyColumns.first() + 1
        assertTrue(visibleWidth / room.width in 0.34f..0.37f)
        SystemClock.sleep(500)
        val folder = File(compose.activity.getExternalFilesDir(null), "jiv85").apply { mkdirs() }
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(folder, "home-equipped.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
        val config = compose.activity.resources.configuration
        File(folder, "configuration.txt").writeText(
            "API=${android.os.Build.VERSION.SDK_INT} widthDp=${config.screenWidthDp} " +
                "fontScale=${config.fontScale} " +
                "sceneHeightRatio=${room.height / available.height} " +
                "bodyWidthRatio=${visibleWidth / room.width}"
        )
        compose.onNodeWithTag("home_scroll").performSemanticsAction(SemanticsActions.ScrollBy) {
            it(0f, room.height)
        }
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithTag("habit_create_open").assertIsDisplayed()
    }
}
