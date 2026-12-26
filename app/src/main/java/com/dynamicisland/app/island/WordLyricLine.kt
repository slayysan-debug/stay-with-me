package com.dynamicisland.app.island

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
            rows.forEach { row ->
                Row(Modifier.padding(end = if (list[row.last()].space) (fontSize * 0.28f).dp else 0.dp)) {
                    row.forEach { i ->
                        Word(list[i], i == active, i < active, position, accent, fontSize, karaoke, rtl)
                    }
                }
            }
        }
    }
}

@Composable
private fun Word(
    token: Token, current: Boolean, sung: Boolean, position: () -> Long,
    accent: Color, fontSize: Float, karaoke: Boolean, rtl: Boolean,
) {
    val scale by animateFloatAsState(if (karaoke && current) 1.1f else 1f,
        spring(dampingRatio = 0.6f, stiffness = 500f), label = "wordScale")
    val style = TextStyle(fontSize = fontSize.sp, fontWeight = FontWeight.Bold.island,
        shadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 2f), 10f))
    val bright = lerp(Color.White, accent, 0.22f)
    Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
        Text(token.text, style = style,
            color = if (!karaoke || sung) bright else Color.White.copy(alpha = 0.5f))
        if (karaoke && current) Text(
            token.text,
            style = style.copy(shadow = Shadow(accent, Offset.Zero, 28f)),
            color = lerp(Color.White, accent, 0.55f),
            modifier = Modifier.drawWithContent {
                val part = ((position() - token.from).toFloat() / (token.to - token.from).coerceAtLeast(1L))
                    .coerceIn(0f, 1f)
                val glow = 16.dp.toPx()
                val edge = size.width * part
                if (part > 0f) clipRect(
                    left = if (!rtl) -glow else if (part >= 1f) -glow else size.width - edge,
                    top = -glow,
                    right = if (rtl) size.width + glow else if (part >= 1f) size.width + glow else edge,
                    bottom = size.height + glow,
                ) { this@drawWithContent.drawContent() }
            },
        )
    }
}
