#!/usr/bin/env bash
# Run from the root of the stay-with-me repo:  bash patch.sh
python3 - <<'PYEOF'
import re, sys, pathlib

BASE = pathlib.Path("app/src/main/java/com/dynamicisland/app")
if not BASE.is_dir():
    sys.exit("Run this from the repo root (the folder with settings.gradle.kts).")

files, errors = {}, []

def load(rel):
    if rel not in files:
        files[rel] = (BASE / rel).read_text(encoding="utf-8")
    return files[rel]

def sub(rel, old, new, count=1):
    text = load(rel)
    if text.count(old) != count:
        errors.append(f"{rel}: expected {count}x, found {text.count(old)}x -> {old.strip()[:70]!r}")
        return
    files[rel] = text.replace(old, new)

# ---------- 1. Word timing model + parsers ----------
sub("core/Models.kt",
    "data class LyricWord(val timeMs: Long, val text: String)",
    "data class LyricWord(val timeMs: Long, val text: String, val durationMs: Long = 0, val space: Boolean = true)")

R = "lyrics/LyricsRepo.kt"
sub(R, "import com.dynamicisland.app.core.LyricLine\n",
       "import com.dynamicisland.app.core.LyricLine\nimport com.dynamicisland.app.core.LyricWord\n")

sub(R, """            val found = attempt({ failed = true }) {
                lrclib(""", """            val lineSynced = attempt({ failed = true }) {
                lrclib(""")

sub(R, """            }
                ?: attempt({ failed = true }) {
                    lookupContext.ensureActive()
                    netease(t, mainArtist, durationMs)
                }
                ?: plain?.let""", """            }
            // Prefer real word timings: ask NetEase too when LRCLIB only has line timings.
            val other = if (lineSynced?.lines?.any { it.words.isNotEmpty() } == true) null
                else attempt({ failed = true }) {
                    lookupContext.ensureActive()
                    netease(t, mainArtist, durationMs)
                }
            val found = other?.takeIf { o -> o.lines.any { it.words.isNotEmpty() } }
                ?: lineSynced
                ?: other
                ?: plain?.let""")

sub(R, """        val wanted = norm(title)
        for (i""", """        val wanted = norm(title)
        var lineOnly: FoundLyrics? = null
        var tried = 0
        for (i""")

start = "            val lyric = get(\"https://music.163.com/api/song/lyric?id="
text = load(R)
a = text.find(start)
end_mark = "if (lines.size >= 4) return FoundLyrics(lines, true)\n        }\n        return null\n    }\n"
b = text.find(end_mark, a)
if a < 0 or b < 0:
    errors.append(f"{R}: NetEase lyric block not found")
else:
    new = """            val id = song.optLong("id")
            val lyric = get("https://music.163.com/api/song/lyric?id=$id&lv=1&kv=1&tv=-1&yv=1", netease = true)
                ?: continue
            val json = JSONObject(lyric)
            var words = parseYrc(json.optJSONObject("yrc")?.optString("lyric").orEmpty())
            if (words.isEmpty()) {
                words = runCatching {
                    get("https://music.163.com/api/song/lyric/v1?id=$id&lv=-1&kv=-1&tv=-1&yv=-1", netease = true)
                        ?.let { parseYrc(JSONObject(it).optJSONObject("yrc")?.optString("lyric").orEmpty()) }
                }.getOrNull().orEmpty()
            }
            if (words.size >= 4) return FoundLyrics(words, true)
            val lines = parse(json.optJSONObject("lrc")?.optString("lyric").orEmpty()).filterNot { isCredit(it.text) }
            if (lines.size >= 4 && lineOnly == null) lineOnly = FoundLyrics(lines, true)
            if (++tried >= 3) break
        }
        return lineOnly
    }

    private val yrcLine = Regex(\"\"\"^\\[(\\d+),(\\d+)](.*)$\"\"\")
    private val yrcWord = Regex(\"\"\"\\((\\d+),(\\d+),-?\\d+\\)\"\"\")

    /** NetEase word-by-word format: [lineStart,lineDuration](wordStart,wordDuration,0)word... */
    private fun parseYrc(yrc: String): List<LyricLine> = yrc.lineSequence().mapNotNull { raw ->
        val line = yrcLine.find(raw.trim()) ?: return@mapNotNull null
        val body = line.groupValues[3]
        val tags = yrcWord.findAll(body).toList()
        val words = tags.mapIndexedNotNull { i, tag ->
            val end = tags.getOrNull(i + 1)?.range?.first ?: body.length
            val chunk = body.substring(tag.range.last + 1, end)
            if (chunk.isBlank()) null else LyricWord(
                tag.groupValues[1].toLong(), chunk.trim(), tag.groupValues[2].toLong(),
                space = chunk.last().isWhitespace(),
            )
        }
        val text = words.joinToString("") { it.text + if (it.space) " " else "" }.trim()
        if (text.isEmpty() || isCredit(text) || '\\uFF1A' in text) null
        else LyricLine(line.groupValues[1].toLong(), text, words)
    }.sortedBy { it.timeMs }.toList()
"""
    files[R] = text[:a] + new + text[b + len(end_mark):]

