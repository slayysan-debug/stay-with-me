package com.dynamicisland.app.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.app.Person
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.palette.graphics.Palette
import androidx.core.graphics.drawable.toBitmap
import com.dynamicisland.app.core.AppMessage
import com.dynamicisland.app.core.IslandBus
import com.dynamicisland.app.core.MsgAction
import com.dynamicisland.app.core.Notice
import com.dynamicisland.app.core.NoticeStyle
import com.dynamicisland.app.core.Tints
import com.dynamicisland.app.R
import com.dynamicisland.app.core.tr
import com.dynamicisland.app.core.trf
import com.dynamicisland.app.data.AccentMode
import com.dynamicisland.app.data.AppRule
import com.dynamicisland.app.data.SettingsRepo
import com.dynamicisland.app.island.Ios

object Messages {
    private val deduplicator = MessageDeduplicator()

    private val skipCategories = setOf(
        Notification.CATEGORY_TRANSPORT,
        Notification.CATEGORY_CALL,
        Notification.CATEGORY_PROGRESS,
        Notification.CATEGORY_SERVICE,
        Notification.CATEGORY_SYSTEM,
        Notification.CATEGORY_STATUS,
        // Wire category names are plain strings and can also be supplied by apps on Android 8.
        "navigation",
        "stopwatch",
        "location_sharing",
    )

    fun maybeShow(service: NotificationListenerService, sbn: StatusBarNotification, appName: String) {
        val s = SettingsRepo.current
        if (!s.cardMessages || !s.enabled) return
        val n = sbn.notification ?: return
        val pkg = sbn.packageName
        if (sbn.isOngoing) return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (n.flags and Notification.FLAG_FOREGROUND_SERVICE != 0) return
        NotifApps.seen(service, pkg, appName)
        val rule = s.msgAppRules[pkg]
        if (rule != AppRule.ALWAYS && n.category in skipCategories) return NotifDebug.add(pkg, trf("Service notification: {0}", n.category))
        if (rule == AppRule.NEVER) return NotifDebug.add(pkg, tr("Turned off for this app"))
        if (!s.msgInApp && IslandBus.foregroundPackage.value == pkg) return NotifDebug.add(pkg, tr("The app is open"))

        val ranking = NotificationListenerService.Ranking()
        val ranked = runCatching { service.currentRanking?.getRanking(sbn.key, ranking) == true }.getOrDefault(false)
        if (ranked) {
            if (!allowsMessageImportance(ranking.importance, s.msgQuiet, rule == AppRule.ALWAYS)) {
                return NotifDebug.add(pkg, tr("Silent notification — turn on Silent notifications or Always for this app"))
            }
            if (!ranking.matchesInterruptionFilter()) return NotifDebug.add(pkg, tr("Do Not Disturb"))
        }

        val locked = IslandBus.locked.value
        if (locked && !Lockscreen.showsNotifications(service)) {
            return NotifDebug.add(pkg, tr("Notifications are off on the lock screen"))
        }
        val visibility = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ranked) {
            val override = ranking.lockscreenVisibilityOverride
            if (override != NotificationListenerService.Ranking.VISIBILITY_NO_OVERRIDE) override else n.visibility
        } else {
            n.visibility
        }
        val secret = visibility == Notification.VISIBILITY_SECRET
        if (locked && secret) return NotifDebug.add(pkg, tr("Hidden on the lock screen"))
        val sensitive = Lockscreen.isSecure(service) &&
            (secret || visibility == Notification.VISIBILITY_PRIVATE && !Lockscreen.showsPrivate(service))

        val ex = n.extras ?: return
        if (ownLastMessage(ex)) return NotifDebug.add(pkg, tr("Your own message"))
        val title = (ex.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?: ex.getCharSequence(Notification.EXTRA_TITLE))?.toString()?.trim().orEmpty()
        val text = lastMessage(ex)
            ?: (ex.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim()
            ?: ""
        if (title.isEmpty() && text.isEmpty()) return NotifDebug.add(pkg, tr("No text"))

        @Suppress("DEPRECATION")
        val messages = ex.getParcelableArray(Notification.EXTRA_MESSAGES)
        val last = messages?.lastOrNull() as? Bundle
        @Suppress("DEPRECATION")
        val senderIdentity = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val person = runCatching { last?.getParcelable<Person>("sender_person") }.getOrNull()
            person?.key ?: person?.name?.toString()
        } else null
        val identity = MessageIdentity(
            title, text,
            senderIdentity ?: last?.getCharSequence("sender")?.toString().orEmpty(),
            last?.getLong("time", 0L)?.takeIf { it > 0 } ?: n.`when`.takeIf { it > 0 } ?: sbn.postTime,
            messages?.size ?: n.number,
        )
        if (!deduplicator.shouldShow(sbn.key, pkg, identity, s.msgDedupe, SystemClock.elapsedRealtime())) {
            return NotifDebug.add(pkg, tr("Repeat"))
        }

