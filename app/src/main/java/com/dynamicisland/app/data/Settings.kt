package com.dynamicisland.app.data

import android.content.Context
import android.content.SharedPreferences
import com.dynamicisland.app.core.tr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject

@Serializable
enum class FxRate(val fps: Int, private val en: String) {
    ECO(30, "30 fps — saves power"),
    SMOOTH(60, "60 fps — smooth"),
    MAX(0, "Screen rate — up to 120"),
    ;

    val title: String get() = tr(en)
}

@Serializable
enum class CompactTrackInfo(private val en: String) {
    NONE("Artwork only"),
    TITLE("Title"),
    TITLE_ARTIST("Title and artist"),
    ;

    val title: String get() = tr(en)
}

@Serializable
enum class VinylStyle(private val en: String) {
    CLASSIC("Spinning artwork"),
    RECORD("Vinyl record"),
    ;

    val title: String get() = tr(en)
}

@Serializable
enum class PlayerStyle(private val en: String) {
    IOS("Like iPhone"),
    WAVES("Waves"),
    MONOCHROME("Monochrome"),
    MINIMAL("Minimal"),
    ;

    val title: String get() = tr(en)
}

@Serializable
enum class IslandMaterial(private val en: String) {
    PLAIN("Plain fill"),
    FROSTED("Frosted glass"),
    GLASS("Liquid Glass"),
    ;

    val title: String get() = tr(en)
}

@Serializable
enum class ExpandStyle(private val en: String) {
    FRUIT("Like a Fruit"),
    SPRING("Spring"),
    SOFT_MORPH("Soft morph"),
    CIRCLE_EXPAND("Circle expansion"),
    INSTANT("No animation"),
    ;

    val title: String get() = tr(en)
}

@Serializable
enum class Elasticity(private val en: String, val damping: Float) {
    NONE("No bounce", 1f),
    LOW("Light bounce", 0.8f),
    MEDIUM("Medium bounce", 0.62f),
    HIGH("Strong bounce", 0.48f),
    ;

    val title: String get() = tr(en)
}

@Serializable
enum class TapAction(private val en: String) {
    EXPAND("Expand the capsule"),
    OPEN_APP("Open the app"),
    PLAY_PAUSE("Play / pause"),
    NEXT_TRACK("Next track"),
    SCREENSHOT("Screenshot without the island"),
    NOTHING("Nothing"),
    DISMISS_NOTIFICATION("Dismiss notification"),
    SCROLL_TOP("Scroll to top"),
    ;

    val title: String get() = tr(en)
}

@Serializable
enum class QuickAction(private val en: String, private val shortEn: String) {
    TIMER("Timer", "Timer"),
    STOPWATCH("Stopwatch", "Stopwatch"),
    FLASHLIGHT("Flashlight", "Flashlight"),
    SCREENSHOT("Screenshot without the island", "Screenshot"),
    CAMERA("Camera", "Camera"),
    LOCK("Lock the screen", "Lock"),
    RINGER("Sound mode", "Sound"),
    DND("Do Not Disturb", "Do Not Disturb"),
    ;

    val title: String get() = tr(en)
    val short: String get() = tr(shortEn)
}

@Serializable
enum class AccentMode(private val en: String, private val hintEn: String) {
    DEFAULT("Lavender", "The app's color"),
    SYSTEM("System", "From your Android 12+ wallpaper (Material You)"),
    ADAPTIVE("From the avatar", "Matched to the avatar or app icon"),
    CUSTOM("Custom", "Any color from the palette"),
    ;

    val title: String get() = tr(en)
    val hint: String get() = tr(hintEn)
}

@Serializable
enum class BubbleSide(private val en: String) {
    RIGHT("On the right"),
    LEFT("On the left"),
    ;

    val title: String get() = tr(en)
}

@Serializable
enum class MessageStyle(private val en: String, private val hintEn: String) {
    CARD("Card", "The island opens from the top: avatar, text and buttons"),
    PILL("Pill", "A small capsule at the camera: the name and one line of text"),
    ICON("Compact count", "No text around the camera; counts the current notification and island history. Tap to read"),
    ;

