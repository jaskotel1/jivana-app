package com.uniccomj.jivana.core.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemBarPixelMeasurementTest {
    @Test
    fun coloredBatteryFillIsNotMistakenForTheMonochromeStatusTint() {
        val bitmap = Bitmap.createBitmap(256, 64, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.rgb(255, 248, 239))
            canvas.drawRect(100f, 12f, 180f, 52f, Paint().apply { color = Color.rgb(24, 204, 71) })
            canvas.drawRect(64f, 16f, 82f, 48f, Paint().apply { color = Color.BLACK })
            val pixels = inspectBar(bitmap, 0, 64, emptyList(), neutralIndicatorsOnly = true)
            assertEquals("#FFF8EF", pixels.background)
            assertEquals("#000000", pixels.indicator)
            assertTrue(pixels.contrast >= 3.0)
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun theOriginalLightNavigationTintStillFailsOnCream() {
        val bitmap = Bitmap.createBitmap(256, 64, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.rgb(255, 248, 239))
            canvas.drawRect(70f, 16f, 130f, 48f, Paint().apply { color = Color.rgb(197, 198, 208) })
            val pixels = inspectBar(bitmap, 0, 64, emptyList())
            assertEquals("#C5C6D0", pixels.indicator)
            assertTrue(pixels.contrast < 3.0)
        } finally {
            bitmap.recycle()
        }
    }
}
