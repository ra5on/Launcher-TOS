package de.umstieg.launcher.core

import de.umstieg.launcher.data.LayoutBackup
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DeviceLevelsTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun brightnessMatchesHlgAndTripsBack() {
        val scale = BrightnessScale()
        assertEquals(0.83f, scale.fraction(102), 0.01f)
        assertEquals(0.87f, scale.fraction(128), 0.01f)
        assertEquals(22, scale.raw(0.5f))
        for (range in listOf(scale, BrightnessScale(10, 4095), BrightnessScale(perceptual = false))) {
            assertEquals(0f, range.fraction(-1), 0f)
            assertEquals(1f, range.fraction(8192), 0.0001f)
            for (raw in range.min..range.max) assertEquals(raw, range.raw(range.fraction(raw)))
        }
    }

    @Test fun volumeUsesRealStepsAndOnlyMutesAtZero() {
        assertEquals(0, volumeIndex(0f, 15))
        assertEquals(1, volumeIndex(0.03f, 15))
        assertEquals(8, volumeIndex(0.5f, 15))
        assertEquals(15, volumeIndex(2f, 15))
        assertEquals(0, volumeIndex(1f, 0))
    }

    @Test fun mediaExtrapolatesOnlyWhileMoving() {
        assertEquals(3500L, playbackPosition(500, 1000, 3000, 1.5f, 5000))
        assertEquals(500L, playbackPosition(500, 1000, 3000, 0f, 5000))
        assertEquals(500L, playbackPosition(500, 0, 3000, 1f, 5000))
        assertEquals(5000L, playbackPosition(500, 1000, 10000, 1f, 5000))
        assertEquals(0L, playbackPosition(-1, 1000, 3000, 1f, 5000))
    }

    @Test fun backupReplacesAtomicallyAndRejectsBrokenJson() {
        val file = folder.root.resolve("launcher.json.bak")
        val backup = LayoutBackup(file)
        assertNull(backup.restore())
        val data = LauncherData(settings = LauncherSettings(glassTint = 30))
        backup.save(LauncherData())
        backup.save(data)
        assertEquals(LauncherJson.decode(LauncherJson.encode(data)), backup.restore())
        file.writeText("{")
        assertNull(backup.restore())
    }
}
