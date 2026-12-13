package com.uniccomj.jivana.core.ui.components

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.os.Build
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.MainActivity
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SystemBarsTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun realActivityUsesDarkIndicatorsOnCreamInTheRequestedSystemConfiguration() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val arguments = InstrumentationRegistry.getArguments()
        val name = arguments.getString("barsCase", "current")
        arguments.getString("expectedApi")?.let {
            org.junit.Assert.assertEquals("Wrong emulator API", it.toInt(), Build.VERSION.SDK_INT)
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(700)
        run {
            var statusHeight = 0
            var navigationHeight = 0
            var folder: File? = null
            var cutouts: List<Rect> = emptyList()
            var configuration = ""
            compose.activityRule.scenario.onActivity { activity ->
                val controller = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertTrue(controller.isAppearanceLightStatusBars)
                assertTrue(controller.isAppearanceLightNavigationBars)
                val insets = WindowInsetsCompat.toWindowInsetsCompat(
                    activity.window.decorView.rootWindowInsets
                )
                statusHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
                navigationHeight = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
                cutouts = insets.displayCutout?.boundingRects.orEmpty()
                val night =
                    activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                arguments.getString("expectedNight")?.let {
                    assertTrue(
                        "System night mismatch",
                        (night == Configuration.UI_MODE_NIGHT_YES) == it.toBoolean()
                    )
                }
                folder = File(activity.getExternalFilesDir(null), "jiv102/bars").apply { mkdirs() }
                configuration = "fingerprint=${Build.FINGERPRINT} " +
                    "density=${activity.resources.displayMetrics.densityDpi} " +
                    "fontScale=${activity.resources.configuration.fontScale} night=$night cutouts=$cutouts"
            }
            android.os.SystemClock.sleep(700) // Await the system-bar transition.
            val bitmap = instrumentation.uiAutomation.takeScreenshot()
            File(folder, "$name.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            val status = inspectBar(bitmap, 0, statusHeight, cutouts)
            val navigation =
                inspectBar(bitmap, bitmap.height - navigationHeight, bitmap.height, emptyList())
            File(folder, "$name.txt").writeText(
                "API=${Build.VERSION.SDK_INT} status=$status navigation=$navigation " +
                    "size=${bitmap.width}x${bitmap.height} insets=$statusHeight/$navigationHeight $configuration"
            )
            assertTrue("Status background: $status", status.first > MinimumCreamFraction)
            assertTrue(
                "Navigation background: $navigation",
                navigation.first > MinimumCreamFraction
            )
            assertTrue("No dark status indicators", status.second >= MinimumIndicatorPixels)
            assertTrue("No dark navigation indicators", navigation.second >= MinimumIndicatorPixels)
        }
    }

    private fun inspectBar(
        bitmap: Bitmap,
        top: Int,
        bottom: Int,
        cutouts: List<Rect>
    ): Pair<Double, Int> {
        var cream = 0
        var dark = 0
        var total = 0
        for (y in top until bottom) {
            for (x in EdgeMargin until bitmap.width - EdgeMargin) {
                if (cutouts.any { it.contains(x, y) }) continue
                val pixel = bitmap.getPixel(x, y)
                if (pixel == Cream) cream++
                if (pixelContrast(pixel, Cream) >= 3.0) {
                    dark++
                }
                total++
            }
        }
        return cream.toDouble() / total to dark
    }
}

private const val MinimumCreamFraction = 0.65
private const val EdgeMargin = 60
private const val MinimumIndicatorPixels = 20
private fun pixelContrast(pixel: Int, background: Int): Double {
    fun luminance(color: Int): Double {
        fun channel(value: Int): Double {
            val s = value / 255.0
            return if (s <= 0.04045) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(Color.red(color)) + 0.7152 * channel(Color.green(color)) +
            0.0722 * channel(Color.blue(color))
    }
    return (luminance(background) + 0.05) / (luminance(pixel) + 0.05)
}
private val Cream = Color.rgb(255, 248, 239)
