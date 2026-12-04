package de.umstieg.launcher.data

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.UserManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import de.umstieg.launcher.core.NotificationFacts
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

/**
 * Prozessweiter Zustand der Benachrichtigungen (nur wenn der Nutzer den Zugriff erlaubt hat).
 * Nichts verlässt das Gerät; die Daten liegen nur im Speicher.
 */
object NotificationCenter {
    private val _notifications = MutableStateFlow<List<StatusBarNotification>>(emptyList())
    val notifications: StateFlow<List<StatusBarNotification>> = _notifications.asStateFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private var service: WeakReference<TosNotificationListener>? = null

    fun component(context: Context) = ComponentName(context, TosNotificationListener::class.java)

    /** Hat der Nutzer den Benachrichtigungszugriff erteilt? */
    fun isPermissionGranted(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    fun reconnect(context: Context) {
        if (!connected.value && isPermissionGranted(context)) {
            runCatching { NotificationListenerService.requestRebind(component(context)) }
                .onFailure { Log.w("TosNotifications", "Rebind failed", it) }
        }
    }

    internal fun attach(s: TosNotificationListener) {
        service = WeakReference(s)
        _connected.value = true
        refresh()
    }

    internal fun detach() {
        service = null
        _connected.value = false
        _notifications.value = emptyList()
    }

    internal fun refresh() {
        val s = service?.get() ?: return
        _notifications.value = runCatching { s.activeNotifications?.toList().orEmpty() }
            .onFailure { Log.w("TosNotifications", "Liste nicht lesbar", it) }
            .getOrDefault(emptyList())
            .sortedByDescending(::time)
    }

    private fun time(item: StatusBarNotification) =
        item.notification.`when`.takeIf { it > 0 } ?: item.postTime

    internal fun changed(item: StatusBarNotification?, removed: Boolean) {
        if (!_connected.value) return
        if (item == null) return refresh()
        val next = _notifications.value.filterNot { it.key == item.key }.toMutableList()
        if (!removed) {
            val index = next.indexOfFirst { time(it) <= time(item) }
            next.add(if (index < 0) next.size else index, item)
        }
        _notifications.value = next
    }

    private fun change(action: TosNotificationListener.() -> Unit) {
        val listener = service?.get()
        if (listener == null) {
            Log.w("TosNotifications", "Listener disconnected")
            return
        }
        runCatching { listener.action() }.onFailure { failed(listener, it) }
    }

    private fun failed(context: Context, error: Throwable) {
        Log.w("TosNotifications", "Action failed", error)
        android.widget.Toast.makeText(context, de.umstieg.launcher.R.string.qs_failed, android.widget.Toast.LENGTH_SHORT).show()
    }

    fun cancel(key: String) {
        change { cancelNotification(key) }
    }

    fun cancelAll() {
        change { cancelAllNotifications() }
    }

    /** Mehrere entfernen (z. B. „Gruppe löschen“). */
    fun cancel(keys: Collection<String>) {
        change { cancelNotifications(keys.toTypedArray()) }
    }

    /** Für eine Weile stummschalten (Android blendet sie aus und zeigt sie danach wieder). */
    fun snooze(key: String, durationMs: Long) {
        change { snoozeNotification(key, durationMs) }
    }

    /** Aktion einer Benachrichtigung auslösen, bei Direktantwort mit Text. */
    fun runAction(context: Context, action: Notification.Action, reply: String? = null): Boolean = runCatching {
        val inputs = action.remoteInputs
        if (reply != null && inputs != null && inputs.isNotEmpty()) {
            val intent = android.content.Intent()
            val results = android.os.Bundle().apply { inputs.forEach { putCharSequence(it.resultKey, reply) } }
            android.app.RemoteInput.addResultsToIntent(inputs, intent, results)
            action.actionIntent.send(context, 0, intent)
        } else {
            action.actionIntent.send()
        }
        true
    }.onFailure { failed(context, it) }.getOrDefault(false)

    /** Medien-Benachrichtigungen erscheinen oben als eigene Karte, nicht in der Liste. */
    fun isMedia(sbn: StatusBarNotification): Boolean = sbn.notification.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)

    /** Fakten für die Badge-Zählung. */
    fun facts(context: Context, list: List<StatusBarNotification>): List<NotificationFacts> {
        val um = context.getSystemService(UserManager::class.java)
        return list.map { sbn ->
            NotificationFacts(
                packageName = sbn.packageName,
                userSerial = runCatching { um.getSerialNumberForUser(sbn.user) }.getOrDefault(0L),
                number = sbn.notification.number,
                isGroupSummary = (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0,
                isOngoing = sbn.isOngoing || (sbn.notification.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0,
            )
        }
    }

    /** Laufende Benachrichtigungen und Gruppen-Zusammenfassungen werden in der Liste nicht gezeigt. */
    fun visible(list: List<StatusBarNotification>): List<StatusBarNotification> = list.filter { sbn ->
        !sbn.isOngoing && (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 && !isMedia(sbn)
    }
}

/** Listener-Dienst: nur aktiv, wenn der Nutzer ihn in den Systemeinstellungen einschaltet. */
class TosNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() = NotificationCenter.attach(this)
    override fun onListenerDisconnected() = NotificationCenter.detach()
    override fun onNotificationPosted(sbn: StatusBarNotification?) = NotificationCenter.changed(sbn, false)
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = NotificationCenter.changed(sbn, true)
}
