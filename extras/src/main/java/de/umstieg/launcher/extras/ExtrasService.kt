package de.umstieg.launcher.extras

import android.accessibilityservice.AccessibilityService
import android.app.Service
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.media.session.MediaSession
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.os.Parcel
import android.os.RemoteCallbackList
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import de.umstieg.launcher.extras.api.ExtrasApi.*
import de.umstieg.launcher.extras.api.IExtrasCallback
import de.umstieg.launcher.extras.api.IExtrasService

/** The manifest permission protects binding. Check each IPC caller too, before reading its parcel. */
class ExtrasService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private val worker = HandlerThread("ExtrasCallback")
    private lateinit var outbound: Handler
    private val callbacks = RemoteCallbackList<IExtrasCallback>()

    override fun onCreate() {
        worker.start()
        outbound = Handler(worker.looper)
        current = this
    }

    override fun onBind(intent: Intent): IBinder? = if (intent.action == ACTION_BIND) binder else null

    override fun onDestroy() {
        current = null
        callbacks.kill()
        worker.quit()
        super.onDestroy()
    }

    private fun statusBundle() = Bundle().apply {
        putInt(KEY_API_VERSION, API_VERSION)
        putInt(KEY_VERSION_CODE, BuildConfig.VERSION_CODE)
        putBoolean(KEY_A11Y_CONNECTED, EdgeGestureService.current != null)
        putBoolean(KEY_LISTENER_CONNECTED, TosNotificationListener.current != null)
    }

    private val binder = object : IExtrasService.Stub() {
        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            val uid = Binder.getCallingUid()
            if (packageManager.getPackageUid(LAUNCHER_PACKAGE, 0) != uid ||
                packageManager.checkSignatures(uid, applicationInfo.uid) != PackageManager.SIGNATURE_MATCH
            ) throw SecurityException("Launcher signature required")
            return super.onTransact(code, data, reply, flags)
        }

        override fun apiVersion() = API_VERSION
        override fun status() = statusBundle()

        override fun register(callback: IExtrasCallback) {
            main.post {
                // A launcher process owns just one subscription.
                val previous = callbacks.beginBroadcast()
                try {
                    for (i in 0 until previous) callbacks.unregister(callbacks.getBroadcastItem(i))
                } finally {
                    callbacks.finishBroadcast()
                }
                callbacks.register(callback)
                statusChanged()
            }
        }

        override fun unregister(callback: IExtrasCallback) {
            main.post { callbacks.unregister(callback) }
        }

        override fun requestSnapshot() {
            main.post {
                if (TosNotificationListener.current == null) runCatching {
                    NotificationListenerService.requestRebind(ComponentName(this@ExtrasService, TosNotificationListener::class.java))
                }
                snapshot()
            }
        }

        override fun setGestureConfig(config: Bundle) {
            main.post {
                GestureConfig.save(this@ExtrasService, config)
                EdgeGestureService.current?.reloadConfig()
            }
        }

        override fun performGlobalAction(action: Int): Boolean {
            val allowed = action == AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS ||
                action == AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS ||
                (Build.VERSION.SDK_INT >= 28 && action == AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            return allowed && EdgeGestureService.current?.performGlobalAction(action) == true
        }

        override fun cancelNotification(key: String) = change { cancelNotification(key) }
        override fun cancelNotifications(keys: Array<String>) = change { cancelNotifications(keys) }
        override fun cancelAllNotifications() = change { cancelAllNotifications() }
        override fun snoozeNotification(key: String, durationMs: Long) = change { snoozeNotification(key, durationMs) }
    }

    private fun change(action: TosNotificationListener.() -> Unit) {
        main.post { runCatching { TosNotificationListener.current?.action() } }
    }

    // Only the main thread uses begin/finishBroadcast. Capture the subscriber before queueing
    // work so that stale notifications never reach a new subscriber after a reconnect.
    private fun send(call: (IExtrasCallback) -> Unit): Boolean {
        val count = callbacks.beginBroadcast()
        try {
            for (i in 0 until count) {
                val callback = callbacks.getBroadcastItem(i)
                outbound.post { runCatching { call(callback) } }
            }
        } finally {
            callbacks.finishBroadcast()
        }
        return count > 0
    }

    internal fun gesture(action: String) = send { it.onGesture(action) }

    internal fun statusChanged() {
        val status = statusBundle()
        send { it.onStatus(status) }
    }

    internal fun snapshot() {
        send { it.onNotificationsReset() }
        val listener = TosNotificationListener.current ?: return
        runCatching { listener.activeNotifications }.getOrNull()?.forEach(::posted)
        media(listener.tokens())
    }

    internal fun posted(sbn: StatusBarNotification) {
        send { NotificationTransport.send(it, sbn) }
    }

    internal fun removed(key: String) {
        send { it.onNotificationRemoved(key) }
    }

    internal fun media(tokens: List<MediaSession.Token>) {
        send { it.onMediaSessions(Bundle().apply { putParcelableArrayList(KEY_TOKENS, ArrayList(tokens)) }) }
    }

    companion object {
        internal var current: ExtrasService? = null
            private set
    }
}
