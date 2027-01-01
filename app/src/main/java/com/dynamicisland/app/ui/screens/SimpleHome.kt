package com.dynamicisland.app.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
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
        Card(
            Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Black, contentColor = Color.White),
        ) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(s.widthDp.coerceIn(60f, 220f).dp, s.heightDp.coerceIn(20f, 60f).dp)
                    .background(Color(0xFF17171B), CircleShape))
                Spacer(Modifier.height(16.dp))
                Text(if (s.enabled) "Island is on" else "Island is off", style = MaterialTheme.typography.titleLarge)
            }
        }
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
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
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
    TextButton(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(label, Modifier.weight(1f))
        Text("›", style = MaterialTheme.typography.titleLarge) }
}

@Composable
private fun Size(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Int) -> Unit) {
    Text("$label: ${value.roundToInt()}")
    Slider(value.coerceIn(range), { onChange(it.roundToInt()) }, valueRange = range)
}
