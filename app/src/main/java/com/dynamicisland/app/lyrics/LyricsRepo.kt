package com.dynamicisland.app.lyrics

import com.dynamicisland.app.core.LyricLine
import com.dynamicisland.app.core.LyricWord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.net.URI
import java.io.IOException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import com.dynamicisland.app.security.openTrustedHttps
import com.dynamicisland.app.security.readUtf8Bounded
import kotlin.math.abs

data class FoundLyrics(val lines: List<LyricLine>, val synced: Boolean)

object LyricsRepo {
    private const val UA = "DynamicIslandAndroid/1.2"

    private val cache = LyricsCache()
    private val backoff = LyricsProviderBackoff()

    private val noise = Regex(
        """\s*[(\[][^)\]]*(official|video|lyric|audio|clip|visuali[sz]er|hd|4k|mv|prod\.?)[^)\]]*[)\]]""",
        RegexOption.IGNORE_CASE,
    )
    private val feat = Regex("""\s*[(\[]?\s*(feat\.?|ft\.?)\s.*$""", RegexOption.IGNORE_CASE)

    private fun lookup(title: String, artist: String, album: String?, durationMs: Long): Triple<String, String, String> {
        var t = title
        var a = artist
        if (a.isBlank() && " - " in t) {
            a = t.substringBefore(" - ").trim()
            t = t.substringAfter(" - ").trim()
        }
        t = t.replace(noise, "").replace(feat, "").trim()
        val mainArtist = a.split(",", "&", " x ", " feat", " ft.").first().trim()
        return Triple(t, mainArtist, LyricTiming.identity(t, mainArtist, album, durationMs))
    }

    internal fun cached(title: String, artist: String, album: String?, durationMs: Long): LyricsCache.Entry? =
        cache.get(lookup(title, artist, album, durationMs).third)

    suspend fun find(title: String, artist: String, album: String?, durationMs: Long, refreshUnsynced: Boolean = false): FoundLyrics? =
        withContext(Dispatchers.IO) {
            val lookupContext = currentCoroutineContext()
            lookupContext.ensureActive()
            val (t, mainArtist, key) = lookup(title, artist, album, durationMs)
            cache.get(key, refreshUnsynced)?.let { return@withContext it.lyrics }

            var failed = false
            var plain: String? = null
            val lineSynced = attempt({ failed = true }) {
                lrclib(t, mainArtist, album, durationMs,
                    onPlain = { plain = plain ?: it }, onError = { failed = true },
                    checkActive = { lookupContext.ensureActive() })
            }
            // Keep LRCLIB's line times; borrow only the word times from KuGou or NetEase.
            var found = lineSynced
            fun hasWords(l: FoundLyrics?) = l?.lines?.any { it.words.isNotEmpty() } == true
            for (source in listOf<() -> FoundLyrics?>({ kugou(t, mainArtist, durationMs) }, { netease(t, mainArtist, durationMs) })) {
                if (hasWords(found)) break
                lookupContext.ensureActive()
                val other = attempt({ failed = true }) { source() } ?: continue
                val base = found
                found = when {
                    base == null -> other
                    hasWords(other) -> FoundLyrics(graftWords(base.lines, other.lines), true)
                    else -> base
                }
            }
            found = found
                ?: plain?.let { FoundLyrics(LyricTiming.plain(it), synced = false) }
            currentCoroutineContext().ensureActive()
            if (found?.synced == true || !failed) cache.put(key, found)
            found
        }