# ---------- 2. Live lyrics: no background, no next line, word highlight + glow ----------
F = "island/FloatingLyricsPreview.kt"
sub(F, """                .clip(RoundedCornerShape(24.dp))
                .background(Color.Black.copy(alpha = 0.62f))
""", "")

text = load(F)
a = text.find("                    Column(horizontalAlignment = Alignment.CenterHorizontally) {\n                        SweepLine(")
b = text.find("private const val LEAD_MS")
c = text.find("@Composable\nprivate fun LyricPlain")
d = text.find("/** Dim text with a bright copy on top")
tail_start = text.find("                }\n            }\n        }\n    }\n}\n", a)
if min(a, b, c, d, tail_start) < 0:
    errors.append(f"{F}: live lyrics block not found")
else:
    call = """                    WordLyricLine(
                        text = line?.text?.trim().orEmpty().ifBlank { "\u2022 \u2022 \u2022" },
                        words = line?.words.orEmpty(),
                        startMs = start,
                        endMs = end,
                        position = position,
                        accent = accent,
                        fontSize = fontSize,
                        karaoke = s.lyricsKaraoke,
                    )
"""
    files[F] = text[:a] + call + text[tail_start:d].replace(
        "textAlign = TextAlign.Center, maxLines = 2",
        "textAlign = TextAlign.Center,\n        style = TextStyle(shadow = Shadow(Color.Black, blurRadius = 10f)), maxLines = 2")
    files[F] = files[F].replace("import androidx.compose.ui.text.TextStyle\n",
        "import androidx.compose.ui.text.TextStyle\nimport androidx.compose.ui.graphics.Shadow\n").rstrip() + "\n"

WORD_FILE = """package com.dynamicisland.app.island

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
    val parts = text.split(Regex("\\\\s+")).filter { it.isNotEmpty() }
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
"""

S = "ui/screens/LyricsScreen.kt"
sub(S, """                GroupToggle(Pos.Middle, Icons.Rounded.LibraryMusic, tr("Show next line"),
                    tr("Preview the coming line under the current one"), s.lyricsNextLine, color = Tile.Pink,
                ) { value -> SettingsRepo.update { copy(lyricsNextLine = value) } }
""", "")

# ---------- 3. Capsule moves freely in every direction ----------
O = "island/IslandOverlay.kt"
sub(O, """                val dragLimit = 64.dp.toPx()
                val velocity""", """                val dragLimit = 64.dp.toPx()
                val freeLimit = 170.dp.toPx()
                val velocity""")
sub(O, """                    val d = abs(v).coerceAtMost(dragLimit * 0.9f)
                    return kotlin.math.sign(v) * (d / (1f - d / dragLimit)) / 0.56f""",
"""                    val limit = if (isExpanded) dragLimit else freeLimit
                    val d = abs(v).coerceAtMost(limit * 0.9f)
                    return kotlin.math.sign(v) * (d / (1f - d / limit)) / (if (isExpanded) 0.56f else 0.9f)""")
