package com.uniccomj.jivana.presentation.home

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class JiveRoomSceneTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun baseRoomPreservesArtworkAspectWithoutEquipmentOrCharacter() {
        compose.setContent {
            JivanaTheme { JiveRoomScene(Modifier.fillMaxWidth(), slots = emptyList()) }
        }
        val room = compose.onNodeWithTag("jive_room")
        val bounds = room.fetchSemanticsNode().boundsInRoot
        assertTrue(abs(bounds.width / bounds.height - RoomAspectRatio) < .002f)
        compose.onNodeWithTag("room_lamp").assertDoesNotExist()
        compose.onNodeWithTag("home_jive").assertDoesNotExist()
        val folder = File(
            InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
            "jiv85"
        ).apply { mkdirs() }
        val bitmap = room.captureToImage().asAndroidBitmap()
        File(folder, "base-room.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