    val title: String get() = tr(en)
    val hint: String get() = tr(hintEn)
}

@Serializable
enum class IslandFont(private val en: String) {
    INTER("Inter — like on iPhone"),
    SYSTEM("System font"),
    CUSTOM("Your own font file"),
    ;

    val title: String get() = tr(en)
}

@Serializable
enum class LockScreenMode(private val en: String) {
    SHOW("Show"),
    HIDE("Hide until unlocked"),
    ;

    val title: String get() = tr(en)
}

@Serializable
enum class LandscapeMode(private val en: String, private val hintEn: String) {
    HIDE("Never", "Never show in landscape"),
    CAMERA("Always at camera",
        "Keep the island beside the camera when the phone rotates"),
    TOP("Always at top", "At the center of the top edge"),
    SHADE("Only with notification shade",
        "Show only while the notification shade is open"),
    ;

    val title: String get() = tr(en)
    val hint: String get() = tr(hintEn)
}

@Serializable
enum class AppRule { ALWAYS, NEVER }

@Serializable
enum class MessageIconMode(private val en: String) {
    DEFAULT("Avatar"), APP("App icon"), NONE("No icon");
    val title: String get() = tr(en)
}

@Serializable
enum class MessageIconPosition(private val en: String) {
    LEFT("On the left"),
    CENTER("Centered below the camera"),
    RIGHT("On the right"),
    ;

    val title: String get() = tr(en)
}

@Serializable
enum class AppLanguage(val code: String) {
    SYSTEM(""), EN("en"), ID("id"), PT("pt"), KK("kk"), FR("fr"), ES("es"), TR("tr"), UK("uk");

    val title: String
        get() = when (this) {
            SYSTEM -> tr("System default")
            EN -> "English"
            ID -> "Bahasa Indonesia"
            PT -> "Português (Brasil)"
            KK -> "Қазақ тілі"
            FR -> "Français"
            ES -> "Español"
            TR -> "Türkçe"
            UK -> "Українська"
        }
}

