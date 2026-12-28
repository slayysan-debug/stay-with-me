@file:OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)

package com.dynamicisland.app.island

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.basicMarquee
import com.dynamicisland.app.data.CompactTrackInfo
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.dynamicisland.app.core.AppMessage
import com.dynamicisland.app.core.InboxItem
import com.dynamicisland.app.core.CallInfo
import com.dynamicisland.app.core.Controls
import com.dynamicisland.app.core.RecordingKind
import com.dynamicisland.app.core.IslandBus
import com.dynamicisland.app.core.LiveInfo
import com.dynamicisland.app.core.LiveKind
import com.dynamicisland.app.core.MsgAction
import com.dynamicisland.app.core.ReplyState
import com.dynamicisland.app.core.MediaInfo
import com.dynamicisland.app.core.Notice
import com.dynamicisland.app.core.NoticeStyle
import com.dynamicisland.app.core.Tints
import com.dynamicisland.app.core.formatDuration
import com.dynamicisland.app.data.IslandSettings
import com.dynamicisland.app.data.ExpandStyle
import com.dynamicisland.app.data.MessageStyle
import com.dynamicisland.app.data.MessageIconMode
import com.dynamicisland.app.data.MessageIconPosition
import com.dynamicisland.app.data.retainedNotificationCount
import androidx.compose.foundation.verticalScroll
import android.text.format.DateFormat
import java.util.Date
import com.dynamicisland.app.data.SettingsRepo
import androidx.compose.runtime.collectAsState
import com.dynamicisland.app.core.tr
import com.dynamicisland.app.core.trf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.ScrollState
import com.dynamicisland.app.service.NotifListener

val Digits: TextStyle
    get() = TextStyle(fontFamily = IslandType.family, fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold.island)

fun activeHeight(s: IslandSettings): Dp = (s.heightDp + s.activeExtra).dp

internal fun compactCapsuleHeight(act: Act, s: IslandSettings): Dp =
    if (act is Act.Idle) s.heightDp.dp else activeHeight(s)

fun compactGap(s: IslandSettings): Dp = s.cameraGap.dp.coerceAtLeast(8.dp)

fun sideMax(s: IslandSettings): Dp = activeHeight(s) * 2.6f

fun noticeHeight(s: IslandSettings): Dp = (s.heightDp.dp * 1.68f).coerceAtLeast(56.dp)

fun callHeight(s: IslandSettings): Dp = (s.heightDp.dp * 2.27f).coerceAtLeast(76.dp)

@Composable
private fun IdleNetworkText(arrow: String, bytesPerSecond: Double?, color: Color) {
    val rate = bytesPerSecond?.let { transferRateText(it) } ?: "—"
    Text("$arrow $rate", color = color, fontSize = 10.sp, style = Digits, maxLines = 1,
        softWrap = false, overflow = TextOverflow.Ellipsis)
}

fun cameraInset(s: IslandSettings): Dp = s.heightDp.dp * 0.5f + 11.5.dp

@Composable
fun CompactContent(act: Act, s: IslandSettings, wideWidth: Dp, belowStatusBar: Boolean = false) {
    IslandTextTheme(s) { CompactContentBody(act, s, wideWidth, belowStatusBar) }
}

