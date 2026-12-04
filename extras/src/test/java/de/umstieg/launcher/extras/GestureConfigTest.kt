package de.umstieg.launcher.extras

import org.junit.Assert.assertEquals
import org.junit.Test

class GestureConfigTest {
    private val config = GestureConfig(
        true, false, true, true, 23, 40,
        mapOf(Gesture.EDGE to "SEARCH", Gesture.EDGE_LEFT to "NOTIFICATIONS"),
    )

    @Test fun splitUsesSavedBoundaries() {
        assertEquals(Gesture.EDGE_LEFT, config.zoneAt(.23f))
        assertEquals(Gesture.EDGE_CENTER, config.zoneAt(.59f))
        assertEquals(Gesture.EDGE_RIGHT, config.zoneAt(.6f))
        assertEquals("NOTHING", config.action(Gesture.EDGE_RIGHT))
    }

    @Test fun unsplitUsesEdgeBindingEvenOnFixedStrip() {
        val unsplit = config.copy(edgeSplit = false)
        assertEquals(Gesture.EDGE, unsplit.zoneAt(.05f))
        assertEquals("SEARCH", unsplit.action(Gesture.EDGE_LEFT))
    }
}
