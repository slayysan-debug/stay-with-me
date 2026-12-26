package com.dynamicisland.app.ui.screens

import com.dynamicisland.app.data.*
import com.dynamicisland.app.island.PreviewScene

import androidx.compose.foundation.background
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.dynamicisland.app.core.Lang
import com.dynamicisland.app.core.tr
import com.dynamicisland.app.core.trf
import com.dynamicisland.app.data.AccentMode
import androidx.compose.material.icons.rounded.AlignHorizontalLeft
import androidx.compose.material.icons.rounded.AlignHorizontalRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.NotificationImportant
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.ViewAgenda
import com.dynamicisland.app.data.BubbleSide
import com.dynamicisland.app.data.LandscapeMode
import com.dynamicisland.app.data.LockScreenMode
import com.dynamicisland.app.data.MessageIconMode
import com.dynamicisland.app.data.MessageStyle
import com.dynamicisland.app.data.AppLanguage
import com.dynamicisland.app.data.NewFeature
import com.dynamicisland.app.data.SettingsRepo
import com.dynamicisland.app.ui.ChoiceDialog
import com.dynamicisland.app.ui.Group
import com.dynamicisland.app.ui.GroupItem
import com.dynamicisland.app.ui.GroupSlider
import com.dynamicisland.app.ui.GroupToggle
import com.dynamicisland.app.ui.Page
import com.dynamicisland.app.ui.Pos
import com.dynamicisland.app.ui.SettingsDisclosure
import com.dynamicisland.app.ui.Screen
import com.dynamicisland.app.ui.SectionHeader
import com.dynamicisland.app.ui.Tile
import com.dynamicisland.app.ui.Ui
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.ui.graphics.vector.ImageVector
import com.dynamicisland.app.data.QuickAction

@Composable
fun FeaturesScreen(open: (Screen) -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    var confirmReset by remember { mutableStateOf(false) }
    var languageDialog by remember { mutableStateOf(false) }

    Page(tr("Features"), action = { SettingsSearchAction(open) }) {
        SectionHeader(tr("What the island shows"))
        Group {
            GroupItem(Pos.First, Icons.Rounded.Dashboard, tr("Dynamic cards"),
                tr("Music, calls, timers, flashlight, navigation"),
                color = Tile.Purple, newFeatures = NewFeature.cards, onClick = { open(Screen.CARDS) }) { Arrow() }
            GroupItem(Pos.Middle, Icons.Rounded.ChatBubble, tr("Notifications"),
                tr("App messages with replies right in the island"),
                color = Tile.Blue, onClick = { open(Screen.NOTIFICATIONS) }) { Arrow() }
            GroupItem(Pos.Middle, Icons.Rounded.NotificationsActive, tr("Events"),
                tr("Charging, Wi-Fi, headphones, payments, alarm"),
                color = Tile.Orange, newFeatures = NewFeature.events, onClick = { open(Screen.EVENTS) }) { Arrow() }
            GroupItem(Pos.Last, Icons.Rounded.LibraryMusic, tr("Lyrics"),
                tr("Synced lyrics in the expanded player"),
                color = Tile.Pink, onClick = { open(Screen.LYRICS) }) { Arrow() }
        }

        SectionHeader(tr("Controls"))
        Group {
            GroupItem(Pos.First, Icons.Rounded.Gesture, tr("Gestures"), tr("Taps and swipes on the capsule"),
                color = Tile.Teal, onClick = { open(Screen.GESTURES) }) { Arrow() }
            GroupItem(Pos.Middle, Icons.Rounded.Tune, tr("Behavior"),
                tr("When to show and collapse the island, haptics"),
                color = Tile.Indigo, onClick = { open(Screen.BEHAVIOR) }) { Arrow() }
            GroupItem(Pos.Middle, Icons.Rounded.NotificationsOff, tr("System banners"),
                tr("So only the island shows calls, timers and battery"),
                color = Tile.Red, onClick = { open(Screen.BANNERS) }) { Arrow() }
            GroupItem(Pos.Last, Icons.Rounded.Dashboard, tr("Extra controls"),
                tr("Shortcuts, volume, brightness and weather"),
                color = Tile.Teal, onClick = { open(Screen.EXTRAS) }) { Arrow() }
        }

        SectionHeader(tr("General"))
        Group {
            GroupItem(Pos.First, Icons.Rounded.Language, languageTitle(), s.language.title,
                color = Tile.Blue, newFeatures = setOf(NewFeature.TURKISH), onClick = { languageDialog = true }) { Arrow() }
            GroupItem(Pos.Last, Icons.Rounded.Restore, tr("Reset all settings"),
                tr("Back to how it was after installing"),
                onClick = { confirmReset = true }, color = Tile.Gray)
        }
    }

    if (languageDialog) {
        ChoiceDialog(languageTitle(), AppLanguage.entries, s.language, { it.title },
            { v -> SettingsRepo.update { copy(language = v) } },
            optionFeature = { language -> NewFeature.TURKISH.takeIf { language == AppLanguage.TR } },
        ) { languageDialog = false }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = Ui.Card,
            title = { Text(tr("Reset settings?")) },
            text = {
                Text(tr("Size, colors, animations, cards and events go back to their defaults."))
            },
            confirmButton = {
                TextButton(onClick = {
                    SettingsRepo.reset()
                    confirmReset = false
                }) { Text(tr("Reset"), color = Ui.Primary) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(tr("Cancel"), color = Ui.Sub) } },
        )
    }
}

