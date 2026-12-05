package com.rahmatsobrian.screenlock

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

data class DashboardState(
    val accessibilityEnabled: Boolean = false,
    val serviceConnected: Boolean = false,
    val doubleTapEnabled: Boolean = true,
    val autoStartConfirmed: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    val intervalMs: Int = SettingsRepository.DEFAULT_INTERVAL_MS,
    val sensitivity: Int = 2,
)

data class DashboardActions(
    val onToggleDoubleTap: (Boolean) -> Unit,
    val onOpenAccessibility: () -> Unit,
    val onSensitivity: (Int) -> Unit,
    val onInterval: (Int) -> Unit,
    val onTestLock: () -> Unit,
    val onBattery: () -> Unit,
    val onAutoStartConfirmed: (Boolean) -> Unit,
    val onOpenAppInfo: () -> Unit,
)

private enum class Level(val color: Color, val label: String) {
    ON(Color(0xFF34A853), "Active"),
    OFF(Color(0xFFEA4335), "Inactive"),
    WARN(Color(0xFFFBBC04), "Action needed"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(state: DashboardState, actions: DashboardActions) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Mat Screen Lock", fontWeight = FontWeight.Bold) },
                scrollBehavior = scrollBehavior
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { StatusCard(state) }
            item { ControlsCard(state, actions) }
            item { ReliabilityCard(state, actions) }
            item {
                Text(
                    "Setup guides per ROM",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
            }
            items(OEM_GUIDES, key = { it.title }) { guide -> GuideCard(guide, actions) }
            item {
                Text(
                    "Double tap works by placing an invisible touch strip over the status bar " +
                        "(Accessibility overlay) and then calling the official Android \"Lock screen\" action. " +
                        "Pull-down on the status bar is forwarded to the notification shade / Quick Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(4.dp)
                )
            }
        }
    }
}

// ------------------------------------------------------------------ status

@Composable
private fun StatusCard(state: DashboardState) {
    val accessibility = if (state.accessibilityEnabled) Level.ON else Level.OFF

    val lockService = when {
        state.serviceConnected -> Level.ON
        state.accessibilityEnabled -> Level.WARN
        else -> Level.OFF
    }
    val lockDetail = when (lockService) {
        Level.ON -> "Connected, can lock the screen"
        Level.WARN -> "Enabled but not connected yet, reopen the app or toggle it off/on"
        Level.OFF -> "Needs the accessibility service"
    }

    val doubleTap = when {
        !state.doubleTapEnabled -> Level.OFF
        state.serviceConnected -> Level.ON
        else -> Level.WARN
    }
    val doubleTapDetail = when {
        !state.doubleTapEnabled -> "Turned off in this app"
        state.serviceConnected -> "Interval ${state.intervalMs} ms"
        else -> "Waiting for the accessibility service"
    }

    val autoStart = if (state.autoStartConfirmed) Level.ON else Level.WARN
    val battery = if (state.batteryUnrestricted) Level.ON else Level.WARN

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text("Status", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            StatusRow("Accessibility Service", accessibility, if (accessibility == Level.ON) "Enabled in system settings" else "Disabled in system settings")
            StatusRow("Screen Lock Service", lockService, lockDetail)
            StatusRow("Double Tap", doubleTap, doubleTapDetail)
            StatusRow("Auto Start", autoStart, if (state.autoStartConfirmed) "You confirmed it is enabled" else "Enable it on your ROM, then confirm below")
            StatusRow("Battery Optimization", battery, if (state.batteryUnrestricted) "Not restricted" else "May be restricted in background")
        }
    }
}

@Composable
private fun StatusRow(title: String, level: Level, detail: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(14.dp)
                .background(level.color, CircleShape)
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(level.label, style = MaterialTheme.typography.labelLarge, color = level.color)
    }
}

// ------------------------------------------------------------------ controls

@Composable
private fun ControlsCard(state: DashboardState, actions: DashboardActions) {
    var interval by remember(state.intervalMs) { mutableFloatStateOf(state.intervalMs.toFloat()) }
    var sensitivity by remember(state.sensitivity) { mutableFloatStateOf(state.sensitivity.toFloat()) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Controls", style = MaterialTheme.typography.titleLarge)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Enable Double Tap", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "Double tap the status bar to lock",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = state.doubleTapEnabled, onCheckedChange = actions.onToggleDoubleTap)
            }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))

            if (state.accessibilityEnabled) {
                FilledTonalButton(onClick = actions.onOpenAccessibility, modifier = Modifier.fillMaxWidth()) {
                    Text("Accessibility settings")
                }
            } else {
                Button(onClick = actions.onOpenAccessibility, modifier = Modifier.fillMaxWidth()) {
                    Text("Enable Accessibility")
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))

            val intervalRounded = (interval / 10f).roundToInt() * 10
            Text("Gesture Interval: $intervalRounded ms", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Slider(
                value = interval,
                onValueChange = { interval = it },
                onValueChangeFinished = { actions.onInterval(intervalRounded) },
                valueRange = SettingsRepository.MIN_INTERVAL_MS.toFloat()..SettingsRepository.MAX_INTERVAL_MS.toFloat(),
                steps = 44
            )

            val sensitivityLabel = when (sensitivity.roundToInt()) {
                1 -> "Low (taps must land close together)"
                3 -> "High (forgiving)"
                else -> "Medium"
            }
            Text("Double Tap Sensitivity: $sensitivityLabel", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Slider(
                value = sensitivity,
                onValueChange = { sensitivity = it },
                onValueChangeFinished = { actions.onSensitivity(sensitivity.roundToInt()) },
                valueRange = 1f..3f,
                steps = 1
            )

            Button(onClick = actions.onTestLock, modifier = Modifier.fillMaxWidth()) {
                Text("Test Lock Screen")
            }
        }
    }
}

// ------------------------------------------------------------------ reliability

@Composable
private fun ReliabilityCard(state: DashboardState, actions: DashboardActions) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Keep it running", style = MaterialTheme.typography.titleLarge)
            Text(
                "Some ROMs kill background apps. Exclude Mat Screen Lock from battery optimization and enable Auto Start.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FilledTonalButton(onClick = actions.onBattery, modifier = Modifier.fillMaxWidth()) {
                Text("Battery optimization settings")
            }
            FilledTonalButton(onClick = actions.onOpenAppInfo, modifier = Modifier.fillMaxWidth()) {
                Text("App info (restricted settings, permissions)")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("I enabled Auto Start", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "Android cannot report this, so you confirm it manually.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = state.autoStartConfirmed, onCheckedChange = actions.onAutoStartConfirmed)
            }
        }
    }
}

// ------------------------------------------------------------------ guides

@Composable
private fun GuideCard(guide: OemGuide, actions: DashboardActions) {
    var expanded by rememberSaveable(guide.title) { mutableStateOf(false) }
    Card(
        onClick = { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(guide.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            AnimatedVisibility(visible = expanded) {
                Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    guide.steps.forEachIndexed { index, step ->
                        Text("${index + 1}. $step", style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        "Menu names can differ slightly between ROM versions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
