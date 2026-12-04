package de.umstieg.launcher.data

import android.accessibilityservice.AccessibilityService
import android.media.session.MediaSession
import de.umstieg.launcher.core.GestureAction
import de.umstieg.launcher.core.LauncherSettings
import de.umstieg.launcher.extras.api.ExtrasApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

data class ExtrasState(
    val installed: Boolean = false,
    val trusted: Boolean = false,
    val bound: Boolean = false,
    val versionCode: Int = 0,
    val versionName: String = "",
    val apiVersion: Int = 0,
    val incompatible: Boolean = false,
    val a11yEnabled: Boolean = false,
    val listenerEnabled: Boolean = false,
    val a11yConnected: Boolean = false,
    val listenerConnected: Boolean = false,
) {
    val ready: Boolean get() = installed && trusted && bound && !incompatible && apiVersion == ExtrasApi.API_VERSION
}

interface ExtrasGateway {
    val state: StateFlow<ExtrasState>
    val gestures: SharedFlow<GestureAction>
    val notifications: NotificationGateway
    val mediaTokens: StateFlow<List<MediaSession.Token>>
    fun refresh()
    fun configure(settings: LauncherSettings)
    fun performGlobalAction(action: Int): Boolean
    fun openSystemPanel(quickSettings: Boolean) = performGlobalAction(
        if (quickSettings) AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS else AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS,
    )
}

object NoExtras : ExtrasGateway {
    override val state: StateFlow<ExtrasState> = MutableStateFlow(ExtrasState())
    override val gestures: SharedFlow<GestureAction> = MutableSharedFlow()
    override val notifications = NotificationGateway()
    override val mediaTokens: StateFlow<List<MediaSession.Token>> = MutableStateFlow(emptyList())
    override fun refresh() = Unit
    override fun configure(settings: LauncherSettings) = Unit
    override fun performGlobalAction(action: Int) = false
}
