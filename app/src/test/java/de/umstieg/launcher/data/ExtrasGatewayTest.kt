package de.umstieg.launcher.data

import android.accessibilityservice.AccessibilityService
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Test

class ExtrasGatewayTest {
    private class FakeExtras : ExtrasGateway {
        override val gestures = NoExtras.gestures
        override val mediaTokens = NoExtras.mediaTokens
        override val notifications = NotificationGateway()
        override val state = MutableStateFlow(ExtrasState())
        override fun refresh() = Unit
        override fun configure(settings: de.umstieg.launcher.core.LauncherSettings) = Unit
        var lastAction: Int? = null
        override fun performGlobalAction(action: Int): Boolean {
            if (!state.value.ready) return false
            lastAction = action
            return true
        }
    }

    @Test fun usableOnlyOnCompatibleTrustedConnection() {
        val extras = FakeExtras()
        val ready = ExtrasState(installed = true, trusted = true, bound = true, apiVersion = 1)
        for (invalid in listOf(ready.copy(trusted = false), ready.copy(installed = false),
            ready.copy(bound = false), ready.copy(apiVersion = 2), ready.copy(incompatible = true))) {
            extras.state.value = invalid
            assertFalse(extras.openSystemPanel(false))
        }
        extras.state.value = ready
        assertTrue(extras.openSystemPanel(true))
        assertEquals(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS, extras.lastAction)
        assertFalse(NoExtras.openSystemPanel(true))
        assertTrue(NoExtras.notifications.notifications.value.isEmpty())
    }
}
