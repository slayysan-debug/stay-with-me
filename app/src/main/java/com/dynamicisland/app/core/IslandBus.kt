package com.dynamicisland.app.core

import android.os.SystemClock
import android.view.Display
import com.dynamicisland.app.data.SettingsRepo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class CameraCutoutInfo(val centerOffsetDp: Float, val widthDp: Float, val heightDp: Float)

object IslandBus {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val serviceRunning = MutableStateFlow(false)
    val expanded = MutableStateFlow(false)
    val focus = MutableStateFlow<String?>(null)
    val pinnedActivity = MutableStateFlow<String?>(null)

    val media = MutableStateFlow<MediaInfo?>(null)
    internal val overlayVisible = MutableStateFlow(false)
    val lyrics = MutableStateFlow<Lyrics?>(null)
    val lyricsPreviewActive = MutableStateFlow(false)
    val lyricsStatus = MutableStateFlow<Pair<String, LyricsStatus>?>(null)
    val progress = MutableStateFlow<Map<String, ProgressInfo>>(emptyMap())
    val chrono = MutableStateFlow<Map<String, ChronoInfo>>(emptyMap())
    val calls = MutableStateFlow<Map<String, CallInfo>>(emptyMap())
    val callHidden = MutableStateFlow(false)
    val commands = MutableSharedFlow<ServiceCommand>(extraBufferCapacity = 4)
    val live = MutableStateFlow<Map<String, LiveInfo>>(emptyMap())
    val payReady = MutableStateFlow<PayReady?>(null)
    val nextAlarm = MutableStateFlow<AlarmInfo?>(null)
    val ringingAlarms = MutableStateFlow<Set<String>>(emptySet())
    val torch = MutableStateFlow(TorchState())
    val timer = MutableStateFlow<TimerState?>(null)
    val stopwatch = MutableStateFlow<StopwatchState?>(null)
    val notice = MutableStateFlow<Notice?>(null)
    /** User expanded the compact notification to read it inside the island. */
    val messageDetail = MutableStateFlow(false)
    val inbox = MutableStateFlow<List<InboxItem>>(emptyList())
    val reply = MutableStateFlow<ReplyState?>(null)
    val glassTilt = MutableStateFlow(GlassTilt.Zero)
    val widthPreviewUntil = MutableStateFlow(0L)
    val noticeHold = MutableStateFlow(false)
    val battery = MutableStateFlow(BatteryInfo())
    internal val chargingPulse = MutableStateFlow<ChargingPulse?>(null)
    val ringer = MutableStateFlow(2)
    val dnd = MutableStateFlow(false)
    val foregroundPackage = MutableStateFlow<String?>(null)
    /** Expanded notification shade/quick settings detected by the accessibility service. */
    val shadeOpen = MutableStateFlow(false)
    val landscape = MutableStateFlow(false)
    /** Measured physical display cutout; null when Android does not expose a notch/punch-hole. */
    val cameraCutout = MutableStateFlow<CameraCutoutInfo?>(null)
    val displayRotation = MutableStateFlow(0)
    val contentRotation = MutableStateFlow(0)
    val offSchedule = MutableStateFlow(false)
    val screenOn = MutableStateFlow(true)
    internal val displayState = MutableStateFlow(Display.STATE_UNKNOWN)
    internal val screenWakeRevision = MutableStateFlow(0L)
    val powerSave = MutableStateFlow(false)
    val locked = MutableStateFlow(false)
    val keyguard = MutableStateFlow(false)
    val calibrating = MutableStateFlow(false)
    val egg = MutableStateFlow(false)
    @Volatile
    var lastTouch = 0L

    private data class QueuedNotice(val notice: Notice, val revision: Long)
    // A burst of messages should not disappear behind a single long-lived card.
    private val queue = Channel<QueuedNotice>(capacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val messageRevisions = object : LinkedHashMap<String, Long>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?) = size > 256
    }

    init {
        scope.launch {
            for (queued in queue) {
                val n = queued.notice
                val key = n.message?.key
                fun removed() = key != null && (messageRevisions[key] ?: 0L) != queued.revision
                if (removed()) continue
                val s = SettingsRepo.current
                if (s.noticeDelayMs > 0 && n.style != NoticeStyle.SENT && n.style != NoticeStyle.PAY_DONE) delay(s.noticeDelayMs.toLong())
                if (removed()) continue
                messageDetail.value = false
                noticeHold.value = false
                notice.value = n
                val message = n.style == NoticeStyle.MESSAGE
                val duration = if (message && s.messageSeconds > 0) s.messageSeconds * 1000L else s.noticeDurationMs + n.extraMs
                withTimeoutOrNull(duration) { notice.first { it?.id != n.id } }
                if (message && s.messageSeconds < 0 && notice.value?.id == n.id && waitingIsEmpty()) {
                    val seen = posted.value
                    combine(notice, posted) { cur, p -> cur?.id != n.id || p != seen }.first { it }
                }
                while (notice.value?.id == n.id && noticeHold.value) {
                    combine(notice, noticeHold) { current, holding -> current?.id != n.id || !holding }.first { it }
                    if (notice.value?.id != n.id) break
                    val changed = withTimeoutOrNull(1500) {
                        combine(notice, noticeHold) { current, holding -> current?.id != n.id || holding }.first { it }
                    }
                    if (changed == null) break
                }
                if (notice.value?.id == n.id) notice.value = null
                delay(110)
            }
        }
    }

    internal fun showChargingPulse(battery: BatteryInfo) {
        val duration = SettingsRepo.current.noticeDurationMs.coerceIn(1_500, 10_000)
        val pulse = ChargingPulse(battery.copy(charging = true), SystemClock.elapsedRealtime(), duration)
        chargingPulse.value = pulse
        scope.launch {
            delay(duration.toLong())
            chargingPulse.compareAndSet(pulse, null)
        }
    }

    private val posted = MutableStateFlow(0)

    fun post(n: Notice) {
        queue.trySend(QueuedNotice(n, n.message?.key?.let { messageRevisions[it] } ?: 0L))
        posted.value++
    }

    /** Invalidate queued copies too, so a notification dismissed in the shade cannot reappear later. */
    fun removeMessage(key: String) {
        messageRevisions[key] = (messageRevisions[key] ?: 0L) + 1L
        if (notice.value?.message?.key == key) {
            notice.value = null
            messageDetail.value = false
            noticeHold.value = false
            reply.value = null
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun waitingIsEmpty(): Boolean = queue.isEmpty
}

enum class ServiceCommand { SCREENSHOT, LOCK, TURN_OFF, SCROLL_TOP }
