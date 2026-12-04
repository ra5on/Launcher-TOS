package de.umstieg.launcher.extras

import android.content.Context
import android.os.Bundle
import de.umstieg.launcher.extras.api.ExtrasApi.*

internal enum class Gesture { EDGE, EDGE_LEFT, EDGE_RIGHT, EDGE_CENTER }

internal data class GestureConfig(
    val systemGestures: Boolean,
    val systemGesturesEverywhere: Boolean,
    val systemGestureFull: Boolean,
    val edgeSplit: Boolean,
    val swipeZoneLeft: Int,
    val swipeZoneRight: Int,
    val bindings: Map<Gesture, String>,
) {
    fun zoneAt(fraction: Float): Gesture = when {
        !edgeSplit -> Gesture.EDGE
        fraction <= swipeZoneLeft / 100f -> Gesture.EDGE_LEFT
        fraction >= 1f - swipeZoneRight / 100f -> Gesture.EDGE_RIGHT
        else -> Gesture.EDGE_CENTER
    }

    fun action(gesture: Gesture): String = bindings[if (edgeSplit) gesture else Gesture.EDGE] ?: "NOTHING"

    companion object {
        private fun prefs(ctx: Context) = ctx.getSharedPreferences("gestures", Context.MODE_PRIVATE)

        fun load(ctx: Context) = prefs(ctx).run {
            GestureConfig(
                getBoolean(KEY_GESTURES, false), getBoolean(KEY_EVERYWHERE, false),
                getBoolean(KEY_FULL, false), getBoolean(KEY_SPLIT, true),
                getInt(KEY_LEFT, 35), getInt(KEY_RIGHT, 35),
                Gesture.entries.associateWith { getString(it.name, null) ?: "NOTHING" },
            )
        }

        fun save(ctx: Context, config: Bundle) {
            val edit = prefs(ctx).edit()
            for (key in listOf(KEY_GESTURES, KEY_EVERYWHERE, KEY_FULL, KEY_SPLIT)) {
                edit.putBoolean(key, config.getBoolean(key))
            }
            for (key in listOf(KEY_LEFT, KEY_RIGHT)) edit.putInt(key, config.getInt(key, 35).coerceIn(20, 50))
            for (gesture in Gesture.entries) edit.putString(gesture.name, config.getString(gesture.name))
            edit.apply()
        }
    }
}