@Composable
private fun CompactContentBody(act: Act, s: IslandSettings, wideWidth: Dp, belowStatusBar: Boolean) {
    val h = compactCapsuleHeight(act, s)
    val gap = compactGap(s)
    val side = sideMax(s)
    val icon = h * 0.5f
    when (act) {
        is Act.Idle -> {
            val realKeyguard by IslandBus.keyguard.collectAsState()
            val keyguard = LocalPreviewKeyguard.current ?: realKeyguard
            val realBattery by IslandBus.battery.collectAsState()
            val battery = if (LocalIslandPreview.current) com.dynamicisland.app.core.BatteryInfo(72) else realBattery
            if (s.idleNetworkRate && !keyguard && !IslandBus.calibrating.collectAsState().value && !LocalIslandPreview.current) {
                val rate by com.dynamicisland.app.service.NetworkRates.state.collectAsState()
                CompactRow(h, gap, side,
                    left = { IdleNetworkText("↓", rate?.incoming, Tints.Blue) },
                    right = { IdleNetworkText("↑", rate?.outgoing, Color.White) },
                )
            } else if (s.idleClockBattery) {
                val now = rememberWallNow(1000)
                val context = LocalContext.current
                CompactRow(h, gap, side,
                    left = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (s.evLock && keyguard) {
                                Icon(Ios.lock, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(DateFormat.getTimeFormat(context).format(Date(now)), color = Color.White, fontSize = 13.sp, style = Digits)
                        }
                    },
                    right = {
                        if (battery.level >= 0) Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${battery.level}%", color = if (battery.level <= 15) Tints.Red else Color.White, fontSize = 12.sp, style = Digits)
                            if (!s.batteryPercentOnly) {
                                Spacer(Modifier.width(4.dp))
                                BatteryGlyph(battery.level, if (battery.charging) Tints.Green else Color.White, Modifier.size(22.dp, 11.dp))
                            }
                        }
                    },
                )
            } else Box(Modifier.size(s.widthDp.dp, h), contentAlignment = Alignment.CenterStart) {
                AnimatedVisibility(s.evLock && keyguard, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                    Icon(Ios.lock, null, tint = Color.White, modifier = Modifier.padding(start = s.heightDp.dp * 0.38f).size(s.heightDp.dp * 0.46f))
                }
            }
        }

        is Act.HotspotA -> CompactRow(h, gap, side,
            left = { Icon(Icons.Rounded.WifiTethering, tr("Hotspot"), tint = Tints.Blue, modifier = Modifier.size(icon)) },
            right = { Text(act.status.clients?.toString() ?: tr("On"), color = Color.White,
                fontSize = 17.sp, style = Digits) },
        )

        is Act.MediaA -> MediaCompact(act.m, s)

        is Act.TimerA -> {
            val now = rememberNow(250, active = !act.t.paused && !act.t.ringing)
            if (act.t.ringing) {
                val wobble = rememberInfiniteTransition(label = "bell")
                val angle = if (s.reduceEffects || !s.fxShake) null
                else wobble.animateFloat(-18f, 18f, infiniteRepeatable(tween(120), RepeatMode.Reverse), label = "a")
                CompactRow(h, gap, side * 1.4f,
                    left = {
                        Icon(act.t.statusIcon, tr("Time's up"), tint = Tints.Orange, modifier = Modifier.size(icon).graphicsLayer {
                            rotationZ = angle?.value ?: 0f
                            transformOrigin = TransformOrigin(0.5f, 0.1f)
                        })
                    },
                    right = { Text(tr("Timer"), color = Tints.Orange, fontSize = 16.sp, fontWeight = FontWeight.SemiBold.island) },
                )
            } else {
                val left = act.t.left(now)
                val color = if (left <= 10_000 && !act.t.paused) Tints.Red else Tints.Orange
                CompactRow(h, gap, side * 1.4f,
                    left = { Icon(act.t.statusIcon, if (act.t.paused) tr("Paused") else tr("Timer"), tint = color, modifier = Modifier.size(icon)) },
                    right = { TimeText(formatDuration(left + 999), color, 18, FontWeight.Bold.island) },
                )
            }
        }

        is Act.StopwatchA -> {
            val now = rememberNow(250, active = act.w.running)
            CompactRow(h, gap, side * 1.4f,
                left = { Icon(act.w.statusIcon, if (act.w.running) tr("Stopwatch") else tr("Paused"), tint = Tints.Orange, modifier = Modifier.size(icon)) },
                right = { TimeText(formatDuration(act.w.elapsed(now)), Tints.Orange, 18, FontWeight.Bold.island) },
            )
        }

        is Act.ChronoA -> {
            val now = rememberWallNow(1_000, active = act.c.pausedMs == null)
            val recording = act.c.isRecording
            val tint = if (recording) Tints.Red else Tints.Orange
            CompactRow(h, gap, side * 1.4f,
                left = {
                    when {
                        act.c.pausedMs != null -> Icon(Ios.pause, tr("Paused"), tint = tint, modifier = Modifier.size(icon))
                        act.c.recordingKind == RecordingKind.VOICE -> Equalizer(tint, act.c.pausedMs == null, s.liveEqualizer,
                            Modifier.size(h * 0.62f, h * 0.42f).semantics { contentDescription = RecordingKind.VOICE.title }, bars = 5)
                        recording -> Icon(act.c.recordingKind!!.icon, act.c.recordingKind.title, tint = tint, modifier = Modifier.size(icon))
                        else -> AppIcon(act.c.icon, h * 0.56f, Ios.timer, tint)
                    }
                },
                right = { TimeText(formatDuration(act.c.elapsed(now)), tint, 18, FontWeight.Bold.island) },
            )
        }

        is Act.CallA -> if (act.c.incoming) {
            IncomingCall(act.c, s, wideWidth)
        } else {
            val now = rememberWallNow(500)
            CompactRow(h, gap, side * 2f,
                left = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Ios.call, null, tint = Tints.Green, modifier = Modifier.size(h * 0.42f))
                        Spacer(Modifier.width(6.dp))
                        TimeText(formatDuration(now - act.c.base), Tints.Green, 15)
                    }
                },
                right = { Equalizer(Tints.Green, true, s.liveEqualizer, Modifier.size(h * 0.7f, h * 0.42f), bars = 6) },
            )
        }

        is Act.TorchA -> CompactRow(h, gap, side,
            left = { Icon(Ios.flashlight, null, tint = Tints.Yellow, modifier = Modifier.size(icon)) },
            right = { GlowDot(Tints.Yellow, h * 0.26f, !s.reduceEffects) },
        )

        is Act.ProgressA -> CompactRow(h, gap, side,
            left = { AppIcon(act.p.icon, h * 0.56f, act.p.transferIcon, Tints.Blue) },
            right = {
                if (act.p.indeterminate) {
                    ProgressRing(null, Tints.Blue, Modifier.size(h * 0.52f), stroke = 2.5.dp, animate = !s.reduceEffects)
                } else {
                    val fraction by animateFloatAsState(act.p.fraction, tween(450, easing = FastOutSlowInEasing), label = "progress")
                    ProgressRing(fraction, Tints.Blue, Modifier.size(h * 0.52f), stroke = 3.dp)
                }
            },
        )

        is Act.ChargingA -> {
            val wave = act.waveStartedAt?.let { chargingWave(s, it) } ?: Modifier
            val tint = if (s.chargingColorEnabled) Color(s.chargingColor) else Tints.Green
            Box(wave.testTag("compact-charging")) {
                CompactRow(h, gap, side * 1.6f,
                    left = { Icon(Ios.flash, null, tint = tint, modifier = Modifier.size(icon)) },
                    right = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (act.b.level in 0..100) {
                                if (!s.batteryIconOnly) {
                                    TimeText("${act.b.level}%", tint, 15)
                                    if (!s.batteryPercentOnly) Spacer(Modifier.width(5.dp))
                                }
                                if (!s.batteryPercentOnly || s.batteryIconOnly) {
                                    BatteryGlyph(act.b.level, tint, Modifier.size(h * 0.6f, h * 0.3f))
                                }
                            } else TimeText(tr("Charging"), tint, 13)
                        }
                    },
                )
            }
        }

        is Act.LiveA -> LiveCompact(act.l, s)

        is Act.AlarmA -> AlarmCompact(act.a, s)

        is Act.NoticeA -> NoticeCompact(act.n, s, wideWidth, belowStatusBar)

        is Act.PayA -> PayReady(tr("Pay"), tr("Hold near reader"), act.p.icon, s, wideWidth)

        is Act.InboxA -> CompactRow(h, gap, side * 1.4f,
            left = { AppStack(act.items, h * 0.56f, islandFill(s)) },
            right = { TimeText("${act.items.size}", Tints.Blue, 16) },
        )

    }
}