@Serializable
data class IslandSettings(
    val enabled: Boolean = true,
    val language: AppLanguage = AppLanguage.SYSTEM,

    val cardMedia: Boolean = true,
    val cardTorch: Boolean = true,
    val cardProgress: Boolean = true,
    val showNetworkRate: Boolean = false,
    val cardTimer: Boolean = true,
    val cardRecording: Boolean = true,
    val cardCharging: Boolean = true,
    val cardCall: Boolean = true,
    val cardMessages: Boolean = true,
    val msgActions: Boolean = true,
    val cardLive: Boolean = true,
    val cardAlarm: Boolean = true,
    val clockAutoTap: Boolean = true,
    val timerFromAssistant: Boolean = true,
    val wakeForAlerts: Boolean = true,
    val easterEggs: Boolean = true,

    val evCharging: Boolean = true,
    val evLowBattery: Boolean = true,
    val evWifi: Boolean = true,
    val evHeadset: Boolean = true,
    val evAirplane: Boolean = true,
    val evRinger: Boolean = true,
    val evBrightness: Boolean = true,
    val evUsb: Boolean = true,
    val evUnlock: Boolean = false,
    /** Optional, verified face unlock only. Never falls back to a generic unlock event. */
    val faceUnlockOnly: Boolean = false,
    val evLock: Boolean = true,
    val evDnd: Boolean = true,
    val evPayReady: Boolean = true,
    val payHintOnOpen: Boolean = false,
    val evPaySuccess: Boolean = true,
    val evAlarmSet: Boolean = true,

    val width: Int = 104,
    val height: Int = 31,
    val offsetX: Int = 0,
    val offsetY: Int = 11,
    /** Independent edge trim for waterdrop cutouts; old notch placements retain their zero offset. */
    val notchOffsetY: Int = 0,
    val notch: Boolean = false,
    val cameraGap: Int = 34,
    val activeExtra: Int = 6,
    val activeWidth: Int = 40,
    val layoutVersion: Int = 1,

    val color: Long = 0xFF000000,
    val outline: Boolean = false,
    val outlineColor: Long = 0xFF3A3A40,
    val outlineWidth: Float = 1f,
    val outlineFromArt: Boolean = true,
    val shadow: Boolean = false,

    val accentMode: AccentMode = AccentMode.DEFAULT,
    val accentColor: Long = 0xFF0A84FF,
    val textColorEnabled: Boolean = false,
    val textColor: Long = 0xFFFFFFFF,

    val skippedVersion: String = "",
    val lastSeenVersion: String = "",
    val lastUpdateCheck: Long = 0,

    val liquidGlass: Boolean = false,
    val frostedGlass: Boolean = true,
    val glassOpacity: Int = 68,
    val frostedExpandedOpacity: Int = 82,
    val glassBlurStrength: Int = 50,
    val backdropBlur: Boolean = false,

    val expandStyle: ExpandStyle = ExpandStyle.FRUIT,
    val durationPercent: Int = 35,
    val liquidExpand: Boolean = true,
    val elasticity: Elasticity = Elasticity.LOW,
    val reduceEffects: Boolean = false,
    val haptics: Boolean = true,

    val fxBlur: Boolean = true,
    val fxEqualizer: Boolean = true,
    val trackRhythmEqualizer: Boolean = false,
    val fxRate: FxRate = FxRate.SMOOTH,
    val fxGlow: Boolean = false,
    val glowStrength: Int = 50,
    val glowSpread: Int = 10,
    val glowSoftness: Int = 50,
    val glowPulse: Boolean = false,
    val glowCustomColor: Boolean = false,
    val glowAmbient: Boolean = false,
    val glowColor: Long = 0xFFBF5AF2,
    val glowBalance: Boolean = false,
    val fxPay: Boolean = true,
    val fxShake: Boolean = true,
    val batterySaver: Boolean = false,

    val tapAction: TapAction = TapAction.EXPAND,
    val doubleTapAction: TapAction = TapAction.NOTHING,
    val longPressAction: TapAction = TapAction.OPEN_APP,
    val swipeTracks: Boolean = true,
    val swipeExpand: Boolean = true,

    val lyricsEnabled: Boolean = true,
    val lyricsScroll: Boolean = false,

    val hideIdle: Boolean = false,
    /** Hide an inactive empty capsule after this many seconds; 0 disables the timer. */
    val idleHideSec: Int = 0,
    val hideInLandscape: Boolean = true,
    val hideWhenPlayerOpen: Boolean = true,
    val scheduleOn: Boolean = false,
    val scheduleFrom: Int = 10,
    val scheduleTo: Int = 23,
    val noticeDurationMs: Int = 2500,
    val timerMinutes: Int = 5,
    val autoCollapseSec: Int = 0,
    val bubble: Boolean = true,
    val idleExpand: Boolean = true,
    val quickActions: List<QuickAction> = listOf(QuickAction.TIMER, QuickAction.STOPWATCH, QuickAction.FLASHLIGHT),
    val keepAlive: Boolean = false,
    val msgLines: Int = 3,
    val msgInApp: Boolean = false,
    val msgChannels: Map<String, String> = emptyMap(),
    val bannerHintHidden: Boolean = false,

    val islandOpacity: Int = 100,
    val expandedWidthPercent: Int = 100,
    val contentScale: Int = 100,
    val bubbleSide: BubbleSide = BubbleSide.RIGHT,
    val messageStyle: MessageStyle = MessageStyle.CARD,
    val islandFont: IslandFont = IslandFont.INTER,
    val customFontName: String = "",
    val customFontFile: String = "",
    val fontWeightShift: Int = 0,
    val noticeDelayMs: Int = 0,
    val messageSeconds: Int = 0,
    val msgDedupe: Boolean = true,
    val historyMinutes: Int = 0,
    val msgQuiet: Boolean = false,
    val msgAppRules: Map<String, AppRule> = emptyMap(),
    val lockScreen: LockScreenMode = LockScreenMode.SHOW,
    val landscape: LandscapeMode = LandscapeMode.HIDE,
    val chargingBrief: Boolean = false,

    // Optional presentation controls. Defaults preserve the existing 1.7 layout.
    val idleClockBattery: Boolean = false,
    val preferMusic: Boolean = false,
    val keepExpandedOnOutsideTouch: Boolean = false,
    val adaptiveChargeEta: Boolean = false,
    val showAlarmCreator: Boolean = false,
    val showPlayerBattery: Boolean = false,
    val swipeActivities: Boolean = false,
    val vinylArt: Boolean = false,
    val vinylStyle: VinylStyle = VinylStyle.CLASSIC,
    val playerStyle: PlayerStyle = PlayerStyle.IOS,
    val compactTrackInfo: CompactTrackInfo = CompactTrackInfo.NONE,
    val compactMediaMaxWidth: Int = 0,
    val expandBelowStatusBar: Boolean = false,
    val bubbleGestures: Boolean = false,
    val hideWhenSourceOpen: Boolean = false,
    val collapseOnShade: Boolean = false,
    val hideOnAod: Boolean = false,
    val hideWhileRecording: Boolean = false,
    val evVpn: Boolean = false,
    val evHotspot: Boolean = false,
    val evDebugging: Boolean = false,
    /** -1 preserves the automatic capsule/card radius. */
    val cornerRadius: Int = -1,
    val notchTopRadius: Int = 0,
    val expandedCornerRadius: Int = -1,
    /** Scrollable content limit, in dp; constrained to the screen by the renderer. */
    val expandedMaxHeight: Int = 480,
    val expandedColorEnabled: Boolean = false,
    val expandedColor: Long = 0xFF000000,
    val expandedOutlineColor: Long = 0xFF3A3A40,
    /** -1 inherits the capsule outline. */
    val expandedOutlineWidth: Float = -1f,
    val expandedOutlineOpacity: Int = 100,
    val outlineOpacity: Int = 100,
    /** Per-edge widths; negative values inherit the corresponding uniform outline width. */
    val outlineTopWidth: Float = -1f,
    val outlineRightWidth: Float = -1f,
    val outlineBottomWidth: Float = -1f,
    val outlineLeftWidth: Float = -1f,
    val expandedOutlineTopWidth: Float = -1f,
    val expandedOutlineRightWidth: Float = -1f,
    val expandedOutlineBottomWidth: Float = -1f,
    val expandedOutlineLeftWidth: Float = -1f,

    val bottomGradient: Int = 0,
    val messageIconMode: MessageIconMode = MessageIconMode.DEFAULT,
    /** Kept for settings saved before the three-position choice was added. */
    val messageIconRight: Boolean = false,
    /** Null inherits the saved left/right choice without changing existing notification layouts. */
    val messageIconPosition: MessageIconPosition? = null,
    val batteryPercentOnly: Boolean = false,
    val batteryIconOnly: Boolean = false,
    val chargingColorEnabled: Boolean = false,
    val chargingColor: Long = 0xFF34C759,
    val lyricsOffsetMs: Int = 0,
    val lyricsFadeEnabled: Boolean = true,
    val lyricsKaraoke: Boolean = true,
    val lyricsNextLine: Boolean = true,
    val lyricsSizePercent: Int = 100,
    val lyricsWordStyle: Int = 0,
    val lyricsLineStyle: Int = 0,
    val lyricsColorStyle: Int = 0,
    val compactIconPercent: Int = 100,
    val playerSeekBar: Boolean = true,
    val liveBanner: Boolean = true,
    val actionColorEnabled: Boolean = false,
    val actionColor: Long = 0xFFC6C3F7,

    val mediaOnlySelectedApps: Boolean = false,
    val mediaAllowedApps: Set<String> = emptySet(),
    val idleNetworkRate: Boolean = false,
    val playerGradient: Boolean = true,
    /** Touch-following highlight can be enabled independently of artwork tinting. */
    val playerTouchGlow: Boolean = true,
    /** Use catalogued beat positions to pulse the expanded player. */
    val playerBeatPulse: Boolean = false,
    val playerSnowfall: Boolean = false,
    val playerWaveBackground: Boolean = false,
    /** Measure the display cutout and adjust island dimensions/position around it. */
    val autoCameraFit: Boolean = false,

    // Tenths of a dp. Null preserves the whole-dp values saved by earlier versions.
    val fineWidth: Int? = null,
    val fineHeight: Int? = null,
    val sizeCenterRemainder: Int = 0,
    val fineOffsetX: Int? = null,
    val fineOffsetY: Int? = null,
    val fineNotchOffsetY: Int? = null,

) {
    val notificationIconPosition: MessageIconPosition
        get() = messageIconPosition ?: if (messageIconRight) MessageIconPosition.RIGHT else MessageIconPosition.LEFT

    fun withMessageIconPosition(position: MessageIconPosition): IslandSettings = copy(
        messageIconPosition = position,
        messageIconRight = position == MessageIconPosition.RIGHT,
    )

    fun forPowerSave(on: Boolean): IslandSettings = if (on && batterySaver && !reduceEffects) copy(reduceEffects = true) else this

    fun inSchedule(hour: Int): Boolean = when {
        !scheduleOn || scheduleFrom == scheduleTo -> true
        scheduleFrom < scheduleTo -> hour in scheduleFrom until scheduleTo
        else -> hour >= scheduleFrom || hour < scheduleTo
    }

    val widthDp: Float get() = fineWidth?.coerceIn(500, 4000)?.div(10f) ?: width.toFloat()
    val heightDp: Float get() = fineHeight?.coerceIn(180, 900)?.div(10f) ?: height.toFloat()
    val offsetXDp: Float get() = fineOffsetX?.coerceIn(-2000, 2000)?.div(10f) ?: offsetX.toFloat()
    val topOffsetDp: Float get() = if (notch) {
        fineNotchOffsetY?.coerceIn(-100, 300)?.div(10f) ?: notchOffsetY.coerceIn(-10, 30).toFloat()
    } else {
        fineOffsetY?.let { fine ->
            val top = fine.coerceIn(-100, 1200)
            (2 * top + sizeCenterRemainder.coerceIn(0, 1)).coerceAtMost(2400) / 20f
        } ?: offsetY.toFloat()
    }
    val topOffset: Int get() = kotlin.math.round(topOffsetDp).toInt()

    val material: IslandMaterial get() = when {
        liquidGlass -> IslandMaterial.GLASS
        frostedGlass -> IslandMaterial.FROSTED
        else -> IslandMaterial.PLAIN
    }

    val usesBackdropBlur: Boolean get() = liquidGlass || frostedGlass

    fun withMaterial(m: IslandMaterial): IslandSettings = copy(
        liquidGlass = m == IslandMaterial.GLASS,
        frostedGlass = m == IslandMaterial.FROSTED,
    )

    val liveEqualizer: Boolean get() = fxEqualizer && !reduceEffects
}

