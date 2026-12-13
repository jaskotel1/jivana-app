package com.uniccomj.jivana.core.ui.components

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.MainActivity
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemBarsTest {
    @Test
    fun realActivityUsesDarkIndicatorsOnCreamInTheRequestedSystemConfiguration() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val arguments = InstrumentationRegistry.getArguments()
        val name = arguments.getString("barsCase", "current")
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            instrumentation.waitForIdleSync()
            var statusHeight = 0
            var navigationHeight = 0
            var folder: File? = null
            scenario.onActivity { activity ->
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
                val night =
                    activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                arguments.getString("expectedNight")?.let {
                    assertTrue(
                        "System night mismatch",
                        (night == Configuration.UI_MODE_NIGHT_YES) == it.toBoolean()
                    )
                }
                folder = File(activity.getExternalFilesDir(null), "jiv102/bars").apply { mkdirs() }
            }
            android.os.SystemClock.sleep(700) // Await the system-bar transition.
            val bitmap = instrumentation.uiAutomation.takeScreenshot()
            File(folder, "$name.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            val status = inspectBar(bitmap, 0, statusHeight)
            val navigation = inspectBar(bitmap, bitmap.height - navigationHeight, bitmap.height)
            assertTrue("Status background: $status", status.first > MinimumCreamFraction)
            assertTrue(
                "Navigation background: $navigation",
                navigation.first > MinimumCreamFraction
            )
            assertTrue("No dark status indicators", status.second > 0)
            assertTrue("No dark navigation indicators", navigation.second > 0)
            File(folder, "$name.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            File(folder, "$name.txt").writeText(
                "API=${Build.VERSION.SDK_INT} status=$status navigation=$navigation " +
                    "size=${bitmap.width}x${bitmap.height} insets=$statusHeight/$navigationHeight"
            )
        }
    }

    private fun inspectBar(bitmap: Bitmap, top: Int, bottom: Int): Pair<Double, Int> {
        var cream = 0
        var dark = 0
        var total = 0
        for (y in top until bottom) {
            for (x in EdgeMargin until bitmap.width - EdgeMargin) {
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