@Composable
private fun TimeText(text: String, color: Color, size: Int = 16, weight: FontWeight = FontWeight.SemiBold.island) {
    Text(text, color = color, fontSize = size.sp, style = Digits.copy(fontWeight = weight), maxLines = 1, softWrap = false)
}

@Composable
private fun GlowDot(color: Color, size: Dp, animate: Boolean) {
    val time = rememberFxClock(animate)
    Canvas(Modifier.size(size * 1.8f)) {
        val k = if (animate) 0.55f + 0.45f * pingPong(time.value, 1100) else 1f
        val r = this.size.minDimension / 2
        drawCircle(color.copy(alpha = 0.25f * k), radius = r * k)
        drawCircle(color, radius = r / 1.8f)
    }
}

@Composable
fun CompactRow(
    h: Dp,
    gap: Dp,
    side: Dp,
    left: @Composable BoxScope.() -> Unit,
    right: @Composable BoxScope.() -> Unit,
    shrink: Boolean = true,
    restrictWidth: Boolean = false,
) {
    val st = SettingsRepo.state.collectAsState().value
    val baseWidth = st.widthDp.dp + st.activeWidth.dp
    val density = LocalDensity.current
    // Scales icons and artwork on both sides; dividing fontScale keeps the text its normal size.
    val iconScale = st.compactIconPercent.coerceIn(60, 150) / 100f
    val iconDensity = Density(density.density * iconScale, density.fontScale / iconScale)
    SubcomposeLayout { constraints ->
        val hPx = h.roundToPx()
        val pad = (h * 0.3f).roundToPx()
        val gapPx = gap.roundToPx()
        val loose = Constraints(maxWidth = side.roundToPx().coerceAtLeast(1), maxHeight = hPx)
        var l = subcompose("l") {
            CompositionLocalProvider(LocalDensity provides iconDensity) { Box(contentAlignment = Alignment.Center, content = left) }
        }.first().measure(loose)
        var r = subcompose("r") {
            CompositionLocalProvider(LocalDensity provides iconDensity) { Box(contentAlignment = Alignment.Center, content = right) }
        }.first().measure(loose)
        val base = baseWidth.roundToPx()
        val sideNeed = maxOf(l.width, r.width)
        val sideRoom = (base - gapPx) / 2 - pad
        val k = if (shrink && sideNeed > sideRoom && sideRoom > 0) (sideRoom.toFloat() / sideNeed).coerceIn(0.7f, 1f) else 1f
        if (k < 1f) {
            val small = Density(iconDensity.density * k, iconDensity.fontScale)
            l = subcompose("ls") {
                CompositionLocalProvider(LocalDensity provides small) { Box(contentAlignment = Alignment.Center, content = left) }
            }.first().measure(loose)
            r = subcompose("rs") {
                CompositionLocalProvider(LocalDensity provides small) { Box(contentAlignment = Alignment.Center, content = right) }
            }.first().measure(loose)
        }
        val needed = 2 * (pad + maxOf(l.width, r.width)) + gapPx
        val w = maxOf(needed, base).let { if (restrictWidth) it.coerceAtMost(constraints.maxWidth) else it }
        layout(w, hPx) {
            l.place(pad, (hPx - l.height) / 2)
            r.place(w - pad - r.width, (hPx - r.height) / 2)
        }
    }
}

@Composable
private fun MediaCompact(m: MediaInfo, s: IslandSettings) {
    val h = activeHeight(s)
    val art = h * 0.58f
    val accent by animateColorAsState(m.accent, tween(400), label = "accent")
    val info = s.compactTrackInfo
    if (info == CompactTrackInfo.NONE) {
        CompactRow(h, compactGap(s), sideMax(s),
            left = { Crossfade(m.art, animationSpec = tween(300), label = "art") { Art(it, art, art * 0.24f) } },
            right = { PlayerIndicator(m, s, Modifier.size(h * 0.6f, h * 0.42f), accent) },
        )
        return
    }

    val gap = compactGap(s)
    val scroll = !s.reduceEffects && (LocalIslandPreview.current || IslandBus.screenOn.collectAsState().value)
    BoxWithConstraints {
        val artworkAndGap = gap + h * 1.8f
        val minimum = maxOf(artworkAndGap, s.widthDp.dp + s.activeWidth.dp)
        val requested = if (s.compactMediaMaxWidth > 0) s.compactMediaMaxWidth.dp else artworkAndGap + (6.dp + h * 2.6f) * 2
        val limit = maxOf(requested, minimum).coerceAtMost(maxWidth)
        val side = ((limit - gap) / 2 - h * 0.3f).coerceAtLeast(1.dp)
        val textMax = (side - maxOf(art, h * 0.6f) - 6.dp).coerceIn(0.dp, h * 2.6f)
        CompactRow(h, gap, side, shrink = false, restrictWidth = true,
            left = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Crossfade(m.art, animationSpec = tween(300), label = "art") { Art(it, art, art * 0.24f) }
                    if (textMax > 0.dp) {
                        Spacer(Modifier.width(6.dp))
                        CompactTrackText(m.title, Color.White, h, textMax, scroll)
                    }
                }
            },
            right = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (textMax > 0.dp && info == CompactTrackInfo.TITLE_ARTIST && m.artist.isNotBlank()) {
                        CompactTrackText(m.artist, Color.White.copy(alpha = 0.6f), h, textMax, scroll)
                        Spacer(Modifier.width(6.dp))
                    }
                    PlayerIndicator(m, s, Modifier.size(h * 0.6f, h * 0.42f), accent)
                }
            },
        )
    }
}

