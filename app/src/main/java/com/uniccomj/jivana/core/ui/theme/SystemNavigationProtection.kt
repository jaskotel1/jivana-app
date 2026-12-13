package com.uniccomj.jivana.core.ui.theme

import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowInsets
import android.widget.FrameLayout
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.Insets
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

/** API 35 Pixel Launcher can override requested dark buttons with its light Taskbar tint. */
internal fun Window.installSystemNavigationProtection() {
    if (Build.VERSION.SDK_INT != Build.VERSION_CODES.VANILLA_ICE_CREAM) return
    val decor = decorView as ViewGroup
    val existing = decor.findViewWithTag<View>(ProtectionTag)
    if (existing != null) {
        existing.requestApplyInsets()
        return
    }
    decor.addView(
        SystemNavigationProtection(this).apply { tag = ProtectionTag },
        FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    )
}

internal fun needsSystemNavigationProtection(
    api: Int,
    night: Boolean,
    hasTappableNavigation: Boolean
) = api == Build.VERSION_CODES.VANILLA_ICE_CREAM && night && hasTappableNavigation

internal fun hasTappableSystemNavigation(navigation: Insets, tappable: Insets) =
    (navigation.bottom > 0 && tappable.bottom > 0) ||
        (navigation.left > 0 && tappable.left > 0) ||
        (navigation.right > 0 && tappable.right > 0) ||
        (navigation.top > 0 && tappable.top > 0)

/** Non-interactive paint below the system window; it never replaces or intercepts system buttons. */
private class SystemNavigationProtection(private val hostWindow: Window) :
    View(hostWindow.context) {
    private val paint = Paint().apply { color = JivanaOnSurface.toArgb() }
    private var protectedInsets = Insets.NONE

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isClickable = false
        isFocusable = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        requestApplyInsets()
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        val compat = WindowInsetsCompat.toWindowInsetsCompat(insets, this)
        val navigation = compat.getInsets(WindowInsetsCompat.Type.navigationBars())
        val tappable = compat.getInsets(WindowInsetsCompat.Type.tappableElement())
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        val protect = needsSystemNavigationProtection(
            Build.VERSION.SDK_INT,
            night,
            hasTappableSystemNavigation(navigation, tappable) &&
                compat.isVisible(WindowInsetsCompat.Type.navigationBars())
        )
        protectedInsets = if (protect) navigation else Insets.NONE
        WindowCompat.getInsetsController(hostWindow, hostWindow.decorView)
            .isAppearanceLightNavigationBars = !protect
        invalidate()
        return insets // Do not consume insets intended for Compose or other siblings.
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        requestApplyInsets()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val area = protectedInsets
        if (area.bottom > 0) {
            canvas.drawRect(
                0f,
                height - area.bottom.toFloat(),
                width.toFloat(),
                height.toFloat(),
                paint
            )
        }
        if (area.left > 0) canvas.drawRect(0f, 0f, area.left.toFloat(), height.toFloat(), paint)
        if (area.right > 0) {
            canvas.drawRect(
                width - area.right.toFloat(),
                0f,
                width.toFloat(),
                height.toFloat(),
                paint
            )
        }
        if (area.top > 0) canvas.drawRect(0f, 0f, width.toFloat(), area.top.toFloat(), paint)
    }
}

private const val ProtectionTag = "jivana_system_navigation_protection"
