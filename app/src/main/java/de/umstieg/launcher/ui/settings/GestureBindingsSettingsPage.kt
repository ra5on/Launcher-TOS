package de.umstieg.launcher.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.umstieg.launcher.R
import de.umstieg.launcher.core.Gesture
import de.umstieg.launcher.core.GestureAction
import de.umstieg.launcher.core.GesturePreset

// ---------- Gesten ----------

@Composable
fun gestureName(g: Gesture) = stringResource(
    when (g) {
        Gesture.EDGE_LEFT -> R.string.gesture_edge_left
        Gesture.EDGE_CENTER -> R.string.gesture_edge_center
        Gesture.EDGE_RIGHT -> R.string.gesture_edge_right
        Gesture.EDGE -> R.string.gesture_edge
        Gesture.SWIPE_DOWN -> R.string.gesture_down
        Gesture.SWIPE_UP -> R.string.gesture_up
        Gesture.DOUBLE_TAP -> R.string.gesture_double_tap
        Gesture.DOUBLE_TAP_BOTTOM -> R.string.gesture_double_tap_bottom
    },
)

@Composable
fun actionName(a: GestureAction) = stringResource(
    when (a) {
        GestureAction.NOTIFICATIONS -> R.string.action_notifications
        GestureAction.QUICK_SETTINGS -> R.string.action_quick
        GestureAction.SYSTEM_NOTIFICATIONS -> R.string.action_system_notifications
        GestureAction.SYSTEM_QUICK_SETTINGS -> R.string.action_system_quick
        GestureAction.SEARCH -> R.string.action_search
        GestureAction.APP_DRAWER -> R.string.action_drawer
        GestureAction.OPEN_APP -> R.string.action_open_app
        GestureAction.ASSISTANT -> R.string.action_assistant
        GestureAction.NOTHING -> R.string.action_nothing
        GestureAction.LOCK_SCREEN -> R.string.action_lock_screen
    },
)

@Composable
fun presetName(g: GesturePreset) = stringResource(
    when (g) {
        GesturePreset.TOS -> R.string.preset_tos
        GesturePreset.ANDROID -> R.string.preset_android
        GesturePreset.ANDROID_SEARCH -> R.string.preset_android_search
        GesturePreset.CUSTOM -> R.string.preset_custom
    },
)


internal fun presetSummary(p: GesturePreset) = when (p) {
    GesturePreset.TOS -> R.string.preset_tos_summary
    GesturePreset.ANDROID -> R.string.preset_android_summary
    GesturePreset.ANDROID_SEARCH -> R.string.preset_android_search_summary
    GesturePreset.CUSTOM -> R.string.preset_custom_summary
}
