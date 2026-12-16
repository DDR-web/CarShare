package com.example.data.location

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParkingFinderMathTest {

    @Test
    fun bearingDegreesCoversFourCardinalDirections() {
        // Due North
        val north = ParkingFinderMath.bearingDegrees(45.0, 9.0, 46.0, 9.0)
        assertEquals(0f, north, 0.5f)

        // Due East
        val east = ParkingFinderMath.bearingDegrees(0.0, 9.0, 0.0, 10.0)
        assertEquals(90f, east, 0.5f)

        // Due South
        val south = ParkingFinderMath.bearingDegrees(46.0, 9.0, 45.0, 9.0)
        assertEquals(180f, south, 0.5f)

        // Due West
        val west = ParkingFinderMath.bearingDegrees(0.0, 10.0, 0.0, 9.0)
        assertEquals(270f, west, 0.5f)
    }

    @Test
    fun relativeArrowAngleWrapsShortestArcAcrossNorth() {
        assertEquals(10f, ParkingFinderMath.relativeArrowAngle(5f, 355f), 0.01f)
        assertEquals(-10f, ParkingFinderMath.relativeArrowAngle(355f, 5f), 0.01f)
        assertEquals(180f, ParkingFinderMath.relativeArrowAngle(180f, 0f), 0.01f)
        assertEquals(0f, ParkingFinderMath.relativeArrowAngle(90f, 90f), 0.01f)
    }

    @Test
    fun smoothAngleDegreesInterpolatesShortestArcAcross360Boundary() {
        // From 355° toward 5° with alpha=0.5 should move clockwise to 0° (not jump backward to 180°)
        val mid = ParkingFinderMath.smoothAngleDegrees(355f, 5f, alpha = 0.5f)
        assertEquals(0f, mid, 0.01f)

        val midBack = ParkingFinderMath.smoothAngleDegrees(5f, 355f, alpha = 0.5f)
        assertEquals(0f, midBack, 0.01f)
    }

    @Test
    fun alignmentAndDirectionHintsWorkAcrossFullCircle() {
        assertTrue(ParkingFinderMath.isAlignedWithTarget(0f))
        assertTrue(ParkingFinderMath.isAlignedWithTarget(-14.5f))
        assertFalse(ParkingFinderMath.isAlignedWithTarget(16f))

        assertEquals(DirectionHint.AHEAD, ParkingFinderMath.directionHintFor(10f))
        assertEquals(DirectionHint.SLIGHT_RIGHT, ParkingFinderMath.directionHintFor(40f))
        assertEquals(DirectionHint.RIGHT, ParkingFinderMath.directionHintFor(95f))
        assertEquals(DirectionHint.SLIGHT_LEFT, ParkingFinderMath.directionHintFor(-35f))
        assertEquals(DirectionHint.LEFT, ParkingFinderMath.directionHintFor(-110f))
        assertEquals(DirectionHint.BEHIND, ParkingFinderMath.directionHintFor(170f))
        assertEquals(DirectionHint.BEHIND, ParkingFinderMath.directionHintFor(-165f))
    }

    @Test
    fun formatDistanceHandlesMetersKilometersAndInvalidValues() {
        assertEquals("< 2 m", ParkingFinderMath.formatDistance(1.2))
        assertEquals("45 m", ParkingFinderMath.formatDistance(45.4))
        assertEquals("1.3 km", ParkingFinderMath.formatDistance(1280.0))
        assertEquals("12 km", ParkingFinderMath.formatDistance(12400.0))
        assertEquals("--", ParkingFinderMath.formatDistance(Double.NaN))
        assertEquals("--", ParkingFinderMath.formatDistance(-5.0))
    }

    @Test
    fun classifyBleRssiMapsAllProximityBands() {
        assertEquals(BleProximityBand.VERY_CLOSE, ParkingFinderMath.classifyBleRssi(-52))
        assertEquals(BleProximityBand.CLOSE, ParkingFinderMath.classifyBleRssi(-68))
        assertEquals(BleProximityBand.NEARBY, ParkingFinderMath.classifyBleRssi(-82))
        assertEquals(BleProximityBand.FAR, ParkingFinderMath.classifyBleRssi(-95))
        assertEquals(BleProximityBand.NOT_FOUND, ParkingFinderMath.classifyBleRssi(null))
    }
}
