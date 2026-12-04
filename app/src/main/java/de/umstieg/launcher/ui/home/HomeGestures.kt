package de.umstieg.launcher.ui.home

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.umstieg.launcher.core.Gesture
import de.umstieg.launcher.core.GestureAction
import de.umstieg.launcher.core.GestureClassifier
import de.umstieg.launcher.ui.components.tosHaptic
import kotlin.math.abs

/** Read fresh bindings without cancelling a gesture already in progress. */
@Composable
internal fun Modifier.homeGestures(
    env: GridEnv, hasDoubleTap: Boolean, homePage: () -> Int?,
    classify: (GestureAction) -> Overlay?, dispatch: (Gesture) -> Unit,
): Modifier {
    val vm = env.vm
    val drag = env.drag
    val view = LocalView.current
    val current by rememberUpdatedState(env.d)
    val currentEdit by rememberUpdatedState(env.editMode)
    val currentOverlay by vm.overlay.collectAsStateWithLifecycle()
    val currentFolder by vm.openFolder.collectAsStateWithLifecycle()
    val overlayFor by rememberUpdatedState(classify)
    val gesture by rememberUpdatedState(dispatch)
    val statusTop by rememberUpdatedState(WindowInsets.statusBars.getTop(LocalDensity.current).toFloat())
    return this
        // Wischgesten (oberer Rand, Bildschirmmitte, nach oben). Läuft in der Initial-Phase, also vor Pager
        // und Icons: sobald die Bewegung den Touch-Slop überschreitet und eher senkrecht ist, gehört sie der
        // Geste (auch wenn sie auf einem Icon beginnt); eher waagerecht bleibt sie dem Pager.
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val allowed = currentOverlay == Overlay.NONE && !currentEdit && currentFolder == null &&
                    homePage() != null && !drag.active
                if (!allowed) return@awaitEachGesture
                val slop = viewConfiguration.touchSlop
                var total = Offset.Zero
                var claimed = false
                var peekTarget: Overlay? = null
                val tracker = VelocityTracker()
                try {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        val ch = ev.changes.firstOrNull { it.id == down.id }
                        if (ch == null || !ch.pressed) {
                            // Losgelassen: nach Strecke oder Tempo öffnen, sonst zurückfedern.
                            val target = peekTarget
                            if (target != null) {
                                val progress = total.y / (size.height * 0.4f)
                                // Schon ab etwa 70 dp oder einem kurzen, schnellen Wisch öffnen (wie die frühere Auslöseschwelle).
                                if (progress > 0.18f || tracker.calculateVelocity().y > 700f) {
                                    view.tosHaptic(current.settings)
                                    vm.showOverlay(target)
                                } else {
                                    vm.setPeek(null)
                                }
                            }
                            break
                        }
                        if (drag.longPressed || drag.active) {
                            vm.setPeek(null)
                            break
                        }
                        total += ch.positionChange()
                        if (!claimed) {
                            if (abs(total.x) > slop && abs(total.x) >= abs(total.y)) break
                            if (abs(total.y) > slop && abs(total.y) > abs(total.x)) claimed = true
                        }
                        if (!claimed) continue
                        ch.consume()
                        val edgeBottom = (statusTop + size.height * current.settings.edgeHeightPercent / 100f) / size.height
                        // Panels (eigene Benachrichtigungen, Schnellzugriff, Suche) folgen dem Finger.
                        if (peekTarget == null && total.y > 0f) {
                            val early = GestureClassifier.classify(
                                down.position.x / size.width, down.position.y / size.height, total.x / size.height, 1f,
                                edgeBottom, current.settings.edgeSplit, current.settings.swipeZoneLeft, current.settings.swipeZoneRight,
                                minDistance = 0f, dominance = 0f,
                            )
                            peekTarget = early?.let { overlayFor(GestureClassifier.binding(current.settings, it).action) }
                        }
                        val target = peekTarget
                        if (target != null) {
                            tracker.addPosition(ch.uptimeMillis, ch.position)
                            vm.setPeek(target, total.y / (size.height * 0.4f))
                            continue
                        }
                        val g = GestureClassifier.classify(
                            down.position.x / size.width, down.position.y / size.height,
                            total.x / size.height, total.y / size.height,
                            edgeBottom, current.settings.edgeSplit,
                            current.settings.swipeZoneLeft, current.settings.swipeZoneRight,
                            minDistance = SWIPE_TRIGGER_DP.dp.toPx() / size.height,
                            dominance = 1f,
                        )
                        if (g != null) {
                            gesture(g)
                            do {
                                val rest = awaitPointerEvent(PointerEventPass.Initial)
                                rest.changes.forEach { it.consume() }
                            } while (rest.changes.any { it.pressed })
                            break
                        }
                    }
                } finally {
                    // Abgebrochene Geste (z. B. Home-Taste mitten im Wisch): kein halb offenes Panel zurücklassen.
                    if (peekTarget != null && vm.overlay.value == Overlay.NONE) vm.setPeek(null)
                }
            }
        }
        .pointerInput(hasDoubleTap) {
            detectTapGestures(
                onDoubleTap = if (hasDoubleTap) {
                    { p ->
                        if (currentOverlay == Overlay.NONE && !currentEdit && homePage() != null) {
                            gesture(GestureClassifier.doubleTap(p.y / size.height))
                        }
                    }
                } else {
                    null
                },
                onTap = { if (!drag.longPressed && currentEdit && currentFolder == null) vm.setEditMode(false) },
            )
        }
}

private const val SWIPE_TRIGGER_DP = 40