@Composable
fun BehaviorScreen(onBack: () -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    var collapseDialog by remember { mutableStateOf(false) }
    var landscapeDialog by remember { mutableStateOf(false) }
    var lockDialog by remember { mutableStateOf(false) }
    var emptyDialog by remember { mutableStateOf(false) }
    var idleHideDialog by remember { mutableStateOf(false) }
    var sourceDialog by remember { mutableStateOf(false) }
    var sideDialog by remember { mutableStateOf(false) }

    if (sourceDialog) ChoiceDialog(tr("When its app is open"), SourceVisibility.entries, s.sourceVisibility, ::sourceLabel,
        { mode -> SettingsRepo.update { withSourceVisibility(mode) } }) { sourceDialog = false }
    var previewScene by remember { mutableStateOf(PreviewScene.IDLE) }
    var playerBatteryPreview by remember { mutableStateOf(false) }
    if (emptyDialog) ChoiceDialog(tr("When no activities are active"), EmptyCapsule.entries, s.emptyCapsule, ::emptyLabel,
        { mode -> SettingsRepo.update { withEmptyCapsule(mode) } }) { emptyDialog = false }
    Page(tr("Behavior"), onBack, preview = {
        SettingsPreview(card = playerBatteryPreview && previewScene == PreviewScene.MUSIC, scene = previewScene, onScene = { previewScene = it }, twoActivities = true, respectVisibility = true)
    }) {
        SectionHeader(tr("When to show"))
        Group {
            GroupItem(Pos.First, Icons.Rounded.Schedule, tr("When no activities are active"),
                emptyLabel(s.emptyCapsule), color = Tile.Blue, onClick = { previewScene = PreviewScene.IDLE; emptyDialog = true })
            SettingsDisclosure(!s.hideIdle, s.reduceEffects) {
                GroupItem(Pos.Middle, Icons.Rounded.Timelapse, tr("Auto-hide the idle island"),
                    idleHideLabel(s.idleHideSec), color = Tile.Indigo, onClick = { idleHideDialog = true })
            }
            GroupItem(Pos.Middle, Icons.Rounded.ScreenRotation, tr("In landscape"),
                "${s.landscape.title} — ${s.landscape.hint}", color = Tile.Gray, onClick = { landscapeDialog = true })
            GroupItem(Pos.Middle, Icons.Rounded.ScreenLockPortrait, tr("On the lock screen"),
                s.lockScreen.title, color = Tile.Indigo, onClick = { lockDialog = true })
            GroupItem(Pos.Last, Icons.Rounded.Apps, tr("When its app is open"),
                sourceLabel(s.sourceVisibility), color = Tile.Blue, onClick = { sourceDialog = true })
        }

        SectionHeader(tr("Additional features"))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.AlarmAdd, tr("Create alarms"),
                tr("A shortcut in the expanded idle island; confirm in Clock"),
                s.showAlarmCreator, color = Tile.Orange) { value -> SettingsRepo.update { copy(showAlarmCreator = value) } }
            GroupToggle(Pos.Middle, Icons.Rounded.TouchApp, tr("Keep open on outside touch"),
                tr("Keep the card expanded; gestures and timed collapse still apply"),
                s.keepExpandedOnOutsideTouch, color = Tile.Indigo) { value -> SettingsRepo.update { copy(keepExpandedOnOutsideTouch = value) } }
            GroupToggle(Pos.Last, Icons.Rounded.BatteryChargingFull, tr("Estimate charging time"),
                tr("When Android provides no estimate, approximate after two measured increases"),
                s.adaptiveChargeEta, color = Tile.Green) { value -> SettingsRepo.update { copy(adaptiveChargeEta = value) } }
        }

        SectionHeader(tr("Cards and screen"))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.LibraryMusic, tr("Prefer music"),
                tr("Playing music takes priority over background timers and events; calls and alarms still come first"),
                s.preferMusic, color = Tile.Pink) { v -> previewScene = PreviewScene.MUSIC; SettingsRepo.update { copy(preferMusic = v) } }
            GroupToggle(Pos.Middle, Icons.Rounded.BatteryFull, tr("Battery in the player"),
                tr("Battery percentage beside the expanded player's equalizer"),
                s.showPlayerBattery, color = Tile.Green) { value ->
                previewScene = PreviewScene.MUSIC
                playerBatteryPreview = true
                SettingsRepo.update { copy(showPlayerBattery = value) }
            }
            GroupToggle(Pos.Middle, Icons.Rounded.VisibilityOff, tr("Hide on AOD"),
                tr("Hide the island while the display is in ambient mode"),
                s.hideOnAod, color = Tile.Gray) { v -> SettingsRepo.update { copy(hideOnAod = v) } }
            GroupToggle(Pos.Middle, Icons.Rounded.NotificationsOff, tr("Collapse under the notification shade"),
                tr("Keep the capsule empty while the notification shade or quick settings are open"),
                s.collapseOnShade, color = Tile.Indigo) { v -> SettingsRepo.update { copy(collapseOnShade = v) } }
            GroupToggle(Pos.Last, Icons.Rounded.VideocamOff, tr("Hide while recording the screen"),
                tr("Hide the entire island while Android reports an active screen recording"),
                s.hideWhileRecording, color = Tile.Red) { value -> SettingsRepo.update { copy(hideWhileRecording = value) } }

        }

        SectionHeader(tr("Schedule"))
        Group {
            GroupToggle(if (s.scheduleOn) Pos.First else Pos.Single, Icons.Rounded.Schedule, tr("On a schedule"),
                trf(
                    "The island shows only from {0} to {1}", hourLabel(s.scheduleFrom), hourLabel(s.scheduleTo),
                ),
                s.scheduleOn, color = Tile.Indigo) { v -> SettingsRepo.update { copy(scheduleOn = v) } }
            SettingsDisclosure(s.scheduleOn, s.reduceEffects) {
                GroupSlider(Pos.Middle, Icons.Rounded.WbSunny, tr("From"), s.scheduleFrom.toFloat(), 0f..23f,
                    hourLabel(s.scheduleFrom), steps = 22, color = Tile.Orange) { v -> SettingsRepo.update { copy(scheduleFrom = v.toInt()) } }
                GroupSlider(Pos.Last, Icons.Rounded.Bedtime, tr("To"), s.scheduleTo.toFloat(), 0f..23f,
                    hourLabel(s.scheduleTo), steps = 22, color = Tile.Purple) { v -> SettingsRepo.update { copy(scheduleTo = v.toInt()) } }
            }
        }

        SectionHeader(tr("Expanded island"))
        Group {
            GroupItem(Pos.First, Icons.Rounded.UnfoldLess, tr("Collapse the expanded island"), collapseLabel(s.autoCollapseSec),
                color = Tile.Indigo, onClick = { collapseDialog = true })
            GroupToggle(if (s.bubble) Pos.Middle else Pos.Last, Icons.Rounded.Circle, tr("Second activity alongside"),
                tr("With two activities, the second one is a small circle next to the capsule, like on iPhone"),
                s.bubble, color = Tile.Purple) { v ->
                previewScene = PreviewScene.MUSIC
                SettingsRepo.update { copy(bubble = v) }
            }
            SettingsDisclosure(s.bubble, s.reduceEffects) {
                GroupItem(Pos.Last, if (s.bubbleSide == BubbleSide.LEFT) Icons.Rounded.AlignHorizontalLeft else Icons.Rounded.AlignHorizontalRight,
                    tr("Circle side"), s.bubbleSide.title, color = Tile.Purple, onClick = { previewScene = PreviewScene.MUSIC; sideDialog = true })
            }
        }

        SectionHeader(tr("Tapping the empty island"))
        Group {
            GroupToggle(if (s.idleExpand) Pos.First else Pos.Single, Icons.Rounded.UnfoldMore, tr("Expand"),
                tr("Clock, battery and the buttons below. Off — tapping does nothing"),
                s.idleExpand, color = Tile.Blue) { v -> SettingsRepo.update { copy(idleExpand = v) } }
            SettingsDisclosure(s.idleExpand, s.reduceEffects) {
                QuickAction.entries.forEachIndexed { i, a ->
                    GroupToggle(if (i == QuickAction.entries.lastIndex) Pos.Last else Pos.Middle, a.settingsIcon, a.title,
                        a.hint, a in s.quickActions, color = Tile.Orange) { v ->
                        SettingsRepo.update { copy(quickActions = QuickAction.entries.filter { if (it == a) v else it in quickActions }) }
                    }
                }
            }
        }

        SectionHeader(tr("Feedback"))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.Vibration, tr("Haptics"),
                tr("When opening, closing and tapping the capsule"),
                s.haptics, color = Tile.Pink) { v -> SettingsRepo.update { copy(haptics = v) } }
            GroupToggle(Pos.Last, Icons.Rounded.LightMode, tr("Turn on the screen"),
                tr("When a timer, alarm or incoming call rings, the screen turns on and stays on while it rings"),
                s.wakeForAlerts, color = Tile.Yellow) { v -> SettingsRepo.update { copy(wakeForAlerts = v) } }
        }
    }

    if (collapseDialog) {
        ChoiceDialog(tr("Collapse the expanded island"), listOf(0, 5, 10, 20, 30), s.autoCollapseSec, ::collapseLabel,
            { v -> SettingsRepo.update { copy(autoCollapseSec = v) } }) { collapseDialog = false }
    }
    if (idleHideDialog) {
        ChoiceDialog(tr("Auto-hide the idle island"), listOf(0, 5, 10, 20, 30, 60), s.idleHideSec, ::idleHideLabel,
            { v -> SettingsRepo.update { copy(idleHideSec = v) } }) { idleHideDialog = false }
    }
    if (landscapeDialog) {
        ChoiceDialog(tr("In landscape"), LandscapeMode.entries, s.landscape, { "${it.title} — ${it.hint}" },
            { v -> SettingsRepo.update { copy(landscape = v) } }) { landscapeDialog = false }
    }
    if (lockDialog) {
        ChoiceDialog(tr("On the lock screen"), LockScreenMode.entries, s.lockScreen, { it.title },
            { v -> SettingsRepo.update { copy(lockScreen = v) } }) { lockDialog = false }
    }
    if (sideDialog) {
        ChoiceDialog(tr("Circle side"), BubbleSide.entries, s.bubbleSide, { it.title },
            { v -> SettingsRepo.update { copy(bubbleSide = v) } }) { sideDialog = false }
    }
}

