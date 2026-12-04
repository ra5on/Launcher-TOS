package de.umstieg.launcher.extras

import android.content.ComponentName
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Android invokes these callbacks on the main thread. No notification data is persisted. */
class TosNotificationListener : NotificationListenerService() {
    private val manager by lazy { getSystemService(MediaSessionManager::class.java) }
    private val component get() = ComponentName(this, TosNotificationListener::class.java)
    private val sessions = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        if (current === this) ExtrasService.current?.media(controllers.orEmpty().map { it.sessionToken })
    }

    override fun onListenerConnected() {
        current = this
        runCatching { manager.addOnActiveSessionsChangedListener(sessions, component, Handler(Looper.getMainLooper())) }
        ExtrasService.current?.statusChanged()
        ExtrasService.current?.snapshot()
    }

    internal fun tokens(): List<MediaSession.Token> =
        runCatching { manager.getActiveSessions(component).map { it.sessionToken } }.getOrDefault(emptyList())

    override fun onListenerDisconnected() {
        runCatching { manager.removeOnActiveSessionsChangedListener(sessions) }
        if (current !== this) return
        current = null
        ExtrasService.current?.statusChanged()
    }

    override fun onDestroy() {
        onListenerDisconnected()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (current === this) ExtrasService.current?.posted(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (current === this) ExtrasService.current?.removed(sbn.key)
    }

    companion object {
        @Volatile internal var current: TosNotificationListener? = null
            private set
    }
}
