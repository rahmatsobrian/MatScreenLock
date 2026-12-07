package com.rahmatsobrian.screenlock

import android.content.Context
import android.content.SharedPreferences

/**
 * Tiny SharedPreferences wrapper. Everything is persisted on disk, so the
 * configuration survives reboots and process death automatically.
 */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var doubleTapEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    /** Max time between two taps, 150..600 ms (default 300). */
    var intervalMs: Int
        get() = prefs.getInt(KEY_INTERVAL, DEFAULT_INTERVAL_MS).coerceIn(MIN_INTERVAL_MS, MAX_INTERVAL_MS)
        set(value) = prefs.edit().putInt(KEY_INTERVAL, value.coerceIn(MIN_INTERVAL_MS, MAX_INTERVAL_MS)).apply()

    /** 1 = strict, 2 = normal, 3 = forgiving (how far apart the two taps may land). */
    var sensitivity: Int
        get() = prefs.getInt(KEY_SENSITIVITY, 2).coerceIn(1, 3)
        set(value) = prefs.edit().putInt(KEY_SENSITIVITY, value.coerceIn(1, 3)).apply()

    /** The user confirmed they enabled Auto Start for their ROM (Android cannot tell us). */
    var autoStartConfirmed: Boolean
        get() = prefs.getBoolean(KEY_AUTOSTART, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTOSTART, value).apply()

    /** Learned once: the insets signal has been seen reporting "status bar visible", so it can be trusted. */
    var insetsSignalTrusted: Boolean
        get() = prefs.getBoolean(KEY_INSETS_TRUSTED, false)
        set(value) = prefs.edit().putBoolean(KEY_INSETS_TRUSTED, value).apply()

    /** Same for the probe-window signal. */
    var probeSignalTrusted: Boolean
        get() = prefs.getBoolean(KEY_PROBE_TRUSTED, false)
        set(value) = prefs.edit().putBoolean(KEY_PROBE_TRUSTED, value).apply()

    var notificationPermissionAsked: Boolean
        get() = prefs.getBoolean(KEY_NOTIF_ASKED, false)
        set(value) = prefs.edit().putBoolean(KEY_NOTIF_ASKED, value).apply()

    /** Re-writes out-of-range values (used after reboot / update). */
    fun normalize() {
        intervalMs = intervalMs
        sensitivity = sensitivity
    }

    fun register(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.registerOnSharedPreferenceChangeListener(listener)

    fun unregister(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.unregisterOnSharedPreferenceChangeListener(listener)

    companion object {
        const val MIN_INTERVAL_MS = 150
        const val MAX_INTERVAL_MS = 600
        const val DEFAULT_INTERVAL_MS = 300

        private const val PREFS_NAME = "mat_screen_lock"
        private const val KEY_ENABLED = "double_tap_enabled"
        private const val KEY_INTERVAL = "interval_ms"
        private const val KEY_SENSITIVITY = "sensitivity"
        private const val KEY_AUTOSTART = "autostart_confirmed"
        private const val KEY_INSETS_TRUSTED = "insets_signal_trusted"
        private const val KEY_PROBE_TRUSTED = "probe_signal_trusted"
        private const val KEY_NOTIF_ASKED = "notif_permission_asked"
    }
}
