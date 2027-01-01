package com.dynamicisland.app.service

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.dynamicisland.app.core.IslandBus
import com.dynamicisland.app.core.tr
import com.dynamicisland.app.core.trf
import com.dynamicisland.app.data.SettingsRepo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object PayScreenParser {
    private val spaces = Regex("[\\u00A0\\u202F\\u2007\\u2009]")

    private const val NUMBER = """\d{1,3}(?:[ .,]?\d{3})*(?:[.,]\d{1,2})?"""
    private const val CURRENCY = """₽|RUB|RUR|USD|EUR|GBP|KZT|UAH|BYN|CNY|TRY|INR|IDR|PHP|MYR|THB|VND|BRL|""" +
        """AMD|GEL|UZS|AZN|KGS|€|£|₸|₴|₹|₱|₩|¥|฿|₫|₺|\$"""
    private const val PREFIX = """[$€£₹₱₩¥฿₫₺₸]|R\$|Rp|RM|RUB|USD|EUR|INR|IDR|PHP|MYR|THB|KZT"""

    private val charge = Regex(
        """(?<![\p{L}\p{N}])[−–-]\s?(?:($NUMBER)\s?($CURRENCY)?|($PREFIX)\s?($NUMBER))""",
        RegexOption.IGNORE_CASE,
    )

    private val amount = Regex(
        """(?<![\d*])$NUMBER\s?(?:$CURRENCY)|(?<!\p{L})(?:$PREFIX)\s?$NUMBER""",
        RegexOption.IGNORE_CASE,
    )

    private val readyWords = Regex(
        "hold\\s+(\\S+\\s+){0,4}?(to|near|close to|against)\\s+(the\\s+)?(payment\\s+)?(terminal|reader)|tap\\s+(\\S+\\s+){0,3}?(to|on)\\s+(the\\s+)?(terminal|reader)|ready to pay",
        RegexOption.IGNORE_CASE,
    )

    private val paidWords = Regex(
        "payment successful|payment complete|payment approved|\\bpaid\\b|pembayaran berhasil|pago realizado|pagamento aprovado",
        RegexOption.IGNORE_CASE,
    )

    private val failureWords = Regex(
        "declined|failed|error|insufficient|unsuccess|try again",
        RegexOption.IGNORE_CASE,
    )

    fun charges(text: String): List<String> {
        val t = normalize(text)
        return charge.findAll(t).mapNotNull { m ->
            val (num, cur, preCur, preNum) = m.destructured
            when {
                preNum.isNotEmpty() -> "$preCur$preNum"
                cur.isNotEmpty() -> "$num ${cur.trimEnd('.')}"
                num.contains(',') || num.contains('.') -> num
                else -> null
            }
        }.toList()
    }

    fun normalize(text: String) = text.replace(spaces, " ")

    fun amount(text: String): String? = amount.find(normalize(text))?.value?.trim()

    internal fun isGooglePaymentCandidate(className: String): Boolean =
        className.startsWith("com.google.android.gms.tapandpay.", ignoreCase = true) &&
            !className.contains("password", ignoreCase = true) &&
            !className.contains("credential", ignoreCase = true)

    fun ready(text: String) = readyWords.containsMatchIn(normalize(text))

    fun paid(text: String) = paidWords.containsMatchIn(text) && !failureWords.containsMatchIn(text)

    fun failure(text: String) = failureWords.containsMatchIn(text)
}

class PayScreenReader(private val service: AccessibilityService, private val scope: CoroutineScope) {
    val active: Boolean get() = current != null

    private var current: String? = null
    private var since = 0L
    private var readyAt = 0L
    private var baseline: MutableSet<String>? = null
    private var done = false
    private var lastFresh: List<String>? = null
    private var lastScan = 0L
    private var scanJob: Job? = null
    private var stopJob: Job? = null

    fun onForeground(pkg: String, cls: String) {
        if (current != null && PayMonitor.overlay(pkg)) return
        if (pkg == current) {
            if (pkg == PayMonitor.GMS) return
            if (done && payWindow(cls)) {
                done = false
                readyAt = 0L
                baseline = null
                lastFresh = null
            }
            if (payWindow(cls)) markReady(pkg)
            schedule(150)
            return
        }
        stop()
        if (pkg == PayMonitor.GMS || !PayMonitor.isPayApp(service, pkg)) return
        start(pkg)
        if (payWindow(cls)) markReady(pkg)
    }

    fun onTapAndPay() {
        if (current != PayMonitor.GMS) {
            stop()
            start(PayMonitor.GMS)
        }
        if (current != PayMonitor.GMS) return
        schedule(150)
        stopJob?.cancel()
        stopJob = scope.launch {
            delay(60_000)
            if (current == PayMonitor.GMS) stop()
        }
    }

    fun onContentChanged(event: AccessibilityEvent) {
        if (event.packageName?.toString() != current) return
        schedule(if (readyAt != 0L) 150 else 400)
    }

    fun pauseScan() {
        scanJob?.cancel()
        scanJob = null
    }

    fun stop() {
        pauseScan()
        stopJob?.cancel()
        current = null
        baseline = null
    }

