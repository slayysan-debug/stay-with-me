package com.dynamicisland.app.island

import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dynamicisland.app.core.LyricWord

private class Token(val text: String, val from: Long, val to: Long, val space: Boolean)

/** Real word timings when the source has them; otherwise an estimate weighted by word length. */
private fun tokens(text: String, words: List<LyricWord>, startMs: Long, endMs: Long): List<Token> {
    if (words.isNotEmpty()) return words.mapIndexed { i, w ->
        val next = words.getOrNull(i + 1)?.timeMs ?: endMs
        val to = if (w.durationMs > 0) w.timeMs + w.durationMs else next
        Token(w.text.trim(), w.timeMs, to.coerceAtLeast(w.timeMs + 1), w.space)
    }
    val parts = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val total = parts.sumOf { it.length + 1 }.coerceAtLeast(1)
    val natural = (text.length * 155L).coerceIn(1_200L, 6_000L)
    val span = (endMs - startMs).coerceIn(360L, natural)
    var used = 0
    return parts.map { part ->
        val from = startMs + span * used / total
        used += part.length + 1
        Token(part, from, startMs + span * used / total, true)
    }
}

/** Keeps syllables of one word on the same row; CJK characters may wrap anywhere. */
private fun groups(tokens: List<Token>): List<List<Int>> {
    val out = ArrayList<List<Int>>()
    var group = ArrayList<Int>()
    tokens.forEachIndexed { i, t ->
        group.add(i)
        if (t.space || t.text.any { it.code in 0x2E80..0x9FFF }) {
            out.add(group)
            group = ArrayList()
        }
    }
    if (group.isNotEmpty()) out.add(group)
    return out
}

private fun isRtl(text: String): Boolean {
    val first = text.firstOrNull { it.isLetter() } ?: return false
    val direction = Character.getDirectionality(first)
    return direction == Character.DIRECTIONALITY_RIGHT_TO_LEFT ||
        direction == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WordLyricLine(
    text: String,
    words: List<LyricWord>,
    startMs: Long,
    endMs: Long,
    position: () -> Long,
    accent: Color,
    fontSize: Float,
    karaoke: Boolean,
    wordStyle: Int,
    colorStyle: Int,
    motion: Boolean,
) {
    val list = remember(text, words, startMs, endMs) { tokens(text, words, startMs, endMs) }
    val rows = remember(list) { groups(list) }
    // Recomposes only when the current word changes; the fill itself happens in the draw phase.
    val active by remember(list, position) {
        derivedStateOf { val now = position(); list.indexOfLast { now >= it.from } }
    }
    val rtl = remember(text) { isRtl(text) }
    CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        FlowRow(horizontalArrangement = Arrangement.Center) {
            if (karaoke && words.isEmpty()) Text("\u2248 ", color = Color.White.copy(alpha = 0.4f), fontSize = (fontSize * 0.6f).sp)
            rows.forEach { row ->
                Row(Modifier.padding(end = if (list[row.last()].space) (fontSize * 0.28f).dp else 0.dp)) {
                    row.forEach { i ->
                        Word(list[i], i, i == active, i < active, position, wordColor(colorStyle, accent, i),
                            fontSize, karaoke, wordStyle, motion, rtl)
                    }
                }
            }
        }
    }
}

private fun wordColor(style: Int, accent: Color, index: Int): Color = when (style) {
    1 -> Color.White
    2 -> Color(0xFFFFD54F)
    3 -> Color(0xFFFF4FA3)
    4 -> Color(0xFF4DE8FF)
    5 -> Color.hsv((index * 47f) % 360f, 0.6f, 1f)
    else -> lerp(accent, Color.White, 0.25f)
}

/** Styles: 0 Glow, 1 Pop, 2 Lift, 3 Pill, 4 Fill. */
@Composable
private fun Word(
    token: Token, index: Int, current: Boolean, sung: Boolean, position: () -> Long, tint: Color,
    fontSize: Float, karaoke: Boolean, style: Int, motion: Boolean, rtl: Boolean,
) {
    val on = karaoke && current
    val active by animateFloatAsState(
        if (on) 1f else 0f,
        if (!motion) snap() else spring(dampingRatio = if (style == 1 || style == 2) 0.45f else 0.8f, stiffness = 550f),
        label = "wordActive",
    )
    // Words of a new line arrive one after another.
    val enter = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) {
        delay((index * 45L).coerceAtMost(500L))
        enter.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 420f))
    }
    val glow = active.coerceIn(0f, 1f)
    val shadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 2f), 10f)
    val textStyle = TextStyle(fontSize = fontSize.sp, fontWeight = FontWeight.Bold.island, shadow = shadow)
    val base = when {
        !karaoke -> Color.White
        style == 4 -> if (sung) tint else Color.White.copy(alpha = 0.55f)
        current -> if (style == 3) Color.Black else lerp(Color.White, tint, 0.7f)
        sung -> lerp(Color.White, tint, 0.25f)
        else -> Color.White.copy(alpha = 0.5f)
    }
    Box(
        Modifier
            .graphicsLayer {
                alpha = enter.value.coerceIn(0f, 1f)
                translationY = (1f - enter.value) * 14.dp.toPx() - (if (style == 2) 8.dp.toPx() * active else 0f)
                val grow = 1f + active * when (style) { 1 -> 0.28f; 3, 4 -> 0.04f; else -> 0.08f }
                scaleX = grow
                scaleY = grow
            }
            .drawBehind {
                if (glow <= 0.01f) return@drawBehind
                if (style == 3) {
                    val x = 5.dp.toPx()
                    drawRoundRect(tint.copy(alpha = glow), Offset(-x, 0f), Size(size.width + 2 * x, size.height),
                        CornerRadius(10.dp.toPx()))
                } else if (style == 0) {
                    val r = size.height * 0.9f
                    scale((size.width + r) / (2f * r), 1f) {
                        drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = 0.75f * glow), Color.Transparent),
                            center, r), r, center)
                    }
                }
            },
    ) {
        Text(token.text, color = base,
            style = if (on && style == 3) textStyle.copy(shadow = null) else textStyle)
        // Fill: the colour sweeps across the word for exactly as long as it is sung.
        if (on && style == 4) Text(token.text, color = tint, style = textStyle,
            modifier = Modifier.drawWithContent {
                val part = ((position() - token.from).toFloat() / (token.to - token.from).coerceAtLeast(1L))
                    .coerceIn(0f, 1f)
                clipRect(left = if (rtl) size.width * (1f - part) else 0f,
                    right = if (rtl) size.width else size.width * part) { this@drawWithContent.drawContent() }
            })
    }
}
