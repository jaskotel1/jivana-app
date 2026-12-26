package com.uniccomj.jivana.core.ui.components

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.MainActivity
import com.uniccomj.jivana.core.ui.theme.JivanaSurfaceContainerLowest
import com.uniccomj.jivana.enterHome
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SystemBarsTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun passFirstLaunchGate() = compose.enterHome()

    @Test
    fun realActivityMeetsApprovedSystemBarContract() {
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
            var expectsProtection = false
            compose.activityRule.scenario.onActivity { activity ->
                val controller = WindowCompat.getInsetsController(
                    activity.window,
                    activity.window.decorView
                )
                assertTrue(controller.isAppearanceLightStatusBars)
                val insets = WindowInsetsCompat.toWindowInsetsCompat(
                    activity.window.decorView.rootWindowInsets
                )
                statusHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
                navigationHeight = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
                cutouts = insets.displayCutout?.boundingRects.orEmpty()
                val night =
                    activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                expectsProtection = arguments.getString("expectedProtection")?.toBoolean()
                    ?: (
                        Build.VERSION.SDK_INT == 35 && night == Configuration.UI_MODE_NIGHT_YES &&
                            insets.getInsets(WindowInsetsCompat.Type.tappableElement()).bottom > 0
                        )
                assertTrue(controller.isAppearanceLightNavigationBars != expectsProtection)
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
            compose.waitUntil(5_000) { compose.activity.hasWindowFocus() }
            val bitmap = captureSettledSystemBars(navigationHeight)
            File(folder, "$name.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            if (arguments.getString("captureSystemState").toBoolean()) {
                for ((label, command) in listOf(
                    "launcher" to
                        "dumpsys activity service com.google.android.apps.nexuslauncher/com.android.quickstep.TouchInteractionService",
                    "windows" to "dumpsys window windows",
                    "systemui" to "dumpsys activity service com.android.systemui/.SystemUIService"
                )) {
                    ParcelFileDescriptor.AutoCloseInputStream(
                        instrumentation.uiAutomation.executeShellCommand(command)
                    ).bufferedReader().use { reader ->
                        File(
                            folder,
                            "$name-$label.txt"
                        ).writeText(reader.readText())
                    }
                }
            }
            val status = inspectBar(bitmap, 0, statusHeight, cutouts, neutralIndicatorsOnly = true)
            val navigation =
                inspectBar(bitmap, bitmap.height - navigationHeight, bitmap.height, emptyList())
            File(folder, "$name.txt").writeText(
                "API=${Build.VERSION.SDK_INT} status=$status navigation=$navigation " +
                    "size=${bitmap.width}x${bitmap.height} " +
                    "insets=$statusHeight/$navigationHeight " +
                    "protection=$expectsProtection $configuration"
            )
            assertTrue("Status background: $status", status.creamFraction > MinimumCreamFraction)
            assertTrue("No dark status indicators", status.darkPixels >= MinimumIndicatorPixels)
            if (!expectsProtection) {
                assertTrue(
                    "Navigation background: $navigation",
                    navigation.creamFraction > MinimumCreamFraction
                )
                assertTrue(
                    "No dark navigation indicators",
                    navigation.darkPixels >= MinimumIndicatorPixels
                )
            } else {
                org.junit.Assert.assertEquals("#30243A", navigation.background)
                val aboveBar = inspectBar(
                    bitmap,
                    bitmap.height - navigationHeight - 8,
                    bitmap.height - navigationHeight,
                    emptyList(),
                    // This strip is the bottom edge of BottomNavigationBar.
                    referenceBackground = JivanaSurfaceContainerLowest.toArgb()
                )
                assertTrue(
                    "Protection exceeds navigation inset: $aboveBar",
                    aboveBar.creamFraction > 0.9
                )
            }
            assertTrue("Status contrast: $status", status.contrast >= 3.0)
            assertTrue("Navigation contrast: $navigation", navigation.contrast >= 3.0)
        }
    }
}

internal fun inspectBar(
    bitmap: Bitmap,
    top: Int,
    bottom: Int,
    cutouts: List<Rect>,
    neutralIndicatorsOnly: Boolean = false,
    referenceBackground: Int = Cream
): BarPixels {
    var cream = 0
    var dark = 0
    var total = 0
    val colors = mutableMapOf<Int, Int>()
    for (y in top until bottom) {
        for (x in EdgeMargin until bitmap.width - EdgeMargin) {
            if (cutouts.any { it.contains(x, y) }) continue
            val pixel = bitmap.getPixel(x, y)
            colors[pixel] = (colors[pixel] ?: 0) + 1
            if (pixel == referenceBackground) cream++
            if (pixelContrast(pixel, Cream) >= 3.0) {
                dark++
            }
            total++
        }
    }
    val background = colors.maxBy { it.value }.key
    val indicator = colors.filter { (color, count) ->
        // A colored battery fill is a background, not the monochrome tint requested by the app.
        val channels = listOf(Color.red(color), Color.green(color), Color.blue(color))
        val neutral = channels.max() - channels.min() <= 32
        count >= MinimumIndicatorPixels && pixelContrast(color, background) > 1.1 &&
            (!neutralIndicatorsOnly || neutral)
    }.maxByOrNull { it.value }?.key ?: background
    return BarPixels(
        cream.toDouble() / total,
        dark,
        "#%06X".format(background and 0xFFFFFF),
        "#%06X".format(indicator and 0xFFFFFF),
        pixelContrast(indicator, background)
    )
}

internal data class BarPixels(
    val creamFraction: Double,
    val darkPixels: Int,
    val background: String,
    val indicator: String,
    val contrast: Double
)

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
    val first = luminance(background)
    val second = luminance(pixel)
    return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
}
private val Cream = Color.rgb(255, 248, 239)
