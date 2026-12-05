package com.rahmatsobrian.screenlock

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Invisible strip that sits exactly over the status bar (added by the AccessibilityService as a
 * TYPE_ACCESSIBILITY_OVERLAY window). Apps cannot read touches that go to SystemUI, so this strip
 * is what lets us see taps on the status bar area.
 *
 * Because the strip takes the touches, it must also forward the "pull down" gesture itself:
 * a swipe down opens the notification shade (or Quick Settings for the right side / two fingers)
 * through the official global actions.
 */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class StatusBarTouchView(
    context: Context,
    private val onDoubleTap: () -> Unit,
    private val onSwipeDown: (xFraction: Float) -> Unit,
    private val onStatusBarVisibility: (visible: Boolean) -> Unit,
) : View(context) {

    /** Max time between the two taps. */
    var intervalMs: Long = 300L

    /** Max distance (px) between the two taps. */
    var doubleTapSlopPx: Float = 60f

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val maxTapDurationMs = ViewConfiguration.getLongPressTimeout().toLong()

    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var swipeFired = false
    private var multiTouch = false

    private var lastTapTime = 0L
    private var lastTapX = 0f
    private var lastTapY = 0f
    private val resetRunnable = Runnable { lastTapTime = 0L }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                downTime = event.eventTime
                swipeFired = false
                multiTouch = false
            }

            MotionEvent.ACTION_POINTER_DOWN -> multiTouch = true

            MotionEvent.ACTION_MOVE -> if (!swipeFired) {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (dy > touchSlop * 2 && abs(dy) > abs(dx)) {
                    swipeFired = true
                    resetTap()
                    val fraction = if (multiTouch) 1f else downX / width.coerceAtLeast(1)
                    onSwipeDown(fraction)
                }
            }

            MotionEvent.ACTION_UP -> {
                if (!swipeFired && !multiTouch) {
                    val moved = hypot(event.rawX - downX, event.rawY - downY)
                    val duration = event.eventTime - downTime
                    if (moved <= touchSlop * 1.5f && duration <= maxTapDurationMs) {
                        handleTap(event.eventTime, downX, downY)
                    } else {
                        resetTap()
                    }
                } else {
                    resetTap()
                }
            }

            MotionEvent.ACTION_CANCEL -> resetTap()
        }
        return true
    }

    private fun handleTap(now: Long, x: Float, y: Float) {
        removeCallbacks(resetRunnable)
        val isSecondTap = lastTapTime != 0L &&
            now - lastTapTime <= intervalMs &&
            hypot(x - lastTapX, y - lastTapY) <= doubleTapSlopPx

        if (isSecondTap) {
            lastTapTime = 0L
            onDoubleTap()
        } else {
            lastTapTime = now
            lastTapX = x
            lastTapY = y
            postDelayed(resetRunnable, intervalMs) // reset gesture after timeout
        }
    }

    private fun resetTap() {
        removeCallbacks(resetRunnable)
        lastTapTime = 0L
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        @Suppress("DEPRECATION")
        val visible = if (Build.VERSION.SDK_INT >= 30) {
            insets.isVisible(WindowInsets.Type.statusBars())
        } else {
            insets.systemWindowInsetTop > 0
        }
        onStatusBarVisibility(visible)
        return super.onApplyWindowInsets(insets)
    }

    override fun onDetachedFromWindow() {
        resetTap()
        super.onDetachedFromWindow()
    }
}
