package com.example.data.location

import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class DirectionHint {
    AHEAD,
    SLIGHT_RIGHT,
    RIGHT,
    SLIGHT_LEFT,
    LEFT,
    BEHIND
}

enum class BleProximityBand {
    VERY_CLOSE,
    CLOSE,
    NEARBY,
    FAR,
    NOT_FOUND
}

/**
 * Pure, deterministic math helpers for the AirTag-style directional compass,
 * distance readout, and Bluetooth Smart Tag RSSI proximity radar.
 */
object ParkingFinderMath {
    const val DEFAULT_ALIGNMENT_THRESHOLD_DEG = 15f

    /**
     * Initial spherical bearing in degrees [0, 360) from (fromLat, fromLon) toward (toLat, toLon).
     * 0° = North, 90° = East, 180° = South, 270° = West.
     */
    fun bearingDegrees(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double
    ): Float {
        val phi1 = Math.toRadians(fromLat)
        val phi2 = Math.toRadians(toLat)
        val dLambda = Math.toRadians(toLon - fromLon)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        val theta = Math.toDegrees(atan2(y, x))
        return normalize360(theta.toFloat())
    }

    /**
     * Normalizes an arbitrary angle into [0, 360).
     */
    fun normalize360(degrees: Float): Float {
        if (degrees.isNaN() || degrees.isInfinite()) return 0f
        val mod = degrees % 360f
        return if (mod < 0f) mod + 360f else mod
    }

    /**
     * Signed shortest-arc relative angle in (-180, 180] needed to rotate an upward-pointing
     * arrow so it points toward [targetBearingDeg] when the phone faces [deviceHeadingDeg].
     * Positive = clockwise (to the right), negative = counter-clockwise (to the left).
     */
    fun relativeArrowAngle(targetBearingDeg: Float, deviceHeadingDeg: Float): Float {
        var diff = normalize360(targetBearingDeg) - normalize360(deviceHeadingDeg)
        while (diff <= -180f) diff += 360f
        while (diff > 180f) diff -= 360f
        return diff
    }

    /**
     * Circular low-pass smoothing along the shortest arc (handles 359° <-> 0° without jumping).
     */
    fun smoothAngleDegrees(currentDeg: Float, targetDeg: Float, alpha: Float = 0.22f): Float {
        val clampedAlpha = alpha.coerceIn(0f, 1f)
        val delta = relativeArrowAngle(targetDeg, currentDeg)
        return normalize360(currentDeg + delta * clampedAlpha)
    }

    fun isAlignedWithTarget(
        relativeAngleDeg: Float,
        thresholdDeg: Float = DEFAULT_ALIGNMENT_THRESHOLD_DEG
    ): Boolean = abs(relativeAngleDeg) <= thresholdDeg

    fun directionHintFor(relativeAngleDeg: Float): DirectionHint {
        val absAngle = abs(relativeAngleDeg)
        return when {
            absAngle <= 20f -> DirectionHint.AHEAD
            absAngle >= 150f -> DirectionHint.BEHIND
            relativeAngleDeg > 0f && absAngle <= 60f -> DirectionHint.SLIGHT_RIGHT
            relativeAngleDeg > 0f -> DirectionHint.RIGHT
            absAngle <= 60f -> DirectionHint.SLIGHT_LEFT
            else -> DirectionHint.LEFT
        }
    }

    fun formatDistance(meters: Double): String {
        if (meters.isNaN() || meters.isInfinite() || meters < 0.0) return "--"
        return when {
            meters < 2.0 -> "< 2 m"
            meters < 1000.0 -> "${meters.roundToInt()} m"
            meters < 10_000.0 -> String.format(Locale.US, "%.1f km", meters / 1000.0)
            else -> "${(meters / 1000.0).roundToInt()} km"
        }
    }

    fun classifyBleRssi(rssi: Int?): BleProximityBand = when {
        rssi == null -> BleProximityBand.NOT_FOUND
        rssi >= -60 -> BleProximityBand.VERY_CLOSE
        rssi >= -75 -> BleProximityBand.CLOSE
        rssi >= -88 -> BleProximityBand.NEARBY
        else -> BleProximityBand.FAR
    }
}
