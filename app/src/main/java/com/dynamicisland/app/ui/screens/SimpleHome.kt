package com.dynamicisland.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dynamicisland.app.data.IslandSettings
import com.dynamicisland.app.data.SettingsRepo
import com.dynamicisland.app.ui.Perms
import com.dynamicisland.app.ui.Screen
import com.dynamicisland.app.ui.LocalBottomBarHeight
import kotlin.math.roundToInt

/** The whole everyday UI. To add a setting, add one Toggle or Size line. */
@Composable
fun SimpleHome(open: (Screen) -> Unit) {
    val context = LocalContext.current
    val s by SettingsRepo.state.collectAsState()
    fun set(block: IslandSettings.() -> IslandSettings) = SettingsRepo.update(block)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).systemBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Island", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        Section("Setup") {
            Toggle("Island on", s.enabled) { set { copy(enabled = it) } }
            Link("Accessibility permission") { Perms.openAccessibility(context) }
            Link("Notification access") { Perms.openNotifications(context) }
            Link("Calls and Bluetooth permissions") { Perms.openAppDetails(context) }
        }
        Section("Size") {
            Size("Width", s.widthDp, 60f..220f) { set { copy(width = it, fineWidth = null) } }
            Size("Height", s.heightDp, 20f..60f) { set { copy(height = it, fineHeight = null) } }
            Link("Position and fine tuning") { open(Screen.SIZE) }
        }
        Section("Look") {
            Toggle("Frosted glass", s.frostedGlass) { set { copy(frostedGlass = it, liquidGlass = false) } }
            Toggle("Light under finger", s.playerTouchGlow) { set { copy(playerTouchGlow = it) } }
            Toggle("Album art colors", s.playerGradient) { set { copy(playerGradient = it) } }
            Link("Colors") { open(Screen.COLORS) }
        }
        Section("Gestures") {
            Toggle("Swipe down to expand", s.swipeExpand) { set { copy(swipeExpand = it) } }
            Toggle("Swipe between islands", s.swipeActivities) { set { copy(swipeActivities = it) } }
            Toggle("Vibration", s.haptics) { set { copy(haptics = it) } }
        }
        Section("More") {
            Link("What shows on the island") { open(Screen.EVENTS) }
            Link("Lyrics") { open(Screen.LYRICS) }
            Link("Keep running in background") { open(Screen.KEEPALIVE) }
        }
        Spacer(Modifier.height(LocalBottomBarHeight.current))
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(value, onChange)
    }
}

@Composable
private fun Link(label: String, onClick: () -> Unit) {
    TextButton(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(label, Modifier.weight(1f)) }
}

@Composable
private fun Size(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Int) -> Unit) {
    Text("$label: ${value.roundToInt()}")
    Slider(value.coerceIn(range), { onChange(it.roundToInt()) }, valueRange = range)
}
