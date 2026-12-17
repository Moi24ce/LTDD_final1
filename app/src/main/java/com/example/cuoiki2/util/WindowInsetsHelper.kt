package com.example.cuoiki2.util

import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding

/**
 * Configures edge-to-edge display consistently across API 24..36 while keeping
 * system bars visible with appropriate icon contrast.
 */
fun ComponentActivity.setupEdgeToEdge(
    lightStatusBar: Boolean = true,
    lightNavigationBar: Boolean = true
) {
    val statusBarStyle = if (lightStatusBar) {
        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    } else {
        SystemBarStyle.dark(Color.TRANSPARENT)
    }
    val navBarStyle = if (lightNavigationBar) {
        SystemBarStyle.light(Color.TRANSPARENT, Color.argb(0x80, 0x1B, 0x1B, 0x1B))
    } else {
        SystemBarStyle.dark(Color.TRANSPARENT)
    }
    enableEdgeToEdge(
        statusBarStyle = statusBarStyle,
        navigationBarStyle = navBarStyle
    )
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    controller.isAppearanceLightStatusBars = lightStatusBar
    controller.isAppearanceLightNavigationBars = lightNavigationBar
}

/**
 * Applies system bar, display cutout, and optional IME insets as padding.
 * Preserves the view's initial XML padding and avoids accumulation when insets
 * are dispatched multiple times.
 */
fun View.applySystemBarInsets(
    applyLeft: Boolean = true,
    applyTop: Boolean = true,
    applyRight: Boolean = true,
    applyBottom: Boolean = true,
    includeIme: Boolean = false
) {
    val initialLeft = paddingLeft
    val initialTop = paddingTop
    val initialRight = paddingRight
    val initialBottom = paddingBottom

    val typeMask = WindowInsetsCompat.Type.systemBars() or
        WindowInsetsCompat.Type.displayCutout() or
        if (includeIme) WindowInsetsCompat.Type.ime() else 0

    ViewCompat.setOnApplyWindowInsetsListener(this) { view, windowInsets ->
        val insets = windowInsets.getInsets(typeMask)
        view.updatePadding(
            left = if (applyLeft) initialLeft + insets.left else initialLeft,
            top = if (applyTop) initialTop + insets.top else initialTop,
            right = if (applyRight) initialRight + insets.right else initialRight,
            bottom = if (applyBottom) initialBottom + insets.bottom else initialBottom
        )
        windowInsets
    }
    requestApplyInsetsWhenAttached()
}

/**
 * Applies bottom/right navigation bar (and optional IME) insets as margins while
 * preserving the view's initial margins.
 */
fun View.applyBottomSystemBarMargin(includeIme: Boolean = false) {
    val lp = layoutParams as? ViewGroup.MarginLayoutParams ?: return
    val initialBottom = lp.bottomMargin
    val initialRight = lp.rightMargin

    val typeMask = WindowInsetsCompat.Type.navigationBars() or
        WindowInsetsCompat.Type.displayCutout() or
        if (includeIme) WindowInsetsCompat.Type.ime() else 0

    ViewCompat.setOnApplyWindowInsetsListener(this) { view, windowInsets ->
        val insets = windowInsets.getInsets(typeMask)
        view.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            bottomMargin = initialBottom + insets.bottom
            rightMargin = initialRight + insets.right
        }
        windowInsets
    }
    requestApplyInsetsWhenAttached()
}

private fun View.requestApplyInsetsWhenAttached() {
    if (isAttachedToWindow) {
        ViewCompat.requestApplyInsets(this)
    } else {
        addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                v.removeOnAttachStateChangeListener(this)
                ViewCompat.requestApplyInsets(v)
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        })
    }
}
