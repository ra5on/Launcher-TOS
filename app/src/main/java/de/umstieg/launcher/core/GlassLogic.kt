package de.umstieg.launcher.core

import kotlin.math.roundToInt

/** Glas-Tönung und Erkennung heller Hintergrundbilder (reine Logik, getestet). */
object GlassLogic {
    /** Readable even over a bright patch or an unclassified live wallpaper.
     * Interpolate from a role-specific minimum so increasing tint always has an effect.
     */
    fun opacity(tint: Int, minimum: Float, maximum: Float, contrast: Boolean): Float {
        val start = if (contrast) minimum + (maximum - minimum) * 0.60f else minimum
        val end = if (contrast) 1f else maximum
        return start + (end - start) * tint.coerceIn(0, 100) / 100f
    }

    fun radius(strength: Float): Int = (60 * strength.coerceIn(0f, 1f)).roundToInt()

    /**
     * Hell? Entweder sagt es das System (dunkle Schrift passt) oder die Hauptfarben sind hell. Fotos mit
     * hellem Himmel melden oft keinen Hinweis, deshalb zusätzlich die Helligkeit der Farben.
     */
    fun isLightWallpaper(hintDarkText: Boolean, primary: Float?, secondary: Float?, tertiary: Float?): Boolean {
        if (hintDarkText) return true
        val p = primary ?: return false
        val others = listOfNotNull(secondary, tertiary)
        val mean = (p * 2 + others.sum()) / (2 + others.size)
        return p > 0.5f || mean > 0.45f
    }
}
