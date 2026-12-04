package de.umstieg.launcher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassLogicTest {
    @Test
    fun radiusFollowsSlider() {
        assertEquals(0, GlassLogic.radius(0f))
        assertEquals(30, GlassLogic.radius(0.5f))
        assertEquals(60, GlassLogic.radius(1f))
    }

    @Test
    fun lightPhotoDetectedWithoutSystemHint() {
        assertTrue(GlassLogic.isLightWallpaper(true, 0.1f, null, null))
        assertTrue(GlassLogic.isLightWallpaper(false, 0.62f, 0.3f, 0.2f))
        assertTrue(GlassLogic.isLightWallpaper(false, 0.45f, 0.5f, 0.48f))
        assertFalse(GlassLogic.isLightWallpaper(false, 0.2f, 0.3f, 0.1f))
        assertFalse(GlassLogic.isLightWallpaper(false, null, null, null))
    }
}