        val avatar = runCatching {
            n.getLargeIcon()?.loadDrawable(service)?.toBitmap(128, 128)?.asImageBitmap()
        }.getOrNull()
        val actions = if (s.msgActions) buttons(n) else emptyList()
        val message = AppMessage(
            key = sbn.key,
            pkg = sbn.packageName,
            appName = appName,
            text = text,
            avatar = avatar,
            appIcon = NotificationParser.icon(service, sbn.packageName),
            intent = n.contentIntent,
            actions = actions,
            accent = if (s.accentMode == AccentMode.ADAPTIVE) accentOf(avatar ?: NotificationParser.icon(service, sbn.packageName)) else null,
            history = history(ex),
            sensitive = sensitive,
        )
        IslandBus.post(
            Notice(
                title = title.ifEmpty { appName },
                icon = Ios.load(service, R.drawable.ios_chatbubble_ellipses),
                tint = Tints.Blue,
                style = NoticeStyle.MESSAGE,
                message = message,
                extraMs = if (actions.isEmpty()) 2_000 else 4_500,
            ),
        )
        NotifDebug.add(pkg, tr("Shown"))
        if (s.historyMinutes != 0) Inbox.add(message, title.ifEmpty { appName })
        SystemBanners.onMessage(sbn.packageName, n.channelId, popsUp = !ranked || ranking.importance >= NotificationManager.IMPORTANCE_HIGH)
    }

    private fun buttons(n: Notification): List<MsgAction> {
        val all = n.actions?.mapNotNull { a ->
            val intent = a.actionIntent ?: return@mapNotNull null
            val title = a.title?.toString()?.trim().orEmpty()
            if (title.isEmpty()) return@mapNotNull null
            val inputs = a.remoteInputs?.filter { it.allowFreeFormInput }.orEmpty()
            MsgAction(title, intent, inputs)
        }.orEmpty()
        val reply = all.firstOrNull { it.isReply }
        val read = all.firstOrNull { a ->
            !a.isReply && listOf("read").any { it in a.title.lowercase() }
        }
        val other = all.firstOrNull { !it.isReply }
        return listOfNotNull(reply, read ?: other)
    }

    private fun history(ex: Bundle): List<String> {
        @Suppress("DEPRECATION")
        val arr: Array<Parcelable> = ex.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return emptyList()
        // Read the MessagingStyle wire extra on older Android too; no newer platform API is invoked.
        val group = ex.getBoolean("android.isGroupConversation", false)
        return arr.mapNotNull { p ->
            val b = p as? Bundle ?: return@mapNotNull null
            val text = b.getCharSequence("text")?.toString()?.trim().orEmpty()
            if (text.isEmpty()) return@mapNotNull null
            val sender = b.getCharSequence("sender")?.toString()
            if (group && !sender.isNullOrBlank()) "$sender: $text" else text
        }.takeLast(25)
    }

    private fun accentOf(image: ImageBitmap?): Color? {
        image ?: return null
        return runCatching {
            val palette = Palette.from(image.asAndroidBitmap()).maximumColorCount(12).generate()
            val rgb = palette.getVibrantColor(palette.getLightVibrantColor(palette.getDominantColor(0)))
            if (rgb == 0) return null
            val c = Color(rgb)
            if (c.luminance() < 0.4f) lerp(c, Color.White, 0.45f) else c
        }.getOrNull()
    }

    private fun lastMessage(ex: Bundle): String? {
        @Suppress("DEPRECATION")
        val arr: Array<Parcelable>? = ex.getParcelableArray(Notification.EXTRA_MESSAGES)
        val last = arr?.lastOrNull() as? Bundle ?: return null
        val text = last.getCharSequence("text")?.toString()?.trim() ?: return null
        // Read the MessagingStyle wire extra on older Android too; no newer platform API is invoked.
        val group = ex.getBoolean("android.isGroupConversation", false)
        val sender = last.getCharSequence("sender")?.toString()
        return if (group && !sender.isNullOrBlank()) "$sender: $text" else text
    }

    /**
     * Own messages are identified positively by the user's MessagingStyle person. Missing sender
     * metadata is also used by third-party incoming notifications, so absence alone is not evidence.
     */
    private fun ownLastMessage(ex: Bundle): Boolean {
        @Suppress("DEPRECATION")
        val arr: Array<Parcelable> = ex.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return false
        val last = arr.lastOrNull() as? Bundle ?: return false
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && sentByMe(last, ex)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun sentByMe(message: Bundle, ex: Bundle): Boolean {
        @Suppress("DEPRECATION")
        val sender = runCatching { message.getParcelable<Person>("sender_person") }.getOrNull()
        @Suppress("DEPRECATION")
        val me = runCatching { ex.getParcelable<Person>(Notification.EXTRA_MESSAGING_PERSON) }.getOrNull() ?: return false
        if (me.key != null && sender?.key != null) return sender.key == me.key
        val name = (sender?.name ?: message.getCharSequence("sender"))?.toString()
        return !name.isNullOrBlank() && name == me.name?.toString()
    }

    fun forget(key: String) {
        deduplicator.forget(key)
    }

    fun onRemoved(key: String) {
        IslandBus.removeMessage(key)
    }
}

private object Lockscreen {
    fun isSecure(context: Context): Boolean =
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    fun showsNotifications(context: Context): Boolean = secureInt(context, "lock_screen_show_notifications", 1) != 0

    fun showsPrivate(context: Context): Boolean = secureInt(context, "lock_screen_allow_private_notifications", 0) != 0

    private fun secureInt(context: Context, name: String, unreadable: Int): Int = try {
        Settings.Secure.getInt(context.contentResolver, name)
    } catch (_: Settings.SettingNotFoundException) {
        1
    } catch (_: Exception) {
        unreadable
    }
}