private val legacyEventPairs = mapOf(
    "evCharging" to ("evChargeStart" to "evChargeStop"),
    "evWifi" to ("evWifiOn" to "evWifiOff"),
    "evHeadset" to ("evHeadsetOn" to "evHeadsetOff"),
    "evAirplane" to ("evAirplaneOn" to "evAirplaneOff"),
    "evUsb" to ("evUsbOn" to "evUsbOff"),
)

internal fun Json.decodeIslandSettings(raw: String): IslandSettings {
    val saved = parseToJsonElement(raw).jsonObject
    fun oldToggle(key: String) = (saved[key] as? JsonPrimitive)?.booleanOrNull ?: true
    val settings = buildJsonObject {
        saved.forEach { (key, value) -> put(key, value) }
        for ((key, pair) in legacyEventPairs) {
            val (on, off) = pair
            if (key !in saved && (on in saved || off in saved)) {
                put(key, JsonPrimitive(oldToggle(on) || oldToggle(off)))
            }
        }
    }
    return decodeFromJsonElement(settings)
}

object SettingsRepo {
    private const val KEY = "settings_v1"
    private const val SETUP_PENDING = "setup_pending"
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private var prefs: SharedPreferences? = null

    var hadSavedSettings = false
        private set
    private val _state = MutableStateFlow(IslandSettings())
    val state: StateFlow<IslandSettings> = _state.asStateFlow()
    val current: IslandSettings get() = _state.value
    internal val featureDiscovery = FeatureDiscovery()
    val setupPending: Boolean get() = prefs?.getBoolean(SETUP_PENDING, false) == true

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("island", Context.MODE_PRIVATE)
        prefs = p
        featureDiscovery.load(p)
        hadSavedSettings = p.contains(KEY)
        if (!hadSavedSettings) p.edit().putBoolean(SETUP_PENDING, true).apply()
        p.getString(KEY, null)?.let { raw ->
            runCatching { json.decodeIslandSettings(raw) }.onSuccess { _state.value = it }
        }
        val cur = _state.value
        if (cur.layoutVersion in 2..2) update { copy(cameraGap = IslandSettings().cameraGap, layoutVersion = 3) }
        if (cur.layoutVersion < 2) {
            update {
                copy(
                    width = if (width == 96) 126 else width,
                    height = if (height == 34) 37 else height,
                    offsetY = if (offsetY == 8) 11 else offsetY,
                    layoutVersion = 3,
                )
            }
        }
        if (current.layoutVersion < 4) {
            val d = IslandSettings()
            update {
                val old = width == 126 && height == 37
                copy(
                    width = if (old) d.width else width,
                    height = if (old) d.height else height,
                    activeWidth = if (old && activeWidth == 48) d.activeWidth else activeWidth,
                    elasticity = if (elasticity == Elasticity.HIGH) d.elasticity else elasticity,
                    layoutVersion = 4,
                )
            }
        }
        migrateTo5()
        migrateTo6()
    }

    fun finishSetup(version: String) {
        val completed = current.copy(lastSeenVersion = version)
        prefs?.edit()?.putString(KEY, json.encodeToString(completed))?.remove(SETUP_PENDING)?.apply()
        _state.value = completed
    }

    private fun migrateTo5() {
        if (current.layoutVersion >= 5) return
        update { copy(landscape = if (hideInLandscape) LandscapeMode.HIDE else LandscapeMode.TOP, layoutVersion = 5) }
    }

    /** 1.7.4: default to the softer frosted material for existing installs that still use plain fill. */
    private fun migrateTo6() {
        if (current.layoutVersion >= 6) return
        update {
            copy(
                frostedGlass = if (!liquidGlass && !frostedGlass) true else frostedGlass,
                layoutVersion = 6,
            )
        }
    }

    fun update(block: IslandSettings.() -> IslandSettings) {
        val next = _state.value.block()
        if (next == _state.value) return
        _state.value = next
        prefs?.edit()?.putString(KEY, json.encodeToString(next))?.apply()
    }

    fun reset() = update { IslandSettings() }

    fun resetAnimations() = update {
        val d = IslandSettings()
        copy(
            expandStyle = d.expandStyle,
            durationPercent = d.durationPercent,
            liquidExpand = d.liquidExpand,
            elasticity = d.elasticity,
            reduceEffects = d.reduceEffects,
        )
    }

    fun resetEffects() = update {
        val d = IslandSettings()
        copy(
            fxBlur = d.fxBlur, fxEqualizer = d.fxEqualizer, trackRhythmEqualizer = d.trackRhythmEqualizer, fxRate = d.fxRate, fxGlow = d.fxGlow, fxPay = d.fxPay,
            fxShake = d.fxShake, batterySaver = d.batterySaver, backdropBlur = d.backdropBlur,
            glowStrength = d.glowStrength, glowSpread = d.glowSpread, glowSoftness = d.glowSoftness,
            glowPulse = d.glowPulse, glowCustomColor = d.glowCustomColor, glowAmbient = d.glowAmbient,
            glowBalance = d.glowBalance, glowColor = d.glowColor,
        )
    }
}

/** Preserve the capsule center in half-tenths, including when height changes by an odd number of steps. */
internal fun IslandSettings.withCalibrationHeight(value: Int): IslandSettings {
    val next = value.coerceIn(180, 900)
    val resized = copy(height = next / 10, fineHeight = next)
    val currentHeight = (heightDp * 10).roundToInt()
    if (notch || next == currentHeight) return resized
    val currentTop = (topOffsetDp * 20).roundToInt()
    val nextTop = (currentTop + currentHeight - next).coerceIn(-200, 2400)
    val top = Math.floorDiv(nextTop, 2)
    return resized.copy(offsetY = top / 10, fineOffsetY = top, sizeCenterRemainder = nextTop - 2 * top)
}
