package de.umstieg.launcher.core

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** HLG transfer function used by Android's brightness slider since Android 9. */
data class BrightnessScale(val min: Int = 1, val max: Int = 255, val perceptual: Boolean = true) {
    init { require(min >= 0 && max > min) }

    fun fraction(raw: Int): Float {
        val linear = (raw.coerceIn(min, max) - min).toDouble() / (max - min)
        val x = 12 * linear
        return when {
            !perceptual -> linear
            x <= 1 -> 0.5 * sqrt(x)
            else -> A * ln(x - B) + C
        }.toFloat().coerceIn(0f, 1f)
    }

    fun raw(fraction: Float): Int {
        val x = fraction.coerceIn(0f, 1f).toDouble()
        val linear = when {
            !perceptual -> x
            x <= 0.5 -> x * x / 3
            else -> (exp((x - C) / A) + B) / 12
        }
        return (min + linear * (max - min)).roundToInt().coerceIn(min, max)
    }

    private companion object {
        const val A = 0.17883277
        const val B = 0.28466892
        const val C = 0.55991073
    }
}

/** Only an explicit zero mutes the stream. */
fun volumeIndex(fraction: Float, max: Int): Int =
    if (fraction <= 0f || max <= 0) 0 else (fraction * max).roundToInt().coerceIn(1, max)

fun playbackPosition(position: Long, updated: Long, now: Long, speed: Float, duration: Long): Long {
    val elapsed = if (updated > 0 && position >= 0) (now - updated).coerceAtLeast(0) else 0
    return (position + (elapsed * speed.toDouble()).toLong()).coerceIn(0, duration.coerceAtLeast(0))
}