@Composable
private fun CompactTrackText(text: String, color: Color, h: Dp, max: Dp, scroll: Boolean) {
    val fit = if (scroll) rememberMarqueeOverflow(text) else null
    val width = Modifier.widthIn(max = max)
    Text(text, color = color, fontSize = (h.value * 0.39f).sp, fontWeight = FontWeight.SemiBold.island, maxLines = 1,
        overflow = if (fit == null) TextOverflow.Ellipsis else TextOverflow.Clip,
        onTextLayout = fit?.onTextLayout ?: {},
        modifier = if (fit == null) width else width.marqueeFade(fit).basicMarquee(iterations = Int.MAX_VALUE))
}

@Composable
private fun NoticeCompact(n: Notice, s: IslandSettings, wideWidth: Dp, belowStatusBar: Boolean) {
    val requestedDetail by IslandBus.messageDetail.collectAsState()
    val preview = LocalIslandPreview.current
    val detail = requestedDetail && !preview
    when {
        n.message != null && detail -> MessageCard(n, n.message, s, wideWidth, detail = true, preview = preview, belowStatusBar = belowStatusBar)
        n.style == NoticeStyle.MESSAGE && n.message != null && s.messageStyle == MessageStyle.ICON -> MessageIcon(n.message, s)
        n.style == NoticeStyle.MESSAGE && n.message != null && s.messageStyle == MessageStyle.PILL -> MessagePill(n, n.message, s)
        n.style == NoticeStyle.MESSAGE && n.message != null -> MessageCard(n, n.message, s, wideWidth, preview = preview, belowStatusBar = belowStatusBar)
        n.style == NoticeStyle.PAY_DONE -> PayDone(n, s, wideWidth)
        n.style == NoticeStyle.LIVE && n.live != null -> LiveBanner(n, n.live, s, wideWidth)
        n.style == NoticeStyle.ALARM && n.alarm != null -> AlarmBanner(n, n.alarm, s, wideWidth)
        n.style == NoticeStyle.EGG -> EggBanner(n, s)
        n.style == NoticeStyle.SENT -> SentBanner(n, s, wideWidth)
        n.style == NoticeStyle.PILL || n.title.isBlank() && n.state == null -> PillNotice(n, s)
        else -> WideNotice(n, s, wideWidth)
    }
}

@Composable
private fun WideNotice(n: Notice, s: IslandSettings, wideWidth: Dp) {
    val pop = remember(n.id) { Animatable(if (s.reduceEffects) 1f else 0.3f) }
    val fill = remember(n.id) { Animatable(if (s.reduceEffects) 1f else 0f) }
    LaunchedEffect(n.id) {
        launch { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 320f)) }
        fill.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    val height = noticeHeight(s)
    val value = when {
        n.ring != null -> "${(n.ring * 100).toInt()}%"
        else -> n.state ?: n.caption
    }
    Row(
        Modifier.width(wideWidth).height(height).padding(horizontal = height * 0.32f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Icon(n.icon, null, tint = n.tint, modifier = Modifier.size(height * 0.355f).scale(pop.value))
            Spacer(Modifier.width(9.dp))
            FitText(n.title, Color.White, 17.sp, 13.sp, FontWeight.SemiBold.island, Modifier.weight(1f, fill = false))
        }
        Spacer(Modifier.width(compactGap(s)))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically) {
            if (value != null) {
                FitText(value, n.tint, if (value.length <= 5) 17.sp else 16.sp, 12.sp, FontWeight.SemiBold.island,
                    Modifier.weight(1f, fill = false), style = Digits)
            }
            if (n.battery != null) {
                Spacer(Modifier.width(8.dp))
                BatteryGlyph((n.battery * fill.value).toInt(), n.tint, Modifier.size(30.dp, 14.dp))
            }
            if (n.ring != null) {
                Spacer(Modifier.width(8.dp))
                ProgressRing(n.ring * fill.value, n.tint, Modifier.size(20.dp), stroke = 3.dp)
            }
        }
    }
}

@Composable
private fun PillNotice(n: Notice, s: IslandSettings) {
    val h = activeHeight(s)
    val swing = remember(n.id) { Animatable(0f) }
    LaunchedEffect(n.id) {
        if (s.reduceEffects || !s.fxShake) return@LaunchedEffect
        var amp = 22f
        repeat(6) {
            swing.animateTo(amp, tween(70))
            amp = -amp * 0.75f
        }
        swing.animateTo(0f, spring(dampingRatio = 0.5f))
    }
    CompactRow(h, compactGap(s), h * 2.4f,
        left = {
            Icon(
                n.icon, null, tint = n.tint,
                modifier = Modifier.size(h * 0.5f).graphicsLayer {
                    rotationZ = swing.value
                    transformOrigin = TransformOrigin(0.5f, 0.1f)
                },
            )
        },
        right = {
            if (n.state != null) {
                Text(n.state, color = n.tint, fontSize = 16.sp, fontWeight = FontWeight.SemiBold.island, maxLines = 1, softWrap = false)
            }
        },
        shrink = false,
    )
}

