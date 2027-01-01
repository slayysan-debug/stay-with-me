package com.dynamicisland.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dynamicisland.app.core.tr
import com.dynamicisland.app.data.BriefClockStyle
import com.dynamicisland.app.data.ContactShortcut
import com.dynamicisland.app.data.ExtrasRepo
import com.dynamicisland.app.service.WeatherCity
import com.dynamicisland.app.service.WeatherRepo
import com.dynamicisland.app.ui.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ExtrasScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val s by ExtrasRepo.state.collectAsState()
    val scope = rememberCoroutineScope()
    var pickApps by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var cities by remember { mutableStateOf<List<WeatherCity>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var clockStyle by remember { mutableStateOf(false) }
    val stepPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        ExtrasRepo.update { copy(steps = granted) }
    }
    val contact = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri != null && uri.scheme == "content" && uri.authority == "com.android.contacts") {
            val name = runCatching {
                context.contentResolver.query(uri, arrayOf("display_name"), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull() ?: tr("Contact")
            ExtrasRepo.update { copy(contacts = (contacts.filter { it.uri != uri.toString() } + ContactShortcut(name, uri.toString())).takeLast(6)) }
        }
    }
    Page(tr("Extra controls"), onBack) {
        GroupToggle(Pos.Single, Icons.Rounded.Dashboard, tr("Brief"),
            tr("Clock, steps and weather on three pages of the expanded idle island"),
            s.briefEnabled, color = Tile.Purple) { ExtrasRepo.update { copy(briefEnabled = it) } }
        if (s.briefEnabled) {
            GroupItem(Pos.Single, Icons.Rounded.Schedule, tr("Clock style"), s.briefClockStyle.title,
                color = Tile.Purple, onClick = { clockStyle = true })
            SettingsHint(tr("Brief uses your step counter and selected city's weather. Shortcuts and controls are configured below."))
        }
        GroupToggle(Pos.Single, Icons.Rounded.Tune, tr("Controls"),
            tr("Volume, brightness and call history in the expanded idle island"), s.controls, color = Tile.Indigo) {
            ExtrasRepo.update { copy(controls = it) }
        }
        if (!s.briefEnabled) GroupToggle(Pos.Single, Icons.Rounded.Schedule, tr("Analog clock"),
            tr("Clock face in the expanded idle island"), s.analogClock, color = Tile.Purple) { ExtrasRepo.update { copy(analogClock = it) } }
        GroupToggle(Pos.Single, Icons.Rounded.DirectionsWalk, tr("Step counter"),
            tr("Daily steps since enabling; requires a step sensor"), s.steps, color = Tile.Green) { enabled ->
            val sensor = context.getSystemService(android.hardware.SensorManager::class.java)?.getDefaultSensor(android.hardware.Sensor.TYPE_STEP_COUNTER)
            if (enabled && sensor == null) error = tr("This device has no step sensor")
            else if (enabled && android.os.Build.VERSION.SDK_INT >= 29) stepPermission.launch(android.Manifest.permission.ACTIVITY_RECOGNITION)
            else ExtrasRepo.update { copy(steps = enabled) }
        }
        SectionHeader(tr("Shortcuts"))
        Group {
            GroupItem(Pos.First, Icons.Rounded.Apps, tr("Choose apps"), tr("Up to six apps"),
                color = Tile.Purple, onClick = { pickApps = true })
            s.apps.forEach { pkg ->
                val visual = com.dynamicisland.app.island.rememberAppShortcut(pkg)
                SelectedShortcutRow(visual.label, visual.icon, null) { ExtrasRepo.update { copy(apps = this.apps - pkg) } }
            }
            GroupItem(Pos.Middle, Icons.Rounded.PersonAdd, tr("Add contact"), tr("Opens the contact card; up to six"), color = Tile.Green, onClick = { runCatching { contact.launch(null) }.onFailure { error = tr("Could not open contacts") } })
            s.contacts.forEach { c ->
                SelectedShortcutRow(c.name, null, c.name) { ExtrasRepo.update { copy(contacts = contacts - c) } }
            }
            GroupItem(Pos.Last, Icons.Rounded.Info, tr("Your shortcuts"),
                tr("Apps and contacts appear in the expanded idle island. Contacts are hidden on the lock screen."))
        }
        SectionHeader(tr("Weather"))
        val forecast by WeatherRepo.state.collectAsState()
        val forecastLoading by WeatherRepo.loading.collectAsState()
        val forecastError by WeatherRepo.error.collectAsState()
        LaunchedEffect(s.weatherEnabled, s.weatherCity, s.latitude, s.longitude) {
            if (s.weatherEnabled && s.weatherCity.isNotBlank()) WeatherRepo.refresh(force = false)
        }
        GroupToggle(Pos.Single, Icons.Rounded.Cloud, if (s.briefEnabled) tr("Weather in Brief") else tr("Weather in the island menu"),
            s.weatherCity.ifBlank { tr("Choose a city first") }, s.weatherEnabled, color = Tile.Teal) {
            ExtrasRepo.update { copy(weatherEnabled = it && weatherCity.isNotBlank()) }
        }
        if (s.weatherEnabled && s.weatherCity.isNotBlank()) {
            forecast?.takeIf { it.city == s.weatherCity && System.currentTimeMillis() - it.updatedAt in 0..3_600_000L }?.let { weather ->
                Text(String.format(java.util.Locale.ROOT, "%.0f°C", weather.temperature) + " · " + weather.summary(), color = Ui.Text)
            }
            if (forecastLoading) Text(tr("Loading weather…"), color = Ui.Sub)
            else forecastError?.let { Text(it, color = Ui.Sub) }
            TextButton(enabled = !forecastLoading, onClick = { scope.launch { WeatherRepo.refresh() } }) {
                Text(tr("Refresh weather"))
            }
        }
        OutlinedTextField(query, { query = it.take(100) }, label = { Text(tr("City")) }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
        TextButton(enabled = !busy && query.trim().length >= 2, onClick = {
            scope.launch {
                busy = true; error = null
                try {
                    cities = WeatherRepo.cities(query)
                    if (cities.isEmpty()) error = tr("City not found")
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { error = tr("City search failed. Check your connection.") }
                finally { busy = false }
            }
        }) { Text(if (busy) tr("Searching…") else tr("Find city")) }
        error?.let { Text(it, color = Ui.Sub) }
        cities.forEach { city ->
            TextButton(onClick = {
                ExtrasRepo.update { copy(weatherCity = city.name, latitude = city.latitude, longitude = city.longitude, weatherEnabled = true) }
                cities = emptyList()
            }) { Text(city.name) }
        }
        Text(tr("Forecast by Open-Meteo (CC BY 4.0). Your selected city and coordinates are sent to Open-Meteo. Refreshes every 15 minutes while the screen is on; no location permission is requested."), color = Ui.Sub, modifier = Modifier.padding(vertical = 12.dp))
    }
    if (clockStyle) ChoiceDialog(tr("Clock style"), BriefClockStyle.entries.toList(), s.briefClockStyle,
        { it.title }, { style -> ExtrasRepo.update { copy(briefClockStyle = style) } }) { clockStyle = false }
    if (pickApps) AppPicker(
        tr("Choose up to six apps"), s.apps.toSet(),
        onDismiss = { pickApps = false },
        onApply = { selected ->
            ExtrasRepo.update { copy(apps = selected.toList()) }
            pickApps = false
        },
        limit = 6,
    )
}
