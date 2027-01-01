package com.dynamicisland.app.island

import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dynamicisland.app.core.IslandBus
import com.dynamicisland.app.core.LyricWord
import com.dynamicisland.app.core.Lyrics
import com.dynamicisland.app.core.LyricsStatus
import com.dynamicisland.app.core.MediaInfo
import com.dynamicisland.app.data.IslandSettings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextLayoutResult
import com.dynamicisland.app.core.tr

@Composable
internal fun FloatingLyricsPreview(
    media: MediaInfo,
    lyrics: Lyrics?,
    s: IslandSettings,
    onBounds: (Rect) -> Unit,
    onDismiss: () -> Unit,
) {
    // The clock is only read inside derivedStateOf and draw, so ticking never recomposes or remeasures text.
    val clock = rememberNowState(if (s.reduceEffects) 120 else 33, active = media.playing)
    val status by IslandBus.lyricsStatus.collectAsState()
    val latestDismiss by rememberUpdatedState(onDismiss)
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val matched = lyrics?.takeIf { it.key == media.key && it.lines.isNotEmpty() }
    val position = { media.positionAt(clock.value) + s.lyricsOffsetMs.toLong() + LEAD_MS }
    val lineIndex by remember(matched, media, s.lyricsOffsetMs) {
        derivedStateOf { if (matched != null && matched.synced) matched.indexAt(position()) else 0 }
    }
    val topInset = if (isLandscape) 8.dp else (statusBarHeight() + 8.dp).coerceAtLeast(cameraInset(s) + 4.dp)
    val accent = media.accent.takeUnless { it == Color.Unspecified } ?: Color(0xFFA8C5FF)
    val fontSize = (if (isLandscape) 17f else 20f) * s.lyricsSizePercent.coerceIn(70, 150) / 100f
    val animate = s.lyricsFadeEnabled && !s.reduceEffects

    Box(Modifier.fillMaxWidth().padding(top = topInset, start = 20.dp, end = 20.dp, bottom = 8.dp), Alignment.TopCenter) {
        // Only the visible card is touchable; the rest of the row passes through to the app underneath.
        Box(
            Modifier
                .widthIn(max = if (isLandscape) 560.dp else 420.dp)
                .onGloballyPositioned { onBounds(it.boundsInWindow()) }
                .pointerInput(Unit) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var moved = false
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            val delta = change.position - down.position
                            if (delta.getDistance() > slop) moved = true
                            if (!change.pressed) {
                                if (!moved || delta.y < -18.dp.toPx()) latestDismiss()
                                change.consume()
                                break
                            }
                            change.consume()
                        }
                    }
                }
                .animateContentSize(spring(dampingRatio = 0.85f, stiffness = 450f))
                .padding(horizontal = 28.dp, vertical = 18.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (matched == null) {
                val waiting = status?.first == media.key && status?.second == LyricsStatus.LOADING
                LyricPlain(if (waiting) tr("Looking for lyrics…") else tr("No lyrics found"), fontSize * 0.75f)
            } else if (!matched.synced) {
                LyricPlain(matched.lines.firstOrNull { it.text.isNotBlank() }?.text ?: media.title, fontSize * 0.85f)
            } else {
                AnimatedContent(
                    targetState = lineIndex,
                    contentAlignment = Alignment.TopCenter,
                    transitionSpec = {
                        if (!animate) EnterTransition.None togetherWith ExitTransition.None
                        else when (s.lyricsLineStyle) {
                            1 -> (fadeIn(tween(260)) + scaleIn(spring(dampingRatio = 0.65f, stiffness = 380f), initialScale = 0.6f)) togetherWith
                                (fadeOut(tween(180)) + scaleOut(tween(220), targetScale = 1.3f))
                            2 -> fadeIn(tween(350)) togetherWith fadeOut(tween(250))
                            3 -> (fadeIn(tween(200)) +
                                slideInVertically(spring(dampingRatio = 0.55f, stiffness = 320f)) { -it }) togetherWith
                                (fadeOut(tween(180)) + slideOutVertically(tween(220)) { it })
                            else -> (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                slideInVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) { it / 3 }) togetherWith
                                (fadeOut(tween(160)) + slideOutVertically(tween(200)) { -it / 3 })
                        }
                    },
                    label = "floatingLyricLine",
                ) { index ->
                    val line = matched.lines.getOrNull(index)
                    val start = line?.timeMs ?: 0L
                    val end = matched.lines.getOrNull(index + 1)?.timeMs ?: (start + 4_000L)
                    WordLyricLine(
                        text = line?.text?.trim().orEmpty().ifBlank { "• • •" },
                        words = line?.words.orEmpty(),
                        startMs = start,
                        endMs = end,
                        position = position,
                        accent = accent,
                        fontSize = fontSize,
                        karaoke = s.lyricsKaraoke,
                        wordStyle = s.lyricsWordStyle,
                        colorStyle = s.lyricsColorStyle,
                        motion = !s.reduceEffects,
                    )
                }
            }
        }
    }
}

private const val LEAD_MS = 120L

@Composable
private fun LyricPlain(text: String, size: Float) {
    Text(text, color = Color.White, fontSize = size.sp, fontWeight = FontWeight.SemiBold.island,
        textAlign = TextAlign.Center,
        style = TextStyle(shadow = Shadow(Color.Black, blurRadius = 10f)), maxLines = 2, overflow = TextOverflow.Ellipsis)
}
