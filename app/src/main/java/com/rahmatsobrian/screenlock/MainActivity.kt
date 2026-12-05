package com.rahmatsobrian.screenlock

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {

    private lateinit var settings: SettingsRepository
    private var state by mutableStateOf(DashboardState())

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        settings = SettingsRepository(this)
        refresh()

        if (Build.VERSION.SDK_INT >= 33 &&
            !SystemStatus.hasNotificationPermission(this) &&
            !settings.notificationPermissionAsked
        ) {
            settings.notificationPermissionAsked = true
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val actions = DashboardActions(
            onToggleDoubleTap = { settings.doubleTapEnabled = it; refresh() },
            onOpenAccessibility = { SystemStatus.openAccessibilitySettings(this) },
            onSensitivity = { settings.sensitivity = it; refresh() },
            onInterval = { settings.intervalMs = it; refresh() },
            onTestLock = ::testLock,
            onBattery = { SystemStatus.openBatterySettings(this) },
            onAutoStartConfirmed = { settings.autoStartConfirmed = it; refresh() },
            onOpenAppInfo = { SystemStatus.openAppInfo(this) },
        )

        setContent {
            MatTheme {
                DashboardScreen(state = state, actions = actions)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
        if (state.accessibilityEnabled) Notifier.cancel(this)
    }

    private fun testLock() {
        val service = LockAccessibilityService.instance
        if (service == null) {
            Toast.makeText(this, "Turn on the accessibility service first", Toast.LENGTH_LONG).show()
            return
        }
        service.lockScreen()
    }

    private fun refresh() {
        state = DashboardState(
            accessibilityEnabled = SystemStatus.isAccessibilityEnabled(this),
            serviceConnected = SystemStatus.isServiceConnected(),
            doubleTapEnabled = settings.doubleTapEnabled,
            autoStartConfirmed = settings.autoStartConfirmed,
            batteryUnrestricted = SystemStatus.isIgnoringBatteryOptimizations(this),
            intervalMs = settings.intervalMs,
            sensitivity = settings.sensitivity,
        )
    }
}
