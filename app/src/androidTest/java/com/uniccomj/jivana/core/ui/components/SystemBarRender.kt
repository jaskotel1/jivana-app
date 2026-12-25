package com.uniccomj.jivana.core.ui.components

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry

private const val SampleIntervalMs = 100L
private const val StableIntervalMs = 750L
private const val RenderTimeoutMs = 5_000L

/** App idleness cannot observe SystemUI's independently animated navigation tint. */
internal fun captureSettledSystemBars(navigationHeight: Int): Bitmap {
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    val deadline = SystemClock.uptimeMillis() + RenderTimeoutMs
    var previous = IntArray(0)
    var sample = IntArray(0)
    var stableSince = SystemClock.uptimeMillis()
    while (SystemClock.uptimeMillis() < deadline) {
        val frame = requireNotNull(automation.takeScreenshot()) { "System screenshot unavailable" }
        val now = SystemClock.uptimeMillis()
        val pixelCount = frame.width * navigationHeight
        if (sample.size != pixelCount) sample = IntArray(pixelCount)
        frame.getPixels(
            sample,
            0,
            frame.width,
            0,
            frame.height - navigationHeight,
            frame.width,
            navigationHeight
        )
        // Same pixels for a continuous interval, regardless of their color or contrast.
        if (!sample.contentEquals(previous)) {
            stableSince = now
            val reusable = previous
            previous = sample
            sample = reusable
        } else if (now - stableSince >= StableIntervalMs) {
            return frame
        }
        frame.recycle()
        SystemClock.sleep(SampleIntervalMs)
    }
    throw AssertionError("Navigation bar did not settle within ${RenderTimeoutMs}ms")
}