private fun idleHideLabel(seconds: Int): String = if (seconds <= 0) tr("No timed hiding")
else trf("After {0} s; tap at the camera to restore", seconds)

/** Keep the language setting discoverable regardless of the currently selected translation. */
private fun languageTitle(): String = when (Lang.code) {
    "en" -> "Language"
    "id" -> "Bahasa · Language"
    "pt" -> "Idioma · Language"
    "kk" -> "Language"
    "uk" -> "Language"
    else -> "Language"
}

private fun hourLabel(h: Int) = "%d:00".format(h)

private fun collapseLabel(sec: Int) = if (sec <= 0) tr("Only by tapping outside or swiping up")
    else trf("After {0} seconds without a touch", sec)

private val accentColors = listOf(
    0xFF0A84FF, 0xFFC6C3F7, 0xFF64D2FF, 0xFF34C759, 0xFFFFD60A, 0xFFFF9F0A,
    0xFFFF453A, 0xFFFF2D92, 0xFFBF5AF2, 0xFFFFFFFF,
)

@Composable
fun NotificationsScreen(onBack: () -> Unit, open: (Screen) -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    var accentDialog by remember { mutableStateOf(false) }
    var styleDialog by remember { mutableStateOf(false) }
    var timeDialog by remember { mutableStateOf(false) }
    var historyDialog by remember { mutableStateOf(false) }
    var iconDialog by remember { mutableStateOf(false) }
    var iconPositionDialog by remember { mutableStateOf(false) }

    Page(tr("Notifications"), onBack, preview = {
        SettingsPreview(card = s.messageStyle == MessageStyle.CARD, scene = PreviewScene.MESSAGE, notificationStyle = true)
    }) {
        Group {
            GroupToggle(Pos.First, Icons.Rounded.ChatBubble, tr("App notifications"),
                tr("Messages from Telegram, WhatsApp, email and other apps as a card in the island, like on iPhone"),
                s.cardMessages, color = Tile.Blue) { v -> SettingsRepo.update { copy(cardMessages = v) } }
            GroupToggle(Pos.Middle, Icons.AutoMirrored.Rounded.Reply, tr("Notification buttons"),
                tr("Reply with typing right in the island, and Mark as read"),
                s.msgActions, color = Tile.Indigo) { v -> SettingsRepo.update { copy(msgActions = v) } }
            GroupToggle(Pos.Middle, Icons.Rounded.Smartphone, tr("From the open app"),
                tr("Also show notifications from the app that's on screen"),
                s.msgInApp, color = Tile.Teal) { v ->
                SettingsRepo.update { copy(msgInApp = v) }
            }
            GroupSlider(
                Pos.Last, Icons.Rounded.FormatLineSpacing, tr("Text lines"),
                value = s.msgLines.toFloat(), range = 1f..6f, steps = 4, label = "${s.msgLines}", color = Tile.Green,
            ) { v -> SettingsRepo.update { copy(msgLines = Math.round(v)) } }
        }

        SectionHeader(tr("How to show"))
        Group {
            GroupItem(Pos.First, Icons.Rounded.ViewAgenda, tr("Notification style"),
                "${s.messageStyle.title} — ${s.messageStyle.hint}", color = Tile.Blue, onClick = { styleDialog = true })
            GroupItem(Pos.Middle, Icons.Rounded.Timelapse, tr("How long to show"),
                messageTimeLabel(s.messageSeconds), color = Tile.Orange, onClick = { timeDialog = true })
            GroupItem(Pos.Middle, Icons.Rounded.History, tr("Notification history"),
                historyLabel(s.historyMinutes), color = Tile.Indigo, onClick = { historyDialog = true })
            GroupToggle(Pos.Last, Icons.Rounded.Repeat, tr("Skip repeats"),
                tr("The same message again — from a second account, forwarded, or from two apps — isn't shown"),
                s.msgDedupe, color = Tile.Teal) { v -> SettingsRepo.update { copy(msgDedupe = v) } }
        }

        SectionHeader(tr("Notification icon"))
        Group {
            GroupItem(Pos.First, Icons.Rounded.ChatBubble, tr("Icon style"), s.messageIconMode.title,
                color = Tile.Blue, onClick = { iconDialog = true })
            GroupItem(Pos.Last, Icons.Rounded.AlignHorizontalRight, tr("Icon position"),
                
                color = Tile.Purple, onClick = { iconPositionDialog = true })
        }

        SectionHeader(tr("Which apps"))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.NotificationImportant, tr("Silent notifications"),
                tr("Also show ones Android doesn't pop up — this happens with Snapchat, Instagram and many apps"),
                s.msgQuiet, color = Tile.Purple) { v -> SettingsRepo.update { copy(msgQuiet = v) } }
            GroupItem(Pos.Middle, Icons.Rounded.Apps, tr("Apps"),
                tr("Always or never — for each app"),
                color = Tile.Blue, onClick = { open(Screen.NOTIF_APPS) }) { Arrow() }
            GroupItem(Pos.Last, Icons.Rounded.ManageSearch, tr("Why it didn't show"),
                tr("What the island decided about recent notifications"),
                color = Tile.Gray, onClick = { open(Screen.NOTIF_DIAG) }) { Arrow() }
        }

        SectionHeader(tr("Button color"))
        GroupItem(Pos.Single, Icons.Rounded.Palette, tr("Button color"), "${s.accentMode.title} — ${s.accentMode.hint}",
            onClick = { accentDialog = true }, color = Tile.Orange)
        if (s.accentMode == AccentMode.CUSTOM) {
            Swatches(accentColors, s.accentColor) { c -> SettingsRepo.update { copy(accentColor = c) } }
        }
    }

    if (iconDialog) {
        ChoiceDialog(tr("Icon style"), MessageIconMode.entries, s.messageIconMode, { it.title },
            { v -> SettingsRepo.update { copy(messageIconMode = v) } }) { iconDialog = false }
    }
    if (iconPositionDialog) {
        ChoiceDialog(tr("Icon position"), MessageIconPosition.entries, s.notificationIconPosition, { it.title },
            { v -> SettingsRepo.update { withMessageIconPosition(v) } }) { iconPositionDialog = false }
    }
    if (accentDialog) {
        ChoiceDialog(tr("Button color"), AccentMode.entries, s.accentMode, { "${it.title} — ${it.hint}" },
            { v -> SettingsRepo.update { copy(accentMode = v) } }) { accentDialog = false }
    }
    if (styleDialog) {
        ChoiceDialog(tr("Notification style"), MessageStyle.entries, s.messageStyle, { "${it.title} — ${it.hint}" },
            { v -> SettingsRepo.update { copy(messageStyle = v) } }) { styleDialog = false }
    }
    if (timeDialog) {
        ChoiceDialog(tr("How long to show"), listOf(0, 5, 8, 10, 15, 30, -1), s.messageSeconds, ::messageTimeLabel,
            { v -> SettingsRepo.update { copy(messageSeconds = v) } }) { timeDialog = false }
    }
    if (historyDialog) {
        ChoiceDialog(tr("Notification history"), listOf(0, 5, 15, 60, -1), s.historyMinutes, ::historyLabel,
            { v -> SettingsRepo.update { copy(historyMinutes = v) } }) { historyDialog = false }
    }
}

