package com.uniccomj.jivana.core.ui.components

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.MainActivity
import com.uniccomj.jivana.enterHome
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SystemBarsLiveChangesTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun passFirstLaunchGate() = compose.enterHome()

    @Test
    fun systemThemeAndNavigationCanChangeWhileTheAppProcessStaysAlive() {
        compose.mainClock.autoAdvance = false
        val process = Process.myPid()
        val originalNight = shell("cmd uimode night").trim().substringAfter("Night mode: ")
        val originalOverlay = if (Build.VERSION.SDK_INT >= 29) activeNavigationOverlay() else null
        val steps = if (Build.VERSION.SDK_INT >= 29) {
            listOf(false to true, true to true, true to false, false to false, false to true)
        } else {
            listOf(false to true, true to true, false to true)
        }
        try {
            for ((index, step) in steps.withIndex()) {
                val (night, buttons) = step
                shell("cmd uimode night ${if (night) "yes" else "no"}")
                if (Build.VERSION.SDK_INT >= 29) {
                    val mode = if (buttons) "threebutton" else "gestural"
                    shell(
                        "cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.$mode"
                    )
                }
                compose.waitUntil(15_000) {
                    compose.mainClock.advanceTimeBy(32)
                    val activity = compose.activity
                    val actualNight = activity.resources.configuration.uiMode and
                        Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
                    val insets = WindowInsetsCompat.toWindowInsetsCompat(
                        activity.window.decorView.rootWindowInsets
                    )
                    activity.hasWindowFocus() && actualNight == night &&
                        (insets.getInsets(WindowInsetsCompat.Type.tappableElement()).bottom > 0) ==
                        buttons
                }
                compose.mainClock.advanceTimeBy(700)
                assertEquals(
                    "Process restarted during configuration change",
                    process,
                    Process.myPid()
                )
                verifyRender(index, night, buttons)
            }
        } finally {
            try {
                if (originalOverlay != null) {
                    shell("cmd overlay enable-exclusive --category $originalOverlay")
                }
            } finally {
                shell("cmd uimode night $originalNight")
            }
        }
    }

    private fun verifyRender(index: Int, night: Boolean, buttons: Boolean) {
        val activity = compose.activity
        val insets = WindowInsetsCompat.toWindowInsetsCompat(
            activity.window.decorView.rootWindowInsets
        )
        val navigationHeight = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
        val protection = Build.VERSION.SDK_INT == 35 && night && buttons
        val controller = WindowCompat.getInsetsController(
            activity.window,
            activity.window.decorView
        )
        assertEquals(!protection, controller.isAppearanceLightNavigationBars)
        val folder = File(activity.getExternalFilesDir(null), "jiv102/live").apply { mkdirs() }
        val name = "api${Build.VERSION.SDK_INT}_${index}_night${night}_buttons$buttons"
        val bitmap = captureSettledSystemBars(navigationHeight)
        val pixels = try {
            File(folder, "$name.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            inspectBar(bitmap, bitmap.height - navigationHeight, bitmap.height, emptyList())
        } finally {
            bitmap.recycle()
        }
        File(folder, "$name.txt").writeText(
            "pid=${Process.myPid()} night=$night buttons=$buttons protection=$protection pixels=$pixels"
        )
        assertEquals(if (protection) "#30243A" else "#FFF8EF", pixels.background)
        assertTrue("System navigation contrast: $pixels", pixels.contrast >= 3.0)
    }

    private fun activeNavigationOverlay(): String = shell("cmd overlay list android").lineSequence()
        .map(String::trim)
        .first { it.startsWith("[x] com.android.internal.systemui.navbar.") }
        .removePrefix("[x] ")

    private fun shell(command: String): String = ParcelFileDescriptor.AutoCloseInputStream(
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
    ).bufferedReader().use { it.readText() }
}