    private inline fun attempt(onError: () -> Unit, stopOnBackoff: Boolean = false, block: () -> FoundLyrics?): FoundLyrics? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ProviderBackoffException) {
            if (stopOnBackoff) throw e
            onError()
            null
        } catch (e: Exception) {
            onError()
            null
        }

    // LRCLIB

    private fun lrclib(
        title: String, artist: String, album: String?, durationMs: Long,
        onPlain: (String) -> Unit, onError: () -> Unit, checkActive: () -> Unit,
    ): FoundLyrics? {
        if (title.isBlank()) return null
        if (artist.isNotBlank() && durationMs > 0) {
            val params = buildMap {
                put("track_name", title)
                put("artist_name", artist)
                if (!album.isNullOrBlank()) put("album_name", album)
                put("duration", (durationMs / 1000).toString())
            }
            attempt(onError, stopOnBackoff = true) {
                checkActive()
                val body = get("https://lrclib.net/api/get?" + encode(params)) ?: return@attempt null
                val o = JSONObject(body)
                val lines = synced(o)?.let(::parse)?.takeIf { it.any { line -> line.text.isNotBlank() } }
                if (lines != null) FoundLyrics(lines, true) else {
                    plainOf(o)?.let(onPlain)
                    null
                }
            }?.let { return it }
        }
        val byFields = buildMap {
            put("track_name", title)
            if (artist.isNotBlank()) put("artist_name", artist)
        }
        attempt(onError, stopOnBackoff = true) {
            checkActive()
            pickLrclib(get("https://lrclib.net/api/search?" + encode(byFields)), title, artist, album, durationMs, onPlain)
        }?.let { return it }
        val q = mapOf("q" to "$artist $title".trim())
        return attempt(onError, stopOnBackoff = true) {
            checkActive()
            pickLrclib(get("https://lrclib.net/api/search?" + encode(q)), title, artist, album, durationMs, onPlain)
        }
    }

    private fun pickLrclib(body: String?, title: String, artist: String, album: String?, durationMs: Long, onPlain: (String) -> Unit): FoundLyrics? {
        body ?: return null
        val arr = JSONArray(body)
        var best: String? = null
        var bestScore = Double.MAX_VALUE
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (!LyricTiming.matchesTitle(title, o.optString("trackName"))) continue
            if (artist.isNotBlank() && !LyricTiming.normalized(o.optString("artistName")).contains(LyricTiming.normalized(artist))) continue
            val diff = if (durationMs > 0) abs(o.optDouble("duration", 0.0) - durationMs / 1000.0) else 0.0
            if (diff > MAX_DIFF_S) continue
            val lrc = synced(o)
            if (lrc == null) {
                plainOf(o)?.let(onPlain)
                continue
            }
            val albumPenalty = if (!album.isNullOrBlank() && LyricTiming.normalized(album) != LyricTiming.normalized(o.optString("albumName"))) 4.0 else 0.0
            val score = diff + albumPenalty
            if (score < bestScore) {
                best = lrc
                bestScore = score
            }
        }
        return best?.let { parse(it) }?.takeIf { it.any { line -> line.text.isNotBlank() } }?.let { FoundLyrics(it, true) }
    }

    private fun synced(o: JSONObject): String? =
        if (o.isNull("syncedLyrics")) null else o.optString("syncedLyrics").takeIf { it.isNotBlank() }

    private fun plainOf(o: JSONObject): String? =
        if (o.isNull("plainLyrics")) null else o.optString("plainLyrics").takeIf { it.isNotBlank() }

    // NetEase

    private fun netease(title: String, artist: String, durationMs: Long): FoundLyrics? {
        if (title.isBlank()) return null
        val q = URLEncoder.encode("$artist $title".trim(), "UTF-8")
        val body = get("https://music.163.com/api/search/get?s=$q&type=1&limit=10", netease = true) ?: return null
        val songs = JSONObject(body).optJSONObject("result")?.optJSONArray("songs") ?: return null
        val wanted = norm(title)
        var lineOnly: FoundLyrics? = null
        var tried = 0
        for (i in 0 until songs.length()) {
            val song = songs.optJSONObject(i) ?: continue
            val name = norm(song.optString("name"))
            if (name.isEmpty() || name != wanted) continue
            val artists = song.optJSONArray("artists")
            if (artist.isNotBlank() && (artists == null || (0 until artists.length()).none {
                    norm(artists.optJSONObject(it)?.optString("name").orEmpty()).contains(norm(artist))
                })) continue
            val dur = song.optLong("duration", 0)
            if (durationMs > 0 && dur > 0 && abs(dur - durationMs) > MAX_DIFF_S * 1000) continue
            val id = song.optLong("id")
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

    private fun graftWords(base: List<LyricLine>, timed: List<LyricLine>): List<LyricLine> {
        val all = timed.flatMap { source ->
            val out = ArrayList<LyricWord>()
            for (w in source.words) {
                val last = out.lastOrNull()
                if (last != null && !last.space) out[out.lastIndex] = LyricWord(last.timeMs, last.text + w.text,
                    w.timeMs + w.durationMs - last.timeMs, w.space)
                else out.add(w)
            }
            out
        }
        var shift = 0L
        return base.mapIndexed { index, line ->
            val parts = line.text.split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (parts.isEmpty() || line.words.isNotEmpty()) return@mapIndexed line
            val end = base.getOrNull(index + 1)?.timeMs ?: (line.timeMs + 8000)
            val near = all.filter { it.timeMs in (line.timeMs - 4000)..(end + 4000) }
            val a = parts.map { LyricTiming.normalized(it) }
            val b = near.map { LyricTiming.normalized(it.text) }
            val n = Array(a.size + 1) { IntArray(b.size + 1) }
            for (i in a.indices.reversed()) for (j in b.indices.reversed()) {
                n[i][j] = if (a[i] == b[j]) n[i + 1][j + 1] + 1 else maxOf(n[i + 1][j], n[i][j + 1])
            }
            if (n[0][0] * 2 < parts.size) return@mapIndexed line
            val hit = arrayOfNulls<LyricWord>(a.size)
            var i = 0
            var j = 0
            while (i < a.size && j < b.size) {
                if (a[i] == b[j]) hit[i++] = near[j++]
                else if (n[i + 1][j] >= n[i][j + 1]) i++
                else j++
            }
            hit[0]?.let { shift = line.timeMs - it.timeMs }
            val starts = LongArray(a.size) { x -> hit[x]?.let { (it.timeMs + shift).coerceAtLeast(line.timeMs) } ?: -1L }
            if (starts[0] < 0) starts[0] = line.timeMs
            var k = 1
            while (k < a.size) {
                if (starts[k] >= 0) { k++; continue }
                var m = k
                while (m < a.size && starts[m] < 0) m++
                val from = starts[k - 1]
                val to = if (m < a.size) starts[m] else maxOf(from, minOf(end, from + 600L * (m - k + 1)))
                for (x in k until m) starts[x] = from + (to - from) * (x - k + 1) / (m - k + 1)
                k = m
            }
            line.copy(words = parts.mapIndexed { x, part -> LyricWord(starts[x], part, hit[x]?.durationMs ?: 0L) })
        }
    }

    private val krcWord = Regex("""<(\d+),(\d+),-?\d+>""")

    private fun kugou(title: String, artist: String, durationMs: Long): FoundLyrics? {
        if (title.isBlank()) return null
        val q = URLEncoder.encode("$artist - $title", "UTF-8").replace("+", "%20")
        val search = get("https://lyrics.kugou.com/search?ver=1&man=yes&client=pc&keyword=$q&duration=$durationMs&hash=") ?: return null
        val list = JSONObject(search).optJSONArray("candidates") ?: return null
        val key = intArrayOf(64, 71, 97, 119, 94, 50, 116, 71, 81, 54, 49, 45, 206, 210, 110, 105)
        for (i in 0 until minOf(list.length(), 4)) {
            val c = list.optJSONObject(i) ?: continue
            if (durationMs > 0 && abs(c.optLong("duration") - durationMs) > 4000) continue
            if (!norm(c.optString("song")).contains(norm(title)) || !norm(c.optString("singer")).contains(norm(artist))) continue
            val body = get("https://lyrics.kugou.com/download?ver=1&client=pc&id=${c.optString("id")}" +
                "&accesskey=${c.optString("accesskey")}&fmt=krc&charset=utf8") ?: continue
            val bytes = android.util.Base64.decode(JSONObject(body).optString("content"), android.util.Base64.DEFAULT)
            if (bytes.size < 5 || bytes[0] != 'k'.code.toByte()) continue
            val packed = ByteArray(bytes.size - 4) { (bytes[it + 4].toInt() xor key[it % 16]).toByte() }
            val krc = java.util.zip.InflaterInputStream(packed.inputStream()).use { it.readUtf8Bounded(2_000_000) }
            val lines = krc.lineSequence().mapNotNull { raw ->
                val line = yrcLine.find(raw.trim()) ?: return@mapNotNull null
                val start = line.groupValues[1].toLong()
                val rest = line.groupValues[3]
                val tags = krcWord.findAll(rest).toList()
                val words = tags.mapIndexedNotNull { n, tag ->
                    val chunk = rest.substring(tag.range.last + 1, tags.getOrNull(n + 1)?.range?.first ?: rest.length)
                    if (chunk.isBlank()) null else LyricWord(start + tag.groupValues[1].toLong(), chunk.trim(),
                        tag.groupValues[2].toLong(), space = chunk.last().isWhitespace())
                }
                val text = words.joinToString("") { it.text + if (it.space) " " else "" }.trim()
                if (text.isEmpty() || isCredit(text) || '\uFF1A' in text) null else LyricLine(start, text, words)
            }.toList()
            if (lines.size >= 4) return FoundLyrics(lines, true)
        }
        return null
    }

    private val yrcLine = Regex("""^\[(\d+),(\d+)](.*)$""")
    private val yrcWord = Regex("""\((\d+),(\d+),-?\d+\)""")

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
        if (text.isEmpty() || isCredit(text) || '\uFF1A' in text) null
        else LyricLine(line.groupValues[1].toLong(), text, words)
    }.sortedBy { it.timeMs }.toList()

    private val credit = Regex("""^(作词|作曲|编曲|制作人|lyrics|composer|producer|arranger)\s*[:：]""", RegexOption.IGNORE_CASE)
    private fun isCredit(text: String): Boolean = credit.containsMatchIn(text)

    private fun norm(s: String) = s.lowercase().replace(noise, "").filter { it.isLetterOrDigit() }


    private fun encode(params: Map<String, String>) =
        params.entries.joinToString("&") { (k, v) -> "$k=" + URLEncoder.encode(v, "UTF-8") }

    private fun get(url: String, netease: Boolean = false): String? {
        val provider = URI(url).host
        if (backoff.remainingMillis(provider) > 0) throw ProviderBackoffException()
        val headers = if (netease) mapOf("Referer" to "https://music.163.com",
            "User-Agent" to "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
        else mapOf("User-Agent" to UA)
        val c = openTrustedHttps(url, 6000, 8000, headers)
        return try {
            val status = c.responseCode
            val retryAfter = c.getHeaderField("Retry-After")
            if (status == 429 || (status != 200 && retryAfter != null)) {
                backoff.defer(provider, lyricsRetryAfterMillis(retryAfter))
                throw ProviderBackoffException()
            }
            if (status == 404) return null
            if (status != 200) error("HTTP $status")
            c.inputStream.use { it.readUtf8Bounded(2_000_000) }
        } finally {
            c.disconnect()
        }
    }

    fun parse(lrc: String): List<LyricLine> = LyricTiming.parse(lrc)

    private const val MAX_DIFF_S = 3.0

    private class ProviderBackoffException : IOException("Lyrics provider temporarily unavailable")
}

/** Synced recordings keep their existing LRU lifetime; incomplete results can be revalidated. */
internal class LyricsCache(private val nowMillis: () -> Long = { System.nanoTime() / 1_000_000 }) {
    internal data class Entry(val lyrics: FoundLyrics?, val storedAt: Long)
    private val entries = object : LinkedHashMap<String, Entry>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?) = size > 40
    }

    @Synchronized fun get(key: String, refreshUnsynced: Boolean = false): Entry? {
        val entry = entries[key] ?: return null
        if (entry.lyrics?.synced != true && (refreshUnsynced || nowMillis() - entry.storedAt >= 120_000)) {
            entries.remove(key)
            return null
        }
        return entry
    }

    @Synchronized fun put(key: String, lyrics: FoundLyrics?) {
        entries[key] = Entry(lyrics, nowMillis())
    }
}