private fun messageTimeLabel(sec: Int) = when {
    sec == 0 -> tr("Like events, with extra time to read")
    sec < 0 -> tr("Until you swipe it away")
    else -> trf("{0} seconds", sec)
}

private fun historyLabel(min: Int) = when {
    min == 0 -> tr("Off — a notification leaves with its banner")
    min < 0 -> tr("They wait in the island until you read them")
    min >= 60 -> trf("They wait in the island for {0} h", min / 60)
    else -> trf("They wait in the island for {0} minutes", min)
}

private val QuickAction.settingsIcon: ImageVector
    get() = when (this) {
        QuickAction.TIMER -> Icons.Rounded.HourglassBottom
        QuickAction.STOPWATCH -> Icons.Rounded.Timer
        QuickAction.FLASHLIGHT -> Icons.Rounded.FlashlightOn
        QuickAction.SCREENSHOT -> Icons.Rounded.Screenshot
        QuickAction.CAMERA -> Icons.Rounded.PhotoCamera
        QuickAction.LOCK -> Icons.Rounded.Lock
        QuickAction.RINGER -> Icons.AutoMirrored.Rounded.VolumeUp
        QuickAction.DND -> Icons.Rounded.DoNotDisturbOn
    }

private val QuickAction.hint: String?
    get() = when (this) {
        QuickAction.SCREENSHOT -> tr("The island hides for a moment, so it's not in the shot (Android 9+)")
        QuickAction.LOCK -> tr("Turns the screen off like the power button (Android 9+)")
        QuickAction.RINGER -> tr("Ring → vibrate → silent. For Silent, Android asks for Do Not Disturb access")
        QuickAction.DND -> tr("Turns Do Not Disturb on and off. The first time, Android asks for access")
        else -> null
    }

private fun sourceLabel(mode: SourceVisibility): String = when (mode) {
    SourceVisibility.SHOW -> tr("Show cards")
    SourceVisibility.HIDE_MUSIC -> tr("Hide only the player")
    SourceVisibility.HIDE_ALL -> tr("Hide the open app's card")
}

private fun emptyLabel(mode: EmptyCapsule): String = when (mode) {
    EmptyCapsule.HIDDEN -> tr("Hide")
    EmptyCapsule.PLAIN -> tr("Empty capsule")
    EmptyCapsule.CLOCK -> tr("Clock and battery")
}
