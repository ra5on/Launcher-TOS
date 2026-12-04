package de.umstieg.launcher.data

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.media.session.MediaSession
import android.os.Binder
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.os.BundleCompat
import de.umstieg.launcher.core.Gesture
import de.umstieg.launcher.core.GestureAction
import de.umstieg.launcher.core.GestureClassifier
import de.umstieg.launcher.core.LauncherSettings
import de.umstieg.launcher.extras.api.ExtrasApi.*
import de.umstieg.launcher.extras.api.IExtrasCallback
import de.umstieg.launcher.extras.api.IExtrasService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/** One subscription per application. State transitions and incoming events run on the main thread. */
internal class ExtrasClient(context: Context) : ExtrasGateway {
    private val ctx = context.applicationContext
    private val pm = ctx.packageManager
    private val main = Handler(Looper.getMainLooper())
    private val status = MutableStateFlow(NoExtras.state.value)
    private val events = MutableSharedFlow<GestureAction>(extraBufferCapacity = 8)
    private val tokens = MutableStateFlow<List<MediaSession.Token>>(emptyList())
    override val state = status.asStateFlow()
    override val gestures = events.asSharedFlow()
    override val mediaTokens = tokens.asStateFlow()
    override val notifications = NotificationGateway { operation ->
        if (status.value.listenerConnected) call(operation)
    }
    private var connection: Connection? = null
    private var callback: Callback? = null
    private var remote: IExtrasService? = null
    private var config: Bundle? = null
    private val retry = Runnable { refresh() }