sub(O, """                        } else if (horizontalLocked) {
                            dragOffsetX = rubberBand(dx * 0.56f, dragLimit)
                            dragOffsetY = rubberBand(dy * 0.10f, dragLimit * 0.30f)
                        } else {
                            dragOffsetX = 0f
                            dragOffsetY = 0f
                        }""", """                        } else if (!dragExpanded) {
                            dragOffsetX = rubberBand(dx * 0.9f, freeLimit)
                            dragOffsetY = rubberBand(dy * 0.9f, freeLimit)
                        } else {
                            dragOffsetX = 0f
                            dragOffsetY = 0f
                        }""")

# ---------- 4. Swipe to expand inside apps ----------
sub(O, "val expandThreshold = 16.dp.toPx()", "val expandThreshold = 6.dp.toPx()")
sub(O, """                    onDragCancel = { settle(0f, 0f) },
                    onDrag""", """                    onDragCancel = {
                        settle(0f, 0f)
                        // Apps can take over a swipe from the top edge and cancel it: still honour a downward pull.
                        val act = current
                        if (!isExpanded && !dragExpanded && !horizontalLocked && settings.swipeExpand &&
                            !act.transient && (act !is Act.Idle || settings.idleExpand) &&
                            dy > 0f && dy > abs(dx) * 1.2f) {
                            dragExpanded = true
                            haptic()
                            Controls.expand(act.expansionTarget)
                        }
                    },
                    onDrag""")

sub("service/IslandService.kt", """    private val origin = IntArray(2)

    override fun dispatchTouchEvent""", """    private val origin = IntArray(2)

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        // Ask Android not to claim gestures that start on the capsule.
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            systemGestureExclusionRects = listOf(android.graphics.Rect(0, 0, width, height))
        }
    }

    override fun dispatchTouchEvent""")

# ---------- 5. Animations when swiping between capsules ----------
sub(O, """    val slide = spring<IntOffset>(dampingRatio = 0.82f, stiffness = 420f)
    return (slideInHorizontally(slide) { -sign * it / 2 } + fadeIn(tween(200, easing = LinearOutSlowInEasing)) +
        scaleIn(spring(dampingRatio = 0.82f, stiffness = 420f), initialScale = 0.9f)) togetherWith
        (slideOutHorizontally(slide) { sign * it / 2 } + fadeOut(tween(140)) + scaleOut(tween(200), targetScale = 0.9f))""",
"""    val slide = spring<IntOffset>(dampingRatio = 0.8f, stiffness = 260f)
    return (slideInHorizontally(slide) { -sign * it } + fadeIn(tween(320, easing = LinearOutSlowInEasing)) +
        scaleIn(tween(320), initialScale = 0.6f)) togetherWith
        (slideOutHorizontally(slide) { sign * it } + fadeOut(tween(260)) + scaleOut(tween(300), targetScale = 0.6f))""")

sub(O, """                val change = when {
                    s.expandStyle == ExpandStyle.INSTANT ->""", """                val change = when {
                    !initialState.expanded && !targetState.expanded && activitySwipeDirection != 0 &&
                        initialState.activityId != targetState.activityId -> compactSwipeChange(s, activitySwipeDirection)
                    s.expandStyle == ExpandStyle.INSTANT ->""")

sub(O, """                IslandTextTheme(s) {
                    BubbleContent(act, s, diameter)""", """                IslandTextTheme(s) {
                    AnimatedContent(
                        targetState = act,
                        contentKey = { it.id },
                        transitionSpec = {
                            (scaleIn(tween(280), initialScale = 0.3f) + fadeIn(tween(280))) togetherWith
                                (scaleOut(tween(220), targetScale = 0.3f) + fadeOut(tween(220)))
                        },
                        label = "bubbleSwap",
                    ) { shown -> BubbleContent(shown, s, diameter) }""")

if errors:
    print("Nothing was changed. Problems:")
    print("\n".join(" - " + e for e in errors))
    sys.exit(1)

for rel, text in files.items():
    (BASE / rel).write_text(text, encoding="utf-8")
(BASE / "island/WordLyricLine.kt").write_text(WORD_FILE, encoding="utf-8")
print(f"Done: {len(files)} files edited, 1 file added.")
PYEOF
