package de.umstieg.launcher.data

import android.app.Notification
import android.content.Context
import android.os.UserManager
import android.service.notification.StatusBarNotification
import android.util.Log
import de.umstieg.launcher.core.NotificationFacts
import de.umstieg.launcher.extras.api.IExtrasService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Prozessweiter Zustand der Benachrichtigungen (nur wenn der Nutzer den Zugriff erlaubt hat).
 * Nichts verlässt das Gerät; die Daten liegen nur im Speicher.
 */
class NotificationGateway internal constructor(
    private val change: (IExtrasService.() -> Unit) -> Unit = {},
) {
    private val items = MutableStateFlow<List<StatusBarNotification>>(emptyList())
    val notifications: StateFlow<List<StatusBarNotification>> = items.asStateFlow()

    internal fun reset() { items.value = emptyList() }
    internal fun remove(key: String) { items.value = items.value.filterNot { it.key == key } }

    private fun time(item: StatusBarNotification) =
        item.notification.`when`.takeIf { it > 0 } ?: item.postTime

    internal fun posted(item: StatusBarNotification) {
        val next = items.value.filterNot { it.key == item.key }.toMutableList()
        val index = next.indexOfFirst { time(it) <= time(item) }
        next.add(if (index < 0) next.size else index, item)
        items.value = next
    }

    fun cancel(key: String) {
        change { cancelNotification(key) }
    }

    fun cancelAll() {
        change { cancelAllNotifications() }
    }

    /** Mehrere entfernen (z. B. „Gruppe löschen“). */
    fun cancel(keys: Collection<String>) {
        keys.chunked(32).forEach { chunk -> change { cancelNotifications(chunk.toTypedArray()) } }
    }

    /** Für eine Weile stummschalten (Android blendet sie aus und zeigt sie danach wieder). */
    fun snooze(key: String, durationMs: Long) {
        change { snoozeNotification(key, durationMs) }
    }

    companion object {
        private fun failed(context: Context, error: Throwable) {
            Log.w("TosNotifications", "Action failed", error)
            android.widget.Toast.makeText(context, de.umstieg.launcher.R.string.qs_failed, android.widget.Toast.LENGTH_SHORT).show()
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
}
