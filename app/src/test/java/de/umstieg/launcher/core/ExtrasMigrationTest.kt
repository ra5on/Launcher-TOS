package de.umstieg.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtrasMigrationTest {
    @Test
    fun oldAndUnknownStepsDoNotInvalidateBackups() {
        val data = LauncherJson.decode(
            """{"setupDeclined":["NOTIFICATIONS","EDGE_GESTURES","DND","FUTURE"],"recentQueries":["query"]}""",
        )
        assertEquals(setOf(SetupStep.DND), data.setupDeclined)
        assertEquals(listOf("query"), data.recentQueries)
        assertEquals(data, LauncherJson.decode(LauncherJson.encode(data)))
    }

    @Test
    fun migrationHonorsPreviousUseAndSurvivesRestarts() {
        val old = LauncherData(initialized = true, onboardingDone = true)
        assertFalse(ExtrasMigration.apply(LauncherData(), 150, false, false).extrasMigrationHint)
        assertFalse(ExtrasMigration.apply(old, 150, false, false).extrasMigrationHint)
        assertTrue(ExtrasMigration.apply(old, 150, true, false).extrasMigrationHint)
        assertTrue(ExtrasMigration.apply(old, 150, false, true).extrasMigrationHint)
        val edges = old.copy(settings = old.settings.copy(systemGestures = true))
        val moved = ExtrasMigration.apply(edges, 150, false, false)
        assertEquals(150, moved.lastSeenVersionCode)
        assertEquals(edges.settings, moved.settings)
        assertTrue(moved.extrasMigrationHint)
        assertTrue(SetupStep.EXTRAS in moved.setupDeclined)
        assertEquals(moved, ExtrasMigration.apply(moved, 150, false, false))
        val seen = moved.copy(extrasMigrationHint = false)
        assertFalse(ExtrasMigration.apply(seen, 151, true, true).extrasMigrationHint)
    }
}
