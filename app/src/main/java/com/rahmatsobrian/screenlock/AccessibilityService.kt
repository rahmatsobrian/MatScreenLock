package com.rahmatsobrian.screenlock

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import androidx.core.content.ContextCompat

/**
 * Core of the app.
 *
 * How it works (no root, no private APIs):
 *  1. A transparent TYPE_ACCESSIBILITY_OVERLAY window, exactly as tall as the status bar, is
 *     added at the top of the screen. This is the only non-root way to receive touches on the
 *     status bar area (touches that go to SystemUI are not readable by normal apps).
 *  2. [StatusBarTouchView] detects the double tap.
 *  3. We call performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) -> the real system screen lock,
 *     the same path as pressing the power button (screen off + keyguard).
 *
 * The strip is made non-touchable (touches fall through) when:
 *  - the device is locked / screen is off,
 *  - the notification shade or Quick Settings is open (detected via accessibility windows),
 *  - the status bar is hidden (immersive / fullscreen apps), when the system reports it.
 */
class LockAccessibilityService : AccessibilityService() {

    private val settings by lazy { SettingsRepository(this) }
    private val windowManager by lazy { getSystemService(WindowManager::class.java) }
    private val keyguardManager by lazy { getSystemService(KeyguardManager::class.java) }
    private val powerManager by lazy { getSystemService(PowerManager::class.java) }
    private val handler = Handler(Looper.getMainLooper())

    private var overlay: StatusBarTouchView? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var overlayTouchable = true

    private var shadeOpen = false
    private var statusBarVisible = true
    private var insetsReliable = false // becomes true once the system has told us "visible" at least once
    private var lastLockAt = 0L
    private var receiverRegistered = false

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        handler.post { syncOverlay() }
    }

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            handler.post {
                updateShadeState()
                syncOverlay()
            }
        }
    }

    private val shadeCheck = Runnable { updateShadeState() }

    // ---------------------------------------------------------------- lifecycle

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        settings.register(prefListener)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, stateReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiverRegistered = true

        Notifier.cancel(this)
        handler.post {
            updateShadeState()
            syncOverlay()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOWS_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                handler.removeCallbacks(shadeCheck)
                handler.postDelayed(shadeCheck, 60L)
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Rotation / fold change -> status bar height changes, rebuild the strip.
        handler.post {
            removeOverlay()
            updateShadeState()
            syncOverlay()
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        tearDown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        tearDown()
        super.onDestroy()
    }

    private fun tearDown() {
        handler.removeCallbacksAndMessages(null)
        removeOverlay()
        settings.unregister(prefListener)
        if (receiverRegistered) {
            try {
                unregisterReceiver(stateReceiver)
            } catch (_: IllegalArgumentException) {
            }
            receiverRegistered = false
        }
        if (instance === this) instance = null
    }

    // ---------------------------------------------------------------- actions

    /** Real system screen lock. Returns false if ignored (debounce) or refused by the system. */
    fun lockScreen(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastLockAt < LOCK_DEBOUNCE_MS) return false // prevent double trigger
        lastLockAt = now
        return performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
    }

    private fun onSwipeDown(xFraction: Float) {
        performGlobalAction(
            if (xFraction >= 0.66f) GLOBAL_ACTION_QUICK_SETTINGS else GLOBAL_ACTION_NOTIFICATIONS
        )
    }

    // ---------------------------------------------------------------- overlay management

    private fun syncOverlay() {
        if (!settings.doubleTapEnabled) {
            removeOverlay()
            return
        }

        val view = overlay ?: createOverlay() ?: return
        view.intervalMs = settings.intervalMs.toLong()
        view.doubleTapSlopPx = tapSlopPx(settings.sensitivity)

        val touchable = shouldBeTouchable()
        if (touchable != overlayTouchable) {
            val params = overlayParams ?: return
            overlayTouchable = touchable
            params.flags = flagsFor(touchable)
            try {
                windowManager.updateViewLayout(view, params)
            } catch (_: Exception) {
                removeOverlay()
            }
        }
    }

    private fun createOverlay(): StatusBarTouchView? {
        val touchable = shouldBeTouchable()
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            statusBarHeightPx(),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flagsFor(touchable),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
            title = "MatScreenLock status bar strip"
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        val view = StatusBarTouchView(
            context = this,
            onDoubleTap = { lockScreen() },
            onSwipeDown = { fraction -> onSwipeDown(fraction) },
            onStatusBarVisibility = { visible -> handler.post { onStatusBarVisibility(visible) } }
        )

        return try {
            windowManager.addView(view, params)
            overlay = view
            overlayParams = params
            overlayTouchable = touchable
            view
        } catch (_: Exception) {
            null
        }
    }

    private fun removeOverlay() {
        overlay?.let {
            try {
                windowManager.removeViewImmediate(it)
            } catch (_: Exception) {
            }
        }
        overlay = null
        overlayParams = null
        overlayTouchable = true
    }

    private fun flagsFor(touchable: Boolean): Int {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        if (!touchable) flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        return flags
    }

    private fun shouldBeTouchable(): Boolean =
        !shadeOpen &&
            (statusBarVisible || !insetsReliable) &&
            powerManager.isInteractive &&
            !keyguardManager.isKeyguardLocked

    private fun onStatusBarVisibility(visible: Boolean) {
        if (visible) insetsReliable = true
        if (statusBarVisible != visible) {
            statusBarVisible = visible
            syncOverlay()
        }
    }

    // ---------------------------------------------------------------- shade detection

    /**
     * The expanded notification shade / Quick Settings is a system window that starts at the
     * top of the screen and is much taller than the status bar. While it is open we let touches
     * pass through so the user can use the shade normally. This is a heuristic and can differ
     * per ROM; on a false positive the worst case is that double tap is temporarily inactive.
     */
    private fun updateShadeState() {
        val open = try {
            detectShadeOpen()
        } catch (_: Exception) {
            false
        }
        if (open != shadeOpen) {
            shadeOpen = open
        }
        syncOverlay()
    }

    private fun detectShadeOpen(): Boolean {
        val list = windows
        if (list.isNullOrEmpty()) return false
        val minHeight = statusBarHeightPx() * 3
        val bounds = Rect()
        var open = false
        for (window in list) {
            if (!open && window.type == AccessibilityWindowInfo.TYPE_SYSTEM) {
                window.getBoundsInScreen(bounds)
                if (bounds.top <= 0 && bounds.height() > minHeight) open = true
            }
            @Suppress("DEPRECATION")
            window.recycle()
        }
        return open
    }

    // ---------------------------------------------------------------- sizing

    private fun statusBarHeightPx(): Int {
        if (Build.VERSION.SDK_INT >= 30) {
            val h = windowManager.currentWindowMetrics.windowInsets
                .getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
            if (h > 0) return h
        }
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id)
        else (24 * resources.displayMetrics.density).toInt()
    }

    private fun tapSlopPx(sensitivity: Int): Float {
        val dp = when (sensitivity) {
            1 -> 16f
            3 -> 48f
            else -> 28f
        }
        return dp * resources.displayMetrics.density
    }

    companion object {
        private const val LOCK_DEBOUNCE_MS = 1500L

        @Volatile
        var instance: LockAccessibilityService? = null
            private set
    }
}
