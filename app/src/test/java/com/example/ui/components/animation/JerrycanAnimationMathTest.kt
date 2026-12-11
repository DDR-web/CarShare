package com.example.ui.components.animation

import androidx.compose.ui.graphics.Color
import com.example.ui.AppTheme
import com.example.ui.dialogs.AnimationDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JerrycanAnimationMathTest {

    @Test
    fun stateFromDirectionMapsAllDirections() {
        assertEquals(FuelAnimationState.REFUELING, FuelAnimationState.fromDirection(AnimationDirection.INCREASE))
        assertEquals(FuelAnimationState.DRAINING, FuelAnimationState.fromDirection(AnimationDirection.DECREASE))
        assertEquals(FuelAnimationState.IDLE, FuelAnimationState.fromDirection(AnimationDirection.SAME))
    }

    @Test
    fun stateFromLevelsMapsIncreaseDecreaseAndSame() {
        assertEquals(FuelAnimationState.REFUELING, FuelAnimationState.fromLevels(30f, 80f))
        assertEquals(FuelAnimationState.DRAINING, FuelAnimationState.fromLevels(75f, 20f))
        assertEquals(FuelAnimationState.IDLE, FuelAnimationState.fromLevels(50f, 50f))
    }

    @Test
    fun clampAndNormalizeHandlesBoundsAndNaN() {
        assertEquals(0f, FuelAnimationMath.clampPercentage(-15f), 0.0001f)
        assertEquals(100f, FuelAnimationMath.clampPercentage(142f), 0.0001f)
        assertEquals(0f, FuelAnimationMath.clampPercentage(Float.NaN), 0.0001f)
        assertEquals(0.42f, FuelAnimationMath.normalizeFillFraction(42f), 0.0001f)
        assertEquals(0f, FuelAnimationMath.normalizeFillFraction(0f), 0.0001f)
        assertEquals(1f, FuelAnimationMath.normalizeFillFraction(100f), 0.0001f)
    }

    @Test
    fun liquidPaletteMatchesExactBandColors() {
        // Reserve range (0% - 24%): Coral Red to Orange
        val reserve = FuelAnimationMath.liquidPaletteFor(12f)
        assertEquals(FuelAnimationMath.ReserveStart, reserve.startColor)
        assertEquals(FuelAnimationMath.ReserveEnd, reserve.endColor)

        // Mid range (25% - 59%): Warm Amber to Emerald
        val mid = FuelAnimationMath.liquidPaletteFor(42f)
        assertEquals(FuelAnimationMath.MidStart, mid.startColor)
        assertEquals(FuelAnimationMath.MidEnd, mid.endColor)

        // Full range (60% - 100%): Vibrant Emerald to Cyan
        val full = FuelAnimationMath.liquidPaletteFor(85f)
        assertEquals(FuelAnimationMath.FullStart, full.startColor)
        assertEquals(FuelAnimationMath.FullEnd, full.endColor)
    }

    @Test
    fun liquidPaletteSmoothlyInterpolatesAcrossThresholds() {
        val lowMidBlend = FuelAnimationMath.liquidPaletteFor(24f)
        assertNotEquals(FuelAnimationMath.ReserveStart, lowMidBlend.startColor)
        assertNotEquals(FuelAnimationMath.MidStart, lowMidBlend.startColor)

        val midHighBlend = FuelAnimationMath.liquidPaletteFor(59f)
        assertNotEquals(FuelAnimationMath.MidStart, midHighBlend.startColor)
        assertNotEquals(FuelAnimationMath.FullStart, midHighBlend.startColor)
    }

    @Test
    fun pumpCounterTracksRisingLitersAndSteadyFallback() {
        val rising = FuelAnimationMath.pumpCounterValue(
            currentPercentage = 70f,
            basePercentage = 30f,
            rollingLoop = 0.5f
        )
        assertEquals(20f, rising, 0.001f)

        val steady = FuelAnimationMath.pumpCounterValue(
            currentPercentage = 50f,
            basePercentage = 50f,
            rollingLoop = 0.4f
        )
        assertTrue("Steady preview counter should visibly roll", steady > 3f && steady < 5f)
    }

    @Test
    fun liquidPaletteAdaptsToEachAppTheme() {
        val standardFull = FuelAnimationMath.liquidPaletteFor(85f, AppTheme.STANDARD)
        val princessFull = FuelAnimationMath.liquidPaletteFor(85f, AppTheme.PRINCESS)
        val yellowOledFull = FuelAnimationMath.liquidPaletteFor(85f, AppTheme.YELLOW_OLED)
        val darkBlueFull = FuelAnimationMath.liquidPaletteFor(85f, AppTheme.DARK_BLUE)

        assertEquals(FuelAnimationMath.FullStart, standardFull.startColor)
        assertEquals(Color(0xFFE91E63), princessFull.startColor)
        assertEquals(Color(0xFFFFDE03), yellowOledFull.endColor)
        assertEquals(Color(0xFF38BDF8), darkBlueFull.endColor)

        val uniqueStartColors = setOf(
            standardFull.startColor,
            princessFull.startColor,
            yellowOledFull.startColor,
            darkBlueFull.startColor
        )
        assertEquals("Each AppTheme should have its own distinct fuel color palette", 4, uniqueStartColors.size)
    }

    @Test
    fun sceneThemeColorsMatchActiveAppTheme() {
        val standard = resolveSceneThemeColors(AppTheme.STANDARD)
        val princess = resolveSceneThemeColors(AppTheme.PRINCESS)
        val yellowOled = resolveSceneThemeColors(AppTheme.YELLOW_OLED)
        val darkBlue = resolveSceneThemeColors(AppTheme.DARK_BLUE)

        assertEquals(false, standard.isDark)
        assertEquals(false, princess.isDark)
        assertEquals(true, yellowOled.isDark)
        assertEquals(true, darkBlue.isDark)

        assertEquals(Color(0xFF28C6B0), standard.carBodyMid)
        assertEquals(Color(0xFFEC407A), princess.carBodyMid)
        assertEquals(Color(0xFFFFDE03), yellowOled.carBodyMid)
        assertEquals(Color(0xFF38BDF8), darkBlue.carBodyMid)

        assertEquals(Color(0xFF1EB4A3), standard.nozzleMid)
        assertEquals(Color(0xFFE91E63), princess.nozzleMid)
        assertEquals(Color(0xFFFFDE03), yellowOled.nozzleMid)
        assertEquals(Color(0xFF38BDF8), darkBlue.nozzleMid)
    }
}
