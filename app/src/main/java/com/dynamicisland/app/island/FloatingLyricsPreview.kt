package com.dynamicisland.app.island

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
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Black.copy(alpha = 0.62f))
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
                .padding(horizontal = 20.dp, vertical = 10.dp),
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
                        else (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInVertically(spring(dampingRatio = 0.85f, stiffness = 420f)) { it / 3 }) togetherWith
                            (fadeOut(tween(160)) + slideOutVertically(tween(200)) { -it / 3 })
                    },
                    label = "floatingLyricLine",
                ) { index ->
                    val line = matched.lines.getOrNull(index)
                    val start = line?.timeMs ?: 0L
                    val end = matched.lines.getOrNull(index + 1)?.timeMs ?: (start + 4_000L)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        SweepLine(
                            text = line?.text?.trim().orEmpty().ifBlank { "• • •" },
                            words = line?.words.orEmpty(),
                            startMs = start,
                            endMs = end,
                            position = position,
                            accent = accent,
                            fontSize = fontSize,
                            karaoke = s.lyricsKaraoke,
                        )
                        val next = matched.lines.getOrNull(index + 1)?.text?.trim().orEmpty()
                        if (s.lyricsNextLine && next.isNotEmpty()) {
                            Text(
                                next,
                                color = Color.White.copy(alpha = 0.45f),
                                fontSize = (fontSize * 0.7f).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val LEAD_MS = 120L

@Composable
private fun LyricPlain(text: String, size: Float) {
    Text(text, color = Color.White, fontSize = size.sp, fontWeight = FontWeight.SemiBold.island,
        textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

/** Dim text with a bright copy on top, revealed by a clip that moves in the draw phase only. */
@Composable
private fun SweepLine(
    text: String,
    words: List<LyricWord>,
    startMs: Long,
    endMs: Long,
    position: () -> Long,
    accent: Color,
    fontSize: Float,
    karaoke: Boolean,
) {
    var layout by remember(text, fontSize) { mutableStateOf<TextLayoutResult?>(null) }
    val style = TextStyle(fontSize = fontSize.sp, fontWeight = FontWeight.Bold.island, textAlign = TextAlign.Center)
    val bright = lerp(Color.White, accent, 0.22f)
    Box {
        Text(text, style = style, color = if (karaoke) Color.White.copy(alpha = 0.34f) else bright,
            onTextLayout = { layout = it })
        if (karaoke) Text(
            text,
            style = style,
            color = bright,
            modifier = Modifier.drawWithContent {
                val result = layout ?: return@drawWithContent
                val chars = sungChars(text, words, startMs, endMs, position())
                val whole = chars.toInt().coerceIn(0, text.length)
                for (line in 0 until result.lineCount) {
                    val from = result.getLineStart(line)
                    val to = result.getLineEnd(line)
                    if (whole < from) break
                    val rtl = result.getParagraphDirection(from) == ResolvedTextDirection.Rtl
                    val edge = if (whole >= to) {
                        if (rtl) result.getLineLeft(line) else result.getLineRight(line)
                    } else {
                        val at = result.getHorizontalPosition(whole, true)
                        val after = result.getHorizontalPosition((whole + 1).coerceAtMost(to), true)
                        at + (after - at) * (chars - whole)
                    }
                    val left = if (rtl) edge else result.getLineLeft(line)
                    val right = if (rtl) result.getLineRight(line) else edge
                    if (right > left) clipRect(left = left, top = result.getLineTop(line),
                        right = right, bottom = result.getLineBottom(line)) { this@drawWithContent.drawContent() }
                }
            },
        )
    }
}

/** How many characters have been sung, with a fractional part for a smooth edge. */
private fun sungChars(text: String, words: List<LyricWord>, startMs: Long, endMs: Long, now: Long): Float {
    if (words.isEmpty()) {
        val natural = (text.length * 155L).coerceIn(1_200L, 6_000L)
        val span = (endMs - startMs).coerceIn(360L, natural)
        return text.length * ((now - startMs).toFloat() / span).coerceIn(0f, 1f)
    }
    var offset = 0
    for (i in words.indices) {
        val word = words[i].text.trim()
        val at = text.indexOf(word, offset).takeIf { it >= 0 } ?: offset
        val from = words[i].timeMs
        val to = words.getOrNull(i + 1)?.timeMs ?: endMs
        if (now < from) return at.toFloat()
        if (now < to) return at + word.length * ((now - from).toFloat() / (to - from).coerceAtLeast(1L))
        offset = (at + word.length).coerceAtMost(text.length)
    }
    return text.length.toFloat()
}