    private fun start(pkg: String) {
        val s = SettingsRepo.current
        if (!s.enabled || (!s.evPayReady && !s.evPaySuccess)) return
        current = pkg
        since = SystemClock.elapsedRealtime()
        readyAt = 0L
        baseline = null
        lastFresh = null
        done = false
        schedule(300)
    }

    private fun payWindow(cls: String) = PayWindow.containsMatchIn(cls)

    private fun markReady(pkg: String, texts: Set<String>? = null) {
        if (readyAt == 0L) {
            readyAt = SystemClock.elapsedRealtime()
            screenLogs = 0
            screenLoggedAt = 0L
            baseline = texts?.toMutableSet() ?: HashSet()
        }
        PayMonitor.onPayScreen(service, pkg)
    }

    private fun schedule(wait: Long) {
        if (!IslandBus.screenOn.value || scanJob?.isActive == true) return
        val gap = if (readyAt != 0L) 0L else (400 - (SystemClock.elapsedRealtime() - lastScan)).coerceAtLeast(0)
        scanJob = scope.launch {
            delay(maxOf(wait, gap))
            runCatching { scan() }
        }
    }

    private fun scan() {
        if (!IslandBus.screenOn.value) return
        val pkg = current ?: return
        val now = SystemClock.elapsedRealtime()
        lastScan = now
        if (!done && readyAt != 0L && now - readyAt > PayMonitor.PAY_WINDOW_MS) {
            done = true
            return
        }
        val root = rootFor(pkg) ?: return
        val texts = LinkedHashSet<String>()
        if (!collect(root, texts)) return
        if (done) {
            // A second payment in the same wallet must not require closing/reopening the app.
            if (texts.any { PayScreenParser.ready(it) } && texts.none { PayScreenParser.paid(it) || PayScreenParser.failure(it) }) {
                done = false
                readyAt = 0L
                lastFresh = null
                markReady(pkg, texts)
            }
            return
        }

        if (readyAt == 0L && texts.any { PayScreenParser.ready(it) }) {
            markReady(pkg, texts)
            return
        }
        val all = texts.flatMap { PayScreenParser.charges(it) }.distinct()
        if (readyAt != 0L) {
            val base = baseline ?: return
            if (paymentBaselinePending(now - readyAt, base, texts)) {
                base += texts
                return
            }
            val fresh = texts.filter { it !in base }
            if (fresh == lastFresh) return
            lastFresh = fresh
            logAfterReady(pkg, fresh, now)
            if (texts.any { PayScreenParser.failure(it) }) return
            val freshCharges = fresh.flatMap { PayScreenParser.charges(it) }.distinct()
            if (all.size == 1 && freshCharges.size == 1 &&
                texts.any { PayScreenParser.paid(it) }
            ) {
                return paid(pkg, freshCharges[0])
            }
            if (fresh.any { PayScreenParser.paid(it) }) {
                val sums = fresh.mapNotNull { PayScreenParser.amount(it) }.distinct()
                if (sums.size == 1) return paid(pkg, sums[0])
                if (sums.isEmpty()) return paid(pkg, "")
                PayDebug.add(trf("“Paid” on screen, but amounts: {0}", sums.size), pkg, fresh.joinToString(" | "))
            }
        } else if (now - since < 4_000 && all.size == 1 && texts.any { PayScreenParser.paid(it) } && texts.none { PayScreenParser.failure(it) }) {
            paid(pkg, all[0])
        }
    }

    private var screenLogs = 0
    private var screenLoggedAt = 0L

    private fun logAfterReady(pkg: String, fresh: List<String>, now: Long) {
        if (fresh.isEmpty() || screenLogs >= 6 || now - screenLoggedAt < 2_000) return
        screenLogs++
        screenLoggedAt = now
        val line = fresh.take(14).joinToString(" | ")
        PayDebug.add(tr("Screen after the payment screen"), pkg, line)
    }

    private fun paid(pkg: String, sum: String) {
        done = true
        PayMonitor.onScreenPaid(service, pkg, sum)
    }

    private fun rootFor(pkg: String): AccessibilityNodeInfo? =
        service.rootInActiveWindow?.takeIf { it.packageName?.toString() == pkg }
            ?: runCatching { service.windows.firstNotNullOfOrNull { w -> w.root?.takeIf { it.packageName?.toString() == pkg } } }.getOrNull()

    private fun collect(root: AccessibilityNodeInfo, out: MutableSet<String>): Boolean {
        val pending = java.util.ArrayDeque<AccessibilityNodeInfo>()
        pending.add(root)
        var visited = 0
        while (pending.isNotEmpty() && visited++ < 512 && out.size < 300) {
            val node = pending.removeFirst()
            if (node.isVisibleToUser) {
                node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() && it.length < 200 }?.let { out += it }
                node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() && it.length < 200 }?.let { out += it }
            }
            val children = node.childCount
            for (i in 0 until children) {
                // A partial tree could omit a second amount or a payment failure.
                if (visited + pending.size >= 512) return false
                node.getChild(i)?.let(pending::addLast)
            }
        }
        return pending.isEmpty()
    }

    private companion object {
        val PayWindow = Regex("nfc|hce|contactless|tapandpay|tap_and_pay|tappay|tpay|sberpay|mirpay", RegexOption.IGNORE_CASE)
    }
}