@Composable
private fun Modifier.swipeDownToDismiss(
    scroll: ScrollState?,
    enabled: Boolean,
    onDismiss: () -> Unit,
): Modifier {
    if (!enabled) return this
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val maxPull = with(density) { 180.dp.toPx() }
    val threshold = with(density) { 96.dp.toPx() }
    return this
        .graphicsLayer { translationY = offset.value }
        .nestedScroll(remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (available.y >= 0f || (scroll != null && scroll.value > 0)) return Offset.Zero
                    scope.launch { offset.snapTo((offset.value - available.y).coerceAtMost(maxPull)) }
                    return Offset(0f, available.y)
                }
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (available.y >= 0f || (scroll != null && scroll.value > 0)) return Offset.Zero
                    scope.launch { offset.snapTo((offset.value - available.y).coerceAtMost(maxPull)) }
                    return Offset(0f, available.y)
                }
            }
        })
        .pointerInput(enabled) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var down = true
                while (down) {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    down = event.changes.any { it.pressed }
                }
                if (offset.value >= threshold) {
                    onDismiss()
                } else if (offset.value > 0f) {
                    scope.launch { offset.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 500f)) }
                }
            }
        }
}

@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
internal fun MessageCard(n: Notice, m: AppMessage, s: IslandSettings, @Suppress("UNUSED_PARAMETER") wideWidth: Dp, detail: Boolean = false, preview: Boolean = false, belowStatusBar: Boolean = false) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val iconSize = 40.dp
    val reply by IslandBus.reply.collectAsState()
    val locked by IslandBus.locked.collectAsState()
    val hidden = locked && m.sensitive
    val iconPosition = s.notificationIconPosition
    val showIcon = s.messageIconMode != MessageIconMode.NONE
    val iconMessage = if (hidden || s.messageIconMode == MessageIconMode.APP) m.copy(avatar = null) else m
    val replyAction = reply?.takeIf { it.noticeId == n.id && !locked }?.action
    val accent = rememberAccent(s, m.accent)
    var historyOpen by remember(n.id, detail) { mutableStateOf(detail) }
    val hasHistory = m.history.size > 1
    val showHistory = hasHistory && historyOpen && !hidden
    val earlier = remember(m.history, m.text) {
        if (m.text.isEmpty() || m.history.lastOrNull() == m.text) m.history.dropLast(1) else m.history
    }
    val historyDuration = if (s.expandStyle == ExpandStyle.INSTANT) 0 else (animDurationMs(s) * 2 / 3).coerceIn(140, 340)
    val dim = Color.White.copy(alpha = 0.55f)
    val scrollState = remember(n.id) { ScrollState(0) }
    val dismissible = detail && !locked && !preview && NotifListener.canDismiss(m.key)

    val hold = showHistory || replyAction != null || detail
    SideEffect {
        if (!preview && IslandBus.notice.value?.id == n.id) IslandBus.noticeHold.value = hold
    }
    DisposableEffect(n.id, preview) {
        onDispose {
            if (!preview && IslandBus.notice.value?.id == n.id) IslandBus.noticeHold.value = false
        }
    }
    DisposableEffect(n.id) {
        onDispose { if (!preview && IslandBus.reply.value?.noticeId == n.id) IslandBus.reply.value = null }
    }

    Column(
        Modifier
            .swipeDownToDismiss(
                scroll = if (detail) scrollState else null,
                enabled = detail && dismissible,
                onDismiss = {
                    haptic()
                    NotifListener.dismiss(m.key)
                },
            )
            // Grouped messages take their height from the history transition itself.
            .then(if (hasHistory) Modifier else Modifier.animateContentSize(islandSpec(s)))
            .width(messageWidth(s))
            .heightIn(max = s.expandedMaxHeight.dp)
            .then(if (detail || hasHistory) Modifier.verticalScroll(scrollState, enabled = detail || scrollState.maxValue > 0) else Modifier)
            .padding(bottom = 12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().height(s.heightDp.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).then(if (locked || preview) Modifier else Modifier.clickable(
                    onClickLabel = tr("Open the app"),
                ) { Controls.openNotice(context, n) }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (m.appIcon != null && s.messageIconMode != MessageIconMode.NONE) {
                    Image(m.appIcon, null, Modifier.size(15.dp).clip(RoundedCornerShape(4.dp)))
                    Spacer(Modifier.width(6.dp))
                }
                Text(m.appName, color = dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!belowStatusBar) Spacer(Modifier.width(compactGap(s)))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text(tr("now"), color = dim, fontSize = 12.sp, maxLines = 1, softWrap = false)
                Spacer(Modifier.width(4.dp))
                if (s.messageIconMode != MessageIconMode.NONE) Icon(Ios.bell, null, tint = dim, modifier = Modifier.size(12.dp))
                if (detail && dismissible) {
                    Spacer(Modifier.width(8.dp))
                    RoundButton(Ios.close, size = 20.dp, iconScale = 0.5f, bg = Color.White.copy(alpha = 0.12f)) {
                        NotifListener.dismiss(m.key)
                    }
                }
            }
        }
        Spacer(Modifier.height(if (belowStatusBar) 4.dp else (messageTop(s) - s.heightDp.dp).coerceAtLeast(4.dp)))
        Scaled(s.contentScale) {
            Column {
                if (showIcon && iconPosition == MessageIconPosition.CENTER) {
                    Box(Modifier.fillMaxWidth().padding(bottom = 10.dp), contentAlignment = Alignment.Center) {
                        NotifIcon(iconMessage, n, iconSize, Color(s.color))
                    }
                }
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.Top) {
                    if (showIcon && iconPosition == MessageIconPosition.LEFT) {
                        NotifIcon(iconMessage, n, iconSize, Color(s.color))
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (hidden) m.appName else n.title, color = Color.White, fontSize = 15.sp, lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold.island, maxLines = if (detail) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                            )
                            if (hasHistory && !hidden) {
                                Spacer(Modifier.width(8.dp))
                                CountPill(m.history.size, historyOpen, accent, historyDuration) {
                                    haptic()
                                    historyOpen = !historyOpen
                                    if (!preview && IslandBus.notice.value?.id == n.id) {
                                        IslandBus.noticeHold.value = historyOpen || replyAction != null || detail
                                    }
                                }
                            }
                        }
                        if (hidden) {
                            Text(tr("Content hidden"), color = dim, fontSize = 14.sp, lineHeight = 19.sp, maxLines = 1)
                        } else {
                            if (hasHistory) MessageHistory(earlier, showHistory, detail, historyDuration)
                            val latest = m.text.ifEmpty { if (hasHistory) m.history.last() else "" }
                            if (latest.isNotEmpty()) Text(
                                latest, color = Color.White.copy(alpha = 0.88f), fontSize = 14.sp, lineHeight = 19.sp,
                                maxLines = if (detail) Int.MAX_VALUE else s.msgLines.coerceIn(1, 8), overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (showIcon && iconPosition == MessageIconPosition.RIGHT) {
                        Spacer(Modifier.width(12.dp))
                        NotifIcon(iconMessage, n, iconSize, Color(s.color))
                    }
                }
                if (replyAction != null) {
                    Box(Modifier.padding(start = 16.dp + (if (showIcon && iconPosition == MessageIconPosition.LEFT) iconSize + 12.dp else 0.dp), end = 16.dp)) {
                        ReplyField(replyAction, accent) { text ->
                            if (text.isBlank()) return@ReplyField
                            if (Controls.sendReply(context, replyAction, text)) {
                                IslandBus.reply.value = null
                                IslandBus.notice.value = null
                                IslandBus.post(
                                    Notice(
                                        title = tr("Sent"),
                                        state = n.title,
                                        icon = n.icon,
                                        tint = accent,
                                        style = NoticeStyle.SENT,
                                        extraMs = -SettingsRepo.current.noticeDurationMs / 2L,
                                    ),
                                )
                            } else {
                                Toast.makeText(context, tr("Couldn't send the reply"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                } else if (preview && s.msgActions) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        TextAction(tr("Reply"), accent) {}
                        TextAction(tr("Mark as read"), accent) {}
                    }
                } else if (m.actions.isNotEmpty() && !locked) {
                    FlowRow(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        m.actions.forEach { a ->
                            TextAction(a.title, accent, size = 14.sp) {
                                if (a.isReply) {
                                    IslandBus.reply.value = ReplyState(n.id, a)
                                } else {
                                    Controls.send(context, a.intent)
                                    IslandBus.notice.value = null
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageHistory(lines: List<String>, visible: Boolean, detail: Boolean, durationMs: Int) {
    AnimatedVisibility(
        visible = visible,
        enter = if (durationMs == 0) EnterTransition.None else
            expandVertically(tween(durationMs, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) + fadeIn(tween(durationMs * 2 / 3)),
        exit = if (durationMs == 0) ExitTransition.None else
            shrinkVertically(tween(durationMs, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) + fadeOut(tween(durationMs * 2 / 3)),
        label = "message history",
    ) {
        Column {
            for (line in lines) Text(line, color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp, lineHeight = 19.sp,
                maxLines = if (detail) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 2.dp))
        }
    }
}

@Composable
private fun MessagePill(n: Notice, m: AppMessage, s: IslandSettings) {
    val locked by IslandBus.locked.collectAsState()
    val hidden = locked && m.sensitive
    val iconPosition = s.notificationIconPosition
    val showIcon = s.messageIconMode != MessageIconMode.NONE
    val dim = Color.White.copy(alpha = 0.6f)
    Column(Modifier.width(messageWidth(s)).padding(bottom = 10.dp)) {
        Row(
            Modifier.fillMaxWidth().height(s.heightDp.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                val face = if (hidden || s.messageIconMode == MessageIconMode.APP) m.appIcon else m.avatar ?: m.appIcon
                if (face != null && showIcon && iconPosition == MessageIconPosition.LEFT) {
                    Image(face, null, Modifier.size(20.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    if (hidden) m.appName else n.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold.island,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(compactGap(s)))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text(m.appName, color = dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false))
                if (showIcon && iconPosition == MessageIconPosition.RIGHT) {
                    val icon = if (hidden || s.messageIconMode == MessageIconMode.APP) m.appIcon else m.avatar ?: m.appIcon
                    if (icon != null) {
                        Spacer(Modifier.width(5.dp))
                        Image(icon, null, Modifier.size(18.dp).clip(CircleShape))
                    }
                }
            }
        }
        Scaled(s.contentScale) {
            Column {
                if (showIcon && iconPosition == MessageIconPosition.CENTER) {
                    Box(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
                        NotifIcon(if (hidden || s.messageIconMode == MessageIconMode.APP) m.copy(avatar = null) else m,
                            n, 24.dp, Color(s.color))
                    }
                }
                Text(
                    if (hidden) tr("Content hidden") else m.text.ifEmpty { m.appName },
                    color = Color.White.copy(alpha = 0.88f), fontSize = 14.sp, lineHeight = 18.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun AppStack(items: List<InboxItem>, size: Dp, ring: Color) {
    val apps = items.asReversed().distinctBy { it.pkg }.take(3)
    val step = size * 0.55f
    Box(Modifier.size(width = size + step * (apps.size - 1).coerceAtLeast(0), height = size)) {
        for (k in apps.indices.reversed()) {
            val icon = apps[k].appIcon
            Box(
                Modifier.offset(x = step * k).size(size).clip(CircleShape).background(ring).padding(1.5.dp).clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (icon != null) {
                    Image(icon, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Icon(Ios.chatbubble, null, tint = Tints.Blue, modifier = Modifier.fillMaxSize().padding(3.dp))
                }
            }
        }
    }
}

@Composable
fun messageWidth(s: IslandSettings): Dp {
    val full = (LocalConfiguration.current.screenWidthDp.dp - 32.dp).coerceAtMost(460.dp)
    return (full * (s.expandedWidthPercent.coerceIn(60, 100) / 100f)).coerceAtLeast((s.widthDp.dp + 60.dp).coerceAtMost(full))
}

@Composable
fun messageTop(s: IslandSettings): Dp {
    val status = statusBarHeight()
    return maxOf(s.heightDp.dp + 6.dp, status + 24.dp - s.topOffsetDp.dp)
}

@Composable
internal fun statusBarHeight(): Dp {
    val res = LocalContext.current.resources
    val density = LocalDensity.current
    return remember(res, density) {
        @Suppress("DiscouragedApi", "InternalInsetResource")
        val id = res.getIdentifier("status_bar_height", "dimen", "android")
        if (id > 0) with(density) { res.getDimensionPixelSize(id).toDp() } else 24.dp
    }
}

@Composable
private fun NotifIcon(m: AppMessage, n: Notice, size: Dp, ring: Color) {
    Box(Modifier.size(size + 4.dp).semantics { contentDescription = tr("Notification icon") }) {
        val big = m.avatar ?: m.appIcon
        if (big != null) {
            Image(big, null, Modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.size(size).clip(CircleShape).background(Color(0xFF2C2C2E)), contentAlignment = Alignment.Center) {
                Icon(n.icon, null, tint = Color.White, modifier = Modifier.size(size * 0.5f))
            }
        }
        if (m.avatar != null && m.appIcon != null) {
            Image(
                m.appIcon, null,
                Modifier.align(Alignment.BottomEnd).size(size * 0.44f).clip(CircleShape).background(ring).padding(2.dp).clip(CircleShape),
            )
        }
    }
}

@Composable
private fun CountPill(count: Int, open: Boolean, accent: Color, durationMs: Int, onClick: () -> Unit) {
    val ink = onAccent(accent)
    val rotation by animateFloatAsState(if (open) 180f else 0f,
        if (durationMs == 0) snap() else tween(durationMs, easing = FastOutSlowInEasing), label = "chevron")
    val label = if (open) tr("Collapse") else tr("Expand")
    Row(
        Modifier.height(24.dp).clip(CircleShape).background(accent)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick).padding(start = 9.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$count", color = ink, fontSize = 13.sp, style = Digits, maxLines = 1, customizable = false)
        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = ink, modifier = Modifier.size(17.dp).graphicsLayer { rotationZ = rotation })
    }
}

@Composable
private fun TextAction(title: String, accent: Color, modifier: Modifier = Modifier, size: TextUnit = 16.sp, onClick: () -> Unit) {
    val haptic = rememberHaptic()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(interaction, indication = null) {
                haptic()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title, color = accent.copy(alpha = if (pressed) 0.55f else 1f), fontSize = size, fontWeight = FontWeight.SemiBold.island,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ReplyField(action: MsgAction, accent: Color, onSend: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        repeat(3) {
            delay(180)
            runCatching { focus.requestFocus() }
            keyboard?.show()
        }
    }
    val ready = text.isNotBlank()
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .weight(1f)
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.1f))
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 15.sp, fontFamily = IslandType.family),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend(text) }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (text.isEmpty()) {
                            Text("Reply…", color = Tints.Gray, fontSize = 15.sp, maxLines = 1)
                        }
                        inner()
                    }
                },
            )
        }
        Spacer(Modifier.width(8.dp))
        RoundButton(
            Ios.arrowUp, size = 40.dp,
            bg = if (ready) accent else accent.copy(alpha = 0.35f), fg = onAccent(accent), iconScale = 0.5f,
        ) { onSend(text) }
    }
}

@Composable
private fun PayReady(title: String, caption: String?, appIcon: ImageBitmap?, s: IslandSettings, wideWidth: Dp) {
    val height = noticeHeight(s)
    Row(
        Modifier.width(wideWidth).height(height).padding(horizontal = height * 0.29f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            ContactlessWaves(Tints.Lavender, !s.reduceEffects, Modifier.size(height * 0.42f))
            Spacer(Modifier.width(10.dp))
            Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold.island, maxLines = 1)
        }
        Spacer(Modifier.width(compactGap(s)))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (caption != null) {
                FitText(caption, Tints.Gray, 14.sp, 11.sp, FontWeight.Normal.island, Modifier.weight(1f, fill = false))
            }
            if (appIcon != null) {
                Spacer(Modifier.width(9.dp))
                Image(appIcon, null, Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)))
            }
        }
    }
}

@Composable
private fun PayDone(n: Notice, s: IslandSettings, wideWidth: Dp) {
    val haptic = rememberHaptic()
    LaunchedEffect(n.id) { haptic() }
    val height = noticeHeight(s)
    Row(
        Modifier.width(wideWidth).height(height).padding(horizontal = height * 0.29f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            CheckBadge(n.tint, !s.reduceEffects, Modifier.size(height * 0.42f))
            Spacer(Modifier.width(10.dp))
            Text(n.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold.island, maxLines = 1)
        }
        Spacer(Modifier.width(compactGap(s)))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            if (n.state != null) {
                Text(n.state, color = n.tint, fontSize = 18.sp, style = Digits.copy(fontWeight = FontWeight.Bold.island), maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

fun liveTint(kind: LiveKind): Color = when (kind) {
    LiveKind.NAV -> Tints.Green
    LiveKind.RIDE -> Tints.Yellow
    LiveKind.DELIVERY -> Tints.Orange
}

fun liveShort(l: LiveInfo): String? = l.distance
    ?: if (l.kind == LiveKind.NAV) {
        l.eta?.substringAfterLast(" · ")?.takeIf { it.isNotBlank() }
    } else {
        l.title.ifBlank { l.text }.take(18).takeIf { it.isNotBlank() }
    }

@Composable
fun LiveGlyph(l: LiveInfo, size: Dp, tint: Color) {
    when {
        l.turn != null -> TurnArrow(l.turn, tint, Modifier.size(size))
        l.art != null -> Image(l.art, null, Modifier.size(size).clip(CircleShape))
        else -> AppIcon(l.icon, size, Ios.navigate, tint)
    }
}

@Composable
private fun LiveCompact(l: LiveInfo, s: IslandSettings) {
    val h = activeHeight(s)
    val tint = liveTint(l.kind)
    CompactRow(h, compactGap(s), sideMax(s) * 1.5f,
        left = { LiveGlyph(l, if (l.turn != null) h * 0.51f else h * 0.56f, tint) },
        right = {
            val short = liveShort(l)
            if (short != null) {
                Text(short, color = tint, fontSize = 17.sp, style = Digits.copy(fontWeight = FontWeight.Bold.island), maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            } else {
                GlowDot(tint, h * 0.22f, !s.reduceEffects)
            }
        },
    )
}

@Composable
private fun LiveBanner(n: Notice, l: LiveInfo, s: IslandSettings, wideWidth: Dp) {
    val height = noticeHeight(s)
    val tint = liveTint(l.kind)
    val pop = remember(n.id) { Animatable(if (s.reduceEffects) 1f else 0.3f) }
    LaunchedEffect(n.id) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 320f)) }
    Row(
        Modifier.width(wideWidth).height(height).padding(horizontal = height * 0.32f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.scale(pop.value)) { LiveGlyph(l, height * 0.39f, tint) }
            Spacer(Modifier.width(10.dp))
            Text(
                l.distance ?: l.title, color = Color.White, fontSize = if (l.distance != null) 19.sp else 16.sp,
                style = Digits.copy(fontWeight = FontWeight.Bold.island), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(compactGap(s)))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Center) {
            if (l.text.isNotBlank()) {
                Text(l.text, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, lineHeight = 16.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
            }
            val arrive = trf("Arrive {0}", "")
            val shortEta = l.eta?.removePrefix(arrive)?.removePrefix("Arrive ")?.split(" · ")?.take(2)
                ?.joinToString(" · ")
            if (shortEta != null) {
                Text(shortEta, color = tint, fontSize = 13.sp, style = Digits, maxLines = 1)
            }
        }
    }
}

@Composable
private fun IncomingCall(c: CallInfo, s: IslandSettings, wideWidth: Dp) {
    val context = LocalContext.current
    val breath = rememberInfiniteTransition(label = "answer")
    val wave = if (s.reduceEffects) null else breath.animateFloat(0f, 1f, infiniteRepeatable(tween(500, easing = LinearEasing)), label = "w")
    val pulse = Modifier.graphicsLayer {
        val k = wave?.let { 1f + 0.06f * kotlin.math.sin(it.value * 2 * Math.PI).toFloat().coerceAtLeast(0f) } ?: 1f
        scaleX = k
        scaleY = k
    }
    Row(
        Modifier.width(wideWidth).height(callHeight(s)).padding(horizontal = 17.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFFFDBA74), Color(0xFFF472B6)))),
            contentAlignment = Alignment.Center,
        ) {
            if (c.avatar != null) {
                Image(c.avatar, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Text(c.name.take(1).uppercase(), color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold.island)
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(tr("Incoming call"), color = Tints.Gray, fontSize = 12.5.sp, lineHeight = 15.sp, maxLines = 1)
            Text(c.name, color = Color.White, fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold.island, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        RoundButton(Ios.call, size = 46.dp, bg = Tints.Red, iconScale = 0.52f, iconRotation = 135f) {
            Controls.endCall(context, c)
        }
        Spacer(Modifier.width(11.dp))
        RoundButton(Ios.call, pulse, size = 46.dp, bg = Tints.Green, iconScale = 0.52f) {
            Controls.answerCall(context, c)
        }
    }
}


/** Small notification indicator: text stays hidden until the user opens the card. */
@Composable
private fun MessageIcon(m: AppMessage, s: IslandSettings) {
    val h = activeHeight(s)
    val inbox by IslandBus.inbox.collectAsState()
    val count = if (LocalIslandPreview.current) m.history.size.coerceAtLeast(1)
        else retainedNotificationCount(m.key, inbox.map { it.key })
    CompactRow(h, compactGap(s), sideMax(s),
        left = { AppIcon(m.appIcon, h * 0.55f, Ios.chatbubble, Tints.Blue) },
        right = { Text(count.toString(), color = Color.White, fontSize = 15.sp, style = Digits,
            maxLines = 1, softWrap = false) },
    )
}
