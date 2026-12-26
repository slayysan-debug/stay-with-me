package com.dynamicisland.app.service

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.nfc.cardemulation.HostApduService
import android.os.SystemClock
import android.provider.Telephony
import android.service.notification.StatusBarNotification
import com.dynamicisland.app.core.IslandBus
import com.dynamicisland.app.core.PayReady
import com.dynamicisland.app.core.tr
import com.dynamicisland.app.core.trf
import com.dynamicisland.app.data.SettingsRepo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object PayMonitor {
    private val known = setOf(
        "com.google.android.apps.walletnfcrel",
        "com.samsung.android.spay", // Samsung Wallet
        "ru.nspk.mirpay", // Mir Pay
        "com.idamob.tinkoff.android",
        "ru.alfabank.mobile.android",
        "ru.sberbankmobile",
        "ru.vtb24.mobilebanking.android",
        "ru.raiffeisennews",
        "ru.gazprombank.android.mobilebank.app",
        "ru.sovcomcard.halva.v1",
        "ru.mts.money",
        "com.paypal.android.p2pmobile",
        "com.revolut.revolut",
        "com.belkartpay.belkartpay",
    )

    private val wallets = setOf(
        "com.google.android.apps.walletnfcrel",
        "com.samsung.android.spay",
        "ru.nspk.mirpay",
    )

    const val PAY_WINDOW_MS = 180_000L

    const val GMS = "com.google.android.gms"

    fun overlay(pkg: String) = pkg == GMS || pkg == "com.android.nfc"

    private val bankish = Regex(
        "bank|banking|sber|tinkoff|tbank|vtb|alfa|raiff|sovcom|halva|gazprom|psbank|otkritie|pochta|rshb|uralsib|" +
            "rosbank|akbars|mkb|yoomoney|qiwi|wallet|\\.pay|pay\\.|mirpay|spay|fintech|" +
            "kaspi|halyk|revolut|paypal|gopay|paytm|phonepe|gcash|belkart|priorbank|mtbank|belinvest|belarus",
        RegexOption.IGNORE_CASE,
    )

    private val bankSender = Regex(
        "^\\d{3,6}$|bank|sber|tinkoff|t-bank|vtb|alfa|raiff|gazprom|sovcom|pochta|otkritie|mts|ozon|psb|rshb|uralsib|rosbank|halva|yoomoney",
        RegexOption.IGNORE_CASE,
    )

    private var readyPkg: String? = null
    private var readyShownAt = 0L
    private var readyShownPkg: String? = null
    private var readyTimeout: Job? = null
    private var confirmedReadyPkg: String? = null
    private var readyWallAt = 0L
    private var paymentSession = 0L
    private val payments = PaymentDeduplicator()

    private var nfcApps: Set<String> = emptySet()
    private var nfcCheckedAt = 0L

    fun isPayApp(context: Context, pkg: String): Boolean = pkg in known || pkg in nfcApps(context)

    private fun nfcApps(context: Context): Set<String> {
        val now = SystemClock.elapsedRealtime()
        if (nfcCheckedAt == 0L || now - nfcCheckedAt > 10 * 60_000) {
            nfcCheckedAt = now
            nfcApps = runCatching {
                context.packageManager.queryIntentServices(Intent(HostApduService.SERVICE_INTERFACE), 0)
                    .mapNotNull { it.serviceInfo?.packageName }
                    .toSet() - context.packageName - "com.android.nfc"
            }.getOrDefault(emptySet())
        }
        return nfcApps
    }

    private fun appFor(pkg: String) = if (pkg == GMS) "com.google.android.apps.walletnfcrel" else pkg

    fun onPayScreen(context: Context, pkg: String, confirmed: Boolean = true) {
        val s = SettingsRepo.current
        if (!s.enabled) return
        // Recognition must still work when the visual “Hold near reader” banner is disabled.
        // Merely opening a bank is never evidence that a later transfer was a phone payment.
        if (confirmed && (confirmedReadyPkg != pkg || readyShownAt == 0L)) {
            paymentSession++
            confirmedReadyPkg = pkg
            readyShownAt = SystemClock.elapsedRealtime()
            readyWallAt = System.currentTimeMillis()
            readyShownPkg = appFor(pkg)
            PayDebug.add(tr("Payment screen"), pkg)
        }
        readyPkg = pkg
        if (!s.evPayReady || IslandBus.payReady.value?.pkg == pkg) return
        IslandBus.payReady.value = PayReady(pkg, NotificationParser.icon(context, appFor(pkg)))
        readyTimeout?.cancel()
        readyTimeout = IslandBus.scope.launch {
            delay(PAY_WINDOW_MS)
            clearReady()
        }
    }

    fun onAppOpened(context: Context, pkg: String) {
        if (pkg != GMS && SettingsRepo.current.payHintOnOpen && isPayApp(context, pkg)) {
            onPayScreen(context, pkg, confirmed = false)
        }
    }

    fun onForeground(pkg: String) {
        val ready = readyPkg ?: return
        if (pkg == ready || overlay(pkg)) return
        clearReady()
    }

    fun clearReady() {
        readyPkg = null
        confirmedReadyPkg = null
        readyTimeout?.cancel()
        readyTimeout = null
        IslandBus.payReady.value = null
    }

    private val success = Regex(
        "paid|payment|purchase|charged|spent|pembayaran|transaksi|pago|compra|pagamento|zahlung|achat|paiement|ödeme|satın",
        RegexOption.IGNORE_CASE,
    )
    private val skip = Regex(
        "cashback|refund|declined|pending|scheduled|due|remind|failed|unsuccessful|insufficient|request|received",
        RegexOption.IGNORE_CASE,
    )

    private val transfer = Regex("transfer|transferred", RegexOption.IGNORE_CASE)

    private fun showPaid(context: Context, sum: String, caption: String, pkg: String) {
        clearReady()
        IslandBus.post(SystemEventNotices(context).paid(sum, caption, NotificationParser.icon(context, pkg)))
    }

    fun onScreenPaid(context: Context, pkg: String, sum: String) {
        val s = SettingsRepo.current
        PayDebug.add(trf("From the screen: paid {0}", sum), pkg)
        if (!s.enabled || !s.evPaySuccess) return
        val now = SystemClock.elapsedRealtime()
        val session = if (readyShownPkg == appFor(pkg) && now - readyShownAt in 0 until PAY_WINDOW_MS) paymentSession else 0L
        if (payments.duplicate(sum, "screen:$pkg:$session", session, now)) return
        val app = appFor(pkg)
        showPaid(context, sum, NotificationParser.appLabel(context, app), app)
    }

    fun onNotification(context: Context, sbn: StatusBarNotification): Boolean {
        val s = SettingsRepo.current
        if (!s.enabled || !s.evPaySuccess || sbn.isOngoing) return false
        val pkg = sbn.packageName
        val n = sbn.notification ?: return false
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return false
        val ex = n.extras ?: return false
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val sms = pkg == defaultSms(context)
        if (sms) {
            if (!bankSender.containsMatchIn(title.trim())) return false
        } else if (!isPayApp(context, pkg) && !bankish.containsMatchIn(pkg)) {
            return false
        }
        val text = paymentNotificationBody(ex.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
            ex.getCharSequence(Notification.EXTRA_TEXT)?.toString())
        val all = PayScreenParser.normalize("$title $text")
        val sum = PayScreenParser.amount(all)
        if (sum == null) {
            PayDebug.add(tr("No amount — not a payment"), pkg, all)
            return false
        }
        val now = SystemClock.elapsedRealtime()
        val recent = PaymentRules.followsReady(sbn.postTime, readyWallAt, now, readyShownAt, PAY_WINDOW_MS) &&
            (pkg == readyShownPkg || sms || readyShownPkg == appFor(GMS) && pkg in wallets)
        val paid = !skip.containsMatchIn(all) && (!transfer.containsMatchIn(all) || recent) &&
            (success.containsMatchIn(all) || pkg in wallets || recent)
        PayDebug.add(if (paid) trf("Paid {0}", sum) else tr("Doesn't look like a payment"), pkg, all)
        if (!paid) return false
        val event = "notification:$pkg:${sbn.key}:${sbn.postTime}"
        if (payments.duplicate(sum, event, if (recent) paymentSession else 0L, now)) return true
        showPaid(context, sum, if (sms) title else NotificationParser.appLabel(context, pkg), pkg)
        return true
    }

    private var smsPkg: String? = null
    private var smsCheckedAt = 0L

    private fun defaultSms(context: Context): String? {
        val now = SystemClock.elapsedRealtime()
        if (smsCheckedAt == 0L || now - smsCheckedAt > 60_000) {
            smsCheckedAt = now
            smsPkg = runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull()
        }
        return smsPkg
    }
}

object PayDebug {
    val log = MutableStateFlow<List<String>>(emptyList())

    private val clock = SimpleDateFormat("HH:mm:ss", Locale.ROOT)

    private var last = ""

    fun add(result: String, pkg: String, text: String = "") {
        val what = buildString {
            append(result).append('\n').append(pkg)
            if (text.isNotBlank()) append('\n').append(com.dynamicisland.app.security.redactDiagnosticNumbers(text).trim().take(200))
        }
        if (what == last) return
        last = what
        log.value = (listOf("${clock.format(Date())} · $what") + log.value).take(15)
    }
}
