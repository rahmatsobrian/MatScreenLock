package com.rahmatsobrian.screenlock

import android.content.Context
import android.view.View

/**
 * Full-screen, invisible, NOT touchable window that does NOT use LAYOUT_IN_SCREEN, so the system
 * lays it out below the status bar when the bar is visible and from y = 0 when the bar is hidden
 * (fullscreen / immersive). Its top position on screen is therefore a second, independent signal
 * for "is the status bar visible right now".
 */
class StatusBarProbeView(
    context: Context,
    private val onTopChanged: (topPx: Int) -> Unit,
) : View(context) {

    private val location = IntArray(2)
    private var lastTop = Int.MIN_VALUE

    private val layoutListener = android.view.ViewTreeObserver.OnGlobalLayoutListener { report() }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun report() {
        getLocationOnScreen(location)
        if (location[1] != lastTop) {
            lastTop = location[1]
            onTopChanged(lastTop)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnGlobalLayoutListener(layoutListener)
        post { report() }
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnGlobalLayoutListener(layoutListener)
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        post { report() }
    }
}
