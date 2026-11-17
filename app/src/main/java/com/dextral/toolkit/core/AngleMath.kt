package com.dextral.toolkit.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.round
import kotlin.math.sqrt

/** Pure, JVM-testable maths used by the sensor and UI layers. Angles are degrees. */
object AngleMath {
    /** Wraps any angle into [0, 360). */
    fun normalize360(deg: Double): Double {
        val r = deg % 360.0
        return if (r < 0) r + 360.0 else r
    }

    /** Shortest signed rotation from [from] to [to], in (-180, 180]. */
    fun delta(from: Double, to: Double): Double {
        var d = normalize360(to - from)
        if (d > 180.0) d -= 360.0
        return d
    }

    /** Circular low-pass: moves [prev] towards [next] by [alpha] along the shortest arc (359 -> 1 never swings through 180). */
    fun lowPassAngle(prev: Double, next: Double, alpha: Double): Double =
        normalize360(prev + alpha * delta(prev, next))

    /** Plain exponential low-pass for raw sensor axes. */
    fun lowPass(prev: Float, next: Float, alpha: Float): Float = prev + alpha * (next - prev)

    /** Magnetic heading + declination (east positive) = true heading. */
    fun toTrueNorth(magnetic: Double, declination: Double): Double = normalize360(magnetic + declination)

    private val CARDINALS = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    fun cardinal(deg: Double): String = CARDINALS[((normalize360(deg) + 22.5) / 45.0).toInt() % 8]
}

/** Tilt maths from a low-passed accelerometer vector. Device axes: x right, y up the screen, z out of the screen. */
object LevelMath {
    private const val RAD = 180.0 / PI

    /** Surface level: tilt about each axis for a phone lying flat. Both 0 when flat. */
    fun surfaceTilt(ax: Float, ay: Float, az: Float): Pair<Double, Double> = Pair(
        atan2(ax.toDouble(), hypot(ay.toDouble(), az.toDouble())) * RAD,
        atan2(ay.toDouble(), hypot(ax.toDouble(), az.toDouble())) * RAD,
    )

    /** Total tilt away from flat, 0..180. */
    fun totalTilt(ax: Float, ay: Float, az: Float): Double =
        atan2(hypot(ax.toDouble(), ay.toDouble()), az.toDouble()) * RAD

    /** Bar level (phone standing on an edge): screen-plane rotation from the nearest edge-on pose, -45..45. */
    fun barAngle(ax: Float, ay: Float): Double {
        val a = atan2(ax.toDouble(), ay.toDouble()) * RAD
        return a - round(a / 90.0) * 90.0
    }

    /** Elevation of the phone's top edge above the horizon (inclinometer): -90..90. */
    fun elevation(ax: Float, ay: Float, az: Float): Double =
        atan2(ay.toDouble(), hypot(ax.toDouble(), az.toDouble())) * RAD

    fun isLevel(angle: Double, toleranceDeg: Double = 0.5): Boolean = abs(angle) <= toleranceDeg

    /** Maps a tilt to a bubble position in -1..1 (full deflection at [fullScaleDeg]). */
    fun bubble(angle: Double, fullScaleDeg: Double = 20.0): Double = (angle / fullScaleDeg).coerceIn(-1.0, 1.0)
}

object RulerMath {
    const val MM_PER_INCH = 25.4
    fun pxToMm(px: Double, dpi: Double): Double = px / dpi * MM_PER_INCH
    fun mmToPx(mm: Double, dpi: Double): Double = mm / MM_PER_INCH * dpi

    /** Factor to multiply the reported dpi by, given that a reference of [refMm] matched at [matchedPx] on screen. */
    fun calibrationScale(refMm: Double, matchedPx: Double, reportedDpi: Double): Double =
        matchedPx / mmToPx(refMm, reportedDpi)
}

object SoundMath {
    /** Approximate dB from 16-bit PCM RMS. Uncalibrated: phone microphones differ by many dB. */
    fun rmsToDb(rms: Double, offset: Double = 90.0): Double =
        (20.0 * log10(rms.coerceAtLeast(1.0) / 32768.0) + offset).coerceIn(0.0, 130.0)

    fun rms(samples: ShortArray, count: Int): Double {
        if (count <= 0) return 0.0
        var sum = 0.0
        for (i in 0 until count) { val s = samples[i].toDouble(); sum += s * s }
        return sqrt(sum / count)
    }

    fun label(db: Double): String = when {
        db < 40 -> "Quiet"
        db < 60 -> "Normal"
        db < 80 -> "Loud"
        else -> "Very loud"
    }
}
