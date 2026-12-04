package de.umstieg.launcher.core

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import de.umstieg.launcher.ui.theme.styleFor
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassContrastTest {
    @Test fun everyTextSurfaceIsReadableOverUnknownAndMixedWallpapers() {
        for (dark in listOf(true, false)) for (high in listOf(true, false)) {
            var previous = 0f
            for (tint in 0..100) {
                val s = styleFor(LauncherSettings(glassTint = tint, highContrast = high), null, false, dark = dark)
                assertTrue(s.panelScrim.alpha >= previous)
                previous = s.panelScrim.alpha
                for (surface in listOf(s.panelScrim, s.panelHeader, s.control, s.folderGlass, s.sheet, s.glassFill)) {
                    for (v in listOf(0f, 0.1f, 0.5f, 0.95f, 1f)) {
                        val bg = surface.compositeOver(Color(v, v, v))
                        for (ink in listOf(s.content, s.secondary, s.muted)) {
                            val a = ink.compositeOver(bg).luminance() + 0.05f
                            val b = bg.luminance() + 0.05f
                            val ratio = maxOf(a, b) / minOf(a, b)
                            assertTrue("dark=$dark tint=$tint contrast=$ratio", ratio >= 4.5f)
                        }
                    }
                }
            }
        }
    }
}