    fun start() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.data?.schemeSpecificPart != EXTRAS_PACKAGE) return
                unbind()
                status.value = ExtrasState()
                refresh()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(ctx, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        refresh()
    }

    private fun trusted() =
        pm.checkSignatures(ctx.packageName, EXTRAS_PACKAGE) == PackageManager.SIGNATURE_MATCH

    private fun grants(value: ExtrasState): ExtrasState {
        val edge = ComponentName(EXTRAS_PACKAGE, EDGE_CLASS)
        val a11y = runCatching {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                .orEmpty().split(':').any { ComponentName.unflattenFromString(it) == edge }
        }.getOrDefault(false)
        val listener = runCatching {
            EXTRAS_PACKAGE in NotificationManagerCompat.getEnabledListenerPackages(ctx)
        }.getOrDefault(false)
        return value.copy(a11yEnabled = a11y, listenerEnabled = listener)
    }

    override fun refresh() {
        if (Looper.myLooper() != main.looper) { main.post { refresh() }; return }
        main.removeCallbacks(retry)
        val info = runCatching { pm.getPackageInfo(EXTRAS_PACKAGE, 0) }.getOrNull()
        if (info == null || !trusted()) {
            unbind()
            status.value = if (info == null) NoExtras.state.value else ExtrasState(
                installed = true, versionName = PackageInfoCompat.getLongVersionCode(info).toString(),
            )
            return
        }
        val version = PackageInfoCompat.getLongVersionCode(info).toInt()
        if (status.value.versionCode != version) {
            unbind()
            status.value = ExtrasState(installed = true, trusted = true, versionCode = version, versionName = info.versionName.orEmpty())
        }
        val next = grants(status.value)
        status.value = next
        if (connection != null) {
            if (next.ready && next.listenerEnabled && !next.listenerConnected) call { requestSnapshot() }
            return
        }
        if (next.incompatible) return
        val binding = Connection()
        connection = binding
        val intent = Intent(ACTION_BIND).setComponent(ComponentName(EXTRAS_PACKAGE, SERVICE_CLASS))
        if (!runCatching { ctx.bindService(intent, binding, Context.BIND_AUTO_CREATE) }.getOrDefault(false)) unbind()
    }

    private fun clearData() {
        notifications.reset()
        tokens.value = emptyList()
    }

    private fun disconnected() {
        callback = null
        remote = null
        clearData()
        status.value = status.value.copy(bound = false, a11yConnected = false, listenerConnected = false)
    }

    private fun unbind() {
        callback?.let { runCatching { remote?.unregister(it) } }
        connection?.let { runCatching { ctx.unbindService(it) } }
        connection = null
        disconnected()
    }

    private fun reconnect() {
        unbind()
        main.removeCallbacks(retry)
        main.postDelayed(retry, 2_000)
    }

    private inner class Connection : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            if (connection !== this) return
            if (!trusted()) { unbind(); refresh(); return }
            val server = IExtrasService.Stub.asInterface(service)
            runCatching {
                val api = server.apiVersion()
                if (api !in MIN_EXTRAS_API..API_VERSION) {
                    unbind()
                    status.value = status.value.copy(apiVersion = api, incompatible = true)
                    return
                }
                val initial = server.status()
                check(initial.getInt(KEY_API_VERSION) == api && initial.getInt(KEY_VERSION_CODE) == status.value.versionCode)
                remote = server
                val cb = Callback(pm.getPackageUid(EXTRAS_PACKAGE, 0))
                callback = cb
                server.register(cb)
                status.value = status.value.copy(apiVersion = api, bound = true)
                updateStatus(initial)
                config?.let(server::setGestureConfig)
                server.requestSnapshot()
            }.onFailure { reconnect() }
        }

        override fun onServiceDisconnected(name: ComponentName) {
            if (connection !== this) return
            disconnected()
            // Normally Android restarts a bound service. Its restart can be deferred
            // under memory pressure. Try a fresh, authenticated binding once in that case.
            main.postDelayed({
                if (connection === this && remote == null) {
                    unbind()
                    refresh()
                }
            }, 1_500)
        }

        override fun onBindingDied(name: ComponentName) { if (connection === this) reconnect() }
        override fun onNullBinding(name: ComponentName) { if (connection === this) reconnect() }
    }

    private fun updateStatus(bundle: Bundle) {
        val next = grants(status.value).copy(
            listenerConnected = bundle.getBoolean(KEY_LISTENER_CONNECTED),
            a11yConnected = bundle.getBoolean(KEY_A11Y_CONNECTED),
        )
        if (!next.listenerConnected) clearData()
        status.value = next
    }

    private inner class Callback(private val uid: Int) : IExtrasCallback.Stub() {
        private fun dispatch(block: () -> Unit) {
            if (Binder.getCallingUid() != uid) return
            main.post { if (callback === this && status.value.ready) runCatching(block) }
        }

        override fun onStatus(value: Bundle) = dispatch { updateStatus(value) }
        override fun onGesture(actionName: String) = dispatch {
            val action = GestureAction.valueOf(actionName)
            if (status.value.a11yConnected && action !in setOf(
                    GestureAction.SYSTEM_NOTIFICATIONS, GestureAction.SYSTEM_QUICK_SETTINGS, GestureAction.LOCK_SCREEN,
                )
            ) events.tryEmit(action)
        }

        override fun onNotificationsReset() = dispatch { notifications.reset() }
        override fun onNotificationRemoved(key: String) = dispatch { notifications.remove(key) }
        override fun onNotificationPosted(notification: Bundle) = dispatch {
            if (status.value.listenerConnected) {
                BundleCompat.getParcelable(notification, KEY_SBN, StatusBarNotification::class.java)?.let(notifications::posted)
            }
        }

        override fun onMediaSessions(sessions: Bundle) = dispatch {
            if (status.value.listenerConnected) {
                tokens.value = BundleCompat.getParcelableArrayList(sessions, KEY_TOKENS, MediaSession.Token::class.java).orEmpty()
            }
        }
    }

    private fun <T> call(operation: IExtrasService.() -> T): T? = remote?.let { server ->
        runCatching { server.operation() }.onFailure {
            main.post { if (remote === server) reconnect() }
        }.getOrNull()
    }

    override fun performGlobalAction(action: Int): Boolean =
        status.value.a11yConnected && call { performGlobalAction(action) } == true

    override fun configure(settings: LauncherSettings) {
        val next = Bundle().apply {
            putBoolean(KEY_GESTURES, settings.systemGestures)
            putBoolean(KEY_EVERYWHERE, settings.systemGesturesEverywhere)
            putBoolean(KEY_FULL, settings.systemGestureFull)
            putBoolean(KEY_SPLIT, settings.edgeSplit)
            putInt(KEY_LEFT, settings.swipeZoneLeft)
            putInt(KEY_RIGHT, settings.swipeZoneRight)
            for (edge in listOf(Gesture.EDGE, Gesture.EDGE_LEFT, Gesture.EDGE_RIGHT, Gesture.EDGE_CENTER)) {
                putString(edge.name, GestureClassifier.binding(settings, edge).action.name)
            }
        }
        main.post {
            config = next
            call { setGestureConfig(next) }
        }
    }

    companion object {
        const val MIN_EXTRAS_API = 1
    }
}