/** Provider deadlines are shared across tracks, preventing a track change from bypassing 429. */
internal class LyricsProviderBackoff(private val nowMillis: () -> Long = { System.nanoTime() / 1_000_000 }) {
    private val deadlines = HashMap<String, Long>()

    @Synchronized fun remainingMillis(provider: String): Long {
        val deadline = deadlines[provider] ?: return 0
        val now = nowMillis()
        if (now >= deadline) {
            deadlines.remove(provider)
            return 0
        }
        return (deadline - now).takeIf { it >= 0 } ?: Long.MAX_VALUE
    }

    @Synchronized fun defer(provider: String, delayMillis: Long) {
        val now = nowMillis()
        val delay = delayMillis.coerceAtLeast(1_000)
        val deadline = if (now > Long.MAX_VALUE - delay) Long.MAX_VALUE else now + delay
        deadlines[provider] = maxOf(deadlines[provider] ?: Long.MIN_VALUE, deadline)
    }
}

internal fun lyricsRetryAfterMillis(value: String?, nowWallMillis: Long = System.currentTimeMillis()): Long {
    val header = value?.trim().orEmpty()
    header.toLongOrNull()?.takeIf { it >= 0 }?.let { return TimeUnit.SECONDS.toMillis(it).coerceAtLeast(1_000) }
    return runCatching {
        val date = ZonedDateTime.parse(header, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()
        (date - nowWallMillis).coerceAtLeast(1_000)
    }.getOrDefault(60_000)
}
