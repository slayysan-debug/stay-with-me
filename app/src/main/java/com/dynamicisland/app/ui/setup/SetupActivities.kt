package com.dynamicisland.app.ui.setup

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.KeyboardVoice
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.runtime.Composable
import com.dynamicisland.app.core.tr
import com.dynamicisland.app.data.IslandSettings
import com.dynamicisland.app.data.SettingsRepo
import com.dynamicisland.app.ui.Group
import com.dynamicisland.app.ui.GroupToggle
import com.dynamicisland.app.ui.Pos
import com.dynamicisland.app.ui.SectionHeader
import com.dynamicisland.app.ui.Tile

@Composable
internal fun SetupActivities(s: IslandSettings) {
    Group {
        GroupToggle(Pos.First, Icons.Rounded.MusicNote, tr("Music player"), null, s.cardMedia, color = Tile.Purple) {
            SettingsRepo.update { copy(cardMedia = it) }
        }
        GroupToggle(Pos.Middle, Icons.Rounded.Notifications, tr("Messages"), null, s.cardMessages, color = Tile.Blue) {
            SettingsRepo.update { copy(cardMessages = it) }
        }
        GroupToggle(Pos.Middle, Icons.Rounded.Bolt, tr("Charging"), null, s.cardCharging, color = Tile.Green) {
            SettingsRepo.update { copy(cardCharging = it) }
        }
        GroupToggle(Pos.Middle, Icons.Rounded.KeyboardVoice, tr("Recording"),
            tr("Screen and voice recording"), s.cardRecording, color = Tile.Red) {
            SettingsRepo.update { copy(cardRecording = it) }
        }
        GroupToggle(Pos.Middle, Icons.Rounded.DirectionsCar, tr("Taxi, navigation and delivery"),
            null, s.cardLive, color = Tile.Yellow) {
            SettingsRepo.update { copy(cardLive = it) }
        }
        GroupToggle(Pos.Last, Icons.Rounded.Swipe, tr("Swipe between activities"),
            tr("Swipe left or right to switch events"), s.swipeActivities, color = Tile.Teal) {
            SettingsRepo.update { copy(swipeActivities = it) }
        }
    }
    SectionHeader(tr("More options"))
    Group {
        GroupToggle(Pos.First, Icons.Rounded.Speed, tr("Network speed"),
            tr("In the expanded download card"), s.showNetworkRate, color = Tile.Indigo) {
            SettingsRepo.update { copy(showNetworkRate = it) }
        }
        GroupToggle(Pos.Last, Icons.Rounded.WifiTethering, tr("Hotspot"),
            null, s.evHotspot, color = Tile.Teal) {
            SettingsRepo.update { copy(evHotspot = it) }
        }
    }
}
